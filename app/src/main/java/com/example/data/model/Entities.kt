package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "school_config")
data class SchoolConfigEntity(
    @PrimaryKey val id: Int = 1,
    val schoolName: String = "DARUL HIKAM01",
    val organizationName: String = "Centre for Qur'an and Islamic Educations",
    val motto: String = "Light of the Qur'an, Wisdom for Life",
    val introduction: String = "DARUL HIKAM01 (دار الحكم) — Centre for Qur'an and Islamic Educations, Damare, Yola South, Adamawa State, Nigeria is dedicated to nurturing disciplined, God-conscious learners grounded in authentic Qur'anic recitation, memorization (Hifz), Tajweed, and foundational Islamic studies.",
    val mission: String = "To cultivate a generation of upright Muslims through structured Qur'anic literacy, memorization, moral refinement, and sound Islamic scholarship.",
    val vision: String = "To be a beacon of Qur'anic excellence and character development across all branches and communities.",
    val address: String = "Damare, Yola South, Adamawa State, Nigeria",
    val phone: String = "+234 704 662 7557",
    val email: String = "darulhikmati01@gmail.com",
    val openingHours: String = "Sun & Sat: After Subh–12:30 PM | Mon–Wed: After Subh–08:30 AM & Noon 12:30–03:30 PM | Mon/Wed/Thu Night: After Maghrib–08:30 PM | Fri: Weekly break (Africa/Lagos)",
    val academicYear: String = OfficialSchoolHierarchy.OFFICIAL_ACADEMIC_YEAR,
    val currencyCode: String = "NGN",
    val currencySymbol: String = "₦",
    val admissionFeeNgn: Int = 5000,
    val monthlyFeeNgn: Int = 1000,
    val walimaSaukaFeeNgn: Int = 1000,
    val annualFeeNgn: Int = 1000,
    val khatmulFeeNgn: Int = 50000,
    val khatmulFeePolicyApproved: Boolean = false,
    val bankAccountName: String = "Ibrahim Abubakar",
    val bankAccountNumber: String = "7046627557",
    val bankName: String = "OPay",
    val paymentWhatsappNumber: String = "+234 704 662 7557",
    val language: String = "English / Hausa / Arabic",
    val hijriCalendarEnabled: Boolean = true,
    val requireTwoStepApprovalForCorrections: Boolean = true,
    val arabicName: String = "دار الحكم",
    val timeZoneId: String = "Africa/Lagos",
    val fajrStartTimeLabel: String = "After Fajr (Configurable)",
    val thuFriMorningEndTime: String = "Pending Admin Confirmation",
    val eidAlFitrDays: Int = 3,
    val eidAlAdhaDays: Int = 3,
    val registrationNumberFormat: String = ""
)

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val address: String,
    val phone: String,
    val managerName: String,
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val salt: String,
    val role: String,
    val branchId: Long = 1L,
    val linkedStudentCodesCsv: String = "",
    val optionalExternalId: String = "",
    val canViewReports: Boolean = false,
    val canEditRecords: Boolean = false,
    val canApproveRecords: Boolean = false,
    val canDeleteRecords: Boolean = false,
    val isActive: Boolean = true,
    val isOwnerApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val schoolIdNo: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val homeAddress: String = "",
    val classOrDepartment: String = "",
    val connectedGoogleEmail: String = "",
    val connectedFacebookId: String = "",
    val delegatedPermissionsCsv: String = "",
    val boundDeviceId: String = "",
    val fatherName: String = "",
    val ownerEncryptedPassword: String = ""
) {
    fun isSingleOwnerAccount(): Boolean =
        role == UserRole.SUPER_ADMIN.name &&
            email.trim().equals("darulhikmati01@gmail.com", ignoreCase = true)

    fun delegatedPermissions(): Set<DelegatedPermission> =
        if (isSingleOwnerAccount()) DelegatedPermission.entries.toSet()
        else DelegatedPermission.parseCsv(delegatedPermissionsCsv)

    /**
     * Strict Owner-first authorization:
     * Only the single Owner OR a user explicitly delegated that exact permission by the Owner
     * can perform edit/management/settings/delete operations.
     */
    fun hasPermission(permission: DelegatedPermission): Boolean =
        isSingleOwnerAccount() || permission in delegatedPermissions()
}

