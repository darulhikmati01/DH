const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "darulhikmati01@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across users, students, fee_payments, backups, admins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTime();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("admins").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("fee_payments").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloud_backups").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Unauthorized",
      email: "unauth@example.com",
      role: "PARENT",
      branchId: 1,
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Email spoofing attack: matching admin email with email_verified=false is denied SUPER_ADMIN bootstrap", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const ts = pastTime();

  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      fullName: "Spoofed Admin",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      branchId: 1,
      canViewReports: true,
      canEditRecords: true,
      canApproveRecords: true,
      canDeleteRecords: true,
      activeStatus: true,
      ownerApproved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    spoofDb.collection("admins").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: ADMIN_EMAIL,
      grantedBy: "self",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Bootstrapped verified admin can create SUPER_ADMIN profile and update other users' RBAC", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastTime();

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      fullName: "Mudir Darul Hikam01",
      email: ADMIN_EMAIL,
      phone: "+234 704 662 7557",
      role: "SUPER_ADMIN",
      branchId: 1,
      linkedStudentCodesCsv: "",
      canViewReports: true,
      canEditRecords: true,
      canApproveRecords: true,
      canDeleteRecords: true,
      activeStatus: true,
      ownerApproved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(adminDb.collection("users").get());
});

test("Standard user profile: self-registration allowed only as PARENT/STUDENT without privileges, blocks self-escalation & shadow ghost fields", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const ts = pastTime();

  // Valid Kotlin-mirrored create payload (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Amina Yusuf",
      email: "alice@example.com",
      phone: "+2348011112222",
      role: "PARENT",
      branchId: 1,
      linkedStudentCodesCsv: "DH-000001",
      optionalExternalId: "PAR-101",
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-owner CAN connect their Facebook ID after registration
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      connectedFacebookId: "fb.amina.yusuf",
      updatedAt: pastTime(500),
    })
  );

  // Non-owner CANNOT edit even their own name or phone (strict Owner-only lock)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Amina Self Edited",
      updatedAt: pastTime(400),
    })
  );

  // Self-escalation to ADMIN or injecting delegated permissions fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      canApproveRecords: true,
      delegatedPermissionsCsv: "MANAGE_SETTINGS,DELETE_RECORDS",
      updatedAt: pastTime(200),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Ghost",
      isVerified: true,
      updatedAt: pastTime(100),
    })
  );

  // Future timestamp tampering fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Future Tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered own query succeeds; unfiltered list fails for non-admin
  await assertSucceeds(
    aliceDb.collection("users").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read or modify Alice's profile, students, payments, or backups", async () => {
  const ts = pastTime(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Amina Yusuf",
      email: "alice@example.com",
      role: "PARENT",
      branchId: 1,
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .set({
        userId: ALICE_UID,
        studentCode: "DH-000001",
        fullName: "Zayd Yusuf",
        learningLevelName: "Huruuful Hikmah",
        branchName: "Main Campus",
        status: "ACTIVE",
        arrearsBalanceNgn: 0,
        createdAt: ts,
        updatedAt: ts,
      });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("fee_payments")
      .doc("RCP-DH-00001")
      .set({
        userId: ALICE_UID,
        receiptNumber: "RCP-DH-00001",
        studentCode: "DH-000001",
        studentName: "Zayd Yusuf",
        feeType: "ADMISSION",
        feePeriodKey: "Admission-2026",
        amountNgn: 5000,
        academicYear: "2026 / 2027",
        paymentDateLabel: "2026-04-01",
        receivingOfficer: "Ibrahim Abubakar",
        correctedFlag: false,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .update({ fullName: "Hijacked", updatedAt: pastTime() })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fee_payments").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cloud_backups").get()
  );
});

