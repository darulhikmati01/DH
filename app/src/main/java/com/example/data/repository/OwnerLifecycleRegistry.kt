package com.example.data.repository

import com.example.data.model.AnnouncementEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.SchoolClassEntity
import com.example.data.model.StaffEntity
import com.example.data.model.StudentEntity
import com.example.data.model.TeacherEntity
import com.example.data.model.UserAccountEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class OwnerUserLifecycle(val labelEn: String, val labelHa: String, val labelAr: String) {
    ACTIVE("Active", "Yana Aiki", "نشط"),
    BLOCKED("Blocked", "An Toshe", "محظور"),
    ARCHIVED("Archived", "An Ajiye", "مؤرشف"),
    TRASHED("Trashed", "Kwandon Shara", "في سلة المهملات");

    companion object {
        fun fromNameOrDefault(raw: String?): OwnerUserLifecycle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

enum class OwnerManagedEntityType(val label: String) {
    USER("User"),
    STUDENT("Student"),
    TEACHER("Teacher"),
    STAFF("Staff"),
    CLASS("Class"),
    POST("Post"),
    ANNOUNCEMENT("Announcement");

    companion object {
        fun fromNameOrNull(raw: String?): OwnerManagedEntityType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class OwnerTrashRecord(
    val trashId: String = UUID.randomUUID().toString(),
    val entityType: String,
    val refId: String,
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val linkedDeviceIdsCsv: String = "",
    val deletedAt: Long = System.currentTimeMillis(),
    val deletedBy: String = ""
) {
    val managedType: OwnerManagedEntityType?
        get() = OwnerManagedEntityType.fromNameOrNull(entityType)

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("trashId", trashId)
        put("entityType", entityType)
        put("refId", refId)
        put("title", title)
        put("subtitle", subtitle)
        put("payloadJson", payloadJson)
        put("linkedDeviceIdsCsv", linkedDeviceIdsCsv)
        put("deletedAt", deletedAt)
        put("deletedBy", deletedBy)
    }

    companion object {
        fun listToJson(list: List<OwnerTrashRecord>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(json: String?): List<OwnerTrashRecord> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                val out = mutableListOf<OwnerTrashRecord>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("trashId")
                    if (id.isBlank()) continue
                    out.add(
                        OwnerTrashRecord(
                            trashId = id,
                            entityType = o.optString("entityType"),
                            refId = o.optString("refId"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            payloadJson = o.optString("payloadJson"),
                            linkedDeviceIdsCsv = o.optString("linkedDeviceIdsCsv"),
                            deletedAt = o.optLong("deletedAt", 0L),
                            deletedBy = o.optString("deletedBy")
                        )
                    )
                }
                out.sortedByDescending { it.deletedAt }
            }.getOrDefault(emptyList())
        }
    }
}

data class OwnerArchiveRecord(
    val archiveId: String = UUID.randomUUID().toString(),
    val entityType: String,
    val refId: String,
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val archivedAt: Long = System.currentTimeMillis(),
    val archivedBy: String = ""
) {
    val managedType: OwnerManagedEntityType?
        get() = OwnerManagedEntityType.fromNameOrNull(entityType)

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("archiveId", archiveId)
        put("entityType", entityType)
        put("refId", refId)
        put("title", title)
        put("subtitle", subtitle)
        put("payloadJson", payloadJson)
        put("archivedAt", archivedAt)
        put("archivedBy", archivedBy)
    }

    companion object {
        fun listToJson(list: List<OwnerArchiveRecord>): String = JSONArray().apply {
            list.forEach { put(it.toJsonObject()) }
        }.toString()

        fun listFromJson(json: String?): List<OwnerArchiveRecord> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                val out = mutableListOf<OwnerArchiveRecord>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("archiveId")
                    if (id.isBlank()) continue
                    out.add(
                        OwnerArchiveRecord(
                            archiveId = id,
                            entityType = o.optString("entityType"),
                            refId = o.optString("refId"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            payloadJson = o.optString("payloadJson"),
                            archivedAt = o.optLong("archivedAt", 0L),
                            archivedBy = o.optString("archivedBy")
                        )
                    )
                }
                out.sortedByDescending { it.archivedAt }
            }.getOrDefault(emptyList())
        }
    }
}