@Entity(tableName = "quran_levels")
data class QuranLevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderIndex: Int,
    val name: String,
    val arabicTitle: String,
    val targetJuzLabel: String,
    val description: String,
    val objectives: String,
    val milestoneValue: Int = 0,
    val milestoneUnit: String = "",
    val isUnitConfirmed: Boolean = true
) {
    fun formattedMilestoneLabel(): String {
        if (milestoneValue <= 0) return targetJuzLabel
        return if (isUnitConfirmed && milestoneUnit.isNotBlank()) {
            if (milestoneUnit.equals("Arabic Letters", ignoreCase = true)) {
                "Arabic Letters"
            } else {
                "Up to $milestoneValue $milestoneUnit"
            }
        } else {
            "Milestone: $milestoneValue (Unit Pending Confirmation)"
        }
    }
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentCode: String,
    val fullName: String,
    val dateOfBirth: String,
    val gender: String,
    val photoUri: String = "",
    val homeAddress: String,
    val parentName: String,
    val parentPhone: String,
    val parentEmail: String,
    val emergencyContact: String,
    val previousExperience: String,
    val learningLevelId: Long,
    val learningLevelName: String,
    val classId: Long = 0L,
    val className: String = "Unassigned",
    val branchId: Long = 1L,
    val branchName: String = "Main Campus",
    val admissionYear: Int,
    val admissionDate: String,
    val status: String = StudentStatus.ACTIVE.name,
    val arrearsBalanceNgn: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val registrationNumber: String = "",
    // Enrollment Setup (Items 1-5)
    val accountRole: String = UserRole.STUDENT.name,
    val quickPreset: String = "STANDARD_STUDENT",
    // Student Personal Details (Section 6)
    val firstName: String = "",
    val middleName: String = "",
    val surname: String = "",
    val ageYears: Int = 0,
    val houseNo: String = "",
    val lastSchoolAttended: String = "",
    val studentPhone: String = "",
    val studentEmail: String = "",
    // Medical Information (Section 7 - Yes/No + conditional details)
    val hasMedicalCondition: Boolean = false,
    val medicalConditionDetails: String = "",
    val needsMedicationAtSchool: Boolean = false,
    val medicationDetails: String = "",
    val hasOtherMedicalIssues: Boolean = false,
    val otherMedicalIssuesDetails: String = "",
    // Guardian Contact Details (Section 8)
    val guardianGender: String = "",
    val guardianRelationship: String = "",
    val guardianAddress: String = "",
    val guardianHouseNo: String = "",
    // Qur'an Learning Stage (Section 9)
    val quranStage: String = "",
    val canReadArabic: Boolean? = null,
    val quranStageStatus: String = "",
    val monthlyTargetJuz: String = "",
    // Previous School & Qur'an Background (Optional - PDF 2-5 p.1)
    val prevLevelCompleted: String = "",
    val prevQuranLevelStatus: String = "",
    val prevQuranTeachers: String = "",
    val reasonForLeavingPrevSchool: String = "",
    val additionalNotes: String = "",
    // Declaration & Agreement (Section 6 of PDF Form)
    val uniformRulesAgreed: Boolean = false,
    val uniformSignature: String = "",
    val uniformSignedDate: String = "",
    val declarationAgreed: Boolean = false,
    val declarationStudentFullName: String = "",
    val declarationParentFullName: String = "",
    val declarationSignature: String = "",
    val declarationSignedDate: String = "",
    val awaitingOwnerCredentials: Boolean = false
)

