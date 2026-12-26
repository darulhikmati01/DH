package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
    // School Config
    @Query("SELECT * FROM school_config WHERE id = 1")
    fun observeSchoolConfig(): Flow<SchoolConfigEntity?>

    @Query("SELECT * FROM school_config WHERE id = 1")
    suspend fun getSchoolConfigSync(): SchoolConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolConfig(config: SchoolConfigEntity)

    // Branches
    @Query("SELECT * FROM branches ORDER BY isPrimary DESC, name ASC")
    fun observeBranches(): Flow<List<BranchEntity>>

    @Query("SELECT COUNT(*) FROM branches")
    suspend fun countBranches(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: BranchEntity): Long

    @Update
    suspend fun updateBranch(branch: BranchEntity)

    @Query("DELETE FROM branches WHERE id = :id AND isPrimary = 0")
    suspend fun deleteSecondaryBranch(id: Long)

    // Users & Auth
    @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
    fun observeUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun countUsers(): Int

    @Query("SELECT * FROM user_accounts WHERE id = :id")
    fun observeUserById(id: Long): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE id = :id")
    suspend fun getUserById(id: Long): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
    suspend fun getAllUsersSync(): List<UserAccountEntity>

    @Query("SELECT * FROM user_accounts WHERE UPPER(TRIM(schoolIdNo)) = UPPER(TRIM(:schoolIdNo)) OR UPPER(TRIM(optionalExternalId)) = UPPER(TRIM(:schoolIdNo)) LIMIT 1")
    suspend fun getUserBySchoolIdNo(schoolIdNo: String): UserAccountEntity?

    @Query("SELECT schoolIdNo FROM user_accounts WHERE schoolIdNo != ''")
    suspend fun getAllUserSchoolIds(): List<String>

    @Query("SELECT * FROM user_accounts WHERE LOWER(connectedGoogleEmail) = LOWER(:email) LIMIT 1")
    suspend fun getUserByConnectedGoogleEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE boundDeviceId = :deviceId AND role != 'SUPER_ADMIN' LIMIT 1")
    suspend fun getNonOwnerByBoundDeviceId(deviceId: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE boundDeviceId = :deviceId LIMIT 1")
    suspend fun getUserByBoundDeviceId(deviceId: String): UserAccountEntity?

    @Query("UPDATE user_accounts SET boundDeviceId = ''")
    suspend fun clearAllBoundDeviceIds()

    @Query("UPDATE user_accounts SET role = 'ADMIN', canDeleteRecords = 0 WHERE role = 'SUPER_ADMIN' AND LOWER(email) != LOWER(:ownerEmail)")
    suspend fun demoteExtraOwners(ownerEmail: String)

    @Query("DELETE FROM user_accounts WHERE id = :id AND LOWER(email) != LOWER(:ownerEmail)")
    suspend fun deleteNonOwnerUser(id: Long, ownerEmail: String)

    @Query("DELETE FROM user_accounts WHERE LOWER(email) != LOWER(:ownerEmail)")
    suspend fun deleteAllNonOwnerUsers(ownerEmail: String)

    @Query("DELETE FROM user_accounts")
    suspend fun deleteAllUsers()

    @Query("DELETE FROM user_follows")
    suspend fun deleteAllFollows()

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()

    @Query("DELETE FROM admission_applications")
    suspend fun deleteAllAdmissions()

    @Query("DELETE FROM student_movements")
    suspend fun deleteAllStudentMovements()

    @Query("DELETE FROM teachers")
    suspend fun deleteAllTeachers()

    @Query("DELETE FROM staff_members")
    suspend fun deleteAllStaff()

    @Query("DELETE FROM fee_payments")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM fee_corrections")
    suspend fun deleteAllFeeCorrections()

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAllAttendance()

    @Query("DELETE FROM quran_reading_logs")
    suspend fun deleteAllReadingLogs()

    @Query("DELETE FROM hifz_records")
    suspend fun deleteAllHifzRecords()

    @Query("DELETE FROM murajaah_logs")
    suspend fun deleteAllMurajaahLogs()

    @Query("DELETE FROM khatmul_records")
    suspend fun deleteAllKhatmulRecords()

    @Query("DELETE FROM exam_results")
    suspend fun deleteAllExamResults()

    @Query("DELETE FROM certificates")
    suspend fun deleteAllCertificates()

    @Query("DELETE FROM school_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM notifications")
    suspend fun deleteAllNotifications()

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAllAuditLogs()

    @androidx.room.Transaction
    suspend fun purgeLegacyUsersAndRecords(ownerEmail: String) {
        deleteAllNonOwnerUsers(ownerEmail)
        deleteAllStudents()
        deleteAllAdmissions()
        deleteAllStudentMovements()
        deleteAllTeachers()
        deleteAllStaff()
        deleteAllPayments()
        deleteAllFeeCorrections()
        deleteAllAttendance()
        deleteAllReadingLogs()
        deleteAllHifzRecords()
        deleteAllMurajaahLogs()
        deleteAllKhatmulRecords()
        deleteAllExamResults()
        deleteAllCertificates()
        deleteAllMessages()
        deleteAllNotifications()
        deleteAllAuditLogs()
    }

    @androidx.room.Transaction
    suspend fun purgeAllUsersIncludingOwnerAndRecords() {
        deleteAllUsers()
        deleteAllFollows()
        deleteAllStudents()
        deleteAllAdmissions()
        deleteAllStudentMovements()
        deleteAllTeachers()
        deleteAllStaff()
        deleteAllPayments()
        deleteAllFeeCorrections()
        deleteAllAttendance()
        deleteAllReadingLogs()
        deleteAllHifzRecords()
        deleteAllMurajaahLogs()
        deleteAllKhatmulRecords()
        deleteAllExamResults()
        deleteAllCertificates()
        deleteAllMessages()
        deleteAllNotifications()
        deleteAllAuditLogs()
    }

    @Query(
        "UPDATE user_accounts SET isOwnerApproved = 1, isActive = 1 " +
            "WHERE (isOwnerApproved = 0 OR isActive = 0) " +
            "AND TRIM(passwordHash) != '' " +
            "AND TRIM(salt) != '' " +
            "AND passwordHash NOT IN ('GOOGLE_AUTH', 'OWNER_REGISTERED', 'AWAITING_OWNER_CREDENTIALS', 'OWNER_CLAIM_PENDING') " +
            "AND salt NOT IN ('PENDING_RESET', 'CREDENTIAL_MANAGER')"
    )
    suspend fun approveAllPendingUsers(): Int

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: Long)

    @Query("DELETE FROM school_classes WHERE id = :id")
    suspend fun deleteClassById(id: Long)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: Long)

    @Query("DELETE FROM examinations WHERE id = :id")
    suspend fun deleteExamById(id: Long)

    @Query("DELETE FROM fee_invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: Long)

    @Query("DELETE FROM gallery_items WHERE id = :id")
    suspend fun deleteGalleryItemById(id: Long)

    @Query("DELETE FROM community_posts")
    suspend fun deleteAllCommunityPosts()

    @Query("DELETE FROM post_comments")
    suspend fun deleteAllPostComments()

    @Query("DELETE FROM announcements")
    suspend fun deleteAllAnnouncements()

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAllCalendarEvents()

    @Query("DELETE FROM timetable_slots")
    suspend fun deleteAllTimetableSlots()

    @Query("DELETE FROM gallery_items")
    suspend fun deleteAllGalleryItems()

    @Query("DELETE FROM school_documents")
    suspend fun deleteAllDocuments()

    @Query("DELETE FROM examinations")
    suspend fun deleteAllExams()

    @Query("DELETE FROM fee_invoices")
    suspend fun deleteAllInvoices()

    @Query("DELETE FROM class_lessons")
    suspend fun deleteAllClassLessons()

    @Query("DELETE FROM study_submissions")
    suspend fun deleteAllStudySubmissions()

    @Query("DELETE FROM saved_collection_items")
    suspend fun deleteAllSavedCollectionItems()

    @Query("DELETE FROM saved_collections")
    suspend fun deleteAllSavedCollections()

    @Query("DELETE FROM event_rsvps")
    suspend fun deleteAllEventRsvps()

    @androidx.room.Transaction
    suspend fun factoryWipeAllSchoolDataKeepOwner(ownerEmail: String) {
        deleteAllNonOwnerUsers(ownerEmail)
        deleteAllFollows()
        deleteAllStudents()
        deleteAllAdmissions()
        deleteAllStudentMovements()
        deleteAllTeachers()
        deleteAllStaff()
        deleteAllPayments()
        deleteAllFeeCorrections()
        deleteAllInvoices()
        deleteAllAttendance()
        deleteAllReadingLogs()
        deleteAllHifzRecords()
        deleteAllMurajaahLogs()
        deleteAllKhatmulRecords()
        deleteAllExams()
        deleteAllExamResults()
        deleteAllCertificates()
        deleteAllAnnouncements()
        deleteAllMessages()
        deleteAllNotifications()
        deleteAllCommunityPosts()
        deleteAllPostComments()
        deleteAllEventRsvps()
        deleteAllCalendarEvents()
        deleteAllTimetableSlots()
        deleteAllGalleryItems()
        deleteAllDocuments()
        deleteAllClassLessons()
        deleteAllStudySubmissions()
        deleteAllSavedCollectionItems()
        deleteAllSavedCollections()
        clearAllLoginChallenges()
        deleteAllAuditLogs()
    }

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserAccountEntity): Long

    @Update
    suspend fun updateUser(user: UserAccountEntity)

    // Learning Levels
    @Query("SELECT * FROM quran_levels ORDER BY orderIndex ASC")
    fun observeQuranLevels(): Flow<List<QuranLevelEntity>>

    @Query("SELECT * FROM quran_levels ORDER BY orderIndex ASC")
    suspend fun getQuranLevelsSync(): List<QuranLevelEntity>

    @Query("SELECT COUNT(*) FROM quran_levels")
    suspend fun countQuranLevels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranLevel(level: QuranLevelEntity): Long

    @Update
    suspend fun updateQuranLevel(level: QuranLevelEntity)

    // Students
    @Query("SELECT * FROM students ORDER BY studentCode ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :id")
    fun observeStudentById(id: Long): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE studentCode = :code LIMIT 1")
    suspend fun getStudentByCode(code: String): StudentEntity?

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countStudents(): Int

    @Query("SELECT studentCode FROM students")
    suspend fun getAllStudentCodes(): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    // Admissions
    @Query("SELECT * FROM admission_applications ORDER BY createdAt DESC")
    fun observeAdmissions(): Flow<List<AdmissionApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmission(app: AdmissionApplicationEntity): Long

    @Update
    suspend fun updateAdmission(app: AdmissionApplicationEntity)

    // Student Movements (Promotions & Transfers)
    @Query("SELECT * FROM student_movements ORDER BY createdAt DESC")
    fun observeStudentMovements(): Flow<List<StudentMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentMovement(movement: StudentMovementEntity): Long

    // Teachers
    @Query("SELECT * FROM teachers ORDER BY fullName ASC")
    fun observeTeachers(): Flow<List<TeacherEntity>>

    @Query("SELECT COUNT(*) FROM teachers")
    suspend fun countTeachers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacher(teacher: TeacherEntity): Long

    @Update
    suspend fun updateTeacher(teacher: TeacherEntity)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun deleteTeacherById(id: Long)

    // Staff
    @Query("SELECT * FROM staff_members ORDER BY fullName ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffEntity)

    @Query("DELETE FROM staff_members WHERE id = :id")
    suspend fun deleteStaffById(id: Long)

    // Classes & Subjects & Timetable
    @Query("SELECT * FROM school_classes ORDER BY name ASC")
    fun observeClasses(): Flow<List<SchoolClassEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(schoolClass: SchoolClassEntity): Long

    @Update
    suspend fun updateClass(schoolClass: SchoolClassEntity)

    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Query("SELECT * FROM timetable_slots ORDER BY id ASC")
    fun observeTimetable(): Flow<List<TimetableSlotEntity>>

    @Query("SELECT COUNT(*) FROM timetable_slots")
    suspend fun countTimetableSlots(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableSlot(slot: TimetableSlotEntity): Long

    @Update
    suspend fun updateTimetableSlot(slot: TimetableSlotEntity)

    @Query("DELETE FROM timetable_slots WHERE id = :id")
    suspend fun deleteTimetableSlotById(id: Long)

    // Qur'an Trackers
    @Query("SELECT * FROM quran_reading_logs ORDER BY createdAt DESC")
    fun observeReadingLogs(): Flow<List<QuranReadingLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingLog(log: QuranReadingLogEntity): Long

    @Query("SELECT * FROM hifz_records ORDER BY createdAt DESC")
    fun observeHifzRecords(): Flow<List<HifzRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHifzRecord(record: HifzRecordEntity): Long

    @Query("SELECT * FROM murajaah_logs ORDER BY createdAt DESC")
    fun observeMurajaahLogs(): Flow<List<MurajaahLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMurajaahLog(log: MurajaahLogEntity): Long

    @Query("SELECT * FROM khatmul_records ORDER BY createdAt DESC")
    fun observeKhatmulRecords(): Flow<List<KhatmulRecordEntity>>

    @Query("SELECT COUNT(*) FROM khatmul_records WHERE certificateNumber = :certNumber")
    suspend fun countKhatmulByCertificateNumber(certNumber: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatmulRecord(record: KhatmulRecordEntity): Long

    @Update
    suspend fun updateKhatmulRecord(record: KhatmulRecordEntity)

    // Attendance
    @Query("SELECT * FROM attendance_records ORDER BY createdAt DESC")
    fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND dateLabel = :dateLabel LIMIT 1")
    suspend fun getAttendanceForStudentDate(studentId: Long, dateLabel: String): AttendanceRecordEntity?

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND dateLabel = :dateLabel AND sessionSlot = :sessionSlot LIMIT 1")
    suspend fun getAttendanceForStudentDateSlot(studentId: Long, dateLabel: String, sessionSlot: String): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceRecordEntity): Long

    @Update
    suspend fun updateAttendance(record: AttendanceRecordEntity)

    // Fees & Corrections
    @Query("SELECT * FROM fee_payments ORDER BY createdAt DESC")
    fun observePayments(): Flow<List<FeePaymentEntity>>

    @Query("SELECT COUNT(*) FROM fee_payments WHERE studentId = :studentId AND feeType = :feeType AND feePeriodKey = :periodKey AND isCorrected = 0")
    suspend fun countActivePaymentForPeriod(studentId: Long, feeType: String, periodKey: String): Int

    @Query("SELECT COUNT(*) FROM fee_payments WHERE idempotencyKey = :idempotencyKey AND idempotencyKey != ''")
    suspend fun countPaymentByIdempotencyKey(idempotencyKey: String): Int

    @Query("SELECT COUNT(*) FROM fee_payments")
    suspend fun countPayments(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: FeePaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: FeePaymentEntity)

    @Query("SELECT * FROM fee_corrections ORDER BY createdAt DESC")
    fun observeFeeCorrections(): Flow<List<FeeCorrectionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFeeCorrection(correction: FeeCorrectionEntity): Long

    // Exams, Grading, Results & Certificates
    @Query("SELECT * FROM examinations ORDER BY createdAt DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Query("SELECT * FROM grade_scales ORDER BY minScore DESC")
    fun observeGradeScales(): Flow<List<GradeScaleEntity>>

    @Query("SELECT COUNT(*) FROM grade_scales")
    suspend fun countGradeScales(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGradeScale(scale: GradeScaleEntity): Long

    @Update
    suspend fun updateGradeScale(scale: GradeScaleEntity)

    @Query("SELECT * FROM exam_results ORDER BY createdAt DESC")
    fun observeExamResults(): Flow<List<ExamResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamResult(result: ExamResultEntity): Long

    @Update
    suspend fun updateExamResult(result: ExamResultEntity)

    @Query("SELECT * FROM certificates ORDER BY createdAt DESC")
    fun observeCertificates(): Flow<List<CertificateEntity>>

    @Query("SELECT COUNT(*) FROM certificates")
    suspend fun countCertificates(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: CertificateEntity): Long

    // Comms, Gallery, Calendar & Audit
    @Query("SELECT * FROM announcements ORDER BY isPinned DESC, createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long

    @Update
    suspend fun updateAnnouncement(announcement: AnnouncementEntity)

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("SELECT * FROM school_messages ORDER BY createdAt DESC")
    fun observeMessages(): Flow<List<SchoolMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: SchoolMessageEntity): Long

    @Query("SELECT * FROM gallery_items ORDER BY createdAt DESC")
    fun observeGallery(): Flow<List<GalleryItemEntity>>

    @Query("SELECT COUNT(*) FROM gallery_items")
    suspend fun countGallery(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalleryItem(item: GalleryItemEntity): Long

    @Query("SELECT * FROM calendar_events ORDER BY id ASC")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT COUNT(*) FROM calendar_events")
    suspend fun countCalendarEvents(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarEvent(event: CalendarEventEntity): Long

    @Update
    suspend fun updateCalendarEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteCalendarEventById(id: Long)

    @Query("SELECT COUNT(*) FROM school_classes")
    suspend fun countClasses(): Int

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    // Community Feed (Posts, Reels, Videos, Event Highlights)
    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun observeCommunityPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT COUNT(*) FROM community_posts")
    suspend fun countCommunityPosts(): Int

    @Query("SELECT * FROM community_posts WHERE cloudDocId = :cloudDocId LIMIT 1")
    suspend fun getCommunityPostByCloudDocId(cloudDocId: String): CommunityPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityPost(post: CommunityPostEntity): Long

    @Update
    suspend fun updateCommunityPost(post: CommunityPostEntity)

    @Query("DELETE FROM community_posts WHERE id = :id")
    suspend fun deleteCommunityPostById(id: Long)

    // Comments
    @Query("SELECT * FROM post_comments ORDER BY createdAt ASC")
    fun observeAllPostComments(): Flow<List<PostCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostComment(comment: PostCommentEntity): Long

    @Query("DELETE FROM post_comments WHERE postId = :postId")
    suspend fun deleteCommentsForPost(postId: Long)

    @Query("DELETE FROM post_comments WHERE id = :commentId")
    suspend fun deletePostCommentById(commentId: Long)

    // Follows
    @Query("SELECT * FROM user_follows ORDER BY createdAt DESC")
    fun observeFollows(): Flow<List<UserFollowEntity>>

    @Query("SELECT * FROM user_follows WHERE followerUid = :followerUid AND targetId = :targetId LIMIT 1")
    suspend fun findFollow(followerUid: String, targetId: String): UserFollowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollow(follow: UserFollowEntity): Long

    @Query("DELETE FROM user_follows WHERE followerUid = :followerUid AND targetId = :targetId")
    suspend fun deleteFollow(followerUid: String, targetId: String)

    // Event RSVPs
    @Query("SELECT * FROM event_rsvps ORDER BY createdAt DESC")
    fun observeEventRsvps(): Flow<List<EventRsvpEntity>>

    @Query("SELECT * FROM event_rsvps WHERE eventId = :eventId AND userUid = :userUid LIMIT 1")
    suspend fun findEventRsvp(eventId: Long, userUid: String): EventRsvpEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventRsvp(rsvp: EventRsvpEntity): Long

    @Query("DELETE FROM event_rsvps WHERE eventId = :eventId AND userUid = :userUid")
    suspend fun deleteEventRsvp(eventId: Long, userUid: String)

    // Class Lessons & Curriculum
    @Query("SELECT * FROM class_lessons ORDER BY classId ASC, id ASC")
    fun observeClassLessons(): Flow<List<ClassLessonEntity>>

    @Query("SELECT COUNT(*) FROM class_lessons")
    suspend fun countClassLessons(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassLesson(lesson: ClassLessonEntity): Long

    // Study Submissions & Teacher Review ("Karatun Ɗalibi da Ingantawa")
    @Query("SELECT * FROM study_submissions ORDER BY updatedAt DESC")
    fun observeStudySubmissions(): Flow<List<StudySubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySubmission(submission: StudySubmissionEntity): Long

    @Update
    suspend fun updateStudySubmission(submission: StudySubmissionEntity)

    // School Documents & Library
    @Query("SELECT * FROM school_documents ORDER BY createdAt DESC, id DESC")
    fun observeDocuments(): Flow<List<SchoolDocumentEntity>>

    @Query("SELECT COUNT(*) FROM school_documents")
    suspend fun countDocuments(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: SchoolDocumentEntity): Long

    @Query("DELETE FROM school_documents WHERE id = :id")
    suspend fun deleteDocument(id: Long)

    // Offline Sync Queue (Low-risk attendance & Qur'an learning logs only)
    @Query("SELECT * FROM offline_sync_queue ORDER BY createdAt DESC")
    fun observeOfflineSyncQueue(): Flow<List<OfflineSyncOperationEntity>>

    @Query("SELECT * FROM offline_sync_queue WHERE status IN ('PENDING', 'FAILED') ORDER BY createdAt ASC")
    suspend fun getPendingSyncOperations(): List<OfflineSyncOperationEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSyncOperationIfNew(op: OfflineSyncOperationEntity): Long

    @Update
    suspend fun updateSyncOperation(op: OfflineSyncOperationEntity)

    @Query("DELETE FROM offline_sync_queue WHERE status = 'SYNCED' AND syncedAt < :cutoffMillis")
    suspend fun pruneOldSyncedOperations(cutoffMillis: Long)

    // Student Fee Invoices (Monthly / Annual billing)
    @Query("SELECT * FROM fee_invoices ORDER BY createdAt DESC")
    fun observeInvoices(): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT COUNT(*) FROM fee_invoices WHERE studentId = :studentId AND feeType = :feeType AND feePeriodKey = :periodKey AND status != 'VOIDED'")
    suspend fun countActiveInvoiceForPeriod(studentId: Long, feeType: String, periodKey: String): Int

    @Query("SELECT * FROM fee_invoices WHERE studentId = :studentId AND feeType = :feeType AND feePeriodKey = :periodKey AND status IN ('UNPAID', 'PARTIAL') LIMIT 1")
    suspend fun findOpenInvoiceForPeriod(studentId: Long, feeType: String, periodKey: String): FeeInvoiceEntity?

    @Query("SELECT COUNT(*) FROM fee_invoices")
    suspend fun countInvoices(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: FeeInvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: FeeInvoiceEntity)

    // Approved Devices & Session Governance
    @Query("SELECT * FROM approved_devices ORDER BY createdAt DESC")
    fun observeApprovedDevices(): Flow<List<ApprovedDeviceEntity>>

    @Query("SELECT * FROM approved_devices WHERE deviceId = :deviceId LIMIT 1")
    suspend fun getApprovedDeviceById(deviceId: String): ApprovedDeviceEntity?

    @Query("SELECT * FROM approved_devices WHERE UPPER(TRIM(assignedUserId)) = UPPER(TRIM(:userId)) ORDER BY createdAt DESC")
    suspend fun getApprovedDevicesForUser(userId: String): List<ApprovedDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApprovedDevice(device: ApprovedDeviceEntity)

    @Update
    suspend fun updateApprovedDevice(device: ApprovedDeviceEntity)

    @Query("DELETE FROM approved_devices WHERE deviceId = :deviceId")
    suspend fun deleteApprovedDeviceById(deviceId: String)

    @Query("DELETE FROM approved_devices WHERE UPPER(TRIM(assignedUserId)) = UPPER(TRIM(:userId))")
    suspend fun deleteApprovedDevicesForUser(userId: String): Int

    @Query("DELETE FROM approved_devices WHERE assignedRole = 'SUPER_ADMIN'")
    suspend fun clearAllOwnerApprovedDevices()

    @Query("DELETE FROM approved_devices")
    suspend fun clearAllApprovedDevices()

    @Query("SELECT COUNT(*) FROM approved_devices WHERE assignedRole = 'SUPER_ADMIN' AND isApproved = 1 AND isRevoked = 0")
    suspend fun countActiveOwnerDevices(): Int

    @Query("SELECT * FROM approved_devices WHERE assignedRole = 'SUPER_ADMIN' AND isApproved = 1 AND isRevoked = 0")
    suspend fun getActiveOwnerDevices(): List<ApprovedDeviceEntity>

    // Owner 2nd-Device Matching Code Challenges
    @Query("SELECT * FROM login_challenges ORDER BY createdAt DESC")
    fun observeLoginChallenges(): Flow<List<LoginChallengeEntity>>

    @Query("SELECT * FROM login_challenges WHERE status = 'PENDING' ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestPendingChallenge(): Flow<LoginChallengeEntity?>

    @Query("SELECT * FROM login_challenges WHERE challengeId = :challengeId LIMIT 1")
    suspend fun getLoginChallengeById(challengeId: String): LoginChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoginChallenge(challenge: LoginChallengeEntity)

    @Query("UPDATE login_challenges SET status = :status, resolvedAt = :resolvedAt WHERE challengeId = :challengeId")
    suspend fun resolveLoginChallenge(challengeId: String, status: String, resolvedAt: Long)

    @Query("DELETE FROM login_challenges WHERE requestingDeviceId = :deviceId")
    suspend fun deleteChallengesForDevice(deviceId: String)

    @Query("DELETE FROM login_challenges WHERE status = 'PENDING'")
    suspend fun clearPendingLoginChallenges()

    @Query("DELETE FROM login_challenges")
    suspend fun clearAllLoginChallenges()

    // Private Email Sign-In Metadata Captures (Owner-only)
    @Query("SELECT * FROM email_signin_captures ORDER BY createdAt DESC")
    fun observeEmailSignInCaptures(): Flow<List<EmailSignInCaptureEntity>>

    @Query("SELECT * FROM email_signin_captures WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findLatestCaptureByEmail(email: String): EmailSignInCaptureEntity?

    @Query("DELETE FROM email_signin_captures WHERE LOWER(TRIM(email)) = LOWER(TRIM(:email))")
    suspend fun deleteEmailCapturesByEmail(email: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmailSignInCapture(capture: EmailSignInCaptureEntity): Long

    // Saved Collections (Posts, Reels, Videos, Events, Assignments)
    @Query("SELECT * FROM saved_collections ORDER BY createdAt DESC")
    fun observeSavedCollections(): Flow<List<SavedCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedCollection(collection: SavedCollectionEntity): Long

    @Query("DELETE FROM saved_collections WHERE id = :id")
    suspend fun deleteSavedCollection(id: Long)

    @Query("SELECT * FROM saved_collection_items ORDER BY createdAt DESC")
    fun observeSavedCollectionItems(): Flow<List<SavedCollectionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedCollectionItem(item: SavedCollectionItemEntity): Long

    @Query("DELETE FROM saved_collection_items WHERE collectionId = :collectionId AND refKey = :refKey")
    suspend fun deleteSavedCollectionItemByRef(collectionId: Long, refKey: String)

    // DH Assistant Persistent History & Library
    @Query("SELECT * FROM assistant_sessions ORDER BY updatedAt DESC")
    fun observeAllAssistantSessions(): Flow<List<AssistantSessionEntity>>

    @Query("SELECT * FROM assistant_sessions WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC")
    fun observeAssistantSessionsForUser(ownerUserId: String): Flow<List<AssistantSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssistantSession(session: AssistantSessionEntity): Long

    @Query("UPDATE assistant_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun touchAssistantSession(sessionId: Long, title: String, updatedAt: Long)

    @Query("DELETE FROM assistant_sessions WHERE id = :sessionId")
    suspend fun deleteAssistantSession(sessionId: Long)

    @Query("DELETE FROM assistant_messages WHERE sessionId = :sessionId")
    suspend fun deleteAssistantMessagesForSession(sessionId: Long)

    @Query("SELECT * FROM assistant_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeAssistantMessages(sessionId: Long): Flow<List<AssistantMessageEntity>>

    @Query("SELECT * FROM assistant_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun getAssistantMessagesSync(sessionId: Long): List<AssistantMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssistantMessage(message: AssistantMessageEntity): Long

    @Query("UPDATE assistant_messages SET feedbackState = :feedbackState WHERE id = :messageId")
    suspend fun updateAssistantMessageFeedback(messageId: Long, feedbackState: String)

    @Query(
        "UPDATE assistant_messages SET text = :text, generatedImageUri = :generatedImageUri, suggestedRoute = :suggestedRoute, suggestedRouteLabel = :suggestedRouteLabel, feedbackState = '' WHERE id = :messageId"
    )
    suspend fun updateAssistantMessageReply(
        messageId: Long,
        text: String,
        generatedImageUri: String,
        suggestedRoute: String,
        suggestedRouteLabel: String
    )

    @Query("SELECT * FROM assistant_library_items ORDER BY createdAt DESC")
    fun observeAllAssistantLibraryItems(): Flow<List<AssistantLibraryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssistantLibraryItem(item: AssistantLibraryItemEntity): Long

    @Query("DELETE FROM assistant_library_items WHERE id = :id")
    suspend fun deleteAssistantLibraryItem(id: Long)
}
