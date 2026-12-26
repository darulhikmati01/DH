package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.SchoolDao
import com.example.data.local.SessionPreferences
import com.example.data.model.DelegatedPermission
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.remote.CloudPortalAccount
import com.example.data.repository.LiveStateSnapshotCodec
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
class AuthWorkflowRobolectricTest {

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
        repository = SchoolRepository(dao, prefs)
        repository.initializeDefaults()
        owner = dao.getUserBySchoolIdNo(SchoolRepository.OWNER_ID)
            ?: error("Seeded Owner account DH-S001 must exist")
    }

    @After
    fun tearDown() {
        db.close()
    }

    // CASE A & F: Register new users across all non-Owner roles -> sign out -> log in with exact ID & password
    @Test
    fun `case A and F - register all supported roles sign out and sign in with RBAC preserved`() = runTest {
        val rolesToTest = listOf(
            UserRole.DIRECTOR to "DH-DIR-101",
            UserRole.ADMIN to "DH-ADM-101",
            UserRole.MANAGER to "DH-MGR-101",
            UserRole.ACADEMIC_MANAGER to "DH-ACA-101",
            UserRole.ACCOUNTANT to "DH-ACC-101",
            UserRole.REGISTRAR to "DH-REG-101",
            UserRole.TEACHER to "DH-TCH-101",
            UserRole.PARENT to "DH-PAR-101",
            UserRole.GUARDIAN to "DH-GRD-101",
            UserRole.STUDENT to "DH-STU-101"
        )

        rolesToTest.forEachIndexed { idx, (role, idCode) ->
            val password = "DhTestPass#${idx}26"
            val email = "${role.name.lowercase()}@example.org"
            val registered = repository.registerUserByOwner(
                actor = owner,
                fullName = "Test ${role.name}",
                role = role,
                requestedSchoolIdNo = idCode,
                email = email,
                password = password,
                delegatedPermissions = role.defaultRecommendedPermissions()
            ).getOrThrow()

            assertEquals(idCode, registered.schoolIdNo)
            assertEquals(role.name, registered.role)
            assertTrue(registered.isActive)
            assertTrue(registered.isOwnerApproved)
            assertTrue(SchoolRepository.isRealPasswordHash(registered.passwordHash, registered.salt))
            assertFalse(registered.isSingleOwnerAccount())

            repository.signOut()
            assertNull(repository.getActiveUserIdOnce())
            assertFalse(repository.isPortalCredentialsVerifiedOnce())

            // Use lowercase + extra spaces to verify normalization
            val signedIn = repository.signIn(
                schoolIdOrOwnerIdentifier = "  ${idCode.lowercase()}  ",
                password = password,
                verifiedGoogleEmail = email,
                deviceId = "DH-DEV-ROLE-$idx"
            ).getOrThrow()

            assertEquals(idCode, signedIn.schoolIdNo)
            assertEquals(role.name, signedIn.role)
            assertEquals(registered.id, repository.getActiveUserIdOnce())
            assertTrue(repository.isPortalCredentialsVerifiedOnce())
        }

        // Only single Owner account is recognized as SUPER_ADMIN owner
        assertTrue(owner.isSingleOwnerAccount())
        val attemptSecondOwner = repository.registerUserByOwner(
            actor = owner,
            fullName = "Second Owner Attempt",
            role = UserRole.SUPER_ADMIN,
            requestedSchoolIdNo = "DH-S002",
            password = "StrongPassword123"
        )
        assertTrue(attemptSecondOwner.isFailure)
    }

    // CASE B & H: Export snapshot JSON (no plaintext passwords!) -> restore into fresh empty DB -> sign in again
    @Test
    fun `case B and H - snapshot export preserves PBKDF2 verifier without plaintext and survives DB restore`() = runTest {
        val plainPassword = "SecretTeacher#2026"
        val created = repository.registerUserByOwner(
            actor = owner,
            fullName = "Ustadh Ibrahim",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-TCH-555",
            email = "ibrahim.teacher@example.org",
            password = plainPassword,
            delegatedPermissions = setOf(DelegatedPermission.MANAGE_ATTENDANCE)
        ).getOrThrow()

        val snapshotJson = LiveStateSnapshotCodec.exportSnapshotJson(dao)
        assertFalse("Plaintext password must NEVER appear in snapshot JSON", snapshotJson.contains(plainPassword))
        assertFalse("ownerEncryptedPassword must NEVER appear in snapshot JSON", snapshotJson.contains("ownerEncryptedPassword"))
        val usersJson = org.json.JSONObject(snapshotJson).getJSONArray("users")
        var exportedUserJson: org.json.JSONObject? = null
        for (i in 0 until usersJson.length()) {
            val item = usersJson.getJSONObject(i)
            if (item.optString("schoolIdNo") == "DH-TCH-555") exportedUserJson = item
        }
        assertNotNull("Registered user must be present in snapshot JSON", exportedUserJson)
        assertEquals("PBKDF2 hash must be preserved in snapshot JSON", created.passwordHash, exportedUserJson?.optString("passwordHash"))
        assertEquals("PBKDF2 salt must be preserved in snapshot JSON", created.salt, exportedUserJson?.optString("salt"))

        // Restore into a completely fresh empty in-memory database (simulating app reinstall / new device restore)
        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val freshDao = freshDb.schoolDao()
            val freshRepo = SchoolRepository(freshDao, prefs)
            freshRepo.initializeDefaults()
            val restoreResult = LiveStateSnapshotCodec.restoreSnapshotJson(freshDao, snapshotJson)
            assertTrue(restoreResult.isSuccess)

            val restoredLogin = freshRepo.signIn(
                schoolIdOrOwnerIdentifier = "DH-TCH-555",
                password = plainPassword,
                verifiedGoogleEmail = "ibrahim.teacher@example.org",
                deviceId = "DH-DEV-RESTORED-1"
            ).getOrThrow()
            assertEquals("DH-TCH-555", restoredLogin.schoolIdNo)
            assertEquals(UserRole.TEACHER.name, restoredLogin.role)
            assertTrue(restoredLogin.hasPermission(DelegatedPermission.MANAGE_ATTENDANCE))
            assertFalse(restoredLogin.hasPermission(DelegatedPermission.MANAGE_SETTINGS))
        } finally {
            freshDb.close()
        }
    }

    // CASE C: Mandatory re-authentication — close/reopen NEVER auto-restores a saved session
    @Test
    fun `case C - saved session is never auto-restored and signOut clears session and last route`() = runTest {
        val teacher = repository.registerUserByOwner(
            actor = owner,
            fullName = "Mallam Yusuf",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-TCH-202",
            email = "yusuf@example.org",
            password = "TeacherPassword#1"
        ).getOrThrow()

        // Correct School ID + Password succeeds
        repository.signIn(
            schoolIdOrOwnerIdentifier = teacher.schoolIdNo,
            password = "TeacherPassword#1",
            verifiedGoogleEmail = "yusuf@example.org",
            deviceId = "DH-DEV-GOOD"
        ).getOrThrow()
        repository.saveLastRoute("fees_dashboard")
        assertTrue(repository.isPortalCredentialsVerifiedOnce())
        assertEquals(teacher.id, repository.getActiveUserIdOnce())
        assertEquals("fees_dashboard", repository.getLastRouteOnce())

        // Simulating app close/reopen: tryRestoreVerifiedSession MUST return null and wipe persisted session
        assertNull(
            repository.tryRestoreVerifiedSession(
                verifiedGoogleEmail = "yusuf@example.org",
                deviceId = "DH-DEV-GOOD"
            )
        )
        assertFalse(repository.isPortalCredentialsVerifiedOnce())
        assertNull(repository.getActiveUserIdOnce())
        assertEquals("home", repository.getLastRouteOnce())

        // Same mandatory re-login check applies to Owner account too
        repository.signIn(
            schoolIdOrOwnerIdentifier = owner.schoolIdNo,
            password = "WrongOwnerPass",
            verifiedGoogleEmail = SchoolRepository.OWNER_EMAIL,
            deviceId = "DH-DEV-OWNER"
        ).let { assertTrue(it.isFailure) }
        prefs.setActiveUserId(owner.id, credentialsVerified = true)
        assertNull(
            repository.tryRestoreVerifiedSession(
                verifiedGoogleEmail = SchoolRepository.OWNER_EMAIL,
                deviceId = "DH-DEV-OWNER"
            )
        )
        assertFalse(repository.isPortalCredentialsVerifiedOnce())
        assertNull(repository.getActiveUserIdOnce())

        // Empty School ID, empty password, and both empty are rejected cleanly
        assertTrue(repository.signIn("", "TeacherPassword#1", "yusuf@example.org", "DH-DEV-GOOD").isFailure)
        assertTrue(repository.signIn("DH-TCH-202", "", "yusuf@example.org", "DH-DEV-GOOD").isFailure)
        assertTrue(repository.signIn("   ", "   ", "yusuf@example.org", "DH-DEV-GOOD").isFailure)

        // Sign in again, visit a protected route, then confirm signOut clears session + lastRoute
        repository.signIn(
            schoolIdOrOwnerIdentifier = teacher.schoolIdNo,
            password = "TeacherPassword#1",
            verifiedGoogleEmail = "yusuf@example.org",
            deviceId = "DH-DEV-GOOD"
        ).getOrThrow()
        repository.saveLastRoute("student_records")
        repository.signOut()
        assertFalse(repository.isPortalCredentialsVerifiedOnce())
        assertNull(repository.getActiveUserIdOnce())
        assertEquals("home", repository.getLastRouteOnce())
    }

    // CASE D & E: Wrong password & nonexistent School ID rejected with clear non-leaking errors
    @Test
    fun `case D and E - wrong password and nonexistent school ID denied cleanly`() = runTest {
        repository.registerUserByOwner(
            actor = owner,
            fullName = "Zainab Musa",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "DH-STU-303",
            password = "CorrectPassword#9"
        ).getOrThrow()

        val wrongPass = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-STU-303",
            password = "WrongPassword#0",
            deviceId = "DH-DEV-BADPASS"
        )
        assertTrue(wrongPass.isFailure)
        assertTrue(wrongPass.exceptionOrNull()?.message.orEmpty().contains("Incorrect password", ignoreCase = true))

        val missingId = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-NOPE-999",
            password = "SomePassword#1",
            deviceId = "DH-DEV-MISSING"
        )
        assertTrue(missingId.isFailure)
        assertNotNull(missingId.exceptionOrNull()?.message)

        // Owner wrong password also rejected
        val ownerWrongPass = repository.signIn(
            schoolIdOrOwnerIdentifier = SchoolRepository.OWNER_ID,
            password = "NotTheOwnerPassword",
            deviceId = "DH-DEV-OWNER-BAD"
        )
        assertTrue(ownerWrongPass.isFailure)
    }

    // CASE G: Existing GOOGLE_AUTH placeholder collision, legacy OWNER_REGISTERED hash, and cloud backfill
    @Test
    fun `case G - GOOGLE_AUTH placeholder does not block Owner registration or School ID login`() = runTest {
        val memberEmail = "aminu.parent@example.org"

        // Simulate Layer 1 Google Sign-In auto-creating a placeholder row with no School ID
        val placeholder = repository.syncSignedInGoogleUser(
            fullName = "Aminu Google",
            email = memberEmail,
            phone = "",
            role = UserRole.PARENT,
            branchId = 1L,
            linkedStudentCodesCsv = "",
            canViewReports = false,
            canEditRecords = false,
            canApproveRecords = false,
            canDeleteRecords = false,
            isActive = true,
            ownerApproved = false
        )!!
        assertEquals("GOOGLE_AUTH", placeholder.passwordHash)

        // Calling syncSignedInGoogleUser again MUST NOT duplicate the account
        val again = repository.syncSignedInGoogleUser(
            fullName = "Aminu Google",
            email = memberEmail,
            phone = "",
            role = UserRole.PARENT,
            branchId = 1L,
            linkedStudentCodesCsv = "",
            canViewReports = false,
            canEditRecords = false,
            canApproveRecords = false,
            canDeleteRecords = false,
            isActive = true,
            ownerApproved = false
        )!!
        assertEquals(placeholder.id, again.id)

        // Owner registers the member with their real School ID + password (merges cleanly over placeholder)
        val registered = repository.registerUserByOwner(
            actor = owner,
            fullName = "Alhaji Aminu",
            role = UserRole.PARENT,
            requestedSchoolIdNo = "DH-PAR-777",
            email = memberEmail,
            password = "ParentSecure#77"
        ).getOrThrow()
        assertEquals("DH-PAR-777", registered.schoolIdNo)
        assertTrue(SchoolRepository.isRealPasswordHash(registered.passwordHash, registered.salt))

        val signedIn = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-PAR-777",
            password = "ParentSecure#77",
            verifiedGoogleEmail = memberEmail,
            deviceId = "DH-DEV-AMINU"
        ).getOrThrow()
        assertEquals("DH-PAR-777", signedIn.schoolIdNo)

        // Also verify upsertPortalAccountFromCloud cleanly merges over a fresh GOOGLE_AUTH placeholder
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("CloudMember#88", salt)
        val placeholder2 = repository.syncSignedInGoogleUser(
            fullName = "Fatima Placeholder",
            email = "fatima.stu@example.org",
            phone = "",
            role = UserRole.PARENT,
            branchId = 1L,
            linkedStudentCodesCsv = "",
            canViewReports = false,
            canEditRecords = false,
            canApproveRecords = false,
            canDeleteRecords = false,
            isActive = true,
            ownerApproved = false
        )!!
        val merged = repository.upsertPortalAccountFromCloud(
            CloudPortalAccount(
                schoolIdNo = "DH-STU-888",
                fullName = "Fatima Bello",
                email = "fatima.stu@example.org",
                role = UserRole.STUDENT.name,
                passwordHash = hash,
                salt = salt,
                connectedGoogleEmail = "fatima.stu@example.org",
                activeStatus = true,
                ownerApproved = true
            )
        )
        assertNotNull(merged)
        assertEquals(placeholder2.id, merged?.id)
        val fatimaLogin = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-STU-888",
            password = "CloudMember#88",
            verifiedGoogleEmail = "fatima.stu@example.org",
            deviceId = "DH-DEV-FATIMA"
        ).getOrThrow()
        assertEquals("DH-STU-888", fatimaLogin.schoolIdNo)
        assertEquals(UserRole.STUDENT.name, fatimaLogin.role)
    }

    @Test
    fun `case G2 - non-Owner registration awaits Owner credentials and login works once issued`() = runTest {
        val teacher = repository.registerUserByOwner(
            actor = owner,
            fullName = "Ustadh Kabir",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-TCH-404",
            password = "TeacherPass#404",
            delegatedPermissions = setOf(DelegatedPermission.MANAGE_STUDENTS)
        ).getOrThrow()

        val pendingStudent = repository.registerUserByOwner(
            actor = teacher,
            fullName = "Sadiq Lawal",
            role = UserRole.STUDENT,
            password = "IgnoredPassword123"
        ).getOrThrow()
        assertEquals(SchoolRepository.AWAITING_OWNER_CREDENTIALS, pendingStudent.passwordHash)
        assertFalse(pendingStudent.isOwnerApproved)

        // Cannot sign in before Owner issues real credentials
        assertTrue(
            repository.signIn(
                schoolIdOrOwnerIdentifier = pendingStudent.schoolIdNo,
                password = "IgnoredPassword123",
                deviceId = "DH-DEV-SADIQ"
            ).isFailure
        )

        // Owner approves and issues permanent School ID + Password
        val issued = repository.approvePendingRegistrationWithCredentials(
            actor = owner,
            target = pendingStudent,
            newSchoolIdNo = "DH-STU-405",
            newPassword = "SadiqIssued#405"
        ).getOrThrow()
        assertEquals("DH-STU-405", issued.schoolIdNo)

        val loggedIn = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-STU-405",
            password = "SadiqIssued#405",
            deviceId = "DH-DEV-SADIQ"
        ).getOrThrow()
        assertEquals("DH-STU-405", loggedIn.schoolIdNo)
    }

    @Test
    fun `validation - duplicate School IDs invalid ID format device lock privacy and short student password`() = runTest {
        val first = repository.registerUserByOwner(
            actor = owner,
            fullName = "First User",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "DH-DUP-001",
            email = "first.dup@example.org",
            password = "FirstPassword#1"
        ).getOrThrow()

        // Duplicate School ID on registration is rejected
        val dupReg = repository.registerUserByOwner(
            actor = owner,
            fullName = "Second User",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "dh-dup-001",
            password = "SecondPassword#1"
        )
        assertTrue(dupReg.isFailure)

        // Email-style ID rejected
        val emailAsId = repository.registerUserByOwner(
            actor = owner,
            fullName = "Bad Id User",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "bad@example.com",
            password = "ValidPassword#1"
        )
        assertTrue(emailAsId.isFailure)

        // Second valid user cannot be edited to collide with first's School ID
        val second = repository.registerUserByOwner(
            actor = owner,
            fullName = "Second Valid",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "DH-DUP-002",
            email = "second.dup@example.org",
            password = "SecondPassword#2"
        ).getOrThrow()
        val collisionUpdate = repository.updateUserPermissions(
            second.copy(schoolIdNo = "dh-dup-001"),
            owner
        )
        assertTrue(collisionUpdate.isFailure)

        // Device-lock error must NOT leak the first user's School ID or email
        repository.signIn(
            schoolIdOrOwnerIdentifier = first.schoolIdNo,
            password = "FirstPassword#1",
            deviceId = "DH-DEV-SHARED"
        ).getOrThrow()
        val secondSameDevice = repository.signIn(
            schoolIdOrOwnerIdentifier = second.schoolIdNo,
            password = "SecondPassword#2",
            deviceId = "DH-DEV-SHARED"
        )
        assertTrue(secondSameDevice.isFailure)
        val errMsg = secondSameDevice.exceptionOrNull()?.message.orEmpty()
        assertFalse("Device-lock error leaked first user ID", errMsg.contains("DH-DUP-001", ignoreCase = true))
        assertFalse("Device-lock error leaked first user email", errMsg.contains("first.dup@example.org", ignoreCase = true))

        // Short student password (< 6 chars) must fail fast instead of silently skipping login creation
        val branch = dao.observeBranches().first().first()
        val level = dao.observeQuranLevels().first().first()
        var threw = false
        try {
            repository.registerStudentDirectly(
                fullName = "Short Pass Student",
                dateOfBirth = "2015-01-01",
                gender = "Male",
                photoUri = "",
                homeAddress = "Kano",
                parentName = "Parent",
                parentPhone = "08000000000",
                parentEmail = "",
                emergencyContact = "08000000000",
                previousExperience = "",
                level = level,
                schoolClass = null,
                branch = branch,
                admissionDate = "2026-04-01",
                arrearsNgn = 0,
                actor = owner,
                initialPortalPassword = "123"
            )
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Short initial student password must throw IllegalArgumentException", threw)
    }

    @Test
    fun `official director DH-D001 is seeded idempotently with RBAC and separate from Owner`() = runTest {
        val director = dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID)
        assertNotNull("DH-D001 Director must be seeded", director)
        requireNotNull(director)
        assertEquals(SchoolRepository.DIRECTOR_FULL_NAME, director.fullName)
        assertEquals(SchoolRepository.DIRECTOR_EMAIL, director.email)
        assertEquals(SchoolRepository.DIRECTOR_HOME_ADDRESS, director.homeAddress)
        assertEquals(UserRole.DIRECTOR.name, director.role)
        assertEquals(SchoolRepository.DIRECTOR_EMAIL, director.connectedGoogleEmail)
        assertTrue(director.isActive)
        assertTrue(director.isOwnerApproved)
        assertFalse(director.isSingleOwnerAccount())
        assertTrue(SchoolRepository.isRealPasswordHash(director.passwordHash, director.salt))
        assertTrue(director.hasPermission(DelegatedPermission.MANAGE_STUDENTS))
        assertFalse(director.hasPermission(DelegatedPermission.MANAGE_SETTINGS))

        // Owner DH-S001 remains untouched and distinct
        assertEquals(SchoolRepository.OWNER_ID, owner.schoolIdNo)
        assertTrue(owner.isSingleOwnerAccount())

        // Wrong password rejected cleanly
        val badLogin = repository.signIn(
            schoolIdOrOwnerIdentifier = "dh-d001",
            password = "WrongDirectorPassword",
            verifiedGoogleEmail = SchoolRepository.DIRECTOR_EMAIL,
            deviceId = "DH-DEV-DIR-TEST"
        )
        assertTrue(badLogin.isFailure)

        // Updating Director password to a new real hash must NOT be overwritten on re-seed
        val customSalt = PasswordHasher.generateSalt()
        val customHash = PasswordHasher.hashPassword("CustomNewPass#99", customSalt)
        dao.updateUser(director.copy(passwordHash = customHash, salt = customSalt))
        repository.initializeDefaults()
        val afterReseed = dao.getUserBySchoolIdNo(SchoolRepository.DIRECTOR_ID)!!
        assertEquals(customHash, afterReseed.passwordHash)
    }

    // TESTS 4, 5 & 6: Duplicate activation blocked without overwrite; already-activated login succeeds;
    // second device blocked until Owner clears cloud binding (boundUid="", boundDeviceId="").
    @Test
    fun `tests 4 5 and 6 - duplicate activation preserves credentials and second device works after Owner reset`() = runTest {
        val originalPass = "OriginalPass#2026"
        val created = repository.registerUserByOwner(
            actor = owner,
            fullName = "Amina Bello",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-ACT-001",
            email = "amina.bello@example.org",
            password = originalPass
        ).getOrThrow()

        // TEST 4: Attempting to register or duplicate-activate the same School ID must fail without overwriting password/profile
        val duplicateAttempt = repository.registerUserByOwner(
            actor = owner,
            fullName = "Impostor Name",
            role = UserRole.ADMIN,
            requestedSchoolIdNo = "dh-act-001",
            email = "impostor@example.org",
            password = "HijackedPassword#99"
        )
        assertTrue("Duplicate activation must fail", duplicateAttempt.isFailure)
        val preserved = dao.getUserBySchoolIdNo("DH-ACT-001")!!
        assertEquals("Amina Bello", preserved.fullName)
        assertEquals(UserRole.TEACHER.name, preserved.role)
        assertEquals(created.passwordHash, preserved.passwordHash)

        // TEST 5: Already activated account logs in cleanly on Phone 1
        val phone1Login = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-ACT-001",
            password = originalPass,
            verifiedGoogleEmail = "amina.bello@example.org",
            deviceId = "DH-PHONE-1"
        ).getOrThrow()
        assertEquals("DH-PHONE-1", phone1Login.boundDeviceId)

        // Re-login on same authorized device succeeds even though already activated
        repository.signOut()
        val repeatPhone1Login = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-ACT-001",
            password = originalPass,
            verifiedGoogleEmail = "amina.bello@example.org",
            deviceId = "DH-PHONE-1"
        ).getOrThrow()
        assertEquals("DH-ACT-001", repeatPhone1Login.schoolIdNo)

        // TEST 6a: Second device is blocked while bound to Phone 1
        repository.signOut()
        val phone2Blocked = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-ACT-001",
            password = originalPass,
            verifiedGoogleEmail = "amina.bello@example.org",
            deviceId = "DH-PHONE-2"
        )
        assertTrue("Second device must be blocked while bound to Phone 1", phone2Blocked.isFailure)

        // TEST 6b: Owner clears binding in Firestore (boundUid="", boundDeviceId="") -> cloud sync clears local lock
        val cleared = repository.upsertPortalAccountFromCloud(
            CloudPortalAccount(
                schoolIdNo = "DH-ACT-001",
                fullName = "Amina Bello",
                email = "amina.bello@example.org",
                role = UserRole.TEACHER.name,
                passwordHash = preserved.passwordHash,
                salt = preserved.salt,
                boundUid = "",
                boundDeviceId = "",
                connectedGoogleEmail = "amina.bello@example.org",
                activeStatus = true,
                ownerApproved = true
            )
        )
        assertNotNull(cleared)
        assertEquals("Cleared cloud binding must clear local boundDeviceId", "", cleared?.boundDeviceId)

        // Now Phone 2 logs in cleanly!
        val phone2Allowed = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-ACT-001",
            password = originalPass,
            verifiedGoogleEmail = "amina.bello@example.org",
            deviceId = "DH-PHONE-2"
        ).getOrThrow()
        assertEquals("DH-PHONE-2", phone2Allowed.boundDeviceId)

        // Also verify CloudPortalAccount.toAdminUpdateMap preserves existing boundDeviceId when clearBinding = false
        val updateMapPreserve = CloudPortalAccount(
            schoolIdNo = "DH-ACT-001",
            fullName = "Amina Bello",
            passwordHash = preserved.passwordHash,
            salt = preserved.salt,
            boundDeviceId = ""
        ).toAdminUpdateMap(clearBinding = false)
        assertFalse("clearBinding=false must not wipe boundDeviceId", updateMapPreserve.containsKey("boundDeviceId"))

        val updateMapClear = CloudPortalAccount(
            schoolIdNo = "DH-ACT-001",
            fullName = "Amina Bello",
            passwordHash = preserved.passwordHash,
            salt = preserved.salt,
            boundDeviceId = ""
        ).toAdminUpdateMap(clearBinding = true)
        assertEquals("", updateMapClear["boundUid"])
        assertEquals("", updateMapClear["boundDeviceId"])
    }

    // TEST 7: Student & Guardian profiles and linked student codes load accurately after login
    @Test
    fun `test 7 - student and guardian profiles load with linked codes after login`() = runTest {
        val studentPass = "StudentLogin#7"
        val guardianPass = "GuardianLogin#7"
        val branch = dao.observeBranches().first().first()
        val level = dao.observeQuranLevels().first().first()

        val savedStudent = repository.registerStudentWithFullProfile(
            studentDraft = com.example.data.model.StudentEntity(
                studentCode = "",
                fullName = "Musa Abdullahi",
                surname = "Abdullahi",
                dateOfBirth = "2014-05-10",
                gender = "Male",
                homeAddress = "Kano",
                parentName = "Abdullahi Musa",
                parentPhone = "08011112222",
                parentEmail = "guardian.musa@example.org",
                studentEmail = "musa.student@example.org",
                emergencyContact = "08011112222",
                previousExperience = "",
                learningLevelId = level.id,
                learningLevelName = level.name,
                className = "Hifz A",
                branchId = branch.id,
                branchName = branch.name,
                admissionYear = 2026,
                admissionDate = "2026-04-01"
            ),
            manualStudentId = "DH-STU-707",
            manualPassword = studentPass,
            actor = owner
        ).getOrThrow()
        assertEquals("DH-STU-707", savedStudent.studentCode)

        val studentLogin = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-STU-707",
            password = studentPass,
            verifiedGoogleEmail = "musa.student@example.org",
            deviceId = "DH-DEV-STU707"
        ).getOrThrow()
        assertEquals(UserRole.STUDENT.name, studentLogin.role)
        assertEquals("DH-STU-707", studentLogin.linkedStudentCodesCsv)
        assertEquals("musa.student@example.org", studentLogin.connectedGoogleEmail)

        repository.signOut()
        repository.registerUserByOwner(
            actor = owner,
            fullName = "Abdullahi Musa",
            role = UserRole.GUARDIAN,
            requestedSchoolIdNo = "DH-GRD-707",
            email = "guardian.musa@example.org",
            linkedStudentCodesCsv = "DH-STU-707",
            password = guardianPass
        ).getOrThrow()

        val guardianLogin = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-GRD-707",
            password = guardianPass,
            verifiedGoogleEmail = "guardian.musa@example.org",
            deviceId = "DH-DEV-GRD707"
        ).getOrThrow()
        assertEquals(UserRole.GUARDIAN.name, guardianLogin.role)
        assertEquals("DH-STU-707", guardianLogin.linkedStudentCodesCsv)
    }

    // TEST 8, 9 & 10: Clear distinct error messages, placeholder protection, bulk approve safety, and RBAC isolation
    @Test
    fun `tests 8 9 and 10 - distinct errors placeholder protection and RBAC isolation`() = runTest {
        // TEST 8: Unregistered School ID returns clear "Account not found"
        val notFound = repository.signIn(
            schoolIdOrOwnerIdentifier = "DH-GHOST-999",
            password = "SomePassword#1",
            deviceId = "DH-DEV-GHOST"
        )
        assertTrue(notFound.isFailure)
        assertTrue(
            "Expected 'not found' message, got: ${notFound.exceptionOrNull()?.message}",
            notFound.exceptionOrNull()?.message.orEmpty().contains("not found", ignoreCase = true)
        )

        // Placeholder row cannot be approved by Owner or bulk approveAllPendingUsers
        val placeholder = repository.syncSignedInGoogleUser(
            fullName = "Unissued Member",
            email = "unissued@example.org",
            phone = "",
            role = UserRole.PARENT,
            branchId = 1L,
            linkedStudentCodesCsv = "",
            canViewReports = false,
            canEditRecords = false,
            canApproveRecords = false,
            canDeleteRecords = false,
            isActive = true,
            ownerApproved = false
        )!!
        val approvePlaceholder = repository.approveUserByOwner(placeholder, approved = true, actor = owner)
        assertTrue("approveUserByOwner must reject placeholder passwordHash", approvePlaceholder.isFailure)

        // Bulk approve must skip placeholder rows
        repository.approveAllPendingUsersByOwner(owner).getOrThrow()
        val afterBulk = dao.getUserByEmail("unissued@example.org")!!
        assertFalse("approveAllPendingUsers must NOT approve placeholder rows", afterBulk.isOwnerApproved)

        // Real-hash account with isOwnerApproved=false returns distinct "not activated" error
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("WaitingPass#1", salt)
        dao.insertUser(
            UserAccountEntity(
                fullName = "Waiting User",
                email = "waiting@example.org",
                phone = "",
                passwordHash = hash,
                salt = salt,
                role = UserRole.TEACHER.name,
                branchId = 1L,
                schoolIdNo = "DH-WAIT-001",
                isActive = true,
                isOwnerApproved = false
            )
        )
        val notActivated = repository.signIn("DH-WAIT-001", "WaitingPass#1", deviceId = "DH-DEV-WAIT")
        assertTrue(notActivated.isFailure)
        assertTrue(
            "Expected 'not activated' message, got: ${notActivated.exceptionOrNull()?.message}",
            notActivated.exceptionOrNull()?.message.orEmpty().contains("not activated", ignoreCase = true)
        )

        // Suspended account (isActive = false) returns distinct "suspended" error
        val waitingRow = dao.getUserBySchoolIdNo("DH-WAIT-001")!!
        dao.updateUser(waitingRow.copy(isOwnerApproved = true, isActive = false))
        val suspended = repository.signIn("DH-WAIT-001", "WaitingPass#1", deviceId = "DH-DEV-WAIT")
        assertTrue(suspended.isFailure)
        assertTrue(
            "Expected 'suspended' message, got: ${suspended.exceptionOrNull()?.message}",
            suspended.exceptionOrNull()?.message.orEmpty().contains("suspended", ignoreCase = true)
        )

        // registerStudentWithFullProfile rejects spaces and '@' in manual ID
        val branch = dao.observeBranches().first().first()
        val level = dao.observeQuranLevels().first().first()
        val badIdStudent = repository.registerStudentWithFullProfile(
            studentDraft = com.example.data.model.StudentEntity(
                studentCode = "",
                fullName = "Bad Id Student",
                dateOfBirth = "2015-01-01",
                gender = "Male",
                homeAddress = "Kano",
                parentName = "Parent",
                parentPhone = "08000000000",
                parentEmail = "",
                emergencyContact = "08000000000",
                previousExperience = "",
                learningLevelId = level.id,
                learningLevelName = level.name,
                className = "Hifz A",
                branchId = branch.id,
                branchName = branch.name,
                admissionYear = 2026,
                admissionDate = "2026-04-01"
            ),
            manualStudentId = "DH BAD ID",
            manualPassword = "ValidPassword#1",
            actor = owner
        )
        assertTrue("Spaces in student ID must be rejected", badIdStudent.isFailure)

        // TEST 10: RBAC isolation — student and guardian cannot approve/reset/register admins or change permissions
        val student = repository.registerUserByOwner(
            actor = owner,
            fullName = "Isolated Student",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "DH-ISO-001",
            password = "StudentPass#1"
        ).getOrThrow()
        assertFalse(student.hasPermission(DelegatedPermission.MANAGE_SETTINGS))
        assertFalse(student.hasPermission(DelegatedPermission.MANAGE_USERS))
        assertTrue(repository.approveUserByOwner(waitingRow, true, student).isFailure)
        assertTrue(repository.resetUserPasswordByOwner(waitingRow, "NewPass#123", student).isFailure)
        assertTrue(
            repository.registerUserByOwner(
                actor = student,
                fullName = "Evil Admin",
                role = UserRole.ADMIN,
                requestedSchoolIdNo = "DH-EVIL-01",
                password = "EvilPassword#1"
            ).isFailure
        )
        assertTrue(repository.updateUserPermissions(waitingRow.copy(role = UserRole.ADMIN.name), student).isFailure)

        // SecurityNotificationHelper classifies all new distinct messages properly
        val helper = com.example.ui.security.SecurityNotificationHelper
        assertEquals(
            com.example.ui.security.LoginFailureNoticeType.INVALID_ID,
            helper.classifyLoginFailure(notFound.exceptionOrNull()?.message)
        )
        assertEquals(
            com.example.ui.security.LoginFailureNoticeType.PENDING_APPROVAL,
            helper.classifyLoginFailure(notActivated.exceptionOrNull()?.message)
        )
        assertEquals(
            com.example.ui.security.LoginFailureNoticeType.DEACTIVATED_ACCOUNT,
            helper.classifyLoginFailure(suspended.exceptionOrNull()?.message)
        )
        assertEquals(
            com.example.ui.security.LoginFailureNoticeType.BLOCKED_DEVICE,
            helper.classifyLoginFailure("This School ID is already activated on another Google account or device.")
        )
    }

    @Test
    fun `owner device manager - lost device change device multi device limits and RBAC`() = runTest {
        val teacher = repository.registerUserByOwner(
            actor = owner,
            fullName = "Ustadh Musa",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-DEV-001",
            password = "MusaPassword#1"
        ).getOrThrow()

        val student = repository.registerUserByOwner(
            actor = owner,
            fullName = "Amina Student",
            role = UserRole.STUDENT,
            requestedSchoolIdNo = "DH-STU-DEV",
            password = "AminaPassword#1"
        ).getOrThrow()

        // 1. Initial single-device lock on Phone 1
        repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-1").getOrThrow()
        assertTrue(repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-2").isFailure)

        // 2. Non-Owner (ADMIN/TEACHER/STUDENT) cannot invoke Owner device management actions
        val admin = repository.registerUserByOwner(
            actor = owner,
            fullName = "Sub Admin",
            role = UserRole.ADMIN,
            requestedSchoolIdNo = "DH-ADM-DEV",
            password = "AdminPassword#1"
        ).getOrThrow()
        assertTrue(repository.reportUserLostDeviceByOwner(teacher, "DEV-PHONE-1", admin).isFailure)
        assertTrue(repository.generateUserDeviceChangeByOwner(teacher, teacher).isFailure)
        assertTrue(repository.setUserDeviceLimitByOwner(teacher, 3, student).isFailure)

        // 3. Lost device: Owner revokes Phone 1 -> Phone 1 stays blocked, Phone 2 succeeds
        val afterLost = repository.reportUserLostDeviceByOwner(
            target = dao.getUserBySchoolIdNo("DH-DEV-001")!!,
            lostDeviceId = "DEV-PHONE-1",
            actor = owner
        ).getOrThrow()
        assertEquals("", afterLost.boundDeviceId)
        assertTrue(dao.getApprovedDeviceById("DEV-PHONE-1")!!.isRevoked)
        assertFalse(repository.isCurrentDeviceAuthorizedForUser(afterLost, "DEV-PHONE-1"))
        assertTrue(repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-1").isFailure)
        val onPhone2 = repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-2").getOrThrow()
        assertEquals("DEV-PHONE-2", onPhone2.boundDeviceId)

        // 4. Change device: generates 6-digit code (not stored plaintext in audit log) & unlocks for Phone 3
        val (afterChange, transferCode) = repository.generateUserDeviceChangeByOwner(
            target = onPhone2,
            actor = owner
        ).getOrThrow()
        assertTrue(Regex("^\\d{6}$").matches(transferCode))
        assertEquals("", afterChange.boundDeviceId)
        val auditLogs = dao.observeAuditLogs().first()
        val changeLog = auditLogs.first { it.action == "User Device Change Authorized (Owner)" }
        assertFalse("Plaintext 6-digit code must never be persisted in audit logs", changeLog.details.contains(transferCode))
        val onPhone3 = repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-3").getOrThrow()
        assertEquals("DEV-PHONE-3", onPhone3.boundDeviceId)

        // 5. Multiple devices: Owner allows 3 devices -> existing Phone 3 stays #1, Phone 4 = #2, Phone 5 = #3, Phone 6 denied
        val multiUser = repository.setUserDeviceLimitByOwner(
            target = onPhone3,
            maxDevices = 3,
            actor = owner
        ).getOrThrow()
        assertEquals("MULTI:3", multiUser.boundDeviceId)
        assertTrue(repository.isCurrentDeviceAuthorizedForUser(multiUser, "DEV-PHONE-3"))
        repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-4").getOrThrow()
        repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-5").getOrThrow()
        val phone6Denied = repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-6")
        assertTrue(phone6Denied.isFailure)
        assertTrue(phone6Denied.exceptionOrNull()?.message.orEmpty().contains("limit reached", ignoreCase = true))

        // Revoking Phone 4 as lost frees 1 slot -> Phone 6 can now sign in while Phone 4 remains blocked
        repository.reportUserLostDeviceByOwner(
            target = dao.getUserBySchoolIdNo("DH-DEV-001")!!,
            lostDeviceId = "DEV-PHONE-4",
            actor = owner
        ).getOrThrow()
        assertTrue(repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-4").isFailure)
        repository.signIn("DH-DEV-001", "MusaPassword#1", deviceId = "DEV-PHONE-6").getOrThrow()
        assertTrue(repository.isCurrentDeviceAuthorizedForUser(dao.getUserBySchoolIdNo("DH-DEV-001")!!, "DEV-PHONE-6"))
        assertFalse(repository.isCurrentDeviceAuthorizedForUser(dao.getUserBySchoolIdNo("DH-DEV-001")!!, "DEV-PHONE-4"))
    }

    @Test
    fun `user device option tabs and pre-update notification sync tracking`() = runTest {
        val member = repository.registerUserByOwner(
            actor = owner,
            fullName = "Bello Teacher",
            role = UserRole.TEACHER,
            requestedSchoolIdNo = "DH-OPT-001",
            password = "BelloPassword#1"
        ).getOrThrow()

        // Bind to old device first
        repository.signIn("DH-OPT-001", "BelloPassword#1", deviceId = "OLD-PHONE-1").getOrThrow()

        // Wrong password is always rejected across device option tabs
        assertTrue(
            repository.submitUserDeviceOptionRequest(
                schoolIdOrEmail = "DH-OPT-001",
                password = "WrongPassword",
                option = SchoolRepository.UserDeviceOption.LOSE_DEVICE,
                deviceId = "NEW-PHONE-2"
            ).isFailure
        )

        // 1. Change device request (locked -> sends alert to Owner, not ready yet)
        val changeReq = repository.submitUserDeviceOptionRequest(
            schoolIdOrEmail = "DH-OPT-001",
            password = "BelloPassword#1",
            option = SchoolRepository.UserDeviceOption.CHANGE_DEVICE,
            userNote = "Upgraded phone",
            deviceId = "NEW-PHONE-2",
            deviceModel = "Pixel 9"
        ).getOrThrow()
        assertFalse(changeReq.canSignInImmediately)

        // 2. Lose device request (locked -> sends urgent alert to Owner)
        val loseReq = repository.submitUserDeviceOptionRequest(
            schoolIdOrEmail = "DH-OPT-001",
            password = "BelloPassword#1",
            option = SchoolRepository.UserDeviceOption.LOSE_DEVICE,
            userNote = "Lost in bus",
            deviceId = "NEW-PHONE-2"
        ).getOrThrow()
        assertFalse(loseReq.canSignInImmediately)

        // 3. Multiple device request (single device -> sends request to Owner)
        val multiReq = repository.submitUserDeviceOptionRequest(
            schoolIdOrEmail = "DH-OPT-001",
            password = "BelloPassword#1",
            option = SchoolRepository.UserDeviceOption.MULTIPLE_DEVICE,
            requestedMaxDevices = 3,
            deviceId = "NEW-PHONE-2"
        ).getOrThrow()
        assertFalse(multiReq.canSignInImmediately)

        val ownerNotices = dao.observeNotifications().first().filter { it.targetRole == UserRole.SUPER_ADMIN.name }
        assertTrue(ownerNotices.any { it.title.contains("Change Device Request") })
        assertTrue(ownerNotices.any { it.title.contains("Lost Device Reported") })
        assertTrue(ownerNotices.any { it.title.contains("Multiple Device Request") })

        // Once Owner enables MULTI:3, Multiple device tab reports ready immediately
        repository.setUserDeviceLimitByOwner(dao.getUserBySchoolIdNo(member.schoolIdNo)!!, 3, owner).getOrThrow()
        val multiReady = repository.submitUserDeviceOptionRequest(
            schoolIdOrEmail = "DH-OPT-001",
            password = "BelloPassword#1",
            option = SchoolRepository.UserDeviceOption.MULTIPLE_DEVICE,
            deviceId = "NEW-PHONE-2"
        ).getOrThrow()
        assertTrue(multiReady.canSignInImmediately)

        // Pre-update sync & broadcast notification persistence
        val syncLabel = repository.markPreUpdateSyncCompleted(25)
        assertTrue(syncLabel.startsWith("Synced"))
        assertEquals(25, repository.lastPreUpdateSyncVersion.first())
        repository.markAppUpdateNotified(25, "25.0", "Security and device manager upgrades")
        assertEquals(25, repository.getLastNotifiedUpdateVersionOnce())
        val allNotices = dao.observeNotifications().first()
        assertTrue(allNotices.any { it.targetRole == "ALL" && it.category == "UPDATE" && it.title.contains("25.0") })
    }
}