test("Kotlin-mirrored student, 5-tier fee payment, and cloud backup operations succeed & enforce invariants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime(5000);

  // Student create (no @DocumentId id key)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .set({
        userId: ALICE_UID,
        studentCode: "DH-000001",
        fullName: "Musa Ibrahim",
        gender: "Male",
        parentName: "Ibrahim Musa",
        parentPhone: "+2348022223333",
        learningLevelName: "Raubhatul Hikmah",
        className: "Raubhah A",
        branchName: "DARUL HIKAM01 Main Campus",
        admissionDate: "2026-04-01",
        status: "ACTIVE",
        arrearsBalanceNgn: 1000,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List subcollection (empty or populated) succeeds without existing() errors
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").get()
  );

  // Reject `@DocumentId` id field on fresh student doc
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000002")
      .set({
        id: "DH-000002",
        userId: ALICE_UID,
        studentCode: "DH-000002",
        fullName: "Bad Payload",
        learningLevelName: "Huruuful Hikmah",
        branchName: "Main Campus",
        status: "ACTIVE",
        arrearsBalanceNgn: 0,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Partial update to GRADUATED succeeds, then terminal-state locks subsequent update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .update({
        status: "GRADUATED",
        arrearsBalanceNgn: 0,
        updatedAt: pastTime(500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("DH-000001")
      .update({
        fullName: "Modified After Graduation",
        updatedAt: pastTime(100),
      })
  );

  // Fee payment create (Khatmul ₦50,000) & correction update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fee_payments")
      .doc("RCP-DH-00001")
      .set({
        userId: ALICE_UID,
        receiptNumber: "RCP-DH-00001",
        studentCode: "DH-000001",
        studentName: "Musa Ibrahim",
        feeType: "KHATMUL",
        feePeriodKey: "Khatmul-2026",
        amountNgn: 50000,
        academicYear: "2026 / 2027",
        paymentDateLabel: "2026-04-02",
        receivingOfficer: "Ibrahim Abubakar",
        correctedFlag: false,
        correctionSummary: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fee_payments")
      .doc("RCP-DH-00001")
      .update({
        amountNgn: 50000,
        correctedFlag: true,
        correctionSummary: "Verified against OPay receipt",
        updatedAt: pastTime(300),
      })
  );

  // Cloud backup create & list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_backups")
      .doc("backup_20260402")
      .set({
        userId: ALICE_UID,
        label: "Snapshot 2026-04-02",
        studentCount: 1,
        paymentCount: 1,
        totalCollectedNgn: 50000,
        exportedBy: "Amina Yusuf",
        summaryText: "1 student, 1 receipt (₦50,000)",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_backups").get()
  );
});

test("Student self-registration, app-config read-only lock, community posts/follows, and teacher study review", async () => {
  const TEACHER_UID = "teacher_789";
  const ts = pastTime(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("school_config").doc("main").set({
      schoolName: "DARUL HIKAM01",
      academicYear: "2026 / 2027",
      updatedAt: ts,
    });
    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      fullName: "Ustadh Ahmad",
      email: "ustadh@darulhikam.org",
      role: "TEACHER",
      branchId: 1,
      canViewReports: true,
      canEditRecords: true,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@darulhikam.org", email_verified: true }).firestore();

  // Student downloads app & creates default profile, then self-registers as STUDENT without privilege escalation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Zainab Musa",
      email: "alice@example.com",
      role: "PARENT",
      branchId: 1,
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Non-owner can link Facebook ID, but CANNOT edit their own role or name
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      connectedFacebookId: "fb.zainab.musa",
      updatedAt: pastTime(500),
    })
  );
  // Student CANNOT escalate to TEACHER or ADMIN, and CANNOT modify app config
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "TEACHER",
      updatedAt: pastTime(200),
    })
  );
  await assertSucceeds(aliceDb.collection("school_config").doc("main").get());
  await assertFails(
    aliceDb.collection("school_config").doc("main").update({
      schoolName: "HACKED",
      updatedAt: pastTime(200),
    })
  );

  // Student creates community Reel & follows Class
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Zainab Musa",
      authorRole: "STUDENT",
      classTag: "Aji 2: Raubhatul Hikmah",
      postType: "REEL",
      title: "Surah Al-Mulk Practice Reel",
      caption: "Sharing daily Tajweed practice with classmates.",
      mediaType: "VIDEO",
      eventDateLabel: "",
      visibility: "SCHOOL",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("community_posts").where("visibility", "==", "SCHOOL").get()
  );
  await assertSucceeds(
    aliceDb.collection("follows").doc("flw_1").set({
      followerId: ALICE_UID,
      targetId: "CLASS_2",
      targetName: "Aji 2: Raubhatul Hikmah",
      targetRole: "CLASS",
      targetType: "CLASS",
      createdAt: ts,
    })
  );

  // Student submits study recitation; CANNOT self-grade or approve; Teacher CAN review & improve
  await assertSucceeds(
    aliceDb.collection("study_submissions").doc("sub_1").set({
      studentOwnerId: ALICE_UID,
      studentCode: "DH-000010",
      studentName: "Zainab Musa",
      className: "Aji 2: Raubhatul Hikmah",
      studyCategory: "HIFZ",
      surahOrTopic: "Surah Al-Baqarah 1-15",
      studentNotes: "Practiced Madd rules",
      status: "SUBMITTED",
      gradeScore: 0,
      teacherFeedback: "",
      reviewedBy: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("study_submissions").doc("sub_1").update({
      status: "EXCELLENT",
      gradeScore: 100,
      teacherFeedback: "Fake self-grade",
      reviewedBy: "Self",
      updatedAt: pastTime(200),
    })
  );
  await assertSucceeds(
    teacherDb.collection("study_submissions").doc("sub_1").update({
      status: "VERIFIED",
      gradeScore: 92,
      teacherFeedback: "Great fluency! Lengthen Madd Munfasil to 4 counts.",
      reviewedBy: "Ustadh Ahmad",
      updatedAt: pastTime(100),
    })
  );
});

