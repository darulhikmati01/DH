package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SessionPreferences
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.remote.AppReleaseNotice
import com.example.data.repository.OwnerAccessControlOps
import com.example.data.repository.RevokedSessionRegistry
import com.example.data.repository.SchoolRepository
import com.example.data.repository.emailSuspendedMessage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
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
class LoginSecurityAndLocalizationTest {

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
    fun revokedEmail_blocksSignInImmediatelyWithClearSuspensionMessage() = runTest {
        prefs.setAppLanguageCode("en")
        val salt = "1122334455667788"
        val hash = PasswordHasher.hashPassword("Secret123!", salt)
        db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Blocked Member",
                email = "blocked.user@example.com",
                phone = "08000000001",
                connectedGoogleEmail = "blocked.user@example.com",
                schoolIdNo = "DH-T099",
                role = UserRole.TEACHER.name,
                passwordHash = hash,
                salt = salt,
                isActive = true,
                isOwnerApproved = true
            )
        )
        val reg = RevokedSessionRegistry().revokeEntries(emails = listOf("blocked.user@example.com"))
        prefs.setRevokedRegistryJson(reg.toJson())

        assertTrue(reg.isEmailRevoked("blocked.user@example.com"))

        val signInRes = repo.signIn(
            schoolIdOrOwnerIdentifier = "DH-T099",
            password = "Secret123!",
            verifiedGoogleEmail = "blocked.user@example.com",
            deviceId = "DEV_TEST_01"
        )
        assertTrue(signInRes.isFailure)
        val msg = signInRes.exceptionOrNull()?.message.orEmpty()
        assertEquals(emailSuspendedMessage("en"), msg)
        assertTrue(msg.contains("suspended", ignoreCase = true))
    }

    @Test
    fun releaseSchoolIdForReassignment_blocksOldUserAndDeviceWhileFreeingSchoolId() = runTest {
        val ownerSalt = "0011223344556677"
        val owner = UserAccountEntity(
            fullName = "@Darul Hikam 01",
            email = SchoolRepository.OWNER_EMAIL,
            phone = "08000000000",
            schoolIdNo = SchoolRepository.OWNER_ID,
            role = UserRole.SUPER_ADMIN.name,
            passwordHash = PasswordHasher.hashPassword("OwnerPass1!", ownerSalt),
            salt = ownerSalt,
            isActive = true,
            isOwnerApproved = true
        )
        val salt = "aabbccddeeff0011"
        val hash = PasswordHasher.hashPassword("OldPass123!", salt)
        val oldUserId = db.schoolDao().insertUser(
            UserAccountEntity(
                fullName = "Former Teacher",
                email = "former@example.com",
                phone = "08000000002",
                connectedGoogleEmail = "former@example.com",
                schoolIdNo = "DH-T055",
                role = UserRole.TEACHER.name,
                passwordHash = hash,
                salt = salt,
                boundDeviceId = "DEV_OLD_055",
                isActive = false,
                isOwnerApproved = true
            )
        )
        db.schoolDao().upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = "DEV_OLD_055",
                deviceName = "Old Phone",
                assignedUserId = "DH-T055",
                assignedUserName = "Former Teacher",
                assignedRole = UserRole.TEACHER.name,
                isApproved = true,
                isRevoked = false
            )
        )
        val oldUser = db.schoolDao().getUserById(oldUserId)!!

        val releaseRes = OwnerAccessControlOps.releaseSchoolIdForReassignment(
            dao = db.schoolDao(),
            prefs = prefs,
            target = oldUser,
            actor = owner
        )
        assertTrue(releaseRes.isSuccess)

        val updatedReg = RevokedSessionRegistry.fromJson(releaseRes.getOrThrow().updatedRegistryJson)
        assertTrue(updatedReg.isEmailRevoked("former@example.com"))
        assertTrue(updatedReg.isDeviceRevoked("DEV_OLD_055"))
        assertFalse(updatedReg.isUserRevoked(schoolIdNo = "DH-T055", email = ""))

        val retired = db.schoolDao().getUserById(oldUserId)!!
        assertTrue(retired.schoolIdNo.startsWith("RELEASED_DH-T055_"))
        assertFalse(retired.isActive)
    }

    @Test
    fun appReleaseNotice_distinguishesOptionalUpdateFromRequiredMinSupportedVersion() {
        val optional = AppReleaseNotice(
            latestVersionCode = 30,
            latestVersionName = "30.0",
            minSupportedVersionCode = 25,
            isMandatory = false
        )
        assertTrue(optional.isUpdateAvailableFor(28))
        assertFalse(optional.isUpdateRequiredFor(28))

        val requiredByMinVersion = AppReleaseNotice(
            latestVersionCode = 30,
            latestVersionName = "30.0",
            minSupportedVersionCode = 29,
            isMandatory = false
        )
        assertTrue(requiredByMinVersion.isUpdateAvailableFor(28))
        assertTrue(requiredByMinVersion.isUpdateRequiredFor(28))
    }

    @Test
    fun languageDefaultIsHausaAndStringsArePureByLanguage() = runTest {
        assertEquals("ha", prefs.appLanguageCode.first())
        val ha = stringsFor(AppLanguage.HAUSA)
        val ar = stringsFor(AppLanguage.ARABIC)
        val en = stringsFor(AppLanguage.ENGLISH)

        assertFalse(AppLanguage.HAUSA.isRtl)
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertEquals("Saituna", ha.navSettings)
        assertEquals("الإعدادات", ar.navSettings)
        assertEquals("Settings", en.navSettings)
        assertFalse(ha.forgotPasswordOwnerBtn.contains("/"))
    }
}
