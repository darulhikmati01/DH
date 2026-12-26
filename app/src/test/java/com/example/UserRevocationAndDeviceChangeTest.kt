package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.EmailSignInCaptureEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.ACCOUNT_OR_DEVICE_REMOVED_MESSAGE
import com.example.data.repository.DeviceChangeRequestRecord
import com.example.data.repository.LiveStateSnapshotCodec
import com.example.data.repository.OtpRateLimitCodec
import com.example.data.repository.SchoolRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserRevocationAndDeviceChangeTest {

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
        prefs.setDeviceChangeRequestsJson("")
        prefs.setOtpRateLimitJson("")
        prefs.setRemovalBlockMessage("")
        repository = SchoolRepository(dao, prefs)
        repository.initializeDefaults()
        owner = dao.getUserBySchoolIdNo(SchoolRepository.OWNER_ID)
            ?: error("Seeded Owner account DH-S001 must exist")
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seedApprovedStudent(
        schoolId: String = "DH-S10001",
        email: String = "musa.student@example.com",
        fullName: String = "Musa Ibrahim",
        deviceId: String = "DEV-OLD-111"
    ): UserAccountEntity {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Pass1234!", salt)
        val user = UserAccountEntity(
            fullName = fullName,
            email = email,
            phone = "08000000000",
            passwordHash = hash,
            salt = salt,
            role = UserRole.STUDENT.name,
            schoolIdNo = schoolId,
            boundDeviceId = deviceId,
            isActive = true,
            isOwnerApproved = true
        )
        val id = dao.insertUser(user)
        val saved = dao.getUserById(id)!!
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = deviceId,
                deviceName = "Samsung A14",
                assignedUserId = schoolId,
                assignedUserName = fullName,
                assignedRole = UserRole.STUDENT.name,
                isApproved = true,
                isRevoked = false
            )
        )
        dao.insertEmailSignInCapture(
            EmailSignInCaptureEntity(
                email = email,
                displayName = fullName,
                linkedSchoolIdNo = schoolId,
                deviceId = deviceId,
                deviceModel = "Samsung A14",
                osVersion = "Android 15",
                capturedDateLabel = "2026-12-25 10:00"
            )
        )
        return saved
    }

    @Test
    fun fullRemovalDeletesUserDevicesEmailCapturesAndPreventsResurrection() = runTest {
        val student = seedApprovedStudent()
        val snapshotBeforeDeletion = LiveStateSnapshotCodec.exportSnapshotJson(dao)

        val res = repository.removeUserByOwner(student, owner)
        assertTrue(res.isSuccess)
        val removal = res.getOrThrow()

        assertNull(dao.getUserById(student.id))
        assertNull(dao.getApprovedDeviceById("DEV-OLD-111"))
        assertTrue(dao.getApprovedDevicesForUser(student.schoolIdNo).isEmpty())
        assertTrue(removal.removedDevicesCount >= 1)
        assertTrue(removal.removedEmailCapturesCount >= 1)

        val registry = repository.getRevokedRegistry()
        assertTrue(registry.isUserRevoked(student.schoolIdNo, student.email, "", student.id.toString()))
        assertTrue(registry.isDeviceRevoked("DEV-OLD-111"))

        // Attempt to merge stale cloud snapshot containing the deleted user
        val restoreRes = repository.restoreLiveSyncSnapshotJson(snapshotBeforeDeletion)
        assertTrue(restoreRes.isSuccess)
        assertNull("Deleted user must NEVER resurrect on cloud sync", dao.getUserBySchoolIdNo(student.schoolIdNo))

        // Attempt sign-in on removed account or revoked device
        val signInRes = repository.signIn(
            schoolIdOrOwnerIdentifier = student.schoolIdNo,
            password = "Pass1234!",
            deviceId = "DEV-OLD-111"
        )
        assertTrue(signInRes.isFailure)
        assertEquals(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE, signInRes.exceptionOrNull()?.message)
    }

    @Test
    fun validateActiveSessionRejectsRemovedUserAndRevokedDevice() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10002", email = "amina@example.com", deviceId = "DEV-OLD-222")
        val ok = repository.validateActiveSessionAndDevice(student.id, "DEV-OLD-222")
        assertTrue(ok is SchoolRepository.SessionValidationResult.Valid)

        repository.removeUserByOwner(student, owner).getOrThrow()

        val blocked = repository.validateActiveSessionAndDevice(student.id, "DEV-OLD-222")
        assertTrue(blocked is SchoolRepository.SessionValidationResult.RemovedByOwner)
        assertEquals(
            ACCOUNT_OR_DEVICE_REMOVED_MESSAGE,
            (blocked as SchoolRepository.SessionValidationResult.RemovedByOwner).message
        )
    }

    @Test
    fun requestDeviceChangeAcceptsEmailStoresHashedOtpAndEnforcesCooldown() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10003", email = "zainab@example.com", deviceId = "DEV-OLD-333")

        val issuedRes = repository.requestDeviceChangeWithOtp(
            identifier = student.email,
            currentDeviceLabel = "Old Tecno",
            newDeviceLabel = "New Pixel 8",
            reason = "Phone upgraded",
            newDeviceId = "DEV-NEW-333"
        )
        assertTrue(issuedRes.isSuccess)
        val issued = issuedRes.getOrThrow()
        assertEquals(6, issued.previewOtpCode.length)
        assertTrue(issued.previewOtpCode.all { it.isDigit() })

        // Verify raw plaintext OTP is NOT stored in persisted JSON
        val rawJson = prefs.deviceChangeRequestsJson.first()
        assertFalse("Plaintext OTP must never be persisted", rawJson.contains(issued.previewOtpCode))

        // Immediate second request must hit 60-second resend cooldown
        val cooldownRes = repository.requestDeviceChangeWithOtp(
            identifier = student.schoolIdNo,
            currentDeviceLabel = "Old Tecno",
            newDeviceLabel = "New Pixel 8",
            reason = "Retry",
            newDeviceId = "DEV-NEW-333"
        )
        assertTrue(cooldownRes.isFailure)
        assertTrue(cooldownRes.exceptionOrNull()?.message?.contains("wait", ignoreCase = true) == true)

        // Verify hourly rate limiter caps at MAX_REQUESTS_PER_HOUR (5)
        var rateJson = ""
        val now = 1_700_000_000_000L
        repeat(DeviceChangeRequestRecord.MAX_REQUESTS_PER_HOUR) {
            assertTrue(OtpRateLimitCodec.canRequestOtp(rateJson, student.schoolIdNo, now + it * 1000L))
            rateJson = OtpRateLimitCodec.recordRequest(rateJson, student.schoolIdNo, now + it * 1000L)
        }
        assertFalse(OtpRateLimitCodec.canRequestOtp(rateJson, student.schoolIdNo, now + 10_000L))
    }

    @Test
    fun verifyDeviceChangeOtpRejectsWrongCodeAndRebindsOnSuccess() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10004", email = "yusuf@example.com", deviceId = "DEV-OLD-444")
        val issued = repository.requestDeviceChangeWithOtp(
            identifier = student.schoolIdNo,
            currentDeviceLabel = "Old Phone",
            newDeviceLabel = "New Galaxy",
            reason = "Screen broken",
            newDeviceId = "DEV-NEW-444"
        ).getOrThrow()

        val wrongCode = if (issued.previewOtpCode == "000000") "999999" else "000000"
        val badRes = repository.verifyDeviceChangeOtpAndRebind(
            requestId = issued.request.requestId,
            identifier = student.schoolIdNo,
            rawOtpCode = wrongCode,
            newDeviceId = "DEV-NEW-444",
            newDeviceLabel = "New Galaxy"
        )
        assertTrue(badRes.isFailure)

        val goodRes = repository.verifyDeviceChangeOtpAndRebind(
            requestId = issued.request.requestId,
            identifier = student.schoolIdNo,
            rawOtpCode = issued.previewOtpCode,
            newDeviceId = "DEV-NEW-444",
            newDeviceLabel = "New Galaxy"
        )
        assertTrue(goodRes.isSuccess)
        val rebound = dao.getUserById(student.id)!!
        assertEquals("DEV-NEW-444", rebound.boundDeviceId)
        assertTrue(repository.getRevokedRegistry().isDeviceRevoked("DEV-OLD-444"))
        val newDev = dao.getApprovedDeviceById("DEV-NEW-444")
        assertNotNull(newDev)
        assertTrue(newDev!!.isApproved && !newDev.isRevoked)

        // Old device is rejected; new device logs in cleanly
        val oldLogin = repository.signIn(student.schoolIdNo, "Pass1234!", deviceId = "DEV-OLD-444")
        assertTrue(oldLogin.isFailure)
        val newLogin = repository.signIn(student.schoolIdNo, "Pass1234!", deviceId = "DEV-NEW-444")
        assertTrue(newLogin.isSuccess)
    }

    @Test
    fun ownerApprovalRebindsDeviceAndBlocksNonOwner() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10005", email = "fatima@example.com", deviceId = "DEV-OLD-555")
        val issued = repository.requestDeviceChangeWithOtp(
            identifier = student.email,
            currentDeviceLabel = "Old Phone",
            newDeviceLabel = "New Tablet",
            reason = "Lost old phone",
            newDeviceId = "DEV-NEW-555"
        ).getOrThrow()

        // Non-owner cannot approve
        val denied = repository.approveDeviceChangeRequestByOwner(issued.request.requestId, student)
        assertTrue(denied.isFailure)

        // Owner approves cleanly
        val approved = repository.approveDeviceChangeRequestByOwner(issued.request.requestId, owner)
        assertTrue(approved.isSuccess)
        assertEquals("DEV-NEW-555", dao.getUserById(student.id)!!.boundDeviceId)
        assertTrue(repository.getRevokedRegistry().isDeviceRevoked("DEV-OLD-555"))
        assertEquals(
            DeviceChangeRequestRecord.STATUS_APPROVED,
            repository.getDeviceChangeRequests().first { it.requestId == issued.request.requestId }.status
        )
    }

    @Test
    fun syncSignedInGoogleUserNeverResurrectsRevokedAccount() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10006", email = "revoked.google@example.com", deviceId = "DEV-OLD-666")
        repository.removeUserByOwner(student, owner).getOrThrow()

        val res = repository.syncSignedInGoogleUser(
            fullName = student.fullName,
            email = student.email,
            phone = student.phone,
            role = UserRole.STUDENT,
            branchId = 1L,
            linkedStudentCodesCsv = "",
            schoolIdNo = student.schoolIdNo,
            canViewReports = false,
            canEditRecords = false,
            canApproveRecords = false,
            canDeleteRecords = false,
            isActive = true,
            ownerApproved = true
        )
        assertNull("Revoked user must not resurrect via Google/cloud user sync", res)
        assertNull(dao.getUserByEmail(student.email))
        assertEquals(
            "An cire wannan asusu ko na'ura daga DH01. (This account or device has been removed by the owner.)",
            ACCOUNT_OR_DEVICE_REMOVED_MESSAGE
        )
    }

    @Test
    fun deviceChangeRequestsPersistAndMergeThroughLiveSyncSnapshot() = runTest {
        val student = seedApprovedStudent(schoolId = "DH-S10007", email = "sync.dcr@example.com", deviceId = "DEV-OLD-777")
        val issued = repository.requestDeviceChangeWithOtp(
            identifier = student.email,
            currentDeviceLabel = "Old Phone",
            newDeviceLabel = "New Phone",
            reason = "Sync test",
            newDeviceId = "DEV-NEW-777"
        ).getOrThrow()

        val exportedSnapshot = repository.exportLiveSyncSnapshotJson()
        assertTrue(exportedSnapshot.contains(issued.request.requestId))

        // Simulate a second device with empty local requests receiving the snapshot
        prefs.setDeviceChangeRequestsJson("")
        assertTrue(repository.getDeviceChangeRequests().isEmpty())

        repository.restoreLiveSyncSnapshotJson(exportedSnapshot).getOrThrow()
        val restored = repository.getDeviceChangeRequests()
        assertTrue(restored.any { it.requestId == issued.request.requestId && it.userSchoolId == student.schoolIdNo })
    }
}