@Entity(tableName = "admission_applications")
data class AdmissionApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val dateOfBirth: String,
    val gender: String,
    val photoUri: String = "",
    val homeAddress: String,
    val parentName: String,
    val parentPhone: String,
    val parentEmail: String,
    val emergencyContact: String,
    val previousExperience: String,
    val requestedLevelId: Long,
    val requestedLevelName: String,
    val branchId: Long = 1L,
    val appliedDate: String,
    val status: String = AdmissionStatus.PENDING.name,
    val reviewedBy: String = "",
    val reviewNotes: String = "",
    val assignedStudentCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "student_movements")
data class StudentMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val movementType: String,
    val fromValue: String,
    val toValue: String,
    val effectiveDate: String,
    val notes: String,
    val authorizedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val email: String,
    val photoUri: String = "",
    val qualifications: String,
    val branchId: Long = 1L,
    val assignedClassesSummary: String = "",
    val assignedSubjectsSummary: String = "",
    val assignedLevelsSummary: String = "",
    val employmentStatus: String = EmploymentStatus.ACTIVE.name,
    val joinedDate: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "staff_members")
data class StaffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val jobTitle: String,
    val department: String,
    val phone: String,
    val email: String,
    val responsibilities: String,
    val assignedPermissions: String,
    val employmentStatus: String = EmploymentStatus.ACTIVE.name,
    val branchId: Long = 1L,
    val joinedDate: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_classes")
data class SchoolClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val levelId: Long,
    val levelName: String,
    val branchId: Long = 1L,
    val teacherId: Long = 0L,
    val teacherName: String = "Unassigned",
    val academicSession: String,
    val capacity: Int = 30
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val category: String,
    val classId: Long = 0L,
    val className: String = "All Classes",
    val teacherId: Long = 0L,
    val teacherName: String = "Unassigned",
    val maxScore: Int = 100
)

@Entity(tableName = "timetable_slots")
data class TimetableSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayGroup: String,
    val daysLabel: String,
    val startTime: String,
    val endTime: String,
    val sessionTitle: String,
    val levelName: String,
    val teacherName: String,
    val isMorningAttendanceOnly: Boolean = false
)

@Entity(tableName = "quran_reading_logs")
data class QuranReadingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val surahName: String,
    val ayahRange: String,
    val pageNumber: Int,
    val juzNumber: Int,
    val readingDate: String,
    val quality: String,
    val teacherComments: String,
    val recordedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hifz_records")
data class HifzRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val surahName: String,
    val ayahRange: String,
    val juzNumber: Int,
    val memorizationDate: String,
    val teacherAssessment: String,
    val revisionStatus: String,
    val recordedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "murajaah_logs")
data class MurajaahLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val assignedPortion: String,
    val completedPortion: String,
    val revisionDate: String,
    val mistakesCount: Int,
    val performance: String,
    val teacherFeedback: String,
    val recordedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "khatmul_records")
data class KhatmulRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val completionDate: String,
    val supervisingTeacher: String,
    val verificationStatus: String,
    val certificateNumber: String,
    val graduationNotes: String,
    val verifiedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val classId: Long,
    val className: String,
    val dateLabel: String,
    val status: String,
    val remarks: String = "",
    val markedBy: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sessionSlot: String = "MORNING",
    val correctionReason: String = ""
)

@Entity(tableName = "fee_payments")
data class FeePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val feeType: String,
    val feePeriodKey: String,
    val amountNgn: Int,
    val academicYear: String,
    val paymentDateLabel: String,
    val receivingOfficer: String,
    val branchId: Long = 1L,
    val isCorrected: Boolean = false,
    val correctionSummary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val idempotencyKey: String = "",
    val adjustedAmountNgn: Int = -1
) {
    /** Returns the net effective amount (immutable original amountNgn unless linked adjustment exists). */
    fun effectiveAmountNgn(): Int = if (adjustedAmountNgn >= 0) adjustedAmountNgn else amountNgn
}