test("Single Owner exclusivity, Owner approval gate, and Owner ability to remove non-Owner users", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const ts = pastTime(5000);

  // Alice self-registers unapproved; cannot self-approve or claim SUPER_ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Fake Approve",
      email: "alice@example.com",
      role: "PARENT",
      branchId: 1,
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Student",
      email: "alice@example.com",
      role: "STUDENT",
      branchId: 1,
      optionalExternalId: "FB-ALICE-01",
      canViewReports: false,
      canEditRecords: false,
      canApproveRecords: false,
      canDeleteRecords: false,
      activeStatus: true,
      ownerApproved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ownerApproved: true,
      updatedAt: pastTime(200),
    })
  );

  // Even Owner cannot promote a second user to SUPER_ADMIN
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      ownerApproved: true,
      updatedAt: pastTime(200),
    })
  );

  // Owner approves Alice and grants granular delegated permissions
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      schoolIdNo: "DH-ADM-2026-001",
      delegatedPermissionsCsv: "MANAGE_FEES,MANAGE_DOCUMENTS",
      ownerApproved: true,
      updatedAt: pastTime(150),
    })
  );

  // Owner can remove any non-Owner user
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
});

test("Live app_state continuity doc allows owner read/write & denies cross-user or unauthenticated access", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).collection("app_state").doc("live_state").set({
      userId: ADMIN_UID,
      payloadJson: "{\"students\":[]}",
      portalSessionActive: true,
      lastRoute: "fees_dashboard",
      version: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).collection("app_state").doc("live_state").update({
      portalSessionActive: false,
      lastRoute: "home",
      version: 5,
      updatedAt: pastTime(500),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ADMIN_UID).collection("app_state").doc("live_state").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ADMIN_UID).collection("app_state").doc("live_state").set({
      userId: ADMIN_UID,
      payloadJson: "{}",
      portalSessionActive: true,
      version: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ADMIN_UID).collection("app_state").doc("live_state").get()
  );

  // One-time purge marker doc in school_config allowed only for admin
  await assertSucceeds(
    adminDb.collection("school_config").doc("legacy_purge_v5").set({
      purgedAt: ts,
      purgedBy: ADMIN_EMAIL,
    })
  );
  await assertFails(
    bobDb.collection("school_config").doc("legacy_purge_v5").set({
      purgedAt: ts,
      purgedBy: "bob",
    })
  );
});

test("portal_accounts: zero-trust cross-device auth sync, no listing, placeholder rejection, verified email & first-time bind", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const spoofAliceDb = testEnv
    .authenticatedContext("spoof_alice", { email: "alice@example.com", email_verified: false })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTime(5000);

  const validTeacher = {
    schoolIdNo: "DH-TCH-001",
    optionalExternalId: "DH-TCH-001",
    fullName: "Ustadh Musa",
    email: "alice@example.com",
    phone: "+2348012345678",
    role: "TEACHER",
    branchId: 1,
    linkedStudentCodesCsv: "",
    classOrDepartment: "Hifz A",
    passwordHash: "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
    salt: "0123456789abcdef0123456789abcdef",
    boundUid: "",
    boundDeviceId: "",
    connectedGoogleEmail: "alice@example.com",
    delegatedPermissionsCsv: "MANAGE_ATTENDANCE",
    canViewReports: true,
    canEditRecords: true,
    canApproveRecords: false,
    canDeleteRecords: false,
    activeStatus: true,
    ownerApproved: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("portal_accounts").doc("DH-TCH-001").get());
  await assertFails(unauthDb.collection("portal_accounts").get());

  // Placeholder hash & SUPER_ADMIN rejected even for Admin
  await assertFails(
    adminDb.collection("portal_accounts").doc("DH-TCH-BAD").set({
      ...validTeacher,
      schoolIdNo: "DH-TCH-BAD",
      passwordHash: "OWNER_REGISTERED",
      salt: "PENDING_RESET",
    })
  );
  await assertFails(
    adminDb.collection("portal_accounts").doc("DH-S999").set({
      ...validTeacher,
      schoolIdNo: "DH-S999",
      role: "SUPER_ADMIN",
    })
  );

  // Admin creates valid portal account
  await assertSucceeds(
    adminDb.collection("portal_accounts").doc("DH-TCH-001").set(validTeacher)
  );

  // Collection listing denied for everyone (even Admin)
  await assertFails(adminDb.collection("portal_accounts").get());
  await assertFails(aliceDb.collection("portal_accounts").get());

  // Unverified spoofed email & wrong user denied get
  await assertFails(spoofAliceDb.collection("portal_accounts").doc("DH-TCH-001").get());
  await assertFails(bobDb.collection("portal_accounts").doc("DH-TCH-001").get());

  // Verified matching email can get & claim first-time binding
  await assertSucceeds(aliceDb.collection("portal_accounts").doc("DH-TCH-001").get());
  await assertSucceeds(
    aliceDb.collection("portal_accounts").doc("DH-TCH-001").update({
      boundUid: ALICE_UID,
      boundDeviceId: "DH-DEV-ALICE1",
      connectedGoogleEmail: "alice@example.com",
      updatedAt: pastTime(1000),
    })
  );

  // Alice cannot escalate role or modify passwordHash
  await assertFails(
    aliceDb.collection("portal_accounts").doc("DH-TCH-001").update({
      role: "ADMIN",
      updatedAt: pastTime(500),
    })
  );

  // Once bound, Bob cannot read or overwrite binding
  await assertFails(bobDb.collection("portal_accounts").doc("DH-TCH-001").get());
  await assertFails(
    bobDb.collection("portal_accounts").doc("DH-TCH-001").update({
      boundUid: BOB_UID,
      boundDeviceId: "DH-DEV-BOB",
      connectedGoogleEmail: "bob@example.com",
      updatedAt: pastTime(400),
    })
  );

  // Admin can update credentials & clear binding (device reset) and delete account
  await assertSucceeds(
    adminDb.collection("portal_accounts").doc("DH-TCH-001").update({
      boundUid: "",
      boundDeviceId: "",
      updatedAt: pastTime(200),
    })
  );
  await assertSucceeds(adminDb.collection("portal_accounts").doc("DH-TCH-001").delete());
});

