package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.AvatarBitmapEncoder
import com.example.data.repository.DEVICE_NOT_REGISTERED_MESSAGE
import com.example.data.repository.DeterministicDeviceFingerprint
import com.example.data.repository.DeviceMetadataRecord
import com.example.data.repository.SchoolRepository
import com.example.data.repository.UserAvatarCodec
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfilePhotoAndDeviceFingerprintTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var dao: SchoolDao
    private lateinit var prefs: SessionPreferences
    private lateinit var repository: SchoolRepository
    private lateinit var owner: UserAccountEntity

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.schoolDao()
        prefs = SessionPreferences(context)
        prefs.setRevokedRegistryJson("")
        prefs.setUserAvatarsJson("")
        prefs.setDeviceMetadataJson("")
        prefs.setDeviceFingerprintId("")
        repository = SchoolRepository(dao, prefs)
        repository.initializeDefaults()
        owner = dao.getUserBySchoolIdNo(SchoolRepository.OWNER_ID)
            ?: error("Owner DH-S001 must exist")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun deterministicFingerprint_survivesSimulatedClearAppDataAndSeparatesDevices() = runTest {
        val dev1A = DeterministicDeviceFingerprint.compute(
            androidId = "a1b2c3d4e5f67890",
            manufacturer = "Samsung",
            model = "SM-A546B",
            device = "a54x",
            board = "s5e8835",
            hardware = "exynos1380",
            brand = "samsung"
        )
        // Simulate Clear App Data: prefs cleared, same hardware/ANDROID_ID recomputed
        prefs.setDeviceFingerprintId("")
        val dev1B = DeterministicDeviceFingerprint.compute(
            androidId = "A1B2C3D4E5F67890",
            manufacturer = "samsung",
            model = "sm-a546b",
            device = "a54x",
            board = "s5e8835",
            hardware = "exynos1380",
            brand = "SAMSUNG"
        )
        val dev2 = DeterministicDeviceFingerprint.compute(
            androidId = "ffeeddccbbaa0011",
            manufacturer = "Google",
            model = "Pixel 8",
            device = "shiba",
            board = "shiba",
            hardware = "shiba",
            brand = "google"
        )
        assertTrue(dev1A.startsWith("DH-DEV-"))
        assertEquals(dev1A, dev1B)
        assertNotEquals(dev1A, dev2)

        // Repository prefers deterministic provider even after DataStore wipe
        repository.persistentDeviceIdProvider = { dev1A }
        val resolvedFirst = repository.getOrCreateDeviceFingerprintId()
        prefs.setDeviceFingerprintId("")
        val resolvedAfterWipe = repository.getOrCreateDeviceFingerprintId()
        assertEquals(dev1A, resolvedFirst)
        assertEquals(dev1A, resolvedAfterWipe)
    }

    @Test
    fun mandatoryUserAvatar_rejectsBlankAndSyncsValidPhotoViaLiveState() = runTest {
        val rejectBlank = repository.saveUserAvatar(owner, "   ")
        assertTrue(rejectBlank.isFailure)

        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(12, 92, 62))
        val encoded = AvatarBitmapEncoder.cropZoomAndEncodeJpegDataUrl(bmp, zoom = 1.5f, targetSize = 128)
        assertTrue(UserAvatarCodec.isValidAvatarValue(encoded))
        assertNotNull(AvatarBitmapEncoder.decodeDataUrlToBitmap(encoded))

        val saved = repository.saveUserAvatar(owner, encoded)
        assertTrue(saved.isSuccess)
        val snapshot = repository.exportLiveSyncSnapshotJson()
        assertTrue(snapshot.contains("userAvatars"))

        // Clear local avatars to simulate a fresh device/clear-data restore
        prefs.setUserAvatarsJson("")
        assertFalse(UserAvatarCodec.isValidAvatarValue(repository.getAvatarForUser(owner)))

        repository.restoreLiveSyncSnapshotJson(snapshot)
        assertEquals(encoded, repository.getAvatarForUser(owner))
    }

    @Test
    fun deviceMetadataRecord_persistsAllFieldsAndMergesThroughLiveState() = runTest {
        val record = DeviceMetadataRecord(
            deviceId = "DH-DEV-1234567890ABCDEF",
            deviceName = "Owner Galaxy A54",
            manufacturer = "Samsung",
            model = "SM-A546B",
            boardHardware = "samsung / a54x / exynos1380",
            platform = "Android",
            osVersion = "Android 15 (API 35)",
            viewportInfo = "1080x2340 @ 420dpi",
            timeZoneId = "Africa/Lagos",
            languageTag = "ha-NG",
            capturedAt = 1_760_000_000_000L,
            lastSeenLabel = "Permission granted"
        )
        repository.saveDeviceMetadata(record)
        val snapshot = repository.exportLiveSyncSnapshotJson()
        assertTrue(snapshot.contains("deviceMetadata"))

        prefs.setDeviceMetadataJson("")
        assertTrue(repository.getDeviceMetadataMap().isEmpty())

        repository.restoreLiveSyncSnapshotJson(snapshot)
        val restored = repository.getDeviceMetadataMap()[record.deviceId]
        assertNotNull(restored)
        assertEquals("Owner Galaxy A54", restored!!.deviceName)
        assertEquals("Samsung", restored.manufacturer)
        assertEquals("SM-A546B", restored.model)
        assertEquals("Android 15 (API 35)", restored.osVersion)
        assertEquals("1080x2340 @ 420dpi", restored.viewportInfo)
        assertEquals("Africa/Lagos", restored.timeZoneId)
        assertEquals("ha-NG", restored.languageTag)
    }

    @Test
    fun unregisteredDeviceAfterClearData_isBlockedWithExactMessage() = runTest {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Secret123!", salt)
        val studentId = dao.insertUser(
            UserAccountEntity(
                fullName = "Amina Bello",
                email = "amina@example.com",
                phone = "08011112222",
                passwordHash = hash,
                salt = salt,
                role = UserRole.STUDENT.name,
                schoolIdNo = "DH-S20001",
                boundDeviceId = "DH-DEV-AAAAAAAAAAAAAAAA",
                isActive = true,
                isOwnerApproved = true
            )
        )

        val validation = repository.validateActiveSessionAndDevice(
            userId = studentId,
            currentDeviceId = "DH-DEV-BBBBBBBBBBBBBBBB"
        )
        assertTrue(validation is SchoolRepository.SessionValidationResult.RemovedByOwner)
        assertEquals(
            DEVICE_NOT_REGISTERED_MESSAGE,
            (validation as SchoolRepository.SessionValidationResult.RemovedByOwner).message
        )

        val loginAttempt = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-S20001",
            password = "Secret123!",
            deviceId = "DH-DEV-BBBBBBBBBBBBBBBB"
        )
        assertTrue(loginAttempt.isFailure)
        assertEquals(DEVICE_NOT_REGISTERED_MESSAGE, loginAttempt.exceptionOrNull()?.message)
    }
}
