package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "PARENT",
    val branchId: Long = 1L,
    val linkedStudentCodesCsv: String = "",
    val optionalExternalId: String = "",
    val schoolIdNo: String = "",
    val connectedFacebookId: String = "",
    val delegatedPermissionsCsv: String = "",
    val canViewReports: Boolean = false,
    val canEditRecords: Boolean = false,
    val canApproveRecords: Boolean = false,
    val canDeleteRecords: Boolean = false,
    val activeStatus: Boolean = true,
    val ownerApproved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("fullName", fullName.take(100))
        put("email", email.take(150))
        if (phone.isNotBlank()) put("phone", phone.take(30))
        put("role", role)
        put("branchId", branchId.coerceAtLeast(1L))
        if (linkedStudentCodesCsv.isNotBlank()) {
            put("linkedStudentCodesCsv", linkedStudentCodesCsv.take(500))
        }
        if (optionalExternalId.isNotBlank()) {
            put("optionalExternalId", optionalExternalId.take(120))
        }
        if (schoolIdNo.isNotBlank()) {
            put("schoolIdNo", schoolIdNo.take(40))
        }
        if (connectedFacebookId.isNotBlank()) {
            put("connectedFacebookId", connectedFacebookId.take(120))
        }
        if (delegatedPermissionsCsv.isNotBlank()) {
            put("delegatedPermissionsCsv", delegatedPermissionsCsv.take(600))
        }
        put("canViewReports", canViewReports)
        put("canEditRecords", canEditRecords)
        put("canApproveRecords", canApproveRecords)
        put("canDeleteRecords", canDeleteRecords)
        put("activeStatus", activeStatus)
        put("ownerApproved", ownerApproved)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

/**
 * Cross-device School ID account directory document stored under `/portal_accounts/{schoolIdNo}`.
 * - Strictly get-only (`allow list: if false;` in Firestore rules) so accounts cannot be enumerated.
 * - Stores ONLY salted PBKDF2-HMAC-SHA256 `passwordHash` and `salt` — NEVER plaintext passwords
 *   and NEVER `ownerEncryptedPassword`.
 * - Bound on first verified login (`boundUid` + `boundDeviceId`) to prevent account hijacking.
 */
