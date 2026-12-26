package com.example.data.repository

import com.example.data.local.OwnerCredentialVault
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.AnnouncementEntity
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.DelegatedPermission
import com.example.data.model.SchoolClassEntity
import com.example.data.model.StaffEntity
import com.example.data.model.StudentEntity
import com.example.data.model.TeacherEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.first
import java.util.Locale

data class DirectorRestoreResult(
    val user: UserAccountEntity,
    val unrevokedDevices: List<String>,
    val updatedRegistryJson: String,
    val passwordReissued: Boolean
)

data class OwnerRegistrySyncResult(
    val message: String,
    val updatedRegistryJson: String,
    val affectedUser: UserAccountEntity? = null
)

/**
 * Modular Owner-only (SUPER_ADMIN / @Darul Hikam 01) access control operations:
 * - Immediate DH-D001 (DIRECTOR) restoration (local + Firestore registry JSON)
 * - Block / Unblock user accounts and specific bound device IDs
 * - Archive / Unarchive and Edit across users, students, teachers, staff, classes, posts, announcements
 * - Soft-delete Trash bin with Restore, Permanent Delete, and Empty Trash
 */
object OwnerAccessControlOps {

    fun requireSingleOwner(actor: UserAccountEntity): Result<Unit> {
        val ok = actor.email.trim().equals(SchoolRepository.OWNER_EMAIL, ignoreCase = true) &&
            actor.role == UserRole.SUPER_ADMIN.name
        return if (ok) {
            Result.success(Unit)
        } else {
            Result.failure(
                IllegalStateException("Only the single Owner (@Darul Hikam 01) can perform this action.")
            )
        }
    }

