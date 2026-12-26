package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.SchoolDao
import com.example.data.model.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

internal object LiveStateSnapshotCodec {

    suspend fun exportSnapshotJson(dao: SchoolDao): String {
        val config = dao.getSchoolConfigSync() ?: SchoolConfigEntity()
        val branches = dao.observeBranches().first()
        val users = dao.observeUsers().first()
        val students = dao.observeStudents().first()
        val admissions = dao.observeAdmissions().first()
        val movements = dao.observeStudentMovements().first()
        val teachers = dao.observeTeachers().first()
        val staff = dao.observeStaff().first()
        val classes = dao.observeClasses().first()
        val subjects = dao.observeSubjects().first()
        val readingLogs = dao.observeReadingLogs().first()
        val hifzRecords = dao.observeHifzRecords().first()
        val murajaahLogs = dao.observeMurajaahLogs().first()
        val khatmulRecords = dao.observeKhatmulRecords().first()
        val attendance = dao.observeAttendanceRecords().first()
        val payments = dao.observePayments().first()
        val feeCorrections = dao.observeFeeCorrections().first()
        val exams = dao.observeExams().first()
        val examResults = dao.observeExamResults().first()
        val certificates = dao.observeCertificates().first()
        val announcements = dao.observeAnnouncements().first()
        val messages = dao.observeMessages().first()
        val calendarEvents = dao.observeCalendarEvents().first()
        val timetableSlots = dao.observeTimetable().first()
        val communityPosts = dao.observeCommunityPosts().first()
        val studySubmissions = dao.observeStudySubmissions().first()
        val schoolDocuments = dao.observeDocuments().first()

        val root = JSONObject()
        root.put("schemaVersion", 6)

        root.put("schoolConfig", JSONObject().apply {
            put("schoolName", config.schoolName)
            put("organizationName", config.organizationName)
            put("motto", config.motto)
            put("introduction", config.introduction)
            put("mission", config.mission)
            put("vision", config.vision)
            put("address", config.address)
            put("phone", config.phone)
            put("email", config.email)
            put("openingHours", config.openingHours)
            put("academicYear", config.academicYear)
            put("currencyCode", config.currencyCode)
            put("currencySymbol", config.currencySymbol)
            put("admissionFeeNgn", config.admissionFeeNgn)
            put("monthlyFeeNgn", config.monthlyFeeNgn)
            put("walimaSaukaFeeNgn", config.walimaSaukaFeeNgn)
            put("annualFeeNgn", config.annualFeeNgn)
            put("khatmulFeeNgn", config.khatmulFeeNgn)
            put("khatmulFeePolicyApproved", config.khatmulFeePolicyApproved)
            put("bankAccountName", config.bankAccountName)
            put("bankAccountNumber", config.bankAccountNumber)
            put("bankName", config.bankName)
            put("paymentWhatsappNumber", config.paymentWhatsappNumber)
            put("language", config.language)
            put("hijriCalendarEnabled", config.hijriCalendarEnabled)
            put("requireTwoStepApprovalForCorrections", config.requireTwoStepApprovalForCorrections)
        })

        root.put("branches", JSONArray().apply {
            branches.forEach { b ->
                put(JSONObject().apply {
                    put("code", b.code)
                    put("name", b.name)
                    put("address", b.address)
                    put("phone", b.phone)
                    put("managerName", b.managerName)
                    put("isPrimary", b.isPrimary)
                })
            }
        })

        // Store non-sensitive RBAC metadata + salted PBKDF2-HMAC-SHA256 verifier only
        // (NEVER store plaintext passwords or ownerEncryptedPassword in Firestore)
        root.put("users", JSONArray().apply {
            users.forEach { u ->
                val hasRealHash = SchoolRepository.isRealPasswordHash(u.passwordHash, u.salt)
                put(JSONObject().apply {
                    put("fullName", u.fullName)
                    put("email", u.email)
                    put("phone", u.phone)
                    put("role", u.role)
                    put("branchId", u.branchId)
                    put("linkedStudentCodesCsv", u.linkedStudentCodesCsv)
                    put("optionalExternalId", u.optionalExternalId)
                    put("schoolIdNo", u.schoolIdNo)
                    if (hasRealHash && !u.isSingleOwnerAccount()) {
                        put("passwordHash", u.passwordHash)
                        put("salt", u.salt)
                    } else if (u.passwordHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS) {
                        put("passwordHash", SchoolRepository.AWAITING_OWNER_CREDENTIALS)
                        put("salt", "")
                    }
                    put("gender", u.gender)
                    put("dateOfBirth", u.dateOfBirth)
                    put("homeAddress", u.homeAddress)
                    put("classOrDepartment", u.classOrDepartment)
                    put("boundDeviceId", u.boundDeviceId)
                    put("connectedGoogleEmail", u.connectedGoogleEmail)
                    put("connectedFacebookId", u.connectedFacebookId)
                    put("delegatedPermissionsCsv", u.delegatedPermissionsCsv)
                    put("canViewReports", u.canViewReports)
                    put("canEditRecords", u.canEditRecords)
                    put("canApproveRecords", u.canApproveRecords)
                    put("canDeleteRecords", u.canDeleteRecords)
                    put("isActive", u.isActive)
                    put("isOwnerApproved", u.isOwnerApproved)
                })
            }
        })

        root.put("classes", JSONArray().apply {
            classes.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("levelId", c.levelId)
                    put("levelName", c.levelName)
                    put("branchId", c.branchId)
                    put("teacherId", c.teacherId)
                    put("teacherName", c.teacherName)
                    put("academicSession", c.academicSession)
                    put("capacity", c.capacity)
                })
            }
        })

        root.put("subjects", JSONArray().apply {
            subjects.forEach { s ->
                put(JSONObject().apply {
                    put("name", s.name)
                    put("code", s.code)
                    put("category", s.category)
                    put("classId", s.classId)
                    put("className", s.className)
                    put("teacherId", s.teacherId)
                    put("teacherName", s.teacherName)
                    put("maxScore", s.maxScore)
                })
            }
        })

        root.put("teachers", JSONArray().apply {
            teachers.forEach { t ->
                put(JSONObject().apply {
                    put("fullName", t.fullName)
                    put("phone", t.phone)
                    put("email", t.email)
                    put("photoUri", t.photoUri)
                    put("qualifications", t.qualifications)
                    put("branchId", t.branchId)
                    put("assignedClassesSummary", t.assignedClassesSummary)
                    put("assignedSubjectsSummary", t.assignedSubjectsSummary)
                    put("assignedLevelsSummary", t.assignedLevelsSummary)
                    put("employmentStatus", t.employmentStatus)
                    put("joinedDate", t.joinedDate)
                })
            }
        })

        root.put("staff", JSONArray().apply {
            staff.forEach { st ->
                put(JSONObject().apply {
                    put("fullName", st.fullName)
                    put("jobTitle", st.jobTitle)
                    put("department", st.department)
                    put("phone", st.phone)
                    put("email", st.email)
                    put("responsibilities", st.responsibilities)
                    put("assignedPermissions", st.assignedPermissions)
                    put("employmentStatus", st.employmentStatus)
                    put("branchId", st.branchId)
                    put("joinedDate", st.joinedDate)
                })
            }
        })

        root.put("students", JSONArray().apply {
            students.forEach { s ->
                put(JSONObject().apply {
                    put("studentCode", s.studentCode)
                    put("fullName", s.fullName)
                    put("dateOfBirth", s.dateOfBirth)
                    put("gender", s.gender)
                    put("photoUri", s.photoUri)
                    put("homeAddress", s.homeAddress)
                    put("parentName", s.parentName)
                    put("parentPhone", s.parentPhone)
                    put("parentEmail", s.parentEmail)
                    put("emergencyContact", s.emergencyContact)
                    put("previousExperience", s.previousExperience)
                    put("learningLevelId", s.learningLevelId)
                    put("learningLevelName", s.learningLevelName)
                    put("classId", s.classId)
                    put("className", s.className)
                    put("branchId", s.branchId)
                    put("branchName", s.branchName)
                    put("admissionYear", s.admissionYear)
                    put("admissionDate", s.admissionDate)
                    put("status", s.status)
                    put("arrearsBalanceNgn", s.arrearsBalanceNgn)
                    put("createdAt", s.createdAt)
                })
            }
        })

        root.put("admissions", JSONArray().apply {
            admissions.forEach { a ->
                put(JSONObject().apply {
                    put("fullName", a.fullName)
                    put("dateOfBirth", a.dateOfBirth)
                    put("gender", a.gender)
                    put("photoUri", a.photoUri)
                    put("homeAddress", a.homeAddress)
                    put("parentName", a.parentName)
                    put("parentPhone", a.parentPhone)
                    put("parentEmail", a.parentEmail)
                    put("emergencyContact", a.emergencyContact)
                    put("previousExperience", a.previousExperience)
                    put("requestedLevelId", a.requestedLevelId)
                    put("requestedLevelName", a.requestedLevelName)
                    put("branchId", a.branchId)
                    put("appliedDate", a.appliedDate)
                    put("status", a.status)
                    put("reviewedBy", a.reviewedBy)
                    put("reviewNotes", a.reviewNotes)
                    put("assignedStudentCode", a.assignedStudentCode)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("movements", JSONArray().apply {
            movements.forEach { m ->
                put(JSONObject().apply {
                    put("studentCode", m.studentCode)
                    put("studentName", m.studentName)
                    put("movementType", m.movementType)
                    put("fromValue", m.fromValue)
                    put("toValue", m.toValue)
                    put("effectiveDate", m.effectiveDate)
                    put("notes", m.notes)
                    put("authorizedBy", m.authorizedBy)
                    put("createdAt", m.createdAt)
                })
            }
        })

        root.put("payments", JSONArray().apply {
            payments.forEach { p ->
                put(JSONObject().apply {
                    put("receiptNumber", p.receiptNumber)
                    put("studentCode", p.studentCode)
                    put("studentName", p.studentName)
                    put("feeType", p.feeType)
                    put("feePeriodKey", p.feePeriodKey)
                    put("amountNgn", p.amountNgn)
                    put("academicYear", p.academicYear)
                    put("paymentDateLabel", p.paymentDateLabel)
                    put("receivingOfficer", p.receivingOfficer)
                    put("branchId", p.branchId)
                    put("isCorrected", p.isCorrected)
                    put("correctionSummary", p.correctionSummary)
                    put("createdAt", p.createdAt)
                })
            }
        })

        root.put("feeCorrections", JSONArray().apply {
            feeCorrections.forEach { fc ->
                put(JSONObject().apply {
                    put("receiptNumber", fc.receiptNumber)
                    put("studentCode", fc.studentCode)
                    put("originalAmountNgn", fc.originalAmountNgn)
                    put("correctedAmountNgn", fc.correctedAmountNgn)
                    put("reason", fc.reason)
                    put("authorizedBy", fc.authorizedBy)
                    put("createdAt", fc.createdAt)
                })
            }
        })

        root.put("attendance", JSONArray().apply {
            attendance.take(200).forEach { a ->
                put(JSONObject().apply {
                    put("studentCode", a.studentCode)
                    put("studentName", a.studentName)
                    put("classId", a.classId)
                    put("className", a.className)
                    put("dateLabel", a.dateLabel)
                    put("status", a.status)
                    put("remarks", a.remarks)
                    put("markedBy", a.markedBy)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("readingLogs", JSONArray().apply {
            readingLogs.take(150).forEach { r ->
                put(JSONObject().apply {
                    put("studentCode", r.studentCode)
                    put("studentName", r.studentName)
                    put("surahName", r.surahName)
                    put("ayahRange", r.ayahRange)
                    put("pageNumber", r.pageNumber)
                    put("juzNumber", r.juzNumber)
                    put("readingDate", r.readingDate)
                    put("quality", r.quality)
                    put("teacherComments", r.teacherComments)
                    put("recordedBy", r.recordedBy)
                    put("createdAt", r.createdAt)
                })
            }
        })

        root.put("hifzRecords", JSONArray().apply {
            hifzRecords.take(150).forEach { h ->
                put(JSONObject().apply {
                    put("studentCode", h.studentCode)
                    put("studentName", h.studentName)
                    put("surahName", h.surahName)
                    put("ayahRange", h.ayahRange)
                    put("juzNumber", h.juzNumber)
                    put("memorizationDate", h.memorizationDate)
                    put("teacherAssessment", h.teacherAssessment)
                    put("revisionStatus", h.revisionStatus)
                    put("recordedBy", h.recordedBy)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("murajaahLogs", JSONArray().apply {
            murajaahLogs.take(150).forEach { m ->
                put(JSONObject().apply {
                    put("studentCode", m.studentCode)
                    put("studentName", m.studentName)
                    put("assignedPortion", m.assignedPortion)
                    put("completedPortion", m.completedPortion)
                    put("revisionDate", m.revisionDate)
                    put("mistakesCount", m.mistakesCount)
                    put("performance", m.performance)
                    put("teacherFeedback", m.teacherFeedback)
                    put("recordedBy", m.recordedBy)
                    put("createdAt", m.createdAt)
                })
            }
        })

        root.put("khatmulRecords", JSONArray().apply {
            khatmulRecords.forEach { k ->
                put(JSONObject().apply {
                    put("studentCode", k.studentCode)
                    put("studentName", k.studentName)
                    put("completionDate", k.completionDate)
                    put("supervisingTeacher", k.supervisingTeacher)
                    put("verificationStatus", k.verificationStatus)
                    put("certificateNumber", k.certificateNumber)
                    put("graduationNotes", k.graduationNotes)
                    put("verifiedBy", k.verifiedBy)
                    put("createdAt", k.createdAt)
                })
            }
        })

        root.put("exams", JSONArray().apply {
            exams.forEach { e ->
                put(JSONObject().apply {
                    put("title", e.title)
                    put("academicSession", e.academicSession)
                    put("examDateLabel", e.examDateLabel)
                    put("className", e.className)
                    put("subjectName", e.subjectName)
                    put("assignedTeacher", e.assignedTeacher)
                    put("maxScore", e.maxScore)
                    put("createdAt", e.createdAt)
                })
            }
        })

        root.put("examResults", JSONArray().apply {
            examResults.take(200).forEach { r ->
                put(JSONObject().apply {
                    put("examTitle", r.examTitle)
                    put("academicSession", r.academicSession)
                    put("studentCode", r.studentCode)
                    put("studentName", r.studentName)
                    put("className", r.className)
                    put("subjectName", r.subjectName)
                    put("score", r.score)
                    put("maxScore", r.maxScore)
                    put("gradeLetter", r.gradeLetter)
                    put("remark", r.remark)
                    put("teacherComment", r.teacherComment)
                    put("adminRemark", r.adminRemark)
                    put("approvalStatus", r.approvalStatus)
                    put("enteredBy", r.enteredBy)
                    put("createdAt", r.createdAt)
                })
            }
        })

        root.put("certificates", JSONArray().apply {
            certificates.forEach { c ->
                put(JSONObject().apply {
                    put("certificateNumber", c.certificateNumber)
                    put("studentCode", c.studentCode)
                    put("studentName", c.studentName)
                    put("title", c.title)
                    put("achievement", c.achievement)
                    put("completionDate", c.completionDate)
                    put("signedBy", c.signedBy)
                    put("createdAt", c.createdAt)
                })
            }
        })

        root.put("announcements", JSONArray().apply {
            announcements.take(100).forEach { a ->
                put(JSONObject().apply {
                    put("title", a.title)
                    put("body", a.body)
                    put("category", a.category)
                    put("imageUri", a.imageUri)
                    put("publishedBy", a.publishedBy)
                    put("publishedDateLabel", a.publishedDateLabel)
                    put("isPinned", a.isPinned)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("messages", JSONArray().apply {
            messages.take(100).forEach { m ->
                put(JSONObject().apply {
                    put("senderName", m.senderName)
                    put("senderRole", m.senderRole)
                    put("recipientRole", m.recipientRole)
                    put("subject", m.subject)
                    put("body", m.body)
                    put("studentCodeRef", m.studentCodeRef)
                    put("timestampLabel", m.timestampLabel)
                    put("createdAt", m.createdAt)
                })
            }
        })

        root.put("calendarEvents", JSONArray().apply {
            calendarEvents.forEach { ev ->
                put(JSONObject().apply {
                    put("title", ev.title)
                    put("eventType", ev.eventType)
                    put("dateLabel", ev.dateLabel)
                    put("hijriNote", ev.hijriNote)
                    put("description", ev.description)
                })
            }
        })

        root.put("timetableSlots", JSONArray().apply {
            timetableSlots.forEach { slot ->
                put(JSONObject().apply {
                    put("dayGroup", slot.dayGroup)
                    put("daysLabel", slot.daysLabel)
                    put("startTime", slot.startTime)
                    put("endTime", slot.endTime)
                    put("sessionTitle", slot.sessionTitle)
                    put("levelName", slot.levelName)
                    put("teacherName", slot.teacherName)
                    put("isMorningAttendanceOnly", slot.isMorningAttendanceOnly)
                })
            }
        })

        root.put("communityPosts", JSONArray().apply {
            communityPosts.take(300).forEach { p ->
                put(JSONObject().apply {
                    put("cloudDocId", p.cloudDocId)
                    put("authorUid", p.authorUid)
                    put("authorName", p.authorName)
                    put("authorRole", p.authorRole)
                    put("classTag", p.classTag)
                    put("postType", p.postType)
                    put("title", p.title)
                    put("caption", p.caption)
                    put("mediaUri", p.mediaUri)
                    put("mediaType", p.mediaType)
                    put("eventDateLabel", p.eventDateLabel)
                    put("likesCount", p.likesCount)
                    put("commentsCount", p.commentsCount)
                    put("sharesCount", p.sharesCount)
                    put("feedbackState", p.feedbackState)
                    put("createdDateLabel", p.createdDateLabel)
                    put("createdAt", p.createdAt)
                })
            }
        })

        root.put("studySubmissions", JSONArray().apply {
            studySubmissions.take(100).forEach { s ->
                put(JSONObject().apply {
                    put("cloudDocId", s.cloudDocId)
                    put("studentOwnerUid", s.studentOwnerUid)
                    put("studentCode", s.studentCode)
                    put("studentName", s.studentName)
                    put("className", s.className)
                    put("studyCategory", s.studyCategory)
                    put("surahOrTopic", s.surahOrTopic)
                    put("studentNotes", s.studentNotes)
                    put("mediaUri", s.mediaUri)
                    put("mediaType", s.mediaType)
                    put("status", s.status)
                    put("gradeScore", s.gradeScore)
                    put("teacherFeedback", s.teacherFeedback)
                    put("reviewedBy", s.reviewedBy)
                    put("submittedDateLabel", s.submittedDateLabel)
                    put("createdAt", s.createdAt)
                    put("updatedAt", s.updatedAt)
                })
            }
        })

        root.put("schoolDocuments", JSONArray().apply {
            schoolDocuments.take(80).forEach { d ->
                put(JSONObject().apply {
                    put("title", d.title)
                    put("category", d.category)
                    put("summary", d.summary)
                    put("contentBody", d.contentBody)
                    put("arabicExcerpt", d.arabicExcerpt)
                    put("shadeTheme", d.shadeTheme)
                    put("authorName", d.authorName)
                    put("publishedDateLabel", d.publishedDateLabel)
                    put("createdAt", d.createdAt)
                })
            }
        })

        return root.toString()
    }

    suspend fun restoreSnapshotJson(
        dao: SchoolDao,
        jsonStr: String,
        revokedRegistry: RevokedSessionRegistry? = null
    ): Result<Int> {
        if (jsonStr.isBlank() || jsonStr.trim() == "{}") return Result.success(0)
        return try {
            AppDatabase.ensureOfficialDefaultsSeeded(dao)
            val root = JSONObject(jsonStr)
            var restoredCount = 0

            root.optJSONObject("schoolConfig")?.let { c ->
                val current = dao.getSchoolConfigSync() ?: SchoolConfigEntity()
                dao.upsertSchoolConfig(
                    current.copy(
                        schoolName = c.optString("schoolName", current.schoolName),
                        organizationName = c.optString("organizationName", current.organizationName),
                        motto = c.optString("motto", current.motto),
                        introduction = c.optString("introduction", current.introduction),
                        mission = c.optString("mission", current.mission),
                        vision = c.optString("vision", current.vision),
                        address = c.optString("address", current.address),
                        phone = c.optString("phone", current.phone),
                        email = c.optString("email", current.email),
                        openingHours = c.optString("openingHours", current.openingHours),
                        academicYear = c.optString("academicYear", current.academicYear),
                        currencyCode = c.optString("currencyCode", current.currencyCode),
                        currencySymbol = c.optString("currencySymbol", current.currencySymbol),
                        admissionFeeNgn = c.optInt("admissionFeeNgn", current.admissionFeeNgn),
                        monthlyFeeNgn = c.optInt("monthlyFeeNgn", current.monthlyFeeNgn),
                        walimaSaukaFeeNgn = c.optInt("walimaSaukaFeeNgn", current.walimaSaukaFeeNgn),
                        annualFeeNgn = c.optInt("annualFeeNgn", current.annualFeeNgn),
                        khatmulFeeNgn = c.optInt("khatmulFeeNgn", current.khatmulFeeNgn),
                        khatmulFeePolicyApproved = c.optBoolean("khatmulFeePolicyApproved", current.khatmulFeePolicyApproved),
                        bankAccountName = c.optString("bankAccountName", current.bankAccountName),
                        bankAccountNumber = c.optString("bankAccountNumber", current.bankAccountNumber),
                        bankName = c.optString("bankName", current.bankName),
                        paymentWhatsappNumber = c.optString("paymentWhatsappNumber", current.paymentWhatsappNumber),
                        language = c.optString("language", current.language),
                        hijriCalendarEnabled = c.optBoolean("hijriCalendarEnabled", current.hijriCalendarEnabled),
                        requireTwoStepApprovalForCorrections = c.optBoolean(
                            "requireTwoStepApprovalForCorrections",
                            current.requireTwoStepApprovalForCorrections
                        )
                    )
                )
                restoredCount++
            }

            val existingBranches = dao.observeBranches().first().associateBy { it.code }.toMutableMap()
            root.optJSONArray("branches")?.forEachObject { b ->
                val code = b.optString("code")
                if (code.isNotBlank() && code !in existingBranches) {
                    val inserted = dao.insertBranch(
                        BranchEntity(
                            code = code,
                            name = b.optString("name"),
                            address = b.optString("address"),
                            phone = b.optString("phone"),
                            managerName = b.optString("managerName"),
                            isPrimary = b.optBoolean("isPrimary", false)
                        )
                    )
                    existingBranches[code] = BranchEntity(
                        id = inserted,
                        code = code,
                        name = b.optString("name"),
                        address = b.optString("address"),
                        phone = b.optString("phone"),
                        managerName = b.optString("managerName"),
                        isPrimary = b.optBoolean("isPrimary", false)
                    )
                    restoredCount++
                }
            }

            root.optJSONArray("users")?.forEachObject { u ->
                val email = u.optString("email").trim().lowercase(Locale.US)
                val schoolIdNo = u.optString("schoolIdNo").trim().uppercase(Locale.US)
                if (email.isBlank() && schoolIdNo.isBlank()) return@forEachObject
                val isOwner = email == SchoolRepository.OWNER_EMAIL ||
                    schoolIdNo == SchoolRepository.OWNER_ID ||
                    schoolIdNo == SchoolRepository.LEGACY_OWNER_ID ||
                    schoolIdNo == "OWNER-01"
                val connectedGoogle = u.optString("connectedGoogleEmail").trim().lowercase(Locale.US)
                val existing = (if (schoolIdNo.isNotBlank()) dao.getUserBySchoolIdNo(schoolIdNo) else null)
                    ?: (if (email.isNotBlank()) dao.getUserByEmail(email) else null)
                    ?: (if (isOwner) dao.getUserBySchoolIdNo(SchoolRepository.OWNER_ID) else null)
                if (!isOwner && revokedRegistry?.isUserRevoked(
                        schoolIdNo = schoolIdNo,
                        email = email,
                        connectedGoogleEmail = connectedGoogle,
                        userId = existing?.id?.toString().orEmpty()
                    ) == true
                ) {
                    if (existing != null) {
                        dao.deleteNonOwnerUser(existing.id, SchoolRepository.OWNER_EMAIL)
                    }
                    return@forEachObject
                }
                val snapshotHash = u.optString("passwordHash")
                val snapshotSalt = u.optString("salt")
                val snapshotHasRealHash = SchoolRepository.isRealPasswordHash(snapshotHash, snapshotSalt)
                val snapshotIsAwaiting = snapshotHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS
                if (existing == null) {
                    val resolvedHash = when {
                        isOwner -> SchoolRepository.OWNER_FIXED_PASSWORD_HASH
                        snapshotHasRealHash -> snapshotHash
                        snapshotIsAwaiting -> SchoolRepository.AWAITING_OWNER_CREDENTIALS
                        else -> "OWNER_REGISTERED"
                    }
                    val resolvedSalt = when {
                        isOwner -> SchoolRepository.OWNER_FIXED_PASSWORD_SALT
                        snapshotHasRealHash -> snapshotSalt
                        snapshotIsAwaiting -> ""
                        else -> "PENDING_RESET"
                    }
                    dao.insertUser(
                        UserAccountEntity(
                            fullName = u.optString("fullName", "User"),
                            email = email.ifBlank { "${schoolIdNo.lowercase(Locale.US)}@member.darulhikam.local" },
                            phone = u.optString("phone"),
                            passwordHash = resolvedHash,
                            salt = resolvedSalt,
                            role = if (isOwner) UserRole.SUPER_ADMIN.name else u.optString("role", UserRole.STUDENT.name),
                            branchId = u.optLong("branchId", 1L),
                            linkedStudentCodesCsv = u.optString("linkedStudentCodesCsv"),
                            optionalExternalId = if (isOwner) SchoolRepository.OWNER_ID else u.optString("optionalExternalId"),
                            schoolIdNo = if (isOwner) SchoolRepository.OWNER_ID else schoolIdNo,
                            gender = u.optString("gender"),
                            dateOfBirth = u.optString("dateOfBirth"),
                            homeAddress = u.optString("homeAddress"),
                            classOrDepartment = u.optString("classOrDepartment"),
                            boundDeviceId = u.optString("boundDeviceId"),
                            connectedGoogleEmail = u.optString("connectedGoogleEmail"),
                            connectedFacebookId = u.optString("connectedFacebookId"),
                            delegatedPermissionsCsv = if (isOwner) DelegatedPermission.toCsv(DelegatedPermission.entries) else u.optString("delegatedPermissionsCsv"),
                            canViewReports = if (isOwner) true else u.optBoolean("canViewReports", false),
                            canEditRecords = if (isOwner) true else u.optBoolean("canEditRecords", false),
                            canApproveRecords = if (isOwner) true else u.optBoolean("canApproveRecords", false),
                            canDeleteRecords = if (isOwner) true else u.optBoolean("canDeleteRecords", false),
                            isActive = if (isOwner) true else u.optBoolean("isActive", true),
                            isOwnerApproved = if (isOwner) true else u.optBoolean("isOwnerApproved", false)
                        )
                    )
                    restoredCount++
                } else {
                    val existingHasRealHash = SchoolRepository.isRealPasswordHash(existing.passwordHash, existing.salt)
                    val nextHash = when {
                        isOwner -> SchoolRepository.OWNER_FIXED_PASSWORD_HASH
                        existingHasRealHash -> existing.passwordHash
                        snapshotHasRealHash -> snapshotHash
                        else -> existing.passwordHash
                    }
                    val nextSalt = when {
                        isOwner -> SchoolRepository.OWNER_FIXED_PASSWORD_SALT
                        existingHasRealHash -> existing.salt
                        snapshotHasRealHash -> snapshotSalt
                        else -> existing.salt
                    }
                    dao.updateUser(
                        existing.copy(
                            fullName = u.optString("fullName", existing.fullName),
                            phone = u.optString("phone", existing.phone).ifBlank { existing.phone },
                            role = if (isOwner) UserRole.SUPER_ADMIN.name else u.optString("role", existing.role),
                            linkedStudentCodesCsv = u.optString("linkedStudentCodesCsv", existing.linkedStudentCodesCsv),
                            optionalExternalId = if (isOwner) SchoolRepository.OWNER_ID else u.optString("optionalExternalId", existing.optionalExternalId).ifBlank { existing.optionalExternalId },
                            schoolIdNo = if (isOwner) SchoolRepository.OWNER_ID else schoolIdNo.ifBlank { existing.schoolIdNo },
                            passwordHash = nextHash,
                            salt = nextSalt,
                            boundDeviceId = existing.boundDeviceId.ifBlank { u.optString("boundDeviceId") },
                            gender = u.optString("gender", existing.gender).ifBlank { existing.gender },
                            dateOfBirth = u.optString("dateOfBirth", existing.dateOfBirth).ifBlank { existing.dateOfBirth },
                            homeAddress = u.optString("homeAddress", existing.homeAddress).ifBlank { existing.homeAddress },
                            classOrDepartment = u.optString("classOrDepartment", existing.classOrDepartment).ifBlank { existing.classOrDepartment },
                            connectedGoogleEmail = u.optString("connectedGoogleEmail", existing.connectedGoogleEmail).ifBlank { existing.connectedGoogleEmail },
                            connectedFacebookId = u.optString("connectedFacebookId", existing.connectedFacebookId).ifBlank { existing.connectedFacebookId },
                            delegatedPermissionsCsv = if (isOwner) DelegatedPermission.toCsv(DelegatedPermission.entries) else u.optString("delegatedPermissionsCsv", existing.delegatedPermissionsCsv),
                            canViewReports = if (isOwner) true else u.optBoolean("canViewReports", existing.canViewReports),
                            canEditRecords = if (isOwner) true else u.optBoolean("canEditRecords", existing.canEditRecords),
                            canApproveRecords = if (isOwner) true else u.optBoolean("canApproveRecords", existing.canApproveRecords),
                            canDeleteRecords = if (isOwner) true else u.optBoolean("canDeleteRecords", existing.canDeleteRecords),
                            isActive = if (isOwner) true else existing.isActive || u.optBoolean("isActive", existing.isActive),
                            isOwnerApproved = if (isOwner) true else existing.isOwnerApproved || u.optBoolean("isOwnerApproved", existing.isOwnerApproved)
                        )
                    )
                }
            }

            val classesByName = dao.observeClasses().first().associateBy { it.name }.toMutableMap()
            root.optJSONArray("classes")?.forEachObject { c ->
                val name = c.optString("name")
                if (name.isNotBlank() && name !in classesByName) {
                    val inserted = dao.insertClass(
                        SchoolClassEntity(
                            name = name,
                            levelId = c.optLong("levelId", 1L),
                            levelName = c.optString("levelName"),
                            branchId = c.optLong("branchId", 1L),
                            teacherId = c.optLong("teacherId", 0L),
                            teacherName = c.optString("teacherName", "Unassigned"),
                            academicSession = c.optString("academicSession"),
                            capacity = c.optInt("capacity", 30)
                        )
                    )
                    classesByName[name] = SchoolClassEntity(
                        id = inserted,
                        name = name,
                        levelId = c.optLong("levelId", 1L),
                        levelName = c.optString("levelName"),
                        branchId = c.optLong("branchId", 1L),
                        teacherId = c.optLong("teacherId", 0L),
                        teacherName = c.optString("teacherName", "Unassigned"),
                        academicSession = c.optString("academicSession"),
                        capacity = c.optInt("capacity", 30)
                    )
                    restoredCount++
                }
            }

            val existingSubjects = dao.observeSubjects().first().map { "${it.code}|${it.className}" }.toHashSet()
            root.optJSONArray("subjects")?.forEachObject { s ->
                val key = "${s.optString("code")}|${s.optString("className")}"
                if (existingSubjects.add(key)) {
                    dao.insertSubject(
                        SubjectEntity(
                            name = s.optString("name"),
                            code = s.optString("code"),
                            category = s.optString("category"),
                            classId = classesByName[s.optString("className")]?.id ?: s.optLong("classId", 0L),
                            className = s.optString("className", "All Classes"),
                            teacherId = s.optLong("teacherId", 0L),
                            teacherName = s.optString("teacherName", "Unassigned"),
                            maxScore = s.optInt("maxScore", 100)
                        )
                    )
                    restoredCount++
                }
            }

            val existingTeachers = dao.observeTeachers().first().map { "${it.fullName}|${it.phone}" }.toHashSet()
            root.optJSONArray("teachers")?.forEachObject { t ->
                val key = "${t.optString("fullName")}|${t.optString("phone")}"
                if (existingTeachers.add(key)) {
                    dao.insertTeacher(
                        TeacherEntity(
                            fullName = t.optString("fullName"),
                            phone = t.optString("phone"),
                            email = t.optString("email"),
                            photoUri = t.optString("photoUri"),
                            qualifications = t.optString("qualifications"),
                            branchId = t.optLong("branchId", 1L),
                            assignedClassesSummary = t.optString("assignedClassesSummary"),
                            assignedSubjectsSummary = t.optString("assignedSubjectsSummary"),
                            assignedLevelsSummary = t.optString("assignedLevelsSummary"),
                            employmentStatus = t.optString("employmentStatus", EmploymentStatus.ACTIVE.name),
                            joinedDate = t.optString("joinedDate")
                        )
                    )
                    restoredCount++
                }
            }

            val existingStaff = dao.observeStaff().first().map { "${it.fullName}|${it.jobTitle}" }.toHashSet()
            root.optJSONArray("staff")?.forEachObject { st ->
                val key = "${st.optString("fullName")}|${st.optString("jobTitle")}"
                if (existingStaff.add(key)) {
                    dao.insertStaff(
                        StaffEntity(
                            fullName = st.optString("fullName"),
                            jobTitle = st.optString("jobTitle"),
                            department = st.optString("department"),
                            phone = st.optString("phone"),
                            email = st.optString("email"),
                            responsibilities = st.optString("responsibilities"),
                            assignedPermissions = st.optString("assignedPermissions"),
                            employmentStatus = st.optString("employmentStatus", EmploymentStatus.ACTIVE.name),
                            branchId = st.optLong("branchId", 1L),
                            joinedDate = st.optString("joinedDate")
                        )
                    )
                    restoredCount++
                }
            }

            val studentIdByCode = dao.observeStudents().first().associate { it.studentCode to it.id }.toMutableMap()
            root.optJSONArray("students")?.forEachObject { s ->
                val code = s.optString("studentCode")
                if (code.isNotBlank() && code !in studentIdByCode) {
                    val newId = dao.insertStudent(
                        StudentEntity(
                            studentCode = code,
                            fullName = s.optString("fullName"),
                            dateOfBirth = s.optString("dateOfBirth"),
                            gender = s.optString("gender"),
                            photoUri = s.optString("photoUri"),
                            homeAddress = s.optString("homeAddress"),
                            parentName = s.optString("parentName"),
                            parentPhone = s.optString("parentPhone"),
                            parentEmail = s.optString("parentEmail"),
                            emergencyContact = s.optString("emergencyContact"),
                            previousExperience = s.optString("previousExperience"),
                            learningLevelId = s.optLong("learningLevelId", 1L),
                            learningLevelName = s.optString("learningLevelName"),
                            classId = classesByName[s.optString("className")]?.id ?: s.optLong("classId", 0L),
                            className = s.optString("className", "Unassigned"),
                            branchId = s.optLong("branchId", 1L),
                            branchName = s.optString("branchName", "Main Campus"),
                            admissionYear = s.optInt("admissionYear", 2026),
                            admissionDate = s.optString("admissionDate"),
                            status = s.optString("status", StudentStatus.ACTIVE.name),
                            arrearsBalanceNgn = s.optInt("arrearsBalanceNgn", 0),
                            createdAt = s.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    studentIdByCode[code] = newId
                    restoredCount++
                }
            }

            val existingAdmissions = dao.observeAdmissions().first()
                .map { "${it.fullName}|${it.appliedDate}|${it.parentPhone}" }.toHashSet()
            root.optJSONArray("admissions")?.forEachObject { a ->
                val key = "${a.optString("fullName")}|${a.optString("appliedDate")}|${a.optString("parentPhone")}"
                if (existingAdmissions.add(key)) {
                    dao.insertAdmission(
                        AdmissionApplicationEntity(
                            fullName = a.optString("fullName"),
                            dateOfBirth = a.optString("dateOfBirth"),
                            gender = a.optString("gender"),
                            photoUri = a.optString("photoUri"),
                            homeAddress = a.optString("homeAddress"),
                            parentName = a.optString("parentName"),
                            parentPhone = a.optString("parentPhone"),
                            parentEmail = a.optString("parentEmail"),
                            emergencyContact = a.optString("emergencyContact"),
                            previousExperience = a.optString("previousExperience"),
                            requestedLevelId = a.optLong("requestedLevelId", 1L),
                            requestedLevelName = a.optString("requestedLevelName"),
                            branchId = a.optLong("branchId", 1L),
                            appliedDate = a.optString("appliedDate"),
                            status = a.optString("status", AdmissionStatus.PENDING.name),
                            reviewedBy = a.optString("reviewedBy"),
                            reviewNotes = a.optString("reviewNotes"),
                            assignedStudentCode = a.optString("assignedStudentCode"),
                            createdAt = a.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingMovements = dao.observeStudentMovements().first()
                .map { "${it.studentCode}|${it.movementType}|${it.effectiveDate}|${it.toValue}" }.toHashSet()
            root.optJSONArray("movements")?.forEachObject { m ->
                val code = m.optString("studentCode")
                val key = "$code|${m.optString("movementType")}|${m.optString("effectiveDate")}|${m.optString("toValue")}"
                if (existingMovements.add(key)) {
                    dao.insertStudentMovement(
                        StudentMovementEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = m.optString("studentName"),
                            movementType = m.optString("movementType"),
                            fromValue = m.optString("fromValue"),
                            toValue = m.optString("toValue"),
                            effectiveDate = m.optString("effectiveDate"),
                            notes = m.optString("notes"),
                            authorizedBy = m.optString("authorizedBy"),
                            createdAt = m.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val paymentIdByReceipt = dao.observePayments().first().associate { it.receiptNumber to it.id }.toMutableMap()
            root.optJSONArray("payments")?.forEachObject { p ->
                val receipt = p.optString("receiptNumber")
                val code = p.optString("studentCode")
                if (receipt.isNotBlank() && receipt !in paymentIdByReceipt) {
                    val newId = dao.insertPayment(
                        FeePaymentEntity(
                            receiptNumber = receipt,
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = p.optString("studentName"),
                            feeType = p.optString("feeType"),
                            feePeriodKey = p.optString("feePeriodKey"),
                            amountNgn = p.optInt("amountNgn", 0),
                            academicYear = p.optString("academicYear"),
                            paymentDateLabel = p.optString("paymentDateLabel"),
                            receivingOfficer = p.optString("receivingOfficer"),
                            branchId = p.optLong("branchId", 1L),
                            isCorrected = p.optBoolean("isCorrected", false),
                            correctionSummary = p.optString("correctionSummary"),
                            createdAt = p.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    paymentIdByReceipt[receipt] = newId
                    restoredCount++
                }
            }

            val existingCorrections = dao.observeFeeCorrections().first()
                .map { "${it.receiptNumber}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("feeCorrections")?.forEachObject { fc ->
                val receipt = fc.optString("receiptNumber")
                val createdAt = fc.optLong("createdAt", 0L)
                if (existingCorrections.add("$receipt|$createdAt")) {
                    dao.insertFeeCorrection(
                        FeeCorrectionEntity(
                            paymentId = paymentIdByReceipt[receipt] ?: 0L,
                            receiptNumber = receipt,
                            studentCode = fc.optString("studentCode"),
                            originalAmountNgn = fc.optInt("originalAmountNgn", 0),
                            correctedAmountNgn = fc.optInt("correctedAmountNgn", 0),
                            reason = fc.optString("reason"),
                            authorizedBy = fc.optString("authorizedBy"),
                            createdAt = createdAt
                        )
                    )
                    restoredCount++
                }
            }

            val existingAttendance = dao.observeAttendanceRecords().first()
                .map { "${it.studentCode}|${it.dateLabel}" }.toHashSet()
            root.optJSONArray("attendance")?.forEachObject { a ->
                val code = a.optString("studentCode")
                val dateLabel = a.optString("dateLabel")
                if (existingAttendance.add("$code|$dateLabel")) {
                    dao.insertAttendance(
                        AttendanceRecordEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = a.optString("studentName"),
                            classId = classesByName[a.optString("className")]?.id ?: a.optLong("classId", 0L),
                            className = a.optString("className"),
                            dateLabel = dateLabel,
                            status = a.optString("status"),
                            remarks = a.optString("remarks"),
                            markedBy = a.optString("markedBy"),
                            createdAt = a.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingReading = dao.observeReadingLogs().first()
                .map { "${it.studentCode}|${it.surahName}|${it.readingDate}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("readingLogs")?.forEachObject { r ->
                val code = r.optString("studentCode")
                val key = "$code|${r.optString("surahName")}|${r.optString("readingDate")}|${r.optLong("createdAt", 0L)}"
                if (existingReading.add(key)) {
                    dao.insertReadingLog(
                        QuranReadingLogEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = r.optString("studentName"),
                            surahName = r.optString("surahName"),
                            ayahRange = r.optString("ayahRange"),
                            pageNumber = r.optInt("pageNumber", 1),
                            juzNumber = r.optInt("juzNumber", 1),
                            readingDate = r.optString("readingDate"),
                            quality = r.optString("quality"),
                            teacherComments = r.optString("teacherComments"),
                            recordedBy = r.optString("recordedBy"),
                            createdAt = r.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingHifz = dao.observeHifzRecords().first()
                .map { "${it.studentCode}|${it.surahName}|${it.memorizationDate}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("hifzRecords")?.forEachObject { h ->
                val code = h.optString("studentCode")
                val key = "$code|${h.optString("surahName")}|${h.optString("memorizationDate")}|${h.optLong("createdAt", 0L)}"
                if (existingHifz.add(key)) {
                    dao.insertHifzRecord(
                        HifzRecordEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = h.optString("studentName"),
                            surahName = h.optString("surahName"),
                            ayahRange = h.optString("ayahRange"),
                            juzNumber = h.optInt("juzNumber", 1),
                            memorizationDate = h.optString("memorizationDate"),
                            teacherAssessment = h.optString("teacherAssessment"),
                            revisionStatus = h.optString("revisionStatus"),
                            recordedBy = h.optString("recordedBy"),
                            createdAt = h.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingMurajaah = dao.observeMurajaahLogs().first()
                .map { "${it.studentCode}|${it.assignedPortion}|${it.revisionDate}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("murajaahLogs")?.forEachObject { m ->
                val code = m.optString("studentCode")
                val key = "$code|${m.optString("assignedPortion")}|${m.optString("revisionDate")}|${m.optLong("createdAt", 0L)}"
                if (existingMurajaah.add(key)) {
                    dao.insertMurajaahLog(
                        MurajaahLogEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = m.optString("studentName"),
                            assignedPortion = m.optString("assignedPortion"),
                            completedPortion = m.optString("completedPortion"),
                            revisionDate = m.optString("revisionDate"),
                            mistakesCount = m.optInt("mistakesCount", 0),
                            performance = m.optString("performance"),
                            teacherFeedback = m.optString("teacherFeedback"),
                            recordedBy = m.optString("recordedBy"),
                            createdAt = m.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingKhatmul = dao.observeKhatmulRecords().first()
                .map { "${it.studentCode}|${it.certificateNumber}" }.toHashSet()
            root.optJSONArray("khatmulRecords")?.forEachObject { k ->
                val code = k.optString("studentCode")
                val certNo = k.optString("certificateNumber")
                if (existingKhatmul.add("$code|$certNo")) {
                    dao.insertKhatmulRecord(
                        KhatmulRecordEntity(
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = k.optString("studentName"),
                            completionDate = k.optString("completionDate"),
                            supervisingTeacher = k.optString("supervisingTeacher"),
                            verificationStatus = k.optString("verificationStatus"),
                            certificateNumber = certNo,
                            graduationNotes = k.optString("graduationNotes"),
                            verifiedBy = k.optString("verifiedBy"),
                            createdAt = k.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val examsByTitle = dao.observeExams().first().associateBy { "${it.title}|${it.className}|${it.subjectName}" }.toMutableMap()
            root.optJSONArray("exams")?.forEachObject { e ->
                val key = "${e.optString("title")}|${e.optString("className")}|${e.optString("subjectName")}"
                if (key !in examsByTitle) {
                    val entity = ExamEntity(
                        title = e.optString("title"),
                        academicSession = e.optString("academicSession"),
                        examDateLabel = e.optString("examDateLabel"),
                        classId = classesByName[e.optString("className")]?.id ?: 0L,
                        className = e.optString("className"),
                        subjectId = 0L,
                        subjectName = e.optString("subjectName"),
                        assignedTeacher = e.optString("assignedTeacher"),
                        maxScore = e.optInt("maxScore", 100),
                        createdAt = e.optLong("createdAt", System.currentTimeMillis())
                    )
                    val id = dao.insertExam(entity)
                    examsByTitle[key] = entity.copy(id = id)
                    restoredCount++
                }
            }

            val existingResults = dao.observeExamResults().first()
                .map { "${it.examTitle}|${it.studentCode}|${it.subjectName}" }.toHashSet()
            root.optJSONArray("examResults")?.forEachObject { r ->
                val code = r.optString("studentCode")
                val key = "${r.optString("examTitle")}|$code|${r.optString("subjectName")}"
                if (existingResults.add(key)) {
                    val examId = examsByTitle["${r.optString("examTitle")}|${r.optString("className")}|${r.optString("subjectName")}"]?.id ?: 0L
                    dao.insertExamResult(
                        ExamResultEntity(
                            examId = examId,
                            examTitle = r.optString("examTitle"),
                            academicSession = r.optString("academicSession"),
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = r.optString("studentName"),
                            className = r.optString("className"),
                            subjectName = r.optString("subjectName"),
                            score = r.optInt("score", 0),
                            maxScore = r.optInt("maxScore", 100),
                            gradeLetter = r.optString("gradeLetter"),
                            remark = r.optString("remark"),
                            teacherComment = r.optString("teacherComment"),
                            adminRemark = r.optString("adminRemark"),
                            approvalStatus = r.optString("approvalStatus", ApprovalStatus.DRAFT.name),
                            enteredBy = r.optString("enteredBy"),
                            createdAt = r.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingCerts = dao.observeCertificates().first().map { it.certificateNumber }.toHashSet()
            root.optJSONArray("certificates")?.forEachObject { c ->
                val certNo = c.optString("certificateNumber")
                val code = c.optString("studentCode")
                if (certNo.isNotBlank() && existingCerts.add(certNo)) {
                    dao.insertCertificate(
                        CertificateEntity(
                            certificateNumber = certNo,
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = c.optString("studentName"),
                            title = c.optString("title"),
                            achievement = c.optString("achievement"),
                            completionDate = c.optString("completionDate"),
                            signedBy = c.optString("signedBy"),
                            createdAt = c.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingAnnouncements = dao.observeAnnouncements().first()
                .map { "${it.title}|${it.publishedDateLabel}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("announcements")?.forEachObject { a ->
                val key = "${a.optString("title")}|${a.optString("publishedDateLabel")}|${a.optLong("createdAt", 0L)}"
                if (existingAnnouncements.add(key)) {
                    dao.insertAnnouncement(
                        AnnouncementEntity(
                            title = a.optString("title"),
                            body = a.optString("body"),
                            category = a.optString("category"),
                            imageUri = a.optString("imageUri"),
                            publishedBy = a.optString("publishedBy"),
                            publishedDateLabel = a.optString("publishedDateLabel"),
                            isPinned = a.optBoolean("isPinned", false),
                            createdAt = a.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingMessages = dao.observeMessages().first()
                .map { "${it.senderName}|${it.subject}|${it.timestampLabel}|${it.createdAt}" }.toHashSet()
            root.optJSONArray("messages")?.forEachObject { m ->
                val key = "${m.optString("senderName")}|${m.optString("subject")}|${m.optString("timestampLabel")}|${m.optLong("createdAt", 0L)}"
                if (existingMessages.add(key)) {
                    dao.insertMessage(
                        SchoolMessageEntity(
                            senderName = m.optString("senderName"),
                            senderRole = m.optString("senderRole"),
                            recipientRole = m.optString("recipientRole"),
                            subject = m.optString("subject"),
                            body = m.optString("body"),
                            studentCodeRef = m.optString("studentCodeRef"),
                            timestampLabel = m.optString("timestampLabel"),
                            createdAt = m.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingEvents = dao.observeCalendarEvents().first()
                .map { "${it.title}|${it.dateLabel}" }.toHashSet()
            root.optJSONArray("calendarEvents")?.forEachObject { ev ->
                val key = "${ev.optString("title")}|${ev.optString("dateLabel")}"
                if (existingEvents.add(key)) {
                    dao.insertCalendarEvent(
                        CalendarEventEntity(
                            title = ev.optString("title"),
                            eventType = ev.optString("eventType"),
                            dateLabel = ev.optString("dateLabel"),
                            hijriNote = ev.optString("hijriNote"),
                            description = ev.optString("description")
                        )
                    )
                    restoredCount++
                }
            }

            val existingTimetable = dao.observeTimetable().first()
                .map { "${it.dayGroup}|${it.daysLabel}|${it.startTime}|${it.endTime}|${it.sessionTitle}" }
                .toHashSet()
            root.optJSONArray("timetableSlots")?.forEachObject { s ->
                val key = "${s.optString("dayGroup")}|${s.optString("daysLabel")}|${s.optString("startTime")}|${s.optString("endTime")}|${s.optString("sessionTitle")}"
                if (existingTimetable.add(key)) {
                    dao.insertTimetableSlot(
                        TimetableSlotEntity(
                            dayGroup = s.optString("dayGroup"),
                            daysLabel = s.optString("daysLabel"),
                            startTime = s.optString("startTime"),
                            endTime = s.optString("endTime"),
                            sessionTitle = s.optString("sessionTitle"),
                            levelName = s.optString("levelName"),
                            teacherName = s.optString("teacherName"),
                            isMorningAttendanceOnly = s.optBoolean("isMorningAttendanceOnly", false)
                        )
                    )
                    restoredCount++
                }
            }

            val existingPosts = dao.observeCommunityPosts().first()
                .map { it.cloudDocId.ifBlank { "${it.title}|${it.createdDateLabel}" } }.toHashSet()
            root.optJSONArray("communityPosts")?.forEachObject { p ->
                val docId = p.optString("cloudDocId")
                val key = docId.ifBlank { "${p.optString("title")}|${p.optString("createdDateLabel")}" }
                if (existingPosts.add(key)) {
                    dao.insertCommunityPost(
                        CommunityPostEntity(
                            cloudDocId = docId,
                            authorUid = p.optString("authorUid"),
                            authorName = p.optString("authorName"),
                            authorRole = p.optString("authorRole"),
                            classTag = p.optString("classTag"),
                            postType = p.optString("postType"),
                            title = p.optString("title"),
                            caption = p.optString("caption"),
                            mediaUri = p.optString("mediaUri"),
                            mediaType = p.optString("mediaType"),
                            eventDateLabel = p.optString("eventDateLabel"),
                            likesCount = p.optInt("likesCount", 0),
                            commentsCount = p.optInt("commentsCount", 0),
                            sharesCount = p.optInt("sharesCount", 0),
                            feedbackState = p.optString("feedbackState"),
                            createdDateLabel = p.optString("createdDateLabel"),
                            createdAt = p.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingSubs = dao.observeStudySubmissions().first()
                .map { it.cloudDocId.ifBlank { "${it.studentCode}|${it.surahOrTopic}|${it.createdAt}" } }.toHashSet()
            root.optJSONArray("studySubmissions")?.forEachObject { s ->
                val docId = s.optString("cloudDocId")
                val code = s.optString("studentCode")
                val key = docId.ifBlank { "$code|${s.optString("surahOrTopic")}|${s.optLong("createdAt", 0L)}" }
                if (existingSubs.add(key)) {
                    dao.insertStudySubmission(
                        StudySubmissionEntity(
                            cloudDocId = docId,
                            studentOwnerUid = s.optString("studentOwnerUid"),
                            studentId = studentIdByCode[code] ?: 0L,
                            studentCode = code,
                            studentName = s.optString("studentName"),
                            classId = classesByName[s.optString("className")]?.id ?: 0L,
                            className = s.optString("className"),
                            studyCategory = s.optString("studyCategory"),
                            surahOrTopic = s.optString("surahOrTopic"),
                            studentNotes = s.optString("studentNotes"),
                            mediaUri = s.optString("mediaUri"),
                            mediaType = s.optString("mediaType"),
                            status = s.optString("status"),
                            gradeScore = s.optInt("gradeScore", 0),
                            teacherFeedback = s.optString("teacherFeedback"),
                            reviewedBy = s.optString("reviewedBy"),
                            submittedDateLabel = s.optString("submittedDateLabel"),
                            createdAt = s.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = s.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            val existingDocs = dao.observeDocuments().first()
                .map { "${it.title}|${it.category}" }.toHashSet()
            root.optJSONArray("schoolDocuments")?.forEachObject { d ->
                val key = "${d.optString("title")}|${d.optString("category")}"
                if (existingDocs.add(key)) {
                    dao.insertDocument(
                        SchoolDocumentEntity(
                            title = d.optString("title"),
                            category = d.optString("category", DocumentCategory.HANDBOOK.name),
                            summary = d.optString("summary"),
                            contentBody = d.optString("contentBody"),
                            arabicExcerpt = d.optString("arabicExcerpt"),
                            shadeTheme = d.optString("shadeTheme", ReaderShade.PARCHMENT.name),
                            authorName = d.optString("authorName", "DARUL HIKAM01 Owner"),
                            publishedDateLabel = d.optString("publishedDateLabel", "Official"),
                            createdAt = d.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredCount++
                }
            }

            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private inline fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) {
            optJSONObject(i)?.let(block)
        }
    }
}