test("Web/internet policy: DIRECTOR, TEACHER, and ADMIN are blocked from creating students or STUDENT portal accounts", async () => {
  const ts = pastTime(5000);
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const rolesToBlock = [
    ["dir_001", "DIRECTOR", "dir@darulhikam.org"],
    ["tch_001", "TEACHER", "tch@darulhikam.org"],
    ["adm_001", "ADMIN", "adm@darulhikam.org"],
  ];

  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    for (const [uid, role, email] of rolesToBlock) {
      await db.collection("users").doc(uid).set({
        userId: uid,
        fullName: `${role} User`,
        email,
        role,
        branchId: 1,
        canViewReports: true,
        canEditRecords: true,
        canApproveRecords: false,
        canDeleteRecords: false,
        activeStatus: true,
        ownerApproved: true,
        createdAt: ts,
        updatedAt: ts,
      });
    }
    // Grant /admins doc to adm_001 to verify non-Owner admin still cannot create STUDENT portal accounts
    await db.collection("admins").doc("adm_001").set({
      uid: "adm_001",
      email: "adm@darulhikam.org",
      grantedBy: ADMIN_EMAIL,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  for (const [uid, role, email] of rolesToBlock) {
    const roleDb = testEnv
      .authenticatedContext(uid, { email, email_verified: true })
      .firestore();

    await assertFails(
      roleDb.collection("users").doc(uid).collection("students").doc("DH-STU-BLOCK").set({
        userId: uid,
        studentCode: "DH-STU-BLOCK",
        fullName: `Blocked By ${role}`,
        learningLevelName: "Huruuful Hikmah",
        branchName: "Main Campus",
        status: "ACTIVE",
        arrearsBalanceNgn: 0,
        createdAt: ts,
        updatedAt: ts,
      })
    );

    await assertFails(
      roleDb.collection("portal_accounts").doc(`DH-S-${role}`).set({
        schoolIdNo: `DH-S-${role}`,
        fullName: "Blocked Student",
        email: "blocked@example.com",
        role: "STUDENT",
        branchId: 1,
        passwordHash: "ValidSaltedPBKDF2HashValue1234567890",
        salt: "ValidSaltValue1234",
        boundUid: "",
        boundDeviceId: "",
        connectedGoogleEmail: "blocked@example.com",
        canViewReports: false,
        canEditRecords: false,
        canApproveRecords: false,
        canDeleteRecords: false,
        activeStatus: true,
        ownerApproved: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  // Verified single School Owner (isBootstrappedAdmin) CAN still create student records
  await assertSucceeds(
    ownerDb.collection("users").doc(ADMIN_UID).collection("students").doc("DH-STU-OWNER").set({
      userId: ADMIN_UID,
      studentCode: "DH-STU-OWNER",
      fullName: "Owner Registered Student",
      learningLevelName: "Huruuful Hikmah",
      branchName: "Main Campus",
      status: "ACTIVE",
      arrearsBalanceNgn: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

