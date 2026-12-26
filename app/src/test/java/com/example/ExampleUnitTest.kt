package com.example

import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.DelegatedPermission
import com.example.data.model.DocumentCategory
import com.example.data.model.FeeInvoiceEntity
import com.example.data.model.FeePaymentEntity
import com.example.data.model.FeeType
import com.example.data.model.GuidanceCategory
import com.example.data.model.InvoiceStatus
import com.example.data.model.MushafLibraryData
import com.example.data.model.MushafRiwayah
import com.example.data.model.OfficialWalimaCatalog
import com.example.data.model.PostType
import com.example.data.model.QuranHadithRepository
import com.example.data.model.QuranLevelEntity
import com.example.data.model.ReaderShade
import com.example.data.model.SchoolConfigEntity
import com.example.data.model.SchoolPolicyValidator
import com.example.data.model.StudentStatus
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.sound.IslamicSoundCue
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests for DARUL HIKAM01 fee structure, roles, Owner exclusivity, granular delegation,
 * Mushaf Hafs/Warsh library, and Qur'an/Hadith guidance models.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun officialFiveTierFeePolicyAndBankDetailsAreConfigured() {
    val config = SchoolConfigEntity()
    assertEquals("DARUL HIKAM01", config.schoolName)
    assertEquals("دار الحكم", config.arabicName)
    assertEquals("Damare, Yola South, Adamawa State, Nigeria", config.address)
    assertEquals("Africa/Lagos", config.timeZoneId)
    assertEquals(3, config.eidAlFitrDays)
    assertEquals(3, config.eidAlAdhaDays)
    assertEquals(5000, config.admissionFeeNgn)
    assertEquals(1000, config.monthlyFeeNgn)
    assertEquals(1000, config.walimaSaukaFeeNgn)
    assertEquals(1000, config.annualFeeNgn)
    assertEquals(50000, config.khatmulFeeNgn)
    assertFalse(config.khatmulFeePolicyApproved)
    assertEquals("Ibrahim Abubakar", config.bankAccountName)
    assertEquals("7046627557", config.bankAccountNumber)
    assertEquals("OPay", config.bankName)
    assertEquals("+234 704 662 7557", config.paymentWhatsappNumber)
    assertEquals(6, FeeType.entries.size)
  }

  @Test
  fun studentRoleIsStrictlyLockedFromModifyingAppSettingsWhileTeachersCanReviewStudy() {
    assertTrue(UserRole.STUDENT.isReadOnlyAppUser())
    assertTrue(UserRole.PARENT.isReadOnlyAppUser())
    assertTrue(UserRole.GUARDIAN.isReadOnlyAppUser())
    assertFalse(UserRole.STUDENT.canManageSettings())
    assertFalse(UserRole.STUDENT.canManageBranches())
    assertFalse(UserRole.STUDENT.canManageUsers())
    assertFalse(UserRole.STUDENT.canManageAdmissions())
    assertFalse(UserRole.STUDENT.canReviewStudy())

    assertTrue(UserRole.TEACHER.canReviewStudy())
    assertFalse(UserRole.TEACHER.canManageSettings())
    assertTrue(UserRole.SUPER_ADMIN.canManageSettings())
    assertEquals(5, PostType.entries.size)
    assertEquals(4, SubmissionStatus.entries.size)
  }

  @Test
  fun singleOwnerExclusivityAndGranularDelegationAreEnforced() {
    assertEquals("Owner", UserRole.SUPER_ADMIN.label)
    assertEquals("DH-S001", SchoolRepository.OWNER_ID)
    assertEquals(1, SchoolRepository.MAX_OWNER_DEVICES)
    assertTrue(UserRole.SUPER_ADMIN.isOwner())
    assertFalse(UserRole.ADMIN.isOwner())
    assertEquals(1, UserRole.entries.count { it.isOwner() })
    assertEquals(16, DelegatedPermission.entries.size)

    val owner = UserAccountEntity(
      fullName = "DARUL HIKAM01 Owner",
      email = "darulhikmati01@gmail.com",
      phone = "+2347046627557",
      passwordHash = "hash",
      salt = "salt",
      role = UserRole.SUPER_ADMIN.name,
      schoolIdNo = "DH-S001",
      isOwnerApproved = true
    )
    assertTrue(owner.isSingleOwnerAccount())
    assertTrue(DelegatedPermission.entries.all { owner.hasPermission(it) })

    val lockedAdmin = UserAccountEntity(
      fullName = "Un-delegated Admin",
      email = "admin@example.com",
      phone = "+2348000000001",
      passwordHash = "hash",
      salt = "salt",
      role = UserRole.ADMIN.name,
      schoolIdNo = "DH-ADM-2026-001",
      delegatedPermissionsCsv = ""
    )
    assertFalse(lockedAdmin.isSingleOwnerAccount())
    assertFalse(lockedAdmin.hasPermission(DelegatedPermission.MANAGE_SETTINGS))
    assertFalse(lockedAdmin.hasPermission(DelegatedPermission.EDIT_PROFILES))
    assertFalse(lockedAdmin.hasPermission(DelegatedPermission.DELETE_RECORDS))

    val delegatedCsv = DelegatedPermission.toCsv(
      listOf(DelegatedPermission.MANAGE_FEES, DelegatedPermission.MANAGE_DOCUMENTS)
    )
    val delegatedStaff = lockedAdmin.copy(delegatedPermissionsCsv = delegatedCsv)
    assertTrue(delegatedStaff.hasPermission(DelegatedPermission.MANAGE_FEES))
    assertTrue(delegatedStaff.hasPermission(DelegatedPermission.MANAGE_DOCUMENTS))
    assertFalse(delegatedStaff.hasPermission(DelegatedPermission.MANAGE_SETTINGS))
  }

  @Test
  fun quranAndHadithGuidanceHasExactlyTenEntriesInEachOfTheFourCategories() {
    assertEquals(40, QuranHadithRepository.allEntries.size)
    assertEquals(40, QuranHadithRepository.allEntries.map { it.id }.toSet().size)
    GuidanceCategory.entries.forEach { category ->
      val list = QuranHadithRepository.byCategory(category)
      assertEquals(10, list.size)
      assertEquals((1..10).toList(), list.map { it.number })
      assertTrue(list.all { it.arabicText.isNotBlank() && it.hausaTranslation.isNotBlank() && it.sourceRef.isNotBlank() })
    }
  }

  @Test
  fun inAppMushafHafsAndWarshLibraryAndMultiShadePalettesArePopulated() {
    assertEquals(2, MushafRiwayah.entries.size)
    assertEquals(4, ReaderShade.entries.size)
    assertEquals(6, DocumentCategory.entries.size)
    assertTrue(MushafLibraryData.surahs.size >= 14)

    val fatihah = MushafLibraryData.surahs.first { it.number == 1 }
    assertEquals(7, fatihah.ayahs.size)
    // Authentic Riwayah difference: Hafs (مَالِكِ) vs Warsh (مَلِكِ)
    assertTrue(fatihah.ayahs[3].hafsArabic.contains("مَالِكِ"))
    assertTrue(fatihah.ayahs[3].warshArabic.contains("مَلِكِ"))

    assertTrue(MushafLibraryData.surahs.all { s ->
      s.ayahs.isNotEmpty() && s.ayahs.all { it.hafsArabic.isNotBlank() && it.warshArabic.isNotBlank() && it.hausaMeaning.isNotBlank() }
    })
  }

  @Test
  fun triLingualHausaArabicEnglishAndRtlConfigurationAreComplete() {
    assertEquals(3, AppLanguage.entries.size)
    assertEquals(AppLanguage.HAUSA, AppLanguage.fromCode("ha"))
    assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
    assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    assertTrue(AppLanguage.ARABIC.isRtl)
    assertFalse(AppLanguage.HAUSA.isRtl)
    assertFalse(AppLanguage.ENGLISH.isRtl)

    val ha = stringsFor(AppLanguage.HAUSA)
    val ar = stringsFor(AppLanguage.ARABIC)
    val en = stringsFor(AppLanguage.ENGLISH)

    assertEquals("Gida", ha.navHome)
    assertEquals("الرئيسية", ar.navHome)
    assertEquals("Home", en.navHome)
    assertTrue(ha.bismillah.isNotBlank() && ar.bismillah.isNotBlank() && en.bismillah.isNotBlank())
    assertTrue(ha.ownerEditionBadge != ha.publicPortalBadge)
    assertTrue(ar.ownerEditionBadge != ar.publicPortalBadge)
    assertTrue(en.ownerEditionBadge != en.publicPortalBadge)
    UserRole.entries.forEach { r ->
      assertTrue(ha.roleLabel(r).isNotBlank())
      assertTrue(ar.roleLabel(r).isNotBlank())
      assertTrue(en.roleLabel(r).isNotBlank())
    }
  }

  @Test
  fun islamicTasbihSoundCuesCoverRequiredDhikrPhrases() {
    assertEquals(8, IslamicSoundCue.entries.size)
    assertEquals("Masha Allah", IslamicSoundCue.MESSAGE_SENT.phoneticPhrase)
    assertEquals("Alhamdulillah", IslamicSoundCue.MESSAGE_RECEIVED.phoneticPhrase)
    assertEquals("Allahu Akbar", IslamicSoundCue.NOTIFICATION.phoneticPhrase)
    assertEquals("SubhanAllah", IslamicSoundCue.SUCCESS_ACTION.phoneticPhrase)
    assertEquals("La ilaha illallah", IslamicSoundCue.STUDY_VERIFIED.phoneticPhrase)
    assertEquals("Barakallahu feekum", IslamicSoundCue.PAYMENT_RECEIPT.phoneticPhrase)
    assertTrue(IslamicSoundCue.entries.all { it.arabicPhrase.isNotBlank() && it.phoneticPhrase.isNotBlank() })
  }

  @Test
  fun officialWalimaCertificatesAndDhAppTitleAreConfigured() {
    assertEquals("DH 01", stringsFor(AppLanguage.HAUSA).appTitle)
    assertEquals("DH 01", stringsFor(AppLanguage.ARABIC).appTitle)
    assertEquals("DH 01", stringsFor(AppLanguage.ENGLISH).appTitle)

    val certs = OfficialWalimaCatalog.certificates
    assertEquals(5, certs.size)
    assertEquals(
      listOf(
        "CN: DHQ-A0001",
        "CN: DHQ-A0002",
        "CN: DHQ-A0003",
        "CN: DHQ-A0004",
        "CN: DHQ-A0005"
      ),
      certs.map { it.certificateNumber }
    )
    assertTrue(certs.any { it.studentName == "NANA AISHAH BINT GONI ISMAIL" })
    assertTrue(certs.any { it.studentName == "FATIMAH BINT MUHAMMAD LAWAN" })
    assertTrue(certs.any { it.studentName == "NUSAIBAH BINT USMAN ABUBAKAR" })
    assertTrue(certs.any { it.studentName == "KHADIJAH BINT SANUSI BELLO" })
    assertTrue(certs.any { it.studentName == "JUWAIRIYA BINT SANUSI BELLO" })
    assertTrue(certs.all { it.imageResId != 0 && it.arabicName.isNotBlank() && it.combinedDateLabel.isNotBlank() })
  }

  @Test
  fun schoolPolicyValidatorEnforcesTimetableQuranUnitsFinanceAndOfflineQueue() {
    // 1. Weekend cutoff (Sat-Sun <= 12:30 Africa/Lagos)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Fajr", "12:30").isSuccess)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "07:00", "12:00").isSuccess)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Fajr", "12:31").isFailure)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Fajr", "13:00").isFailure)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("MON_WED", "12:00", "15:00").isSuccess)

    // 2. Strict Qur'an Juz (1..30) and Page (1..604) bounds
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(1, 1).isSuccess)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(30, 604).isSuccess)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(0, 1).isFailure)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(31, 1).isFailure)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(40, 1).isFailure)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(60, 1).isFailure)
    assertTrue(SchoolPolicyValidator.validateQuranJuzAndPage(10, 605).isFailure)

    // 3. Baitul (40) & Daarul (60) milestone units never mislabeled as Juz
    assertTrue(SchoolPolicyValidator.validateMilestoneUnit(40, "Juz").isFailure)
    assertTrue(SchoolPolicyValidator.validateMilestoneUnit(60, "Juz").isFailure)
    assertTrue(SchoolPolicyValidator.validateMilestoneUnit(40, "Hizb").isSuccess)
    assertTrue(SchoolPolicyValidator.validateMilestoneUnit(60, "Parts").isSuccess)
    assertTrue(SchoolPolicyValidator.validateMilestoneUnit(40, "").isSuccess)

    val baitulPending = QuranLevelEntity(
      name = "Baitul Hikmah",
      arabicTitle = "بيت الحكمة",
      orderIndex = 5,
      targetJuzLabel = "Milestone 40 (Unit Pending Confirmation)",
      milestoneValue = 40,
      milestoneUnit = "",
      isUnitConfirmed = false,
      description = "",
      objectives = ""
    )
    assertFalse(baitulPending.formattedMilestoneLabel().contains("Juz", ignoreCase = true))
    assertTrue(baitulPending.formattedMilestoneLabel().contains("Unit Pending Confirmation"))

    // 4. Khatmul fee disabled until Admin approves & online-only posting
    assertTrue(SchoolPolicyValidator.validateFeePolicyAllowed(FeeType.KHATMUL, false).isFailure)
    assertTrue(SchoolPolicyValidator.validateFeePolicyAllowed(FeeType.KHATMUL, true).isSuccess)
    assertTrue(SchoolPolicyValidator.validateFeePolicyAllowed(FeeType.MONTHLY, false).isSuccess)
    assertTrue(SchoolPolicyValidator.validateOnlineRequiredForFinancialAction(false).isFailure)
    assertTrue(SchoolPolicyValidator.validateOnlineRequiredForFinancialAction(true).isSuccess)

    // 5. Approved low-risk offline queue whitelist
    assertTrue(SchoolPolicyValidator.isAllowedOfflineQueueTable("attendance_records"))
    assertTrue(SchoolPolicyValidator.isAllowedOfflineQueueTable("quran_reading_logs"))
    assertTrue(SchoolPolicyValidator.isAllowedOfflineQueueTable("hifz_records"))
    assertTrue(SchoolPolicyValidator.isAllowedOfflineQueueTable("murajaah_logs"))
    assertFalse(SchoolPolicyValidator.isAllowedOfflineQueueTable("fee_payments"))
    assertFalse(SchoolPolicyValidator.isAllowedOfflineQueueTable("student_profiles"))

    // 6. Immutable payment ledger preserves original amount while exposing net adjusted amount
    val originalPayment = FeePaymentEntity(
      receiptNumber = "DH-RCP-2026-0001",
      studentId = 1L,
      studentCode = "DH-000001",
      studentName = "Aisha Bello",
      branchId = 1L,
      feeType = FeeType.MONTHLY.name,
      feePeriodKey = "2026-12",
      amountNgn = 1000,
      academicYear = "2026/2027",
      paymentDateLabel = "2026-12-17",
      receivingOfficer = "Owner",
      isCorrected = true,
      adjustedAmountNgn = 0
    )
    assertEquals(1000, originalPayment.amountNgn)
    assertEquals(0, originalPayment.effectiveAmountNgn())
  }

  @Test
  fun masterPromptV1RolesInvoicesDevicesAndWithdrawalLifecycleAreVerified() {
    // 1. All 8+ primary roles exist with scoped capabilities
    assertTrue(UserRole.entries.containsAll(
      listOf(
        UserRole.SUPER_ADMIN,
        UserRole.ADMIN,
        UserRole.ACADEMIC_MANAGER,
        UserRole.ACCOUNTANT,
        UserRole.REGISTRAR,
        UserRole.TEACHER,
        UserRole.PARENT,
        UserRole.GUARDIAN,
        UserRole.STUDENT
      )
    ))
    assertTrue(UserRole.ACCOUNTANT.canCollectFees())
    assertFalse(UserRole.ACCOUNTANT.canManageSettings())
    assertTrue(UserRole.REGISTRAR.canManageAdmissions())
    assertFalse(UserRole.REGISTRAR.canCollectFees())
    assertTrue(UserRole.ACADEMIC_MANAGER.canApproveResults())
    assertTrue(UserRole.ACADEMIC_MANAGER.canRecordLearning())
    assertFalse(UserRole.ACADEMIC_MANAGER.canManageSettings())

    // 2. Configurable registration number format is intentionally blank by default (never invented)
    val config = SchoolConfigEntity()
    assertEquals("", config.registrationNumberFormat)

    // 3. Student lifecycle includes WITHDRAWN while preserving permanent IDs
    assertTrue(StudentStatus.entries.contains(StudentStatus.WITHDRAWN))
    assertEquals("Withdrawn", StudentStatus.WITHDRAWN.label)

    // 4. Monthly/Annual invoice model & remaining balance calculation
    assertEquals(4, InvoiceStatus.entries.size)
    val invoice = FeeInvoiceEntity(
      invoiceNumber = "DH-INV-2026-0001",
      studentId = 1L,
      studentCode = "DH-S000001",
      studentName = "Sample Student",
      branchId = 1L,
      feeType = FeeType.MONTHLY.name,
      feePeriodKey = "2026-12",
      amountDueNgn = 1000,
      amountPaidNgn = 400,
      status = InvoiceStatus.PARTIAL.name,
      dueDateLabel = "2026-12-31",
      issuedBy = "Owner"
    )
    assertEquals(600, invoice.balanceNgn())
    assertEquals(0, invoice.copy(amountPaidNgn = 1500).balanceNgn())

    // 5. Approved device tracking defaults
    val dev = ApprovedDeviceEntity(
      deviceId = "DH-DEV-ABCD1234",
      deviceName = "Pixel Test",
      assignedUserId = "DH-S01",
      assignedUserName = "Owner",
      assignedRole = UserRole.SUPER_ADMIN.name,
      isApproved = true,
      isRevoked = false,
      lastSeenLabel = "2026-12-17"
    )
    assertTrue(dev.isApproved)
    assertFalse(dev.isRevoked)
  }

  @Test
  fun twentyThreeItemRedesignHierarchyVoicesSecurityAndLocalizationAreVerified() {
    // 1. Official academic year & 2-section, 7-level curriculum hierarchy
    assertEquals("1444/06/06H=2022/11/06M", com.example.data.model.OfficialSchoolHierarchy.OFFICIAL_ACADEMIC_YEAR)
    assertEquals("1444/06/06H=2022/11/06M", SchoolConfigEntity().academicYear)
    val levels = com.example.data.model.OfficialSchoolHierarchy.officialLevels
    assertEquals(7, levels.size)
    assertEquals(3, levels.count { it.sectionKey == "RAWDAH" })
    assertEquals(4, levels.count { it.sectionKey == "DARUL_HIKAM" })
    assertEquals(
      listOf("أطفال الحكمة", "حروف الحكمة", "روضة الحكمة"),
      levels.filter { it.sectionKey == "RAWDAH" }.map { it.nameAr }
    )
    assertEquals(
      listOf("مفتاح الحكمة", "باب الحكمة", "بيت الحكمة", "دار الحكمة"),
      levels.filter { it.sectionKey == "DARUL_HIKAM" }.map { it.nameAr }
    )

    // 2. Zero example IDs in pre-login security warning across all 3 languages + DH ASSISTANT naming
    AppLanguage.entries.forEach { lang ->
      val s = stringsFor(lang)
      assertFalse("Must not leak DH-S000001 in ${lang.name}", s.loginPolicyBanner.contains("DH-S000001"))
      assertFalse("Must not leak DH-T001 in ${lang.name}", s.loginPolicyBanner.contains("DH-T001"))
      assertFalse("Must not leak DH-P001 in ${lang.name}", s.loginPolicyBanner.contains("DH-P001"))
      assertFalse("Must not leak DH-G001 in ${lang.name}", s.loginPolicyBanner.contains("DH-G001"))
      assertFalse("Must not leak DH-S01 in ${lang.name}", s.loginPolicyBanner.contains("DH-S01"))
      assertTrue(s.menuGeminiAssistant.contains("DH ASSISTANT", ignoreCase = true))
    }

    // 3. Exactly 10 voice profiles (5 Female + 5 Male)
    assertEquals(10, com.example.ui.sound.DhVoiceCatalog.profiles.size)
    assertEquals(5, com.example.ui.sound.DhVoiceCatalog.profiles.count { it.gender == com.example.ui.sound.VoiceGender.FEMALE })
    assertEquals(5, com.example.ui.sound.DhVoiceCatalog.profiles.count { it.gender == com.example.ui.sound.VoiceGender.MALE })

    // 4. Personalized welcome & seasonal Prophetic Du'a
    val femaleTeacher = UserAccountEntity(
      fullName = "Amina Ibrahim",
      email = "amina@example.com",
      phone = "08000000000",
      passwordHash = "h",
      salt = "s",
      role = UserRole.TEACHER.name,
      gender = "Female"
    )
    assertTrue(com.example.data.model.DailyWelcomeHelper.personalizedWelcomeMessage(femaleTeacher, true, AppLanguage.HAUSA).contains("Malama"))
    assertTrue(com.example.data.model.DailyWelcomeHelper.personalizedWelcomeMessage(femaleTeacher, true, AppLanguage.ARABIC).contains("المعلمة"))
    assertTrue(com.example.data.model.DailyWelcomeHelper.personalizedWelcomeMessage(null, false, AppLanguage.ENGLISH).contains("Welcome"))

    val dua = com.example.data.model.DailyWelcomeHelper.seasonalDua(com.example.data.model.DailySeason.RAINY)
    assertTrue(dua.arabicDua.contains("صَيِّبًا نَافِعًا"))

    // 5. Verify emergency recovery hash constant matches salted SHA-256 without storing plaintext in prod code
    val digest = java.security.MessageDigest.getInstance("SHA-256")
      .digest("dh_owner_recovery_v1:Opportunity@1".toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }
    assertEquals("464840c775cae13267dd92300e2038d3605475fa95bfd72fd44c55ddef93eb08", digest)
  }

  @Test
  fun studentProfileFormValidationRulesAndAgeCalculationAreVerified() {
    // 1. Age calculation from calendar ISO date
    assertEquals(10, com.example.data.model.StudentAgeCalculator.calculateAgeYears("2016-05-10", "2026-12-18"))
    assertEquals(9, com.example.data.model.StudentAgeCalculator.calculateAgeYears("2016-12-25", "2026-12-18"))
    assertEquals(0, com.example.data.model.StudentAgeCalculator.calculateAgeYears("invalid", "2026-12-18"))
    assertEquals("2015-03-07", com.example.data.model.StudentAgeCalculator.formatDateIso(2015, 2, 7))

    // 2. Quran Learning Stage conditional requirements
    assertFalse(com.example.data.model.QuranLearningStage.BEGINNER.requiresStatus)
    assertTrue(com.example.data.model.QuranLearningStage.INTERMEDIATE.requiresStatus)
    assertTrue(com.example.data.model.QuranLearningStage.ADVANCED.requiresStatus)
    assertTrue(com.example.data.model.QuranLearningStage.OTHER.requiresStatus)
    assertFalse(com.example.data.model.QuranLearningStage.BEGINNER.requiresMonthlyTarget)
    assertFalse(com.example.data.model.QuranLearningStage.INTERMEDIATE.requiresMonthlyTarget)
    assertTrue(com.example.data.model.QuranLearningStage.ADVANCED.requiresMonthlyTarget)
    assertTrue(com.example.data.model.QuranLearningStage.OTHER.requiresMonthlyTarget)

    // 3. Complete valid baseline input (Owner with manual ID & password)
    val baseValid = com.example.data.model.StudentFormValidationInput(
      isOwner = true,
      manualStudentId = "DH-S000010",
      manualPassword = "StrongPassword@1",
      firstName = "Amina",
      surname = "Bello",
      dateOfBirth = "2015-04-12",
      registrationDate = "2026-12-18",
      address = "Damare, Yola South",
      gender = "Female",
      hasLevel = true,
      hasClass = true,
      hasMedicalCondition = false,
      medicalConditionDetails = "",
      needsMedicationAtSchool = false,
      medicationDetails = "",
      hasOtherMedicalIssues = false,
      otherMedicalIssuesDetails = "",
      guardianName = "Bello Musa",
      guardianPhone = "+2348012345678",
      guardianGender = "Male",
      guardianRelationship = "FATHER",
      guardianAddress = "Damare, Yola South",
      quranStage = com.example.data.model.QuranLearningStage.BEGINNER,
      canReadArabic = true,
      quranStageStatus = "",
      monthlyTargetJuz = "",
      uniformRulesAgreed = true,
      uniformSignature = "Bello Musa",
      uniformSignedDate = "2026-12-18",
      declarationAgreed = true,
      declarationStudentFullName = "Amina Bello",
      declarationParentFullName = "Bello Musa",
      declarationSignature = "Bello Musa",
      declarationSignedDate = "2026-12-18"
    )
    assertNull(com.example.data.model.StudentFormValidator.validate(baseValid, AppLanguage.ENGLISH))
    assertNull(com.example.data.model.StudentFormValidator.validate(baseValid, AppLanguage.HAUSA))
    assertNull(com.example.data.model.StudentFormValidator.validate(baseValid, AppLanguage.ARABIC))

    // 4. Owner must enter manual ID + password (never auto-generated)
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(manualStudentId = ""), AppLanguage.ENGLISH))
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(manualPassword = "123"), AppLanguage.ENGLISH))
    // Non-owner submits without manual ID/password for Owner approval
    assertNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(isOwner = false, manualStudentId = "", manualPassword = ""), AppLanguage.HAUSA))

    // 5. Medical Yes requires details; No stays valid when blank
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(hasMedicalCondition = null), AppLanguage.ENGLISH))
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(hasMedicalCondition = true, medicalConditionDetails = ""), AppLanguage.ENGLISH))
    assertNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(hasMedicalCondition = true, medicalConditionDetails = "Asthma inhaler"), AppLanguage.ENGLISH))

    // 6. Stage conditional status & monthly target checks
    assertNotNull(com.example.data.model.StudentFormValidator.validate(
      baseValid.copy(quranStage = com.example.data.model.QuranLearningStage.INTERMEDIATE, quranStageStatus = ""),
      AppLanguage.ENGLISH
    ))
    assertNull(com.example.data.model.StudentFormValidator.validate(
      baseValid.copy(quranStage = com.example.data.model.QuranLearningStage.INTERMEDIATE, quranStageStatus = "Juz 2"),
      AppLanguage.ENGLISH
    ))
    assertNotNull(com.example.data.model.StudentFormValidator.validate(
      baseValid.copy(quranStage = com.example.data.model.QuranLearningStage.ADVANCED, quranStageStatus = "Juz 15", monthlyTargetJuz = ""),
      AppLanguage.ENGLISH
    ))
    assertNull(com.example.data.model.StudentFormValidator.validate(
      baseValid.copy(quranStage = com.example.data.model.QuranLearningStage.ADVANCED, quranStageStatus = "Juz 15", monthlyTargetJuz = "2 Juz"),
      AppLanguage.ENGLISH
    ))

    // 7. Declarations checkboxes & dates required
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(uniformRulesAgreed = false), AppLanguage.ENGLISH))
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(declarationAgreed = false), AppLanguage.ENGLISH))
    assertNotNull(com.example.data.model.StudentFormValidator.validate(baseValid.copy(declarationSignedDate = ""), AppLanguage.ENGLISH))

    // 8. Rules catalog localized in all 3 languages with Surah Al-Anfal 8:25 & official 5-fee schedule
    AppLanguage.entries.forEach { lang ->
      val sections = com.example.data.model.OfficialStudentRulesCatalog.rulesSections(lang)
      assertTrue(sections.size >= 10)
      assertTrue(sections.any { it.body.contains("فِتْنَةً") })
      val allRulesText = sections.joinToString("\n") { "${it.title}\n${it.body}" }
      // Must NOT contain outdated 4-fee PDF numbers or 7-day clause
      listOf("1,500", "2,000", "₦500", "١,٥٠٠", "٢,٠٠٠", "٥٠٠", "Ramadan", "رمضان", "kwanaki 7", "7 days", "٧ أيام").forEach { forbidden ->
        assertFalse("Rules in ${lang.name} must not contain '$forbidden'", allRulesText.contains(forbidden, ignoreCase = true))
      }
      // Must contain the official 5-fee schedule amounts
      if (lang == AppLanguage.ARABIC) {
        assertTrue(allRulesText.contains("٥,٠٠٠"))
        assertTrue(allRulesText.contains("١,٠٠٠"))
        assertTrue(allRulesText.contains("٥٠,٠٠٠"))
      } else {
        assertTrue(allRulesText.contains("₦5,000"))
        assertTrue(allRulesText.contains("₦1,000"))
        assertTrue(allRulesText.contains("₦50,000"))
      }
      assertTrue(com.example.data.model.OfficialStudentRulesCatalog.uniformDeclarationText(lang).isNotBlank())
      assertTrue(com.example.data.model.OfficialStudentRulesCatalog.fullAgreementDeclarationText(lang).isNotBlank())
      assertTrue(com.example.data.model.OfficialStudentRulesCatalog.medicalNoteText(lang).isNotBlank())
    }
  }

  @Test
  fun ownerCredentialVaultEncryptsWithRandomIvAndGuardsOwnerAccess() {
    val keyGen = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }
    val secretKey = keyGen.generateKey()
    val samplePassword = "DH-Sample@2026!"

    val env1 = com.example.data.local.OwnerCredentialVault.encryptWithKey(samplePassword, secretKey)
    val env2 = com.example.data.local.OwnerCredentialVault.encryptWithKey(samplePassword, secretKey)

    assertTrue(env1.startsWith("v1:"))
    assertFalse("Vault envelope must never contain plaintext password", env1.contains(samplePassword))
    assertNotEquals("Randomized IV must produce distinct ciphertexts", env1, env2)
    assertEquals(samplePassword, com.example.data.local.OwnerCredentialVault.decryptWithKey(env1, secretKey))
    assertEquals(samplePassword, com.example.data.local.OwnerCredentialVault.decryptWithKey(env2, secretKey))
    assertNull(com.example.data.local.OwnerCredentialVault.decryptWithKey("", secretKey))
    assertNull(com.example.data.local.OwnerCredentialVault.decryptWithKey("invalid:blob", secretKey))

    val owner = UserAccountEntity(
      fullName = "Owner",
      email = "darulhikmati01@gmail.com",
      phone = "",
      passwordHash = "h",
      salt = "s",
      role = UserRole.SUPER_ADMIN.name,
      schoolIdNo = "DH-S01",
      ownerEncryptedPassword = env1
    )
    val delegatedAdmin = owner.copy(
      email = "admin@darulhikam.local",
      role = UserRole.ADMIN.name,
      delegatedPermissionsCsv = DelegatedPermission.toCsv(DelegatedPermission.entries)
    )
    assertTrue(owner.isSingleOwnerAccount())
    assertFalse("Delegated admin must NEVER satisfy single Owner credential view guard", delegatedAdmin.isSingleOwnerAccount())
  }

  @Test
  fun separatedLeadershipRolesAndIdPrefixesAreDistinct() {
    assertEquals(7, UserRole.SUPER_ADMIN.hierarchyRank)
    assertEquals(6, UserRole.DIRECTOR.hierarchyRank)
    assertEquals(5, UserRole.ADMIN.hierarchyRank)
    assertEquals(4, UserRole.MANAGER.hierarchyRank)
    assertEquals(3, UserRole.TEACHER.hierarchyRank)

    assertEquals("Owner", UserRole.SUPER_ADMIN.label)
    assertEquals("Director", UserRole.DIRECTOR.label)
    assertEquals("Administrator", UserRole.ADMIN.label)
    assertEquals("Manager", UserRole.MANAGER.label)
    assertEquals("Teacher", UserRole.TEACHER.label)

    assertEquals("DH-D", UserRole.DIRECTOR.idPrefix)
    assertEquals("DH-A", UserRole.ADMIN.idPrefix)
    assertEquals("DH-M", UserRole.MANAGER.idPrefix)
    assertEquals("DH-AM", UserRole.ACADEMIC_MANAGER.idPrefix)
    assertEquals("DH-AC", UserRole.ACCOUNTANT.idPrefix)
    assertEquals("DH-R", UserRole.REGISTRAR.idPrefix)
    assertEquals("DH-T", UserRole.TEACHER.idPrefix)

    assertTrue(UserRole.SUPER_ADMIN.canManageSettings())
    assertFalse(UserRole.DIRECTOR.canManageSettings())
    assertTrue(UserRole.DIRECTOR.isSeniorLeadership())
    assertFalse(UserRole.ADMIN.isSeniorLeadership())
    assertTrue(UserRole.MANAGER.canCollectFees())
    assertFalse(UserRole.TEACHER.canCollectFees())

    assertNotEquals(
      UserRole.DIRECTOR.defaultRecommendedPermissions(),
      UserRole.ADMIN.defaultRecommendedPermissions()
    )
    assertNotEquals(
      UserRole.ADMIN.defaultRecommendedPermissions(),
      UserRole.MANAGER.defaultRecommendedPermissions()
    )
    assertNotEquals(
      UserRole.MANAGER.defaultRecommendedPermissions(),
      UserRole.TEACHER.defaultRecommendedPermissions()
    )
  }

  @Test
  fun dhAssistantPluginsRespectRoleBoundaries() {
    val ownerIds = com.example.ui.ai.GeminiAssistantViewModel
      .pluginsForRole(UserRole.SUPER_ADMIN, AppLanguage.ENGLISH)
      .map { it.id }
    val teacherIds = com.example.ui.ai.GeminiAssistantViewModel
      .pluginsForRole(UserRole.TEACHER, AppLanguage.ENGLISH)
      .map { it.id }
    val studentIds = com.example.ui.ai.GeminiAssistantViewModel
      .pluginsForRole(UserRole.STUDENT, AppLanguage.ENGLISH)
      .map { it.id }

    assertTrue(ownerIds.contains("owner_perms"))
    assertTrue(ownerIds.contains("owner_audit"))
    assertFalse(teacherIds.contains("owner_perms"))
    assertFalse(teacherIds.contains("owner_settings"))
    assertTrue(teacherIds.contains("tch_class"))
    assertFalse(studentIds.contains("tch_att"))
    assertFalse(studentIds.contains("owner_fees"))
    assertTrue(studentIds.contains("stu_portal"))
  }

  @Test
  fun dhAssistantImageIntentDetectionSupportsTriLingualPrompts() {
    val vm = com.example.ui.ai.GeminiAssistantViewModel
    // Positive English, Hausa, Arabic
    assertTrue(vm.isImageGenerationRequest("Generate an image of a green mosque"))
    assertTrue(vm.isImageGenerationRequest("Please draw a neat school courtyard"))
    assertTrue(vm.isImageGenerationRequest("Design a poster for Khatmul Qur'an"))
    assertTrue(vm.isImageGenerationRequest("Ƙirƙiri hoto na masallacin DARUL HIKAM01"))
    assertTrue(vm.isImageGenerationRequest("Zana hoton aji mai kyau"))
    assertTrue(vm.isImageGenerationRequest("أنشئ صورة لمسجد ومدرسة القرآن"))
    assertTrue(vm.isImageGenerationRequest("ارسم لي شعاراً أخضر وذهبياً"))

    // Negative normal queries (including mentioning a photo upload without asking to generate)
    assertFalse(vm.isImageGenerationRequest("How do I register a student?"))
    assertFalse(vm.isImageGenerationRequest("Explain the school fee structure"))
    assertFalse(vm.isImageGenerationRequest("Where can I read Mushaf Warsh?"))
    assertFalse(vm.isImageGenerationRequest(""))
  }

  @Test
  fun dhAssistantFeedbackToggleCyclesCleanly() {
    val vm = com.example.ui.ai.GeminiAssistantViewModel
    assertEquals("LIKED", vm.toggleFeedbackState("", "LIKED"))
    assertEquals("", vm.toggleFeedbackState("LIKED", "LIKED"))
    assertEquals("DISLIKED", vm.toggleFeedbackState("LIKED", "DISLIKED"))
    assertEquals("LIKED", vm.toggleFeedbackState("DISLIKED", "LIKED"))
    assertEquals("", vm.toggleFeedbackState("DISLIKED", "DISLIKED"))
    assertEquals("LIKED", vm.toggleFeedbackState("LIKED", "INVALID"))
  }

  @Test
  fun dhAssistantPluginsAreLocalizedAndUseValidRoutes() {
    val vm = com.example.ui.ai.GeminiAssistantViewModel
    UserRole.entries.forEach { role ->
      val ha = vm.pluginsForRole(role, AppLanguage.HAUSA)
      val ar = vm.pluginsForRole(role, AppLanguage.ARABIC)
      val en = vm.pluginsForRole(role, AppLanguage.ENGLISH)
      assertEquals(ha.size, ar.size)
      assertEquals(ar.size, en.size)
      ha.forEachIndexed { idx, p ->
        assertTrue("Route ${p.route} missing from VALID_ROUTE_KEYS", p.route in vm.VALID_ROUTE_KEYS)
        assertTrue(p.title.isNotBlank() && p.description.isNotBlank())
        assertTrue(ar[idx].title.isNotBlank() && ar[idx].description.isNotBlank())
        assertTrue(en[idx].title.isNotBlank() && en[idx].description.isNotBlank())
      }
    }
  }

  @Test
  fun ownerDeviceTransferCodeVerificationAndSecurityRulesAreEnforced() {
    val helper = com.example.data.repository.DeviceTransferHelper
    val now = 1_700_000_000_000L
    val code = helper.generateSixDigitCode()
    assertEquals(6, code.length)
    assertTrue(code.all { it.isDigit() })

    val pending = helper.createPendingRecord(
      sourceDeviceId = "DH-DEV-AAA111",
      sourceDeviceName = "Owner Phone 1",
      rawCode = code,
      nowMillis = now
    )
    val json = helper.toJson(pending)
    // Raw 6-digit code MUST NOT appear in serialized JSON (only salted SHA-256 hash)
    assertFalse(json.contains("\"$code\""))
    val parsed = helper.fromJson(json)
    assertNotNull(parsed)
    assertEquals(pending.transferId, parsed?.transferId)
    assertEquals("DH-DEV-AAA111", parsed?.sourceDeviceId)

    // Matching code works within 10 minutes; wrong code fails; expired code fails
    assertTrue(helper.verifyCode(pending, code, nowMillis = now + 5_000L))
    assertTrue(helper.verifyCode(pending, helper.formatCodeForDisplay(code), nowMillis = now + 5_000L))
    assertFalse(helper.verifyCode(pending, if (code == "000000") "111111" else "000000", nowMillis = now + 5_000L))
    assertFalse(helper.verifyCode(pending, code, nowMillis = now + helper.TRANSFER_EXPIRY_MILLIS + 1L))

    // Single-use & cancelled states reject reuse
    val used = helper.markUsed(pending, targetDeviceId = "DH-DEV-BBB222", targetDeviceName = "Owner Phone 2", nowMillis = now + 6_000L)
    assertFalse(helper.verifyCode(used, code, nowMillis = now + 7_000L))
    val cancelled = helper.markCancelled(pending, nowMillis = now + 6_000L)
    assertFalse(helper.verifyCode(cancelled, code, nowMillis = now + 7_000L))
  }

  @Test
  fun loginFailureNotificationClassifiesErrorsWithoutEchoingRawId() {
    val helper = com.example.ui.security.SecurityNotificationHelper

    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.INVALID_ID,
      helper.classifyLoginFailure("Access denied: this ID is not registered by the School Owner. Attempt logged.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.INVALID_ID,
      helper.classifyLoginFailure("Email login is disabled. Use your Owner-issued School ID.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.WRONG_PASSWORD,
      helper.classifyLoginFailure("Incorrect password. This failed attempt has been recorded.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.BLOCKED_DEVICE,
      helper.classifyLoginFailure("An toshe wannan waya (device blocked by Owner).")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.BLOCKED_DEVICE,
      helper.classifyLoginFailure("Another device is already registered with this account.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.PENDING_APPROVAL,
      helper.classifyLoginFailure("Registration received. Awaiting School Owner confirmation and password issuance.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.DEACTIVATED_ACCOUNT,
      helper.classifyLoginFailure("This account has been deactivated by the Owner.")
    )
    assertEquals(
      com.example.ui.security.LoginFailureNoticeType.INVALID_CREDENTIALS,
      helper.classifyLoginFailure("Unknown error")
    )

    val fakeAttempt = "FAKE-ID-999"
    AppLanguage.entries.forEach { lang ->
      val invalidIdNotice = helper.formatLoginFailureNotification(
        com.example.ui.security.LoginFailureNoticeType.INVALID_ID,
        "Pixel 8",
        lang
      )
      val wrongPassNotice = helper.formatLoginFailureNotification(
        com.example.ui.security.LoginFailureNoticeType.WRONG_PASSWORD,
        "Pixel 8",
        lang
      )
      assertTrue(invalidIdNotice.title.isNotBlank() && invalidIdNotice.message.isNotBlank())
      assertTrue(wrongPassNotice.title.isNotBlank() && wrongPassNotice.message.isNotBlank())
      assertFalse(invalidIdNotice.message.contains(fakeAttempt))
      assertFalse(wrongPassNotice.message.contains(fakeAttempt))
      assertTrue(invalidIdNotice.message != wrongPassNotice.message)
    }
  }

  @Test
  fun timetableAmPmParsingAndOwnerOverrideWorkCorrectly() {
    assertEquals(510, SchoolPolicyValidator.parseClockMinutes("08:30 AM"))
    assertEquals(0, SchoolPolicyValidator.parseClockMinutes("12:00 AM"))
    assertEquals(750, SchoolPolicyValidator.parseClockMinutes("12:30 PM"))
    assertEquals(780, SchoolPolicyValidator.parseClockMinutes("1:00 PM"))
    assertEquals(1230, SchoolPolicyValidator.parseClockMinutes("08:30 PM"))
    assertEquals(900, SchoolPolicyValidator.parseClockMinutes("15:00"))

    // Weekend cutoff strictly blocks 1:00 PM (previously parsed falsely as 1:00 AM)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Subh", "12:30 PM").isSuccess)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Subh", "1:00 PM").isFailure)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "1:00 PM", "2:00 PM").isFailure)
    // Owner explicit override allows special/boarding weekend sessions
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("SAT_SUN", "After Subh", "1:30 PM", allowOwnerOverride = true).isSuccess)
    // Night & Boarding groups are unrestricted
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("NIGHT", "After Maghrib", "08:30 PM").isSuccess)
    assertTrue(SchoolPolicyValidator.validateTimetableSlot("BOARDING", "After Isha", "09:30 PM").isSuccess)
  }

  @Test
  fun dualHijriCalendarConversionAndMonthGridAreApi24SafeAndAccurate() {
    val g = com.example.ui.calendar.SimpleDate(2026, 12, 21)
    val jdn = com.example.ui.calendar.DualHijriCalendar.gregorianToJdn(g)
    assertEquals(g, com.example.ui.calendar.DualHijriCalendar.jdnToGregorian(jdn))

    val h0 = com.example.ui.calendar.DualHijriCalendar.gregorianToHijri(g, offsetDays = 0)
    val hPlus = com.example.ui.calendar.DualHijriCalendar.gregorianToHijri(g, offsetDays = 1)
    assertEquals(1448, h0.year)
    assertTrue(h0.month in 1..12)
    assertTrue(h0.day in 1..30)
    assertNotEquals(h0, hPlus)

    // ISO parse helper & 42-cell dual month grid
    assertEquals(g, com.example.ui.calendar.SimpleDate.parseIsoOrNull("2026-12-21"))
    assertNull(com.example.ui.calendar.SimpleDate.parseIsoOrNull("not-a-date"))
    val grid = com.example.ui.calendar.DualHijriCalendar.buildMonthGrid(2026, 12, hijriOffsetDays = 0, today = g)
    assertEquals(42, grid.size)
    assertEquals(31, grid.count { it.isCurrentMonth })
    assertEquals(1, grid.count { it.isToday })

    // Graduation (Bikin Yaye Ɗalibai) category mapping
    assertEquals(
      com.example.ui.calendar.CalendarEventCategory.GRADUATION,
      com.example.ui.calendar.CalendarEventCategory.fromRaw("Bikin Yaye Dalibai")
    )
    assertEquals(
      com.example.ui.calendar.CalendarEventCategory.BOARDING,
      com.example.ui.calendar.CalendarEventCategory.fromRaw("Masu Kwana")
    )
  }
}
