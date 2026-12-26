package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SessionPreferences
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.remote.AppReleaseNotice
import com.example.data.repository.RevokedSessionRegistry
import com.example.data.repository.SchoolRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.social.DH01_DEFAULT_APP_URL
import com.example.ui.social.buildExternalSharePayload
import com.example.ui.social.buildForwardedMessageBody
import com.example.ui.social.buildItemDeepLink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
class SocialActionsAndForwardingTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var prefs: SessionPreferences
    private lateinit var repo: SchoolRepository

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = SessionPreferences(context)
        prefs.setRevokedRegistryJson("")
        prefs.setAppLanguageCode("ha")
        repo = SchoolRepository(db.schoolDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun deepLinkAndExternalSharePayload_arePureByLanguageAndIncludeUrls() {
        val baseUrl = "https://dh01.example.app/"
        val deepLink = buildItemDeepLink(
            itemType = "post",
            itemId = "42",
            title = "Tajweed Reminder",
            baseUrl = baseUrl
        )
        assertTrue(deepLink.startsWith("https://dh01.example.app/?type=post&id=42&title=Tajweed"))

        val haPayload = buildExternalSharePayload(
            title = "Sanarwar Jarabawa",
            body = "Za a fara ranar Litinin.",
            author = "Mallam Musa",
            itemType = "announcement",
            itemId = "7",
            language = AppLanguage.HAUSA,
            downloadUrl = baseUrl
        )
        assertTrue(haPayload.contains("Daga: Mallam Musa"))
        assertTrue(haPayload.contains("Sauke ko buɗe manhajar DH 01:"))
        assertTrue(haPayload.contains("type=announcement&id=7"))
        assertFalse(haPayload.contains("View item:"))
        assertFalse(haPayload.contains("رابط العنصر:"))

        val arPayload = buildExternalSharePayload(
            title = "إعلان الاختبار",
            body = "يبدأ يوم الاثنين.",
            author = "الأستاذ موسى",
            itemType = "announcement",
            itemId = "7",
            language = AppLanguage.ARABIC,
            downloadUrl = ""
        )
        assertTrue(arPayload.contains("من: الأستاذ موسى"))
        assertTrue(arPayload.contains("حمّل أو افتح تطبيق DH 01:"))
        assertTrue(arPayload.contains(DH01_DEFAULT_APP_URL))
        assertFalse(arPayload.contains("View item:"))

        val enPayload = buildExternalSharePayload(
            title = "Exam Notice",
            body = "Starts on Monday.",
            author = "Teacher Musa",
            itemType = "announcement",
            itemId = "7",
            language = AppLanguage.ENGLISH,
            downloadUrl = baseUrl
        )
        assertTrue(enPayload.contains("By: Teacher Musa"))
        assertTrue(enPayload.contains("Open or download DH 01:"))
        assertTrue(enPayload.contains("type=announcement&id=7"))
    }

    @Test
    fun forwardedMessageBody_attributesOriginalAuthorInEachLanguage() {
        val ha = buildForwardedMessageBody("Darasi", "Babi na 1", "Ustaz Ali", "post", AppLanguage.HAUSA)
        val ar = buildForwardedMessageBody("درس", "الفصل 1", "الأستاذ علي", "announcement", AppLanguage.ARABIC)
        val en = buildForwardedMessageBody("Lesson", "Chapter 1", "Ustaz Ali", "message", AppLanguage.ENGLISH)

        assertTrue(ha.contains("An turo (Rubutu) daga: Ustaz Ali"))
        assertTrue(ar.contains("مُعاد توجيهه (إعلان) من: الأستاذ علي"))
        assertTrue(en.contains("Forwarded (Message) from: Ustaz Ali"))
    }

    @Test
    fun socialPreferenceSets_persistHideUndoInterestingAndSaved() = runTest {
        repo.setSocialItemHidden("post:10", true)
        assertTrue("post:10" in repo.observeHiddenSocialItemKeys().first())
        repo.setSocialItemHidden("post:10", false)
        assertFalse("post:10" in repo.observeHiddenSocialItemKeys().first())

        val interestOn = repo.toggleInterestingSocialItem("post:11")
        assertTrue(interestOn)
        assertTrue("post:11" in repo.observeInterestingSocialItemKeys().first())
        val interestOff = repo.toggleInterestingSocialItem("post:11")
        assertFalse(interestOff)
        assertFalse("post:11" in repo.observeInterestingSocialItemKeys().first())

        val savedOn = repo.toggleSavedSocialItem("announcement:5")
        assertTrue(savedOn)
        assertTrue("announcement:5" in repo.observeSavedSocialItemKeys().first())
        val savedOff = repo.toggleSavedSocialItem("announcement:5")
        assertFalse(savedOff)
        assertFalse("announcement:5" in repo.observeSavedSocialItemKeys().first())
    }

    @Test
    fun forwardSocialItem_succeedsForActiveApprovedAndRejectsRevokedUsers() = runTest {
        val salt = "0102030405060708"
        val hash = PasswordHasher.hashPassword("Pass1234!", salt)
        val senderId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Sender Teacher",
                email = "sender@example.com",
                phone = "08000000010",
                connectedGoogleEmail = "sender@example.com",
                schoolIdNo = "DH-T010",
                role = UserRole.TEACHER.name,
                passwordHash = hash,
                salt = salt,
                isActive = true,
                isOwnerApproved = true
            )
        )
        val recipientId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Active Student",
                email = "student@example.com",
                phone = "08000000011",
                connectedGoogleEmail = "student@example.com",
                schoolIdNo = "DH-S011",
                role = UserRole.STUDENT.name,
                passwordHash = hash,
                salt = salt,
                isActive = true,
                isOwnerApproved = true
            )
        )
        val revokedRecipientId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Revoked User",
                email = "revoked@example.com",
                phone = "08000000012",
                connectedGoogleEmail = "revoked@example.com",
                schoolIdNo = "DH-T012",
                role = UserRole.TEACHER.name,
                passwordHash = hash,
                salt = salt,
                isActive = true,
                isOwnerApproved = true
            )
        )

        val sender = db.schoolDao().getUserById(senderId)!!
        val recipient = db.schoolDao().getUserById(recipientId)!!
        val revokedRecipient = db.schoolDao().getUserById(revokedRecipientId)!!

        val reg = RevokedSessionRegistry().revokeEntries(emails = listOf("revoked@example.com"))
        prefs.setRevokedRegistryJson(reg.toJson())

        val okRes = repo.forwardSocialItem(
            sender = sender,
            recipient = recipient,
            forwardedBody = "↪ Forwarded (Post) from: Ustaz\nReminder",
            languageCode = "en"
        )
        assertTrue(okRes.isSuccess)
        val messages = repo.messages.first()
        assertEquals(1, messages.size)
        assertTrue(messages.first().body.contains("Reminder"))

        val revokedTargetRes = repo.forwardSocialItem(
            sender = sender,
            recipient = revokedRecipient,
            forwardedBody = "Blocked forward",
            languageCode = "en"
        )
        assertTrue(revokedTargetRes.isFailure)

        val revokedSenderRes = repo.forwardSocialItem(
            sender = revokedRecipient,
            recipient = recipient,
            forwardedBody = "Blocked sender forward",
            languageCode = "en"
        )
        assertTrue(revokedSenderRes.isFailure)
    }

    @Test
    fun appReleaseNotice_keepsDownloadUrlField() {
        val notice = AppReleaseNotice(
            latestVersionCode = 29,
            latestVersionName = "29.0",
            downloadUrl = "https://dh01.example.app/download"
        )
        assertEquals("https://dh01.example.app/download", notice.downloadUrl)
    }
}
