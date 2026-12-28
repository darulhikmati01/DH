package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.FeePaymentEntity
import com.example.data.model.StudentEntity
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudSyncRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }.take(120)
    }

    suspend fun ensureCloudUserProfile(): Result<CloudUserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("User must be signed in with Google."))
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    CloudUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val email = (user.email ?: "").trim().lowercase(Locale.US)
            val isVerifiedBootstrapAdmin =
                email == BOOTSTRAP_ADMIN_EMAIL && user.isEmailVerified
            val assignedRole = if (isVerifiedBootstrapAdmin) UserRole.SUPER_ADMIN else UserRole.PARENT
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: if (isVerifiedBootstrapAdmin) "DARUL HIKAM01 Owner" else email.substringBefore("@").ifBlank { "Darul Hikam User" }
            val resolvedPhone = (user.phoneNumber ?: "").ifBlank {
                if (isVerifiedBootstrapAdmin) "+2347046627557" else ""
            }.take(30)

            val profile = CloudUserProfile(
                userId = uid,
                fullName = displayName.take(100),
                email = email.ifBlank { "$uid@users.darulhikam.local" }.take(150),
                phone = resolvedPhone,
                role = assignedRole.name,
                branchId = 1L,
                linkedStudentCodesCsv = "",
                optionalExternalId = if (isVerifiedBootstrapAdmin) "DH-S001" else "",
                schoolIdNo = if (isVerifiedBootstrapAdmin) "DH-S001" else "",
                canViewReports = assignedRole == UserRole.SUPER_ADMIN || assignedRole == UserRole.ADMIN,
                canEditRecords = assignedRole == UserRole.SUPER_ADMIN || assignedRole == UserRole.ADMIN,
                canApproveRecords = assignedRole == UserRole.SUPER_ADMIN || assignedRole == UserRole.ADMIN,
                canDeleteRecords = assignedRole == UserRole.SUPER_ADMIN,
                activeStatus = true,
                ownerApproved = isVerifiedBootstrapAdmin
            )
            docRef.set(profile.toCreateMap()).await()
            Result.success(profile.copy(id = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfilesScoped(isAdmin: Boolean): Flow<List<CloudUserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateOwnProfile(
        fullName: String,
        phone: String,
        linkedStudentCodesCsv: String,
        optionalExternalId: String = ""
    ): Result<Unit> {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty() || cleanName.length > 100) {
            return Result.failure(IllegalArgumentException("Full name must be 1 to 100 characters."))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "linkedStudentCodesCsv" to linkedStudentCodesCsv.trim().uppercase(Locale.US).take(500),
                    "optionalExternalId" to optionalExternalId.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun connectSocialAccountsCloud(
        connectedFacebookId: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "connectedFacebookId" to connectedFacebookId.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAsAdmin(
        targetUserId: String,
        role: UserRole,
        linkedStudentCodesCsv: String,
        schoolIdNo: String = "",
        delegatedPermissionsCsv: String = "",
        canViewReports: Boolean,
        canEditRecords: Boolean,
        canApproveRecords: Boolean,
        canDeleteRecords: Boolean,
        activeStatus: Boolean,
        ownerApproved: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID is required." }
            // Single Owner rule: never assign SUPER_ADMIN to another user
            val safeRole = if (role == UserRole.SUPER_ADMIN && targetUserId != uid) UserRole.ADMIN else role
            val docRef = db.collection("users").document(targetUserId)
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("role", safeRole.name)
                put("linkedStudentCodesCsv", linkedStudentCodesCsv.trim().uppercase(Locale.US).take(500))
                if (schoolIdNo.isNotBlank()) put("schoolIdNo", schoolIdNo.trim().take(40))
                put("delegatedPermissionsCsv", delegatedPermissionsCsv.trim().take(600))
                put("canViewReports", canViewReports)
                put("canEditRecords", canEditRecords)
                put("canApproveRecords", canApproveRecords)
                put("canDeleteRecords", canDeleteRecords)
                put("activeStatus", activeStatus)
                if (ownerApproved != null) {
                    put("ownerApproved", ownerApproved)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveUserAsOwner(targetUserId: String, approved: Boolean): Result<Unit> {
        var docPath = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID is required." }
            val docRef = db.collection("users").document(targetUserId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "ownerApproved" to approved,
                    "activeStatus" to if (approved) true else false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAsOwner(targetUserId: String): Result<Unit> {
        var docPath = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            if (targetUserId.isBlank() || targetUserId == uid) {
                return Result.failure(IllegalArgumentException("The Owner account cannot be deleted."))
            }
            val docRef = db.collection("users").document(targetUserId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeCloudStudents(): Flow<List<CloudStudentRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/students"
        emitAll(
            db.collection("users").document(uid).collection("students")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudStudentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertCloudStudent(student: StudentEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(student.studentCode, "STU")
            val docRef = db.collection("users").document(uid).collection("students").document(docId)
            docPath = docRef.path
            val model = CloudStudentRecord(
                userId = uid,
                studentCode = student.studentCode,
                fullName = student.fullName,
                gender = student.gender,
                parentName = student.parentName,
                parentPhone = student.parentPhone,
                learningLevelName = student.learningLevelName,
                className = student.className,
                branchName = student.branchName,
                admissionDate = student.admissionDate,
                status = student.status,
                arrearsBalanceNgn = student.arrearsBalanceNgn.toLong()
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingStatus = snap.getString("status")
                if (existingStatus != "GRADUATED") {
                    docRef.update(model.toUpdateMap()).await()
                }
            } else {
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudStudentByCode(studentCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google."))
        val docId = sanitizeDocId(studentCode, "STU")
        val docRef = db.collection("users").document(uid).collection("students").document(docId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Cross-creator student update/transfer/promotion for SUPER_ADMIN and DIRECTOR.
     * Finds matching student document(s) across all `/users/{creatorUid}/students` subcollections.
     */
    suspend fun updateCloudStudentEverywhere(student: StudentEntity): Result<Int> {
        return try {
            requireUserId()
            val docId = sanitizeDocId(student.studentCode, "STU")
            val snap = db.collectionGroup("students")
                .whereEqualTo("studentCode", student.studentCode)
                .get()
                .await()
            var updated = 0
            for (d in snap.documents) {
                val ownerUid = d.getString("userId").orEmpty()
                if (ownerUid.isBlank()) continue
                val model = CloudStudentRecord(
                    userId = ownerUid,
                    studentCode = student.studentCode,
                    fullName = student.fullName,
                    gender = student.gender,
                    parentName = student.parentName,
                    parentPhone = student.parentPhone,
                    learningLevelName = student.learningLevelName,
                    className = student.className,
                    branchName = student.branchName,
                    admissionDate = student.admissionDate,
                    status = student.status,
                    arrearsBalanceNgn = student.arrearsBalanceNgn.toLong()
                )
                d.reference.update(model.toUpdateMap()).await()
                updated++
            }
            if (updated == 0) {
                // Ensure record exists under caller's path if previously local-only
                upsertCloudStudent(student)
            }
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "collectionGroup/students")
            Result.failure(e)
        }
    }

    /**
     * Cross-creator student removal for SUPER_ADMIN and DIRECTOR regardless of who registered the student.
     */
    suspend fun deleteCloudStudentEverywhere(studentCode: String): Result<Int> {
        return try {
            requireUserId()
            var deleted = 0
            val snap = db.collectionGroup("students")
                .whereEqualTo("studentCode", studentCode)
                .get()
                .await()
            for (d in snap.documents) {
                d.reference.delete().await()
                deleted++
            }
            if (deleted == 0) {
                deleteCloudStudentByCode(studentCode)
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "collectionGroup/students")
            Result.failure(e)
        }
    }

    /**
     * Writes an immutable append-only audit log entry to `/audit_logs`.
     */
    suspend fun writeAuditLog(
        actorRole: String,
        action: String,
        studentId: String,
        details: String,
        targetOwnerUid: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated."))
        val docId = sanitizeDocId("AUD_${System.currentTimeMillis()}_${studentId}", "AUD")
        val ref = db.collection("audit_logs").document(docId)
        return try {
            val payload = hashMapOf<String, Any>(
                "actorUid" to uid,
                "actorRole" to actorRole.trim().uppercase(Locale.US).take(40),
                "action" to action.trim().take(120),
                "studentId" to studentId.trim().take(120),
                "targetOwnerUid" to targetOwnerUid.trim().take(128),
                "details" to details.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    /**
     * Creates or updates an official certificate document in `/certificates` (SUPER_ADMIN & DIRECTOR only).
     */
    suspend fun upsertCloudCertificate(
        certificateNumber: String,
        studentName: String,
        studentCode: String,
        title: String,
        achievement: String,
        courseName: String,
        grade: String,
        branchName: String,
        completionDate: String,
        hijriDate: String,
        signedByLeft: String,
        signedByRight: String,
        issuerRole: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated."))
        val docId = sanitizeDocId(certificateNumber, "CERT")
        val ref = db.collection("certificates").document(docId)
        return try {
            val data = hashMapOf<String, Any>(
                "certificateNumber" to certificateNumber.trim().take(60),
                "studentName" to studentName.trim().take(120),
                "studentCode" to studentCode.trim().take(40),
                "title" to title.trim().take(160),
                "achievement" to achievement.trim().take(1200),
                "courseName" to courseName.trim().take(160),
                "grade" to grade.trim().take(80),
                "branchName" to branchName.trim().take(120),
                "completionDate" to completionDate.trim().take(40),
                "hijriDate" to hijriDate.trim().take(60),
                "signedByLeft" to signedByLeft.trim().take(120),
                "signedByRight" to signedByRight.trim().take(120),
                "issuerUid" to uid,
                "issuerRole" to issuerRole.trim().uppercase(Locale.US),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(data).await()
            } else {
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudStudents(): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google."))
        val colPath = "users/$uid/students"
        return try {
            val snap = db.collection("users").document(uid).collection("students").get().await()
            var deleted = 0
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
                deleted += chunk.size
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudPayments(): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google."))
        val colPath = "users/$uid/fee_payments"
        return try {
            val snap = db.collection("users").document(uid).collection("fee_payments").get().await()
            var deleted = 0
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
                deleted += chunk.size
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    fun observeCloudPayments(): Flow<List<CloudFeePayment>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/fee_payments"
        emitAll(
            db.collection("users").document(uid).collection("fee_payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFeePayment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertCloudPayment(payment: FeePaymentEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fee_payments"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(payment.receiptNumber, "RCP")
            val docRef = db.collection("users").document(uid).collection("fee_payments").document(docId)
            docPath = docRef.path
            val model = CloudFeePayment(
                userId = uid,
                receiptNumber = payment.receiptNumber,
                studentCode = payment.studentCode,
                studentName = payment.studentName,
                feeType = payment.feeType,
                feePeriodKey = payment.feePeriodKey,
                amountNgn = payment.amountNgn.toLong(),
                academicYear = payment.academicYear,
                paymentDateLabel = payment.paymentDateLabel,
                receivingOfficer = payment.receivingOfficer,
                correctedFlag = payment.isCorrected,
                correctionSummary = payment.correctionSummary
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                val alreadyCorrected = snap.getBoolean("correctedFlag") ?: false
                if (!alreadyCorrected) {
                    val updateMap = buildMap<String, Any> {
                        put("amountNgn", model.amountNgn.coerceIn(0L, 100_000_000L))
                        put("correctedFlag", model.correctedFlag)
                        if (model.correctionSummary.isNotBlank()) {
                            put("correctionSummary", model.correctionSummary.take(300))
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updateMap).await()
                }
            } else {
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCloudBackups(): Flow<List<CloudBackupSnapshot>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cloud_backups"
        emitAll(
            db.collection("users").document(uid).collection("cloud_backups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBackupSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCloudBackup(
        label: String,
        studentCount: Int,
        paymentCount: Int,
        totalCollectedNgn: Int,
        exportedBy: String,
        summaryText: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_backups"
        return try {
            val uid = requireUserId()
            val backupId = "backup_${System.currentTimeMillis()}"
            val docRef = db.collection("users").document(uid).collection("cloud_backups").document(backupId)
            docPath = docRef.path
            val snapshot = CloudBackupSnapshot(
                userId = uid,
                label = label,
                studentCount = studentCount.toLong(),
                paymentCount = paymentCount.toLong(),
                totalCollectedNgn = totalCollectedNgn.toLong(),
                exportedBy = exportedBy,
                summaryText = summaryText
            )
            docRef.set(snapshot.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selfRegisterAsStudentCloud(
        fullName: String,
        phone: String,
        linkedStudentCodesCsv: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "role" to UserRole.STUDENT.name,
                    "linkedStudentCodesCsv" to linkedStudentCodesCsv.trim().uppercase(Locale.US).take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishCloudCommunityPost(post: com.example.data.model.CommunityPostEntity): Result<Unit> {
        var docPath = "community_posts"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(post.cloudDocId.ifBlank { "post_${post.id}" }, "POST")
            val docRef = db.collection("community_posts").document(docId)
            docPath = docRef.path
            val model = CloudCommunityPost(
                authorId = uid,
                authorName = post.authorName,
                authorRole = post.authorRole,
                classTag = post.classTag,
                postType = post.postType,
                title = post.title,
                caption = post.caption,
                mediaType = post.mediaType,
                eventDateLabel = post.eventDateLabel,
                likesCount = post.likesCount.toLong(),
                commentsCount = post.commentsCount.toLong()
            )
            docRef.set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCloudCommunityPost(post: com.example.data.model.CommunityPostEntity): Result<Unit> {
        var docPath = "community_posts"
        return try {
            requireUserId()
            val docId = sanitizeDocId(post.cloudDocId.ifBlank { "post_${post.id}" }, "POST")
            val docRef = db.collection("community_posts").document(docId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "classTag" to post.classTag.trim().ifBlank { "All Classes" }.take(80),
                    "postType" to post.postType.take(40),
                    "title" to post.title.trim().take(160),
                    "caption" to post.caption.trim().take(1500),
                    "mediaType" to post.mediaType.take(20),
                    "eventDateLabel" to post.eventDateLabel.trim().take(60),
                    "likesCount" to post.likesCount.toLong().coerceAtLeast(0L),
                    "commentsCount" to post.commentsCount.toLong().coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudCommunityPost(post: com.example.data.model.CommunityPostEntity): Result<Unit> {
        var docPath = "community_posts"
        return try {
            requireUserId()
            val docId = sanitizeDocId(post.cloudDocId.ifBlank { "post_${post.id}" }, "POST")
            val docRef = db.collection("community_posts").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncFollowStateCloud(
        targetId: String,
        targetName: String,
        targetRole: String,
        targetType: String,
        isFollowing: Boolean
    ): Result<Unit> {
        var docPath = "follows"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId("${uid}_$targetId", "FLW")
            val docRef = db.collection("follows").document(docId)
            docPath = docRef.path
            if (isFollowing) {
                val model = CloudFollowRecord(
                    followerId = uid,
                    targetId = targetId,
                    targetName = targetName,
                    targetRole = targetRole,
                    targetType = targetType
                )
                docRef.set(model.toCreateMap()).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitStudyCloud(submission: com.example.data.model.StudySubmissionEntity): Result<Unit> {
        var docPath = "study_submissions"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(submission.cloudDocId.ifBlank { "sub_${submission.id}" }, "SUB")
            val docRef = db.collection("study_submissions").document(docId)
            docPath = docRef.path
            val model = CloudStudySubmission(
                studentOwnerId = uid,
                studentCode = submission.studentCode,
                studentName = submission.studentName,
                className = submission.className,
                studyCategory = submission.studyCategory,
                surahOrTopic = submission.surahOrTopic,
                studentNotes = submission.studentNotes
            )
            docRef.set(model.toStudentCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewStudyCloud(submission: com.example.data.model.StudySubmissionEntity): Result<Unit> {
        var docPath = "study_submissions"
        return try {
            requireUserId()
            val docId = sanitizeDocId(submission.cloudDocId.ifBlank { "sub_${submission.id}" }, "SUB")
            val docRef = db.collection("study_submissions").document(docId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to submission.status,
                    "gradeScore" to submission.gradeScore.toLong().coerceIn(0L, 100L),
                    "teacherFeedback" to submission.teacherFeedback.take(1500),
                    "reviewedBy" to submission.reviewedBy.take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently disabled: app updates must never purge cloud users, approvals, or school records.
     */
    suspend fun purgeLegacyCloudUsersAndRecordsOnce(): Result<Boolean> = Result.success(false)

    suspend fun saveLiveAppState(
        payloadJson: String,
        portalSessionActive: Boolean,
        lastRoute: String,
        version: Long = 5L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_state/$LIVE_STATE_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_STATE_DOC_ID)
            docPath = docRef.path
            val model = CloudAppState(
                userId = uid,
                payloadJson = payloadJson,
                portalSessionActive = portalSessionActive,
                lastRoute = lastRoute.ifBlank { "home" },
                version = version
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setCloudPortalSessionActive(
        active: Boolean,
        lastRoute: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_state/$LIVE_STATE_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_STATE_DOC_ID)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = buildMap<String, Any> {
                    put("portalSessionActive", active)
                    if (!lastRoute.isNullOrBlank()) {
                        put("lastRoute", lastRoute.take(120))
                    }
                    put("version", 5L)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                val model = CloudAppState(
                    userId = uid,
                    payloadJson = "{}",
                    portalSessionActive = active,
                    lastRoute = lastRoute?.ifBlank { "home" } ?: "home",
                    version = 5L
                )
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadLiveAppState(): Result<CloudAppState?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_state/$LIVE_STATE_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_STATE_DOC_ID)
            docPath = docRef.path
            val snap = docRef.get().await()
            val state = if (!snap.exists()) null else snap.toObject(
                CloudAppState::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(state)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveOwnerDeviceTransfer(recordJson: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_state/$LIVE_TRANSFER_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_TRANSFER_DOC_ID)
            docPath = docRef.path
            val model = CloudAppState(
                userId = uid,
                payloadJson = recordJson,
                portalSessionActive = false,
                lastRoute = "device_transfer",
                version = 1L
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadOwnerDeviceTransfer(): Result<String?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_state/$LIVE_TRANSFER_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_TRANSFER_DOC_ID)
            docPath = docRef.path
            val snap = docRef.get().await()
            val json = if (!snap.exists()) null else snap.getString("payloadJson")?.takeIf { it.isNotBlank() }
            Result.success(json)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeOwnerDeviceTransfer(onChanged: (String?) -> Unit): com.google.firebase.firestore.ListenerRegistration? {
        val uid = auth.currentUser?.uid ?: return null
        val docRef = db.collection("users").document(uid).collection("app_state").document(LIVE_TRANSFER_DOC_ID)
        return docRef.addSnapshotListener { snap, error ->
            if (error != null) return@addSnapshotListener
            val json = snap?.takeIf { it.exists() }?.getString("payloadJson")?.takeIf { it.isNotBlank() }
            onChanged(json)
        }
    }

    suspend fun publishAppReleaseNotice(notice: AppReleaseNotice): Result<Unit> {
        val docPath = "school_config/$APP_RELEASE_DOC_ID"
        return try {
            requireUserId()
            val data = mapOf(
                "latestVersionCode" to notice.latestVersionCode,
                "latestVersionName" to notice.latestVersionName.trim().take(40),
                "minSupportedVersionCode" to notice.minSupportedVersionCode,
                "downloadUrl" to notice.downloadUrl.trim().take(500),
                "releaseNotes" to notice.releaseNotes.trim().take(1000),
                "isMandatory" to notice.isMandatory,
                "preUpdateSyncRequired" to notice.preUpdateSyncRequired,
                "publishedBy" to notice.publishedBy.trim().take(120),
                "publishedAt" to notice.publishedAt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_config").document(APP_RELEASE_DOC_ID).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAppReleaseNotice(): Result<AppReleaseNotice?> {
        val docPath = "school_config/$APP_RELEASE_DOC_ID"
        return try {
            requireUserId()
            val snap = db.collection("school_config").document(APP_RELEASE_DOC_ID).get().await()
            Result.success(parseAppReleaseNotice(snap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeAppReleaseNotice(onChanged: (AppReleaseNotice?) -> Unit): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        val docRef = db.collection("school_config").document(APP_RELEASE_DOC_ID)
        return docRef.addSnapshotListener { snap, error ->
            if (error != null) return@addSnapshotListener
            onChanged(parseAppReleaseNotice(snap))
        }
    }

    private fun parseAppReleaseNotice(snap: DocumentSnapshot?): AppReleaseNotice? {
        if (snap == null || !snap.exists()) return null
        val code = (snap.getLong("latestVersionCode") ?: 0L).toInt()
        if (code <= 0) return null
        return AppReleaseNotice(
            latestVersionCode = code,
            latestVersionName = snap.getString("latestVersionName").orEmpty().ifBlank { "$code.0" },
            minSupportedVersionCode = (snap.getLong("minSupportedVersionCode") ?: 0L).toInt(),
            downloadUrl = snap.getString("downloadUrl").orEmpty(),
            releaseNotes = snap.getString("releaseNotes").orEmpty(),
            isMandatory = snap.getBoolean("isMandatory") ?: false,
            preUpdateSyncRequired = snap.getBoolean("preUpdateSyncRequired") ?: true,
            publishedBy = snap.getString("publishedBy").orEmpty(),
            publishedAt = snap.getLong("publishedAt") ?: 0L
        )
    }

    suspend fun publishRevokedRegistry(payloadJson: String): Result<Unit> {
        val docPath = "school_config/$REVOKED_REGISTRY_DOC_ID"
        return try {
            requireUserId()
            val data = mapOf(
                "payloadJson" to payloadJson.take(650000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_config").document(REVOKED_REGISTRY_DOC_ID).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchRevokedRegistry(): Result<String?> {
        val docPath = "school_config/$REVOKED_REGISTRY_DOC_ID"
        return try {
            requireUserId()
            val snap = db.collection("school_config").document(REVOKED_REGISTRY_DOC_ID).get().await()
            Result.success(snap.takeIf { it.exists() }?.getString("payloadJson"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeRevokedRegistry(onChanged: (String?) -> Unit): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        val docRef = db.collection("school_config").document(REVOKED_REGISTRY_DOC_ID)
        return docRef.addSnapshotListener { snap, error ->
            if (error != null) return@addSnapshotListener
            val json = snap?.takeIf { it.exists() }?.getString("payloadJson")
            onChanged(json)
        }
    }

    fun observeRemoteScreenshotPolicy(onChanged: (RemoteScreenshotPolicy) -> Unit): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        val docRef = db.collection("school_config").document(PWA_REMOTE_CONFIG_DOC_ID)
        return docRef.addSnapshotListener { snap, error ->
            if (error != null) {
                onChanged(RemoteScreenshotPolicy())
                return@addSnapshotListener
            }
            val payloadJson = snap?.takeIf { it.exists() }?.getString("payloadJson")
            onChanged(RemoteScreenshotPolicy.fromRemoteConfigJson(payloadJson))
        }
    }

    private fun normalizePortalAccountId(rawSchoolId: String): String =
        rawSchoolId.trim().replace(Regex("\\s+"), "").uppercase(Locale.US)

    private fun isValidPortalAccountDocId(id: String): Boolean =
        id.matches(PORTAL_ACCOUNT_ID_REGEX)

    /**
     * Publishes or updates an Owner-registered member's cross-device authentication record
     * under `/portal_accounts/{schoolIdNo}`. Stores ONLY salted PBKDF2-HMAC-SHA256 `passwordHash`
     * and `salt` — never plaintext passwords and never `ownerEncryptedPassword`.
     */
    suspend fun upsertPortalAccount(
        user: com.example.data.model.UserAccountEntity,
        clearBinding: Boolean = false
    ): Result<Unit> {
        if (user.isSingleOwnerAccount() || user.role == UserRole.SUPER_ADMIN.name) {
            return Result.success(Unit)
        }
        val docId = normalizePortalAccountId(user.schoolIdNo)
        if (!isValidPortalAccountDocId(docId) || docId.startsWith("PENDING-")) {
            return Result.failure(IllegalArgumentException("Cannot sync portal account: invalid or pending School ID '$docId'."))
        }
        if (!com.example.data.repository.SchoolRepository.isRealPasswordHash(user.passwordHash, user.salt)) {
            return Result.failure(IllegalStateException("Cannot sync portal account '$docId': account password has not been issued yet."))
        }
        val docPath = "$PORTAL_ACCOUNTS_COLLECTION/$docId"
        return try {
            requireUserId()
            val docRef = db.collection(PORTAL_ACCOUNTS_COLLECTION).document(docId)
            val model = CloudPortalAccount(
                schoolIdNo = docId,
                optionalExternalId = normalizePortalAccountId(user.optionalExternalId).ifBlank { docId },
                fullName = user.fullName,
                email = user.email,
                phone = user.phone,
                role = user.role,
                branchId = user.branchId,
                linkedStudentCodesCsv = user.linkedStudentCodesCsv,
                classOrDepartment = user.classOrDepartment,
                passwordHash = user.passwordHash,
                salt = user.salt,
                boundUid = "",
                boundDeviceId = if (clearBinding) "" else user.boundDeviceId,
                connectedGoogleEmail = user.connectedGoogleEmail,
                delegatedPermissionsCsv = user.delegatedPermissionsCsv,
                canViewReports = user.canViewReports,
                canEditRecords = user.canEditRecords,
                canApproveRecords = user.canApproveRecords,
                canDeleteRecords = user.canDeleteRecords,
                activeStatus = user.isActive,
                ownerApproved = user.isOwnerApproved
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(model.toAdminUpdateMap(clearBinding = clearBinding)).await()
            } else {
                docRef.set(model.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Looks up a single registered member document by exact School ID (get-only; collection listing is denied).
     */
    suspend fun fetchPortalAccountBySchoolId(rawSchoolId: String): Result<CloudPortalAccount?> {
        val docId = normalizePortalAccountId(rawSchoolId)
        if (!isValidPortalAccountDocId(docId)) {
            return Result.success(null)
        }
        val docPath = "$PORTAL_ACCOUNTS_COLLECTION/$docId"
        return try {
            requireUserId()
            val snap = db.collection(PORTAL_ACCOUNTS_COLLECTION).document(docId).get().await()
            val account = if (!snap.exists()) null else snap.toObject(
                CloudPortalAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Claims first-time login binding (`boundUid`, `boundDeviceId`, `connectedGoogleEmail`)
     * on `/portal_accounts/{schoolIdNo}` so another Google account cannot subsequently fetch it.
     */
    suspend fun claimPortalAccountBinding(
        rawSchoolId: String,
        deviceId: String
    ): Result<Unit> {
        val docId = normalizePortalAccountId(rawSchoolId)
        if (!isValidPortalAccountDocId(docId)) return Result.success(Unit)
        val docPath = "$PORTAL_ACCOUNTS_COLLECTION/$docId"
        return try {
            val uid = requireUserId()
            val userEmail = (auth.currentUser?.email ?: "").trim().lowercase(Locale.US).take(150)
            val docRef = db.collection(PORTAL_ACCOUNTS_COLLECTION).document(docId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val existingBoundUid = snap.getString("boundUid").orEmpty()
            if (existingBoundUid.isNotBlank()) {
                return if (existingBoundUid == uid) {
                    Result.success(Unit)
                } else {
                    Result.failure(
                        IllegalStateException("This School ID is already activated on another Google account. Contact the School Owner to reset device binding.")
                    )
                }
            }
            val existingBoundEmail = snap.getString("connectedGoogleEmail").orEmpty().trim().lowercase(Locale.US)
            val resolvedEmail = existingBoundEmail.ifBlank { userEmail }
            val existingBoundDevice = snap.getString("boundDeviceId").orEmpty().trim()
            val resolvedBoundDevice = if (com.example.data.repository.UserDevicePolicyHelper.isMultiDevicePolicy(existingBoundDevice)) {
                existingBoundDevice
            } else {
                deviceId.trim().take(100)
            }
            docRef.update(
                mapOf(
                    "boundUid" to uid,
                    "boundDeviceId" to resolvedBoundDevice,
                    "connectedGoogleEmail" to resolvedEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePortalAccount(rawSchoolId: String): Result<Unit> {
        val docId = normalizePortalAccountId(rawSchoolId)
        if (!isValidPortalAccountDocId(docId)) return Result.success(Unit)
        val docPath = "$PORTAL_ACCOUNTS_COLLECTION/$docId"
        return try {
            requireUserId()
            db.collection(PORTAL_ACCOUNTS_COLLECTION).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Safe, idempotent backfill used by the Owner to publish existing local accounts
     * (created before cross-device portal_accounts sync existed) without altering any credentials or IDs.
     */
    suspend fun syncAllLocalPortalAccounts(
        users: List<com.example.data.model.UserAccountEntity>
    ): Result<Int> {
        return try {
            requireUserId()
            var synced = 0
            users.forEach { user ->
                if (!user.isSingleOwnerAccount() &&
                    user.role != UserRole.SUPER_ADMIN.name &&
                    isValidPortalAccountDocId(normalizePortalAccountId(user.schoolIdNo)) &&
                    !normalizePortalAccountId(user.schoolIdNo).startsWith("PENDING-") &&
                    com.example.data.repository.SchoolRepository.isRealPasswordHash(user.passwordHash, user.salt)
                ) {
                    if (upsertPortalAccount(user, clearBinding = false).isSuccess) {
                        synced++
                    }
                }
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertDeviceChangeRequest(
        record: com.example.data.repository.DeviceChangeRequestRecord
    ): Result<Unit> {
        val docId = record.requestId.trim()
        if (docId.isBlank()) return Result.failure(IllegalArgumentException("Missing requestId"))
        val docPath = "$DEVICE_CHANGE_REQUESTS_COLLECTION/$docId"
        return try {
            val uid = requireUserId()
            val payload = hashMapOf<String, Any>(
                "requestId" to docId,
                "requestedByUid" to uid,
                "userSchoolId" to record.userSchoolId.take(150),
                "userEmail" to record.userEmail.take(150),
                "userFullName" to record.userFullName.ifBlank { "Member" }.take(120),
                "oldDeviceId" to record.oldDeviceId.take(128),
                "currentDeviceLabel" to record.currentDeviceLabel.take(100),
                "newDeviceId" to record.newDeviceId.take(128),
                "newDeviceLabel" to record.newDeviceLabel.take(100),
                "reason" to record.reason.take(300),
                "otpHash" to record.otpHash.take(128),
                "otpSalt" to record.otpSalt.take(64),
                "otpExpiresAt" to record.otpExpiresAt,
                "otpAttempts" to record.otpAttempts.coerceIn(0, 10),
                "resendAvailableAt" to record.resendAvailableAt,
                "status" to record.status,
                "createdAtMillis" to record.createdAt,
                "resolvedAtMillis" to record.resolvedAt,
                "resolvedBy" to record.resolvedBy.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(DEVICE_CHANGE_REQUESTS_COLLECTION).document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceChangeRequestStatus(
        requestId: String,
        status: String,
        resolvedBy: String,
        resolvedAtMillis: Long = System.currentTimeMillis(),
        otpAttempts: Int? = null
    ): Result<Unit> {
        val docId = requestId.trim()
        if (docId.isBlank()) return Result.failure(IllegalArgumentException("Missing requestId"))
        val docPath = "$DEVICE_CHANGE_REQUESTS_COLLECTION/$docId"
        return try {
            requireUserId()
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "resolvedBy" to resolvedBy.take(120),
                "resolvedAtMillis" to resolvedAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (otpAttempts != null) {
                update["otpAttempts"] = otpAttempts.coerceIn(0, 10)
            }
            db.collection(DEVICE_CHANGE_REQUESTS_COLLECTION).document(docId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeDeviceChangeRequestsForAdmin(
        onChanged: (List<com.example.data.repository.DeviceChangeRequestRecord>) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        return db.collection(DEVICE_CHANGE_REQUESTS_COLLECTION)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val records = snap.documents.mapNotNull { doc ->
                    val reqId = doc.getString("requestId").orEmpty().ifBlank { doc.id }
                    if (reqId.isBlank()) return@mapNotNull null
                    com.example.data.repository.DeviceChangeRequestRecord(
                        requestId = reqId,
                        userSchoolId = doc.getString("userSchoolId").orEmpty(),
                        userEmail = doc.getString("userEmail").orEmpty(),
                        userFullName = doc.getString("userFullName").orEmpty(),
                        oldDeviceId = doc.getString("oldDeviceId").orEmpty(),
                        currentDeviceLabel = doc.getString("currentDeviceLabel").orEmpty(),
                        newDeviceId = doc.getString("newDeviceId").orEmpty(),
                        newDeviceLabel = doc.getString("newDeviceLabel").orEmpty(),
                        reason = doc.getString("reason").orEmpty(),
                        otpHash = doc.getString("otpHash").orEmpty(),
                        otpSalt = doc.getString("otpSalt").orEmpty(),
                        otpExpiresAt = doc.getLong("otpExpiresAt") ?: 0L,
                        otpAttempts = (doc.getLong("otpAttempts") ?: 0L).toInt(),
                        resendAvailableAt = doc.getLong("resendAvailableAt") ?: 0L,
                        status = doc.getString("status").orEmpty().ifBlank {
                            com.example.data.repository.DeviceChangeRequestRecord.STATUS_PENDING
                        },
                        createdAt = doc.getLong("createdAtMillis") ?: 0L,
                        resolvedAt = doc.getLong("resolvedAtMillis") ?: 0L,
                        resolvedBy = doc.getString("resolvedBy").orEmpty()
                    )
                }.sortedByDescending { it.createdAt }
                onChanged(records)
            }
    }

    /**
     * Real-time document listener on `/portal_accounts/{schoolIdNo}` for the active signed-in
     * non-owner member. Immediately reports permission changes, activeStatus=false, or deletion
     * so the active device is kicked in real time.
     */
    fun observePortalAccountDoc(
        rawSchoolId: String,
        onChanged: (account: CloudPortalAccount?, exists: Boolean) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        val docId = normalizePortalAccountId(rawSchoolId)
        if (!isValidPortalAccountDocId(docId)) return null
        return db.collection(PORTAL_ACCOUNTS_COLLECTION).document(docId)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                if (!snap.exists()) {
                    onChanged(null, false)
                } else {
                    val account = snap.toObject(
                        CloudPortalAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    onChanged(account, true)
                }
            }
    }

    /**
     * Real-time collection listener on `/community_posts` (visibility == "SCHOOL") so every
     * signed-in user sees new posts, likes, and comment counts live.
     */
    fun observeCommunityPostsLive(
        onChanged: (List<Pair<String, CloudCommunityPost>>) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        auth.currentUser?.uid ?: return null
        return db.collection("community_posts")
            .whereEqualTo("visibility", "SCHOOL")
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { doc ->
                    val post = doc.toObject(
                        CloudCommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    doc.id to post
                }
                onChanged(items)
            }
    }

    /**
     * Updates ONLY `likesCount`, `commentsCount`, and `updatedAt` on `/community_posts/{docId}`,
     * matching the non-author engagement rule in `firestore.rules`.
     */
    suspend fun updateCommunityPostEngagement(
        post: com.example.data.model.CommunityPostEntity,
        likesCount: Int,
        commentsCount: Int
    ): Result<Unit> {
        var docPath = "community_posts"
        return try {
            requireUserId()
            val docId = sanitizeDocId(post.cloudDocId.ifBlank { "post_${post.id}" }, "POST")
            val docRef = db.collection("community_posts").document(docId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "likesCount" to likesCount.toLong().coerceAtLeast(0L),
                    "commentsCount" to commentsCount.toLong().coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Real-time listener on `/follows` scoped strictly to the signed-in user's followerId.
     */
    fun observeMyFollowTargetIds(
        onChanged: (Set<String>) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration? {
        val uid = auth.currentUser?.uid ?: return null
        return db.collection("follows")
            .whereEqualTo("followerId", uid)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val targets = snap.documents.mapNotNull { it.getString("targetId")?.takeIf(String::isNotBlank) }.toSet()
                onChanged(targets)
            }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "darulhikmati01@gmail.com"
        const val LEGACY_PURGE_MARKER_DOC = "legacy_purge_v6"
        const val LIVE_STATE_DOC_ID = "live_state"
        const val LIVE_TRANSFER_DOC_ID = "owner_device_transfer"
        const val APP_RELEASE_DOC_ID = "app_release"
        const val REVOKED_REGISTRY_DOC_ID = "revoked_registry"
        const val PWA_REMOTE_CONFIG_DOC_ID = "pwa_remote_config"
        const val PORTAL_ACCOUNTS_COLLECTION = "portal_accounts"
        const val DEVICE_CHANGE_REQUESTS_COLLECTION = "device_change_requests"
        private val PORTAL_ACCOUNT_ID_REGEX = Regex("^[A-Z0-9_\\-]{3,40}$")
    }
}

data class AppReleaseNotice(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minSupportedVersionCode: Int = 0,
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val isMandatory: Boolean = false,
    val preUpdateSyncRequired: Boolean = true,
    val publishedBy: String = "",
    val publishedAt: Long = System.currentTimeMillis()
) {
    fun isUpdateRequiredFor(installedVersionCode: Int): Boolean =
        isMandatory || (minSupportedVersionCode > 0 && installedVersionCode < minSupportedVersionCode)

    fun isUpdateAvailableFor(installedVersionCode: Int): Boolean =
        latestVersionCode > installedVersionCode || isUpdateRequiredFor(installedVersionCode)
}

/**
 * Shared role-based screenshot policy synced from `/school_config/pwa_remote_config`.
 * Default/fallback strictly allows ONLY `SUPER_ADMIN` (Owner) and `DIRECTOR`.
 */
data class RemoteScreenshotPolicy(
    val allowRoles: Set<String> = DEFAULT_ALLOW_ROLES,
    val enforceOnWeb: Boolean = true,
    val enforceOnApk: Boolean = true
) {
    fun isAllowedForRole(role: String?, isSingleOwner: Boolean): Boolean {
        if (isSingleOwner) return allowRoles.contains("SUPER_ADMIN") || DEFAULT_ALLOW_ROLES.contains("SUPER_ADMIN")
        if (!enforceOnApk) return true
        val normalized = role?.trim()?.uppercase(Locale.US).orEmpty()
        if (normalized.isBlank()) return false
        return normalized in allowRoles
    }

    companion object {
        val DEFAULT_ALLOW_ROLES: Set<String> = setOf("SUPER_ADMIN", "DIRECTOR")
        private val PRIVILEGED_CAPABLE_ROLES: Set<String> = setOf("SUPER_ADMIN", "DIRECTOR")

        fun fromRemoteConfigJson(payloadJson: String?): RemoteScreenshotPolicy {
            if (payloadJson.isNullOrBlank()) return RemoteScreenshotPolicy()
            return runCatching {
                val root = org.json.JSONObject(payloadJson)
                val policyObj = root.optJSONObject("screenshotPolicy") ?: return RemoteScreenshotPolicy()
                val enforceWeb = policyObj.optBoolean("enforceOnWeb", true)
                val enforceApk = policyObj.optBoolean("enforceOnApk", true)
                val arr = policyObj.optJSONArray("allowRoles")
                val parsedRoles = mutableSetOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val r = arr.optString(i).trim().uppercase(Locale.US)
                        // Safe ceiling: only privileged roles (SUPER_ADMIN / DIRECTOR) may be whitelisted for screenshots.
                        if (r in PRIVILEGED_CAPABLE_ROLES) parsedRoles.add(r)
                    }
                }
                if (parsedRoles.isEmpty()) parsedRoles.add("SUPER_ADMIN")
                RemoteScreenshotPolicy(
                    allowRoles = parsedRoles,
                    enforceOnWeb = enforceWeb,
                    enforceOnApk = enforceApk
                )
            }.getOrDefault(RemoteScreenshotPolicy())
        }
    }
}
