package com.example.data.model

enum class UserRole(
    val label: String,
    val hierarchyRank: Int,
    val idPrefix: String = "DH-U"
) {
    SUPER_ADMIN("Owner", 7, "DH-S"),
    DIRECTOR("Director", 6, "DH-D"),
    ADMIN("Administrator", 5, "DH-A"),
    MANAGER("Manager", 4, "DH-M"),
    ACADEMIC_MANAGER("Academic Manager", 4, "DH-AM"),
    ACCOUNTANT("Accountant", 4, "DH-AC"),
    REGISTRAR("Registrar", 4, "DH-R"),
    TEACHER("Teacher", 3, "DH-T"),
    PARENT("Parent", 2, "DH-P"),
    GUARDIAN("Guardian", 2, "DH-G"),
    STUDENT("Student", 1, "DH-S");

    fun isOwner(): Boolean = this == SUPER_ADMIN
    fun isSeniorLeadership(): Boolean = this == SUPER_ADMIN || this == DIRECTOR
    fun canManageSettings(): Boolean = this == SUPER_ADMIN
    fun canManageBranches(): Boolean = this == SUPER_ADMIN || this == DIRECTOR
    fun canManageUsers(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ADMIN
    fun canManageAdmissions(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ADMIN || this == REGISTRAR
    fun canRecordLearning(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ADMIN || this == ACADEMIC_MANAGER || this == TEACHER
    fun canMarkAttendance(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ADMIN || this == ACADEMIC_MANAGER || this == TEACHER
    fun canReviewStudy(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ACADEMIC_MANAGER || this == TEACHER
    fun canCollectFees(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == MANAGER || this == ACCOUNTANT
    fun canCorrectPayments(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == MANAGER || this == ACCOUNTANT
    fun canApproveResults(): Boolean = this == SUPER_ADMIN || this == DIRECTOR || this == ACADEMIC_MANAGER
    fun isReadOnlyAppUser(): Boolean = this == STUDENT || this == PARENT || this == GUARDIAN

    /**
     * Distinct recommended permission presets reflecting the separation between
     * Owner (sole absolute), Director (near-Owner supervision), Administrator (records & timetable),
     * Manager (operations & finance), and Teacher (classroom & Qur'an learning).
     */
    fun defaultRecommendedPermissions(): Set<DelegatedPermission> = when (this) {
        SUPER_ADMIN -> DelegatedPermission.entries.toSet()
        DIRECTOR -> setOf(
            DelegatedPermission.MANAGE_STUDENTS,
            DelegatedPermission.MANAGE_STAFF,
            DelegatedPermission.MANAGE_CLASSES,
            DelegatedPermission.MANAGE_QURAN_LOGS,
            DelegatedPermission.MANAGE_ATTENDANCE,
            DelegatedPermission.MANAGE_FEES,
            DelegatedPermission.MANAGE_EXAMS,
            DelegatedPermission.MANAGE_COMMS,
            DelegatedPermission.MANAGE_DOCUMENTS,
            DelegatedPermission.REVIEW_STUDY,
            DelegatedPermission.EDIT_PROFILES,
            DelegatedPermission.VIEW_REPORTS
        )
        ADMIN -> setOf(
            DelegatedPermission.MANAGE_STUDENTS,
            DelegatedPermission.MANAGE_CLASSES,
            DelegatedPermission.MANAGE_ATTENDANCE,
            DelegatedPermission.MANAGE_COMMS,
            DelegatedPermission.MANAGE_DOCUMENTS,
            DelegatedPermission.VIEW_REPORTS
        )
        MANAGER -> setOf(
            DelegatedPermission.MANAGE_FEES,
            DelegatedPermission.MANAGE_STAFF,
            DelegatedPermission.MANAGE_COMMS,
            DelegatedPermission.VIEW_REPORTS
        )
        ACADEMIC_MANAGER -> setOf(
            DelegatedPermission.MANAGE_CLASSES,
            DelegatedPermission.MANAGE_QURAN_LOGS,
            DelegatedPermission.MANAGE_EXAMS,
            DelegatedPermission.REVIEW_STUDY,
            DelegatedPermission.VIEW_REPORTS
        )
        ACCOUNTANT -> setOf(DelegatedPermission.MANAGE_FEES, DelegatedPermission.VIEW_REPORTS)
        REGISTRAR -> setOf(DelegatedPermission.MANAGE_STUDENTS, DelegatedPermission.VIEW_REPORTS)
        TEACHER -> setOf(
            DelegatedPermission.MANAGE_STUDENTS,
            DelegatedPermission.MANAGE_ATTENDANCE,
            DelegatedPermission.MANAGE_QURAN_LOGS,
            DelegatedPermission.REVIEW_STUDY,
            DelegatedPermission.MANAGE_CLASSES
        )
        PARENT, GUARDIAN, STUDENT -> emptySet()
    }
}

enum class PostType(val label: String) {
    POST("Post"),
    REEL("Reel"),
    VIDEO("Video"),
    EVENT_HIGHLIGHT("Event Highlight"),
    LIVE_CLASS("Live Class")
}

enum class StudyCategory(val label: String) {
    QURAN_READING("Qur'an Reading"),
    HIFZ("Hifz Memorization"),
    MURAJAAH("Muraja'ah Revision"),
    ASSIGNMENT("Class Assignment")
}

enum class SubmissionStatus(val label: String) {
    SUBMITTED("Awaiting Teacher Review"),
    NEEDS_IMPROVEMENT("Needs Improvement"),
    VERIFIED("Verified & Improved"),
    EXCELLENT("Excellent (Mumtaz)")
}

enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female")
}

enum class StudentStatus(val label: String) {
    ACTIVE("Active"),
    GRADUATED("Graduated"),
    TRANSFERRED("Transferred"),
    WITHDRAWN("Withdrawn"),
    SUSPENDED("Suspended")
}

enum class InvoiceStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    VOIDED("Voided")
}

enum class AdmissionStatus(val label: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    EXCUSED("Excused", "E")
}

enum class FeeType(
    val label: String,
    val hausaLabel: String,
    val frequencyLabel: String
) {
    ADMISSION("Admission / Entry Fee", "Na shiga makaranta", "One-time entry"),
    MONTHLY("Monthly School Fee", "Na kowani wata", "Every month"),
    WALIMA_SAUKA("Walima / Sauka Fee", "Lokacin walima na sauƙa", "Twice a year (2×)"),
    ANNUAL("Annual End-of-Year Fee", "Cika shekara", "Once every year"),
    KHATMUL("Graduation / Khatmul Fee", "Kammala karatu", "Upon completion"),
    ARREARS("Arrears Settlement", "Biyan bashi", "Outstanding balance")
}

enum class AssessmentQuality(val label: String) {
    EXCELLENT("Excellent (Mumtaz)"),
    VERY_GOOD("Very Good (Jayyid Jiddan)"),
    GOOD("Good (Jayyid)"),
    NEEDS_REVISION("Needs Revision")
}

enum class ApprovalStatus(val label: String) {
    DRAFT("Pending Approval"),
    APPROVED("Approved")
}

enum class EmploymentStatus(val label: String) {
    ACTIVE("Active"),
    ON_LEAVE("On Leave"),
    INACTIVE("Inactive")
}

enum class MovementType(val label: String) {
    LEVEL_PROMOTION("Level Promotion"),
    BRANCH_TRANSFER("Branch Transfer")
}

/**
 * Granular permissions exclusively granted or revoked by the single School Owner.
 * Without explicit Owner delegation, non-Owner users cannot edit profiles, change settings,
 * or delete records — they can only read, study, submit assignments, and post in Community.
 */
enum class DelegatedPermission(val label: String, val hausaLabel: String) {
    MANAGE_SETTINGS("App Settings & School Config", "Saitunan App da Makaranta"),
    MANAGE_USERS("Register & Manage Users", "Rijista da Sarrafa Masu Amfani"),
    MANAGE_STUDENTS("Students & Admissions", "Rijista da Bayanan Ɗalibai"),
    MANAGE_STAFF("Teachers & Staff Records", "Bayanan Malamai da Ma'aikata"),
    MANAGE_CLASSES("Classes, Subjects & Timetable", "Ajujuwa, Darussa da Jadawali"),
    MANAGE_QURAN_LOGS("Qur'an Reading, Hifz & Khatmul", "Rikodin Karatu, Hadda da Sauka"),
    MANAGE_ATTENDANCE("Daily Attendance", "Rijistar Halarta"),
    MANAGE_FEES("Collect & Correct School Fees", "Karɓar Kuɗin Makaranta da Gyara"),
    MANAGE_EXAMS("Exams, Grades & Certificates", "Jarabawa, Maki da Takardun Shaida"),
    MANAGE_COMMS("Announcements, Gallery & Events", "Sanarwa, Hotuna da Kalanda"),
    MANAGE_DOCUMENTS("Manage Library Documents", "Ƙara ko Goge Takardu"),
    MANAGE_BRANCHES("Manage School Branches", "Sarrafa Rassan Makaranta"),
    REVIEW_STUDY("Review & Grade Student Study", "Inganta Karatun Ɗalibai"),
    EDIT_PROFILES("Edit Profiles & Names", "Gyara Sunaye da Bayanan Mutane"),
    DELETE_RECORDS("Delete Records", "Goge Bayanai"),
    VIEW_REPORTS("View Reports & Analytics", "Duba Rahotanni da Ƙididdiga");

    companion object {
        fun parseCsv(csv: String): Set<DelegatedPermission> {
            if (csv.isBlank()) return emptySet()
            return csv.split(",")
                .map { it.trim() }
                .mapNotNull { key -> entries.firstOrNull { it.name == key } }
                .toSet()
        }

        fun toCsv(permissions: Collection<DelegatedPermission>): String =
            permissions.distinct().joinToString(",") { it.name }
    }
}

enum class MushafRiwayah(val label: String, val arabicLabel: String, val subtitle: String) {
    HAFS(
        label = "Mushaf Hafs (Tajweed)",
        arabicLabel = "مُصْحَفُ حَفْصٍ عَنْ عَاصِمٍ بِالتَّجْوِيد",
        subtitle = "Riwayah Hafs 'an 'Asim • Tajweed Color-Coded"
    ),
    WARSH(
        label = "Mushaf Warsh (Tajweed)",
        arabicLabel = "مُصْحَفُ وَرْشٍ عَنْ نَافِعٍ بِالتَّجْوِيد",
        subtitle = "Riwayah Warsh 'an Nafi' • Maghribi / West African Recitation"
    )
}

enum class ReaderShade(val label: String) {
    PARCHMENT("Parchment Cream"),
    SEPIA("Warm Sepia"),
    SOFT_MINT("Soft Emerald"),
    EMERALD_NIGHT("Night Shade")
}

enum class DocumentCategory(val label: String) {
    FEE_NOTICE("Fees Notice"),
    TAJWEED_GUIDE("Tajweed Guide"),
    SYLLABUS("Syllabus"),
    HANDBOOK("Handbook"),
    CIRCULAR("Circular"),
    ISLAMIC_TEXT("Islamic Text")
}
