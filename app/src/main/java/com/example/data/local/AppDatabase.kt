package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        SchoolConfigEntity::class,
        BranchEntity::class,
        UserAccountEntity::class,
        QuranLevelEntity::class,
        StudentEntity::class,
        AdmissionApplicationEntity::class,
        StudentMovementEntity::class,
        TeacherEntity::class,
        StaffEntity::class,
        SchoolClassEntity::class,
        SubjectEntity::class,
        TimetableSlotEntity::class,
        QuranReadingLogEntity::class,
        HifzRecordEntity::class,
        MurajaahLogEntity::class,
        KhatmulRecordEntity::class,
        AttendanceRecordEntity::class,
        FeePaymentEntity::class,
        FeeCorrectionEntity::class,
        ExamEntity::class,
        GradeScaleEntity::class,
        ExamResultEntity::class,
        CertificateEntity::class,
        AnnouncementEntity::class,
        NotificationEntity::class,
        SchoolMessageEntity::class,
        GalleryItemEntity::class,
        CalendarEventEntity::class,
        AuditLogEntity::class,
        CommunityPostEntity::class,
        PostCommentEntity::class,
        UserFollowEntity::class,
        EventRsvpEntity::class,
        ClassLessonEntity::class,
        StudySubmissionEntity::class,
        SchoolDocumentEntity::class,
        OfflineSyncOperationEntity::class,
        FeeInvoiceEntity::class,
        ApprovedDeviceEntity::class,
        LoginChallengeEntity::class,
        EmailSignInCaptureEntity::class,
        SavedCollectionEntity::class,
        SavedCollectionItemEntity::class,
        AssistantSessionEntity::class,
        AssistantMessageEntity::class,
        AssistantLibraryItemEntity::class
    ],
    version = 13,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE school_config ADD COLUMN admissionFeeNgn INTEGER NOT NULL DEFAULT 5000")
                db.execSQL("ALTER TABLE school_config ADD COLUMN walimaSaukaFeeNgn INTEGER NOT NULL DEFAULT 1000")
                db.execSQL("ALTER TABLE school_config ADD COLUMN bankAccountName TEXT NOT NULL DEFAULT 'Ibrahim Abubakar'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN bankAccountNumber TEXT NOT NULL DEFAULT '7046627557'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN bankName TEXT NOT NULL DEFAULT 'OPay'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN paymentWhatsappNumber TEXT NOT NULL DEFAULT '+234 704 662 7557'")
                db.execSQL("UPDATE school_config SET khatmulFeeNgn = 50000, khatmulFeePolicyApproved = 1 WHERE khatmulFeeNgn = 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS community_posts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        cloudDocId TEXT NOT NULL DEFAULT '',
                        authorUid TEXT NOT NULL DEFAULT '',
                        authorName TEXT NOT NULL,
                        authorRole TEXT NOT NULL,
                        classTag TEXT NOT NULL DEFAULT 'All Classes',
                        postType TEXT NOT NULL DEFAULT 'POST',
                        title TEXT NOT NULL,
                        caption TEXT NOT NULL,
                        mediaUri TEXT NOT NULL DEFAULT '',
                        mediaType TEXT NOT NULL DEFAULT 'TEXT',
                        eventDateLabel TEXT NOT NULL DEFAULT '',
                        likesCount INTEGER NOT NULL DEFAULT 0,
                        commentsCount INTEGER NOT NULL DEFAULT 0,
                        isLikedByMe INTEGER NOT NULL DEFAULT 0,
                        createdDateLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS post_comments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        postId INTEGER NOT NULL,
                        authorUid TEXT NOT NULL DEFAULT '',
                        authorName TEXT NOT NULL,
                        authorRole TEXT NOT NULL,
                        body TEXT NOT NULL,
                        timestampLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_follows (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        followerUid TEXT NOT NULL,
                        targetId TEXT NOT NULL,
                        targetName TEXT NOT NULL,
                        targetRole TEXT NOT NULL,
                        targetType TEXT NOT NULL DEFAULT 'USER',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_rsvps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        eventId INTEGER NOT NULL,
                        userUid TEXT NOT NULL,
                        userName TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'GOING',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS class_lessons (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        classId INTEGER NOT NULL,
                        className TEXT NOT NULL,
                        levelName TEXT NOT NULL,
                        weekLabel TEXT NOT NULL DEFAULT 'Week 1',
                        title TEXT NOT NULL,
                        topicSummary TEXT NOT NULL,
                        mediaUri TEXT NOT NULL DEFAULT '',
                        teacherName TEXT NOT NULL,
                        dueDateLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_submissions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        cloudDocId TEXT NOT NULL DEFAULT '',
                        studentOwnerUid TEXT NOT NULL DEFAULT '',
                        studentId INTEGER NOT NULL,
                        studentCode TEXT NOT NULL,
                        studentName TEXT NOT NULL,
                        classId INTEGER NOT NULL,
                        className TEXT NOT NULL,
                        studyCategory TEXT NOT NULL DEFAULT 'QURAN_READING',
                        surahOrTopic TEXT NOT NULL,
                        studentNotes TEXT NOT NULL,
                        mediaUri TEXT NOT NULL DEFAULT '',
                        mediaType TEXT NOT NULL DEFAULT 'TEXT',
                        status TEXT NOT NULL DEFAULT 'SUBMITTED',
                        gradeScore INTEGER NOT NULL DEFAULT 0,
                        teacherFeedback TEXT NOT NULL DEFAULT '',
                        reviewedBy TEXT NOT NULL DEFAULT '',
                        submittedDateLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN optionalExternalId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN isOwnerApproved INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE user_accounts SET role = 'ADMIN', canDeleteRecords = 0 WHERE role = 'SUPER_ADMIN' AND LOWER(email) != 'darulhikmati01@gmail.com'")
                db.execSQL("UPDATE user_accounts SET isOwnerApproved = 1 WHERE LOWER(email) = 'darulhikmati01@gmail.com' AND role = 'SUPER_ADMIN'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM user_accounts WHERE LOWER(email) != 'darulhikmati01@gmail.com'")
                db.execSQL("DELETE FROM students")
                db.execSQL("DELETE FROM admission_applications")
                db.execSQL("DELETE FROM student_movements")
                db.execSQL("DELETE FROM teachers")
                db.execSQL("DELETE FROM staff_members")
                db.execSQL("DELETE FROM fee_payments")
                db.execSQL("DELETE FROM fee_corrections")
                db.execSQL("DELETE FROM attendance_records")
                db.execSQL("DELETE FROM quran_reading_logs")
                db.execSQL("DELETE FROM hifz_records")
                db.execSQL("DELETE FROM murajaah_logs")
                db.execSQL("DELETE FROM khatmul_records")
                db.execSQL("DELETE FROM exam_results")
                db.execSQL("DELETE FROM certificates")
                db.execSQL("DELETE FROM school_messages")
                db.execSQL("DELETE FROM notifications")
                db.execSQL("DELETE FROM audit_logs")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN schoolIdNo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN gender TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN dateOfBirth TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN homeAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN classOrDepartment TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN connectedGoogleEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN connectedFacebookId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN delegatedPermissionsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE user_accounts SET schoolIdNo = 'OWNER-01', connectedGoogleEmail = email WHERE LOWER(email) = 'darulhikmati01@gmail.com'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS school_documents (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'HANDBOOK',
                        summary TEXT NOT NULL,
                        contentBody TEXT NOT NULL,
                        arabicExcerpt TEXT NOT NULL DEFAULT '',
                        shadeTheme TEXT NOT NULL DEFAULT 'PARCHMENT',
                        authorName TEXT NOT NULL DEFAULT 'DARUL HIKAM01 Owner',
                        publishedDateLabel TEXT NOT NULL DEFAULT 'Official',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE school_config ADD COLUMN arabicName TEXT NOT NULL DEFAULT 'دار الحكم'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN timeZoneId TEXT NOT NULL DEFAULT 'Africa/Lagos'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN fajrStartTimeLabel TEXT NOT NULL DEFAULT 'After Fajr (Configurable)'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN thuFriMorningEndTime TEXT NOT NULL DEFAULT 'Pending Admin Confirmation'")
                db.execSQL("ALTER TABLE school_config ADD COLUMN eidAlFitrDays INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE school_config ADD COLUMN eidAlAdhaDays INTEGER NOT NULL DEFAULT 3")
                db.execSQL("UPDATE school_config SET address = 'Damare, Yola South, Adamawa State, Nigeria' WHERE address LIKE '%Main Campus%'")
                db.execSQL("UPDATE school_config SET khatmulFeePolicyApproved = 0")

                db.execSQL("ALTER TABLE quran_levels ADD COLUMN milestoneValue INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE quran_levels ADD COLUMN milestoneUnit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE quran_levels ADD COLUMN isUnitConfirmed INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE quran_levels SET milestoneValue = 28, milestoneUnit = 'Arabic Letters', isUnitConfirmed = 1 WHERE orderIndex = 1")
                db.execSQL("UPDATE quran_levels SET milestoneValue = 2, milestoneUnit = 'Juz', isUnitConfirmed = 1 WHERE orderIndex = 2")
                db.execSQL("UPDATE quran_levels SET milestoneValue = 10, milestoneUnit = 'Juz', isUnitConfirmed = 1 WHERE orderIndex = 3")
                db.execSQL("UPDATE quran_levels SET milestoneValue = 20, milestoneUnit = 'Juz', isUnitConfirmed = 1 WHERE orderIndex = 4")
                db.execSQL(
                    "UPDATE quran_levels SET targetJuzLabel = 'Milestone: 40 (Unit Pending Confirmation)', milestoneValue = 40, milestoneUnit = 'Pending Confirmation', isUnitConfirmed = 0, description = 'School milestone value supplied as 40; unit pending Administrator confirmation (not labeled Juz 40).' WHERE orderIndex = 5"
                )
                db.execSQL(
                    "UPDATE quran_levels SET targetJuzLabel = 'Milestone: 60 (Unit Pending Confirmation)', milestoneValue = 60, milestoneUnit = 'Pending Confirmation', isUnitConfirmed = 0, description = 'School milestone value supplied as 60; unit pending Administrator confirmation (not labeled Juz 60).' WHERE orderIndex = 6"
                )

                db.execSQL("ALTER TABLE attendance_records ADD COLUMN sessionSlot TEXT NOT NULL DEFAULT 'MORNING'")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN correctionReason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE fee_payments ADD COLUMN idempotencyKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE fee_payments ADD COLUMN adjustedAmountNgn INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE fee_corrections ADD COLUMN adjustmentType TEXT NOT NULL DEFAULT 'ADJUSTMENT'")
                db.execSQL("ALTER TABLE fee_corrections ADD COLUMN requestedBy TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS offline_sync_queue (
                        operationId TEXT NOT NULL PRIMARY KEY,
                        entityType TEXT NOT NULL,
                        tableName TEXT NOT NULL,
                        summaryLabel TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        serverConflictNote TEXT NOT NULL DEFAULT '',
                        errorMessage TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        syncedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE school_config ADD COLUMN registrationNumberFormat TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN registrationNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS fee_invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        studentId INTEGER NOT NULL,
                        studentCode TEXT NOT NULL,
                        studentName TEXT NOT NULL,
                        branchId INTEGER NOT NULL DEFAULT 1,
                        feeType TEXT NOT NULL,
                        feePeriodKey TEXT NOT NULL,
                        amountDueNgn INTEGER NOT NULL,
                        amountPaidNgn INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'UNPAID',
                        dueDateLabel TEXT NOT NULL,
                        issuedBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS approved_devices (
                        deviceId TEXT NOT NULL PRIMARY KEY,
                        deviceName TEXT NOT NULL,
                        assignedUserId TEXT NOT NULL,
                        assignedUserName TEXT NOT NULL,
                        assignedRole TEXT NOT NULL,
                        isApproved INTEGER NOT NULL DEFAULT 0,
                        isRevoked INTEGER NOT NULL DEFAULT 0,
                        approvedBy TEXT NOT NULL DEFAULT '',
                        lastSeenLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN boundDeviceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN fatherName TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE school_config SET academicYear = '1444/06/06H=2022/11/06M'")
                db.execSQL("DELETE FROM approved_devices WHERE assignedRole = 'SUPER_ADMIN'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS login_challenges (
                        challengeId TEXT NOT NULL PRIMARY KEY,
                        requestingDeviceId TEXT NOT NULL,
                        requestingDeviceName TEXT NOT NULL,
                        requestingOsVersion TEXT NOT NULL,
                        locationLabel TEXT NOT NULL DEFAULT '',
                        expectedCode TEXT NOT NULL,
                        candidateCodesCsv TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        resolvedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS email_signin_captures (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        email TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        photoUrl TEXT NOT NULL DEFAULT '',
                        linkedSchoolIdNo TEXT NOT NULL DEFAULT '',
                        deviceId TEXT NOT NULL,
                        deviceModel TEXT NOT NULL,
                        osVersion TEXT NOT NULL,
                        locationLabel TEXT NOT NULL DEFAULT '',
                        timeZoneId TEXT NOT NULL DEFAULT 'Africa/Lagos',
                        capturedDateLabel TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val alters = listOf(
                    "ALTER TABLE students ADD COLUMN accountRole TEXT NOT NULL DEFAULT 'STUDENT'",
                    "ALTER TABLE students ADD COLUMN quickPreset TEXT NOT NULL DEFAULT 'STANDARD_STUDENT'",
                    "ALTER TABLE students ADD COLUMN firstName TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN middleName TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN surname TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN ageYears INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN houseNo TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN lastSchoolAttended TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN studentPhone TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN studentEmail TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN hasMedicalCondition INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN medicalConditionDetails TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN needsMedicationAtSchool INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN medicationDetails TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN hasOtherMedicalIssues INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN otherMedicalIssuesDetails TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN guardianGender TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN guardianRelationship TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN guardianAddress TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN guardianHouseNo TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN quranStage TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN canReadArabic INTEGER",
                    "ALTER TABLE students ADD COLUMN quranStageStatus TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN monthlyTargetJuz TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN prevLevelCompleted TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN prevQuranLevelStatus TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN prevQuranTeachers TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN reasonForLeavingPrevSchool TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN additionalNotes TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN uniformRulesAgreed INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN uniformSignature TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN uniformSignedDate TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN declarationAgreed INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE students ADD COLUMN declarationStudentFullName TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN declarationParentFullName TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN declarationSignature TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN declarationSignedDate TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE students ADD COLUMN awaitingOwnerCredentials INTEGER NOT NULL DEFAULT 0"
                )
                alters.forEach { sql -> db.execSQL(sql) }
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_accounts ADD COLUMN ownerEncryptedPassword TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE community_posts ADD COLUMN sharesCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE community_posts ADD COLUMN feedbackState TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_collections (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUserId TEXT NOT NULL,
                        ownerName TEXT NOT NULL,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_collection_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        collectionId INTEGER NOT NULL,
                        postId INTEGER NOT NULL DEFAULT 0,
                        itemType TEXT NOT NULL DEFAULT 'POST',
                        title TEXT NOT NULL,
                        refKey TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS assistant_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUserId TEXT NOT NULL,
                        ownerName TEXT NOT NULL,
                        ownerRole TEXT NOT NULL,
                        title TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS assistant_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        isUser INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        attachmentName TEXT NOT NULL DEFAULT '',
                        attachmentType TEXT NOT NULL DEFAULT '',
                        attachmentUri TEXT NOT NULL DEFAULT '',
                        suggestedRoute TEXT NOT NULL DEFAULT '',
                        suggestedRouteLabel TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS assistant_library_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUserId TEXT NOT NULL,
                        ownerName TEXT NOT NULL,
                        title TEXT NOT NULL,
                        fileUri TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL DEFAULT '',
                        itemType TEXT NOT NULL DEFAULT 'DOCUMENT',
                        notes TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assistant_messages ADD COLUMN feedbackState TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assistant_messages ADD COLUMN generatedImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assistant_messages ADD COLUMN sourcePrompt TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "darul_hikam01.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13
                    )
                    .build().also { db ->
                        INSTANCE = db
                    }
            }
        }

        /**
         * Seeds ONLY official structural configuration (school policy, 7 official learning levels
         * across Rawdah [3] & Darul Hikam [4], classrooms & starter lessons, official 2-5.pdf timetable,
         * grading scale, calendar, campus gallery art, and official welcome notice).
         * Never inserts fake students, fake payments, or hardcoded accounts.
         */
        suspend fun ensureOfficialDefaultsSeeded(dao: SchoolDao) {
            val ownerEmail = com.example.data.repository.SchoolRepository.OWNER_EMAIL
            val ownerId = com.example.data.repository.SchoolRepository.OWNER_ID
            val ownerSalt = com.example.data.repository.SchoolRepository.OWNER_FIXED_PASSWORD_SALT
            val ownerHash = com.example.data.repository.SchoolRepository.OWNER_FIXED_PASSWORD_HASH
            dao.demoteExtraOwners(ownerEmail)
            val existingOwner = dao.getUserByEmail(ownerEmail)
                ?: dao.getUserBySchoolIdNo(ownerId)
                ?: dao.getUserBySchoolIdNo(com.example.data.repository.SchoolRepository.LEGACY_OWNER_ID)
            if (existingOwner == null) {
                dao.insertUser(
                    UserAccountEntity(
                        fullName = "DH Owner (DARUL HIKAM01)",
                        email = ownerEmail,
                        phone = "+2347046627557",
                        passwordHash = ownerHash,
                        salt = ownerSalt,
                        role = UserRole.SUPER_ADMIN.name,
                        branchId = 1L,
                        optionalExternalId = ownerId,
                        schoolIdNo = ownerId,
                        classOrDepartment = "Director / Owner",
                        connectedGoogleEmail = ownerEmail,
                        delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries),
                        canViewReports = true,
                        canEditRecords = true,
                        canApproveRecords = true,
                        canDeleteRecords = true,
                        isActive = true,
                        isOwnerApproved = true
                    )
                )
            } else if (
                existingOwner.role != UserRole.SUPER_ADMIN.name ||
                !existingOwner.isOwnerApproved ||
                existingOwner.schoolIdNo != ownerId ||
                existingOwner.passwordHash != ownerHash ||
                existingOwner.salt != ownerSalt
            ) {
                dao.updateUser(
                    existingOwner.copy(
                        phone = existingOwner.phone.ifBlank { "+2347046627557" },
                        role = UserRole.SUPER_ADMIN.name,
                        optionalExternalId = ownerId,
                        schoolIdNo = ownerId,
                        passwordHash = ownerHash,
                        salt = ownerSalt,
                        connectedGoogleEmail = existingOwner.connectedGoogleEmail.ifBlank { ownerEmail },
                        delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries),
                        canViewReports = true,
                        canEditRecords = true,
                        canApproveRecords = true,
                        canDeleteRecords = true,
                        isActive = true,
                        isOwnerApproved = true
                    )
                )
            }
            // Seed official Director account (DH-D001) idempotently without overwriting future edits or real passwords
            val directorId = com.example.data.repository.SchoolRepository.DIRECTOR_ID
            val directorEmail = com.example.data.repository.SchoolRepository.DIRECTOR_EMAIL
            val existingDirector = dao.getUserBySchoolIdNo(directorId)
                ?: dao.getUserByConnectedGoogleEmail(directorEmail)
                ?: dao.getUserByEmail(directorEmail)
            val directorPermsCsv = DelegatedPermission.toCsv(UserRole.DIRECTOR.defaultRecommendedPermissions())
            if (existingDirector == null) {
                dao.insertUser(
                    UserAccountEntity(
                        fullName = com.example.data.repository.SchoolRepository.DIRECTOR_FULL_NAME,
                        email = directorEmail,
                        phone = "",
                        passwordHash = com.example.data.repository.SchoolRepository.DIRECTOR_INITIAL_PASSWORD_HASH,
                        salt = com.example.data.repository.SchoolRepository.DIRECTOR_INITIAL_PASSWORD_SALT,
                        role = UserRole.DIRECTOR.name,
                        branchId = 1L,
                        optionalExternalId = directorId,
                        schoolIdNo = directorId,
                        homeAddress = com.example.data.repository.SchoolRepository.DIRECTOR_HOME_ADDRESS,
                        classOrDepartment = "Director",
                        connectedGoogleEmail = directorEmail,
                        delegatedPermissionsCsv = directorPermsCsv,
                        canViewReports = true,
                        canEditRecords = true,
                        canApproveRecords = true,
                        canDeleteRecords = false,
                        isActive = true,
                        isOwnerApproved = true
                    )
                )
            } else if (
                !existingDirector.isSingleOwnerAccount() &&
                !com.example.data.repository.SchoolRepository.isRealPasswordHash(
                    existingDirector.passwordHash,
                    existingDirector.salt
                )
            ) {
                dao.updateUser(
                    existingDirector.copy(
                        fullName = com.example.data.repository.SchoolRepository.DIRECTOR_FULL_NAME,
                        email = directorEmail,
                        passwordHash = com.example.data.repository.SchoolRepository.DIRECTOR_INITIAL_PASSWORD_HASH,
                        salt = com.example.data.repository.SchoolRepository.DIRECTOR_INITIAL_PASSWORD_SALT,
                        role = UserRole.DIRECTOR.name,
                        optionalExternalId = directorId,
                        schoolIdNo = directorId,
                        homeAddress = existingDirector.homeAddress.ifBlank {
                            com.example.data.repository.SchoolRepository.DIRECTOR_HOME_ADDRESS
                        },
                        classOrDepartment = existingDirector.classOrDepartment.ifBlank { "Director" },
                        connectedGoogleEmail = existingDirector.connectedGoogleEmail.ifBlank { directorEmail },
                        delegatedPermissionsCsv = existingDirector.delegatedPermissionsCsv.ifBlank { directorPermsCsv },
                        canViewReports = true,
                        canEditRecords = true,
                        canApproveRecords = true,
                        isActive = true,
                        isOwnerApproved = true
                    )
                )
            }
            // Ensure the 5 Official Walima Khatmul Qur'an Certificates are recorded in the Khatmul archive
            OfficialWalimaCatalog.certificates.forEach { cert ->
                if (dao.countKhatmulByCertificateNumber(cert.certificateNumber) == 0) {
                    dao.insertKhatmulRecord(
                        KhatmulRecordEntity(
                            studentId = 0L,
                            studentCode = cert.certificateNumber.removePrefix("CN: "),
                            studentName = cert.studentName,
                            completionDate = cert.combinedDateLabel,
                            supervisingTeacher = cert.headTeacher,
                            verificationStatus = "OFFICIAL WALIMA VERIFIED",
                            certificateNumber = cert.certificateNumber,
                            graduationNotes = "Official DARUL HIKAM01 Walima Khatmul Qur'an Graduate (${cert.location}) • Director: ${cert.director}",
                            verifiedBy = cert.director
                        )
                    )
                }
            }
            if (dao.getSchoolConfigSync() == null) {
                dao.upsertSchoolConfig(SchoolConfigEntity())
            }
            if (dao.countBranches() == 0) {
                dao.insertBranch(
                    BranchEntity(
                        id = 1L,
                        code = "DH-MAIN",
                        name = "DARUL HIKAM01 Main Campus",
                        address = "Damare, Yola South, Adamawa State, Nigeria",
                        phone = "+234 704 662 7557",
                        managerName = "School Administration",
                        isPrimary = true
                    )
                )
            }
            val existingLevels = dao.getQuranLevelsSync()
            if (existingLevels.size < OfficialSchoolHierarchy.officialLevels.size) {
                val existingByOrder = existingLevels.associateBy { it.orderIndex }
                OfficialSchoolHierarchy.officialLevels.forEach { spec ->
                    val current = existingByOrder[spec.orderIndex]
                    if (current == null) {
                        dao.insertQuranLevel(
                            QuranLevelEntity(
                                orderIndex = spec.orderIndex,
                                name = spec.nameEn,
                                arabicTitle = spec.nameAr,
                                targetJuzLabel = spec.targetLabelEn,
                                description = spec.descriptionEn,
                                objectives = spec.objectivesEn,
                                milestoneValue = spec.milestoneValue,
                                milestoneUnit = spec.milestoneUnit,
                                isUnitConfirmed = spec.isUnitConfirmed
                            )
                        )
                    } else if (current.arabicTitle != spec.nameAr || current.name != spec.nameEn) {
                        dao.updateQuranLevel(
                            current.copy(
                                name = spec.nameEn,
                                arabicTitle = spec.nameAr,
                                targetJuzLabel = spec.targetLabelEn,
                                description = spec.descriptionEn,
                                objectives = spec.objectivesEn,
                                milestoneValue = spec.milestoneValue,
                                milestoneUnit = spec.milestoneUnit,
                                isUnitConfirmed = spec.isUnitConfirmed
                            )
                        )
                    }
                }
            }
            if (dao.countClasses() == 0) {
                val officialClasses = OfficialSchoolHierarchy.officialLevels.map { spec ->
                    SchoolClassEntity(
                        name = "${spec.orderIndex}. ${spec.nameEn}",
                        levelId = spec.orderIndex.toLong(),
                        levelName = spec.nameEn,
                        teacherName = "Assigned Teacher",
                        academicSession = OfficialSchoolHierarchy.OFFICIAL_ACADEMIC_YEAR,
                        capacity = if (spec.orderIndex <= 3) 35 else 25
                    )
                }
                officialClasses.forEach { clazz ->
                    val cid = dao.insertClass(clazz)
                    dao.insertClassLesson(
                        ClassLessonEntity(
                            classId = cid,
                            className = clazz.name,
                            levelName = clazz.levelName,
                            weekLabel = "Week 1 • Orientation",
                            title = "${clazz.levelName} Core Recitation & Tajweed Module",
                            topicSummary = "Students read the assigned portion aloud or record a short recitation clip and submit it in the Classroom Hub so their teacher can verify pronunciation and provide personalized improvement feedback.",
                            teacherName = clazz.teacherName,
                            dueDateLabel = "Weekly Review"
                        )
                    )
                }
            }
            if (dao.countTimetableSlots() == 0) {
                val slots = listOf(
                    TimetableSlotEntity(
                        dayGroup = "SAT_SUN",
                        daysLabel = "Sunday & Saturday",
                        startTime = "After Subh (Prayer)",
                        endTime = "12:30 PM",
                        sessionTitle = "Morning Qur'an & Memorization Session",
                        levelName = "All Levels",
                        teacherName = "Assigned Ustadh / Ustadhah",
                        isMorningAttendanceOnly = false
                    ),
                    TimetableSlotEntity(
                        dayGroup = "MON_WED",
                        daysLabel = "Monday, Tuesday & Wednesday",
                        startTime = "After Subh (Prayer)",
                        endTime = "08:30 AM",
                        sessionTitle = "Morning Qur'an Recitation & Hifz",
                        levelName = "All Levels",
                        teacherName = "Assigned Ustadh / Ustadhah",
                        isMorningAttendanceOnly = false
                    ),
                    TimetableSlotEntity(
                        dayGroup = "MON_WED",
                        daysLabel = "Monday, Tuesday & Wednesday",
                        startTime = "12:30 PM",
                        endTime = "03:30 PM",
                        sessionTitle = "Noon Tajweed, Muraja'ah & Islamic Studies",
                        levelName = "All Levels",
                        teacherName = "Assigned Ustadh / Ustadhah",
                        isMorningAttendanceOnly = false
                    ),
                    TimetableSlotEntity(
                        dayGroup = "THU",
                        daysLabel = "Thursday (Alhamis)",
                        startTime = "After Subh (Prayer)",
                        endTime = "09:00 AM",
                        sessionTitle = "Thursday Morning Qur'an & Attendance",
                        levelName = "All Levels",
                        teacherName = "Assigned Ustadh / Ustadhah",
                        isMorningAttendanceOnly = true
                    ),
                    TimetableSlotEntity(
                        dayGroup = "NIGHT",
                        daysLabel = "Monday, Wednesday & Thursday (Night)",
                        startTime = "After Maghrib (Prayer)",
                        endTime = "08:30 PM",
                        sessionTitle = "Night Revision & Qur'an Circle (Zuwa da Daddare)",
                        levelName = "All Levels",
                        teacherName = "Assigned Ustadh / Ustadhah",
                        isMorningAttendanceOnly = false
                    ),
                    TimetableSlotEntity(
                        dayGroup = "BOARDING",
                        daysLabel = "Daily — Boarding Students (Masu Kwana)",
                        startTime = "After Fajr / After Isha",
                        endTime = "09:30 PM",
                        sessionTitle = "Boarding Hifz, Muraja'ah & Supervised Study",
                        levelName = "Boarding Group",
                        teacherName = "Hostel Ustadh / Supervisor",
                        isMorningAttendanceOnly = false
                    ),
                    TimetableSlotEntity(
                        dayGroup = "FRI",
                        daysLabel = "Friday (Jumma'a)",
                        startTime = "After Subh (Prayer)",
                        endTime = "09:00 AM",
                        sessionTitle = "Friday Morning Attendance / Weekly Break (Hutun Mako)",
                        levelName = "All Levels",
                        teacherName = "School Administration",
                        isMorningAttendanceOnly = true
                    )
                )
                slots.forEach { dao.insertTimetableSlot(it) }
            }
            if (dao.countGradeScales() == 0) {
                listOf(
                    GradeScaleEntity(gradeLetter = "A", minScore = 80, maxScore = 100, remark = "Distinction (Mumtaz)"),
                    GradeScaleEntity(gradeLetter = "B", minScore = 70, maxScore = 79, remark = "Very Good (Jayyid Jiddan)"),
                    GradeScaleEntity(gradeLetter = "C", minScore = 60, maxScore = 69, remark = "Good (Jayyid)"),
                    GradeScaleEntity(gradeLetter = "D", minScore = 50, maxScore = 59, remark = "Pass (Maqbool)"),
                    GradeScaleEntity(gradeLetter = "F", minScore = 0, maxScore = 49, remark = "Needs Improvement")
                ).forEach { dao.insertGradeScale(it) }
            }
            if (dao.countGallery() == 0) {
                listOf(
                    GalleryItemEntity(
                        title = "DARUL HIKAM01 Courtyard",
                        caption = "Official academy courtyard designed for serene Qur'anic learning and reflection.",
                        category = "Campus",
                        drawableKey = "img_school_banner",
                        eventDateLabel = "Official",
                        uploadedBy = "School Administration"
                    ),
                    GalleryItemEntity(
                        title = "Illuminated Mushaf Study",
                        caption = "Structured reading, Hifz, and Muraja'ah sessions across all seven official Hikmah levels.",
                        category = "Qur'an Learning",
                        drawableKey = "img_quran_hero",
                        eventDateLabel = "Official",
                        uploadedBy = "School Administration"
                    ),
                    GalleryItemEntity(
                        title = "Islamic Study Hall",
                        caption = "Dedicated classroom environment for Tajweed and foundational Islamic sciences.",
                        category = "Facilities",
                        drawableKey = "img_gallery_hall",
                        eventDateLabel = "Official",
                        uploadedBy = "School Administration"
                    )
                ).forEach { dao.insertGalleryItem(it) }
            }
            if (dao.countCalendarEvents() == 0) {
                listOf(
                    CalendarEventEntity(
                        title = "Academic Session Resumption",
                        eventType = "Resumption",
                        dateLabel = "Session Start",
                        hijriNote = "1447 AH",
                        description = "Official school resumption for all seven official Hikmah learning levels."
                    ),
                    CalendarEventEntity(
                        title = "Ramadan Qur'an Intensive & Tafsir",
                        eventType = "Ramadan",
                        dateLabel = "Ramadan 1448 AH",
                        hijriNote = "Month of Ramadan",
                        description = "Special Ramadan daily recitation circles, Khatmah preparation, and spiritual reminders."
                    ),
                    CalendarEventEntity(
                        title = "Eid al-Fitr Holiday (3 Days)",
                        eventType = "Holiday",
                        dateLabel = "3 Days (Exact Date Admin-Configured)",
                        hijriNote = "Eid al-Fitr • 3 Days",
                        description = "Official 3-day school holiday in celebration of Eid al-Fitr (Africa/Lagos). Administrator confirms exact calendar dates."
                    ),
                    CalendarEventEntity(
                        title = "Eid al-Adha Holiday (3 Days)",
                        eventType = "Holiday",
                        dateLabel = "3 Days (Exact Date Admin-Configured)",
                        hijriNote = "Eid al-Adha • 3 Days",
                        description = "Official 3-day school holiday in celebration of Eid al-Adha (Africa/Lagos). Administrator confirms exact calendar dates."
                    )
                ).forEach { dao.insertCalendarEvent(it) }
            }
            if (dao.countCommunityPosts() == 0) {
                dao.insertCommunityPost(
                    CommunityPostEntity(
                        cloudDocId = "welcome_darul_hikam",
                        authorUid = "system",
                        authorName = "DARUL HIKAM01 Administration",
                        authorRole = UserRole.ADMIN.name,
                        classTag = "All Classes",
                        postType = PostType.EVENT_HIGHLIGHT.name,
                        title = "Welcome to DARUL HIKAM01 Campus Community & Classrooms",
                        caption = "Students can register for their Class (Aji), submit Qur'an recitation and assignments for teacher improvement, follow classes & peers, share beneficial posts and educational reels, and RSVP to school events.",
                        eventDateLabel = "2026 / 2027 Session",
                        createdDateLabel = "Official Notice"
                    )
                )
            }
            if (dao.countDocuments() == 0) {
                listOf(
                    SchoolDocumentEntity(
                        title = "Official 5-Tier School Fees Notice (Biya Sau Biyar)",
                        category = DocumentCategory.FEE_NOTICE.name,
                        summary = "Complete NGN fee breakdown, OPay bank account (7046627557), and WhatsApp receipt submission.",
                        arabicExcerpt = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        contentBody = """
                            DARUL HIKAM01 — SCHOOL FEES PAYMENT NOTICE
                            1. Na shiga makaranta (Admission / Entry Fee): ₦5,000
                            2. Na kowani wata (Monthly Fee): ₦1,000
                            3. Lokacin walima na sauƙa (Walima / Sauka — twice yearly): ₦1,000 kowanne
                            4. Cika shekara (Annual Fee): ₦1,000
                            5. Kammala karatu (Khatmul Qur'an Graduation): ₦50,000

                            OFFICIAL ACCOUNT DETAILS:
                            • Account Name: Ibrahim Abubakar
                            • Account Number: 7046627557
                            • Bank Name: OPay
                            • Payment Receipt WhatsApp: +234 704 662 7557

                            Don Allah a tabbatar da tura hoton shaidar biyan kuɗi (Receipt) bayan kowane biya.
                        """.trimIndent(),
                        shadeTheme = ReaderShade.PARCHMENT.name,
                        authorName = "DARUL HIKAM01 Owner",
                        publishedDateLabel = "1444/06/06H=2022/11/06M"
                    ),
                    SchoolDocumentEntity(
                        title = "Tajweed Rules Reference: Hafs & Warsh",
                        category = DocumentCategory.TAJWEED_GUIDE.name,
                        summary = "Color-coded Tajweed guide comparing Riwayah Hafs 'an 'Asim and Riwayah Warsh 'an Nafi'.",
                        arabicExcerpt = "وَرَتِّلِ الْقُرْآنَ تَرْتِيلًا",
                        contentBody = """
                            CORE TAJWEED RULES (COLOR KEY IN MUSHAF):
                            • Ghunnah (2 harakaat nasalization on Noon/Meem Mushaddadah) — Emerald Green
                            • Madd (Elongation: Tabi'i 2, Muttasil 4-6, Lazim 6) — Crimson / Deep Red
                            • Qalqalah (Echoing bounce on ق ط ب ج د with Sukoon) — Royal Blue
                            • Idgham & Ikhfa (Merging & soft concealment of Noon Sakinah / Tanween) — Warm Gold/Amber

                            HAFS vs WARSH HIGHLIGHTS:
                            • Hafs 'an 'Asim: Standard reading across the Middle East & global Mushaf Al-Madinah. Example: مَالِكِ يَوْمِ الدِّينِ (with Alif).
                            • Warsh 'an Nafi': Widely recited across West Africa & Maghrib. Key features: مَلِكِ يَوْمِ الدِّينِ (without Alif), Madd al-Badal (2, 4, or 6 counts), Naql al-Harakah (transferring vowel of Hamzah to prior Sukoon), and Taqleel/Tarqeeq of Raa.
                        """.trimIndent(),
                        shadeTheme = ReaderShade.SOFT_MINT.name,
                        authorName = "Academic Board",
                        publishedDateLabel = "Official Guide"
                    ),
                    SchoolDocumentEntity(
                        title = "Seven Official Hikmah Levels Curriculum & Class Structure (Aji-Aji)",
                        category = DocumentCategory.SYLLABUS.name,
                        summary = "Official 2-section, 7-level roadmap across Rawdah (3) and Darul Hikam (4), from Atfalul Hikmah to Darul Hikmah.",
                        arabicExcerpt = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
                        contentBody = """
                            DARUL HIKAM01 SEVEN OFFICIAL LEVELS (RAWDAH: 3 • DARUL HIKAM: 4):
                            RAWDAH SECTION (روضة):
                            • 1. Atfalul Hikmah (أطفال الحكمة): Early learners, short surahs, Islamic manners & daily supplications.
                            • 2. Huruful Hikmah (حروف الحكمة): All 28 Arabic letters, Makharij, Harakaat & joining letters.
                            • 3. Rawdatul Hikmah (روضة الحكمة): Reading fluency & foundational Hifz up to Juz 2.

                            DARUL HIKAM SECTION (دار الحكم):
                            • 4. Miftahul Hikmah (مفتاح الحكمة): Tajweed precision & Hifz up to Juz 10.
                            • 5. Babul Hikmah (باب الحكمة): Structured recitation & Muraja'ah up to Juz 20.
                            • 6. Baitul Hikmah (بيت الحكمة): Deep mastery & revision cycles (Milestone: 40).
                            • 7. Darul Hikmah (دار الحكمة): Complete 60 milestone mastery & Khatmul Qur'an Certification.

                            OFFICIAL TIMETABLE:
                            • Sun & Sat: After Subh (Prayer) – 12:30 PM
                            • Mon, Tue & Wed: After Subh (Prayer) – 08:30 AM | Noon: 12:30 PM – 03:30 PM
                            • Mon, Wed & Thu (Night): After Maghrib (Prayer) – 08:30 PM
                            • Friday: Weekly break (Hutun mako)
                        """.trimIndent(),
                        shadeTheme = ReaderShade.SEPIA.name,
                        authorName = "DARUL HIKAM01 Owner",
                        publishedDateLabel = "1444/06/06H=2022/11/06M"
                    ),
                    SchoolDocumentEntity(
                        title = "Portal Governance & Conduct Handbook",
                        category = DocumentCategory.HANDBOOK.name,
                        summary = "Official rules for Owner-issued credentials, device security, Community etiquette, and record protection.",
                        arabicExcerpt = "يَا أَيُّهَا الَّذِينَ آمَنُوا أَوْفُوا بِالْعُقُودِ",
                        contentBody = """
                            PORTAL ACCESS & SECURITY POLICY:
                            1. All member login credentials are generated and approved exclusively by the School Owner. Teachers and staff may register student details, which remain pending until confirmed by the Owner.
                            2. Unauthorized or false login attempts are logged for security verification and review by the Owner.
                            3. Profile details, school settings, fees, and official records are strictly protected by the Owner.
                            4. Approved members may read Mushaf Hafs & Warsh, access Documents, participate in Campus Community, submit class assignments, ask DH ASSISTANT, and research via the in-app Chrome Browser.
                        """.trimIndent(),
                        shadeTheme = ReaderShade.PARCHMENT.name,
                        authorName = "DARUL HIKAM01 Owner",
                        publishedDateLabel = "Governance Policy"
                    )
                ).forEach { dao.insertDocument(it) }
            }
        }
    }
}