    suspend fun restoreDirectorAccount(
        dao: SchoolDao,
        prefs: SessionPreferences,
        actor: UserAccountEntity?,
        newPassword: String = "",
        allowStartupAutoRestore: Boolean = false
    ): Result<DirectorRestoreResult> {
        if (!allowStartupAutoRestore) {
            val nonNullActor = actor
                ?: return Result.failure(IllegalStateException("Sign in as @Darul Hikam 01 to restore DH-D001."))
            requireSingleOwner(nonNullActor).onFailure { return Result.failure(it) }
        }
        val cleanPass = newPassword.trim()
        if (cleanPass.isNotEmpty() && cleanPass.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val directorId = SchoolRepository.DIRECTOR_ID
        val directorEmail = SchoolRepository.DIRECTOR_EMAIL.lowercase(Locale.US)
        val existing = dao.getUserBySchoolIdNo(directorId)
            ?: dao.getUserByConnectedGoogleEmail(directorEmail)
            ?: dao.getUserByEmail(directorEmail)

        // Collect every device ID / userId / email linked to DH-D001 (existing row, approved_devices, or Trash snapshot)
        val trashRecords = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        val archiveRecords = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        val trashedDirector = trashRecords.firstOrNull {
            it.entityType == OwnerManagedEntityType.USER.name &&
                (it.refId.equals(directorId, ignoreCase = true) || it.subtitle.contains(directorEmail, ignoreCase = true))
        }
        val archivedDirector = archiveRecords.firstOrNull {
            it.entityType == OwnerManagedEntityType.USER.name &&
                (it.refId.equals(directorId, ignoreCase = true) || it.subtitle.contains(directorEmail, ignoreCase = true))
        }

        val emailsToUnrevoke = LinkedHashSet<String>().apply {
            add(directorEmail)
            existing?.email?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }?.let { add(it) }
            existing?.connectedGoogleEmail?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        val userIdsToUnrevoke = LinkedHashSet<String>().apply {
            existing?.id?.takeIf { it > 0L }?.let { add(it.toString()) }
        }
        val devicesToUnrevoke = LinkedHashSet<String>()
        existing?.boundDeviceId?.takeIf { it.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(it) }?.let {
            devicesToUnrevoke.add(it.trim())
        }
        listOf(directorId, directorEmail, existing?.id?.toString().orEmpty())
            .filter { it.isNotBlank() }
            .forEach { key ->
                dao.getApprovedDevicesForUser(key).forEach { dev ->
                    if (dev.deviceId.isNotBlank()) devicesToUnrevoke.add(dev.deviceId.trim())
                }
            }
        trashedDirector?.let { tr ->
            runCatching {
                val decoded = OwnerEntitySnapshotCodec.decodeUser(tr.payloadJson)
                if (decoded.email.isNotBlank()) emailsToUnrevoke.add(decoded.email.trim().lowercase(Locale.US))
                if (decoded.connectedGoogleEmail.isNotBlank()) emailsToUnrevoke.add(decoded.connectedGoogleEmail.trim().lowercase(Locale.US))
                if (decoded.boundDeviceId.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(decoded.boundDeviceId)) {
                    devicesToUnrevoke.add(decoded.boundDeviceId.trim())
                }
            }
            tr.linkedDeviceIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach {
                devicesToUnrevoke.add(it)
            }
        }

        // 1. Remove DH-D001 & linked emails/userIds/deviceIds from RevokedSessionRegistry with timestamp > legacy tombstones
        val currentReg = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first())
        val allRevokedMatchingDevices = currentReg.revokedDeviceIds.filter { devId ->
            devId in devicesToUnrevoke
        }
        devicesToUnrevoke.addAll(allRevokedMatchingDevices)
        val now = System.currentTimeMillis()
        val updatedReg = currentReg.unrevokeEntries(
            schoolIds = listOf(directorId),
            emails = emailsToUnrevoke,
            deviceIds = devicesToUnrevoke,
            userIds = userIdsToUnrevoke,
            nowMillis = now
        )
        val regJson = updatedReg.toJson()
        prefs.setRevokedRegistryJson(regJson)

        // 2. Unrevoke tracked device rows in approved_devices
        devicesToUnrevoke.forEach { devId ->
            val row = dao.getApprovedDeviceById(devId)
            if (row != null && row.isRevoked) {
                dao.upsertApprovedDevice(row.copy(isApproved = true, isRevoked = false))
            }
        }

        // 3. Re-create or restore DH-D001 DIRECTOR user_accounts record with clean unbound device
        val directorPermsCsv = DelegatedPermission.toCsv(UserRole.DIRECTOR.defaultRecommendedPermissions())
        val passwordReissued = cleanPass.isNotEmpty()
        val restoredBase = existing ?: trashedDirector?.let {
            runCatching { OwnerEntitySnapshotCodec.decodeUser(it.payloadJson) }.getOrNull()
        } ?: archivedDirector?.let {
            runCatching { OwnerEntitySnapshotCodec.decodeUser(it.payloadJson) }.getOrNull()
        }

        val resolvedSalt: String
        val resolvedHash: String
        val resolvedEncrypted: String
        if (passwordReissued) {
            resolvedSalt = PasswordHasher.generateSalt()
            resolvedHash = PasswordHasher.hashPassword(cleanPass, resolvedSalt)
            resolvedEncrypted = OwnerCredentialVault.encryptForOwner(cleanPass)
        } else if (restoredBase != null && SchoolRepository.isRealPasswordHash(restoredBase.passwordHash, restoredBase.salt)) {
            resolvedSalt = restoredBase.salt
            resolvedHash = restoredBase.passwordHash
            resolvedEncrypted = restoredBase.ownerEncryptedPassword
        } else {
            resolvedSalt = SchoolRepository.DIRECTOR_INITIAL_PASSWORD_SALT
            resolvedHash = SchoolRepository.DIRECTOR_INITIAL_PASSWORD_HASH
            resolvedEncrypted = restoredBase?.ownerEncryptedPassword.orEmpty()
        }

        val finalUser = if (existing != null) {
            val updated = existing.copy(
                fullName = existing.fullName.ifBlank { SchoolRepository.DIRECTOR_FULL_NAME },
                email = existing.email.ifBlank { directorEmail },
                passwordHash = resolvedHash,
                salt = resolvedSalt,
                ownerEncryptedPassword = resolvedEncrypted,
                role = UserRole.DIRECTOR.name,
                optionalExternalId = directorId,
                schoolIdNo = directorId,
                homeAddress = existing.homeAddress.ifBlank { SchoolRepository.DIRECTOR_HOME_ADDRESS },
                classOrDepartment = existing.classOrDepartment.ifBlank { "Director" },
                connectedGoogleEmail = existing.connectedGoogleEmail.ifBlank { directorEmail },
                delegatedPermissionsCsv = existing.delegatedPermissionsCsv.ifBlank { directorPermsCsv },
                canViewReports = true,
                canEditRecords = true,
                canApproveRecords = true,
                isActive = true,
                isOwnerApproved = true,
                boundDeviceId = "" // Fresh device binding allowed
            )
            dao.updateUser(updated)
            updated
        } else {
            val created = UserAccountEntity(
                fullName = restoredBase?.fullName?.ifBlank { SchoolRepository.DIRECTOR_FULL_NAME }
                    ?: SchoolRepository.DIRECTOR_FULL_NAME,
                email = restoredBase?.email?.ifBlank { directorEmail } ?: directorEmail,
                phone = restoredBase?.phone.orEmpty(),
                passwordHash = resolvedHash,
                salt = resolvedSalt,
                ownerEncryptedPassword = resolvedEncrypted,
                role = UserRole.DIRECTOR.name,
                branchId = restoredBase?.branchId ?: 1L,
                optionalExternalId = directorId,
                schoolIdNo = directorId,
                homeAddress = restoredBase?.homeAddress?.ifBlank { SchoolRepository.DIRECTOR_HOME_ADDRESS }
                    ?: SchoolRepository.DIRECTOR_HOME_ADDRESS,
                classOrDepartment = restoredBase?.classOrDepartment?.ifBlank { "Director" } ?: "Director",
                connectedGoogleEmail = restoredBase?.connectedGoogleEmail?.ifBlank { directorEmail } ?: directorEmail,
                delegatedPermissionsCsv = restoredBase?.delegatedPermissionsCsv?.ifBlank { directorPermsCsv }
                    ?: directorPermsCsv,
                canViewReports = true,
                canEditRecords = true,
                canApproveRecords = true,
                canDeleteRecords = restoredBase?.canDeleteRecords ?: false,
                isActive = true,
                isOwnerApproved = true,
                boundDeviceId = ""
            )
            val newId = dao.insertUser(created)
            created.copy(id = newId)
        }

        // 4. Also clear any DH-D001 entries from Trash, Archive, and Lifecycle state
        val remainingTrash = trashRecords.filterNot {
            it.entityType == OwnerManagedEntityType.USER.name &&
                (it.refId.equals(directorId, ignoreCase = true) || it.subtitle.contains(directorEmail, ignoreCase = true))
        }
        if (remainingTrash.size != trashRecords.size) {
            prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(remainingTrash))
        }
        val remainingArchive = archiveRecords.filterNot {
            it.entityType == OwnerManagedEntityType.USER.name &&
                (it.refId.equals(directorId, ignoreCase = true) || it.subtitle.contains(directorEmail, ignoreCase = true))
        }
        if (remainingArchive.size != archiveRecords.size) {
            prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(remainingArchive))
        }
        val updatedLifecycle = OwnerUserLifecycleCodec.setState(
            prefs.ownerUserLifecycleJson.first(),
            listOf(directorId, directorEmail) + emailsToUnrevoke,
            OwnerUserLifecycle.ACTIVE
        )
        prefs.setOwnerUserLifecycleJson(updatedLifecycle)
        prefs.setRemovalBlockMessage("")
        prefs.markDirectorRestoreV1Done()

        dao.insertAuditLog(
            AuditLogEntity(
                action = "DH-D001 (DIRECTOR) Restored",
                category = "SECURITY_ALERT",
                actorName = actor?.fullName ?: "Owner Auto-Restore (@Darul Hikam 01)",
                actorRole = "Owner",
                targetRef = directorId,
                details = "Unrevoked DH-D001, restored DIRECTOR account active/approved, cleared stale device lock (fresh binding enabled)${if (passwordReissued) ", re-issued PBKDF2 password" else ""}, unrevokedDevices=${devicesToUnrevoke.size}"
            )
        )

        return Result.success(
            DirectorRestoreResult(
                user = finalUser,
                unrevokedDevices = devicesToUnrevoke.toList(),
                updatedRegistryJson = regJson,
                passwordReissued = passwordReissued
            )
        )
    }

    suspend fun blockUser(
        dao: SchoolDao,
        prefs: SessionPreferences,
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        if (target.isSingleOwnerAccount() || target.role == UserRole.SUPER_ADMIN.name) {
            return Result.failure(IllegalStateException("The single Owner account cannot be blocked."))
        }
        val updatedUser = target.copy(isActive = false)
        dao.updateUser(updatedUser)

        val deviceIds = collectDeviceIdsForUser(dao, target)
        val emails = listOf(target.email, target.connectedGoogleEmail)
            .map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.distinct()
        val schoolIds = listOfNotNull(target.schoolIdNo.trim().uppercase(Locale.US).takeIf { it.isNotBlank() })

        val updatedReg = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first()).revokeEntries(
            schoolIds = schoolIds,
            emails = emails,
            deviceIds = deviceIds,
            userIds = listOf(target.id.toString())
        )
        val regJson = updatedReg.toJson()
        prefs.setRevokedRegistryJson(regJson)

        deviceIds.forEach { devId ->
            dao.getApprovedDeviceById(devId)?.let { dev ->
                dao.upsertApprovedDevice(dev.copy(isApproved = false, isRevoked = true))
            }
            dao.deleteChallengesForDevice(devId)
        }
        prefs.setOwnerUserLifecycleJson(
            OwnerUserLifecycleCodec.setState(
                prefs.ownerUserLifecycleJson.first(),
                schoolIds + emails,
                OwnerUserLifecycle.BLOCKED
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Blocked",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Blocked ${target.fullName} (${target.role}) and revoked ${deviceIds.size} device(s)"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Blocked ${target.fullName} (${target.schoolIdNo.ifBlank { target.email }}) ✓",
                updatedRegistryJson = regJson,
                affectedUser = updatedUser
            )
        )
    }

    suspend fun unblockUser(
        dao: SchoolDao,
        prefs: SessionPreferences,
        target: UserAccountEntity,
        actor: UserAccountEntity,
        clearDeviceLock: Boolean = false
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val updatedUser = target.copy(
            isActive = true,
            isOwnerApproved = true,
            boundDeviceId = if (clearDeviceLock) "" else target.boundDeviceId
        )
        dao.updateUser(updatedUser)

        val deviceIds = collectDeviceIdsForUser(dao, target)
        val emails = listOf(target.email, target.connectedGoogleEmail)
            .map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.distinct()
        val schoolIds = listOfNotNull(target.schoolIdNo.trim().uppercase(Locale.US).takeIf { it.isNotBlank() })

        val updatedReg = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first()).unrevokeEntries(
            schoolIds = schoolIds,
            emails = emails,
            deviceIds = deviceIds,
            userIds = listOf(target.id.toString())
        )
        val regJson = updatedReg.toJson()
        prefs.setRevokedRegistryJson(regJson)

        deviceIds.forEach { devId ->
            dao.getApprovedDeviceById(devId)?.let { dev ->
                dao.upsertApprovedDevice(dev.copy(isApproved = true, isRevoked = false))
            }
        }
        prefs.setOwnerUserLifecycleJson(
            OwnerUserLifecycleCodec.setState(
                prefs.ownerUserLifecycleJson.first(),
                schoolIds + emails,
                OwnerUserLifecycle.ACTIVE
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Unblocked",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Unblocked ${target.fullName} and restored ${deviceIds.size} device(s)${if (clearDeviceLock) " (device lock cleared)" else ""}"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Unblocked ${target.fullName} (${target.schoolIdNo.ifBlank { target.email }}) ✓",
                updatedRegistryJson = regJson,
                affectedUser = updatedUser
            )
        )
    }

    suspend fun blockDevice(
        dao: SchoolDao,
        prefs: SessionPreferences,
        deviceId: String,
        targetUser: UserAccountEntity?,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val cleanId = deviceId.trim()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Device ID is blank."))
        val existing = dao.getApprovedDeviceById(cleanId)
        if (existing != null) {
            dao.upsertApprovedDevice(existing.copy(isApproved = false, isRevoked = true))
        } else if (targetUser != null) {
            dao.upsertApprovedDevice(
                ApprovedDeviceEntity(
                    deviceId = cleanId,
                    deviceName = "Blocked Device",
                    assignedUserId = targetUser.schoolIdNo.ifBlank { targetUser.email },
                    assignedUserName = targetUser.fullName,
                    assignedRole = targetUser.role,
                    isApproved = false,
                    isRevoked = true
                )
            )
        }
        dao.deleteChallengesForDevice(cleanId)

        val regJson = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first())
            .revokeEntries(deviceIds = listOf(cleanId))
            .toJson()
        prefs.setRevokedRegistryJson(regJson)

        dao.insertAuditLog(
            AuditLogEntity(
                action = "Device Blocked",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = cleanId.take(24),
                details = "Blocked device ${cleanId.take(18)} for ${targetUser?.fullName ?: existing?.assignedUserName ?: "user"}"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Blocked device ${cleanId.take(12)}… ✓",
                updatedRegistryJson = regJson
            )
        )
    }

    suspend fun unblockDevice(
        dao: SchoolDao,
        prefs: SessionPreferences,
        deviceId: String,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val cleanId = deviceId.trim()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Device ID is blank."))
        dao.getApprovedDeviceById(cleanId)?.let { existing ->
            dao.upsertApprovedDevice(existing.copy(isApproved = true, isRevoked = false))
        }
        val regJson = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first())
            .unrevokeEntries(deviceIds = listOf(cleanId))
            .toJson()
        prefs.setRevokedRegistryJson(regJson)

        dao.insertAuditLog(
            AuditLogEntity(
                action = "Device Unblocked",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = cleanId.take(24),
                details = "Unblocked device ${cleanId.take(18)} and lifted revocation"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Unblocked device ${cleanId.take(12)}… ✓",
                updatedRegistryJson = regJson
            )
        )
    }

    suspend fun saveUserSnapshotToTrash(
        prefs: SessionPreferences,
        target: UserAccountEntity,
        linkedDeviceIds: Collection<String>,
        actor: UserAccountEntity
    ) {
        val current = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        val refId = target.schoolIdNo.ifBlank { target.email }
        val rec = OwnerTrashRecord(
            entityType = OwnerManagedEntityType.USER.name,
            refId = refId,
            title = target.fullName,
            subtitle = "${target.role} • ${target.email}",
            payloadJson = OwnerEntitySnapshotCodec.encodeUser(target),
            linkedDeviceIdsCsv = linkedDeviceIds.joinToString(","),
            deletedBy = actor.fullName
        )
        prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(listOf(rec) + current))
        prefs.setOwnerUserLifecycleJson(
            OwnerUserLifecycleCodec.setState(
                prefs.ownerUserLifecycleJson.first(),
                listOf(target.schoolIdNo, target.email),
                OwnerUserLifecycle.TRASHED
            )
        )
    }

    suspend fun archiveUser(
        dao: SchoolDao,
        prefs: SessionPreferences,
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        if (target.isSingleOwnerAccount() || target.role == UserRole.SUPER_ADMIN.name) {
            return Result.failure(IllegalStateException("The single Owner account cannot be archived."))
        }
        val updatedUser = target.copy(isActive = false)
        dao.updateUser(updatedUser)
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.USER.name,
            refId = target.schoolIdNo.ifBlank { target.email },
            title = target.fullName,
            subtitle = "${target.role} • ${target.email}",
            payloadJson = OwnerEntitySnapshotCodec.encodeUser(updatedUser),
            archivedBy = actor.fullName
        )
        val current = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
            .filterNot { it.entityType == rec.entityType && it.refId.equals(rec.refId, ignoreCase = true) }
        prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(listOf(rec) + current))
        prefs.setOwnerUserLifecycleJson(
            OwnerUserLifecycleCodec.setState(
                prefs.ownerUserLifecycleJson.first(),
                listOf(target.schoolIdNo, target.email),
                OwnerUserLifecycle.ARCHIVED
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Archived",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Archived user ${target.fullName} (${target.role})"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Archived ${target.fullName} ✓",
                updatedRegistryJson = prefs.revokedRegistryJson.first(),
                affectedUser = updatedUser
            )
        )
    }

    suspend fun archiveStudent(dao: SchoolDao, prefs: SessionPreferences, s: StudentEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.STUDENT.name,
            refId = s.studentCode,
            title = s.fullName,
            subtitle = "${s.studentCode} • ${s.className}",
            payloadJson = OwnerEntitySnapshotCodec.encodeStudent(s),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteStudentById(s.id)
        logArchive(dao, actor, "Student", s.studentCode, s.fullName)
        return Result.success("Archived student ${s.fullName} ✓")
    }

    suspend fun archiveTeacher(dao: SchoolDao, prefs: SessionPreferences, t: TeacherEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.TEACHER.name,
            refId = t.id.toString(),
            title = t.fullName,
            subtitle = t.phone.ifBlank { t.email },
            payloadJson = OwnerEntitySnapshotCodec.encodeTeacher(t),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteTeacherById(t.id)
        logArchive(dao, actor, "Teacher", rec.refId, t.fullName)
        return Result.success("Archived teacher ${t.fullName} ✓")
    }

    suspend fun archiveStaff(dao: SchoolDao, prefs: SessionPreferences, st: StaffEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.STAFF.name,
            refId = st.id.toString(),
            title = st.fullName,
            subtitle = "${st.jobTitle} • ${st.department}",
            payloadJson = OwnerEntitySnapshotCodec.encodeStaff(st),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteStaffById(st.id)
        logArchive(dao, actor, "Staff", rec.refId, st.fullName)
        return Result.success("Archived staff ${st.fullName} ✓")
    }

    suspend fun archiveClass(dao: SchoolDao, prefs: SessionPreferences, c: SchoolClassEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.CLASS.name,
            refId = c.id.toString(),
            title = c.name,
            subtitle = "${c.levelName} • ${c.teacherName}",
            payloadJson = OwnerEntitySnapshotCodec.encodeClass(c),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteClassById(c.id)
        logArchive(dao, actor, "Class", rec.refId, c.name)
        return Result.success("Archived class ${c.name} ✓")
    }

    suspend fun archivePost(dao: SchoolDao, prefs: SessionPreferences, p: CommunityPostEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.POST.name,
            refId = p.id.toString(),
            title = p.title.ifBlank { p.postType },
            subtitle = "${p.authorName} • ${p.createdDateLabel}",
            payloadJson = OwnerEntitySnapshotCodec.encodePost(p),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteCommunityPostById(p.id)
        logArchive(dao, actor, "Post", rec.refId, rec.title)
        return Result.success("Archived post '${rec.title}' ✓")
    }

    suspend fun archiveAnnouncement(dao: SchoolDao, prefs: SessionPreferences, a: AnnouncementEntity, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val rec = OwnerArchiveRecord(
            entityType = OwnerManagedEntityType.ANNOUNCEMENT.name,
            refId = a.id.toString(),
            title = a.title,
            subtitle = "${a.category} • ${a.publishedDateLabel}",
            payloadJson = OwnerEntitySnapshotCodec.encodeAnnouncement(a),
            archivedBy = actor.fullName
        )
        appendArchive(prefs, rec)
        dao.deleteAnnouncementById(a.id)
        logArchive(dao, actor, "Announcement", rec.refId, a.title)
        return Result.success("Archived notice '${a.title}' ✓")
    }

    suspend fun unarchiveRecord(
        dao: SchoolDao,
        prefs: SessionPreferences,
        archiveId: String,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val current = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        val rec = current.firstOrNull { it.archiveId == archiveId }
            ?: return Result.failure(IllegalArgumentException("Archived record not found."))
        val regJson = restoreEntityPayload(dao, prefs, rec.managedType, rec.payloadJson, emptyList())
        prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(current.filterNot { it.archiveId == archiveId }))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Record Restored from Archive",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Unarchived ${rec.entityType}: ${rec.title}"
            )
        )
        return Result.success(OwnerRegistrySyncResult("Restored '${rec.title}' from Archive ✓", regJson))
    }

    suspend fun trashRecord(dao: SchoolDao, prefs: SessionPreferences, rec: OwnerTrashRecord, deleteAction: suspend () -> Unit, actor: UserAccountEntity): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val current = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(listOf(rec) + current))
        deleteAction()
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Moved to Trash",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Moved ${rec.entityType} '${rec.title}' to Trash"
            )
        )
        return Result.success("Moved '${rec.title}' to Trash ✓")
    }

    suspend fun restoreTrashRecord(
        dao: SchoolDao,
        prefs: SessionPreferences,
        trashId: String,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val current = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        val rec = current.firstOrNull { it.trashId == trashId }
            ?: return Result.failure(IllegalArgumentException("Trash record not found."))
        val linkedDevices = rec.linkedDeviceIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val regJson = restoreEntityPayload(dao, prefs, rec.managedType, rec.payloadJson, linkedDevices)
        prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(current.filterNot { it.trashId == trashId }))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Restored from Trash",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Restored ${rec.entityType} '${rec.title}' from Trash"
            )
        )
        return Result.success(OwnerRegistrySyncResult("Restored '${rec.title}' from Trash ✓", regJson))
    }

    suspend fun permanentDeleteTrashRecord(
        dao: SchoolDao,
        prefs: SessionPreferences,
        trashId: String,
        actor: UserAccountEntity
    ): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val current = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        val rec = current.firstOrNull { it.trashId == trashId }
            ?: return Result.failure(IllegalArgumentException("Trash record not found."))
        prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(current.filterNot { it.trashId == trashId }))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Permanently Deleted from Trash",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Permanently deleted ${rec.entityType}: ${rec.title}"
            )
        )
        return Result.success("Permanently deleted '${rec.title}' ✓")
    }

    suspend fun emptyTrash(
        dao: SchoolDao,
        prefs: SessionPreferences,
        actor: UserAccountEntity
    ): Result<Int> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val count = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first()).size
        prefs.setOwnerTrashJson("[]")
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Trash Emptied",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = "TRASH_BIN",
                details = "Permanently emptied $count record(s) from Trash"
            )
        )
        return Result.success(count)
    }

    suspend fun moveArchiveToTrash(
        dao: SchoolDao,
        prefs: SessionPreferences,
        archiveId: String,
        actor: UserAccountEntity
    ): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val archiveList = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        val rec = archiveList.firstOrNull { it.archiveId == archiveId }
            ?: return Result.failure(IllegalArgumentException("Archived record not found."))
        val trashItem = OwnerTrashRecord(
            entityType = rec.entityType,
            refId = rec.refId,
            title = rec.title,
            subtitle = rec.subtitle,
            payloadJson = rec.payloadJson,
            deletedBy = actor.fullName
        )
        val trashList = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        prefs.setOwnerTrashJson(OwnerTrashRecord.listToJson(listOf(trashItem) + trashList))
        prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(archiveList.filterNot { it.archiveId == archiveId }))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Archived Record Moved to Trash",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = rec.refId,
                details = "Moved archived ${rec.entityType} '${rec.title}' to Trash"
            )
        )
        return Result.success("Moved '${rec.title}' to Trash ✓")
    }

    suspend fun editUser(
        dao: SchoolDao,
        prefs: SessionPreferences,
        target: UserAccountEntity,
        actor: UserAccountEntity,
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        department: String,
        newPassword: String = "",
        clearDeviceLock: Boolean = false
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Full name is required."))
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanPass = newPassword.trim()
        if (cleanPass.isNotEmpty() && cleanPass.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        val targetIsOwner = target.isSingleOwnerAccount()
        val salt = if (cleanPass.isNotEmpty() && !targetIsOwner) PasswordHasher.generateSalt() else target.salt
        val hash = if (cleanPass.isNotEmpty() && !targetIsOwner) PasswordHasher.hashPassword(cleanPass, salt) else target.passwordHash
        val enc = if (cleanPass.isNotEmpty() && !targetIsOwner) OwnerCredentialVault.encryptForOwner(cleanPass) else target.ownerEncryptedPassword

        val updated = target.copy(
            fullName = cleanName,
            email = if (targetIsOwner) target.email else cleanEmail.ifBlank { target.email },
            phone = phone.trim(),
            role = if (targetIsOwner) UserRole.SUPER_ADMIN.name else if (role == UserRole.SUPER_ADMIN) UserRole.ADMIN.name else role.name,
            classOrDepartment = department.trim(),
            passwordHash = hash,
            salt = salt,
            ownerEncryptedPassword = enc,
            boundDeviceId = if (clearDeviceLock) "" else target.boundDeviceId
        )
        dao.updateUser(updated)

        var regJson = prefs.revokedRegistryJson.first()
        if (clearDeviceLock) {
            val deviceIds = collectDeviceIdsForUser(dao, target)
            regJson = RevokedSessionRegistry.fromJson(regJson)
                .unrevokeEntries(deviceIds = deviceIds)
                .toJson()
            prefs.setRevokedRegistryJson(regJson)
            deviceIds.forEach { devId ->
                dao.getApprovedDeviceById(devId)?.let { dev ->
                    dao.upsertApprovedDevice(dev.copy(isApproved = true, isRevoked = false))
                }
            }
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Edited by Owner",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = updated.schoolIdNo.ifBlank { updated.email },
                details = "Updated ${updated.fullName} (${updated.role})${if (cleanPass.isNotEmpty() && !targetIsOwner) " • password reset" else ""}${if (clearDeviceLock) " • device lock cleared" else ""}"
            )
        )
        return Result.success(
            OwnerRegistrySyncResult(
                message = "Updated ${updated.fullName} ✓",
                updatedRegistryJson = regJson,
                affectedUser = updated
            )
        )
    }

    suspend fun editArchiveRecordMetadata(
        prefs: SessionPreferences,
        archiveId: String,
        newTitle: String,
        newSubtitle: String,
        actor: UserAccountEntity
    ): Result<String> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Title cannot be empty."))
        val list = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        val updated = list.map {
            if (it.archiveId == archiveId) it.copy(title = cleanTitle, subtitle = newSubtitle.trim()) else it
        }
        prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(updated))
        return Result.success("Updated archived record ✓")
    }

    private suspend fun restoreEntityPayload(
        dao: SchoolDao,
        prefs: SessionPreferences,
        type: OwnerManagedEntityType?,
        payloadJson: String,
        linkedDevices: List<String>
    ): String {
        val currentRegJson = prefs.revokedRegistryJson.first()
        return when (type) {
            OwnerManagedEntityType.USER -> {
                val decoded = OwnerEntitySnapshotCodec.decodeUser(payloadJson)
                val existing = (if (decoded.schoolIdNo.isNotBlank()) dao.getUserBySchoolIdNo(decoded.schoolIdNo) else null)
                    ?: (if (decoded.email.isNotBlank()) dao.getUserByEmail(decoded.email) else null)
                val emails = listOf(decoded.email, decoded.connectedGoogleEmail)
                    .map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.distinct()
                val schoolIds = listOfNotNull(decoded.schoolIdNo.trim().uppercase(Locale.US).takeIf { it.isNotBlank() })
                val userIds = listOfNotNull(existing?.id?.toString())
                val devIds = (linkedDevices + listOfNotNull(decoded.boundDeviceId.takeIf { it.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(it) }))
                    .distinct()

                val updatedRegJson = RevokedSessionRegistry.fromJson(currentRegJson).unrevokeEntries(
                    schoolIds = schoolIds,
                    emails = emails,
                    deviceIds = devIds,
                    userIds = userIds
                ).toJson()
                prefs.setRevokedRegistryJson(updatedRegJson)

                if (existing != null) {
                    dao.updateUser(
                        existing.copy(
                            isActive = true,
                            isOwnerApproved = true,
                            boundDeviceId = "" // Allow fresh clean device binding after restore
                        )
                    )
                } else {
                    dao.insertUser(
                        decoded.copy(
                            id = 0L,
                            isActive = true,
                            isOwnerApproved = true,
                            boundDeviceId = ""
                        )
                    )
                }
                devIds.forEach { devId ->
                    dao.getApprovedDeviceById(devId)?.let { dev ->
                        dao.upsertApprovedDevice(dev.copy(isApproved = true, isRevoked = false))
                    }
                }
                prefs.setOwnerUserLifecycleJson(
                    OwnerUserLifecycleCodec.setState(
                        prefs.ownerUserLifecycleJson.first(),
                        schoolIds + emails,
                        OwnerUserLifecycle.ACTIVE
                    )
                )
                updatedRegJson
            }
            OwnerManagedEntityType.STUDENT -> {
                val decoded = OwnerEntitySnapshotCodec.decodeStudent(payloadJson)
                if (dao.getStudentByCode(decoded.studentCode) == null) dao.insertStudent(decoded)
                currentRegJson
            }
            OwnerManagedEntityType.TEACHER -> {
                dao.insertTeacher(OwnerEntitySnapshotCodec.decodeTeacher(payloadJson))
                currentRegJson
            }
            OwnerManagedEntityType.STAFF -> {
                dao.insertStaff(OwnerEntitySnapshotCodec.decodeStaff(payloadJson))
                currentRegJson
            }
            OwnerManagedEntityType.CLASS -> {
                dao.insertClass(OwnerEntitySnapshotCodec.decodeClass(payloadJson))
                currentRegJson
            }
            OwnerManagedEntityType.POST -> {
                dao.insertCommunityPost(OwnerEntitySnapshotCodec.decodePost(payloadJson))
                currentRegJson
            }
            OwnerManagedEntityType.ANNOUNCEMENT -> {
                dao.insertAnnouncement(OwnerEntitySnapshotCodec.decodeAnnouncement(payloadJson))
                currentRegJson
            }
            null -> currentRegJson
        }
    }

    private suspend fun collectDeviceIdsForUser(dao: SchoolDao, user: UserAccountEntity): Set<String> {
        val out = LinkedHashSet<String>()
        if (user.boundDeviceId.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)) {
            out.add(user.boundDeviceId.trim())
        }
        listOf(user.schoolIdNo, user.email, user.id.toString())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { key ->
                dao.getApprovedDevicesForUser(key).forEach { dev ->
                    if (dev.deviceId.isNotBlank()) out.add(dev.deviceId.trim())
                }
            }
        return out
    }

    private suspend fun appendArchive(prefs: SessionPreferences, rec: OwnerArchiveRecord) {
        val current = OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        prefs.setOwnerArchiveJson(OwnerArchiveRecord.listToJson(listOf(rec) + current))
    }

    /**
     * Releases a School ID from a suspended, removed, or former user so the Owner (@Darul Hikam 01)
     * can reassign that exact School ID with a fresh PBKDF2 password to a new person.
     * The former user's email, connected Google email, userId, and bound devices remain permanently
     * revoked in RevokedSessionRegistry so neither the old user nor old phone can ever sign in again.
     */
    suspend fun releaseSchoolIdForReassignment(
        dao: SchoolDao,
        prefs: SessionPreferences,
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> {
        requireSingleOwner(actor).onFailure { return Result.failure(it) }
        if (target.isSingleOwnerAccount()) {
            return Result.failure(IllegalArgumentException("The School Owner account ID cannot be released."))
        }
        val releasedId = target.schoolIdNo.trim().uppercase(Locale.US)
        if (releasedId.isBlank()) {
            return Result.failure(IllegalArgumentException("This account does not have an assigned School ID to release."))
        }

        val deviceIds = collectDeviceIdsForUser(dao, target)
        val emails = listOf(target.email, target.connectedGoogleEmail)
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
            .distinct()
        val now = System.currentTimeMillis()
        val detachedTag = "RELEASED_${releasedId}_${now}"

        // Detach the School ID and clear device binding on the old user record, keeping it inactive.
        val retiredUser = target.copy(
            schoolIdNo = detachedTag,
            optionalExternalId = if (target.optionalExternalId.equals(releasedId, ignoreCase = true)) "" else target.optionalExternalId,
            boundDeviceId = "",
            isActive = false,
            isOwnerApproved = false,
            passwordHash = "REVOKED_RELEASED",
            salt = "",
            ownerEncryptedPassword = ""
        )
        dao.updateUser(retiredUser)

        // Revoke all old devices in Room
        deviceIds.forEach { devId ->
            dao.getApprovedDeviceById(devId)?.let { dev ->
                dao.upsertApprovedDevice(dev.copy(isApproved = false, isRevoked = true))
            }
        }

        // Revoke old user's email(s), userId, and device(s), then explicitly unrevoke ONLY the School ID string
        // so the Owner can immediately issue it to a new person with fresh credentials.
        val baseReg = RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first())
        val updatedReg = baseReg
            .revokeEntries(
                emails = emails,
                deviceIds = deviceIds,
                userIds = listOf(target.id.toString()),
                nowMillis = now
            )
            .unrevokeEntries(
                schoolIds = listOf(releasedId),
                nowMillis = now + 1L
            )
        val regJson = updatedReg.toJson()
        prefs.setRevokedRegistryJson(regJson)

        val lifecycleJson = OwnerUserLifecycleCodec.setState(
            prefs.ownerUserLifecycleJson.first(),
            emails + listOf(detachedTag),
            OwnerUserLifecycle.BLOCKED
        )
        prefs.setOwnerUserLifecycleJson(lifecycleJson)

        dao.insertAuditLog(
            AuditLogEntity(
                action = "School ID Released for Reassignment",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = releasedId,
                details = "Released $releasedId from ${target.fullName}. Former email(s)=${emails.joinToString()} and ${deviceIds.size} device(s) remain revoked."
            )
        )

        return Result.success(
            OwnerRegistrySyncResult(
                message = "School ID $releasedId released & ready for reassignment. Former user and device(s) remain blocked.",
                updatedRegistryJson = regJson,
                affectedUser = retiredUser
            )
        )
    }

    private suspend fun logArchive(dao: SchoolDao, actor: UserAccountEntity, type: String, ref: String, title: String) {
        dao.insertAuditLog(
            AuditLogEntity(
                action = "$type Archived",
                category = "ADMIN",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = ref,
                details = "Archived $type '$title'"
            )
        )
    }
}