@Entity(tableName = "fee_corrections")
data class FeeCorrectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentId: Long,
    val receiptNumber: String,
    val studentCode: String,
    val originalAmountNgn: Int,
    val correctedAmountNgn: Int,
    val reason: String,
    val authorizedBy: String,
    val createdAt: Long = System.currentTimeMillis(),
    val adjustmentType: String = "ADJUSTMENT",
    val requestedBy: String = ""
)

@Entity(tableName = "examinations")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val academicSession: String,
    val examDateLabel: String,
    val classId: Long,
    val className: String,
    val subjectId: Long,
    val subjectName: String,
    val assignedTeacher: String,
    val maxScore: Int = 100,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "grade_scales")
data class GradeScaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gradeLetter: String,
    val minScore: Int,
    val maxScore: Int,
    val remark: String
)

@Entity(tableName = "exam_results")
data class ExamResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val examTitle: String,
    val academicSession: String,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val className: String,
    val subjectName: String,
    val score: Int,
    val maxScore: Int,
    val gradeLetter: String,
    val remark: String,
    val teacherComment: String,
    val adminRemark: String = "",
    val approvalStatus: String = ApprovalStatus.DRAFT.name,
    val enteredBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val certificateNumber: String,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val title: String,
    val achievement: String,
    val completionDate: String,
    val signedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val imageUri: String = "",
    val publishedBy: String,
    val publishedDateLabel: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val category: String,
    val targetRole: String = "ALL",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_messages")
data class SchoolMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val senderRole: String,
    val recipientRole: String,
    val subject: String,
    val body: String,
    val studentCodeRef: String = "",
    val timestampLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gallery_items")
data class GalleryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val caption: String,
    val category: String,
    val drawableKey: String = "",
    val customImageUri: String = "",
    val eventDateLabel: String,
    val uploadedBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val eventType: String,
    val dateLabel: String,
    val hijriNote: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val category: String,
    val actorName: String,
    val actorRole: String,
    val targetRef: String,
    val details: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cloudDocId: String = "",
    val authorUid: String = "",
    val authorName: String,
    val authorRole: String,
    val classTag: String = "All Classes",
    val postType: String = PostType.POST.name,
    val title: String,
    val caption: String,
    val mediaUri: String = "",
    val mediaType: String = "TEXT", // TEXT, IMAGE, VIDEO
    val eventDateLabel: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val feedbackState: String = "", // "", "INTERESTED", "NOT_INTERESTED"
    val isLikedByMe: Boolean = false,
    val createdDateLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "post_comments")
data class PostCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val authorUid: String = "",
    val authorName: String,
    val authorRole: String,
    val body: String,
    val timestampLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_follows")
data class UserFollowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val followerUid: String,
    val targetId: String,
    val targetName: String,
    val targetRole: String,
    val targetType: String = "USER", // USER or CLASS
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "event_rsvps")
data class EventRsvpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long,
    val userUid: String,
    val userName: String,
    val status: String = "GOING", // GOING or INTERESTED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "class_lessons")
data class ClassLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val className: String,
    val levelName: String,
    val weekLabel: String = "Week 1",
    val title: String,
    val topicSummary: String,
    val mediaUri: String = "",
    val teacherName: String,
    val dueDateLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_submissions")
data class StudySubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cloudDocId: String = "",
    val studentOwnerUid: String = "",
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val classId: Long,
    val className: String,
    val studyCategory: String = StudyCategory.QURAN_READING.name,
    val surahOrTopic: String,
    val studentNotes: String,
    val mediaUri: String = "",
    val mediaType: String = "TEXT", // TEXT, IMAGE, VIDEO
    val status: String = SubmissionStatus.SUBMITTED.name,
    val gradeScore: Int = 0,
    val teacherFeedback: String = "",
    val reviewedBy: String = "",
    val submittedDateLabel: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_documents")
