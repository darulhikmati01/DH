package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.AnnouncementEntity
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.StudentEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.ACCOUNT_OR_DEVICE_REMOVED_MESSAGE
import com.example.data.repository.OwnerTrashRecord
import com.example.data.repository.OwnerUserLifecycle
import com.example.data.repository.OwnerUserLifecycleCodec
import com.example.data.repository.RevokedSessionRegistry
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
class OwnerLifecycleAndDirectorRestoreTest {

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
        prefs.setOwnerTrashJson("")
        prefs.setOwnerArchiveJson("")
        prefs.setOwnerUserLifecycleJson("")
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

    @Test
    fun directorRestoreUnrevokesEvenAgainstStaleCloudTombstoneAndReissuesPassword() = runTest {
        val director = dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID)
            ?: error("Seeded Director DH-D001 must exist")
        val boundDev = "DEV-DIR-OLD-001"
        dao.updateUser(director.copy(boundDeviceId = boundDev))
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = boundDev,
                deviceName = "Director Phone",
                assignedUserId = SchoolRepository.DIRECTOR_ID,
                assignedUserName = director.fullName,
                assignedRole = UserRole.DIRECTOR.name,
                isApproved = true,
                isRevoked = false
            )
        )

        // Simulate Owner previously deleting DH-D001
        val savedDirector = dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID)!!
        val removal = repository.removeUserByOwner(savedDirector, owner).getOrThrow()
        val staleCloudTombstoneJson = removal.updatedRegistryJson

        assertNull(dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID))
        assertTrue(repository.getRevokedRegistry().isUserRevoked(SchoolRepository.DIRECTOR_ID, SchoolRepository.DIRECTOR_EMAIL))

        // Now restore DH-D001 with a fresh PBKDF2 password
        val restoreRes = repository.restoreDirectorAccountByOwner(owner, newPassword = "DirNewPass!99").getOrThrow()
        assertTrue(restoreRes.passwordReissued)
        assertTrue(restoreRes.user.isActive)
        assertTrue(restoreRes.user.isOwnerApproved)
        assertEquals("", restoreRes.user.boundDeviceId)
        assertEquals(UserRole.DIRECTOR.name, restoreRes.user.role)

        // Verify stale cloud tombstone does NOT re-revoke DH-D001 or the device
        val merged = repository.mergeCloudRevokedRegistry(staleCloudTombstoneJson)
        assertFalse(merged.isUserRevoked(SchoolRepository.DIRECTOR_ID, SchoolRepository.DIRECTOR_EMAIL))
        assertFalse(merged.isDeviceRevoked(boundDev))
        assertNotNull(dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID))

        // Verify sign-in succeeds on a fresh device using the re-issued PBKDF2 password
        val signInRes = repository.signIn(
            schoolIdOrOwnerIdentifier = SchoolRepository.DIRECTOR_ID,
            password = "DirNewPass!99",
            deviceId = "DEV-DIR-FRESH-002"
        )
        assertTrue("Expected fresh sign-in to succeed: ${signInRes.exceptionOrNull()?.message}", signInRes.isSuccess)
    }

    @Test
    fun legacyUntimestampedTombstoneIsClearedByDirectorRestore() = runTest {
        val director = dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID)!!
        dao.deleteNonOwnerUser(director.id, SchoolRepository.OWNER_EMAIL)

        val legacyRegistry = RevokedSessionRegistry(
            revokedSchoolIds = setOf(SchoolRepository.DIRECTOR_ID),
            revokedEmails = setOf(SchoolRepository.DIRECTOR_EMAIL),
            updatedAt = 0L
        )
        prefs.setRevokedRegistryJson(legacyRegistry.toJson())

        val restored = repository.restoreDirectorAccountByOwner(owner).getOrThrow()
        assertEquals(SchoolRepository.DIRECTOR_ID, restored.user.schoolIdNo)

        val afterMerge = repository.mergeCloudRevokedRegistry(legacyRegistry.toJson())
        assertFalse(afterMerge.isUserRevoked(SchoolRepository.DIRECTOR_ID, SchoolRepository.DIRECTOR_EMAIL))
        assertNotNull(dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID))
    }

    @Test
    fun blockUnblockUserAndDeviceEnforceAndLiftRevocation() = runTest {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Secret123!", salt)
        val userId = dao.insertUser(
            UserAccountEntity(
                fullName = "Zainab Musa",
                email = "zainab@example.com",
                phone = "08012345678",
                passwordHash = hash,
                salt = salt,
                role = UserRole.TEACHER.name,
                schoolIdNo = "DH-T0099",
                boundDeviceId = "DEV-T99",
                isActive = true,
                isOwnerApproved = true
            )
        )
        val user = dao.getUserById(userId)!!
        dao.upsertApprovedDevice(
            ApprovedDeviceEntity(
                deviceId = "DEV-T99",
                deviceName = "Tecno Spark",
                assignedUserId = "DH-T0099",
                assignedUserName = user.fullName,
                assignedRole = user.role,
                isApproved = true,
                isRevoked = false
            )
        )

        // Block user
        val blocked = repository.blockUserByOwner(user, owner).getOrThrow()
        assertFalse(blocked.affectedUser!!.isActive)
        assertTrue(repository.getRevokedRegistry().isUserRevoked("DH-T0099", "zainab@example.com"))
        assertTrue(repository.getRevokedRegistry().isDeviceRevoked("DEV-T99"))
        assertEquals(
            OwnerUserLifecycle.BLOCKED,
            OwnerUserLifecycleCodec.resolveEffectiveState(
                blocked.affectedUser!!,
                OwnerUserLifecycleCodec.mapFromJson(prefs.ownerUserLifecycleJson.first()),
                repository.getRevokedRegistry()
            )
        )

        // Block / unblock device specifically
        repository.unblockDeviceByOwner("DEV-T99", owner).getOrThrow()
        assertFalse(repository.getRevokedRegistry().isDeviceRevoked("DEV-T99"))
        assertFalse(dao.getApprovedDeviceById("DEV-T99")!!.isRevoked)

        repository.blockDeviceByOwner("DEV-T99", user, owner).getOrThrow()
        assertTrue(repository.getRevokedRegistry().isDeviceRevoked("DEV-T99"))
        assertTrue(dao.getApprovedDeviceById("DEV-T99")!!.isRevoked)

        // Unblock user lifts both user & device revocation
        val unblocked = repository.unblockUserByOwner(dao.getUserById(userId)!!, owner).getOrThrow()
        assertTrue(unblocked.affectedUser!!.isActive)
        assertFalse(repository.getRevokedRegistry().isUserRevoked("DH-T0099", "zainab@example.com"))
        assertFalse(repository.getRevokedRegistry().isDeviceRevoked("DEV-T99"))
    }

    @Test
    fun trashRestorePermanentDeleteAndEmptyRespectNonOwnerGuard() = runTest {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("UserPass1!", salt)
        val uid = dao.insertUser(
            UserAccountEntity(
                fullName = "Sadiq Bala",
                email = "sadiq@example.com",
                phone = "08022223333",
                passwordHash = hash,
                salt = salt,
                role = UserRole.ADMIN.name,
                schoolIdNo = "DH-ST055",
                boundDeviceId = "DEV-ST55",
                isActive = true,
                isOwnerApproved = true
            )
        )
        val staffUser = dao.getUserById(uid)!!

        // Non-owner cannot block, trash, or empty trash
        assertTrue(repository.blockUserByOwner(staffUser, staffUser).isFailure)
        assertTrue(repository.emptyTrashByOwner(staffUser).isFailure)
        assertTrue(repository.restoreDirectorAccountByOwner(staffUser).isFailure)

        // Owner removes user -> soft-deleted snapshot stored in Trash + revoked
        repository.removeUserByOwner(staffUser, owner).getOrThrow()
        assertNull(dao.getUserBySchoolIdNo("DH-ST055"))
        val trashAfterDelete = OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first())
        assertEquals(1, trashAfterDelete.size)
        val failLogin = repository.signIn("DH-ST055", "UserPass1!", "DEV-ST55")
        assertEquals(ACCOUNT_OR_DEVICE_REMOVED_MESSAGE, failLogin.exceptionOrNull()?.message)

        // Restore from Trash -> active, approved, unrevoked, clean device lock
        repository.restoreTrashRecordByOwner(trashAfterDelete.first().trashId, owner).getOrThrow()
        val restored = dao.getUserBySchoolIdNo("DH-ST055")
        assertNotNull(restored)
        assertTrue(restored!!.isActive)
        assertFalse(repository.getRevokedRegistry().isUserRevoked("DH-ST055", "sadiq@example.com"))
        assertTrue(OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first()).isEmpty())

        // Archive & Edit student + Trash & Empty Trash
        val sId = dao.insertStudent(
            StudentEntity(
                studentCode = "STD-T900",
                fullName = "Aisha Umar",
                dateOfBirth = "2014-01-01",
                gender = "Female",
                homeAddress = "Kano",
                parentName = "Umar",
                parentPhone = "08099990000",
                parentEmail = "",
                emergencyContact = "",
                previousExperience = "",
                learningLevelId = 1L,
                learningLevelName = "Level 1",
                admissionYear = 2026,
                admissionDate = "2026-01-01"
            )
        )
        val student = dao.observeStudents().first().first { it.id == sId }
        repository.archiveStudentByOwner(student, owner).getOrThrow()
        assertNull(dao.getStudentByCode("STD-T900"))

        val archList = com.example.data.repository.OwnerArchiveRecord.listFromJson(prefs.ownerArchiveJson.first())
        assertEquals(1, archList.size)
        repository.moveArchiveToTrashByOwner(archList.first().archiveId, owner).getOrThrow()
        val noticeId = dao.insertAnnouncement(
            AnnouncementEntity(title = "Old Notice", body = "Body", category = "General", publishedBy = "Owner", publishedDateLabel = "Today")
        )
        val notice = dao.observeAnnouncements().first().first { it.id == noticeId }
        repository.editAnnouncementByOwner(notice, owner, "Updated Notice", "New Body", "Urgent").getOrThrow()
        assertEquals("Updated Notice", dao.observeAnnouncements().first().first { it.id == noticeId }.title)
        repository.trashAnnouncementByOwner(dao.observeAnnouncements().first().first { it.id == noticeId }, owner).getOrThrow()

        assertEquals(2, OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first()).size)
        val emptied = repository.emptyTrashByOwner(owner).getOrThrow()
        assertEquals(2, emptied)
        assertTrue(OwnerTrashRecord.listFromJson(prefs.ownerTrashJson.first()).isEmpty())
    }
}
