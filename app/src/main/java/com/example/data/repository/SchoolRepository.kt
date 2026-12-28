package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationPrefs
import com.example.data.local.OwnerCredentialVault
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class SchoolRepository(
    private val dao: SchoolDao,
    private val prefs: SessionPreferences
) {
    @Volatile
    var persistentDeviceIdProvider: (() -> String)? = null
    private val lagosZone: TimeZone = TimeZone.getTimeZone(SchoolPolicyValidator.OFFICIAL_TIMEZONE_ID)
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = lagosZone }
    private val dateTimeFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = lagosZone }

    fun todayDate(): String = dateFormatter.format(Date())
    fun currentYear(): Int = SimpleDateFormat("yyyy", Locale.US).format(Date()).toIntOrNull() ?: 2026

    suspend fun initializeDefaults() {
        AppDatabase.ensureOfficialDefaultsSeeded(dao)
    }

    // Reactive streams
    val schoolConfig: Flow<SchoolConfigEntity?> = dao.observeSchoolConfig()
    val branches: Flow<List<BranchEntity>> = dao.observeBranches()
    val users: Flow<List<UserAccountEntity>> = dao.observeUsers()
    val quranLevels: Flow<List<QuranLevelEntity>> = dao.observeQuranLevels()
    val students: Flow<List<StudentEntity>> = dao.observeStudents()
    val admissions: Flow<List<AdmissionApplicationEntity>> = dao.observeAdmissions()
    val studentMovements: Flow<List<StudentMovementEntity>> = dao.observeStudentMovements()
    val teachers: Flow<List<TeacherEntity>> = dao.observeTeachers()
    val staffMembers: Flow<List<StaffEntity>> = dao.observeStaff()
    val classes: Flow<List<SchoolClassEntity>> = dao.observeClasses()
    val subjects: Flow<List<SubjectEntity>> = dao.observeSubjects()
    val timetable: Flow<List<TimetableSlotEntity>> = dao.observeTimetable()
    val readingLogs: Flow<List<QuranReadingLogEntity>> = dao.observeReadingLogs()
    val hifzRecords: Flow<List<HifzRecordEntity>> = dao.observeHifzRecords()
    val murajaahLogs: Flow<List<MurajaahLogEntity>> = dao.observeMurajaahLogs()
    val khatmulRecords: Flow<List<KhatmulRecordEntity>> = dao.observeKhatmulRecords()
    val attendanceRecords: Flow<List<AttendanceRecordEntity>> = dao.observeAttendanceRecords()
    val payments: Flow<List<FeePaymentEntity>> = dao.observePayments()
    val feeCorrections: Flow<List<FeeCorrectionEntity>> = dao.observeFeeCorrections()
    val exams: Flow<List<ExamEntity>> = dao.observeExams()
    val gradeScales: Flow<List<GradeScaleEntity>> = dao.observeGradeScales()
    val examResults: Flow<List<ExamResultEntity>> = dao.observeExamResults()
    val certificates: Flow<List<CertificateEntity>> = dao.observeCertificates()
    val announcements: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val messages: Flow<List<SchoolMessageEntity>> = dao.observeMessages()
    val galleryItems: Flow<List<GalleryItemEntity>> = dao.observeGallery()
    val calendarEvents: Flow<List<CalendarEventEntity>> = dao.observeCalendarEvents()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val communityPosts: Flow<List<CommunityPostEntity>> = dao.observeCommunityPosts()
    val postComments: Flow<List<PostCommentEntity>> = dao.observeAllPostComments()
    val follows: Flow<List<UserFollowEntity>> = dao.observeFollows()
    val eventRsvps: Flow<List<EventRsvpEntity>> = dao.observeEventRsvps()
    val classLessons: Flow<List<ClassLessonEntity>> = dao.observeClassLessons()
    val studySubmissions: Flow<List<StudySubmissionEntity>> = dao.observeStudySubmissions()
    val documents: Flow<List<SchoolDocumentEntity>> = dao.observeDocuments()
    val offlineSyncQueue: Flow<List<OfflineSyncOperationEntity>> = dao.observeOfflineSyncQueue()
    val invoices: Flow<List<FeeInvoiceEntity>> = dao.observeInvoices()
    val approvedDevices: Flow<List<ApprovedDeviceEntity>> = dao.observeApprovedDevices()
    val loginChallenges: Flow<List<LoginChallengeEntity>> = dao.observeLoginChallenges()
    val latestPendingChallenge: Flow<LoginChallengeEntity?> = dao.observeLatestPendingChallenge()
    val emailSignInCaptures: Flow<List<EmailSignInCaptureEntity>> = dao.observeEmailSignInCaptures()
    val notificationPrefs: Flow<NotificationPrefs> = prefs.notificationSettings
    val extendedSettingsPrefs: Flow<com.example.data.local.ExtendedSettingsPrefs> = prefs.extendedSettings
    val lastBackupLabel: Flow<String> = prefs.lastBackupLabel
    val portalCredentialsVerified: Flow<Boolean> = prefs.portalCredentialsVerified
    val lastRoute: Flow<String> = prefs.lastRoute
    val appLanguageCode: Flow<String> = prefs.appLanguageCode
    val islamicSoundsEnabled: Flow<Boolean> = prefs.islamicSoundsEnabled
    val selectedVoiceIndex: Flow<Int> = prefs.selectedVoiceIndex
    val initialGoogleEmailVerified: Flow<Boolean> = prefs.initialGoogleEmailVerified
    val verifiedGoogleEmail: Flow<String> = prefs.verifiedGoogleEmail
    val lastKnownMemberName: Flow<String> = prefs.lastKnownMemberName
    val videoAutoPlay: Flow<Boolean> = prefs.videoAutoPlay
    val videoAutoScroll: Flow<Boolean> = prefs.videoAutoScroll
    val ttsSpeechRate: Flow<Float> = prefs.ttsSpeechRate
    val ttsPitch: Flow<Float> = prefs.ttsPitch
    val ttsAutoSpeak: Flow<Boolean> = prefs.ttsAutoSpeak
    val confirmBeforeActions: Flow<Boolean> = prefs.confirmBeforeActions
    val hijriOffsetDays: Flow<Int> = prefs.hijriOffsetDays
    val savedCollections: Flow<List<SavedCollectionEntity>> = dao.observeSavedCollections()
    val savedCollectionItems: Flow<List<SavedCollectionItemEntity>> = dao.observeSavedCollectionItems()
    val allAssistantSessions: Flow<List<AssistantSessionEntity>> = dao.observeAllAssistantSessions()
    val allAssistantLibraryItems: Flow<List<AssistantLibraryItemEntity>> = dao.observeAllAssistantLibraryItems()
    val revokedRegistryJson: Flow<String> = prefs.revokedRegistryJson
    val deviceChangeRequestsJson: Flow<String> = prefs.deviceChangeRequestsJson
    val activeSessionToken: Flow<String> = prefs.activeSessionToken
    val removalBlockMessage: Flow<String> = prefs.removalBlockMessage
    val userAvatarsJson: Flow<String> = prefs.userAvatarsJson
    val deviceMetadataJson: Flow<String> = prefs.deviceMetadataJson
    val ownerTrashJson: Flow<String> = prefs.ownerTrashJson
    val ownerArchiveJson: Flow<String> = prefs.ownerArchiveJson
    val ownerUserLifecycleJson: Flow<String> = prefs.ownerUserLifecycleJson

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeUser: Flow<UserAccountEntity?> = prefs.activeUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else dao.observeUserById(id)
    }

    suspend fun saveLastRoute(route: String) {
        if (route.isNotBlank()) {
            prefs.setLastRoute(route)
        }
    }

    suspend fun setAppLanguageCode(code: String) {
        prefs.setAppLanguageCode(code)
    }

    suspend fun setIslamicSoundsEnabled(enabled: Boolean) {
        prefs.setIslamicSoundsEnabled(enabled)
    }

    suspend fun setSelectedVoiceIndex(index: Int) {
        prefs.setSelectedVoiceIndex(index)
    }

    suspend fun getSelectedVoiceIndexOnce(): Int = prefs.selectedVoiceIndex.first()

    suspend fun getOrCreateDeviceFingerprintId(persistentOverride: String = ""): String {
        val candidate = persistentOverride.trim()
            .ifBlank { runCatching { persistentDeviceIdProvider?.invoke().orEmpty() }.getOrDefault("").trim() }
        val existing = prefs.deviceFingerprintId.first()
        if (candidate.isNotBlank()) {
            if (existing != candidate) {
                prefs.setDeviceFingerprintId(candidate)
            }
            return candidate
        }
        if (existing.isNotBlank()) return existing
        val generated = "DH-DEV-${UUID.randomUUID().toString().take(12).uppercase(Locale.US)}"
        prefs.setDeviceFingerprintId(generated)
        return generated
    }

    suspend fun markInitialGoogleEmailVerified(email: String) {
        prefs.setInitialGoogleEmailVerified(email)
    }

    /**
     * Permanently disabled: app updates must never reset Owner devices automatically.
     */
    suspend fun runOneTimeOwnerDeviceResetV9IfNeeded(): Boolean = false

    /**
     * Permanently disabled: app updates must never clear bound devices or sessions automatically.
     */
    suspend fun runOneTimeAllDevicesResetV13IfNeeded(): Boolean = false

    private suspend fun clearAllUsersFromAllDevicesInternal(
        actionTitle: String,
        actorName: String,
        actorRole: String
    ) {
        dao.clearAllBoundDeviceIds()
        dao.clearAllApprovedDevices()
        dao.clearAllLoginChallenges()
        prefs.setOwnerDeviceTransferJson("")
        prefs.setActiveUserId(null, credentialsVerified = false)
        prefs.setLastKnownMemberName("")
        dao.insertAuditLog(
            AuditLogEntity(
                action = actionTitle,
                category = "SECURITY_ALERT",
                actorName = actorName,
                actorRole = actorRole,
                targetRef = "ALL_DEVICES",
                details = "Removed all users (including Owner DH-S001) from all bound/approved devices and cleared pending transfer codes so every user registers cleanly on 1st device only. All school & member records preserved."
            )
        )
    }

    /**
     * Permanently disabled: app updates must never reset user devices automatically.
     */
    suspend fun runOneTimeAllDevicesResetV14IfNeeded(): Boolean = false

    /**
     * Manual Owner-only action to unbind ALL users (including Owner) from ALL devices
     * so every account registers its 1st device cleanly.
     */
    suspend fun resetAllUsersFromAllDevicesByOwner(actor: UserAccountEntity): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(
                SecurityException("Wannan aiki na Mai Makaranta (Owner) kaɗai ne. / Only the School Owner can reset all users from all devices.")
            )
        }
        clearAllUsersFromAllDevicesInternal(
            actionTitle = "Owner Reset All Users From All Devices",
            actorName = actor.fullName,
            actorRole = actor.role
        )
        return Result.success(Unit)
    }

    suspend fun getLastRouteOnce(): String = prefs.lastRoute.first()

    suspend fun isPortalCredentialsVerifiedOnce(): Boolean = prefs.portalCredentialsVerified.first()

    suspend fun getActiveUserIdOnce(): Long? = prefs.activeUserId.first()

    suspend fun getAllUsersSync(): List<UserAccountEntity> = dao.getAllUsersSync()

    suspend fun findLocalUserById(id: Long): UserAccountEntity? = dao.getUserById(id)

    suspend fun findLocalUserBySchoolId(rawSchoolId: String): UserAccountEntity? {
        val trimmed = rawSchoolId.trim().uppercase(Locale.US)
        if (trimmed.isBlank()) return null
        return dao.getUserBySchoolIdNo(trimmed)
            ?: trimmed.replace(Regex("\\s+"), "").takeIf { it != trimmed }?.let { dao.getUserBySchoolIdNo(it) }
    }

    /**
     * Mandatory re-authentication policy: saved sessions are NEVER auto-restored.
     * Always clears any previously persisted active session and last route so every
     * app open or re-entry requires a fresh School ID and Password login.
     */
    suspend fun tryRestoreVerifiedSession(
        verifiedGoogleEmail: String = "",
        deviceId: String = ""
    ): UserAccountEntity? {
        prefs.setActiveUserId(null, credentialsVerified = false)
        prefs.setLastRoute("home")
        return null
    }

    /**
     * Merges a single cross-device account fetched from Firestore `/portal_accounts/{schoolIdNo}`
     * into local Room SQLite without deleting existing records or downgrading valid hashes.
     */
    suspend fun upsertPortalAccountFromCloud(
        remote: com.example.data.remote.CloudPortalAccount
    ): UserAccountEntity? {
        val cleanId = remote.schoolIdNo.trim().uppercase(Locale.US)
        if (cleanId.isBlank() || remote.role == UserRole.SUPER_ADMIN.name) return null
        if (cleanId == OWNER_ID || cleanId == LEGACY_OWNER_ID) return null
        val cleanEmail = remote.email.trim().lowercase(Locale.US)
            .ifBlank { "${cleanId.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}@member.darulhikam.local" }
        val existingById = dao.getUserBySchoolIdNo(cleanId)
        val existingByEmail = if (!cleanEmail.endsWith(".local")) {
            dao.getUserByEmail(cleanEmail) ?: dao.getUserByConnectedGoogleEmail(cleanEmail)
        } else {
            dao.getUserByEmail(cleanEmail)
        }
        val existing = existingById ?: existingByEmail?.takeIf { it.isGoogleAuthPlaceholder() || it.schoolIdNo.equals(cleanId, ignoreCase = true) }
        val remoteHasRealHash = isRealPasswordHash(remote.passwordHash, remote.salt)

        return if (existing != null) {
            if (existing.isSingleOwnerAccount()) return existing
            val updated = existing.copy(
                fullName = remote.fullName.ifBlank { existing.fullName },
                email = if (existing.isGoogleAuthPlaceholder()) cleanEmail else existing.email.ifBlank { cleanEmail },
                phone = remote.phone.ifBlank { existing.phone },
                passwordHash = if (remoteHasRealHash) remote.passwordHash else existing.passwordHash,
                salt = if (remoteHasRealHash) remote.salt else existing.salt,
                role = remote.role.ifBlank { existing.role },
                branchId = remote.branchId.coerceAtLeast(1L),
                linkedStudentCodesCsv = remote.linkedStudentCodesCsv.ifBlank { existing.linkedStudentCodesCsv },
                optionalExternalId = remote.optionalExternalId.ifBlank { cleanId },
                schoolIdNo = cleanId,
                classOrDepartment = remote.classOrDepartment.ifBlank { existing.classOrDepartment },
                boundDeviceId = if (remote.boundUid.isBlank() && remote.boundDeviceId.isBlank()) {
                    ""
                } else {
                    remote.boundDeviceId.ifBlank { existing.boundDeviceId }
                },
                connectedGoogleEmail = remote.connectedGoogleEmail.ifBlank { existing.connectedGoogleEmail },
                delegatedPermissionsCsv = remote.delegatedPermissionsCsv,
                canViewReports = remote.canViewReports,
                canEditRecords = remote.canEditRecords,
                canApproveRecords = remote.canApproveRecords,
                canDeleteRecords = remote.canDeleteRecords,
                isActive = remote.activeStatus,
                isOwnerApproved = remote.ownerApproved
            )
            dao.updateUser(updated)
            updated
        } else {
            val created = UserAccountEntity(
                fullName = remote.fullName.ifBlank { "School Member" },
                email = cleanEmail,
                phone = remote.phone,
                passwordHash = if (remoteHasRealHash) remote.passwordHash else "OWNER_REGISTERED",
                salt = if (remoteHasRealHash) remote.salt else "PENDING_RESET",
                role = if (remote.role == UserRole.SUPER_ADMIN.name) UserRole.ADMIN.name else remote.role.ifBlank { UserRole.STUDENT.name },
                branchId = remote.branchId.coerceAtLeast(1L),
                linkedStudentCodesCsv = remote.linkedStudentCodesCsv,
                optionalExternalId = remote.optionalExternalId.ifBlank { cleanId },
                schoolIdNo = cleanId,
                classOrDepartment = remote.classOrDepartment,
                boundDeviceId = remote.boundDeviceId,
                connectedGoogleEmail = remote.connectedGoogleEmail,
                delegatedPermissionsCsv = remote.delegatedPermissionsCsv,
                canViewReports = remote.canViewReports,
                canEditRecords = remote.canEditRecords,
                canApproveRecords = remote.canApproveRecords,
                canDeleteRecords = remote.canDeleteRecords,
                isActive = remote.activeStatus,
                isOwnerApproved = remote.ownerApproved
            )
            val newId = dao.insertUser(created)
            created.copy(id = newId)
        }
    }

    /**
     * Permanently disabled: app updates must never purge users, approvals, or school records.
     */
    suspend fun runOneTimePreLoginV6PurgeIfNeeded(): Boolean = false

    /**
     * Permanently disabled: cloud sync must never trigger a local wipe of users or school records.
     */
    suspend fun forcePurgeLegacyLocallyAfterCloudPurge() {
        // Intentional no-op to protect all accounts, approvals, and school records permanently.
    }

    suspend fun restoreSessionAfterUpdate(user: UserAccountEntity) {
        prefs.setActiveUserId(user.id, credentialsVerified = true)
    }

    suspend fun isLocalSchoolDataEmpty(): Boolean {
        return dao.countStudents() == 0 && dao.countTeachers() == 0 && dao.countPayments() == 0
    }

    suspend fun getUserByEmailSync(email: String): UserAccountEntity? =
        dao.getUserByEmail(email.trim().lowercase(Locale.US))

    suspend fun exportLiveSyncSnapshotJson(): String {
        val base = LiveStateSnapshotCodec.exportSnapshotJson(dao)
        return runCatching {
            val root = org.json.JSONObject(base)
            val requestsJson = prefs.deviceChangeRequestsJson.first()
            if (requestsJson.isNotBlank()) {
                root.put("deviceChangeRequests", org.json.JSONArray(requestsJson))
            }
            val avatarsJson = prefs.userAvatarsJson.first()
            if (avatarsJson.isNotBlank()) {
                root.put("userAvatars", org.json.JSONObject(avatarsJson))
            }
            val metaJson = prefs.deviceMetadataJson.first()
            if (metaJson.isNotBlank()) {
                root.put("deviceMetadata", org.json.JSONObject(metaJson))
            }
            root.toString()
        }.getOrDefault(base)
    }

    suspend fun getUserAvatarsMap(): Map<String, String> =
        UserAvatarCodec.mapFromJson(prefs.userAvatarsJson.first())

    suspend fun getAvatarForUser(user: UserAccountEntity): String =
        UserAvatarCodec.lookupAvatar(
            avatarsMap = getUserAvatarsMap(),
            schoolIdNo = user.schoolIdNo,
            email = user.email,
            connectedGoogleEmail = user.connectedGoogleEmail
        )

    suspend fun saveUserAvatar(
        user: UserAccountEntity,
        avatarDataUrl: String,
        actor: UserAccountEntity = user
    ): Result<String> {
        val clean = avatarDataUrl.trim()
        if (!UserAvatarCodec.isValidAvatarValue(clean)) {
            return Result.failure(IllegalArgumentException(MANDATORY_PHOTO_ERROR_MESSAGE))
        }
        val key = user.schoolIdNo.ifBlank { user.email }.ifBlank { user.connectedGoogleEmail }
        if (key.isBlank()) {
            return Result.failure(IllegalArgumentException("User identifier is missing."))
        }
        val updated = UserAvatarCodec.setAvatar(prefs.userAvatarsJson.first(), key, clean)
        prefs.setUserAvatarsJson(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Profile Photo Updated",
                category = "ACCOUNT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = key,
                details = "Mandatory profile photo verified and saved (${clean.length} bytes encoded)."
            )
        )
        return Result.success(clean)
    }

    suspend fun saveUserAvatarByKeys(
        schoolIdNo: String,
        email: String,
        avatarDataUrl: String
    ): Result<String> {
        val clean = avatarDataUrl.trim()
        if (!UserAvatarCodec.isValidAvatarValue(clean)) {
            return Result.failure(IllegalArgumentException(MANDATORY_PHOTO_ERROR_MESSAGE))
        }
        val key = schoolIdNo.ifBlank { email }
        if (key.isBlank()) {
            return Result.failure(IllegalArgumentException("User identifier is missing."))
        }
        val updated = UserAvatarCodec.setAvatar(prefs.userAvatarsJson.first(), key, clean)
        prefs.setUserAvatarsJson(updated)
        return Result.success(clean)
    }

    suspend fun updateOwnProfileDetails(
        user: UserAccountEntity,
        fullName: String,
        phone: String,
        avatarDataUrl: String
    ): Result<UserAccountEntity> {
        val cleanName = fullName.trim().take(100)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name cannot be empty."))
        }
        val cleanAvatar = avatarDataUrl.trim()
        if (!UserAvatarCodec.isValidAvatarValue(cleanAvatar)) {
            return Result.failure(IllegalArgumentException(MANDATORY_PHOTO_ERROR_MESSAGE))
        }
        val cleanPhone = phone.trim().take(30)
        val avatarResult = saveUserAvatar(user, cleanAvatar, actor = user)
        if (avatarResult.isFailure) {
            return Result.failure(avatarResult.exceptionOrNull() ?: IllegalArgumentException(MANDATORY_PHOTO_ERROR_MESSAGE))
        }
        val updated = user.copy(
            fullName = cleanName,
            phone = cleanPhone
        )
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Profile Details Updated",
                category = "ACCOUNT",
                actorName = updated.fullName,
                actorRole = updated.role,
                targetRef = updated.schoolIdNo.ifBlank { updated.email },
                details = "Updated name/phone and verified mandatory profile photo."
            )
        )
        return Result.success(updated)
    }

    suspend fun submitAccountDeactivationRequest(
        user: UserAccountEntity,
        reason: String
    ): Result<Unit> {
        if (user.isSingleOwnerAccount()) {
            return Result.failure(IllegalStateException("The School Owner account cannot request self-deactivation."))
        }
        val userKey = user.schoolIdNo.ifBlank { user.email }.trim()
        if (userKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Account identifier is missing."))
        }
        val cleanReason = reason.trim().take(240).ifBlank { "User requested account deactivation." }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Account Deactivation Requested",
                category = DEACTIVATION_REQUEST_CATEGORY,
                actorName = user.fullName,
                actorRole = user.role,
                targetRef = userKey,
                details = cleanReason
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Deactivation Request • $userKey",
                message = "${user.fullName} requested account deactivation. Reason: $cleanReason. Review in Owner Command → Manage → Users.",
                category = "SECURITY",
                targetRole = UserRole.SUPER_ADMIN.name
            )
        )
        return Result.success(Unit)
    }

    suspend fun resolveAccountDeactivationRequest(
        userKey: String,
        approve: Boolean,
        actor: UserAccountEntity
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can resolve deactivation requests."))
        }
        val cleanKey = userKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid account identifier."))
        }
        val target = findUserByIdentifier(cleanKey)
        if (approve && target != null) {
            if (target.isSingleOwnerAccount()) {
                return Result.failure(IllegalStateException("Cannot deactivate the School Owner account."))
            }
            dao.updateUser(target.copy(isActive = false, isOwnerApproved = false))
        }
        val resolution = if (approve) "APPROVED_DEACTIVATED" else "DISMISSED"
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Deactivation Request Resolved",
                category = DEACTIVATION_RESOLVED_CATEGORY,
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = cleanKey,
                details = "Status=$resolution${if (target != null) " (${target.fullName})" else ""}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun mergeCloudAvatarsJson(cloudJson: String?) {
        if (cloudJson.isNullOrBlank()) return
        val local = prefs.userAvatarsJson.first()
        val merged = UserAvatarCodec.mergeAvatarMaps(local, cloudJson)
        if (merged != local) {
            prefs.setUserAvatarsJson(merged)
        }
    }

    suspend fun getDeviceMetadataMap(): Map<String, DeviceMetadataRecord> =
        DeviceMetadataRecord.mapFromJson(prefs.deviceMetadataJson.first())

    suspend fun saveDeviceMetadata(record: DeviceMetadataRecord) {
        if (record.deviceId.isBlank()) return
        val updated = DeviceMetadataRecord.upsert(prefs.deviceMetadataJson.first(), record)
        prefs.setDeviceMetadataJson(updated)
    }

    suspend fun mergeCloudDeviceMetadataJson(cloudJson: String?) {
        if (cloudJson.isNullOrBlank()) return
        val local = prefs.deviceMetadataJson.first()
        val merged = DeviceMetadataRecord.mergeJson(local, cloudJson)
        if (merged != local) {
            prefs.setDeviceMetadataJson(merged)
        }
    }

    suspend fun getRevokedRegistry(): RevokedSessionRegistry =
        RevokedSessionRegistry.fromJson(prefs.revokedRegistryJson.first())

    suspend fun clearRemovalBlockMessage() {
        prefs.setRemovalBlockMessage("")
    }

    suspend fun getDeviceChangeRequests(): List<DeviceChangeRequestRecord> =
        DeviceChangeRequestRecord.listFromJson(prefs.deviceChangeRequestsJson.first())

    /**
     * Merges a cloud-published revoked registry into local DataStore and immediately purges
     * any locally cached non-owner user/device/email-capture entries that match the tombstones.
     */
    suspend fun mergeCloudRevokedRegistry(cloudJson: String?): RevokedSessionRegistry {
        val local = getRevokedRegistry()
        if (cloudJson.isNullOrBlank()) return local
        val incoming = RevokedSessionRegistry.fromJson(cloudJson)
        val merged = local.mergeWith(incoming)
        if (merged != local) {
            prefs.setRevokedRegistryJson(merged.toJson())
        }
        val users = dao.observeUsers().first()
        users.forEach { u ->
            if (!u.isSingleOwnerAccount() && merged.isUserRevoked(
                    schoolIdNo = u.schoolIdNo,
                    email = u.email,
                    connectedGoogleEmail = u.connectedGoogleEmail,
                    userId = u.id.toString()
                )
            ) {
                val keys = listOf(u.schoolIdNo, u.email, u.id.toString()).filter { it.isNotBlank() }.distinct()
                keys.forEach { key ->
                    dao.getApprovedDevicesForUser(key).forEach { dev ->
                        dao.deleteChallengesForDevice(dev.deviceId)
                    }
                    dao.deleteApprovedDevicesForUser(key)
                }
                if (u.boundDeviceId.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(u.boundDeviceId)) {
                    dao.deleteChallengesForDevice(u.boundDeviceId)
                    dao.deleteApprovedDeviceById(u.boundDeviceId)
                }
                listOf(u.email, u.connectedGoogleEmail)
                    .map { it.trim().lowercase(Locale.US) }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .forEach { dao.deleteEmailCapturesByEmail(it) }
                dao.deleteNonOwnerUser(u.id, OWNER_EMAIL)
            }
        }
        merged.revokedDeviceIds.forEach { devId ->
            val existingDev = dao.getApprovedDeviceById(devId)
            if (existingDev != null && !existingDev.isRevoked) {
                dao.upsertApprovedDevice(existingDev.copy(isApproved = false, isRevoked = true))
            }
            dao.deleteChallengesForDevice(devId)
        }
        // Honor explicit owner unrevokes (restoredAtByKey > revokedAtByKey) on approved_devices rows
        merged.restoredAtByKey.keys.filter { it.startsWith("device:") }.forEach { key ->
            val devId = key.removePrefix("device:")
            if (merged.isDeviceExplicitlyRestored(devId)) {
                val existingDev = dao.getApprovedDeviceById(devId)
                if (existingDev != null && existingDev.isRevoked) {
                    dao.upsertApprovedDevice(existingDev.copy(isApproved = true, isRevoked = false))
                }
            }
        }
        return merged
    }

    suspend fun mergeCloudDeviceChangeRequests(cloudArrayJson: String?) {
        if (cloudArrayJson.isNullOrBlank()) return
        val local = getDeviceChangeRequests()
        val incoming = DeviceChangeRequestRecord.listFromJson(cloudArrayJson)
        if (incoming.isEmpty()) return
        val mergedById = LinkedHashMap<String, DeviceChangeRequestRecord>()
        (local + incoming).forEach { candidate ->
            val existing = mergedById[candidate.requestId]
            if (existing == null) {
                mergedById[candidate.requestId] = candidate
            } else {
                val winner = when {
                    existing.status != DeviceChangeRequestRecord.STATUS_PENDING &&
                        candidate.status == DeviceChangeRequestRecord.STATUS_PENDING -> existing
                    candidate.status != DeviceChangeRequestRecord.STATUS_PENDING &&
                        existing.status == DeviceChangeRequestRecord.STATUS_PENDING -> candidate
                    candidate.resolvedAt > existing.resolvedAt -> candidate
                    candidate.otpAttempts > existing.otpAttempts -> candidate
                    else -> existing
                }
                mergedById[candidate.requestId] = winner
            }
        }
        val mergedList = mergedById.values.sortedByDescending { it.createdAt }.take(50)
        prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(mergedList))
    }

    suspend fun restoreLiveSyncSnapshotJson(jsonStr: String): Result<Int> {
        val res = LiveStateSnapshotCodec.restoreSnapshotJson(dao, jsonStr, getRevokedRegistry())
        runCatching {
            val root = org.json.JSONObject(jsonStr)
            root.optJSONArray("deviceChangeRequests")?.let { arr ->
                mergeCloudDeviceChangeRequests(arr.toString())
            }
            root.optJSONObject("userAvatars")?.let { obj ->
                mergeCloudAvatarsJson(obj.toString())
            }
            root.optJSONObject("deviceMetadata")?.let { obj ->
                mergeCloudDeviceMetadataJson(obj.toString())
            }
        }
        return res
    }

    // Auth & Accounts
    suspend fun hasAnyUsers(): Boolean = dao.countUsers() > 0

    suspend fun generateNextSchoolIdNo(role: UserRole): String {
        if (role == UserRole.SUPER_ADMIN) return OWNER_ID
        val existingIds = (dao.getAllUserSchoolIds() + dao.getAllStudentCodes())
            .map { it.trim().uppercase(Locale.US) }
        return when (role) {
            UserRole.STUDENT -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-S") && it != OWNER_ID && it != LEGACY_OWNER_ID && it.length >= 8 }
                    .mapNotNull { it.removePrefix("DH-S").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-S%06d", maxNum + 1)
            }
            UserRole.TEACHER -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-T") }
                    .mapNotNull { it.removePrefix("DH-T").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-T%03d", maxNum + 1)
            }
            UserRole.PARENT -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-P") }
                    .mapNotNull { it.removePrefix("DH-P").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-P%03d", maxNum + 1)
            }
            UserRole.GUARDIAN -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-G") }
                    .mapNotNull { it.removePrefix("DH-G").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-G%03d", maxNum + 1)
            }
            UserRole.DIRECTOR -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-D") }
                    .mapNotNull { it.removePrefix("DH-D").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-D%03d", maxNum + 1)
            }
            UserRole.ADMIN -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-A") && !it.startsWith("DH-AM") && !it.startsWith("DH-AC") }
                    .mapNotNull { it.removePrefix("DH-A").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-A%03d", maxNum + 1)
            }
            UserRole.MANAGER -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-M") }
                    .mapNotNull { it.removePrefix("DH-M").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-M%03d", maxNum + 1)
            }
            UserRole.ACADEMIC_MANAGER -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-AM") }
                    .mapNotNull { it.removePrefix("DH-AM").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-AM%03d", maxNum + 1)
            }
            UserRole.ACCOUNTANT -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-AC") || it.startsWith("DH-F") }
                    .mapNotNull {
                        it.removePrefix("DH-AC").removePrefix("DH-F").toIntOrNull()
                    }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-AC%03d", maxNum + 1)
            }
            UserRole.REGISTRAR -> {
                val maxNum = existingIds
                    .filter { it.startsWith("DH-R") }
                    .mapNotNull { it.removePrefix("DH-R").toIntOrNull() }
                    .maxOrNull() ?: 0
                String.format(Locale.US, "DH-R%03d", maxNum + 1)
            }
            UserRole.SUPER_ADMIN -> OWNER_ID
        }
    }

    /**
     * Owner-only account registration (or Owner-delegated Teacher with MANAGE_STUDENTS for Students).
     * Collects complete school profile details and issues a permanent DH-prefixed School ID No.
     * Regular users CANNOT self-register at login.
     */
    suspend fun registerUserByOwner(
        actor: UserAccountEntity,
        fullName: String,
        role: UserRole,
        requestedSchoolIdNo: String = "",
        phone: String = "",
        email: String = "",
        gender: String = "",
        dateOfBirth: String = "",
        homeAddress: String = "",
        classOrDepartment: String = "",
        linkedStudentCodesCsv: String = "",
        password: String,
        branchId: Long = 1L,
        delegatedPermissions: Set<DelegatedPermission> = emptySet()
    ): Result<UserAccountEntity> {
        val isOwnerActor = actor.isSingleOwnerAccount()
        if (!isOwnerActor && role != UserRole.STUDENT) {
            return Result.failure(IllegalStateException("Only the School Owner can issue non-student accounts."))
        }
        if (role == UserRole.SUPER_ADMIN) {
            return Result.failure(IllegalStateException("Only one Owner account is permitted."))
        }
        if (fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name is required."))
        }
        if (isOwnerActor && password.length < 6) {
            return Result.failure(IllegalArgumentException("Owner-issued password must be at least 6 characters."))
        }

        // Item #3: Non-owner registrations (Teacher/Director/Admin) NEVER generate final ID or Password.
        val assignedId = if (isOwnerActor) {
            val cleaned = requestedSchoolIdNo.trim().uppercase(Locale.US)
            if (cleaned.isNotBlank()) {
                if (cleaned.contains("@")) {
                    return Result.failure(IllegalArgumentException("Use a School ID (letters, numbers, '-' or '_'), not an email address."))
                }
                if (!cleaned.matches(SCHOOL_ID_FORMAT_REGEX)) {
                    return Result.failure(IllegalArgumentException("School ID must be 3–40 characters using only letters, numbers, '-' or '_' (no spaces)."))
                }
                cleaned
            } else {
                generateNextSchoolIdNo(role)
            }
        } else {
            "PENDING-${System.currentTimeMillis().toString().takeLast(6)}"
        }
        val existingById = dao.getUserBySchoolIdNo(assignedId)
        if (existingById != null) {
            return Result.failure(IllegalStateException("School ID $assignedId is already registered."))
        }
        val resolvedEmail = email.trim().lowercase(Locale.US)
            .ifBlank { "${assignedId.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}@member.darulhikam.local" }
        val isRealEmail = !resolvedEmail.endsWith(".local")
        val existingByEmail = dao.getUserByEmail(resolvedEmail)
        val existingByGoogleEmail = if (isRealEmail) dao.getUserByConnectedGoogleEmail(resolvedEmail) else null
        val emailOwnerRow = existingByEmail ?: existingByGoogleEmail
        val canMergeGooglePlaceholder = emailOwnerRow != null &&
            emailOwnerRow.isGoogleAuthPlaceholder() &&
            !emailOwnerRow.isSingleOwnerAccount()
        if (emailOwnerRow != null && !canMergeGooglePlaceholder) {
            if (isRealEmail || (emailOwnerRow.schoolIdNo.isNotBlank() && emailOwnerRow.isOwnerApproved)) {
                return Result.failure(
                    IllegalStateException("Wannan email wani ya riga ka dashi — kowane email asusu 1 ne kawai. (This email is already registered to another account.)")
                )
            }
        }

        val salt = if (isOwnerActor) PasswordHasher.generateSalt() else ""
        val hash = if (isOwnerActor) PasswordHasher.hashPassword(password, salt) else AWAITING_OWNER_CREDENTIALS
        val encryptedVaultPass = if (isOwnerActor) OwnerCredentialVault.encryptForOwner(password) else ""
        val grantedPerms = if (isOwnerActor) delegatedPermissions else emptySet()
        val permsCsv = DelegatedPermission.toCsv(grantedPerms)

        // Item #2: Owner registrations are IMMEDIATELY active and approved for instant sign-in.
        val account = UserAccountEntity(
            fullName = fullName.trim(),
            email = resolvedEmail,
            phone = phone.trim(),
            passwordHash = hash,
            salt = salt,
            role = role.name,
            branchId = branchId,
            linkedStudentCodesCsv = linkedStudentCodesCsv.trim().uppercase(Locale.US)
                .ifBlank { if (isOwnerActor && role == UserRole.STUDENT) assignedId else "" },
            optionalExternalId = assignedId,
            schoolIdNo = assignedId,
            gender = gender.trim(),
            dateOfBirth = dateOfBirth.trim(),
            homeAddress = homeAddress.trim(),
            classOrDepartment = classOrDepartment.trim(),
            connectedGoogleEmail = if (email.contains("@") && !resolvedEmail.endsWith(".local")) resolvedEmail else "",
            connectedFacebookId = "",
            delegatedPermissionsCsv = permsCsv,
            canViewReports = DelegatedPermission.VIEW_REPORTS in grantedPerms,
            canEditRecords = DelegatedPermission.EDIT_PROFILES in grantedPerms || DelegatedPermission.MANAGE_STUDENTS in grantedPerms,
            canApproveRecords = DelegatedPermission.MANAGE_EXAMS in grantedPerms || DelegatedPermission.MANAGE_STUDENTS in grantedPerms,
            canDeleteRecords = DelegatedPermission.DELETE_RECORDS in grantedPerms,
            isActive = true,
            isOwnerApproved = isOwnerActor,
            ownerEncryptedPassword = encryptedVaultPass
        )
        val mergeTarget = existingByEmail ?: existingByGoogleEmail?.takeIf { canMergeGooglePlaceholder }
        val saved = if (mergeTarget != null) {
            val merged = account.copy(id = mergeTarget.id)
            dao.updateUser(merged)
            merged
        } else {
            val id = dao.insertUser(account)
            account.copy(id = id)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = if (isOwnerActor) "Member Registered & Activated by Owner" else "Student Submitted (Awaiting Owner ID & Password)",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = assignedId,
                details = if (isOwnerActor) {
                    "Registered ${saved.fullName} (${role.label}) — awaiting Owner handover of login details"
                } else {
                    "Submitted by ${actor.fullName}; awaits Owner confirmation and credential issuance"
                }
            )
        )
        // Item #4: NEVER include ID or password inside user-facing registration notifications!
        if (isOwnerActor) {
            dao.insertNotification(
                NotificationEntity(
                    title = "An gama rijista • Registration Complete",
                    message = "An gama muku rijista a DH 01 (${saved.fullName}). Yanzu ku nemi bayanan shigarku (ID da Password) daga wurin Owner.",
                    category = "REGISTRATION",
                    targetRole = role.name
                )
            )
        }
        return Result.success(saved)
    }

    suspend fun approvePendingRegistrationWithCredentials(
        actor: UserAccountEntity,
        target: UserAccountEntity,
        newSchoolIdNo: String,
        newPassword: String
    ): Result<UserAccountEntity> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(IllegalStateException("Only the School Owner can issue login IDs and passwords."))
        }
        val cleanId = newSchoolIdNo.trim().uppercase(Locale.US)
        if (cleanId.isBlank() || newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Provide an ID and password (6+ characters)."))
        }
        if (cleanId.contains("@") || !cleanId.matches(SCHOOL_ID_FORMAT_REGEX)) {
            return Result.failure(IllegalArgumentException("School ID must be 3–40 characters using only letters, numbers, '-' or '_' (no spaces or '@')."))
        }
        val collision = dao.getUserBySchoolIdNo(cleanId)
        if (collision != null && collision.id != target.id) {
            return Result.failure(IllegalStateException("ID $cleanId is already assigned to another member."))
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val encryptedVaultPass = OwnerCredentialVault.encryptForOwner(newPassword)
        val updated = target.copy(
            schoolIdNo = cleanId,
            optionalExternalId = cleanId,
            passwordHash = newHash,
            salt = newSalt,
            isActive = true,
            isOwnerApproved = true,
            ownerEncryptedPassword = encryptedVaultPass
        )
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Issued Credentials",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = cleanId,
                details = "Approved ${target.fullName} for immediate sign-in"
            )
        )
        return Result.success(updated)
    }

    suspend fun captureEmailSignInMetadata(
        email: String,
        displayName: String,
        photoUrl: String,
        deviceId: String,
        deviceModel: String,
        osVersion: String,
        locationLabel: String,
        timeZoneId: String,
        linkedSchoolIdNo: String = ""
    ) {
        if (email.isBlank()) return
        val existing = dao.findLatestCaptureByEmail(email)
        val stamp = dateTimeFormatter.format(Date())
        if (existing == null || existing.deviceId != deviceId || linkedSchoolIdNo.isNotBlank()) {
            dao.insertEmailSignInCapture(
                EmailSignInCaptureEntity(
                    id = existing?.id ?: 0L,
                    email = email.trim().lowercase(Locale.US),
                    displayName = displayName.trim().ifBlank { existing?.displayName.orEmpty() },
                    photoUrl = photoUrl.ifBlank { existing?.photoUrl.orEmpty() },
                    linkedSchoolIdNo = linkedSchoolIdNo.ifBlank { existing?.linkedSchoolIdNo.orEmpty() },
                    deviceId = deviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    timeZoneId = timeZoneId,
                    capturedDateLabel = stamp
                )
            )
        }
    }

    private suspend fun logFalseOrFailedLoginAttempt(
        attemptedId: String,
        reason: String,
        deviceId: String = "",
        deviceModel: String = "",
        osVersion: String = "",
        locationLabel: String = "",
        matchedName: String = "",
        matchedFatherName: String = "",
        matchedDob: String = "",
        autoBlockDevice: Boolean = false
    ) {
        val safeAttempt = attemptedId.trim().take(64).ifBlank { "(blank)" }
        val stamp = dateTimeFormatter.format(Date())
        val resolvedDevLabel = buildString {
            append(deviceModel.ifBlank { "Unknown Device" })
            if (osVersion.isNotBlank()) append(" ($osVersion)")
        }
        val extraInfo = buildString {
            append("Blocked at $stamp — $reason")
            append(" | Device: $resolvedDevLabel")
            if (deviceId.isNotBlank()) append(" | DevID: $deviceId")
            if (locationLabel.isNotBlank()) append(" | Location: $locationLabel")
            if (matchedName.isNotBlank()) append(" | Name: $matchedName")
            if (matchedFatherName.isNotBlank()) append(" | Father: $matchedFatherName")
            if (matchedDob.isNotBlank()) append(" | DOB: $matchedDob")
        }
        if (deviceId.isNotBlank()) {
            val existingDev = dao.getApprovedDeviceById(deviceId)
            val locNote = locationLabel.ifBlank { "Location unavailable" }
            if (existingDev == null) {
                dao.upsertApprovedDevice(
                    ApprovedDeviceEntity(
                        deviceId = deviceId,
                        deviceName = resolvedDevLabel,
                        assignedUserId = safeAttempt,
                        assignedUserName = matchedName.ifBlank { "Failed / Fake Attempt" },
                        assignedRole = if (autoBlockDevice) "BLOCKED_ATTEMPT" else "UNVERIFIED",
                        isApproved = false,
                        isRevoked = autoBlockDevice,
                        approvedBy = "Location: $locNote | $reason",
                        lastSeenLabel = "$stamp • $locNote"
                    )
                )
            } else if (!existingDev.isApproved) {
                dao.updateApprovedDevice(
                    existingDev.copy(
                        deviceName = resolvedDevLabel,
                        assignedUserId = safeAttempt,
                        assignedUserName = matchedName.ifBlank { existingDev.assignedUserName },
                        isRevoked = existingDev.isRevoked || autoBlockDevice,
                        approvedBy = "Location: $locNote | $reason",
                        lastSeenLabel = "$stamp • $locNote"
                    )
                )
            }
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Unauthorized / False Login Attempt",
                category = "SECURITY_ALERT",
                actorName = matchedName.ifBlank { "Unverified Visitor" },
                actorRole = "UNREGISTERED",
                targetRef = "$safeAttempt${if (deviceId.isNotBlank()) " [$deviceId]" else ""}",
                details = extraInfo
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Security Alert: Tracked Login Attempt",
                message = "Blocked '$safeAttempt' ($reason) on $resolvedDevLabel • ${locationLabel.ifBlank { "Unknown location" }} at $stamp.",
                category = "SECURITY",
                targetRole = UserRole.SUPER_ADMIN.name
            )
        )
    }

    suspend fun recordScreenCaptureAttempt(actorName: String, actorRole: String, screenName: String) {
        val stamp = dateTimeFormatter.format(Date())
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Blocked Screen Capture Attempt",
                category = "SECURITY_ALERT",
                actorName = actorName.ifBlank { "Portal User" },
                actorRole = actorRole.ifBlank { "USER" },
                targetRef = screenName,
                details = "Attempted screenshot or screen capture on protected content at $stamp"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Certificate Protection Alert",
                message = "Blocked screenshot/capture attempt by $actorName on $screenName at $stamp.",
                category = "SECURITY",
                targetRole = UserRole.SUPER_ADMIN.name
            )
        )
    }

    /**
     * Strict 2-Field ID + Password Portal Sign-In.
     * - Owner signs in with DH-S001 (or legacy DH-S01 / darulhikmati01@gmail.com) + fixed Owner Password.
     * - Strict 1 Email = 1 Account AND 1 Device = 1 Account (INCLUDING Owner — first device wins!).
     * - Every successful & failed login captures device name, model, OS, and location for Owner review & blocking.
     */
    suspend fun signIn(
        schoolIdOrOwnerIdentifier: String,
        password: String,
        verifiedGoogleEmail: String = "",
        deviceId: String = "",
        deviceModel: String = "",
        osVersion: String = "",
        locationLabel: String = ""
    ): Result<UserAccountEntity> {
        val cleanInput = schoolIdOrOwnerIdentifier.trim()
        if (cleanInput.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("School ID and Password are required."))
        }
        val resolvedDeviceId = deviceId.ifBlank { getOrCreateDeviceFingerprintId() }
        val resolvedDevLabel = buildString {
            append(deviceModel.ifBlank { "Android Device" })
            if (osVersion.isNotBlank()) append(" ($osVersion)")
        }
        val stamp = dateTimeFormatter.format(Date())
        val locNote = locationLabel.ifBlank { "Location unavailable" }

        // Check persistent revoked-session registry first (immediate rejection for removed accounts/devices)
        val revokedRegistry = getRevokedRegistry()
        if (revokedRegistry.isDeviceRevoked(resolvedDeviceId)) {
            return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
        }
        val cleanInputLower = cleanInput.lowercase(Locale.US)
        val cleanInputUpper = cleanInput.uppercase(Locale.US).replace(Regex("\\s+"), "")
        val cleanGooglePreCheck = verifiedGoogleEmail.trim().lowercase(Locale.US)
        val activeLangCode = prefs.appLanguageCode.first()
        val isOwnerLiteral = cleanInput.equals(OWNER_EMAIL, ignoreCase = true) ||
            cleanInput.equals(OWNER_ID, ignoreCase = true) ||
            cleanInput.equals(LEGACY_OWNER_ID, ignoreCase = true)
        if (!isOwnerLiteral) {
            if (cleanGooglePreCheck.isNotBlank() && revokedRegistry.isEmailRevoked(cleanGooglePreCheck)) {
                return Result.failure(IllegalStateException(emailSuspendedMessage(activeLangCode)))
            }
            if (cleanInputLower.contains("@") && revokedRegistry.isEmailRevoked(cleanInputLower)) {
                return Result.failure(IllegalStateException(emailSuspendedMessage(activeLangCode)))
            }
            if (revokedRegistry.isUserRevoked(schoolIdNo = cleanInputUpper, email = "") ||
                revokedRegistry.isUserRevoked(schoolIdNo = "", email = cleanInputLower)
            ) {
                return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
            }
        }

        // Check if this device has already been blocked/revoked by the Owner
        val existingDeviceRecord = dao.getApprovedDeviceById(resolvedDeviceId)
        if (existingDeviceRecord != null && existingDeviceRecord.isRevoked) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanInput,
                reason = "Blocked device attempted sign-in",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                autoBlockDevice = true
            )
            return Result.failure(
                IllegalStateException("An toshe wannan waya (device blocked by Owner). Tuntuɓi Owner don ƙarin bayani.")
            )
        }

        val cleanGoogle = verifiedGoogleEmail.trim().lowercase(Locale.US)
        val isOwnerInput = cleanInput.equals(OWNER_EMAIL, ignoreCase = true) ||
            cleanInput.equals(OWNER_ID, ignoreCase = true) ||
            cleanInput.equals(LEGACY_OWNER_ID, ignoreCase = true)

        val user = if (isOwnerInput) {
            dao.getUserByEmail(OWNER_EMAIL)
                ?: dao.getUserBySchoolIdNo(OWNER_ID)
                ?: dao.getUserBySchoolIdNo(LEGACY_OWNER_ID)
        } else {
            if (cleanInput.contains("@")) {
                logFalseOrFailedLoginAttempt(
                    attemptedId = cleanInput,
                    reason = "Rejected raw email login — ID required",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel
                )
                return Result.failure(
                    IllegalArgumentException("Email login is disabled. Use your Owner-issued School ID. This attempt has been recorded.")
                )
            }
            val normalizedUpper = cleanInput.uppercase(Locale.US)
            dao.getUserBySchoolIdNo(normalizedUpper)
                ?: normalizedUpper.replace(Regex("\\s+"), "").takeIf { it != normalizedUpper }?.let { dao.getUserBySchoolIdNo(it) }
        } ?: run {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanInput,
                reason = "ID not registered by Owner",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel
            )
            return Result.failure(
                IllegalArgumentException("Account not found: this School ID is not registered by the School Owner. Attempt logged.")
            )
        }

        if (!user.isSingleOwnerAccount()) {
            if (revokedRegistry.isEmailRevoked(user.email) || revokedRegistry.isEmailRevoked(user.connectedGoogleEmail)) {
                return Result.failure(IllegalStateException(emailSuspendedMessage(activeLangCode)))
            }
            if (revokedRegistry.isUserRevoked(
                    schoolIdNo = user.schoolIdNo,
                    email = user.email,
                    connectedGoogleEmail = user.connectedGoogleEmail,
                    userId = user.id.toString()
                )
            ) {
                return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
            }
        }

        // Block login while Teacher/Staff registration awaits Owner ID + Password approval
        if (user.passwordHash == AWAITING_OWNER_CREDENTIALS) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanInput,
                reason = "Pending Owner approval and credential issuance",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = user.fullName,
                matchedFatherName = user.fatherName,
                matchedDob = user.dateOfBirth
            )
            return Result.failure(
                IllegalStateException("Account not activated yet. Awaiting School Owner approval and password issuance.")
            )
        }

        var resolvedUser = user
        if (isOwnerInput || resolvedUser.isSingleOwnerAccount()) {
            // Normalize Owner account ID to DH-S001 and ensure fixed PBKDF2 hash is always active
            if (resolvedUser.schoolIdNo != OWNER_ID ||
                resolvedUser.optionalExternalId != OWNER_ID ||
                resolvedUser.passwordHash == OWNER_CLAIM_PENDING ||
                resolvedUser.passwordHash == "GOOGLE_AUTH" ||
                resolvedUser.passwordHash != OWNER_FIXED_PASSWORD_HASH ||
                resolvedUser.salt != OWNER_FIXED_PASSWORD_SALT
            ) {
                resolvedUser = resolvedUser.copy(
                    role = UserRole.SUPER_ADMIN.name,
                    schoolIdNo = OWNER_ID,
                    optionalExternalId = OWNER_ID,
                    passwordHash = OWNER_FIXED_PASSWORD_HASH,
                    salt = OWNER_FIXED_PASSWORD_SALT,
                    connectedGoogleEmail = resolvedUser.connectedGoogleEmail.ifBlank { OWNER_EMAIL },
                    delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries),
                    canViewReports = true,
                    canEditRecords = true,
                    canApproveRecords = true,
                    canDeleteRecords = true,
                    isActive = true,
                    isOwnerApproved = true
                )
                dao.updateUser(resolvedUser)
            }
            if (!PasswordHasher.verifyPassword(password, OWNER_FIXED_PASSWORD_SALT, OWNER_FIXED_PASSWORD_HASH)) {
                logFalseOrFailedLoginAttempt(
                    attemptedId = OWNER_ID,
                    reason = "Wrong Owner password entered",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    matchedName = resolvedUser.fullName
                )
                return Result.failure(IllegalArgumentException("Incorrect password. This failed attempt has been recorded."))
            }
        } else if (user.passwordHash == "GOOGLE_AUTH" || user.passwordHash == "OWNER_REGISTERED" || !isRealPasswordHash(user.passwordHash, user.salt)) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanInput,
                reason = "Account password not yet issued or synced by Owner",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = user.fullName,
                matchedFatherName = user.fatherName,
                matchedDob = user.dateOfBirth
            )
            return Result.failure(
                IllegalStateException("This account's password has not been issued or synced yet. Contact the School Owner to set or reset your password.")
            )
        } else {
            if (!PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)) {
                logFalseOrFailedLoginAttempt(
                    attemptedId = user.schoolIdNo.ifBlank { cleanInput },
                    reason = "Wrong password entered",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    matchedName = user.fullName,
                    matchedFatherName = user.fatherName,
                    matchedDob = user.dateOfBirth
                )
                return Result.failure(IllegalArgumentException("Incorrect password. This failed attempt has been recorded."))
            }
            if (user.ownerEncryptedPassword.isBlank()) {
                val backfilled = OwnerCredentialVault.encryptForOwner(password)
                if (backfilled.isNotBlank()) {
                    resolvedUser = user.copy(ownerEncryptedPassword = backfilled)
                    dao.updateUser(resolvedUser)
                }
            }
        }

        if (!resolvedUser.isActive) {
            logFalseOrFailedLoginAttempt(
                attemptedId = resolvedUser.schoolIdNo,
                reason = "Suspended/deactivated account attempt",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = resolvedUser.fullName,
                matchedFatherName = resolvedUser.fatherName,
                matchedDob = resolvedUser.dateOfBirth
            )
            return Result.failure(IllegalStateException("This account has been suspended by the School Owner."))
        }

        if (!resolvedUser.isSingleOwnerAccount() && !resolvedUser.isOwnerApproved) {
            logFalseOrFailedLoginAttempt(
                attemptedId = resolvedUser.schoolIdNo,
                reason = "Account not yet activated/approved by Owner",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = resolvedUser.fullName,
                matchedFatherName = resolvedUser.fatherName,
                matchedDob = resolvedUser.dateOfBirth
            )
            return Result.failure(IllegalStateException("Account is not activated yet. Contact the School Owner for approval."))
        }

        // Strict 1 Email = 1 Account check (non-Owner Google linking)
        // Safely retire an unapproved, ID-less GOOGLE_AUTH placeholder created by Layer 1 Google Sign-In
        // so it does NOT lock out a legitimately registered member logging in with their School ID + Password.
        if (!resolvedUser.isSingleOwnerAccount() && cleanGoogle.isNotBlank()) {
            val otherWithEmail = dao.getUserByConnectedGoogleEmail(cleanGoogle) ?: dao.getUserByEmail(cleanGoogle)
            if (otherWithEmail != null && otherWithEmail.id != resolvedUser.id) {
                if (otherWithEmail.isGoogleAuthPlaceholder()) {
                    dao.deleteNonOwnerUser(otherWithEmail.id, OWNER_EMAIL)
                } else {
                    logFalseOrFailedLoginAttempt(
                        attemptedId = cleanInput,
                        reason = "Duplicate email already bound to another account",
                        deviceId = resolvedDeviceId,
                        deviceModel = deviceModel,
                        osVersion = osVersion,
                        locationLabel = locationLabel,
                        matchedName = resolvedUser.fullName
                    )
                    return Result.failure(
                        IllegalStateException("Wannan email wani ya riga ka dashi — kowane email asusu 1 ne kawai. (This Google email is already linked to another registered account.)")
                    )
                }
            }
            if (resolvedUser.connectedGoogleEmail.isNotBlank() &&
                !resolvedUser.connectedGoogleEmail.equals(cleanGoogle, ignoreCase = true)
            ) {
                logFalseOrFailedLoginAttempt(
                    attemptedId = cleanInput,
                    reason = "Mismatched Google email for ID",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    matchedName = resolvedUser.fullName
                )
                return Result.failure(IllegalStateException("This ID is locked to a different Google email address."))
            }
        }

        // Device authorization: single-device default (1:1) OR Owner-granted multi-device policy ("MULTI:2..5").
        val isMultiPolicy = UserDevicePolicyHelper.isMultiDevicePolicy(resolvedUser.boundDeviceId)
        val maxAllowedDevices = UserDevicePolicyHelper.parseMaxDevices(resolvedUser.boundDeviceId)
        val userDeviceKey = resolvedUser.schoolIdNo.ifBlank { resolvedUser.email }
        if (isMultiPolicy) {
            val activeUserDevices = dao.getApprovedDevicesForUser(userDeviceKey)
                .filter { it.isApproved && !it.isRevoked }
            val alreadyAuthorized = activeUserDevices.any { it.deviceId == resolvedDeviceId }
            if (!alreadyAuthorized && activeUserDevices.size >= maxAllowedDevices) {
                logFalseOrFailedLoginAttempt(
                    attemptedId = userDeviceKey.ifBlank { cleanInput },
                    reason = "Blocked device login — multi-device limit reached ($maxAllowedDevices)",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    matchedName = resolvedUser.fullName,
                    matchedFatherName = resolvedUser.fatherName,
                    matchedDob = resolvedUser.dateOfBirth,
                    autoBlockDevice = false
                )
                return Result.failure(
                    IllegalStateException("Multi-device limit reached (${activeUserDevices.size}/$maxAllowedDevices active devices registered). Contact the School Owner to revoke an old device or increase your device limit.")
                )
            }
        } else if (resolvedUser.boundDeviceId.isNotBlank() && resolvedUser.boundDeviceId != resolvedDeviceId) {
            logFalseOrFailedLoginAttempt(
                attemptedId = userDeviceKey.ifBlank { cleanInput },
                reason = "Blocked unregistered device login — 1st device already registered",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = resolvedUser.fullName,
                matchedFatherName = resolvedUser.fatherName,
                matchedDob = resolvedUser.dateOfBirth,
                autoBlockDevice = false
            )
            return Result.failure(
                IllegalStateException(DEVICE_NOT_REGISTERED_MESSAGE)
            )
        }
        // Also for Owner, check active approved owner device table in case boundDeviceId wasn't set yet
        if (resolvedUser.isSingleOwnerAccount() && resolvedUser.boundDeviceId.isBlank()) {
            val existingOwnerDevices = dao.getActiveOwnerDevices().sortedBy { it.createdAt }
            val firstOwnerDev = existingOwnerDevices.firstOrNull()
            if (firstOwnerDev != null && firstOwnerDev.deviceId != resolvedDeviceId) {
                // Lock Owner to the 1st device automatically and block the 2nd device!
                resolvedUser = resolvedUser.copy(boundDeviceId = firstOwnerDev.deviceId)
                dao.updateUser(resolvedUser)
                logFalseOrFailedLoginAttempt(
                    attemptedId = OWNER_ID,
                    reason = "Blocked 2nd Owner device login — 1st Owner device wins",
                    deviceId = resolvedDeviceId,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    locationLabel = locationLabel,
                    matchedName = resolvedUser.fullName,
                    autoBlockDevice = true
                )
                return Result.failure(
                    IllegalStateException(DEVICE_NOT_REGISTERED_MESSAGE)
                )
            }
        }
        // Strict 1 Device = 1 Account across ALL roles (including Owner!)
        val otherOnDevice = if (UserDevicePolicyHelper.isMultiDevicePolicy(resolvedDeviceId)) {
            null
        } else {
            dao.getUserByBoundDeviceId(resolvedDeviceId)
        }
        if (otherOnDevice != null && otherOnDevice.id != resolvedUser.id) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanInput,
                reason = "Device already bound to another account",
                deviceId = resolvedDeviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                locationLabel = locationLabel,
                matchedName = resolvedUser.fullName
            )
            return Result.failure(
                IllegalStateException("Wannan waya tana da wani asusu riga. (This device is already registered to another account. Contact the School Owner to clear device lock if needed.)")
            )
        }

        // Bind first device & Google email if not bound yet (never overwrite MULTI:<n> policy)
        val nextBoundDevice = if (isMultiPolicy) {
            resolvedUser.boundDeviceId
        } else {
            resolvedUser.boundDeviceId.ifBlank { resolvedDeviceId }
        }
        val nextGoogleEmail = resolvedUser.connectedGoogleEmail.ifBlank { cleanGoogle }
        if (nextBoundDevice != resolvedUser.boundDeviceId || nextGoogleEmail != resolvedUser.connectedGoogleEmail) {
            resolvedUser = resolvedUser.copy(
                boundDeviceId = nextBoundDevice,
                connectedGoogleEmail = nextGoogleEmail
            )
            dao.updateUser(resolvedUser)
        }

        // Always record/update the authenticated device with full telemetry & location for Owner visibility
        // Preserve original createdAt so the first registered device timestamp is never overwritten.
        val defaultApprovalNote = if (isMultiPolicy) {
            "Multi-Device Authorized (Max $maxAllowedDevices) • Location: $locNote"
        } else {
            "1st Registered Device • Location: $locNote"
        }
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = resolvedDeviceId,
                deviceName = resolvedDevLabel,
                assignedUserId = userDeviceKey,
                assignedUserName = resolvedUser.fullName,
                assignedRole = resolvedUser.role,
                isApproved = true,
                isRevoked = false,
                approvedBy = existingDeviceRecord?.approvedBy?.ifBlank { defaultApprovalNote }
                    ?: defaultApprovalNote,
                lastSeenLabel = "$stamp • $locNote",
                createdAt = existingDeviceRecord?.createdAt ?: System.currentTimeMillis()
            )
        )

        prefs.setActiveUserId(resolvedUser.id, credentialsVerified = true)
        prefs.setActiveSessionToken(UUID.randomUUID().toString())
        prefs.setRemovalBlockMessage("")
        prefs.setLastKnownMemberName(resolvedUser.fullName)
        if (cleanGoogle.isNotBlank()) {
            prefs.setInitialGoogleEmailVerified(cleanGoogle)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Portal ID Sign In",
                category = "SECURITY",
                actorName = resolvedUser.fullName,
                actorRole = resolvedUser.role,
                targetRef = resolvedUser.schoolIdNo.ifBlank { resolvedUser.email },
                details = "Authenticated on $resolvedDevLabel | DevID: $resolvedDeviceId | Location: $locNote"
            )
        )
        return Result.success(resolvedUser)
    }

    suspend fun createOwnerDeviceChallenge(
        requestingDeviceId: String,
        requestingDeviceName: String,
        requestingOsVersion: String,
        locationLabel: String
    ): LoginChallengeEntity {
        val rng = java.security.SecureRandom()
        val expected = String.format(Locale.US, "%02d", 10 + rng.nextInt(90))
        val decoys = mutableSetOf(expected)
        while (decoys.size < 3) {
            decoys.add(String.format(Locale.US, "%02d", 10 + rng.nextInt(90)))
        }
        val challenge = LoginChallengeEntity(
            challengeId = "CHL-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            requestingDeviceId = requestingDeviceId,
            requestingDeviceName = requestingDeviceName.ifBlank { "New Owner Device" },
            requestingOsVersion = requestingOsVersion,
            locationLabel = locationLabel,
            expectedCode = expected,
            candidateCodesCsv = decoys.shuffled(rng).joinToString(","),
            status = "PENDING"
        )
        dao.upsertLoginChallenge(challenge)
        return challenge
    }

    suspend fun respondToOwnerDeviceChallenge(
        challenge: LoginChallengeEntity,
        selectedCode: String
    ): Result<Boolean> {
        val approved = selectedCode.trim() == challenge.expectedCode.trim()
        dao.resolveLoginChallenge(
            challengeId = challenge.challengeId,
            status = if (approved) "APPROVED" else "DENIED",
            resolvedAt = System.currentTimeMillis()
        )
        if (approved) {
            val activeOwnerCount = dao.countActiveOwnerDevices()
            if (activeOwnerCount < MAX_OWNER_DEVICES) {
                dao.upsertApprovedDevice(
                    ApprovedDeviceEntity(
                        deviceId = challenge.requestingDeviceId,
                        deviceName = challenge.requestingDeviceName,
                        assignedUserId = OWNER_ID,
                        assignedUserName = "DH Owner",
                        assignedRole = UserRole.SUPER_ADMIN.name,
                        isApproved = true,
                        isRevoked = false,
                        approvedBy = "Approved via 2-Digit Challenge",
                        lastSeenLabel = dateTimeFormatter.format(Date())
                    )
                )
            }
            return Result.success(true)
        }
        return Result.success(false)
    }

    suspend fun changeOwnerPassword(
        actor: UserAccountEntity,
        newPassword: String
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(IllegalStateException("Only the School Owner can manage the Owner password."))
        }
        return Result.failure(
            IllegalStateException("Owner login details ($OWNER_ID) are permanently fixed and cannot be changed.")
        )
    }

    suspend fun verifyOwnerEmergencyRecovery(recoveryInput: String): Boolean {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("dh_owner_recovery_v1:${recoveryInput.trim()}".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return digest == OWNER_RECOVERY_SHA256
    }

    suspend fun recoverOwnerPasswordAndTrustCurrentDevice(
        recoveryInput: String,
        deviceId: String,
        deviceModel: String,
        verifiedGoogleEmail: String = ""
    ): Result<UserAccountEntity> {
        if (!verifiedGoogleEmail.trim().equals(OWNER_EMAIL, ignoreCase = true)) {
            logFalseOrFailedLoginAttempt(
                attemptedId = OWNER_ID,
                reason = "Non-Owner attempted Owner emergency recovery",
                deviceId = deviceId,
                deviceModel = deviceModel,
                osVersion = "",
                locationLabel = ""
            )
            return Result.failure(
                SecurityException("Wannan sashe na Mai Makaranta (Owner) kaɗai ne. / Forgot password or lost primary device recovery is strictly for the School Owner only.")
            )
        }
        if (!verifyOwnerEmergencyRecovery(recoveryInput)) {
            logFalseOrFailedLoginAttempt(OWNER_ID, "Invalid emergency recovery passphrase", deviceId, deviceModel, "", "")
            return Result.failure(IllegalArgumentException("Invalid recovery code. Attempt logged."))
        }
        val owner = dao.getUserByEmail(OWNER_EMAIL)
            ?: dao.getUserBySchoolIdNo(OWNER_ID)
            ?: dao.getUserBySchoolIdNo(LEGACY_OWNER_ID)
            ?: return Result.failure(IllegalStateException("Owner account record not found."))
        val updated = owner.copy(
            schoolIdNo = OWNER_ID,
            optionalExternalId = OWNER_ID,
            passwordHash = OWNER_FIXED_PASSWORD_HASH,
            salt = OWNER_FIXED_PASSWORD_SALT,
            boundDeviceId = deviceId,
            isActive = true,
            isOwnerApproved = true
        )
        dao.updateUser(updated)
        dao.clearAllOwnerApprovedDevices()
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = deviceId,
                deviceName = deviceModel.ifBlank { "Recovered Owner Device" },
                assignedUserId = OWNER_ID,
                assignedUserName = updated.fullName,
                assignedRole = UserRole.SUPER_ADMIN.name,
                isApproved = true,
                isRevoked = false,
                approvedBy = "Emergency Recovery (Owner Single Device)",
                lastSeenLabel = dateTimeFormatter.format(Date())
            )
        )
        prefs.setActiveUserId(updated.id, credentialsVerified = true)
        prefs.setLastKnownMemberName(updated.fullName)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Emergency Device Recovery Completed",
                category = "SECURITY_ALERT",
                actorName = updated.fullName,
                actorRole = updated.role,
                targetRef = OWNER_ID,
                details = "Owner recovered primary device access (fixed Owner credentials kept) on $deviceModel"
            )
        )
        return Result.success(updated)
    }

    data class GeneratedTransferBundle(
        val rawCode: String,
        val record: DeviceTransferHelper.OwnerDeviceTransferRecord,
        val recordJson: String
    )

    data class CompletedTransferBundle(
        val owner: UserAccountEntity,
        val updatedRecord: DeviceTransferHelper.OwnerDeviceTransferRecord,
        val updatedRecordJson: String
    )

    /**
     * Device 1 (Owner-only): Generate a one-time 6-digit transfer code valid for 10 minutes.
     * Stores only the salted SHA-256 hash in preferences/Firestore — raw code stays in memory only.
     */
    suspend fun generateOwnerDeviceTransferCode(
        actor: UserAccountEntity,
        deviceId: String,
        deviceModel: String,
        osVersion: String
    ): Result<GeneratedTransferBundle> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(
                SecurityException("Wannan aikin transfer na Mai Makaranta (Owner) kaɗai ne. / Device-to-device transfer is strictly for the School Owner only.")
            )
        }
        val devLabel = buildString {
            append(deviceModel.ifBlank { "Owner Device 1" })
            if (osVersion.isNotBlank()) append(" ($osVersion)")
        }
        val rawCode = DeviceTransferHelper.generateSixDigitCode()
        val record = DeviceTransferHelper.createPendingRecord(
            sourceDeviceId = deviceId,
            sourceDeviceName = devLabel,
            rawCode = rawCode
        )
        val recordJson = DeviceTransferHelper.toJson(record)
        prefs.setOwnerDeviceTransferJson(recordJson)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Device Transfer Code Generated",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = record.transferId,
                details = "Device 1 ($devLabel) generated a 10-minute one-time code to transfer Owner access to Device 2."
            )
        )
        return Result.success(GeneratedTransferBundle(rawCode = rawCode, record = record, recordJson = recordJson))
    }

    suspend fun cancelOwnerDeviceTransfer(actor: UserAccountEntity): Result<String?> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can cancel a device transfer."))
        }
        val existingJson = prefs.ownerDeviceTransferJson.first()
        val existing = DeviceTransferHelper.fromJson(existingJson)
        val updatedJson = existing?.let {
            DeviceTransferHelper.toJson(DeviceTransferHelper.markCancelled(it))
        }
        prefs.setOwnerDeviceTransferJson("")
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Device Transfer Cancelled",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = existing?.transferId ?: OWNER_ID,
                details = "Owner cancelled the active Device 1 -> Device 2 transfer code."
            )
        )
        return Result.success(updatedJson)
    }

    /**
     * Device 2 (Owner-only): Verify Owner Google Email + fixed Owner ID/Password + 6-digit code from Device 1.
     * Atomically revokes Device 1 and binds Device 2 as the ONLY registered primary Owner device.
     */
    suspend fun completeOwnerDeviceTransfer(
        ownerIdInput: String,
        password: String,
        transferCode: String,
        verifiedGoogleEmail: String,
        newDeviceId: String,
        newDeviceModel: String,
        newOsVersion: String,
        locationLabel: String,
        remoteRecordJson: String?
    ): Result<CompletedTransferBundle> {
        val cleanGoogle = verifiedGoogleEmail.trim().lowercase(Locale.US)
        val cleanId = ownerIdInput.trim()
        val resolvedNewDevLabel = buildString {
            append(newDeviceModel.ifBlank { "Owner Device 2" })
            if (newOsVersion.isNotBlank()) append(" ($newOsVersion)")
        }
        val locNote = locationLabel.ifBlank { "Location unavailable" }
        val stamp = dateTimeFormatter.format(Date())

        if (cleanGoogle != OWNER_EMAIL) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanId.ifBlank { OWNER_ID },
                reason = "Non-Owner attempted Device 1 -> Device 2 transfer",
                deviceId = newDeviceId,
                deviceModel = newDeviceModel,
                osVersion = newOsVersion,
                locationLabel = locationLabel
            )
            return Result.failure(
                SecurityException("Wannan transfer na Mai Makaranta (Owner) kaɗai ne. / Device transfer is strictly for the School Owner only.")
            )
        }
        val isOwnerIdentifier = cleanId.equals(OWNER_ID, ignoreCase = true) ||
            cleanId.equals(LEGACY_OWNER_ID, ignoreCase = true) ||
            cleanId.equals(OWNER_EMAIL, ignoreCase = true)
        if (!isOwnerIdentifier) {
            logFalseOrFailedLoginAttempt(
                attemptedId = cleanId,
                reason = "Invalid Owner ID during device transfer",
                deviceId = newDeviceId,
                deviceModel = newDeviceModel,
                osVersion = newOsVersion,
                locationLabel = locationLabel
            )
            return Result.failure(IllegalArgumentException("Enter the valid Owner School ID to complete transfer."))
        }
        if (!PasswordHasher.verifyPassword(password, OWNER_FIXED_PASSWORD_SALT, OWNER_FIXED_PASSWORD_HASH)) {
            logFalseOrFailedLoginAttempt(
                attemptedId = OWNER_ID,
                reason = "Wrong Owner password during device transfer",
                deviceId = newDeviceId,
                deviceModel = newDeviceModel,
                osVersion = newOsVersion,
                locationLabel = locationLabel
            )
            return Result.failure(IllegalArgumentException("Incorrect Owner password. Transfer rejected and logged."))
        }

        val existingNewDevice = dao.getApprovedDeviceById(newDeviceId)
        if (existingNewDevice != null && existingNewDevice.isRevoked) {
            logFalseOrFailedLoginAttempt(
                attemptedId = OWNER_ID,
                reason = "Revoked device attempted Owner transfer",
                deviceId = newDeviceId,
                deviceModel = newDeviceModel,
                osVersion = newOsVersion,
                locationLabel = locationLabel,
                autoBlockDevice = true
            )
            return Result.failure(IllegalStateException("This device is blocked. Unblock it from Device 1 first."))
        }

        val otherOnNewDevice = dao.getUserByBoundDeviceId(newDeviceId)
        if (otherOnNewDevice != null && !otherOnNewDevice.isSingleOwnerAccount()) {
            return Result.failure(
                IllegalStateException("This device is already registered to another School ID (${otherOnNewDevice.schoolIdNo.ifBlank { otherOnNewDevice.email }}).")
            )
        }

        val candidateJson = remoteRecordJson?.takeIf { it.isNotBlank() }
            ?: prefs.ownerDeviceTransferJson.first()
        val record = DeviceTransferHelper.fromJson(candidateJson)
            ?: return Result.failure(
                IllegalStateException("Babu lambar transfer mai aiki. Buɗe Device 1 ka ƙirƙiri code na lambobi 6 tukuna. / No active transfer code found. Generate a 6-digit code on Device 1 first.")
            )
        if (record.status == DeviceTransferHelper.STATUS_USED) {
            return Result.failure(
                IllegalStateException("An riga an yi amfani da wannan lambar transfer. Ƙirƙiri sabuwa a Device 1. / This transfer code was already used. Generate a new code on Device 1.")
            )
        }
        if (record.status != DeviceTransferHelper.STATUS_PENDING) {
            return Result.failure(
                IllegalStateException("An soke wannan lambar transfer. Ƙirƙiri sabuwa a Device 1. / This transfer code was cancelled. Generate a new code on Device 1.")
            )
        }
        if (DeviceTransferHelper.isExpired(record)) {
            return Result.failure(
                IllegalStateException("Lokacin wannan lambar transfer ya ƙare (minti 10). Ƙirƙiri sabuwa a Device 1. / Transfer code expired (10 minutes). Generate a new code on Device 1.")
            )
        }
        if (!DeviceTransferHelper.verifyCode(record, transferCode)) {
            logFalseOrFailedLoginAttempt(
                attemptedId = OWNER_ID,
                reason = "Wrong 6-digit Device Transfer code entered",
                deviceId = newDeviceId,
                deviceModel = newDeviceModel,
                osVersion = newOsVersion,
                locationLabel = locationLabel
            )
            return Result.failure(
                IllegalArgumentException("Lambar transfer (lambobi 6) ba ta yi daidai ba. Duba Device 1. / Invalid 6-digit transfer code. Check Device 1 and try again.")
            )
        }

        val owner = dao.getUserByEmail(OWNER_EMAIL)
            ?: dao.getUserBySchoolIdNo(OWNER_ID)
            ?: dao.getUserBySchoolIdNo(LEGACY_OWNER_ID)
            ?: return Result.failure(IllegalStateException("Owner account record not found."))

        val updatedOwner = owner.copy(
            role = UserRole.SUPER_ADMIN.name,
            schoolIdNo = OWNER_ID,
            optionalExternalId = OWNER_ID,
            passwordHash = OWNER_FIXED_PASSWORD_HASH,
            salt = OWNER_FIXED_PASSWORD_SALT,
            boundDeviceId = newDeviceId,
            connectedGoogleEmail = OWNER_EMAIL,
            delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries),
            canViewReports = true,
            canEditRecords = true,
            canApproveRecords = true,
            canDeleteRecords = true,
            isActive = true,
            isOwnerApproved = true
        )
        dao.updateUser(updatedOwner)

        // Atomically clear old Owner device(s) so strictly Device 2 remains the single active Owner device
        dao.clearAllOwnerApprovedDevices()
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = newDeviceId,
                deviceName = resolvedNewDevLabel,
                assignedUserId = OWNER_ID,
                assignedUserName = updatedOwner.fullName,
                assignedRole = UserRole.SUPER_ADMIN.name,
                isApproved = true,
                isRevoked = false,
                approvedBy = "Transferred from ${record.sourceDeviceName} • Location: $locNote",
                lastSeenLabel = "$stamp • $locNote"
            )
        )

        val usedRecord = DeviceTransferHelper.markUsed(
            record = record,
            targetDeviceId = newDeviceId,
            targetDeviceName = resolvedNewDevLabel
        )
        val usedJson = DeviceTransferHelper.toJson(usedRecord)
        prefs.setOwnerDeviceTransferJson(usedJson)
        prefs.setActiveUserId(updatedOwner.id, credentialsVerified = true)
        prefs.setLastKnownMemberName(updatedOwner.fullName)
        prefs.setInitialGoogleEmailVerified(OWNER_EMAIL)

        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Device Transfer Completed (Device 1 → Device 2)",
                category = "SECURITY_ALERT",
                actorName = updatedOwner.fullName,
                actorRole = updatedOwner.role,
                targetRef = usedRecord.transferId,
                details = "Transferred Owner session from ${record.sourceDeviceName} (${record.sourceDeviceId}) to $resolvedNewDevLabel ($newDeviceId) | Location: $locNote"
            )
        )
        return Result.success(
            CompletedTransferBundle(
                owner = updatedOwner,
                updatedRecord = usedRecord,
                updatedRecordJson = usedJson
            )
        )
    }

    /**
     * Device 1 automatic logout when Device 2 completes the verified transfer.
     */
    suspend fun revokeThisDeviceAfterTransfer(targetDeviceName: String) {
        val owner = dao.getUserByEmail(OWNER_EMAIL) ?: dao.getUserBySchoolIdNo(OWNER_ID)
        if (owner != null && owner.boundDeviceId.isNotBlank()) {
            dao.updateUser(owner.copy(boundDeviceId = ""))
        }
        dao.clearAllOwnerApprovedDevices()
        prefs.setOwnerDeviceTransferJson("")
        prefs.setActiveUserId(null, credentialsVerified = false)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Device 1 Signed Out After Owner Transfer",
                category = "SECURITY_ALERT",
                actorName = "System",
                actorRole = UserRole.SUPER_ADMIN.name,
                targetRef = OWNER_ID,
                details = "This device was automatically signed out after Owner transfer to $targetDeviceName."
            )
        )
    }

    suspend fun resetUserPasswordByOwner(
        target: UserAccountEntity,
        newPassword: String,
        actor: UserAccountEntity
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(IllegalStateException("Only the School Owner can reset member passwords."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val encryptedVaultPass = OwnerCredentialVault.encryptForOwner(newPassword)
        dao.updateUser(
            target.copy(
                passwordHash = newHash,
                salt = newSalt,
                ownerEncryptedPassword = encryptedVaultPass
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Password Updated by Owner",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Reset password for ${target.fullName}"
            )
        )
        return Result.success(Unit)
    }

    /**
     * Strictly Owner-only decryption of a member's vaulted login password.
     * Non-Owner actors are always rejected, and secrets are never written to audit logs.
     */
    suspend fun revealUserPasswordForOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<String?> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner may view member passwords."))
        }
        val plain = OwnerCredentialVault.decryptForOwner(target.ownerEncryptedPassword)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Viewed Member Credentials",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Owner inspected ID & credential status for ${target.fullName}"
            )
        )
        return Result.success(plain)
    }

    /**
     * Allows a registered user (after Owner registration) to connect/link their Google Account
     * and Facebook ID WITHOUT modifying their name, role, School ID, or school records.
     */
    suspend fun connectGoogleAndFacebook(
        user: UserAccountEntity,
        googleEmail: String,
        facebookId: String
    ): Result<UserAccountEntity> {
        val cleanGoogle = googleEmail.trim().lowercase(Locale.US).take(150)
        val cleanFacebook = facebookId.trim().take(120)
        if (cleanGoogle.isNotBlank()) {
            val otherByEmail = dao.getUserByEmail(cleanGoogle)
            val otherByGoogle = dao.getUserByConnectedGoogleEmail(cleanGoogle)
            if ((otherByEmail != null && otherByEmail.id != user.id) ||
                (otherByGoogle != null && otherByGoogle.id != user.id)
            ) {
                return Result.failure(
                    IllegalStateException("Wannan email wani ya riga ka dashi — kowane email asusu 1 ne kawai. (This email is already registered to another account.)")
                )
            }
        }
        val updated = user.copy(
            connectedGoogleEmail = cleanGoogle.ifBlank { user.connectedGoogleEmail },
            connectedFacebookId = cleanFacebook
        )
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Social Accounts Linked",
                category = "ACCOUNT",
                actorName = user.fullName,
                actorRole = user.role,
                targetRef = user.schoolIdNo.ifBlank { user.email },
                details = "Linked Google=${updated.connectedGoogleEmail.ifBlank { "none" }}, Facebook=${updated.connectedFacebookId.ifBlank { "none" }}"
            )
        )
        return Result.success(updated)
    }

    suspend fun signOut() {
        prefs.setActiveUserId(null, credentialsVerified = false)
        prefs.setActiveSessionToken("")
        prefs.setLastRoute("home")
    }

    suspend fun forceClearSessionForRemoval(message: String = ACCOUNT_OR_DEVICE_REMOVED_MESSAGE) {
        prefs.clearAllSessionCredentialsForRemoval(message)
        prefs.setLastRoute("home")
    }

    sealed class SessionValidationResult {
        data object Valid : SessionValidationResult()
        data class RemovedByOwner(val message: String) : SessionValidationResult()
        data class Unauthorized(val message: String) : SessionValidationResult()
    }

    suspend fun validateActiveSessionAndDevice(
        userId: Long?,
        currentDeviceId: String = "",
        sessionToken: String = ""
    ): SessionValidationResult {
        if (userId == null) return SessionValidationResult.Unauthorized("No active session.")
        val registry = getRevokedRegistry()
        val resolvedDev = currentDeviceId.ifBlank { getOrCreateDeviceFingerprintId() }
        val resolvedToken = sessionToken.ifBlank { prefs.activeSessionToken.first() }
        if (registry.isDeviceRevoked(resolvedDev)) {
            return SessionValidationResult.RemovedByOwner(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
        }
        if (resolvedToken.isNotBlank() && registry.isSessionTokenRevoked(resolvedToken)) {
            return SessionValidationResult.RemovedByOwner(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
        }
        val user = dao.getUserById(userId)
            ?: return SessionValidationResult.RemovedByOwner(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
        if (!user.isSingleOwnerAccount()) {
            val activeLangCode = prefs.appLanguageCode.first()
            if (registry.isEmailRevoked(user.email) || registry.isEmailRevoked(user.connectedGoogleEmail)) {
                return SessionValidationResult.RemovedByOwner(emailSuspendedMessage(activeLangCode))
            }
            if (registry.isUserRevoked(
                    schoolIdNo = user.schoolIdNo,
                    email = user.email,
                    connectedGoogleEmail = user.connectedGoogleEmail,
                    userId = user.id.toString()
                )
            ) {
                return SessionValidationResult.RemovedByOwner(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
            }
        }
        val deviceRecord = dao.getApprovedDeviceById(resolvedDev)
        if (deviceRecord != null && deviceRecord.isRevoked) {
            return SessionValidationResult.RemovedByOwner(DEVICE_NOT_REGISTERED_MESSAGE)
        }
        if (UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)) {
            val userKey = user.schoolIdNo.ifBlank { user.email }
            val authorizedMulti = deviceRecord != null &&
                deviceRecord.isApproved &&
                !deviceRecord.isRevoked &&
                deviceRecord.assignedUserId.equals(userKey, ignoreCase = true)
            if (!authorizedMulti) {
                return SessionValidationResult.RemovedByOwner(DEVICE_NOT_REGISTERED_MESSAGE)
            }
        } else if (user.boundDeviceId.isNotBlank() && user.boundDeviceId != resolvedDev) {
            return SessionValidationResult.RemovedByOwner(DEVICE_NOT_REGISTERED_MESSAGE)
        }
        if (!user.isSingleOwnerAccount() && !user.isActive) {
            return SessionValidationResult.RemovedByOwner("This account has been suspended by the School Owner.")
        }
        return SessionValidationResult.Valid
    }

    suspend fun syncSignedInGoogleUser(
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        branchId: Long,
        linkedStudentCodesCsv: String,
        optionalExternalId: String = "",
        schoolIdNo: String = "",
        connectedFacebookId: String = "",
        delegatedPermissionsCsv: String = "",
        canViewReports: Boolean,
        canEditRecords: Boolean,
        canApproveRecords: Boolean,
        canDeleteRecords: Boolean,
        isActive: Boolean,
        ownerApproved: Boolean = false
    ): UserAccountEntity? {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val isSingleOwner = cleanEmail == OWNER_EMAIL
        val enforcedRole = when {
            isSingleOwner -> UserRole.SUPER_ADMIN
            role == UserRole.SUPER_ADMIN -> UserRole.ADMIN
            else -> role
        }
        val existing = dao.getUserByConnectedGoogleEmail(cleanEmail)
            ?: dao.getUserByEmail(cleanEmail)
            ?: if (schoolIdNo.isNotBlank()) dao.getUserBySchoolIdNo(schoolIdNo.trim().uppercase(Locale.US)) else null
        if (!isSingleOwner && getRevokedRegistry().isUserRevoked(
                schoolIdNo = schoolIdNo.ifBlank { existing?.schoolIdNo.orEmpty() },
                email = cleanEmail,
                connectedGoogleEmail = cleanEmail,
                userId = existing?.id?.toString().orEmpty()
            )
        ) {
            if (existing != null) {
                dao.deleteNonOwnerUser(existing.id, OWNER_EMAIL)
            }
            return null
        }
        val user = if (existing != null) {
            val updated = existing.copy(
                fullName = existing.fullName.ifBlank { fullName },
                phone = existing.phone.ifBlank { phone },
                role = if (isSingleOwner) UserRole.SUPER_ADMIN.name else if (existing.role == UserRole.SUPER_ADMIN.name) UserRole.ADMIN.name else existing.role,
                branchId = branchId,
                linkedStudentCodesCsv = existing.linkedStudentCodesCsv.ifBlank { linkedStudentCodesCsv },
                optionalExternalId = if (isSingleOwner) OWNER_ID else existing.optionalExternalId.ifBlank { optionalExternalId },
                schoolIdNo = if (isSingleOwner) OWNER_ID else existing.schoolIdNo.ifBlank { schoolIdNo },
                passwordHash = if (isSingleOwner) OWNER_FIXED_PASSWORD_HASH else existing.passwordHash,
                salt = if (isSingleOwner) OWNER_FIXED_PASSWORD_SALT else existing.salt,
                connectedGoogleEmail = existing.connectedGoogleEmail.ifBlank { cleanEmail },
                connectedFacebookId = connectedFacebookId.ifBlank { existing.connectedFacebookId },
                delegatedPermissionsCsv = if (isSingleOwner) DelegatedPermission.toCsv(DelegatedPermission.entries) else existing.delegatedPermissionsCsv.ifBlank { delegatedPermissionsCsv },
                canViewReports = if (isSingleOwner) true else existing.canViewReports,
                canEditRecords = if (isSingleOwner) true else existing.canEditRecords,
                canApproveRecords = if (isSingleOwner) true else existing.canApproveRecords,
                canDeleteRecords = if (isSingleOwner) true else existing.canDeleteRecords,
                isActive = if (isSingleOwner) true else existing.isActive || isActive,
                isOwnerApproved = if (isSingleOwner) true else existing.isOwnerApproved || ownerApproved
            )
            dao.updateUser(updated)
            updated
        } else {
            val created = UserAccountEntity(
                fullName = fullName.ifBlank { if (isSingleOwner) "DH Owner (DARUL HIKAM01)" else "Unregistered Member" },
                email = cleanEmail,
                phone = phone.ifBlank { if (isSingleOwner) "+2347046627557" else "" },
                passwordHash = if (isSingleOwner) OWNER_FIXED_PASSWORD_HASH else "GOOGLE_AUTH",
                salt = if (isSingleOwner) OWNER_FIXED_PASSWORD_SALT else "CREDENTIAL_MANAGER",
                role = enforcedRole.name,
                branchId = branchId,
                linkedStudentCodesCsv = linkedStudentCodesCsv,
                optionalExternalId = if (isSingleOwner) OWNER_ID else optionalExternalId,
                schoolIdNo = if (isSingleOwner) OWNER_ID else schoolIdNo,
                connectedGoogleEmail = cleanEmail,
                connectedFacebookId = connectedFacebookId,
                delegatedPermissionsCsv = if (isSingleOwner) DelegatedPermission.toCsv(DelegatedPermission.entries) else delegatedPermissionsCsv,
                canViewReports = isSingleOwner,
                canEditRecords = isSingleOwner,
                canApproveRecords = isSingleOwner,
                canDeleteRecords = isSingleOwner,
                isActive = if (isSingleOwner) true else isActive,
                isOwnerApproved = if (isSingleOwner) true else ownerApproved
            )
            val id = dao.insertUser(created)
            created.copy(id = id)
        }
        return user
    }

    suspend fun updateUserPermissions(
        user: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount() && !actor.hasPermission(DelegatedPermission.MANAGE_USERS)) {
            return Result.failure(IllegalStateException("Only the single Owner can edit user profiles or grant permissions."))
        }
        val targetIsOwner = user.email.trim().equals(OWNER_EMAIL, ignoreCase = true)
        val perms = if (targetIsOwner) {
            DelegatedPermission.entries.toSet()
        } else {
            DelegatedPermission.parseCsv(user.delegatedPermissionsCsv)
        }
        val safeUser = if (targetIsOwner) {
            user.copy(
                role = UserRole.SUPER_ADMIN.name,
                schoolIdNo = OWNER_ID,
                optionalExternalId = OWNER_ID,
                delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries),
                canViewReports = true,
                canEditRecords = true,
                canApproveRecords = true,
                canDeleteRecords = true,
                isActive = true,
                isOwnerApproved = true
            )
        } else {
            val cleanedSchoolId = user.schoolIdNo.trim().uppercase(Locale.US)
            if (cleanedSchoolId.isNotBlank()) {
                val collision = dao.getUserBySchoolIdNo(cleanedSchoolId)
                if (collision != null && collision.id != user.id) {
                    return Result.failure(IllegalStateException("School ID $cleanedSchoolId is already assigned to another account."))
                }
            }
            val safeRole = if (user.role == UserRole.SUPER_ADMIN.name) UserRole.ADMIN.name else user.role
            user.copy(
                schoolIdNo = cleanedSchoolId,
                optionalExternalId = if (cleanedSchoolId.isNotBlank()) cleanedSchoolId else user.optionalExternalId,
                role = safeRole,
                delegatedPermissionsCsv = if (actor.isSingleOwnerAccount()) DelegatedPermission.toCsv(perms) else user.delegatedPermissionsCsv,
                canViewReports = DelegatedPermission.VIEW_REPORTS in perms,
                canEditRecords = DelegatedPermission.EDIT_PROFILES in perms || DelegatedPermission.MANAGE_STUDENTS in perms,
                canApproveRecords = DelegatedPermission.MANAGE_EXAMS in perms || DelegatedPermission.MANAGE_STUDENTS in perms,
                canDeleteRecords = DelegatedPermission.DELETE_RECORDS in perms
            )
        }
        dao.updateUser(safeUser)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Owner Delegation Updated",
                category = "RBAC",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = safeUser.schoolIdNo.ifBlank { safeUser.email },
                details = "Role=${safeUser.role}, Approved=${safeUser.isOwnerApproved}, Delegated=${perms.size} permissions"
            )
        )
        return Result.success(Unit)
    }

    // Documents Library CRUD (Owner or Delegated MANAGE_DOCUMENTS)
    suspend fun addSchoolDocument(doc: SchoolDocumentEntity, actor: UserAccountEntity): Result<Long> {
        if (!actor.hasPermission(DelegatedPermission.MANAGE_DOCUMENTS)) {
            return Result.failure(IllegalStateException("Only the Owner (or delegated staff) can add school documents."))
        }
        val id = dao.insertDocument(doc.copy(authorName = actor.fullName, publishedDateLabel = todayDate()))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Document Added",
                category = "DOCUMENTS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = doc.title,
                details = "Added document (${doc.category}) to DARUL HIKAM01 Library"
            )
        )
        return Result.success(id)
    }

    suspend fun deleteSchoolDocument(doc: SchoolDocumentEntity, actor: UserAccountEntity): Result<Unit> {
        if (!actor.hasPermission(DelegatedPermission.MANAGE_DOCUMENTS) && !actor.hasPermission(DelegatedPermission.DELETE_RECORDS)) {
            return Result.failure(IllegalStateException("Only the Owner (or delegated staff) can delete documents."))
        }
        dao.deleteDocument(doc.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Document Deleted",
                category = "DOCUMENTS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = doc.title,
                details = "Removed document from Library"
            )
        )
        return Result.success(Unit)
    }

    suspend fun approveUserByOwner(
        target: UserAccountEntity,
        approved: Boolean,
        actor: UserAccountEntity
    ): Result<Unit> {
        if (!actor.email.trim().equals(OWNER_EMAIL, ignoreCase = true) || actor.role != UserRole.SUPER_ADMIN.name) {
            return Result.failure(IllegalStateException("Only the single Owner can approve or revoke portal access."))
        }
        if (target.email.trim().equals(OWNER_EMAIL, ignoreCase = true)) {
            return Result.failure(IllegalStateException("Owner account is permanently approved."))
        }
        if (approved && !isRealPasswordHash(target.passwordHash, target.salt)) {
            return Result.failure(
                IllegalStateException("Cannot activate yet: issue or reset a 6+ character password and permanent School ID for ${target.fullName} first.")
            )
        }
        val updated = target.copy(
            isOwnerApproved = approved,
            isActive = if (approved) true else target.isActive
        )
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = if (approved) "Owner Approved User" else "Owner Revoked Approval",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "${target.fullName} (${target.role}) -> Approved=$approved"
            )
        )
        return Result.success(Unit)
    }

    data class UserRemovalResult(
        val removedUser: UserAccountEntity,
        val removedDevicesCount: Int,
        val removedEmailCapturesCount: Int,
        val revokedDeviceIds: List<String>,
        val updatedRegistryJson: String
    )

    suspend fun removeUserByOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<UserRemovalResult> {
        if (!actor.email.trim().equals(OWNER_EMAIL, ignoreCase = true) || actor.role != UserRole.SUPER_ADMIN.name) {
            return Result.failure(IllegalStateException("Only the single Owner can remove user accounts."))
        }
        if (target.email.trim().equals(OWNER_EMAIL, ignoreCase = true) || target.role == UserRole.SUPER_ADMIN.name) {
            return Result.failure(IllegalStateException("The single Owner account cannot be removed."))
        }

        // 1. Collect all bound device IDs for this user
        val lookupKeys = listOf(target.schoolIdNo, target.email, target.id.toString())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val deviceIdsToRevoke = LinkedHashSet<String>()
        if (target.boundDeviceId.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(target.boundDeviceId)) {
            deviceIdsToRevoke.add(target.boundDeviceId.trim())
        }
        lookupKeys.forEach { key ->
            dao.getApprovedDevicesForUser(key).forEach { dev ->
                if (dev.deviceId.isNotBlank()) deviceIdsToRevoke.add(dev.deviceId.trim())
            }
        }

        // 2. Delete all bound device rows and pending login challenges
        var removedDevicesCount = 0
        lookupKeys.forEach { key ->
            removedDevicesCount += dao.deleteApprovedDevicesForUser(key)
        }
        deviceIdsToRevoke.forEach { devId ->
            val hadDevice = dao.getApprovedDeviceById(devId) != null
            if (hadDevice) {
                dao.deleteApprovedDeviceById(devId)
                removedDevicesCount++
            }
            dao.deleteChallengesForDevice(devId)
        }

        // 3. Delete email lookup / sign-in capture entries
        var removedEmailCapturesCount = 0
        val emailsToPurge = listOf(target.email, target.connectedGoogleEmail)
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
            .distinct()
        emailsToPurge.forEach { emailKey ->
            removedEmailCapturesCount += dao.deleteEmailCapturesByEmail(emailKey)
        }

        // 4. Snapshot recoverable Trash record before deleting from active tables
        OwnerAccessControlOps.saveUserSnapshotToTrash(prefs, target, deviceIdsToRevoke, actor)

        // 5. Delete user record and avatar from local database/prefs
        dao.deleteNonOwnerUser(target.id, OWNER_EMAIL)
        val avatarKeysToDrop = lookupKeys + emailsToPurge
        prefs.setUserAvatarsJson(UserAvatarCodec.removeKeys(prefs.userAvatarsJson.first(), avatarKeysToDrop))

        // 6. Append timestamped tombstones to persistent revoked-session registry so account/devices never resurrect
        val currentRegistry = getRevokedRegistry()
        val updatedRegistry = currentRegistry.revokeEntries(
            schoolIds = listOfNotNull(target.schoolIdNo.trim().uppercase(Locale.US).takeIf { it.isNotBlank() }),
            emails = emailsToPurge,
            deviceIds = deviceIdsToRevoke,
            userIds = listOf(target.id.toString())
        )
        val registryJson = updatedRegistry.toJson()
        prefs.setRevokedRegistryJson(registryJson)

        // 6. Also mark any open device-change requests for this user as REJECTED
        val existingRequests = getDeviceChangeRequests()
        val updatedRequests = existingRequests.map { req ->
            val matches = (target.schoolIdNo.isNotBlank() && req.userSchoolId.equals(target.schoolIdNo, ignoreCase = true)) ||
                (target.email.isNotBlank() && req.userEmail.equals(target.email, ignoreCase = true))
            if (matches && req.status == DeviceChangeRequestRecord.STATUS_PENDING) {
                req.copy(status = DeviceChangeRequestRecord.STATUS_REJECTED, resolvedAt = System.currentTimeMillis(), resolvedBy = actor.fullName)
            } else req
        }
        if (updatedRequests != existingRequests) {
            prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(updatedRequests))
        }

        // 7. Record owner audit trail
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Full User Removal & Revocation",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Permanently removed ${target.fullName} (${target.role}) | DevicesRemoved=$removedDevicesCount | EmailLookupsRemoved=$removedEmailCapturesCount | RevokedDevices=${deviceIdsToRevoke.joinToString(",").ifBlank { "NONE" }}"
            )
        )
        return Result.success(
            UserRemovalResult(
                removedUser = target,
                removedDevicesCount = removedDevicesCount,
                removedEmailCapturesCount = removedEmailCapturesCount,
                revokedDeviceIds = deviceIdsToRevoke.toList(),
                updatedRegistryJson = registryJson
            )
        )
    }

    // Immediate DH-D001 (DIRECTOR) restoration & Owner Full Access Control delegators
    suspend fun ensureDirectorRestoredOnStartupOnce(): DirectorRestoreResult? {
        if (prefs.directorRestoreV1Done.first()) return null
        val reg = getRevokedRegistry()
        val director = dao.getUserBySchoolIdNo(DIRECTOR_ID)
            ?: dao.getUserByConnectedGoogleEmail(DIRECTOR_EMAIL)
            ?: dao.getUserByEmail(DIRECTOR_EMAIL)
        val isRevoked = reg.isUserRevoked(DIRECTOR_ID, DIRECTOR_EMAIL, DIRECTOR_EMAIL, director?.id?.toString().orEmpty())
        val needsRestore = director == null || !director.isActive || !director.isOwnerApproved || isRevoked
        return if (needsRestore) {
            OwnerAccessControlOps.restoreDirectorAccount(
                dao = dao,
                prefs = prefs,
                actor = null,
                allowStartupAutoRestore = true
            ).getOrNull()
        } else {
            prefs.markDirectorRestoreV1Done()
            null
        }
    }

    suspend fun restoreDirectorAccountByOwner(
        actor: UserAccountEntity,
        newPassword: String = ""
    ): Result<DirectorRestoreResult> =
        OwnerAccessControlOps.restoreDirectorAccount(dao, prefs, actor, newPassword = newPassword)

    suspend fun blockUserByOwner(target: UserAccountEntity, actor: UserAccountEntity): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.blockUser(dao, prefs, target, actor)

    suspend fun unblockUserByOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity,
        clearDeviceLock: Boolean = false
    ): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.unblockUser(dao, prefs, target, actor, clearDeviceLock)

    suspend fun blockDeviceByOwner(
        deviceId: String,
        targetUser: UserAccountEntity?,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.blockDevice(dao, prefs, deviceId, targetUser, actor)

    suspend fun unblockDeviceByOwner(deviceId: String, actor: UserAccountEntity): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.unblockDevice(dao, prefs, deviceId, actor)

    suspend fun releaseSchoolIdForReassignmentByOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.releaseSchoolIdForReassignment(dao, prefs, target, actor)

    suspend fun archiveUserByOwner(target: UserAccountEntity, actor: UserAccountEntity): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.archiveUser(dao, prefs, target, actor)

    suspend fun archiveStudentByOwner(s: StudentEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archiveStudent(dao, prefs, s, actor)

    suspend fun archiveTeacherByOwner(t: TeacherEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archiveTeacher(dao, prefs, t, actor)

    suspend fun archiveStaffByOwner(st: StaffEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archiveStaff(dao, prefs, st, actor)

    suspend fun archiveClassByOwner(c: SchoolClassEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archiveClass(dao, prefs, c, actor)

    suspend fun archivePostByOwner(p: CommunityPostEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archivePost(dao, prefs, p, actor)

    suspend fun archiveAnnouncementByOwner(a: AnnouncementEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.archiveAnnouncement(dao, prefs, a, actor)

    suspend fun unarchiveRecordByOwner(archiveId: String, actor: UserAccountEntity): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.unarchiveRecord(dao, prefs, archiveId, actor)

    suspend fun moveArchiveToTrashByOwner(archiveId: String, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.moveArchiveToTrash(dao, prefs, archiveId, actor)

    suspend fun editArchiveRecordByOwner(archiveId: String, title: String, subtitle: String, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.editArchiveRecordMetadata(prefs, archiveId, title, subtitle, actor)

    suspend fun trashStudentByOwner(s: StudentEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.STUDENT.name,
                refId = s.studentCode,
                title = s.fullName,
                subtitle = "${s.studentCode} • ${s.className}",
                payloadJson = OwnerEntitySnapshotCodec.encodeStudent(s),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteStudentById(s.id) },
            actor = actor
        )

    suspend fun trashTeacherByOwner(t: TeacherEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.TEACHER.name,
                refId = t.id.toString(),
                title = t.fullName,
                subtitle = t.phone.ifBlank { t.email },
                payloadJson = OwnerEntitySnapshotCodec.encodeTeacher(t),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteTeacherById(t.id) },
            actor = actor
        )

    suspend fun trashStaffByOwner(st: StaffEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.STAFF.name,
                refId = st.id.toString(),
                title = st.fullName,
                subtitle = "${st.jobTitle} • ${st.department}",
                payloadJson = OwnerEntitySnapshotCodec.encodeStaff(st),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteStaffById(st.id) },
            actor = actor
        )

    suspend fun trashClassByOwner(c: SchoolClassEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.CLASS.name,
                refId = c.id.toString(),
                title = c.name,
                subtitle = "${c.levelName} • ${c.teacherName}",
                payloadJson = OwnerEntitySnapshotCodec.encodeClass(c),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteClassById(c.id) },
            actor = actor
        )

    suspend fun trashPostByOwner(p: CommunityPostEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.POST.name,
                refId = p.id.toString(),
                title = p.title.ifBlank { p.postType },
                subtitle = "${p.authorName} • ${p.createdDateLabel}",
                payloadJson = OwnerEntitySnapshotCodec.encodePost(p),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteCommunityPostById(p.id) },
            actor = actor
        )

    suspend fun trashAnnouncementByOwner(a: AnnouncementEntity, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.trashRecord(
            dao, prefs,
            OwnerTrashRecord(
                entityType = OwnerManagedEntityType.ANNOUNCEMENT.name,
                refId = a.id.toString(),
                title = a.title,
                subtitle = "${a.category} • ${a.publishedDateLabel}",
                payloadJson = OwnerEntitySnapshotCodec.encodeAnnouncement(a),
                deletedBy = actor.fullName
            ),
            deleteAction = { dao.deleteAnnouncementById(a.id) },
            actor = actor
        )

    suspend fun restoreTrashRecordByOwner(trashId: String, actor: UserAccountEntity): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.restoreTrashRecord(dao, prefs, trashId, actor)

    suspend fun permanentDeleteTrashRecordByOwner(trashId: String, actor: UserAccountEntity): Result<String> =
        OwnerAccessControlOps.permanentDeleteTrashRecord(dao, prefs, trashId, actor)

    suspend fun emptyTrashByOwner(actor: UserAccountEntity): Result<Int> =
        OwnerAccessControlOps.emptyTrash(dao, prefs, actor)

    suspend fun editUserByOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity,
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        department: String,
        newPassword: String = "",
        clearDeviceLock: Boolean = false
    ): Result<OwnerRegistrySyncResult> =
        OwnerAccessControlOps.editUser(dao, prefs, target, actor, fullName, email, phone, role, department, newPassword, clearDeviceLock)

    suspend fun editStudentByOwner(s: StudentEntity, actor: UserAccountEntity, fullName: String, parentName: String, parentPhone: String, className: String, status: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateStudent(s.copy(fullName = fullName.trim().ifBlank { s.fullName }, parentName = parentName.trim(), parentPhone = parentPhone.trim(), className = className.trim().ifBlank { s.className }, status = status.trim().ifBlank { s.status }))
        dao.insertAuditLog(AuditLogEntity(action = "Student Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = s.studentCode, details = "Edited student ${fullName.trim()}"))
        return Result.success("Updated student ${fullName.trim()} ✓")
    }

    suspend fun editTeacherByOwner(t: TeacherEntity, actor: UserAccountEntity, fullName: String, phone: String, email: String, qualifications: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateTeacher(t.copy(fullName = fullName.trim().ifBlank { t.fullName }, phone = phone.trim(), email = email.trim(), qualifications = qualifications.trim()))
        dao.insertAuditLog(AuditLogEntity(action = "Teacher Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = t.id.toString(), details = "Edited teacher ${fullName.trim()}"))
        return Result.success("Updated teacher ${fullName.trim()} ✓")
    }

    suspend fun editStaffByOwner(st: StaffEntity, actor: UserAccountEntity, fullName: String, jobTitle: String, department: String, phone: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateStaff(st.copy(fullName = fullName.trim().ifBlank { st.fullName }, jobTitle = jobTitle.trim(), department = department.trim(), phone = phone.trim()))
        dao.insertAuditLog(AuditLogEntity(action = "Staff Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = st.id.toString(), details = "Edited staff ${fullName.trim()}"))
        return Result.success("Updated staff ${fullName.trim()} ✓")
    }

    suspend fun editClassByOwner(c: SchoolClassEntity, actor: UserAccountEntity, name: String, levelName: String, teacherName: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateClass(c.copy(name = name.trim().ifBlank { c.name }, levelName = levelName.trim().ifBlank { c.levelName }, teacherName = teacherName.trim().ifBlank { c.teacherName }))
        dao.insertAuditLog(AuditLogEntity(action = "Class Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = c.id.toString(), details = "Edited class ${name.trim()}"))
        return Result.success("Updated class ${name.trim()} ✓")
    }

    suspend fun editPostByOwner(p: CommunityPostEntity, actor: UserAccountEntity, title: String, caption: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateCommunityPost(p.copy(title = title.trim(), caption = caption.trim()))
        dao.insertAuditLog(AuditLogEntity(action = "Post Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = p.id.toString(), details = "Edited post '${title.trim()}'"))
        return Result.success("Updated post ✓")
    }

    suspend fun editAnnouncementByOwner(a: AnnouncementEntity, actor: UserAccountEntity, title: String, body: String, category: String): Result<String> {
        OwnerAccessControlOps.requireSingleOwner(actor).onFailure { return Result.failure(it) }
        dao.updateAnnouncement(a.copy(title = title.trim().ifBlank { a.title }, body = body.trim(), category = category.trim().ifBlank { a.category }))
        dao.insertAuditLog(AuditLogEntity(action = "Announcement Edited", category = "ADMIN", actorName = actor.fullName, actorRole = "Owner", targetRef = a.id.toString(), details = "Edited notice '${title.trim()}'"))
        return Result.success("Updated announcement ✓")
    }

    // School Config & Branches
    suspend fun updateSchoolConfig(config: SchoolConfigEntity, actor: UserAccountEntity) {
        dao.upsertSchoolConfig(config)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Settings Updated",
                category = "SETTINGS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = "SchoolConfig",
                details = "Updated school profile/financial settings (${config.academicYear})"
            )
        )
    }

    suspend fun addBranch(branch: BranchEntity, actor: UserAccountEntity) {
        dao.insertBranch(branch)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Branch Created",
                category = "BRANCH",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = branch.code,
                details = "Created branch ${branch.name}"
            )
        )
    }

    suspend fun deleteSecondaryBranch(branch: BranchEntity, actor: UserAccountEntity) {
        if (!branch.isPrimary) {
            dao.deleteSecondaryBranch(branch.id)
            dao.insertAuditLog(
                AuditLogEntity(
                    action = "Branch Removed",
                    category = "BRANCH",
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    targetRef = branch.code,
                    details = "Removed secondary branch ${branch.name}"
                )
            )
        }
    }

    // Student ID Generator: Permanent DH-S000001 format
    suspend fun generateNextStudentCode(): String {
        val codes = (dao.getAllStudentCodes() + dao.getAllUserSchoolIds())
            .map { it.trim().uppercase(Locale.US) }
        val maxNum = codes.mapNotNull { code ->
            when {
                code == OWNER_ID -> null
                code.startsWith("DH-S") && code.length >= 8 -> code.removePrefix("DH-S").toIntOrNull()
                else -> null
            }
        }.maxOrNull() ?: 0
        return String.format(Locale.US, "DH-S%06d", maxNum + 1)
    }

    // Admissions & Direct Student Registration
    suspend fun submitAdmissionApplication(app: AdmissionApplicationEntity): Long {
        val id = dao.insertAdmission(app)
        dao.insertNotification(
            NotificationEntity(
                title = "New Admission Application",
                message = "${app.fullName} applied for ${app.requestedLevelName}.",
                category = "ADMISSION",
                targetRole = UserRole.ADMIN.name
            )
        )
        return id
    }

    suspend fun approveAdmission(
        application: AdmissionApplicationEntity,
        assignedClass: SchoolClassEntity?,
        branch: BranchEntity,
        actor: UserAccountEntity
    ): Result<StudentEntity> {
        if (application.status == AdmissionStatus.APPROVED.name) {
            return Result.failure(IllegalStateException("Application already approved."))
        }
        val permanentCode = generateNextStudentCode()
        val student = StudentEntity(
            studentCode = permanentCode,
            fullName = application.fullName,
            dateOfBirth = application.dateOfBirth,
            gender = application.gender,
            photoUri = application.photoUri,
            homeAddress = application.homeAddress,
            parentName = application.parentName,
            parentPhone = application.parentPhone,
            parentEmail = application.parentEmail,
            emergencyContact = application.emergencyContact,
            previousExperience = application.previousExperience,
            learningLevelId = application.requestedLevelId,
            learningLevelName = application.requestedLevelName,
            classId = assignedClass?.id ?: 0L,
            className = assignedClass?.name ?: "Unassigned",
            branchId = branch.id,
            branchName = branch.name,
            admissionYear = currentYear(),
            admissionDate = todayDate(),
            status = StudentStatus.ACTIVE.name
        )
        val studentId = dao.insertStudent(student)
        dao.updateAdmission(
            application.copy(
                status = AdmissionStatus.APPROVED.name,
                reviewedBy = actor.fullName,
                assignedStudentCode = permanentCode,
                reviewNotes = "Approved and assigned ID $permanentCode"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Admission Approved",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = permanentCode,
                details = "Admitted ${student.fullName} to ${student.learningLevelName}"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Admission Approved",
                message = "${student.fullName} admitted with permanent ID $permanentCode.",
                category = "ADMISSION",
                targetRole = "ALL"
            )
        )
        return Result.success(student.copy(id = studentId))
    }

    suspend fun rejectAdmission(
        application: AdmissionApplicationEntity,
        reason: String,
        actor: UserAccountEntity
    ) {
        dao.updateAdmission(
            application.copy(
                status = AdmissionStatus.REJECTED.name,
                reviewedBy = actor.fullName,
                reviewNotes = reason.ifBlank { "Incomplete application details" }
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Admission Rejected",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = application.fullName,
                details = reason
            )
        )
    }

    suspend fun registerStudentDirectly(
        fullName: String,
        dateOfBirth: String,
        gender: String,
        photoUri: String,
        homeAddress: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        emergencyContact: String,
        previousExperience: String,
        level: QuranLevelEntity,
        schoolClass: SchoolClassEntity?,
        branch: BranchEntity,
        admissionDate: String,
        arrearsNgn: Int,
        actor: UserAccountEntity,
        initialPortalPassword: String = "",
        registrationNumber: String = ""
    ): StudentEntity {
        val code = generateNextStudentCode()
        val year = admissionDate.take(4).toIntOrNull() ?: currentYear()
        val entity = StudentEntity(
            studentCode = code,
            registrationNumber = registrationNumber.trim(),
            fullName = fullName.trim(),
            dateOfBirth = dateOfBirth.trim(),
            gender = gender,
            photoUri = photoUri,
            homeAddress = homeAddress.trim(),
            parentName = parentName.trim(),
            parentPhone = parentPhone.trim(),
            parentEmail = parentEmail.trim(),
            emergencyContact = emergencyContact.trim(),
            previousExperience = previousExperience.trim(),
            learningLevelId = level.id,
            learningLevelName = level.name,
            classId = schoolClass?.id ?: 0L,
            className = schoolClass?.name ?: "Unassigned",
            branchId = branch.id,
            branchName = branch.name,
            admissionYear = year,
            admissionDate = admissionDate.ifBlank { todayDate() },
            status = StudentStatus.ACTIVE.name,
            arrearsBalanceNgn = arrearsNgn.coerceAtLeast(0)
        )
        val trimmedPortalPass = initialPortalPassword
        if (trimmedPortalPass.isNotBlank() && trimmedPortalPass.length < 6) {
            throw IllegalArgumentException("Portal password must be at least 6 characters.")
        }
        val id = dao.insertStudent(entity)
        if (trimmedPortalPass.length >= 6) {
            registerUserByOwner(
                actor = actor,
                fullName = entity.fullName,
                role = UserRole.STUDENT,
                requestedSchoolIdNo = code,
                phone = entity.parentPhone,
                email = entity.parentEmail,
                gender = entity.gender,
                dateOfBirth = entity.dateOfBirth,
                homeAddress = entity.homeAddress,
                classOrDepartment = entity.className,
                linkedStudentCodesCsv = code,
                password = trimmedPortalPass,
                branchId = branch.id,
                delegatedPermissions = emptySet()
            ).getOrThrow()
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Registered",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = code,
                details = "Registered ${entity.fullName} in ${level.name} (${branch.name})" +
                    if (initialPortalPassword.length >= 6) " + Portal ID $code issued" else ""
            )
        )
        return entity.copy(id = id)
    }

    /**
     * Complete DH 01 Students Profile registration.
     * - If Owner: requires manually entered ID + Password (NEVER auto-generated) and enables immediate login.
     * - If non-owner (e.g., authorized Teacher): saves student as PENDING awaiting Owner ID + Password issuance.
     */
    suspend fun registerStudentWithFullProfile(
        studentDraft: StudentEntity,
        manualStudentId: String,
        manualPassword: String,
        actor: UserAccountEntity
    ): Result<StudentEntity> = runCatching {
        val isOwner = actor.isSingleOwnerAccount()
        val finalStudentId: String
        if (isOwner) {
            val cleanId = manualStudentId.trim().uppercase(Locale.US)
            require(cleanId.isNotBlank()) { "Owner must manually enter the Student ID." }
            require(!cleanId.contains("@") && cleanId.matches(SCHOOL_ID_FORMAT_REGEX)) {
                "Student ID must be 3–40 characters using only letters, numbers, '-' or '_' (no spaces or '@')."
            }
            require(manualPassword.length >= 6) { "Owner must manually enter a Password (6+ characters)." }
            val existingUser = dao.getUserBySchoolIdNo(cleanId)
            require(existingUser == null) { "School ID '$cleanId' is already assigned to another account." }
            finalStudentId = cleanId
        } else {
            finalStudentId = "PENDING-${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
        }

        val rawEmail = studentDraft.studentEmail.ifBlank { studentDraft.parentEmail }.trim().lowercase(Locale.US)
        val resolvedEmail = rawEmail.ifBlank {
            "${finalStudentId.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}@member.darulhikam.local"
        }
        val isRealEmail = rawEmail.contains("@") && !resolvedEmail.endsWith(".local")
        val existingByEmail = if (isRealEmail) {
            dao.getUserByConnectedGoogleEmail(resolvedEmail) ?: dao.getUserByEmail(resolvedEmail)
        } else {
            null
        }
        val canMergeGooglePlaceholder = existingByEmail != null &&
            existingByEmail.isGoogleAuthPlaceholder() &&
            !existingByEmail.isSingleOwnerAccount()
        require(existingByEmail == null || canMergeGooglePlaceholder) {
            "This email is already registered to another account."
        }

        val entityToSave = studentDraft.copy(
            studentCode = finalStudentId,
            accountRole = UserRole.STUDENT.name,
            awaitingOwnerCredentials = !isOwner
        )
        val savedId = dao.insertStudent(entityToSave)

        val salt = if (isOwner) PasswordHasher.generateSalt() else ""
        val encryptedVaultPass = if (isOwner) OwnerCredentialVault.encryptForOwner(manualPassword) else ""
        val userAccount = UserAccountEntity(
            fullName = entityToSave.fullName,
            email = resolvedEmail,
            phone = entityToSave.studentPhone.ifBlank { entityToSave.parentPhone },
            passwordHash = if (isOwner) PasswordHasher.hashPassword(manualPassword, salt) else AWAITING_OWNER_CREDENTIALS,
            salt = if (isOwner) salt else "",
            role = UserRole.STUDENT.name,
            branchId = entityToSave.branchId,
            schoolIdNo = finalStudentId,
            optionalExternalId = finalStudentId,
            gender = entityToSave.gender,
            dateOfBirth = entityToSave.dateOfBirth,
            homeAddress = entityToSave.homeAddress,
            classOrDepartment = entityToSave.className,
            fatherName = entityToSave.surname,
            linkedStudentCodesCsv = finalStudentId,
            connectedGoogleEmail = if (isRealEmail) resolvedEmail else "",
            isActive = true,
            isOwnerApproved = isOwner,
            ownerEncryptedPassword = encryptedVaultPass
        )
        if (canMergeGooglePlaceholder && existingByEmail != null) {
            dao.updateUser(userAccount.copy(id = existingByEmail.id))
        } else {
            dao.insertUser(userAccount)
        }

        dao.insertAuditLog(
            AuditLogEntity(
                action = if (isOwner) "Student Registered (Full DH 01 Form)" else "Student Submitted (Pending Owner ID/Pass)",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = finalStudentId,
                details = "${entityToSave.fullName} • ${entityToSave.learningLevelName} • ${entityToSave.className}"
            )
        )
        entityToSave.copy(id = savedId)
    }

    suspend fun updateStudent(student: StudentEntity, actor: UserAccountEntity) {
        require(actor.isSingleOwnerAccount()) {
            "Only the School Owner can edit a student profile after registration."
        }
        dao.updateStudent(student)
        if (student.studentCode.isNotBlank()) {
            val linkedUser = dao.getUserBySchoolIdNo(student.studentCode)
            if (linkedUser != null && !linkedUser.isSingleOwnerAccount()) {
                dao.updateUser(
                    linkedUser.copy(
                        fullName = student.fullName.ifBlank { linkedUser.fullName },
                        dateOfBirth = student.dateOfBirth,
                        gender = student.gender,
                        homeAddress = student.homeAddress,
                        classOrDepartment = student.className,
                        phone = student.studentPhone.ifBlank { student.parentPhone.ifBlank { linkedUser.phone } },
                        email = student.studentEmail.ifBlank { linkedUser.email },
                        fatherName = student.surname.ifBlank { linkedUser.fatherName }
                    )
                )
            }
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Updated",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Updated profile for ${student.fullName}"
            )
        )
    }

    suspend fun promoteStudent(
        student: StudentEntity,
        targetLevel: QuranLevelEntity,
        notes: String,
        actor: UserAccountEntity
    ) {
        val prevLevel = student.learningLevelName
        dao.updateStudent(
            student.copy(
                learningLevelId = targetLevel.id,
                learningLevelName = targetLevel.name
            )
        )
        dao.insertStudentMovement(
            StudentMovementEntity(
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                movementType = MovementType.LEVEL_PROMOTION.name,
                fromValue = prevLevel,
                toValue = targetLevel.name,
                effectiveDate = todayDate(),
                notes = notes.ifBlank { "Promoted while preserving permanent ID ${student.studentCode}" },
                authorizedBy = actor.fullName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Promoted",
                category = "ACADEMIC",
                actorName = "${actor.fullName} (UID:${actor.id})",
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "$prevLevel -> ${targetLevel.name} • actorUid=${actor.id} • role=${actor.role} • student=${student.studentCode}"
            )
        )
    }

    suspend fun transferStudentBranch(
        student: StudentEntity,
        targetBranch: BranchEntity,
        notes: String,
        actor: UserAccountEntity
    ) {
        val prevBranch = student.branchName
        dao.updateStudent(
            student.copy(
                branchId = targetBranch.id,
                branchName = targetBranch.name,
                status = StudentStatus.TRANSFERRED.name
            )
        )
        dao.insertStudentMovement(
            StudentMovementEntity(
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                movementType = MovementType.BRANCH_TRANSFER.name,
                fromValue = prevBranch,
                toValue = targetBranch.name,
                effectiveDate = todayDate(),
                notes = notes.ifBlank { "Transferred between branches; permanent ID ${student.studentCode} preserved" },
                authorizedBy = actor.fullName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Branch Transfer",
                category = "STUDENT",
                actorName = "${actor.fullName} (UID:${actor.id})",
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "$prevBranch -> ${targetBranch.name} (ID preserved) • actorUid=${actor.id} • role=${actor.role}"
            )
        )
    }

    // Teachers & Staff
    suspend fun saveTeacher(teacher: TeacherEntity, actor: UserAccountEntity) {
        if (teacher.id == 0L) {
            dao.insertTeacher(teacher)
        } else {
            dao.updateTeacher(teacher)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = if (teacher.id == 0L) "Teacher Added" else "Teacher Updated",
                category = "STAFF",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = teacher.fullName,
                details = "Qualifications: ${teacher.qualifications}"
            )
        )
    }

    suspend fun deleteTeacher(teacher: TeacherEntity, actor: UserAccountEntity): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can delete registered teachers."))
        }
        dao.deleteTeacherById(teacher.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Teacher Deleted",
                category = "STAFF",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = teacher.fullName,
                details = "Removed teacher record (${teacher.email.ifBlank { teacher.phone }})"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteStaff(staff: StaffEntity, actor: UserAccountEntity): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can delete staff records."))
        }
        dao.deleteStaffById(staff.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Staff Deleted",
                category = "STAFF",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = staff.fullName,
                details = "Removed staff record (${staff.jobTitle})"
            )
        )
        return Result.success(Unit)
    }

    suspend fun saveStaff(staff: StaffEntity, actor: UserAccountEntity) {
        if (staff.id == 0L) {
            dao.insertStaff(staff)
        } else {
            dao.updateStaff(staff)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = if (staff.id == 0L) "Staff Added" else "Staff Updated",
                category = "STAFF",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = staff.fullName,
                details = "${staff.jobTitle} — ${staff.department}"
            )
        )
    }

    // Classes, Subjects & Timetable
    suspend fun saveClass(schoolClass: SchoolClassEntity, actor: UserAccountEntity) {
        if (schoolClass.id == 0L) dao.insertClass(schoolClass) else dao.updateClass(schoolClass)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Class Saved",
                category = "ACADEMIC",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = schoolClass.name,
                details = "${schoolClass.levelName}, Teacher: ${schoolClass.teacherName}"
            )
        )
    }

    suspend fun saveSubject(subject: SubjectEntity, actor: UserAccountEntity) {
        if (subject.id == 0L) dao.insertSubject(subject) else dao.updateSubject(subject)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Subject Saved",
                category = "ACADEMIC",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = subject.code,
                details = "${subject.name} (${subject.className})"
            )
        )
    }

    suspend fun addTimetableSlot(
        slot: TimetableSlotEntity,
        actor: UserAccountEntity,
        allowOwnerOverride: Boolean = false
    ): Result<Long> {
        SchoolPolicyValidator.validateTimetableSlot(
            slot.dayGroup,
            slot.startTime,
            slot.endTime,
            allowOwnerOverride = allowOwnerOverride && actor.isSingleOwnerAccount()
        ).onFailure { return Result.failure(it) }
        val newId = dao.insertTimetableSlot(slot)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Timetable Slot Added",
                category = "TIMETABLE",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = slot.daysLabel,
                details = "${slot.startTime}–${slot.endTime} (${slot.dayGroup}): ${slot.sessionTitle}"
            )
        )
        return Result.success(newId)
    }

    suspend fun updateTimetableSlot(
        slot: TimetableSlotEntity,
        actor: UserAccountEntity,
        allowOwnerOverride: Boolean = false
    ): Result<Unit> {
        SchoolPolicyValidator.validateTimetableSlot(
            slot.dayGroup,
            slot.startTime,
            slot.endTime,
            allowOwnerOverride = allowOwnerOverride && actor.isSingleOwnerAccount()
        ).onFailure { return Result.failure(it) }
        dao.updateTimetableSlot(slot)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Timetable Updated",
                category = "TIMETABLE",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = slot.daysLabel,
                details = "${slot.startTime}–${slot.endTime} (Africa/Lagos): ${slot.sessionTitle}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteTimetableSlot(slot: TimetableSlotEntity, actor: UserAccountEntity): Result<Unit> {
        if (!actor.isSingleOwnerAccount() && !actor.hasPermission(DelegatedPermission.MANAGE_CLASSES)) {
            return Result.failure(SecurityException("Only the School Owner or Timetable Admin can delete slots."))
        }
        dao.deleteTimetableSlotById(slot.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Timetable Slot Deleted",
                category = "TIMETABLE",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = slot.daysLabel,
                details = "${slot.startTime}–${slot.endTime}: ${slot.sessionTitle}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun ensureMissingDefaultTimetableSlots() {
        val existing = dao.observeTimetable().first()
        if (existing.none { it.dayGroup.equals("THU", true) || it.daysLabel.contains("Thu", true) && !it.dayGroup.equals("NIGHT", true) }) {
            dao.insertTimetableSlot(
                TimetableSlotEntity(
                    dayGroup = "THU",
                    daysLabel = "Thursday (Alhamis)",
                    startTime = "After Subh (Prayer)",
                    endTime = "09:00 AM",
                    sessionTitle = "Thursday Morning Qur'an & Attendance",
                    levelName = "All Levels",
                    teacherName = "Assigned Ustadh / Ustadhah",
                    isMorningAttendanceOnly = true
                )
            )
        }
        if (existing.none { it.dayGroup.equals("BOARDING", true) || it.daysLabel.contains("Boarding", true) || it.daysLabel.contains("Kwana", true) }) {
            dao.insertTimetableSlot(
                TimetableSlotEntity(
                    dayGroup = "BOARDING",
                    daysLabel = "Daily — Boarding Students (Masu Kwana)",
                    startTime = "After Fajr / After Isha",
                    endTime = "09:30 PM",
                    sessionTitle = "Boarding Hifz, Muraja'ah & Supervised Study",
                    levelName = "Boarding Group",
                    teacherName = "Hostel Ustadh / Supervisor",
                    isMorningAttendanceOnly = false
                )
            )
        }
    }

    suspend fun updateQuranLevelMilestone(
        level: QuranLevelEntity,
        milestoneValue: Int,
        milestoneUnit: String,
        isUnitConfirmed: Boolean,
        description: String,
        objectives: String,
        actor: UserAccountEntity
    ): Result<Unit> {
        SchoolPolicyValidator.validateMilestoneUnit(milestoneValue, milestoneUnit)
            .onFailure { return Result.failure(it) }
        val cleanUnit = milestoneUnit.trim()
        val updated = level.copy(
            milestoneValue = milestoneValue.coerceAtLeast(0),
            milestoneUnit = cleanUnit,
            isUnitConfirmed = isUnitConfirmed && cleanUnit.isNotBlank(),
            targetJuzLabel = if (isUnitConfirmed && cleanUnit.isNotBlank()) {
                if (cleanUnit.equals("Arabic Letters", ignoreCase = true)) "Arabic Letters" else "Up to $milestoneValue $cleanUnit"
            } else {
                "Milestone: $milestoneValue (Unit Pending Confirmation)"
            },
            description = description.trim().ifBlank { level.description },
            objectives = objectives.trim().ifBlank { level.objectives }
        )
        dao.updateQuranLevel(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Qur'an Level Milestone Updated",
                category = "CURRICULUM",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = level.name,
                details = "Milestone=${updated.formattedMilestoneLabel()} (Confirmed=${updated.isUnitConfirmed})"
            )
        )
        return Result.success(Unit)
    }

    // Qur'an Learning Trackers (with safe offline sync queue for low-risk logs)
    suspend fun recordReadingLog(log: QuranReadingLogEntity): Result<Long> {
        SchoolPolicyValidator.validateQuranJuzAndPage(log.juzNumber, log.pageNumber)
            .onFailure { return Result.failure(it) }
        val id = dao.insertReadingLog(log)
        enqueueLowRiskOfflineSync(
            entityType = "QURAN_READING",
            tableName = "quran_reading_logs",
            summaryLabel = "Reading: ${log.studentCode} • ${log.surahName} (Juz ${log.juzNumber})",
            payload = JSONObject().apply {
                put("student_code", log.studentCode)
                put("surah_name", log.surahName)
                put("ayah_range", log.ayahRange)
                put("page_number", log.pageNumber)
                put("juz_number", log.juzNumber)
                put("reading_date", log.readingDate)
                put("quality", log.quality)
                put("teacher_comments", log.teacherComments)
            }
        )
        return Result.success(id)
    }

    suspend fun recordHifz(record: HifzRecordEntity): Result<Long> {
        SchoolPolicyValidator.validateQuranJuzAndPage(record.juzNumber)
            .onFailure { return Result.failure(it) }
        val id = dao.insertHifzRecord(record)
        enqueueLowRiskOfflineSync(
            entityType = "HIFZ",
            tableName = "hifz_records",
            summaryLabel = "Hifz: ${record.studentCode} • ${record.surahName} (Juz ${record.juzNumber})",
            payload = JSONObject().apply {
                put("student_code", record.studentCode)
                put("surah_name", record.surahName)
                put("ayah_range", record.ayahRange)
                put("juz_number", record.juzNumber)
                put("memorization_date", record.memorizationDate)
                put("teacher_assessment", record.teacherAssessment)
                put("revision_status", record.revisionStatus)
            }
        )
        return Result.success(id)
    }

    suspend fun recordMurajaah(log: MurajaahLogEntity): Result<Long> {
        val id = dao.insertMurajaahLog(log)
        enqueueLowRiskOfflineSync(
            entityType = "MURAJAAH",
            tableName = "murajaah_logs",
            summaryLabel = "Muraja'ah: ${log.studentCode} • ${log.assignedPortion}",
            payload = JSONObject().apply {
                put("student_code", log.studentCode)
                put("assigned_portion", log.assignedPortion)
                put("completed_portion", log.completedPortion)
                put("revision_date", log.revisionDate)
                put("mistakes_count", log.mistakesCount)
                put("performance", log.performance)
                put("teacher_feedback", log.teacherFeedback)
            }
        )
        return Result.success(id)
    }

    suspend fun recordKhatmulQuran(
        student: StudentEntity,
        completionDate: String,
        supervisingTeacher: String,
        notes: String,
        actor: UserAccountEntity
    ): KhatmulRecordEntity {
        val certCount = dao.countCertificates() + 1
        val certNumber = String.format(Locale.US, "DH-KH-%04d", certCount)
        val khatmul = KhatmulRecordEntity(
            studentId = student.id,
            studentCode = student.studentCode,
            studentName = student.fullName,
            completionDate = completionDate.ifBlank { todayDate() },
            supervisingTeacher = supervisingTeacher,
            verificationStatus = "VERIFIED",
            certificateNumber = certNumber,
            graduationNotes = notes,
            verifiedBy = actor.fullName
        )
        val id = dao.insertKhatmulRecord(khatmul)
        dao.updateStudent(student.copy(status = StudentStatus.GRADUATED.name))
        dao.insertCertificate(
            CertificateEntity(
                certificateNumber = certNumber,
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                title = "Khatmul Qur'an Completion Certificate",
                achievement = "Verified full completion of the Noble Qur'an at DARUL HIKAM01 (Damare, Yola South)",
                completionDate = khatmul.completionDate,
                signedBy = actor.fullName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Khatmul Qur'an Verified",
                category = "QURAN",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Verified completion and issued certificate $certNumber (no automatic fee charged while policy under review)"
            )
        )
        return khatmul.copy(id = id)
    }

    /**
     * Attendance marking with duplicate-prevention guard per student + date + sessionSlot.
     * Updating an already-recorded attendance entry requires an explicit documented correctionReason.
     */
    suspend fun markStudentAttendance(
        student: StudentEntity,
        dateLabel: String,
        status: AttendanceStatus,
        remarks: String,
        actor: UserAccountEntity,
        sessionSlot: String = "MORNING",
        correctionReason: String = ""
    ): Result<Unit> {
        val cleanSlot = sessionSlot.trim().uppercase(Locale.US).ifBlank { "MORNING" }
        val existing = dao.getAttendanceForStudentDateSlot(student.id, dateLabel, cleanSlot)
        if (existing != null) {
            if (existing.status == status.name && correctionReason.isBlank()) {
                return Result.failure(
                    IllegalStateException("Duplicate attendance blocked: ${student.studentCode} is already marked ${status.label} for $dateLabel ($cleanSlot).")
                )
            }
            if (correctionReason.isBlank()) {
                return Result.failure(
                    IllegalStateException("Attendance already recorded (${existing.status}) for $dateLabel ($cleanSlot). Provide a correction reason to update it.")
                )
            }
            dao.updateAttendance(
                existing.copy(
                    status = status.name,
                    remarks = remarks,
                    correctionReason = correctionReason.trim(),
                    markedBy = actor.fullName
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    action = "Attendance Corrected",
                    category = "ATTENDANCE",
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    targetRef = "${student.studentCode}/$dateLabel/$cleanSlot",
                    details = "${existing.status} -> ${status.name} | Reason: ${correctionReason.trim()}"
                )
            )
        } else {
            dao.insertAttendance(
                AttendanceRecordEntity(
                    studentId = student.id,
                    studentCode = student.studentCode,
                    studentName = student.fullName,
                    classId = student.classId,
                    className = student.className,
                    dateLabel = dateLabel,
                    status = status.name,
                    remarks = remarks,
                    markedBy = actor.fullName,
                    sessionSlot = cleanSlot,
                    correctionReason = ""
                )
            )
        }
        enqueueLowRiskOfflineSync(
            entityType = "ATTENDANCE",
            tableName = "attendance_records",
            summaryLabel = "Attendance: ${student.studentCode} • $dateLabel ($cleanSlot) = ${status.label}",
            payload = JSONObject().apply {
                put("student_code", student.studentCode)
                put("class_id", student.classId)
                put("session_date", dateLabel)
                put("session_slot", cleanSlot)
                put("status", status.name)
                put("remarks", remarks)
                put("correction_reason", correctionReason.trim())
            }
        )
        if (status == AttendanceStatus.ABSENT) {
            dao.insertNotification(
                NotificationEntity(
                    title = "Attendance Alert",
                    message = "${student.fullName} (${student.studentCode}) marked Absent on $dateLabel ($cleanSlot).",
                    category = "ATTENDANCE",
                    targetRole = UserRole.PARENT.name
                )
            )
        }
        return Result.success(Unit)
    }

    private suspend fun enqueueLowRiskOfflineSync(
        entityType: String,
        tableName: String,
        summaryLabel: String,
        payload: JSONObject
    ) {
        if (!SchoolPolicyValidator.isAllowedOfflineQueueTable(tableName)) return
        val opId = UUID.randomUUID().toString()
        payload.put("operation_id", opId)
        dao.insertSyncOperationIfNew(
            OfflineSyncOperationEntity(
                operationId = opId,
                entityType = entityType,
                tableName = tableName,
                summaryLabel = summaryLabel,
                payloadJson = payload.toString(),
                status = "PENDING"
            )
        )
    }

    suspend fun resolveSyncConflict(
        op: OfflineSyncOperationEntity,
        keepServerRecord: Boolean,
        actor: UserAccountEntity
    ) {
        val resolved = if (keepServerRecord) {
            op.copy(
                status = "SYNCED",
                serverConflictNote = "Resolved: Kept newer server record (approved by ${actor.fullName})",
                errorMessage = "",
                syncedAt = System.currentTimeMillis()
            )
        } else {
            op.copy(
                status = "PENDING",
                serverConflictNote = "Re-queued local correction by ${actor.fullName}",
                errorMessage = ""
            )
        }
        dao.updateSyncOperation(resolved)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Sync Conflict Resolved",
                category = "SYNC_AUDIT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = op.operationId.take(12),
                details = "${op.summaryLabel} -> ${if (keepServerRecord) "Kept Server Record" else "Re-queued Local Update"}"
            )
        )
    }

    // Fees, Receipts, Arrears & Immutable Payment Adjustments/Reversals
    suspend fun collectFeePayment(
        student: StudentEntity,
        feeType: FeeType,
        periodKey: String,
        amountNgn: Int,
        academicYear: String,
        actor: UserAccountEntity,
        isOnline: Boolean = true,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Result<FeePaymentEntity> {
        // 1. Financial posting strictly requires online confirmation
        SchoolPolicyValidator.validateOnlineRequiredForFinancialAction(isOnline)
            .onFailure { return Result.failure(it) }

        // 2. Enforce Khatmul ₦50,000 policy review gate
        val cfg = dao.getSchoolConfigSync() ?: SchoolConfigEntity()
        SchoolPolicyValidator.validateFeePolicyAllowed(feeType, cfg.khatmulFeePolicyApproved)
            .onFailure { return Result.failure(it) }

        if (amountNgn <= 0) {
            return Result.failure(IllegalArgumentException("Payment amount must be greater than ₦0."))
        }
        if (idempotencyKey.isNotBlank() && dao.countPaymentByIdempotencyKey(idempotencyKey) > 0) {
            return Result.failure(IllegalStateException("Duplicate submission prevented (idempotency key already processed)."))
        }
        if (feeType != FeeType.ARREARS) {
            val dupCount = dao.countActivePaymentForPeriod(student.id, feeType.name, periodKey.trim())
            if (dupCount > 0) {
                return Result.failure(
                    IllegalStateException("Duplicate ${feeType.label} for $periodKey already exists for ${student.studentCode}. Use authorized Payment Correction if adjusting.")
                )
            }
        }
        val nextNum = dao.countPayments() + 1
        val receiptNo = String.format(Locale.US, "RCP-DH-%05d", nextNum)
        val payment = FeePaymentEntity(
            receiptNumber = receiptNo,
            studentId = student.id,
            studentCode = student.studentCode,
            studentName = student.fullName,
            feeType = feeType.name,
            feePeriodKey = periodKey.trim(),
            amountNgn = amountNgn,
            academicYear = academicYear,
            paymentDateLabel = todayDate(),
            receivingOfficer = actor.fullName,
            branchId = student.branchId,
            idempotencyKey = idempotencyKey,
            adjustedAmountNgn = -1
        )
        val id = dao.insertPayment(payment)
        val openInvoice = dao.findOpenInvoiceForPeriod(student.id, feeType.name, periodKey.trim())
        if (openInvoice != null) {
            val newPaid = openInvoice.amountPaidNgn + amountNgn
            val nextStatus = if (newPaid >= openInvoice.amountDueNgn) InvoiceStatus.PAID.name else InvoiceStatus.PARTIAL.name
            dao.updateInvoice(openInvoice.copy(amountPaidNgn = newPaid, status = nextStatus))
        }
        if (feeType == FeeType.ARREARS && student.arrearsBalanceNgn > 0) {
            val remaining = (student.arrearsBalanceNgn - amountNgn).coerceAtLeast(0)
            dao.updateStudent(student.copy(arrearsBalanceNgn = remaining))
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Fee Payment Collected",
                category = "FINANCE",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = receiptNo,
                details = "${student.studentCode} paid ₦$amountNgn for ${feeType.label} ($periodKey)"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Payment Receipt Issued",
                message = "Receipt $receiptNo issued for ${student.fullName} (₦$amountNgn).",
                category = "FINANCE",
                targetRole = UserRole.PARENT.name
            )
        )
        return Result.success(payment.copy(id = id))
    }

    /**
     * Immutable financial adjustment / reversal:
     * Retains the original posted payment amountNgn untouched and appends a linked FeeCorrectionEntity
     * recording adjustmentType (ADJUSTMENT / REVERSAL / REFUND), before/after amounts, reason,
     * requestedBy, approvedBy, and audit log entry.
     */
    suspend fun correctPayment(
        payment: FeePaymentEntity,
        correctedAmountNgn: Int,
        reason: String,
        actor: UserAccountEntity,
        adjustmentType: String = "ADJUSTMENT",
        requestedBy: String = actor.fullName,
        isOnline: Boolean = true
    ): Result<Unit> {
        SchoolPolicyValidator.validateOnlineRequiredForFinancialAction(isOnline)
            .onFailure { return Result.failure(it) }
        if (reason.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Enter a clear documented reason (at least 5 characters) for this payment adjustment."))
        }
        if (correctedAmountNgn < 0) {
            return Result.failure(IllegalArgumentException("Adjusted amount cannot be negative."))
        }
        val cleanType = adjustmentType.trim().uppercase(Locale.US)
            .takeIf { it in setOf("ADJUSTMENT", "REVERSAL", "REFUND") } ?: "ADJUSTMENT"
        val previousEffective = payment.effectiveAmountNgn()
        dao.insertFeeCorrection(
            FeeCorrectionEntity(
                paymentId = payment.id,
                receiptNumber = payment.receiptNumber,
                studentCode = payment.studentCode,
                originalAmountNgn = previousEffective,
                correctedAmountNgn = correctedAmountNgn,
                reason = reason.trim(),
                authorizedBy = actor.fullName,
                adjustmentType = cleanType,
                requestedBy = requestedBy.trim().ifBlank { actor.fullName }
            )
        )
        // Preserve original posted amountNgn immutably; store net adjusted amount separately
        dao.updatePayment(
            payment.copy(
                isCorrected = true,
                adjustedAmountNgn = correctedAmountNgn,
                correctionSummary = "[$cleanType] Original ₦${payment.amountNgn} → Net ₦$correctedAmountNgn | Req: ${requestedBy.ifBlank { actor.fullName }} | Approved: ${actor.fullName} | ${reason.trim()}"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Payment $cleanType Recorded",
                category = "FINANCE_AUDIT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = payment.receiptNumber,
                details = "Original ₦${payment.amountNgn} (prev net ₦$previousEffective) -> Net ₦$correctedAmountNgn | Req: $requestedBy | Reason: ${reason.trim()}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateStudentArrears(
        student: StudentEntity,
        newArrearsNgn: Int,
        reason: String,
        actor: UserAccountEntity
    ) {
        val safeBalance = newArrearsNgn.coerceAtLeast(0)
        dao.updateStudent(student.copy(arrearsBalanceNgn = safeBalance))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Arrears Updated",
                category = "FINANCE",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Arrears set to ₦$safeBalance ($reason)"
            )
        )
    }

    // Exams, Grading, Results & Certificates
    suspend fun createExam(exam: ExamEntity, actor: UserAccountEntity) {
        dao.insertExam(exam)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Exam Created",
                category = "EXAMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = exam.title,
                details = "${exam.className} — ${exam.subjectName} (${exam.examDateLabel})"
            )
        )
    }

    suspend fun updateGradeScale(scale: GradeScaleEntity, actor: UserAccountEntity) {
        dao.updateGradeScale(scale)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Grading Scale Updated",
                category = "EXAMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = scale.gradeLetter,
                details = "${scale.minScore}–${scale.maxScore}: ${scale.remark}"
            )
        )
    }

    suspend fun submitExamResult(
        exam: ExamEntity,
        student: StudentEntity,
        score: Int,
        teacherComment: String,
        scales: List<GradeScaleEntity>,
        actor: UserAccountEntity
    ) {
        val boundedScore = score.coerceIn(0, exam.maxScore)
        val percentage = if (exam.maxScore > 0) (boundedScore * 100) / exam.maxScore else boundedScore
        val matched = scales.firstOrNull { percentage in it.minScore..it.maxScore }
        val result = ExamResultEntity(
            examId = exam.id,
            examTitle = exam.title,
            academicSession = exam.academicSession,
            studentId = student.id,
            studentCode = student.studentCode,
            studentName = student.fullName,
            className = student.className,
            subjectName = exam.subjectName,
            score = boundedScore,
            maxScore = exam.maxScore,
            gradeLetter = matched?.gradeLetter ?: if (percentage >= 50) "P" else "F",
            remark = matched?.remark ?: "Evaluated",
            teacherComment = teacherComment.trim(),
            approvalStatus = ApprovalStatus.DRAFT.name,
            enteredBy = actor.fullName
        )
        dao.insertExamResult(result)
    }

    suspend fun approveExamResult(
        result: ExamResultEntity,
        adminRemark: String,
        actor: UserAccountEntity
    ) {
        dao.updateExamResult(
            result.copy(
                approvalStatus = ApprovalStatus.APPROVED.name,
                adminRemark = adminRemark.ifBlank { "Approved by ${actor.fullName}" }
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Examination Result Published",
                message = "${result.subjectName} result for ${result.studentName} (${result.gradeLetter}) is approved.",
                category = "RESULTS",
                targetRole = "ALL"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Exam Result Approved",
                category = "EXAMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = "${result.studentCode}/${result.subjectName}",
                details = "Score ${result.score}/${result.maxScore} (${result.gradeLetter})"
            )
        )
    }

    suspend fun issueCertificate(
        student: StudentEntity,
        title: String,
        achievement: String,
        actor: UserAccountEntity
    ): CertificateEntity {
        val next = dao.countCertificates() + 1
        val certNo = String.format(Locale.US, "DH-CERT-%04d", next)
        val cert = CertificateEntity(
            certificateNumber = certNo,
            studentId = student.id,
            studentCode = student.studentCode,
            studentName = student.fullName,
            title = title.trim(),
            achievement = achievement.trim(),
            completionDate = todayDate(),
            signedBy = actor.fullName
        )
        val id = dao.insertCertificate(cert)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Certificate Issued",
                category = "CERTIFICATES",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = certNo,
                details = "Issued '$title' to ${student.studentCode}"
            )
        )
        return cert.copy(id = id)
    }

    // Announcements, Notifications, Messages, Gallery & Calendar
    suspend fun publishAnnouncement(
        title: String,
        body: String,
        category: String,
        imageUri: String,
        isPinned: Boolean,
        actor: UserAccountEntity
    ) {
        dao.insertAnnouncement(
            AnnouncementEntity(
                title = title.trim(),
                body = body.trim(),
                category = category,
                imageUri = imageUri,
                publishedBy = actor.fullName,
                publishedDateLabel = todayDate(),
                isPinned = isPinned
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Announcement: ${title.trim()}",
                message = body.trim().take(120),
                category = "ANNOUNCEMENT",
                targetRole = "ALL"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Announcement Published",
                category = "COMMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = title.trim(),
                details = category
            )
        )
    }

    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)

    suspend fun sendMessage(
        senderName: String,
        senderRole: String,
        recipientRole: String,
        subject: String,
        body: String,
        studentCodeRef: String
    ) {
        dao.insertMessage(
            SchoolMessageEntity(
                senderName = senderName,
                senderRole = senderRole,
                recipientRole = recipientRole,
                subject = subject.trim(),
                body = body.trim(),
                studentCodeRef = studentCodeRef.trim().uppercase(Locale.US),
                timestampLabel = dateTimeFormatter.format(Date())
            )
        )
    }

    fun observeHiddenSocialItemKeys(): Flow<Set<String>> =
        prefs.hiddenSocialItemsJson.map { decodeStringSetJson(it) }

    fun observeInterestingSocialItemKeys(): Flow<Set<String>> =
        prefs.interestingSocialItemsJson.map { decodeStringSetJson(it) }

    fun observeSavedSocialItemKeys(): Flow<Set<String>> =
        prefs.savedSocialItemsJson.map { decodeStringSetJson(it) }

    suspend fun setSocialItemHidden(key: String, hidden: Boolean) {
        val clean = key.trim()
        if (clean.isBlank()) return
        val current = decodeStringSetJson(prefs.hiddenSocialItemsJson.first()).toMutableSet()
        if (hidden) current.add(clean) else current.remove(clean)
        prefs.setHiddenSocialItemsJson(encodeStringSetJson(current))
    }

    suspend fun toggleInterestingSocialItem(key: String): Boolean {
        val clean = key.trim()
        if (clean.isBlank()) return false
        val current = decodeStringSetJson(prefs.interestingSocialItemsJson.first()).toMutableSet()
        val nowOn = if (clean in current) {
            current.remove(clean)
            false
        } else {
            current.add(clean)
            true
        }
        prefs.setInterestingSocialItemsJson(encodeStringSetJson(current))
        return nowOn
    }

    suspend fun toggleSavedSocialItem(key: String): Boolean {
        val clean = key.trim()
        if (clean.isBlank()) return false
        val current = decodeStringSetJson(prefs.savedSocialItemsJson.first()).toMutableSet()
        val nowSaved = if (clean in current) {
            current.remove(clean)
            false
        } else {
            current.add(clean)
            true
        }
        prefs.setSavedSocialItemsJson(encodeStringSetJson(current))
        return nowSaved
    }

    /**
     * Forwards a post, announcement, or message inside DH 01 direct messaging while preserving
     * attribution and strictly enforcing active/non-revoked checks on both sender and recipient.
     */
    suspend fun forwardSocialItem(
        sender: UserAccountEntity,
        recipient: UserAccountEntity,
        forwardedBody: String,
        languageCode: String
    ): Result<Unit> {
        val reg = getRevokedRegistry()
        if (!sender.isActive || (!sender.isSingleOwnerAccount() && reg.isUserRevoked(
                schoolIdNo = sender.schoolIdNo,
                email = sender.email,
                connectedGoogleEmail = sender.connectedGoogleEmail,
                userId = sender.id.toString()
            ))
        ) {
            return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
        }
        if (!recipient.isActive || !recipient.isOwnerApproved || (!recipient.isSingleOwnerAccount() && reg.isUserRevoked(
                schoolIdNo = recipient.schoolIdNo,
                email = recipient.email,
                connectedGoogleEmail = recipient.connectedGoogleEmail,
                userId = recipient.id.toString()
            ))
        ) {
            val msg = when (languageCode.lowercase(Locale.US)) {
                "ar" -> "لا يمكن إعادة التوجيه إلى مستخدم موقوف أو محظور."
                "en" -> "Cannot forward to a suspended or blocked user."
                else -> "Ba za a iya tura wa mai amfani da aka dakatar ko aka toshe ba."
            }
            return Result.failure(IllegalStateException(msg))
        }
        val cleanBody = forwardedBody.trim()
        if (cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Forwarded content cannot be empty."))
        }
        val senderId = sender.schoolIdNo.ifBlank { sender.email }.uppercase(Locale.US)
        val targetId = recipient.schoolIdNo.ifBlank { recipient.email }.uppercase(Locale.US)
        val threadKey = listOf(senderId, targetId).sorted().joinToString("|")
        sendMessage(
            senderName = "${sender.fullName} ($senderId)",
            senderRole = sender.role,
            recipientRole = "${recipient.fullName} ($targetId)",
            subject = "CHAT:$threadKey",
            body = cleanBody,
            studentCodeRef = targetId
        )
        return Result.success(Unit)
    }

    private fun decodeStringSetJson(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            val out = LinkedHashSet<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotBlank()) out.add(item)
            }
            out
        }.getOrDefault(emptySet())
    }

    private fun encodeStringSetJson(values: Set<String>): String {
        val arr = org.json.JSONArray()
        values.sorted().forEach { arr.put(it) }
        return arr.toString()
    }

    suspend fun addGalleryItem(item: GalleryItemEntity, actor: UserAccountEntity) {
        dao.insertGalleryItem(item)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Gallery Media Added",
                category = "GALLERY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = item.title,
                details = item.category
            )
        )
    }

    suspend fun addCalendarEvent(event: CalendarEventEntity, actor: UserAccountEntity) {
        dao.insertCalendarEvent(event)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Calendar Event Added",
                category = "CALENDAR",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = event.title,
                details = "${event.eventType} (${event.dateLabel})"
            )
        )
    }

    suspend fun updateCalendarEvent(event: CalendarEventEntity, actor: UserAccountEntity) {
        dao.updateCalendarEvent(event)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Calendar Event Updated",
                category = "CALENDAR",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = event.title,
                details = "${event.eventType} (${event.dateLabel} | ${event.hijriNote})"
            )
        )
    }

    suspend fun deleteCalendarEvent(event: CalendarEventEntity, actor: UserAccountEntity) {
        dao.deleteCalendarEventById(event.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Calendar Event Deleted",
                category = "CALENDAR",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = event.title,
                details = "${event.eventType} (${event.dateLabel})"
            )
        )
    }

    suspend fun deletePostCommentById(commentId: Long) {
        dao.deletePostCommentById(commentId)
    }

    suspend fun setHijriOffsetDays(offsetDays: Int) {
        prefs.setHijriOffsetDays(offsetDays)
    }

    suspend fun updateNotificationPrefs(updated: NotificationPrefs) {
        prefs.updateNotificationPrefs(updated)
    }

    // Student Self-Registration (App Download -> Instant DH-ID & Read-Only Student Role)
    suspend fun selfRegisterAsStudent(
        fullName: String,
        dateOfBirth: String,
        gender: String,
        photoUri: String,
        homeAddress: String,
        parentName: String,
        parentPhone: String,
        level: QuranLevelEntity,
        schoolClass: SchoolClassEntity,
        branch: BranchEntity,
        actor: UserAccountEntity
    ): Result<Pair<StudentEntity, UserAccountEntity>> {
        if (fullName.isBlank() || homeAddress.isBlank() || parentName.isBlank() || parentPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter student name, address, guardian name, and phone."))
        }
        val code = generateNextStudentCode()
        val year = currentYear()
        val student = StudentEntity(
            studentCode = code,
            fullName = fullName.trim(),
            dateOfBirth = dateOfBirth.trim(),
            gender = gender,
            photoUri = photoUri,
            homeAddress = homeAddress.trim(),
            parentName = parentName.trim(),
            parentPhone = parentPhone.trim(),
            parentEmail = actor.email,
            emergencyContact = parentPhone.trim(),
            previousExperience = "Self-Registered via App",
            learningLevelId = level.id,
            learningLevelName = level.name,
            classId = schoolClass.id,
            className = schoolClass.name,
            branchId = branch.id,
            branchName = branch.name,
            admissionYear = year,
            admissionDate = todayDate(),
            status = StudentStatus.ACTIVE.name,
            arrearsBalanceNgn = 0
        )
        val studentId = dao.insertStudent(student)
        val savedStudent = student.copy(id = studentId)

        val existingCodes = actor.linkedStudentCodesCsv
            .split(",")
            .map { it.trim().uppercase(Locale.US) }
            .filter { it.isNotBlank() }
        val updatedCodes = (existingCodes + code).distinct().joinToString(",")
        // Enforce strict non-admin Student privileges for self-registered students
        val currentRole = enumValues<UserRole>().firstOrNull { it.name == actor.role } ?: UserRole.STUDENT
        val safeRole = if (currentRole == UserRole.PARENT || currentRole == UserRole.STUDENT) {
            UserRole.STUDENT
        } else {
            currentRole
        }
        val updatedUser = actor.copy(
            fullName = fullName.trim(),
            role = safeRole.name,
            branchId = branch.id,
            linkedStudentCodesCsv = updatedCodes,
            canViewReports = if (safeRole.isReadOnlyAppUser()) false else actor.canViewReports,
            canEditRecords = if (safeRole.isReadOnlyAppUser()) false else actor.canEditRecords,
            canApproveRecords = if (safeRole.isReadOnlyAppUser()) false else actor.canApproveRecords,
            canDeleteRecords = if (safeRole.isReadOnlyAppUser()) false else actor.canDeleteRecords
        )
        dao.updateUser(updatedUser)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Self-Registered",
                category = "STUDENT",
                actorName = updatedUser.fullName,
                actorRole = updatedUser.role,
                targetRef = code,
                details = "Self-enrolled into ${schoolClass.name} (${level.name}) with read-only app protection"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Welcome ${savedStudent.fullName}",
                message = "Registered in ${schoolClass.name} with permanent ID $code.",
                category = "ADMISSION",
                targetRole = "ALL"
            )
        )
        return Result.success(savedStudent to updatedUser)
    }

    // Community Feed: Posts, Reels, Videos, Event Highlights, Likes & Comments
    suspend fun createCommunityPost(
        authorUid: String,
        authorName: String,
        authorRole: String,
        classTag: String,
        postType: PostType,
        title: String,
        caption: String,
        mediaUri: String,
        mediaType: String,
        eventDateLabel: String
    ): CommunityPostEntity {
        val docId = "post_${System.currentTimeMillis()}"
        val entity = CommunityPostEntity(
            cloudDocId = docId,
            authorUid = authorUid,
            authorName = authorName,
            authorRole = authorRole,
            classTag = classTag.ifBlank { "All Classes" },
            postType = postType.name,
            title = title.trim(),
            caption = caption.trim(),
            mediaUri = mediaUri,
            mediaType = mediaType,
            eventDateLabel = eventDateLabel.trim(),
            createdDateLabel = dateTimeFormatter.format(Date())
        )
        val id = dao.insertCommunityPost(entity)
        return entity.copy(id = id)
    }

    suspend fun toggleLikePost(post: CommunityPostEntity): CommunityPostEntity {
        val nextLiked = !post.isLikedByMe
        val nextCount = (post.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        val updated = post.copy(isLikedByMe = nextLiked, likesCount = nextCount)
        dao.updateCommunityPost(updated)
        return updated
    }

    suspend fun addCommentToPost(
        post: CommunityPostEntity,
        authorUid: String,
        authorName: String,
        authorRole: String,
        body: String
    ): CommunityPostEntity {
        dao.insertPostComment(
            PostCommentEntity(
                postId = post.id,
                authorUid = authorUid,
                authorName = authorName,
                authorRole = authorRole,
                body = body.trim(),
                timestampLabel = dateTimeFormatter.format(Date())
            )
        )
        val updated = post.copy(commentsCount = post.commentsCount + 1)
        dao.updateCommunityPost(updated)
        return updated
    }

    suspend fun mergeCloudCommunityPosts(
        cloudPosts: List<Pair<String, com.example.data.remote.CloudCommunityPost>>
    ) {
        for ((docId, remote) in cloudPosts) {
            if (docId.isBlank() || remote.title.isBlank()) continue
            val existing = dao.getCommunityPostByCloudDocId(docId)
            val createdMs = remote.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            if (existing != null) {
                dao.updateCommunityPost(
                    existing.copy(
                        title = remote.title,
                        caption = remote.caption,
                        classTag = remote.classTag.ifBlank { existing.classTag },
                        postType = remote.postType.ifBlank { existing.postType },
                        mediaType = remote.mediaType.ifBlank { existing.mediaType },
                        eventDateLabel = remote.eventDateLabel.ifBlank { existing.eventDateLabel },
                        likesCount = maxOf(0, remote.likesCount.toInt()),
                        commentsCount = maxOf(0, remote.commentsCount.toInt())
                    )
                )
            } else {
                dao.insertCommunityPost(
                    CommunityPostEntity(
                        cloudDocId = docId,
                        authorUid = remote.authorId,
                        authorName = remote.authorName.ifBlank { "Member" },
                        authorRole = remote.authorRole.ifBlank { UserRole.STUDENT.name },
                        classTag = remote.classTag.ifBlank { "All Classes" },
                        postType = remote.postType.ifBlank { PostType.POST.name },
                        title = remote.title,
                        caption = remote.caption,
                        mediaType = remote.mediaType.ifBlank { "TEXT" },
                        eventDateLabel = remote.eventDateLabel,
                        likesCount = maxOf(0, remote.likesCount.toInt()),
                        commentsCount = maxOf(0, remote.commentsCount.toInt()),
                        createdDateLabel = dateTimeFormatter.format(Date(createdMs)),
                        createdAt = createdMs
                    )
                )
            }
        }
    }

    suspend fun incrementPostShareCount(post: CommunityPostEntity) {
        dao.updateCommunityPost(post.copy(sharesCount = post.sharesCount + 1))
    }

    suspend fun setPostFeedbackState(post: CommunityPostEntity, feedbackState: String) {
        dao.updateCommunityPost(post.copy(feedbackState = feedbackState))
    }

    suspend fun updateCommunityPost(
        original: CommunityPostEntity,
        actor: UserAccountEntity,
        actorUid: String,
        classTag: String,
        postType: PostType,
        title: String,
        caption: String,
        mediaUri: String,
        mediaType: String,
        eventDateLabel: String
    ): Result<CommunityPostEntity> {
        if (!actor.isSingleOwnerAccount() && original.authorUid != actorUid) {
            return Result.failure(SecurityException("Only the School Owner or the post author can edit or replace this post."))
        }
        val cleanTitle = title.trim()
        val cleanCaption = caption.trim()
        if (cleanTitle.isBlank() || cleanCaption.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a title and caption."))
        }
        val updated = original.copy(
            classTag = classTag.trim().ifBlank { "All Classes" },
            postType = postType.name,
            title = cleanTitle,
            caption = cleanCaption,
            mediaUri = mediaUri,
            mediaType = if (mediaUri.isBlank()) "TEXT" else mediaType.ifBlank { "IMAGE" },
            eventDateLabel = eventDateLabel.trim()
        )
        dao.updateCommunityPost(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Post / Media Updated",
                category = "COMMUNITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = cleanTitle.take(60),
                details = "Type: ${postType.name}, Media: ${updated.mediaType}"
            )
        )
        return Result.success(updated)
    }

    suspend fun deleteCommunityPost(
        post: CommunityPostEntity,
        actor: UserAccountEntity,
        actorUid: String
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount() && post.authorUid != actorUid) {
            return Result.failure(SecurityException("Only the School Owner or the post author can delete this post."))
        }
        dao.deleteCommentsForPost(post.id)
        dao.deleteCommunityPostById(post.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Post / Media Deleted",
                category = "COMMUNITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = post.title.take(60),
                details = "Deleted ${post.postType} by ${post.authorName}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun createSavedCollection(ownerUserId: String, ownerName: String, name: String): SavedCollectionEntity {
        val clean = name.trim()
        val entity = SavedCollectionEntity(ownerUserId = ownerUserId, ownerName = ownerName, name = clean)
        val id = dao.insertSavedCollection(entity)
        return entity.copy(id = id)
    }

    suspend fun toggleSaveItemInCollection(
        collectionId: Long,
        postId: Long,
        itemType: String,
        title: String,
        refKey: String
    ) {
        dao.insertSavedCollectionItem(
            SavedCollectionItemEntity(
                collectionId = collectionId,
                postId = postId,
                itemType = itemType,
                title = title,
                refKey = refKey
            )
        )
    }

    suspend fun removeSavedCollectionItem(collectionId: Long, refKey: String) {
        dao.deleteSavedCollectionItemByRef(collectionId, refKey)
    }

    // Video & TTS Preferences
    suspend fun setVideoAutoPlay(enabled: Boolean) = prefs.setVideoAutoPlay(enabled)
    suspend fun setVideoAutoScroll(enabled: Boolean) = prefs.setVideoAutoScroll(enabled)
    suspend fun setTtsSpeechRate(rate: Float) = prefs.setTtsSpeechRate(rate)
    suspend fun setTtsPitch(pitch: Float) = prefs.setTtsPitch(pitch)
    suspend fun setTtsAutoSpeak(enabled: Boolean) = prefs.setTtsAutoSpeak(enabled)
    suspend fun setConfirmBeforeActions(enabled: Boolean) = prefs.setConfirmBeforeActions(enabled)
    suspend fun updateExtendedSettings(updated: com.example.data.local.ExtendedSettingsPrefs) =
        prefs.updateExtendedSettings(updated)

    suspend fun clearPendingLoginChallengesOnly(actor: UserAccountEntity): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can clear pending login challenges."))
        }
        dao.clearPendingLoginChallenges()
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Cleared Pending Login Challenges",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = "LOGIN_CHALLENGES",
                details = "Cleared stale pending device challenges without modifying accounts or school records."
            )
        )
        return Result.success(Unit)
    }

    // DH Assistant Persistent History & Library
    fun observeAssistantSessionsForUser(ownerUserId: String, isOwner: Boolean): Flow<List<AssistantSessionEntity>> =
        if (isOwner) dao.observeAllAssistantSessions() else dao.observeAssistantSessionsForUser(ownerUserId)

    fun observeAssistantMessages(sessionId: Long): Flow<List<AssistantMessageEntity>> =
        dao.observeAssistantMessages(sessionId)

    suspend fun getAssistantMessagesSync(sessionId: Long): List<AssistantMessageEntity> =
        dao.getAssistantMessagesSync(sessionId)

    suspend fun createAssistantSession(
        ownerUserId: String,
        ownerName: String,
        ownerRole: String,
        title: String
    ): AssistantSessionEntity {
        val entity = AssistantSessionEntity(
            ownerUserId = ownerUserId,
            ownerName = ownerName,
            ownerRole = ownerRole,
            title = title.trim().ifBlank { "New Chat" }.take(60)
        )
        val id = dao.insertAssistantSession(entity)
        return entity.copy(id = id)
    }

    suspend fun touchAssistantSession(sessionId: Long, title: String) {
        dao.touchAssistantSession(sessionId, title.trim().take(60), System.currentTimeMillis())
    }

    suspend fun deleteAssistantSession(sessionId: Long) {
        dao.deleteAssistantMessagesForSession(sessionId)
        dao.deleteAssistantSession(sessionId)
    }

    suspend fun insertAssistantMessage(message: AssistantMessageEntity): AssistantMessageEntity {
        val id = dao.insertAssistantMessage(message)
        return message.copy(id = id)
    }

    suspend fun updateAssistantMessageFeedback(messageId: Long, feedbackState: String) {
        dao.updateAssistantMessageFeedback(messageId, feedbackState)
    }

    suspend fun updateAssistantMessageReply(
        messageId: Long,
        text: String,
        generatedImageUri: String = "",
        suggestedRoute: String = "",
        suggestedRouteLabel: String = ""
    ) {
        dao.updateAssistantMessageReply(messageId, text, generatedImageUri, suggestedRoute, suggestedRouteLabel)
    }

    suspend fun addAssistantLibraryItem(item: AssistantLibraryItemEntity): AssistantLibraryItemEntity {
        val id = dao.insertAssistantLibraryItem(item)
        return item.copy(id = id)
    }

    suspend fun deleteAssistantLibraryItem(id: Long) {
        dao.deleteAssistantLibraryItem(id)
    }

    suspend fun toggleFollow(
        followerUid: String,
        targetId: String,
        targetName: String,
        targetRole: String,
        targetType: String
    ): Boolean {
        val existing = dao.findFollow(followerUid, targetId)
        return if (existing != null) {
            dao.deleteFollow(followerUid, targetId)
            false
        } else {
            dao.insertFollow(
                UserFollowEntity(
                    followerUid = followerUid,
                    targetId = targetId,
                    targetName = targetName,
                    targetRole = targetRole,
                    targetType = targetType
                )
            )
            true
        }
    }

    suspend fun toggleEventRsvp(
        eventId: Long,
        userUid: String,
        userName: String,
        status: String
    ): Boolean {
        val existing = dao.findEventRsvp(eventId, userUid)
        return if (existing != null && existing.status == status) {
            dao.deleteEventRsvp(eventId, userUid)
            false
        } else {
            if (existing != null) dao.deleteEventRsvp(eventId, userUid)
            dao.insertEventRsvp(
                EventRsvpEntity(
                    eventId = eventId,
                    userUid = userUid,
                    userName = userName,
                    status = status
                )
            )
            true
        }
    }

    // Class-by-Class Lessons & Student Study Submissions + Teacher Improvement ("Malami Yana Ingantawa")
    suspend fun addClassLesson(lesson: ClassLessonEntity, actor: UserAccountEntity) {
        dao.insertClassLesson(lesson)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Class Lesson Added",
                category = "CLASSROOM",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = lesson.className,
                details = "${lesson.weekLabel}: ${lesson.title}"
            )
        )
    }

    suspend fun submitStudentStudy(
        ownerUid: String,
        student: StudentEntity,
        schoolClass: SchoolClassEntity,
        category: StudyCategory,
        surahOrTopic: String,
        notes: String,
        mediaUri: String,
        mediaType: String
    ): StudySubmissionEntity {
        val now = System.currentTimeMillis()
        val docId = "sub_${student.studentCode}_$now"
        val entity = StudySubmissionEntity(
            cloudDocId = docId,
            studentOwnerUid = ownerUid,
            studentId = student.id,
            studentCode = student.studentCode,
            studentName = student.fullName,
            classId = schoolClass.id,
            className = schoolClass.name,
            studyCategory = category.name,
            surahOrTopic = surahOrTopic.trim(),
            studentNotes = notes.trim(),
            mediaUri = mediaUri,
            mediaType = mediaType,
            status = SubmissionStatus.SUBMITTED.name,
            submittedDateLabel = dateTimeFormatter.format(Date()),
            createdAt = now,
            updatedAt = now
        )
        val id = dao.insertStudySubmission(entity)
        return entity.copy(id = id)
    }

    suspend fun reviewStudentStudy(
        submission: StudySubmissionEntity,
        status: SubmissionStatus,
        gradeScore: Int,
        feedback: String,
        teacher: UserAccountEntity
    ): StudySubmissionEntity {
        val boundedScore = gradeScore.coerceIn(0, 100)
        val updated = submission.copy(
            status = status.name,
            gradeScore = boundedScore,
            teacherFeedback = feedback.trim(),
            reviewedBy = teacher.fullName,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateStudySubmission(updated)
        dao.insertNotification(
            NotificationEntity(
                title = "Teacher Reviewed Study (${submission.studentCode})",
                message = "${teacher.fullName} marked '${submission.surahOrTopic}' as ${status.label} ($boundedScore%).",
                category = "ACADEMIC",
                targetRole = "ALL"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Study Reviewed by Teacher",
                category = "CLASSROOM",
                actorName = teacher.fullName,
                actorRole = teacher.role,
                targetRef = submission.studentCode,
                details = "${submission.surahOrTopic} -> ${status.label} ($boundedScore%)"
            )
        )
        return updated
    }

    // Real JSON Backup Export
    suspend fun buildBackupJson(
        studentsList: List<StudentEntity>,
        paymentsList: List<FeePaymentEntity>,
        teachersList: List<TeacherEntity>,
        classesList: List<SchoolClassEntity>,
        examsList: List<ExamResultEntity>,
        actor: UserAccountEntity
    ): String {
        val root = JSONObject().apply {
            put("app", "DARUL HIKAM01")
            put("exportedAt", dateTimeFormatter.format(Date()))
            put("exportedBy", actor.fullName)
            put("studentCount", studentsList.size)
            put("paymentCount", paymentsList.size)
            put("students", JSONArray().apply {
                studentsList.forEach { s ->
                    put(JSONObject().apply {
                        put("studentCode", s.studentCode)
                        put("fullName", s.fullName)
                        put("learningLevel", s.learningLevelName)
                        put("branch", s.branchName)
                        put("status", s.status)
                        put("arrearsNgn", s.arrearsBalanceNgn)
                    })
                }
            })
            put("payments", JSONArray().apply {
                paymentsList.forEach { p ->
                    put(JSONObject().apply {
                        put("receiptNumber", p.receiptNumber)
                        put("studentCode", p.studentCode)
                        put("feeType", p.feeType)
                        put("period", p.feePeriodKey)
                        put("amountNgn", p.amountNgn)
                        put("date", p.paymentDateLabel)
                    })
                }
            })
            put("teachersCount", teachersList.size)
            put("classesCount", classesList.size)
            put("examResultsCount", examsList.size)
        }
        val stamp = dateTimeFormatter.format(Date())
        prefs.setLastBackupLabel("Last backup: $stamp (${studentsList.size} students, ${paymentsList.size} receipts)")
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Database Backup Created",
                category = "BACKUP",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = "JSON Snapshot",
                details = "${studentsList.size} students, ${paymentsList.size} payments exported"
            )
        )
        return root.toString(2)
    }

    // Master v1.0: Monthly / Annual Fee Invoice Generation (respects Khatmul policy review gate)
    suspend fun generateInvoicesForActiveStudents(
        studentsList: List<StudentEntity>,
        feeType: FeeType,
        periodKey: String,
        amountNgn: Int,
        dueDateLabel: String,
        actor: UserAccountEntity
    ): Result<Int> {
        val cfg = dao.getSchoolConfigSync() ?: SchoolConfigEntity()
        SchoolPolicyValidator.validateFeePolicyAllowed(feeType, cfg.khatmulFeePolicyApproved)
            .onFailure { return Result.failure(it) }
        if (amountNgn <= 0) {
            return Result.failure(IllegalArgumentException("Invoice amount must be greater than ₦0."))
        }
        val cleanPeriod = periodKey.trim()
        if (cleanPeriod.isBlank()) {
            return Result.failure(IllegalArgumentException("Billing period is required (e.g. 2026-12 or 2026/2027)."))
        }
        val activeStudents = studentsList.filter { it.status == StudentStatus.ACTIVE.name }
        var createdCount = 0
        var seq = dao.countInvoices()
        for (st in activeStudents) {
            if (dao.countActiveInvoiceForPeriod(st.id, feeType.name, cleanPeriod) > 0) continue
            seq += 1
            val invNo = String.format(Locale.US, "INV-DH-%05d", seq)
            dao.insertInvoice(
                FeeInvoiceEntity(
                    invoiceNumber = invNo,
                    studentId = st.id,
                    studentCode = st.studentCode,
                    studentName = st.fullName,
                    branchId = st.branchId,
                    feeType = feeType.name,
                    feePeriodKey = cleanPeriod,
                    amountDueNgn = amountNgn,
                    amountPaidNgn = 0,
                    status = InvoiceStatus.UNPAID.name,
                    dueDateLabel = dueDateLabel.ifBlank { todayDate() },
                    issuedBy = actor.fullName
                )
            )
            createdCount++
        }
        if (createdCount > 0) {
            dao.insertAuditLog(
                AuditLogEntity(
                    action = "Fee Invoices Generated",
                    category = "FINANCE",
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    targetRef = "$cleanPeriod (${feeType.label})",
                    details = "Generated $createdCount ${feeType.label} invoices at ₦$amountNgn each"
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    title = "${feeType.label} Invoices Issued ($cleanPeriod)",
                    message = "$createdCount student invoices generated (₦$amountNgn due ${dueDateLabel.ifBlank { todayDate() }}).",
                    category = "FINANCE",
                    targetRole = UserRole.PARENT.name
                )
            )
        }
        return Result.success(createdCount)
    }

    // Master v1.0: Student Withdrawal & Reactivation (Permanent Student ID is NEVER changed or reused)
    suspend fun withdrawStudent(student: StudentEntity, reason: String, actor: UserAccountEntity) {
        dao.updateStudent(student.copy(status = StudentStatus.WITHDRAWN.name))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Withdrawn",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Withdrew ${student.fullName} (Permanent ID ${student.studentCode} locked and never reused). Reason: ${reason.ifBlank { "Parent/Admin request" }}"
            )
        )
    }

    suspend fun reactivateStudent(student: StudentEntity, reason: String, actor: UserAccountEntity) {
        dao.updateStudent(student.copy(status = StudentStatus.ACTIVE.name))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Reactivated",
                category = "STUDENT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Reactivated ${student.fullName} preserving permanent ID ${student.studentCode} and arrears ₦${student.arrearsBalanceNgn}. Note: ${reason.ifBlank { "Returning student" }}"
            )
        )
    }

    // Master v1.0: Approved Device & Session Management
    suspend fun registerOrHeartbeatDevice(
        deviceId: String,
        deviceName: String,
        user: UserAccountEntity
    ) {
        val existing = dao.getApprovedDeviceById(deviceId)
        val seenNow = dateTimeFormatter.format(Date())
        if (existing == null) {
            val isMulti = UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)
            val autoApprove = user.isSingleOwnerAccount() ||
                user.boundDeviceId == deviceId ||
                (isMulti && dao.getApprovedDevicesForUser(user.schoolIdNo.ifBlank { user.email }).count { it.isApproved && !it.isRevoked } < UserDevicePolicyHelper.parseMaxDevices(user.boundDeviceId))
            dao.upsertApprovedDevice(
                ApprovedDeviceEntity(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    assignedUserId = user.schoolIdNo.ifBlank { user.email },
                    assignedUserName = user.fullName,
                    assignedRole = user.role,
                    isApproved = autoApprove,
                    isRevoked = false,
                    approvedBy = if (autoApprove) "1st Registered Device" else "Unverified Device",
                    lastSeenLabel = seenNow
                )
            )
        } else if (existing.isRevoked) {
            // Preserve forensic owner/blocked metadata on revoked devices
            dao.updateApprovedDevice(existing.copy(lastSeenLabel = seenNow))
        } else {
            dao.updateApprovedDevice(
                existing.copy(
                    assignedUserId = user.schoolIdNo.ifBlank { user.email },
                    assignedUserName = user.fullName,
                    assignedRole = user.role,
                    lastSeenLabel = seenNow
                )
            )
        }
    }

    suspend fun setDeviceApproval(
        device: ApprovedDeviceEntity,
        approved: Boolean,
        revoked: Boolean,
        actor: UserAccountEntity
    ) {
        dao.updateApprovedDevice(
            device.copy(
                isApproved = approved,
                isRevoked = revoked,
                approvedBy = actor.fullName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = when {
                    revoked -> "Device Access Revoked"
                    approved -> "Device Approved"
                    else -> "Device Set Pending"
                },
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = device.deviceId,
                details = "${device.deviceName} (${device.assignedUserName})"
            )
        )
    }

    /**
     * Checks if the active signed-in user is still permitted on the current device.
     * Enforces: (a) device not revoked/blocked by Owner, (b) current device == 1st bound device (including Owner).
     */
    suspend fun isCurrentDeviceAuthorizedForUser(user: UserAccountEntity, currentDeviceId: String): Boolean {
        val dev = dao.getApprovedDeviceById(currentDeviceId)
        if (dev != null && dev.isRevoked) return false
        if (UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)) {
            if (dev == null) return false
            val userKey = user.schoolIdNo.ifBlank { user.email }
            return dev.isApproved && !dev.isRevoked && dev.assignedUserId.equals(userKey, ignoreCase = true)
        }
        if (user.boundDeviceId.isNotBlank() && user.boundDeviceId != currentDeviceId) return false
        return true
    }

    suspend fun blockDeviceFromAuditRef(
        targetRef: String,
        details: String,
        actor: UserAccountEntity
    ): Boolean {
        val devIdMatch = Regex("DevID:\\s*([^|\\s]+)").find(details)?.groupValues?.getOrNull(1)
            ?: Regex("\\[([^\\]]+)\\]").find(targetRef)?.groupValues?.getOrNull(1)
        val resolvedId = devIdMatch?.takeIf { it.isNotBlank() } ?: return false
        val existing = dao.getApprovedDeviceById(resolvedId)
        val stamp = dateTimeFormatter.format(Date())
        if (existing != null) {
            dao.updateApprovedDevice(existing.copy(isApproved = false, isRevoked = true, approvedBy = "Blocked by ${actor.fullName}"))
        } else {
            dao.upsertApprovedDevice(
                ApprovedDeviceEntity(
                    deviceId = resolvedId,
                    deviceName = details.substringAfter("Device: ", "Unknown Device").substringBefore(" |").take(80),
                    assignedUserId = targetRef.substringBefore(" [").take(40),
                    assignedUserName = "Blocked Attempt",
                    assignedRole = "BLOCKED_ATTEMPT",
                    isApproved = false,
                    isRevoked = true,
                    approvedBy = "Blocked by ${actor.fullName}",
                    lastSeenLabel = stamp
                )
            )
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Attempt / Device Blocked by Owner",
                category = "SECURITY",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = resolvedId,
                details = "Owner blocked device from security alert log ($targetRef)"
            )
        )
        return true
    }

    // Master v1.0: RFC-4180 CSV Export Builders
    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun buildStudentsCsv(studentsList: List<StudentEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("PermanentStudentID,RegistrationNumber,FullName,Gender,DateOfBirth,LearningLevel,Class,Branch,AdmissionYear,Status,ParentName,ParentPhone,ArrearsNGN")
        studentsList.forEach { s ->
            sb.appendLine(
                listOf(
                    s.studentCode,
                    s.registrationNumber,
                    s.fullName,
                    s.gender,
                    s.dateOfBirth,
                    s.learningLevelName,
                    s.className,
                    s.branchName,
                    s.admissionYear.toString(),
                    s.status,
                    s.parentName,
                    s.parentPhone,
                    s.arrearsBalanceNgn.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun buildPaymentsCsv(paymentsList: List<FeePaymentEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ReceiptNumber,PermanentStudentID,StudentName,FeeType,Period,OriginalAmountNGN,NetEffectiveAmountNGN,Corrected,PaymentDate,ReceivingOfficer")
        paymentsList.forEach { p ->
            sb.appendLine(
                listOf(
                    p.receiptNumber,
                    p.studentCode,
                    p.studentName,
                    p.feeType,
                    p.feePeriodKey,
                    p.amountNgn.toString(),
                    p.effectiveAmountNgn().toString(),
                    p.isCorrected.toString(),
                    p.paymentDateLabel,
                    p.receivingOfficer
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    enum class OwnerBulkWipeTarget(val labelEn: String, val labelHa: String, val isCatastrophic: Boolean) {
        STUDENTS("All Students", "Duka Ɗalibai", true),
        TEACHERS("All Teachers", "Duka Malamai", true),
        STAFF("All Staff", "Duka Ma'aikata", true),
        NON_OWNER_USERS("All Non-Owner Users", "Duka Users (Ban da Owner)", true),
        POSTS_AND_COMMENTS("All Posts, Reels & Comments", "Duka Posts, Reels & Sharhi", true),
        ANNOUNCEMENTS("All Announcements", "Duka Sanarwa", false),
        ATTENDANCE("All Attendance Records", "Duka Rijistar Zuwa", true),
        QURAN_LOGS("All Qur'an Logs", "Duka Tarihin Alƙur'ani", true),
        EXAMS_AND_RESULTS("All Exams & Results", "Duka Jarabawa da Sakamako", true),
        CERTIFICATES("All Certificates", "Duka Takardun Shaida", true),
        PAYMENTS_AND_INVOICES("All Payments & Invoices", "Duka Biyan Kuɗi & Rasitoci", true),
        MESSAGES("All Messages", "Duka Saƙonni", false),
        NOTIFICATIONS("All Notifications", "Duka Sanarwar App", false),
        GALLERY_AND_DOCS("All Gallery & Documents", "Duka Hotuna & Takardu", true),
        TIMETABLE("All Timetable Slots", "Duka Jadawalin Lokaci", false),
        CALENDAR("All Calendar Events", "Duka Ranakun Kalanda", false),
        AUDIT_LOGS("All Audit Logs", "Duka Tarihin Ayyuka (Audit)", true),
        FACTORY_KEEP_OWNER("Factory Wipe All Data (Keep Owner)", "Goge Komai (Bar Owner Kaɗai)", true)
    }

    private fun requireSingleOwner(actor: UserAccountEntity): Result<Unit>? {
        return if (!actor.isSingleOwnerAccount()) {
            Result.failure(
                SecurityException("Wannan iko na Mai Makaranta (Owner) kaɗai ne. / Owner-only command.")
            )
        } else null
    }

    private fun requireOwnerOrDirector(actor: UserAccountEntity): Result<Unit>? {
        val allowed = actor.isSingleOwnerAccount() ||
            actor.role == UserRole.SUPER_ADMIN.name ||
            actor.role == UserRole.DIRECTOR.name
        return if (!allowed) {
            Result.failure(
                SecurityException("Wannan iko na Mai Makaranta (SUPER_ADMIN) da Darakta (DIRECTOR) kaɗai ne. / Owner & Director only.")
            )
        } else null
    }

    suspend fun deleteStudentByOwner(student: StudentEntity, actor: UserAccountEntity): Result<Unit> {
        requireOwnerOrDirector(actor)?.let { return it }
        dao.deleteStudentById(student.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Student Deleted (${actor.role})",
                category = "STUDENT",
                actorName = "${actor.fullName} (UID:${actor.id})",
                actorRole = actor.role,
                targetRef = student.studentCode,
                details = "Removed student ${student.fullName} (${student.studentCode}) cross-creator • actorUid=${actor.id}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteClassByOwner(schoolClass: SchoolClassEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.deleteClassById(schoolClass.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Class Deleted (Owner)",
                category = "ACADEMIC",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = schoolClass.name,
                details = "Owner deleted class ${schoolClass.name}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteSubjectByOwner(subject: SubjectEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.deleteSubjectById(subject.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Subject Deleted (Owner)",
                category = "ACADEMIC",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = subject.code,
                details = "Owner deleted subject ${subject.name}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteAnnouncementByOwner(announcement: AnnouncementEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.deleteAnnouncementById(announcement.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Announcement Deleted (Owner)",
                category = "COMMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = announcement.title,
                details = "Owner deleted announcement"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteGalleryItemByOwner(item: GalleryItemEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.deleteGalleryItemById(item.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Gallery Item Deleted (Owner)",
                category = "MEDIA",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = item.title,
                details = "Owner deleted gallery photo"
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteExamByOwner(exam: ExamEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.deleteExamById(exam.id)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Exam Deleted (Owner)",
                category = "EXAMS",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = exam.title,
                details = "Owner deleted examination"
            )
        )
        return Result.success(Unit)
    }

    suspend fun approveAllPendingUsersByOwner(actor: UserAccountEntity): Result<Int> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Owner-only command."))
        }
        val count = dao.approveAllPendingUsers()
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Approve All Pending Users (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = "ALL_USERS",
                details = "Approved & activated $count pending/inactive user accounts in one command."
            )
        )
        return Result.success(count)
    }

    suspend fun toggleUserActiveByOwner(target: UserAccountEntity, active: Boolean, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        if (target.isSingleOwnerAccount() && !active) {
            return Result.failure(IllegalStateException("Owner account cannot be deactivated."))
        }
        dao.updateUser(target.copy(isActive = active))
        dao.insertAuditLog(
            AuditLogEntity(
                action = if (active) "User Activated (Owner)" else "User Suspended (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Owner set active=$active for ${target.fullName}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun resetSingleUserDeviceByOwner(target: UserAccountEntity, actor: UserAccountEntity): Result<Unit> {
        requireSingleOwner(actor)?.let { return it }
        dao.updateUser(target.copy(boundDeviceId = ""))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Device Unbound (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = target.schoolIdNo.ifBlank { target.email },
                details = "Cleared bound device lock for ${target.fullName} so they can register a fresh 1st device."
            )
        )
        return Result.success(Unit)
    }

    /**
     * Owner-only: Report and revoke a user's lost device (or all currently bound devices when
     * `lostDeviceId` is null/blank). Revoked devices remain permanently blocked in `approved_devices`,
     * while single-device accounts are unbound so a replacement phone can sign in cleanly.
     */
    suspend fun reportUserLostDeviceByOwner(
        target: UserAccountEntity,
        lostDeviceId: String? = null,
        actor: UserAccountEntity
    ): Result<UserAccountEntity> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Owner-only command."))
        }
        val userKey = target.schoolIdNo.ifBlank { target.email }
        val isMulti = UserDevicePolicyHelper.isMultiDevicePolicy(target.boundDeviceId)
        val stamp = dateTimeFormatter.format(Date())
        val revokeNote = "Lost device revoked by ${actor.fullName}"
        val specificId = lostDeviceId?.trim().orEmpty()
        var revokedCount = 0

        if (specificId.isNotBlank()) {
            val existing = dao.getApprovedDeviceById(specificId)
            if (existing != null) {
                dao.updateApprovedDevice(existing.copy(isApproved = false, isRevoked = true, approvedBy = revokeNote))
            } else {
                dao.upsertApprovedDevice(
                    ApprovedDeviceEntity(
                        deviceId = specificId,
                        deviceName = "Reported Lost Device",
                        assignedUserId = userKey,
                        assignedUserName = target.fullName,
                        assignedRole = target.role,
                        isApproved = false,
                        isRevoked = true,
                        approvedBy = revokeNote,
                        lastSeenLabel = stamp
                    )
                )
            }
            revokedCount = 1
        } else {
            val userDevices = dao.getApprovedDevicesForUser(userKey).filter { !it.isRevoked }
            userDevices.forEach { dev ->
                dao.updateApprovedDevice(dev.copy(isApproved = false, isRevoked = true, approvedBy = revokeNote))
                revokedCount++
            }
            if (!isMulti && target.boundDeviceId.isNotBlank()) {
                val boundRec = dao.getApprovedDeviceById(target.boundDeviceId)
                if (boundRec == null) {
                    dao.upsertApprovedDevice(
                        ApprovedDeviceEntity(
                            deviceId = target.boundDeviceId,
                            deviceName = "Reported Lost Device",
                            assignedUserId = userKey,
                            assignedUserName = target.fullName,
                            assignedRole = target.role,
                            isApproved = false,
                            isRevoked = true,
                            approvedBy = revokeNote,
                            lastSeenLabel = stamp
                        )
                    )
                    revokedCount++
                } else if (!boundRec.isRevoked) {
                    dao.updateApprovedDevice(boundRec.copy(isApproved = false, isRevoked = true, approvedBy = revokeNote))
                    revokedCount++
                }
            }
        }

        val shouldClearBound = !isMulti && (specificId.isBlank() || specificId == target.boundDeviceId)
        val updated = if (shouldClearBound) target.copy(boundDeviceId = "") else target
        if (updated != target) {
            dao.updateUser(updated)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Lost Device Revoked (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = userKey,
                details = "Revoked $revokedCount lost device(s) for ${target.fullName}; policy=${updated.boundDeviceId.ifBlank { "UNBOUND_READY" }}"
            )
        )
        return Result.success(updated)
    }

    /**
     * Owner-only: Authorize a device change (Phone 1 -> Phone 2) for any user.
     * Unlocks single-device binding (preserves MULTI:<n> if active) and returns a one-time
     * 6-digit display code in memory ONLY; only the salted SHA-256 hash is written to audit logs.
     */
    suspend fun generateUserDeviceChangeByOwner(
        target: UserAccountEntity,
        actor: UserAccountEntity
    ): Result<Pair<UserAccountEntity, String>> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Owner-only command."))
        }
        val userKey = target.schoolIdNo.ifBlank { target.email }
        val isMulti = UserDevicePolicyHelper.isMultiDevicePolicy(target.boundDeviceId)
        val rawCode = UserDevicePolicyHelper.generateSixDigitTransferCode()
        val salt = UUID.randomUUID().toString()
        val codeHash = UserDevicePolicyHelper.hashTransferCode(salt, rawCode)
        if (!isMulti) {
            val transferNote = "Replaced via Device Change by ${actor.fullName}"
            dao.getApprovedDevicesForUser(userKey)
                .filter { it.isApproved && !it.isRevoked }
                .forEach { oldDev ->
                    dao.updateApprovedDevice(oldDev.copy(isApproved = false, approvedBy = transferNote))
                }
        }
        val updated = if (isMulti) target else target.copy(boundDeviceId = "")
        if (updated != target) {
            dao.updateUser(updated)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Device Change Authorized (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = userKey,
                details = "Device transfer unlocked for ${target.fullName} | CodeHash=${codeHash.take(20)} | SaltRef=${salt.take(8)}"
            )
        )
        return Result.success(updated to rawCode)
    }

    /**
     * Owner-only: Configure allowed max devices (1..5) for any non-Owner account.
     * Single device (1) clears the policy back to 1:1 lock; 2..5 stores `"MULTI:<n>"`
     * while preserving the user's current bound device inside `approved_devices`.
     */
    suspend fun setUserDeviceLimitByOwner(
        target: UserAccountEntity,
        maxDevices: Int,
        actor: UserAccountEntity
    ): Result<UserAccountEntity> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Owner-only command."))
        }
        if (target.isSingleOwnerAccount()) {
            return Result.failure(IllegalStateException("Use Owner Device Security controls for the primary Owner account."))
        }
        if (maxDevices !in UserDevicePolicyHelper.MIN_DEVICES..UserDevicePolicyHelper.MAX_DEVICES) {
            return Result.failure(IllegalArgumentException("Max devices must be between 1 and 5."))
        }
        val userKey = target.schoolIdNo.ifBlank { target.email }
        val oldBound = target.boundDeviceId
        if (maxDevices > 1 && oldBound.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(oldBound)) {
            val existingDev = dao.getApprovedDeviceById(oldBound)
            if (existingDev == null) {
                dao.upsertApprovedDevice(
                    ApprovedDeviceEntity(
                        deviceId = oldBound,
                        deviceName = "Previous Primary Device",
                        assignedUserId = userKey,
                        assignedUserName = target.fullName,
                        assignedRole = target.role,
                        isApproved = true,
                        isRevoked = false,
                        approvedBy = "Migrated to Multi-Device by ${actor.fullName}",
                        lastSeenLabel = dateTimeFormatter.format(Date())
                    )
                )
            }
        }
        val nextPolicy = UserDevicePolicyHelper.encodeMaxDevices(maxDevices)
        val updated = target.copy(boundDeviceId = nextPolicy)
        dao.updateUser(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                action = "User Multi-Device Policy Updated (Owner)",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = actor.role,
                targetRef = userKey,
                details = "Owner set maxDevices=$maxDevices for ${target.fullName} (policy=${nextPolicy.ifBlank { "SINGLE" }})"
            )
        )
        return Result.success(updated)
    }

    enum class UserDeviceOption {
        CHANGE_DEVICE,
        LOSE_DEVICE,
        MULTIPLE_DEVICE
    }

    data class UserDeviceOptionResult(
        val option: UserDeviceOption,
        val statusMessage: String,
        val canSignInImmediately: Boolean = false,
        val user: UserAccountEntity? = null
    )

    /**
     * Password-verified self-service device option selector for ALL users:
     * 1. CHANGE_DEVICE — request transfer (or confirm immediately if Owner already unlocked).
     * 2. LOSE_DEVICE — report lost/stolen phone urgently to Owner (never bypasses password!).
     * 3. MULTIPLE_DEVICE — check active multi-device slot or request 2..5 devices from Owner.
     */
    suspend fun submitUserDeviceOptionRequest(
        schoolIdOrEmail: String,
        password: String,
        option: UserDeviceOption,
        requestedMaxDevices: Int = 2,
        userNote: String = "",
        deviceId: String = "",
        deviceModel: String = "",
        locationLabel: String = ""
    ): Result<UserDeviceOptionResult> {
        val cleanId = schoolIdOrEmail.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("School ID and Password are required."))
        }
        val resolvedDeviceId = deviceId.ifBlank { getOrCreateDeviceFingerprintId() }
        val devLabel = deviceModel.ifBlank { "Android Device" }
        val locNote = locationLabel.ifBlank { "Location unavailable" }
        val normalizedUpper = cleanId.uppercase(Locale.US)
        val isOwnerId = cleanId.equals(OWNER_EMAIL, ignoreCase = true) ||
            cleanId.equals(OWNER_ID, ignoreCase = true) ||
            cleanId.equals(LEGACY_OWNER_ID, ignoreCase = true)

        val user = if (isOwnerId) {
            dao.getUserByEmail(OWNER_EMAIL) ?: dao.getUserBySchoolIdNo(OWNER_ID)
        } else {
            dao.getUserBySchoolIdNo(normalizedUpper)
                ?: normalizedUpper.replace(Regex("\\s+"), "").takeIf { it != normalizedUpper }?.let { dao.getUserBySchoolIdNo(it) }
        } ?: return Result.failure(IllegalArgumentException("Account not found for this School ID."))

        val passwordValid = if (user.isSingleOwnerAccount()) {
            PasswordHasher.verifyPassword(password, OWNER_FIXED_PASSWORD_SALT, OWNER_FIXED_PASSWORD_HASH)
        } else {
            isRealPasswordHash(user.passwordHash, user.salt) &&
                PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)
        }
        if (!passwordValid) {
            logFalseOrFailedLoginAttempt(
                attemptedId = user.schoolIdNo.ifBlank { cleanId },
                reason = "Wrong password on device option request (${option.name})",
                deviceId = resolvedDeviceId,
                deviceModel = devLabel,
                osVersion = "",
                locationLabel = locNote,
                matchedName = user.fullName
            )
            return Result.failure(IllegalArgumentException("Incorrect password. Request rejected and logged."))
        }
        if (!user.isActive) {
            return Result.failure(IllegalStateException("This account is suspended. Contact the School Owner."))
        }
        if (!user.isSingleOwnerAccount() && !user.isOwnerApproved) {
            return Result.failure(IllegalStateException("Account is not activated yet. Contact the School Owner."))
        }

        val userKey = user.schoolIdNo.ifBlank { user.email }
        val cleanNote = userNote.trim().take(240)
        val clampedCount = requestedMaxDevices.coerceIn(2, UserDevicePolicyHelper.MAX_DEVICES)
        val stamp = dateTimeFormatter.format(Date())

        return when (option) {
            UserDeviceOption.CHANGE_DEVICE -> {
                if (user.boundDeviceId.isBlank()) {
                    Result.success(
                        UserDeviceOptionResult(
                            option = option,
                            statusMessage = "Your account is ready to transfer! You can sign in on this new device now.",
                            canSignInImmediately = true,
                            user = user
                        )
                    )
                } else {
                    val details = "User=${user.fullName} ($userKey) | Request=CHANGE_DEVICE | OldDev=${user.boundDeviceId} | NewDev=$devLabel [$resolvedDeviceId] | Loc=$locNote" +
                        if (cleanNote.isNotBlank()) " | Note=$cleanNote" else ""
                    dao.insertAuditLog(
                        AuditLogEntity(
                            action = "User Request: Change Device",
                            category = "SECURITY_ALERT",
                            actorName = user.fullName,
                            actorRole = user.role,
                            targetRef = userKey,
                            details = details
                        )
                    )
                    dao.insertNotification(
                        NotificationEntity(
                            title = "Change Device Request • $userKey",
                            message = "${user.fullName} requested to transfer login to $devLabel ($stamp). Open Owner Command → Manage → Users → Devices.",
                            category = "SECURITY",
                            targetRole = UserRole.SUPER_ADMIN.name
                        )
                    )
                    Result.success(
                        UserDeviceOptionResult(
                            option = option,
                            statusMessage = "Change Device request sent to the School Owner. Once approved or unlocked, sign in on this new phone.",
                            canSignInImmediately = false,
                            user = user
                        )
                    )
                }
            }
            UserDeviceOption.LOSE_DEVICE -> {
                val details = "User=${user.fullName} ($userKey) | Request=LOSE_DEVICE | LostDev=${user.boundDeviceId.ifBlank { "NONE" }} | NewDev=$devLabel [$resolvedDeviceId] | Loc=$locNote" +
                    if (cleanNote.isNotBlank()) " | Note=$cleanNote" else ""
                dao.insertAuditLog(
                    AuditLogEntity(
                        action = "User Request: Lost Device",
                        category = "SECURITY_ALERT",
                        actorName = user.fullName,
                        actorRole = user.role,
                        targetRef = userKey,
                        details = details
                    )
                )
                dao.insertNotification(
                    NotificationEntity(
                        title = "URGENT: Lost Device Reported • $userKey",
                        message = "${user.fullName} reported a lost phone (${user.boundDeviceId.ifBlank { "bound" }}). Revoke it and unlock replacement device $devLabel." +
                            if (cleanNote.isNotBlank()) " Note: $cleanNote" else "",
                        category = "SECURITY",
                        targetRole = UserRole.SUPER_ADMIN.name
                    )
                )
                val readyNow = user.boundDeviceId.isBlank()
                Result.success(
                    UserDeviceOptionResult(
                        option = option,
                        statusMessage = if (readyNow) {
                            "Lost device alert sent to the Owner. Your account is already unlocked — you can sign in on this replacement device now."
                        } else {
                            "Urgent Lost Device report sent to the School Owner. They will block the lost phone and unlock login for this new device."
                        },
                        canSignInImmediately = readyNow,
                        user = user
                    )
                )
            }
            UserDeviceOption.MULTIPLE_DEVICE -> {
                val isMulti = UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)
                val maxAllowed = UserDevicePolicyHelper.parseMaxDevices(user.boundDeviceId)
                val activeDevices = dao.getApprovedDevicesForUser(userKey).filter { it.isApproved && !it.isRevoked }
                val slotAvailable = isMulti && (activeDevices.any { it.deviceId == resolvedDeviceId } || activeDevices.size < maxAllowed)
                if (slotAvailable) {
                    Result.success(
                        UserDeviceOptionResult(
                            option = option,
                            statusMessage = "Multiple devices already enabled (${activeDevices.size}/$maxAllowed active). You can log in on this device now.",
                            canSignInImmediately = true,
                            user = user
                        )
                    )
                } else {
                    val details = "User=${user.fullName} ($userKey) | Request=MULTIPLE_DEVICE ($clampedCount) | CurrentMax=$maxAllowed (${activeDevices.size} active) | NewDev=$devLabel [$resolvedDeviceId] | Loc=$locNote" +
                        if (cleanNote.isNotBlank()) " | Note=$cleanNote" else ""
                    dao.insertAuditLog(
                        AuditLogEntity(
                            action = "User Request: Multiple Devices ($clampedCount)",
                            category = "SECURITY_ALERT",
                            actorName = user.fullName,
                            actorRole = user.role,
                            targetRef = userKey,
                            details = details
                        )
                    )
                    dao.insertNotification(
                        NotificationEntity(
                            title = "Multiple Device Request • $userKey",
                            message = "${user.fullName} requested up to $clampedCount devices ($devLabel). Open Owner Command → Manage → Users → Devices.",
                            category = "SECURITY",
                            targetRole = UserRole.SUPER_ADMIN.name
                        )
                    )
                    Result.success(
                        UserDeviceOptionResult(
                            option = option,
                            statusMessage = "Multiple Device request ($clampedCount devices) sent to the School Owner. Once enabled, you can log in on another device.",
                            canSignInImmediately = false,
                            user = user
                        )
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Change Device Flow: Identifier lookup, 6-digit OTP (hashed, 10m expiry,
    // 60s resend cooldown, 5/hr rate limit), OTP Verification & Owner Approval
    // -------------------------------------------------------------------------

    data class DeviceChangeOtpIssued(
        val request: DeviceChangeRequestRecord,
        val previewOtpCode: String
    )

    suspend fun findUserByIdentifier(identifier: String): UserAccountEntity? {
        val clean = identifier.trim()
        if (clean.isBlank()) return null
        val isOwnerInput = clean.equals(OWNER_EMAIL, ignoreCase = true) ||
            clean.equals(OWNER_ID, ignoreCase = true) ||
            clean.equals(LEGACY_OWNER_ID, ignoreCase = true)
        if (isOwnerInput) {
            return dao.getUserByEmail(OWNER_EMAIL) ?: dao.getUserBySchoolIdNo(OWNER_ID)
        }
        val upper = clean.uppercase(Locale.US)
        val compactUpper = upper.replace(Regex("\\s+"), "")
        val lower = clean.lowercase(Locale.US)
        dao.getUserBySchoolIdNo(upper)?.let { return it }
        if (compactUpper != upper) {
            dao.getUserBySchoolIdNo(compactUpper)?.let { return it }
        }
        dao.getUserByEmail(lower)?.let { return it }
        dao.getUserByConnectedGoogleEmail(lower)?.let { return it }
        return dao.observeUsers().first().firstOrNull {
            it.fullName.trim().equals(clean, ignoreCase = true)
        }
    }

    suspend fun requestDeviceChangeWithOtp(
        identifier: String,
        currentDeviceLabel: String,
        newDeviceLabel: String,
        reason: String,
        newDeviceId: String = "",
        locationLabel: String = ""
    ): Result<DeviceChangeOtpIssued> {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your School ID, email, or username."))
        }
        val user = findUserByIdentifier(cleanIdentifier)
            ?: return Result.failure(IllegalArgumentException("No account found for \"$cleanIdentifier\"."))
        val registry = getRevokedRegistry()
        if (!user.isSingleOwnerAccount() && registry.isUserRevoked(
                schoolIdNo = user.schoolIdNo,
                email = user.email,
                connectedGoogleEmail = user.connectedGoogleEmail,
                userId = user.id.toString()
            )
        ) {
            return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
        }
        if (!user.isActive) {
            return Result.failure(IllegalStateException("This account is suspended. Contact the School Owner."))
        }
        if (!user.isSingleOwnerAccount() && !user.isOwnerApproved) {
            return Result.failure(IllegalStateException("Account is not activated yet. Contact the School Owner."))
        }

        val resolvedNewDeviceId = newDeviceId.ifBlank { getOrCreateDeviceFingerprintId() }
        if (registry.isDeviceRevoked(resolvedNewDeviceId)) {
            return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
        }
        val now = System.currentTimeMillis()
        val userKey = user.schoolIdNo.ifBlank { user.email }
        val existingList = getDeviceChangeRequests()

        // Enforce 60-second resend cooldown per account
        val latestPending = existingList.firstOrNull {
            it.userSchoolId.equals(userKey, ignoreCase = true) &&
                it.status == DeviceChangeRequestRecord.STATUS_PENDING
        }
        if (latestPending != null && now < latestPending.resendAvailableAt) {
            val waitSeconds = ((latestPending.resendAvailableAt - now) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Please wait ${waitSeconds}s before requesting a new verification code."))
        }

        // Enforce hourly rate limit (max 5 requests/hour/account)
        val rateJson = prefs.otpRateLimitJson.first()
        if (!OtpRateLimitCodec.canRequestOtp(rateJson, userKey, now)) {
            return Result.failure(IllegalStateException("Too many verification code requests this hour. Please try again later."))
        }

        val rawOtp = UserDevicePolicyHelper.generateSixDigitTransferCode()
        val salt = UUID.randomUUID().toString().replace("-", "").take(16)
        val otpHash = UserDevicePolicyHelper.hashTransferCode(salt, rawOtp)
        val cleanCurrentLabel = currentDeviceLabel.trim().take(80).ifBlank { "Previous Device" }
        val cleanNewLabel = newDeviceLabel.trim().take(80).ifBlank { "New Android Device" }
        val cleanReason = reason.trim().take(240).ifBlank { "Switching to a new device" }
        val oldDev = user.boundDeviceId.takeIf { it.isNotBlank() && !UserDevicePolicyHelper.isMultiDevicePolicy(it) }.orEmpty()

        val record = DeviceChangeRequestRecord(
            requestId = "DCR-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            userSchoolId = userKey,
            userEmail = user.email,
            userFullName = user.fullName,
            oldDeviceId = oldDev,
            currentDeviceLabel = cleanCurrentLabel,
            newDeviceId = resolvedNewDeviceId,
            newDeviceLabel = cleanNewLabel,
            reason = cleanReason,
            otpHash = otpHash,
            otpSalt = salt,
            otpExpiresAt = now + DeviceChangeRequestRecord.OTP_EXPIRY_MS,
            otpAttempts = 0,
            resendAvailableAt = now + DeviceChangeRequestRecord.RESEND_COOLDOWN_MS,
            status = DeviceChangeRequestRecord.STATUS_PENDING,
            createdAt = now
        )

        // Expire older pending requests for this user so only the latest code is active
        val nextList = listOf(record) + existingList.map { old ->
            if (old.userSchoolId.equals(userKey, ignoreCase = true) && old.status == DeviceChangeRequestRecord.STATUS_PENDING) {
                old.copy(status = DeviceChangeRequestRecord.STATUS_EXPIRED, resolvedAt = now)
            } else old
        }.take(49)

        prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(nextList))
        prefs.setOtpRateLimitJson(OtpRateLimitCodec.recordRequest(rateJson, userKey, now))

        val locNote = locationLabel.ifBlank { "Location unavailable" }
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Change Device OTP Requested",
                category = "SECURITY_ALERT",
                actorName = user.fullName,
                actorRole = user.role,
                targetRef = userKey,
                details = "Req=${record.requestId} | From=$cleanCurrentLabel -> To=$cleanNewLabel [$resolvedNewDeviceId] | Reason=$cleanReason | Loc=$locNote"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                title = "Change Device Request • $userKey",
                message = "${user.fullName} requested device change ($cleanCurrentLabel → $cleanNewLabel). Reason: $cleanReason. Approve in Owner Command → Manage → Users.",
                category = "SECURITY",
                targetRole = UserRole.SUPER_ADMIN.name
            )
        )
        return Result.success(DeviceChangeOtpIssued(request = record, previewOtpCode = rawOtp))
    }

    suspend fun verifyDeviceChangeOtpAndRebind(
        requestId: String,
        identifier: String,
        rawOtpCode: String,
        newDeviceId: String = "",
        newDeviceLabel: String = ""
    ): Result<UserAccountEntity> {
        val cleanOtp = rawOtpCode.trim()
        if (cleanOtp.length != 6 || !cleanOtp.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit verification code."))
        }
        val list = getDeviceChangeRequests().toMutableList()
        val index = if (requestId.isNotBlank()) {
            list.indexOfFirst { it.requestId == requestId }
        } else {
            val matchedUser = findUserByIdentifier(identifier)
            val key = matchedUser?.schoolIdNo?.ifBlank { matchedUser.email }.orEmpty()
            list.indexOfFirst {
                it.userSchoolId.equals(key, ignoreCase = true) &&
                    it.status == DeviceChangeRequestRecord.STATUS_PENDING
            }
        }
        if (index < 0) {
            return Result.failure(IllegalArgumentException("No active device-change request found. Request a new code."))
        }
        val req = list[index]
        val now = System.currentTimeMillis()
        if (req.status == DeviceChangeRequestRecord.STATUS_REJECTED) {
            return Result.failure(IllegalStateException("This device-change request was rejected by the School Owner."))
        }
        if (req.status == DeviceChangeRequestRecord.STATUS_VERIFIED) {
            val existingUser = findUserByIdentifier(req.userSchoolId)
            return if (existingUser != null) Result.success(existingUser)
            else Result.failure(IllegalStateException("Account not found."))
        }
        if (req.status == DeviceChangeRequestRecord.STATUS_EXPIRED || now > req.otpExpiresAt) {
            list[index] = req.copy(status = DeviceChangeRequestRecord.STATUS_EXPIRED, resolvedAt = now)
            prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
            return Result.failure(IllegalStateException("Verification code expired (10-minute limit). Request a new code."))
        }
        if (req.otpAttempts >= DeviceChangeRequestRecord.MAX_OTP_ATTEMPTS) {
            list[index] = req.copy(status = DeviceChangeRequestRecord.STATUS_EXPIRED, resolvedAt = now)
            prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
            return Result.failure(IllegalStateException("Too many incorrect code attempts. Request a new code."))
        }

        val computed = UserDevicePolicyHelper.hashTransferCode(req.otpSalt, cleanOtp)
        if (!computed.equals(req.otpHash, ignoreCase = true)) {
            val nextAttempts = req.otpAttempts + 1
            list[index] = req.copy(
                otpAttempts = nextAttempts,
                status = if (nextAttempts >= DeviceChangeRequestRecord.MAX_OTP_ATTEMPTS) DeviceChangeRequestRecord.STATUS_EXPIRED else req.status
            )
            prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
            val remaining = (DeviceChangeRequestRecord.MAX_OTP_ATTEMPTS - nextAttempts).coerceAtLeast(0)
            return Result.failure(IllegalArgumentException("Invalid verification code. $remaining attempt(s) remaining."))
        }

        val targetUser = findUserByIdentifier(req.userSchoolId)
            ?: findUserByIdentifier(req.userEmail)
            ?: return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))

        val boundNewDevId = newDeviceId.ifBlank { req.newDeviceId }.ifBlank { getOrCreateDeviceFingerprintId() }
        val boundNewLabel = newDeviceLabel.ifBlank { req.newDeviceLabel }.ifBlank { "New Android Device" }
        val updatedUser = completeDeviceRebinding(
            user = targetUser,
            oldDeviceId = req.oldDeviceId.ifBlank { targetUser.boundDeviceId },
            newDeviceId = boundNewDevId,
            newDeviceLabel = boundNewLabel,
            resolvedByLabel = "OTP Verification (${req.requestId})"
        )
        list[index] = req.copy(
            status = DeviceChangeRequestRecord.STATUS_VERIFIED,
            newDeviceId = boundNewDevId,
            newDeviceLabel = boundNewLabel,
            resolvedAt = now,
            resolvedBy = "Self (OTP)"
        )
        prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
        return Result.success(updatedUser)
    }

    suspend fun approveDeviceChangeRequestByOwner(
        requestId: String,
        actor: UserAccountEntity
    ): Result<UserAccountEntity> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can approve device-change requests."))
        }
        val list = getDeviceChangeRequests().toMutableList()
        val index = list.indexOfFirst { it.requestId == requestId }
        if (index < 0) return Result.failure(IllegalArgumentException("Device-change request not found."))
        val req = list[index]
        val targetUser = findUserByIdentifier(req.userSchoolId)
            ?: findUserByIdentifier(req.userEmail)
            ?: return Result.failure(IllegalStateException(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE))
        val updatedUser = completeDeviceRebinding(
            user = targetUser,
            oldDeviceId = req.oldDeviceId.ifBlank { targetUser.boundDeviceId },
            newDeviceId = req.newDeviceId,
            newDeviceLabel = req.newDeviceLabel.ifBlank { "Approved Device" },
            resolvedByLabel = "Owner Approved (${actor.fullName})"
        )
        list[index] = req.copy(
            status = DeviceChangeRequestRecord.STATUS_APPROVED,
            resolvedAt = System.currentTimeMillis(),
            resolvedBy = actor.fullName
        )
        prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
        return Result.success(updatedUser)
    }

    suspend fun rejectDeviceChangeRequestByOwner(
        requestId: String,
        actor: UserAccountEntity
    ): Result<Unit> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Only the School Owner can reject device-change requests."))
        }
        val list = getDeviceChangeRequests().toMutableList()
        val index = list.indexOfFirst { it.requestId == requestId }
        if (index < 0) return Result.failure(IllegalArgumentException("Device-change request not found."))
        val req = list[index]
        list[index] = req.copy(
            status = DeviceChangeRequestRecord.STATUS_REJECTED,
            resolvedAt = System.currentTimeMillis(),
            resolvedBy = actor.fullName
        )
        prefs.setDeviceChangeRequestsJson(DeviceChangeRequestRecord.listToJson(list))
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Device Change Rejected",
                category = "SECURITY_ALERT",
                actorName = actor.fullName,
                actorRole = "Owner",
                targetRef = req.userSchoolId,
                details = "Rejected ${req.requestId} for ${req.userFullName} (${req.newDeviceLabel})"
            )
        )
        return Result.success(Unit)
    }

    private suspend fun completeDeviceRebinding(
        user: UserAccountEntity,
        oldDeviceId: String,
        newDeviceId: String,
        newDeviceLabel: String,
        resolvedByLabel: String
    ): UserAccountEntity {
        val cleanOld = oldDeviceId.trim().takeIf {
            it.isNotBlank() && it != newDeviceId && !UserDevicePolicyHelper.isMultiDevicePolicy(it)
        }
        val userKey = user.schoolIdNo.ifBlank { user.email }
        val now = System.currentTimeMillis()
        val stamp = dateTimeFormatter.format(Date())

        // Revoke old device locally & in revoked registry
        if (cleanOld != null) {
            val oldDevRecord = dao.getApprovedDeviceById(cleanOld)
            if (oldDevRecord != null) {
                dao.upsertApprovedDevice(oldDevRecord.copy(isApproved = false, isRevoked = true, lastSeenLabel = "Revoked • $stamp"))
            }
            dao.deleteChallengesForDevice(cleanOld)
            val updatedReg = getRevokedRegistry().mergeWith(
                RevokedSessionRegistry(revokedDeviceIds = setOf(cleanOld), updatedAt = now)
            )
            prefs.setRevokedRegistryJson(updatedReg.toJson())
        }

        // Bind new device (preserve MULTI:<n> only if user already has multi-device policy)
        val isMulti = UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)
        val updatedUser = if (isMulti) user else user.copy(boundDeviceId = newDeviceId)
        if (!isMulti) dao.updateUser(updatedUser)

        // Ensure new device is approved and un-revoked
        dao.deleteChallengesForDevice(newDeviceId)
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = newDeviceId,
                deviceName = newDeviceLabel,
                assignedUserId = userKey,
                assignedUserName = user.fullName,
                assignedRole = user.role,
                isApproved = true,
                isRevoked = false,
                approvedBy = resolvedByLabel,
                lastSeenLabel = "Bound • $stamp",
                createdAt = now
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                action = "Device Change Completed",
                category = "SECURITY",
                actorName = user.fullName,
                actorRole = user.role,
                targetRef = userKey,
                details = "OldDev=${cleanOld ?: "NONE"} (revoked) -> NewDev=$newDeviceLabel [$newDeviceId] | By=$resolvedByLabel"
            )
        )
        return updatedUser
    }

    val lastNotifiedUpdateVersion: Flow<Int> = prefs.lastNotifiedUpdateVersion
    val lastPreUpdateSyncLabel: Flow<String> = prefs.lastPreUpdateSyncLabel
    val lastPreUpdateSyncVersion: Flow<Int> = prefs.lastPreUpdateSyncVersion

    suspend fun getLastNotifiedUpdateVersionOnce(): Int = prefs.lastNotifiedUpdateVersion.first()

    suspend fun markAppUpdateNotified(versionCode: Int, versionName: String, releaseNotes: String) {
        prefs.setLastNotifiedUpdateVersion(versionCode)
        val notesPart = if (releaseNotes.isNotBlank()) " — $releaseNotes" else ""
        dao.insertNotification(
            NotificationEntity(
                title = "Update Available • v$versionName",
                message = "Your device has synced the latest school data. Please update DARUL HIKAM01 to version $versionName$notesPart.",
                category = "UPDATE",
                targetRole = "ALL"
            )
        )
    }

    suspend fun markPreUpdateSyncCompleted(versionCode: Int): String {
        val label = "Synced ${dateTimeFormatter.format(Date())}"
        prefs.setPreUpdateSyncMetadata(versionCode, label)
        return label
    }

    suspend fun bulkWipeByOwner(target: OwnerBulkWipeTarget, actor: UserAccountEntity): Result<String> {
        if (!actor.isSingleOwnerAccount()) {
            return Result.failure(SecurityException("Wannan iko na Mai Makaranta (Owner) kaɗai ne. / Owner-only command."))
        }
        when (target) {
            OwnerBulkWipeTarget.STUDENTS -> {
                dao.deleteAllStudents()
                dao.deleteAllAdmissions()
                dao.deleteAllStudentMovements()
            }
            OwnerBulkWipeTarget.TEACHERS -> dao.deleteAllTeachers()
            OwnerBulkWipeTarget.STAFF -> dao.deleteAllStaff()
            OwnerBulkWipeTarget.NON_OWNER_USERS -> {
                dao.deleteAllNonOwnerUsers(OWNER_EMAIL)
                dao.deleteAllFollows()
            }
            OwnerBulkWipeTarget.POSTS_AND_COMMENTS -> {
                dao.deleteAllPostComments()
                dao.deleteAllCommunityPosts()
            }
            OwnerBulkWipeTarget.ANNOUNCEMENTS -> dao.deleteAllAnnouncements()
            OwnerBulkWipeTarget.ATTENDANCE -> dao.deleteAllAttendance()
            OwnerBulkWipeTarget.QURAN_LOGS -> {
                dao.deleteAllReadingLogs()
                dao.deleteAllHifzRecords()
                dao.deleteAllMurajaahLogs()
                dao.deleteAllKhatmulRecords()
            }
            OwnerBulkWipeTarget.EXAMS_AND_RESULTS -> {
                dao.deleteAllExamResults()
                dao.deleteAllExams()
            }
            OwnerBulkWipeTarget.CERTIFICATES -> dao.deleteAllCertificates()
            OwnerBulkWipeTarget.PAYMENTS_AND_INVOICES -> {
                dao.deleteAllFeeCorrections()
                dao.deleteAllPayments()
                dao.deleteAllInvoices()
            }
            OwnerBulkWipeTarget.MESSAGES -> dao.deleteAllMessages()
            OwnerBulkWipeTarget.NOTIFICATIONS -> dao.deleteAllNotifications()
            OwnerBulkWipeTarget.GALLERY_AND_DOCS -> {
                dao.deleteAllGalleryItems()
                dao.deleteAllDocuments()
            }
            OwnerBulkWipeTarget.TIMETABLE -> dao.deleteAllTimetableSlots()
            OwnerBulkWipeTarget.CALENDAR -> {
                dao.deleteAllEventRsvps()
                dao.deleteAllCalendarEvents()
            }
            OwnerBulkWipeTarget.AUDIT_LOGS -> dao.deleteAllAuditLogs()
            OwnerBulkWipeTarget.FACTORY_KEEP_OWNER -> {
                dao.factoryWipeAllSchoolDataKeepOwner(OWNER_EMAIL)
            }
        }
        if (target != OwnerBulkWipeTarget.AUDIT_LOGS) {
            dao.insertAuditLog(
                AuditLogEntity(
                    action = "Owner Bulk Wipe: ${target.labelEn}",
                    category = "OWNER_COMMAND",
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    targetRef = target.name,
                    details = "Executed Owner master wipe command for ${target.labelEn}."
                )
            )
        }
        return Result.success("Cleared ${target.labelEn} successfully.")
    }

    private fun UserAccountEntity.isGoogleAuthPlaceholder(): Boolean =
        passwordHash == "GOOGLE_AUTH" &&
            schoolIdNo.isBlank() &&
            optionalExternalId.isBlank() &&
            !isOwnerApproved &&
            !isSingleOwnerAccount()

    class OwnerDeviceChallengeRequiredException(
        val requestingDeviceId: String,
        val requestingDeviceName: String
    ) : IllegalStateException("Owner verification code sent to your primary device.")

    companion object {
        const val OWNER_EMAIL = "darulhikmati01@gmail.com"
        const val OWNER_PHONE = "+234 704 662 7557"
        const val OWNER_ID = "DH-S001"
        const val LEGACY_OWNER_ID = "DH-S01"
        const val OWNER_CLAIM_PENDING = "OWNER_CLAIM_PENDING"
        const val AWAITING_OWNER_CREDENTIALS = "AWAITING_OWNER_CREDENTIALS"
        const val MAX_OWNER_DEVICES = 1
        const val DEACTIVATION_REQUEST_CATEGORY = "DEACTIVATION_REQUEST"
        const val DEACTIVATION_RESOLVED_CATEGORY = "DEACTIVATION_RESOLVED"

        fun resolvePendingDeactivationRequests(auditLogs: List<AuditLogEntity>): List<AuditLogEntity> {
            val latestResolvedByRef = HashMap<String, Long>()
            auditLogs.forEach { log ->
                if (log.category == DEACTIVATION_RESOLVED_CATEGORY && log.targetRef.isNotBlank()) {
                    val key = log.targetRef.trim().uppercase(Locale.US)
                    val prev = latestResolvedByRef[key] ?: 0L
                    if (log.timestampMillis > prev) latestResolvedByRef[key] = log.timestampMillis
                }
            }
            val latestReqByRef = LinkedHashMap<String, AuditLogEntity>()
            auditLogs
                .filter { it.category == DEACTIVATION_REQUEST_CATEGORY && it.targetRef.isNotBlank() }
                .sortedByDescending { it.timestampMillis }
                .forEach { req ->
                    val key = req.targetRef.trim().uppercase(Locale.US)
                    if (key !in latestReqByRef) {
                        val resolvedAt = latestResolvedByRef[key] ?: 0L
                        if (req.timestampMillis > resolvedAt) {
                            latestReqByRef[key] = req
                        }
                    }
                }
            return latestReqByRef.values.toList()
        }
        // Salted PBKDF2-HMAC-SHA256 (10,000 iterations) of fixed Owner credential — never stored in plaintext
        const val OWNER_FIXED_PASSWORD_SALT = "gSGydcqSULR76/DpC6EhHw=="
        const val OWNER_FIXED_PASSWORD_HASH = "DiQhEafxtnXxyKd8MakAIZhe2EsizoIlBLBvk1RwQGA="
        // Official Director account (DH-D001) — salted PBKDF2-HMAC-SHA256 verifier only (never plaintext)
        const val DIRECTOR_ID = "DH-D001"
        const val DIRECTOR_FULL_NAME = "IBRAHIM BIN ABUBAKAR BIN KHIBHR"
        const val DIRECTOR_EMAIL = "ibrahimabubakaribrahim34@gmail.com"
        const val DIRECTOR_HOME_ADDRESS = "Damare Makama A"
        const val DIRECTOR_INITIAL_PASSWORD_SALT = "G/4YZE+EWaSGI5BTrP+O9A=="
        const val DIRECTOR_INITIAL_PASSWORD_HASH = "7T9u69w3cRydxZbfmHA0Y8dLZwmtKCDnTmX7yVWUUHQ="
        // SHA-256 of salted Owner emergency recovery passphrase (never stored in plaintext)
        const val OWNER_RECOVERY_SHA256 = "464840c775cae13267dd92300e2038d3605475fa95bfd72fd44c55ddef93eb08"
        private val SCHOOL_ID_FORMAT_REGEX = Regex("^[A-Z0-9_\\-]{3,40}$")
        private val PLACEHOLDER_PASSWORD_HASHES = setOf(
            "",
            "GOOGLE_AUTH",
            "OWNER_REGISTERED",
            AWAITING_OWNER_CREDENTIALS,
            OWNER_CLAIM_PENDING
        )

        fun isRealPasswordHash(hash: String, salt: String): Boolean {
            return hash.isNotBlank() &&
                salt.isNotBlank() &&
                hash !in PLACEHOLDER_PASSWORD_HASHES &&
                salt != "PENDING_RESET" &&
                salt != "CREDENTIAL_MANAGER"
        }

        @Volatile
        private var INSTANCE: SchoolRepository? = null

        fun getInstance(context: Context): SchoolRepository {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val db = AppDatabase.getInstance(appContext)
                SchoolRepository(db.schoolDao(), SessionPreferences(appContext)).also { repo ->
                    repo.persistentDeviceIdProvider = {
                        com.example.ui.security.SecurityNotificationHelper.computePersistentDeviceId(appContext)
                    }
                    INSTANCE = repo
                }
            }
        }
    }
}
