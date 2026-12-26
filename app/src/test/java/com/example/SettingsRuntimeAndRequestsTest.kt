package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.model.AuditLogEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.PostType
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.DeviceChangeRequestRecord
import com.example.data.repository.SchoolRepository
import com.example.ui.components.CommunityFeedFilter
import com.example.ui.components.matchesCommunityPostFilter
import com.example.ui.i18n.AppLanguage
import com.example.ui.security.SecurityNotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsRuntimeAndRequestsTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: SchoolRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SchoolRepository(db.schoolDao(), SessionPreferences(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun quietHoursEvaluation_handlesOvernightAndDaytimeRanges() {
        assertFalse(SecurityNotificationHelper.isWithinQuietHours(enabled = false, rangeLabel = "22:00 – 05:00", hourOfDay = 23, minuteOfHour = 30))
        assertTrue(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "22:00 – 05:00", hourOfDay = 23, minuteOfHour = 0))
        assertTrue(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "22:00 – 05:00", hourOfDay = 4, minuteOfHour = 59))
        assertFalse(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "22:00 – 05:00", hourOfDay = 5, minuteOfHour = 0))
        assertFalse(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "22:00 – 05:00", hourOfDay = 12, minuteOfHour = 0))
        assertTrue(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "13:00-15:00", hourOfDay = 14, minuteOfHour = 15))
        assertFalse(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "13:00-15:00", hourOfDay = 16, minuteOfHour = 0))
        assertFalse(SecurityNotificationHelper.isWithinQuietHours(enabled = true, rangeLabel = "invalid", hourOfDay = 23, minuteOfHour = 0))
    }

    @Test
    fun updateOwnProfileDetails_rejectsMissingAvatarAndSavesValidDetails() = runBlocking {
        val userId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Amina Bello",
                email = "amina@dh01.test",
                phone = "08011111111",
                schoolIdNo = "DH-S000123",
                role = UserRole.STUDENT.name,
                passwordHash = "hash12345678901234567890",
                salt = "salt123456789012",
                isActive = true,
                isOwnerApproved = true
            )
        )
        val user = db.schoolDao().getUserById(userId)!!
        val validAvatar = "data:image/jpeg;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="

        val badResult = repository.updateOwnProfileDetails(user, "Amina Musa", "08022222222", "")
        assertTrue(badResult.isFailure)

        val goodResult = repository.updateOwnProfileDetails(user, "Amina Musa", "08022222222", validAvatar)
        assertTrue(goodResult.isSuccess)
        val updated = db.schoolDao().getUserById(userId)!!
        assertEquals("Amina Musa", updated.fullName)
        assertEquals("08022222222", updated.phone)
    }

    @Test
    fun deactivationRequestFlow_blocksOwnerAndRequiresOwnerApproval() = runBlocking {
        val ownerId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "@Darul Hikam 01",
                email = SchoolRepository.OWNER_EMAIL,
                phone = "",
                schoolIdNo = SchoolRepository.OWNER_ID,
                role = UserRole.SUPER_ADMIN.name,
                passwordHash = SchoolRepository.OWNER_FIXED_PASSWORD_HASH,
                salt = SchoolRepository.OWNER_FIXED_PASSWORD_SALT,
                isActive = true,
                isOwnerApproved = true
            )
        )
        val studentId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Yusuf Ali",
                email = "yusuf@dh01.test",
                phone = "",
                schoolIdNo = "DH-S000456",
                role = UserRole.STUDENT.name,
                passwordHash = "hash12345678901234567890",
                salt = "salt123456789012",
                isActive = true,
                isOwnerApproved = true
            )
        )
        val owner = db.schoolDao().getUserById(ownerId)!!
        val student = db.schoolDao().getUserById(studentId)!!

        // Owner cannot request self-deactivation
        assertTrue(repository.submitAccountDeactivationRequest(owner, "test").isFailure)

        // Student submits pending request; user remains active until owner approves
        assertTrue(repository.submitAccountDeactivationRequest(student, "Graduated").isSuccess)
        val stillActive = db.schoolDao().getUserById(studentId)!!
        assertTrue(stillActive.isActive)

        val logsAfterReq = db.schoolDao().observeAuditLogs().first()
        val pending = SchoolRepository.resolvePendingDeactivationRequests(logsAfterReq)
        assertEquals(1, pending.size)
        assertEquals("DH-S000456", pending.first().targetRef)

        // Non-owner cannot approve deactivation
        assertTrue(repository.resolveAccountDeactivationRequest("DH-S000456", approve = true, actor = student).isFailure)

        // Owner approves deactivation -> account becomes inactive & request cleared
        assertTrue(repository.resolveAccountDeactivationRequest("DH-S000456", approve = true, actor = owner).isSuccess)
        val deactivated = db.schoolDao().getUserById(studentId)!!
        assertFalse(deactivated.isActive)
        assertFalse(deactivated.isOwnerApproved)

        val logsAfterResolve = db.schoolDao().observeAuditLogs().first()
        assertTrue(SchoolRepository.resolvePendingDeactivationRequests(logsAfterResolve).isEmpty())
    }

    @Test
    fun mergeCloudDeviceChangeRequests_preservesBackwardCompatAndPrefersResolvedStatus() = runBlocking {
        val local = listOf(
            DeviceChangeRequestRecord(
                requestId = "DCR-1001",
                userSchoolId = "DH-S000789",
                userEmail = "test@dh01.test",
                userFullName = "Test User",
                oldDeviceId = "DEV-OLD",
                currentDeviceLabel = "Old Phone",
                newDeviceId = "DEV-NEW",
                newDeviceLabel = "New Phone",
                reason = "Upgraded",
                otpHash = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                otpSalt = "123456789012",
                otpExpiresAt = 1000L,
                status = DeviceChangeRequestRecord.STATUS_PENDING,
                createdAt = 100L
            )
        )
        val cloud = listOf(
            local.first().copy(
                status = DeviceChangeRequestRecord.STATUS_APPROVED,
                resolvedAt = 500L,
                resolvedBy = "@Darul Hikam 01"
            )
        )
        repository.mergeCloudDeviceChangeRequests(DeviceChangeRequestRecord.listToJson(local))
        repository.mergeCloudDeviceChangeRequests(DeviceChangeRequestRecord.listToJson(cloud))
        val merged = DeviceChangeRequestRecord.listFromJson(repository.deviceChangeRequestsJson.first())
        assertEquals(1, merged.size)
        assertEquals(DeviceChangeRequestRecord.STATUS_APPROVED, merged.first().status)
        assertEquals("@Darul Hikam 01", merged.first().resolvedBy)
    }

    @Test
    fun pendingDeactivationResolver_ignoresOlderResolvedRequestsAndKeepsNewerOnes() {
        val logs = listOf(
            AuditLogEntity(
                action = "Account Deactivation Requested",
                category = SchoolRepository.DEACTIVATION_REQUEST_CATEGORY,
                actorName = "A",
                actorRole = "STUDENT",
                targetRef = "DH-S000111",
                details = "First",
                timestampMillis = 100L
            ),
            AuditLogEntity(
                action = "Deactivation Request Resolved",
                category = SchoolRepository.DEACTIVATION_RESOLVED_CATEGORY,
                actorName = "@Darul Hikam 01",
                actorRole = "Owner",
                targetRef = "DH-S000111",
                details = "DISMISSED",
                timestampMillis = 200L
            ),
            AuditLogEntity(
                action = "Account Deactivation Requested",
                category = SchoolRepository.DEACTIVATION_REQUEST_CATEGORY,
                actorName = "A",
                actorRole = "STUDENT",
                targetRef = "DH-S000111",
                details = "Second",
                timestampMillis = 300L
            )
        )
        val pending = SchoolRepository.resolvePendingDeactivationRequests(logs)
        assertEquals(1, pending.size)
        assertEquals("Second", pending.first().details)
    }

    @Test
    fun communityFeedFilter_matchesCategoriesAndProvidesTrilingualLabels() {
        val basePost = CommunityPostEntity(
            authorName = "Ustadh Musa",
            authorRole = "STUDENT",
            title = "General update",
            caption = "Assalamu alaikum",
            mediaType = "TEXT",
            postType = PostType.POST.name
        )
        val announcementPost = basePost.copy(authorName = "@Darul Hikam 01", authorRole = "SUPER_ADMIN", title = "Official Notice")
        val lessonPost = basePost.copy(authorRole = "TEACHER", postType = PostType.LIVE_CLASS.name, classTag = "JSS 1")
        val reelPost = basePost.copy(postType = PostType.REEL.name, mediaType = "VIDEO")
        val eventPost = basePost.copy(postType = PostType.EVENT_HIGHLIGHT.name, eventDateLabel = "Fri 10 AM")

        assertTrue(matchesCommunityPostFilter(basePost, CommunityFeedFilter.ALL))
        assertTrue(matchesCommunityPostFilter(announcementPost, CommunityFeedFilter.ANNOUNCEMENTS))
        assertFalse(matchesCommunityPostFilter(basePost, CommunityFeedFilter.ANNOUNCEMENTS))
        assertTrue(matchesCommunityPostFilter(lessonPost, CommunityFeedFilter.LESSONS))
        assertTrue(matchesCommunityPostFilter(reelPost, CommunityFeedFilter.REELS))
        assertTrue(matchesCommunityPostFilter(eventPost, CommunityFeedFilter.EVENTS))
        assertFalse(matchesCommunityPostFilter(basePost, CommunityFeedFilter.EVENTS))
        assertFalse(matchesCommunityPostFilter(announcementPost, CommunityFeedFilter.MEMBERS))

        CommunityFeedFilter.entries.forEach { filter ->
            assertTrue(filter.label(AppLanguage.ENGLISH).isNotBlank())
            assertTrue(filter.label(AppLanguage.HAUSA).isNotBlank())
            assertTrue(filter.label(AppLanguage.ARABIC).isNotBlank())
        }
        assertEquals("Sanarwa", CommunityFeedFilter.ANNOUNCEMENTS.label(AppLanguage.HAUSA))
        assertEquals("الإعلانات", CommunityFeedFilter.ANNOUNCEMENTS.label(AppLanguage.ARABIC))
        assertEquals("Announcements", CommunityFeedFilter.ANNOUNCEMENTS.label(AppLanguage.ENGLISH))
    }
}