object OwnerUserLifecycleCodec {
    fun keyFor(user: UserAccountEntity): String =
        normalizeKey(user.schoolIdNo.ifBlank { user.email })

    fun normalizeKey(raw: String): String =
        raw.trim().uppercase(Locale.US)

    fun mapFromJson(json: String?): Map<String, OwnerUserLifecycle> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val out = LinkedHashMap<String, OwnerUserLifecycle>()
            val iter = obj.keys()
            while (iter.hasNext()) {
                val k = normalizeKey(iter.next())
                if (k.isNotBlank()) {
                    out[k] = OwnerUserLifecycle.fromNameOrDefault(obj.optString(k))
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun mapToJson(map: Map<String, OwnerUserLifecycle>): String = JSONObject().apply {
        map.toSortedMap().forEach { (k, v) -> put(normalizeKey(k), v.name) }
    }.toString()

    fun setState(json: String?, keys: Collection<String>, state: OwnerUserLifecycle): String {
        val map = LinkedHashMap(mapFromJson(json))
        keys.map { normalizeKey(it) }.filter { it.isNotBlank() }.forEach { key ->
            if (state == OwnerUserLifecycle.ACTIVE) map.remove(key) else map[key] = state
        }
        return mapToJson(map)
    }

    fun resolveEffectiveState(
        user: UserAccountEntity,
        lifecycleMap: Map<String, OwnerUserLifecycle>,
        revokedRegistry: RevokedSessionRegistry
    ): OwnerUserLifecycle {
        if (user.isSingleOwnerAccount()) return OwnerUserLifecycle.ACTIVE
        val idKey = normalizeKey(user.schoolIdNo)
        val emailKey = normalizeKey(user.email)
        val mapped = lifecycleMap[idKey] ?: lifecycleMap[emailKey]
        if (mapped == OwnerUserLifecycle.TRASHED) return OwnerUserLifecycle.TRASHED
        if (mapped == OwnerUserLifecycle.ARCHIVED) return OwnerUserLifecycle.ARCHIVED
        if (mapped == OwnerUserLifecycle.BLOCKED) return OwnerUserLifecycle.BLOCKED
        if (revokedRegistry.isUserRevoked(user.schoolIdNo, user.email, user.connectedGoogleEmail, user.id.toString())) {
            return OwnerUserLifecycle.BLOCKED
        }
        if (!user.isActive) return OwnerUserLifecycle.BLOCKED
        return OwnerUserLifecycle.ACTIVE
    }
}

object OwnerEntitySnapshotCodec {
    fun encodeUser(u: UserAccountEntity): String = JSONObject().apply {
        put("id", u.id)
        put("fullName", u.fullName)
        put("email", u.email)
        put("phone", u.phone)
        put("passwordHash", u.passwordHash)
        put("salt", u.salt)
        put("role", u.role)
        put("branchId", u.branchId)
        put("linkedStudentCodesCsv", u.linkedStudentCodesCsv)
        put("optionalExternalId", u.optionalExternalId)
        put("canViewReports", u.canViewReports)
        put("canEditRecords", u.canEditRecords)
        put("canApproveRecords", u.canApproveRecords)
        put("canDeleteRecords", u.canDeleteRecords)
        put("isActive", u.isActive)
        put("isOwnerApproved", u.isOwnerApproved)
        put("createdAt", u.createdAt)
        put("schoolIdNo", u.schoolIdNo)
        put("gender", u.gender)
        put("dateOfBirth", u.dateOfBirth)
        put("homeAddress", u.homeAddress)
        put("classOrDepartment", u.classOrDepartment)
        put("connectedGoogleEmail", u.connectedGoogleEmail)
        put("connectedFacebookId", u.connectedFacebookId)
        put("delegatedPermissionsCsv", u.delegatedPermissionsCsv)
        put("boundDeviceId", u.boundDeviceId)
        put("fatherName", u.fatherName)
        put("ownerEncryptedPassword", u.ownerEncryptedPassword)
    }.toString()

    fun decodeUser(json: String): UserAccountEntity = JSONObject(json).let { o ->
        UserAccountEntity(
            id = 0L,
            fullName = o.optString("fullName"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            passwordHash = o.optString("passwordHash"),
            salt = o.optString("salt"),
            role = o.optString("role"),
            branchId = o.optLong("branchId", 1L),
            linkedStudentCodesCsv = o.optString("linkedStudentCodesCsv"),
            optionalExternalId = o.optString("optionalExternalId"),
            canViewReports = o.optBoolean("canViewReports", false),
            canEditRecords = o.optBoolean("canEditRecords", false),
            canApproveRecords = o.optBoolean("canApproveRecords", false),
            canDeleteRecords = o.optBoolean("canDeleteRecords", false),
            isActive = o.optBoolean("isActive", true),
            isOwnerApproved = o.optBoolean("isOwnerApproved", true),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            schoolIdNo = o.optString("schoolIdNo"),
            gender = o.optString("gender"),
            dateOfBirth = o.optString("dateOfBirth"),
            homeAddress = o.optString("homeAddress"),
            classOrDepartment = o.optString("classOrDepartment"),
            connectedGoogleEmail = o.optString("connectedGoogleEmail"),
            connectedFacebookId = o.optString("connectedFacebookId"),
            delegatedPermissionsCsv = o.optString("delegatedPermissionsCsv"),
            boundDeviceId = o.optString("boundDeviceId"),
            fatherName = o.optString("fatherName"),
            ownerEncryptedPassword = o.optString("ownerEncryptedPassword")
        )
    }

    fun encodeStudent(s: StudentEntity): String = JSONObject().apply {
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
        put("registrationNumber", s.registrationNumber)
        put("accountRole", s.accountRole)
        put("quickPreset", s.quickPreset)
        put("firstName", s.firstName)
        put("middleName", s.middleName)
        put("surname", s.surname)
        put("ageYears", s.ageYears)
        put("houseNo", s.houseNo)
        put("lastSchoolAttended", s.lastSchoolAttended)
        put("studentPhone", s.studentPhone)
        put("studentEmail", s.studentEmail)
        put("hasMedicalCondition", s.hasMedicalCondition)
        put("medicalConditionDetails", s.medicalConditionDetails)
        put("needsMedicationAtSchool", s.needsMedicationAtSchool)
        put("medicationDetails", s.medicationDetails)
        put("hasOtherMedicalIssues", s.hasOtherMedicalIssues)
        put("otherMedicalIssuesDetails", s.otherMedicalIssuesDetails)
        put("guardianGender", s.guardianGender)
        put("guardianRelationship", s.guardianRelationship)
        put("guardianAddress", s.guardianAddress)
        put("guardianHouseNo", s.guardianHouseNo)
        put("quranStage", s.quranStage)
        put("canReadArabic", s.canReadArabic?.toString().orEmpty())
        put("quranStageStatus", s.quranStageStatus)
        put("monthlyTargetJuz", s.monthlyTargetJuz)
        put("prevLevelCompleted", s.prevLevelCompleted)
        put("prevQuranLevelStatus", s.prevQuranLevelStatus)
        put("prevQuranTeachers", s.prevQuranTeachers)
        put("reasonForLeavingPrevSchool", s.reasonForLeavingPrevSchool)
        put("additionalNotes", s.additionalNotes)
        put("uniformRulesAgreed", s.uniformRulesAgreed)
        put("uniformSignature", s.uniformSignature)
        put("uniformSignedDate", s.uniformSignedDate)
        put("declarationAgreed", s.declarationAgreed)
        put("declarationStudentFullName", s.declarationStudentFullName)
        put("declarationParentFullName", s.declarationParentFullName)
        put("declarationSignature", s.declarationSignature)
        put("declarationSignedDate", s.declarationSignedDate)
        put("awaitingOwnerCredentials", s.awaitingOwnerCredentials)
    }.toString()

    fun decodeStudent(json: String): StudentEntity = JSONObject(json).let { o ->
        val canReadRaw = o.optString("canReadArabic")
        StudentEntity(
            id = 0L,
            studentCode = o.optString("studentCode"),
            fullName = o.optString("fullName"),
            dateOfBirth = o.optString("dateOfBirth"),
            gender = o.optString("gender"),
            photoUri = o.optString("photoUri"),
            homeAddress = o.optString("homeAddress"),
            parentName = o.optString("parentName"),
            parentPhone = o.optString("parentPhone"),
            parentEmail = o.optString("parentEmail"),
            emergencyContact = o.optString("emergencyContact"),
            previousExperience = o.optString("previousExperience"),
            learningLevelId = o.optLong("learningLevelId", 1L),
            learningLevelName = o.optString("learningLevelName"),
            classId = o.optLong("classId", 0L),
            className = o.optString("className", "Unassigned"),
            branchId = o.optLong("branchId", 1L),
            branchName = o.optString("branchName", "Main Campus"),
            admissionYear = o.optInt("admissionYear", 2026),
            admissionDate = o.optString("admissionDate"),
            status = o.optString("status", "ACTIVE"),
            arrearsBalanceNgn = o.optInt("arrearsBalanceNgn", 0),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            registrationNumber = o.optString("registrationNumber"),
            accountRole = o.optString("accountRole", "STUDENT"),
            quickPreset = o.optString("quickPreset", "STANDARD_STUDENT"),
            firstName = o.optString("firstName"),
            middleName = o.optString("middleName"),
            surname = o.optString("surname"),
            ageYears = o.optInt("ageYears", 0),
            houseNo = o.optString("houseNo"),
            lastSchoolAttended = o.optString("lastSchoolAttended"),
            studentPhone = o.optString("studentPhone"),
            studentEmail = o.optString("studentEmail"),
            hasMedicalCondition = o.optBoolean("hasMedicalCondition", false),
            medicalConditionDetails = o.optString("medicalConditionDetails"),
            needsMedicationAtSchool = o.optBoolean("needsMedicationAtSchool", false),
            medicationDetails = o.optString("medicationDetails"),
            hasOtherMedicalIssues = o.optBoolean("hasOtherMedicalIssues", false),
            otherMedicalIssuesDetails = o.optString("otherMedicalIssuesDetails"),
            guardianGender = o.optString("guardianGender"),
            guardianRelationship = o.optString("guardianRelationship"),
            guardianAddress = o.optString("guardianAddress"),
            guardianHouseNo = o.optString("guardianHouseNo"),
            quranStage = o.optString("quranStage"),
            canReadArabic = when (canReadRaw) { "true" -> true; "false" -> false; else -> null },
            quranStageStatus = o.optString("quranStageStatus"),
            monthlyTargetJuz = o.optString("monthlyTargetJuz"),
            prevLevelCompleted = o.optString("prevLevelCompleted"),
            prevQuranLevelStatus = o.optString("prevQuranLevelStatus"),
            prevQuranTeachers = o.optString("prevQuranTeachers"),
            reasonForLeavingPrevSchool = o.optString("reasonForLeavingPrevSchool"),
            additionalNotes = o.optString("additionalNotes"),
            uniformRulesAgreed = o.optBoolean("uniformRulesAgreed", false),
            uniformSignature = o.optString("uniformSignature"),
            uniformSignedDate = o.optString("uniformSignedDate"),
            declarationAgreed = o.optBoolean("declarationAgreed", false),
            declarationStudentFullName = o.optString("declarationStudentFullName"),
            declarationParentFullName = o.optString("declarationParentFullName"),
            declarationSignature = o.optString("declarationSignature"),
            declarationSignedDate = o.optString("declarationSignedDate"),
            awaitingOwnerCredentials = o.optBoolean("awaitingOwnerCredentials", false)
        )
    }

    fun encodeTeacher(t: TeacherEntity): String = JSONObject().apply {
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
        put("createdAt", t.createdAt)
    }.toString()

    fun decodeTeacher(json: String): TeacherEntity = JSONObject(json).let { o ->
        TeacherEntity(
            id = 0L,
            fullName = o.optString("fullName"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            photoUri = o.optString("photoUri"),
            qualifications = o.optString("qualifications"),
            branchId = o.optLong("branchId", 1L),
            assignedClassesSummary = o.optString("assignedClassesSummary"),
            assignedSubjectsSummary = o.optString("assignedSubjectsSummary"),
            assignedLevelsSummary = o.optString("assignedLevelsSummary"),
            employmentStatus = o.optString("employmentStatus", "ACTIVE"),
            joinedDate = o.optString("joinedDate"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }

    fun encodeStaff(st: StaffEntity): String = JSONObject().apply {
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
        put("createdAt", st.createdAt)
    }.toString()

    fun decodeStaff(json: String): StaffEntity = JSONObject(json).let { o ->
        StaffEntity(
            id = 0L,
            fullName = o.optString("fullName"),
            jobTitle = o.optString("jobTitle"),
            department = o.optString("department"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            responsibilities = o.optString("responsibilities"),
            assignedPermissions = o.optString("assignedPermissions"),
            employmentStatus = o.optString("employmentStatus", "ACTIVE"),
            branchId = o.optLong("branchId", 1L),
            joinedDate = o.optString("joinedDate"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }

    fun encodeClass(c: SchoolClassEntity): String = JSONObject().apply {
        put("name", c.name)
        put("levelId", c.levelId)
        put("levelName", c.levelName)
        put("branchId", c.branchId)
        put("teacherId", c.teacherId)
        put("teacherName", c.teacherName)
        put("academicSession", c.academicSession)
        put("capacity", c.capacity)
    }.toString()

    fun decodeClass(json: String): SchoolClassEntity = JSONObject(json).let { o ->
        SchoolClassEntity(
            id = 0L,
            name = o.optString("name"),
            levelId = o.optLong("levelId", 1L),
            levelName = o.optString("levelName"),
            branchId = o.optLong("branchId", 1L),
            teacherId = o.optLong("teacherId", 0L),
            teacherName = o.optString("teacherName", "Unassigned"),
            academicSession = o.optString("academicSession"),
            capacity = o.optInt("capacity", 30)
        )
    }

    fun encodePost(p: CommunityPostEntity): String = JSONObject().apply {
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
        put("isLikedByMe", p.isLikedByMe)
        put("createdDateLabel", p.createdDateLabel)
        put("createdAt", p.createdAt)
    }.toString()

    fun decodePost(json: String): CommunityPostEntity = JSONObject(json).let { o ->
        CommunityPostEntity(
            id = 0L,
            cloudDocId = o.optString("cloudDocId"),
            authorUid = o.optString("authorUid"),
            authorName = o.optString("authorName"),
            authorRole = o.optString("authorRole"),
            classTag = o.optString("classTag", "All Classes"),
            postType = o.optString("postType", "POST"),
            title = o.optString("title"),
            caption = o.optString("caption"),
            mediaUri = o.optString("mediaUri"),
            mediaType = o.optString("mediaType", "TEXT"),
            eventDateLabel = o.optString("eventDateLabel"),
            likesCount = o.optInt("likesCount", 0),
            commentsCount = o.optInt("commentsCount", 0),
            sharesCount = o.optInt("sharesCount", 0),
            feedbackState = o.optString("feedbackState"),
            isLikedByMe = o.optBoolean("isLikedByMe", false),
            createdDateLabel = o.optString("createdDateLabel"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }

    fun encodeAnnouncement(a: AnnouncementEntity): String = JSONObject().apply {
        put("title", a.title)
        put("body", a.body)
        put("category", a.category)
        put("imageUri", a.imageUri)
        put("publishedBy", a.publishedBy)
        put("publishedDateLabel", a.publishedDateLabel)
        put("isPinned", a.isPinned)
        put("createdAt", a.createdAt)
    }.toString()

    fun decodeAnnouncement(json: String): AnnouncementEntity = JSONObject(json).let { o ->
        AnnouncementEntity(
            id = 0L,
            title = o.optString("title"),
            body = o.optString("body"),
            category = o.optString("category"),
            imageUri = o.optString("imageUri"),
            publishedBy = o.optString("publishedBy"),
            publishedDateLabel = o.optString("publishedDateLabel"),
            isPinned = o.optBoolean("isPinned", false),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }
}