@Keep
@IgnoreExtraProperties
data class CloudPortalAccount(
    @DocumentId val id: String = "",
    val schoolIdNo: String = "",
    val optionalExternalId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "STUDENT",
    val branchId: Long = 1L,
    val linkedStudentCodesCsv: String = "",
    val classOrDepartment: String = "",
    val passwordHash: String = "",
    val salt: String = "",
    val boundUid: String = "",
    val boundDeviceId: String = "",
    val connectedGoogleEmail: String = "",
    val delegatedPermissionsCsv: String = "",
    val canViewReports: Boolean = false,
    val canEditRecords: Boolean = false,
    val canApproveRecords: Boolean = false,
    val canDeleteRecords: Boolean = false,
    val activeStatus: Boolean = true,
    val ownerApproved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("schoolIdNo", schoolIdNo.trim().uppercase().take(40))
        put("optionalExternalId", optionalExternalId.trim().uppercase().take(40))
        put("fullName", fullName.trim().ifBlank { "Member" }.take(100))
        put("email", email.trim().lowercase().take(150))
        put("phone", phone.trim().take(30))
        put("role", role)
        put("branchId", branchId.coerceAtLeast(1L))
        put("linkedStudentCodesCsv", linkedStudentCodesCsv.trim().uppercase().take(500))
        put("classOrDepartment", classOrDepartment.trim().take(120))
        put("passwordHash", passwordHash.take(128))
        put("salt", salt.take(128))
        put("boundUid", boundUid.take(128))
        put("boundDeviceId", boundDeviceId.take(100))
        put("connectedGoogleEmail", connectedGoogleEmail.trim().lowercase().take(150))
        put("delegatedPermissionsCsv", delegatedPermissionsCsv.take(600))
        put("canViewReports", canViewReports)
        put("canEditRecords", canEditRecords)
        put("canApproveRecords", canApproveRecords)
        put("canDeleteRecords", canDeleteRecords)
        put("activeStatus", activeStatus)
        put("ownerApproved", ownerApproved)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toAdminUpdateMap(clearBinding: Boolean): Map<String, Any> = buildMap {
        put("fullName", fullName.trim().ifBlank { "Member" }.take(100))
        put("email", email.trim().lowercase().take(150))
        put("phone", phone.trim().take(30))
        put("role", role)
        put("branchId", branchId.coerceAtLeast(1L))
        put("linkedStudentCodesCsv", linkedStudentCodesCsv.trim().uppercase().take(500))
        put("optionalExternalId", optionalExternalId.trim().uppercase().take(40))
        put("classOrDepartment", classOrDepartment.trim().take(120))
        put("passwordHash", passwordHash.take(128))
        put("salt", salt.take(128))
        if (clearBinding) {
            put("boundUid", "")
            put("boundDeviceId", "")
        } else if (boundDeviceId.isNotBlank()) {
            put("boundDeviceId", boundDeviceId.take(100))
        }
        put("connectedGoogleEmail", connectedGoogleEmail.trim().lowercase().take(150))
        put("delegatedPermissionsCsv", delegatedPermissionsCsv.take(600))
        put("canViewReports", canViewReports)
        put("canEditRecords", canEditRecords)
        put("canApproveRecords", canApproveRecords)
        put("canDeleteRecords", canDeleteRecords)
        put("activeStatus", activeStatus)
        put("ownerApproved", ownerApproved)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudStudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val gender: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val learningLevelName: String = "",
    val className: String = "",
    val branchName: String = "",
    val admissionDate: String = "",
    val status: String = "ACTIVE",
    val arrearsBalanceNgn: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("studentCode", studentCode.take(32))
        put("fullName", fullName.take(120))
        if (gender.isNotBlank()) put("gender", gender.take(20))
        if (parentName.isNotBlank()) put("parentName", parentName.take(120))
        if (parentPhone.isNotBlank()) put("parentPhone", parentPhone.take(30))
        put("learningLevelName", learningLevelName.ifBlank { "Huruuful Hikmah" }.take(80))
        if (className.isNotBlank()) put("className", className.take(80))
        put("branchName", branchName.ifBlank { "Main Campus" }.take(120))
        if (admissionDate.isNotBlank()) put("admissionDate", admissionDate.take(30))
        put("status", status.ifBlank { "ACTIVE" })
        put("arrearsBalanceNgn", arrearsBalanceNgn.coerceIn(0L, 100_000_000L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("fullName", fullName.take(120))
        if (gender.isNotBlank()) put("gender", gender.take(20))
        if (parentName.isNotBlank()) put("parentName", parentName.take(120))
        if (parentPhone.isNotBlank()) put("parentPhone", parentPhone.take(30))
        put("learningLevelName", learningLevelName.ifBlank { "Huruuful Hikmah" }.take(80))
        if (className.isNotBlank()) put("className", className.take(80))
        put("branchName", branchName.ifBlank { "Main Campus" }.take(120))
        put("status", status.ifBlank { "ACTIVE" })
        put("arrearsBalanceNgn", arrearsBalanceNgn.coerceIn(0L, 100_000_000L))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudFeePayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val receiptNumber: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val feeType: String = "MONTHLY",
    val feePeriodKey: String = "",
    val amountNgn: Long = 0L,
    val academicYear: String = "",
    val paymentDateLabel: String = "",
    val receivingOfficer: String = "",
    val correctedFlag: Boolean = false,
    val correctionSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("receiptNumber", receiptNumber.take(40))
        put("studentCode", studentCode.take(32))
        put("studentName", studentName.take(120))
        put("feeType", feeType)
        put("feePeriodKey", feePeriodKey.ifBlank { "General" }.take(80))
        put("amountNgn", amountNgn.coerceIn(0L, 100_000_000L))
        put("academicYear", academicYear.ifBlank { "2026 / 2027" }.take(60))
        put("paymentDateLabel", paymentDateLabel.ifBlank { "2026-01-01" }.take(40))
        put("receivingOfficer", receivingOfficer.ifBlank { "School Officer" }.take(120))
        put("correctedFlag", correctedFlag)
        if (correctionSummary.isNotBlank()) put("correctionSummary", correctionSummary.take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudBackupSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val studentCount: Long = 0L,
    val paymentCount: Long = 0L,
    val totalCollectedNgn: Long = 0L,
    val exportedBy: String = "",
    val summaryText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "label" to label.ifBlank { "Backup Snapshot" }.take(160),
        "studentCount" to studentCount.coerceIn(0L, 1_000_000L),
        "paymentCount" to paymentCount.coerceIn(0L, 1_000_000L),
        "totalCollectedNgn" to totalCollectedNgn.coerceIn(0L, 1_000_000_000L),
        "exportedBy" to exportedBy.ifBlank { "User" }.take(120),
        "summaryText" to summaryText.ifBlank { "Cloud backup snapshot" }.take(4000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudCommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val classTag: String = "All Classes",
    val postType: String = "POST",
    val title: String = "",
    val caption: String = "",
    val mediaType: String = "TEXT",
    val eventDateLabel: String = "",
    val visibility: String = "SCHOOL",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorId" to authorId,
        "authorName" to authorName.ifBlank { "Darul Hikam Member" }.take(100),
        "authorRole" to authorRole,
        "classTag" to classTag.ifBlank { "All Classes" }.take(80),
        "postType" to postType,
        "title" to title.ifBlank { "Campus Update" }.take(160),
        "caption" to caption.ifBlank { "Shared with DARUL HIKAM01" }.take(1500),
        "mediaType" to mediaType,
        "eventDateLabel" to eventDateLabel.take(60),
        "visibility" to "SCHOOL",
        "likesCount" to likesCount.coerceAtLeast(0L),
        "commentsCount" to commentsCount.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudFollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val targetRole: String = "",
    val targetType: String = "USER",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "followerId" to followerId,
        "targetId" to targetId.take(120),
        "targetName" to targetName.take(120),
        "targetRole" to targetRole.take(40),
        "targetType" to targetType,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudStudySubmission(
    @DocumentId val id: String = "",
    val studentOwnerId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val className: String = "",
    val studyCategory: String = "QURAN_READING",
    val surahOrTopic: String = "",
    val studentNotes: String = "",
    val status: String = "SUBMITTED",
    val gradeScore: Long = 0L,
    val teacherFeedback: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toStudentCreateMap(): Map<String, Any> = mapOf(
        "studentOwnerId" to studentOwnerId,
        "studentCode" to studentCode.take(32),
        "studentName" to studentName.take(120),
        "className" to className.take(80),
        "studyCategory" to studyCategory,
        "surahOrTopic" to surahOrTopic.take(160),
        "studentNotes" to studentNotes.take(1500),
        "status" to "SUBMITTED",
        "gradeScore" to 0L,
        "teacherFeedback" to "",
        "reviewedBy" to "",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAppState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val payloadJson: String = "",
    val portalSessionActive: Boolean = false,
    val lastRoute: String = "home",
    val version: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "payloadJson" to payloadJson.take(700_000),
        "portalSessionActive" to portalSessionActive,
        "lastRoute" to lastRoute.ifBlank { "home" }.take(120),
        "version" to version.coerceIn(1L, 1000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "payloadJson" to payloadJson.take(700_000),
        "portalSessionActive" to portalSessionActive,
        "lastRoute" to lastRoute.ifBlank { "home" }.take(120),
        "version" to version.coerceIn(1L, 1000L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