data class SchoolDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = DocumentCategory.HANDBOOK.name,
    val summary: String,
    val contentBody: String,
    val arabicExcerpt: String = "",
    val shadeTheme: String = ReaderShade.PARCHMENT.name,
    val authorName: String = "DARUL HIKAM01 Owner",
    val publishedDateLabel: String = "Official",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Approved low-risk offline sync queue (attendance & Qur'an learning logs ONLY).
 * Financial payments/receipts are strictly prohibited from offline queueing.
 */
@Entity(tableName = "offline_sync_queue")
data class OfflineSyncOperationEntity(
    @PrimaryKey val operationId: String,
    val entityType: String, // ATTENDANCE, QURAN_READING, HIFZ, MURAJAAH
    val tableName: String,
    val summaryLabel: String,
    val payloadJson: String,
    val status: String = "PENDING", // PENDING, SYNCED, CONFLICT, FAILED
    val serverConflictNote: String = "",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long = 0L
)

/**
 * Monthly / Annual student fee invoices (₦1,000 Monthly, ₦1,000 Annual).
 * Khatmul invoices cannot be generated unless khatmulFeePolicyApproved == true.
 */
@Entity(tableName = "fee_invoices")
data class FeeInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val branchId: Long = 1L,
    val feeType: String,
    val feePeriodKey: String,
    val amountDueNgn: Int,
    val amountPaidNgn: Int = 0,
    val status: String = InvoiceStatus.UNPAID.name,
    val dueDateLabel: String,
    val issuedBy: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun balanceNgn(): Int = (amountDueNgn - amountPaidNgn).coerceAtLeast(0)
}

/**
 * Administrator-managed device and active session approvals for DARUL HIKAM01 staff & members.
 */
@Entity(tableName = "approved_devices")
data class ApprovedDeviceEntity(
    @PrimaryKey val deviceId: String,
    val deviceName: String,
    val assignedUserId: String,
    val assignedUserName: String,
    val assignedRole: String,
    val isApproved: Boolean = false,
    val isRevoked: Boolean = false,
    val approvedBy: String = "",
    val lastSeenLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 2-digit matching code challenge sent to the Owner's primary trusted device
 * when a 2nd–5th device attempts to sign into the single Owner account.
 */
@Entity(tableName = "login_challenges")
data class LoginChallengeEntity(
    @PrimaryKey val challengeId: String,
    val requestingDeviceId: String,
    val requestingDeviceName: String,
    val requestingOsVersion: String,
    val locationLabel: String = "",
    val expectedCode: String,
    val candidateCodesCsv: String,
    val status: String = "PENDING", // PENDING, APPROVED, DENIED
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long = 0L
)

/**
 * Private metadata captured when a user verifies with Google Email on a device.
 * Visible exclusively to the single School Owner (DH-S01).
 */
@Entity(tableName = "email_signin_captures")
data class EmailSignInCaptureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val displayName: String,
    val photoUrl: String = "",
    val linkedSchoolIdNo: String = "",
    val deviceId: String,
    val deviceModel: String,
    val osVersion: String,
    val locationLabel: String = "",
    val timeZoneId: String = "Africa/Lagos",
    val capturedDateLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_collections")
data class SavedCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val ownerName: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_collection_items")
data class SavedCollectionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collectionId: Long,
    val postId: Long = 0L,
    val itemType: String = "POST", // POST, REEL, VIDEO, EVENT, ASSIGNMENT, ANNOUNCEMENT
    val title: String,
    val refKey: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_sessions")
data class AssistantSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val ownerName: String,
    val ownerRole: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_messages")
data class AssistantMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val isUser: Boolean,
    val text: String,
    val attachmentName: String = "",
    val attachmentType: String = "",
    val attachmentUri: String = "",
    val suggestedRoute: String = "",
    val suggestedRouteLabel: String = "",
    val feedbackState: String = "", // "", "LIKED", "DISLIKED"
    val generatedImageUri: String = "",
    val sourcePrompt: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_library_items")
data class AssistantLibraryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val ownerName: String,
    val title: String,
    val fileUri: String,
    val fileName: String,
    val mimeType: String = "",
    val itemType: String = "DOCUMENT", // DOCUMENT, VIDEO, IMAGE
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
