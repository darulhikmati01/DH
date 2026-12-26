package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*

/**
 * Complete DH 01 Students Profile Registration Form (Students Only).
 * Strictly localized into Hausa / Arabic RTL / English.
 * Owner-only manual ID + Password (never auto-generated); post-registration edits strictly Owner-only.
 */
@Composable
fun StudentFullRegistrationScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit,
    onStudentCreated: (Long) -> Unit
) {
    val language = LocalAppLanguage.current
    fun lbl(ha: String, ar: String, en: String) = when (language) {
        AppLanguage.HAUSA -> ha
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
    }

    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()

    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val canRegisterStudents = activeUser?.hasPermission(DelegatedPermission.MANAGE_STUDENTS) == true

    // 1–5 Enrollment Setup
    var dateOfBirth by remember { mutableStateOf("") }
    var selectedClass by remember(classes) { mutableStateOf(classes.firstOrNull()) }
    var quickPreset by remember { mutableStateOf(StudentQuickPreset.STANDARD_STUDENT) }
    var registrationDate by remember { mutableStateOf(viewModel.todayDate()) }

    // 6. DH 01 Student's Information
    var manualStudentId by remember { mutableStateOf("") }
    var manualPassword by remember { mutableStateOf("") }
    var manualConfirm1 by remember { mutableStateOf("") }
    var manualConfirm2 by remember { mutableStateOf("") }
    var manualConfirm3 by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var middleName by remember { mutableStateOf("") }
    var surname by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var houseNo by remember { mutableStateOf("") }
    var lastSchool by remember { mutableStateOf("") }
    var studentPhone by remember { mutableStateOf("") }
    var studentEmail by remember { mutableStateOf("") }
    var studentGender by remember { mutableStateOf<Gender?>(null) }
    var selectedLevel by remember(levels) { mutableStateOf<QuranLevelEntity?>(null) }
    var selectedBranch by remember(branches) { mutableStateOf(branches.firstOrNull()) }

    // Auto-calculated Age from Calendar Date of Birth
    val calculatedAge = remember(dateOfBirth) { StudentAgeCalculator.calculateAgeYears(dateOfBirth) }

    // 7. Medical Information (Required Yes/No; Yes requires details, No clears/stays blank)
    var hasMedicalCondition by remember { mutableStateOf<Boolean?>(null) }
    var medicalConditionDetails by remember { mutableStateOf("") }
    var needsMedicationAtSchool by remember { mutableStateOf<Boolean?>(null) }
    var medicationDetails by remember { mutableStateOf("") }
    var hasOtherMedicalIssues by remember { mutableStateOf<Boolean?>(null) }
    var otherMedicalIssuesDetails by remember { mutableStateOf("") }

    // 8. Contact Information (Parent/Guardian)
    var guardianName by remember { mutableStateOf("") }
    var guardianPhone by remember { mutableStateOf("") }
    var guardianEmail by remember { mutableStateOf("") }
    var guardianGender by remember { mutableStateOf<Gender?>(null) }
    var guardianRelationship by remember { mutableStateOf("FATHER") }
    var guardianAddress by remember { mutableStateOf("") }
    var guardianHouseNo by remember { mutableStateOf("") }

    // 9. Qur'an Learning Stage (1 of 4)
    var quranStage by remember { mutableStateOf<QuranLearningStage?>(null) }
    var canReadArabic by remember { mutableStateOf<Boolean?>(null) }
    var quranStageStatus by remember { mutableStateOf("") }
    var monthlyTarget by remember { mutableStateOf("") }

    // Optional Previous School & Qur'an Background (PDF 2-5 p.1)
    var prevLevelCompleted by remember { mutableStateOf("") }
    var prevQuranStatus by remember { mutableStateOf<PrevQuranStatus?>(null) }
    var prevQuranTeachers by remember { mutableStateOf("") }
    var reasonForLeaving by remember { mutableStateOf("") }
    var additionalNotes by remember { mutableStateOf("") }

    // 5. Rules Dialog & 6. Declaration and Agreement
    var showRulesDialog by remember { mutableStateOf(false) }
    var uniformAgreed by remember { mutableStateOf(false) }
    var uniformSignature by remember { mutableStateOf("") }
    var uniformDate by remember { mutableStateOf(viewModel.todayDate()) }
    var declarationAgreed by remember { mutableStateOf(false) }
    var declarationStudentName by remember { mutableStateOf("") }
    var declarationParentName by remember { mutableStateOf("") }
    var declarationSignature by remember { mutableStateOf("") }
    var declarationDate by remember { mutableStateOf(viewModel.todayDate()) }

    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = lbl("Rijistar Ɗalibai (DH 01)", "ملف تسجيل الطلاب", "DH 01 Students Profile"),
                subtitle = lbl("Na ɗalibai kaɗai • Mai Makaranta ke gyara", "للطلاب فقط • التعديل للمالك فقط", "For students only • Owner-only editing"),
                onBack = onBack
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        if (!canRegisterStudents) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.AdminPanelSettings,
                    title = lbl("Ana Buƙatar Izinin Mai Makaranta", "مطلوب إذن المالك", "Owner Authorization Required"),
                    message = lbl(
                        "Mai Makaranta ko Malami da aka ba izinin rijistar ɗalibai kaɗai ke iya amfani da wannan fom.",
                        "المالك أو المعلم المصرح له فقط يمكنه استخدام استمارة تسجيل الطلاب.",
                        "Only the School Owner or an Owner-authorized teacher can register students."
                    )
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Notice Banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GoldLight),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = lbl("Fom ɗin Ɗalibai Kaɗai", "استمارة الطلاب فقط", "For Students Only"),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lbl(
                            "Dukkan bayanan da aka cika Mai Makaranta kaɗai ke iya canza su daga baya. Lambar ID da Kalmar Sirri Mai Makaranta ne kaɗai ke shigar da su da hannu.",
                            "جميع البيانات المسجلة لا يمكن تعديلها لاحقاً إلا بواسطة المالك فقط، ويقوم المالك وحده بإصدار المعرف وكلمة المرور يدوياً.",
                            "All submitted details can only be edited later by the School Owner. Student ID and Password are entered manually by the Owner only (never auto-generated)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                }
            }

            // 1–5. Enrollment Setup
            FormCard(title = lbl("1–5. Tsarin Rijista", "١–٥. إعدادات التسجيل", "1–5. Enrollment Setup")) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lbl("1. Matsayin Asusu *", "١. نوع الحساب *", "1. Account Role *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                        StatusPill(lbl("Ɗalibi", "طالب", "Student"), EmeraldDeep, PureWhite)
                    }
                }

                DhCalendarDateField(
                    label = lbl("2. Ranar Haihuwa *", "٢. تاريخ الميلاد *", "2. Date of Birth *"),
                    valueIso = dateOfBirth,
                    onDateSelected = { dateOfBirth = it },
                    testTag = "student_form_dob"
                )

                Text(lbl("3. Aji (Class) *", "٣. الفصل الدراسي *", "3. Class *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                if (classes.isEmpty()) {
                    Text(lbl("Babu aji tukuna.", "لا توجد فصول حالياً.", "No classes available yet."), style = MaterialTheme.typography.bodySmall, color = DangerRed)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(classes, key = { it.id }) { clazz ->
                            FilterChip(
                                selected = selectedClass?.id == clazz.id,
                                onClick = {
                                    selectedClass = clazz
                                    levels.firstOrNull { it.id == clazz.levelId || it.name == clazz.levelName }?.let {
                                        selectedLevel = it
                                    }
                                },
                                label = { Text(clazz.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                Text(lbl("4. Tsarin Gaggawa (Quick Preset) *", "٤. الإعداد السريع *", "4. Quick Preset *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentQuickPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = quickPreset == preset,
                            onClick = { quickPreset = preset },
                            label = { Text(preset.label(language)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                DhCalendarDateField(
                    label = lbl("5. Ranar Rijista *", "٥. تاريخ التسجيل *", "5. Date of Registration *"),
                    valueIso = registrationDate,
                    onDateSelected = { registrationDate = it },
                    testTag = "student_form_reg_date"
                )
            }

            // 6. DH 01 Students Information
            FormCard(title = lbl("6. Bayanan Ɗalibi na DH 01", "٦. بيانات الطالب", "6. DH 01 Students Information")) {
                if (isOwner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualStudentId,
                            onValueChange = { manualStudentId = it },
                            label = { Text(lbl("6.1 Lambar ID *", "٦.١ الرقم التعريفي *", "6.1 Student ID *")) },
                            leadingIcon = { Icon(Icons.Default.Badge, null) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("student_form_manual_id")
                        )
                        OutlinedButton(
                            onClick = { viewModel.generateSuggestedSchoolIdForOwner(UserRole.STUDENT) { manualStudentId = it } },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("student_form_generate_id_btn"),
                            border = BorderStroke(1.dp, EmeraldDeep)
                        ) {
                            Text("Gen ID", color = EmeraldDeep)
                        }
                    }
                    ConfirmPassword3xBlock(
                        password = manualPassword,
                        onPasswordChange = { manualPassword = it },
                        confirm1 = manualConfirm1,
                        onConfirm1Change = { manualConfirm1 = it },
                        confirm2 = manualConfirm2,
                        onConfirm2Change = { manualConfirm2 = it },
                        confirm3 = manualConfirm3,
                        onConfirm3Change = { manualConfirm3 = it },
                        minLength = 6,
                        testTagPrefix = "student_form_manual_password"
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldLight.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lbl(
                                "Mai Makaranta ne kaɗai ke shigar da Lambar ID da Kalmar Sirri bayan duba wannan rijista.",
                                "المالك فقط يصدر الرقم التعريفي وكلمة المرور بعد مراجعة هذا التسجيل.",
                                "Only the School Owner manually enters Student ID and Password after reviewing this registration."
                            ),
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }

                // 6.2 Photograph (Zero-permission Android Photo Picker)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PersonPhotoAvatar(photoUri = photoUri, name = firstName.ifBlank { "DH" }, size = 64.dp)
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(lbl("6.2 Zaɓi Hoto", "٦.٢ اختيار صورة", "6.2 Photograph"))
                    }
                }

                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text(lbl("6.3 Sunan Farko *", "٦.٣ الاسم الأول *", "6.3 First Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("student_form_first_name"))
                OutlinedTextField(value = middleName, onValueChange = { middleName = it }, label = { Text(lbl("6.4 Sunan Tsakiya (Ba dole ba)", "٦.٤ الاسم الأوسط (اختياري)", "6.4 Middle Name (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = surname, onValueChange = { surname = it }, label = { Text(lbl("6.5 Sunan Iyali / Surname *", "٦.٥ اسم العائلة *", "6.5 Surname *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("student_form_surname"))

                // 6.6 Age (Auto from Calendar Select)
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldSoft.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(lbl("6.6 Shekaru (daga kalanda) *", "٦.٦ العمر (من التقويم) *", "6.6 Age (from calendar) *"), style = MaterialTheme.typography.bodyMedium, color = EmeraldDeep)
                        Text(
                            if (calculatedAge > 0) "$calculatedAge" else "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(lbl("6.7 Adireshi *", "٦.٧ العنوان *", "6.7 Address *")) }, modifier = Modifier.fillMaxWidth().testTag("student_form_address"))
                OutlinedTextField(value = houseNo, onValueChange = { houseNo = it }, label = { Text(lbl("6.8 Lambar Gida (Ba dole ba)", "٦.٨ رقم المنزل (اختياري)", "6.8 House No (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lastSchool, onValueChange = { lastSchool = it }, label = { Text(lbl("6.9 Makarantar Baya (Ba dole ba)", "٦.٩ المدرسة السابقة (اختياري)", "6.9 Last School Attended (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentPhone, onValueChange = { studentPhone = it }, label = { Text(lbl("6.10 Waya (Zaɓi)", "٦.١٠ الهاتف", "6.10 Phone (Opt)")) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = studentEmail, onValueChange = { studentEmail = it }, label = { Text(lbl("6.11 Imel (Zaɓi)", "٦.١١ البريد", "6.11 Email (Opt)")) }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Text(lbl("6.12 Jinsi *", "٦.١٢ الجنس *", "6.12 Gender *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        val label = when (g) {
                            Gender.MALE -> lbl("Namiji", "ذكر", "Male")
                            Gender.FEMALE -> lbl("Mace", "أنثى", "Female")
                        }
                        FilterChip(selected = studentGender == g, onClick = { studentGender = g }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text(lbl("6.13 Mataki (Zaɓi 1 daga cikin 7) *", "٦.١٣ المستوى (اختر ١ من ٧) *", "6.13 Level (Choose 1 of 7) *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                listOf("RAWDAH", "DARUL_HIKAM").forEach { sectionKey ->
                    Text(OfficialSchoolHierarchy.sectionDisplayName(sectionKey, language), style = MaterialTheme.typography.labelMedium, color = InkMuted, fontWeight = FontWeight.Bold)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        levels.filter { OfficialSchoolHierarchy.sectionForOrderIndex(it.orderIndex) == sectionKey }
                            .sortedBy { it.orderIndex }
                            .forEach { lvl ->
                                val localized = OfficialSchoolHierarchy.localizedLevelName(lvl.orderIndex, lvl.name, language)
                                FilterChip(
                                    selected = selectedLevel?.id == lvl.id,
                                    onClick = { selectedLevel = lvl },
                                    label = { Text(localized) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                    }
                }
            }

            // 7. DH 01 Medical Information
            FormCard(title = lbl("7. Bayanan Lafiya na DH 01", "٧. المعلومات الطبية", "7. DH 01 Medical Information")) {
                Surface(shape = RoundedCornerShape(10.dp), color = DangerRed.copy(alpha = 0.08f), border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))) {
                    Text(
                        text = OfficialStudentRulesCatalog.medicalNoteText(language),
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                }

                YesNoSelectorRow(
                    question = lbl("7.1 Shin ɗalibi yana da wata matsalar lafiya? *", "٧.١ هل يعاني الطالب من حالة طبية؟ *", "7.1 Does student have any medical condition? *"),
                    selected = hasMedicalCondition,
                    language = language,
                    onSelect = { hasMedicalCondition = it; if (!it) medicalConditionDetails = "" },
                    testTagPrefix = "med_q1"
                )
                if (hasMedicalCondition == true) {
                    OutlinedTextField(
                        value = medicalConditionDetails,
                        onValueChange = { medicalConditionDetails = it },
                        label = { Text(lbl("Bayyana matsalar lafiya *", "وضح الحالة الطبية *", "Describe medical condition *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                YesNoSelectorRow(
                    question = lbl("7.2 Shin ɗalibi yana buƙatar magani a makaranta? *", "٧.٢ هل يحتاج الطالب إلى دواء في المدرسة؟ *", "7.2 Does student need medication at school? *"),
                    selected = needsMedicationAtSchool,
                    language = language,
                    onSelect = { needsMedicationAtSchool = it; if (!it) medicationDetails = "" },
                    testTagPrefix = "med_q2"
                )
                if (needsMedicationAtSchool == true) {
                    OutlinedTextField(
                        value = medicationDetails,
                        onValueChange = { medicationDetails = it },
                        label = { Text(lbl("Bayyana maganin da ake buƙata *", "وضح الدواء المطلوب *", "Describe medication required *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                YesNoSelectorRow(
                    question = lbl("7.3 Akwai wasu matsalolin lafiya da ya kamata mu sani? *", "٧.٣ هل توجد مسائل طبية أخرى يجب معرفتها؟ *", "7.3 Any other medical issues we need to know? *"),
                    selected = hasOtherMedicalIssues,
                    language = language,
                    onSelect = { hasOtherMedicalIssues = it; if (!it) otherMedicalIssuesDetails = "" },
                    testTagPrefix = "med_q3"
                )
                if (hasOtherMedicalIssues == true) {
                    OutlinedTextField(
                        value = otherMedicalIssuesDetails,
                        onValueChange = { otherMedicalIssuesDetails = it },
                        label = { Text(lbl("Bayyana sauran bayanan lafiya *", "وضح الملاحظات الطبية *", "Describe other medical issues *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 8. DH 01 Contact Information
            FormCard(title = lbl("8. Bayanan Tuntuɓa (Mahaifi / Mai Kula)", "٨. بيانات ولي الأمر", "8. DH 01 Contact Information")) {
                OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text(lbl("8.1 Sunan Mahaifi / Mai Kula *", "٨.١ اسم ولي الأمر *", "8.1 Parent / Guardian Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("student_form_guardian_name"))
                OutlinedTextField(value = guardianPhone, onValueChange = { guardianPhone = it }, label = { Text(lbl("8.2 Lambar Waya *", "٨.٢ رقم الهاتف *", "8.2 Phone Number *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("student_form_guardian_phone"))
                OutlinedTextField(value = guardianEmail, onValueChange = { guardianEmail = it }, label = { Text(lbl("8.3 Imel (Ba dole ba)", "٨.٣ البريد الإلكتروني (اختياري)", "8.3 Email (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text(lbl("8.4 Jinsi *", "٨.٤ الجنس *", "8.4 Gender *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        val label = when (g) {
                            Gender.MALE -> lbl("Namiji", "ذكر", "Male")
                            Gender.FEMALE -> lbl("Mace", "أنثى", "Female")
                        }
                        FilterChip(selected = guardianGender == g, onClick = { guardianGender = g }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text(lbl("8.5 Alaƙa da Ɗalibi *", "٨.٥ صلة القرابة *", "8.5 Relationship *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentRelationshipOptions.keys.forEach { key ->
                        FilterChip(
                            selected = guardianRelationship == key,
                            onClick = { guardianRelationship = key },
                            label = { Text(StudentRelationshipOptions.label(key, language)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(value = guardianAddress, onValueChange = { guardianAddress = it }, label = { Text(lbl("8.6 Adireshi *", "٨.٦ العنوان *", "8.6 Address *")) }, modifier = Modifier.fillMaxWidth().testTag("student_form_guardian_address"))
                OutlinedTextField(value = guardianHouseNo, onValueChange = { guardianHouseNo = it }, label = { Text(lbl("8.7 Lambar Gida (Ba dole ba)", "٨.٧ رقم المنزل (اختياري)", "8.7 House No (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            // 9. DH 01 Qur'an Learning Stage + Optional Background
            FormCard(title = lbl("9. Matakin Karatun Alƙur'ani", "٩. مرحلة تعلم القرآن", "9. DH 01 Qur'an Learning Stage")) {
                Text(lbl("Zaɓi 1 daga cikin 4 *", "اختر مرحلة واحدة من ٤ *", "Required choice: 1 out of 4 *"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuranLearningStage.entries.forEach { st ->
                        FilterChip(
                            selected = quranStage == st,
                            onClick = {
                                quranStage = st
                                if (!st.requiresMonthlyTarget) monthlyTarget = ""
                            },
                            label = { Text(st.label(language)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("stage_${st.key.lowercase()}")
                        )
                    }
                }

                YesNoSelectorRow(
                    question = lbl("9.1 Shin ɗalibi yana iya karanta Larabci? *", "٩.١ هل يجيد الطالب قراءة العربية؟ *", "9.1 Can student read Arabic? *"),
                    selected = canReadArabic,
                    language = language,
                    onSelect = { canReadArabic = it },
                    testTagPrefix = "read_arabic"
                )

                val statusReq = quranStage?.requiresStatus == true
                OutlinedTextField(
                    value = quranStageStatus,
                    onValueChange = { quranStageStatus = it },
                    label = {
                        Text(
                            if (statusReq) lbl("9.2 Matsayi (Sura / Juzu'i) *", "٩.٢ الحالة (سورة / جزء) *", "9.2 Status (chapter or juz) *")
                            else lbl("9.2 Matsayi (Ba dole ba ga Mai Fara)", "٩.٢ الحالة (اختياري للمبتدئ)", "9.2 Status (optional for Beginner)")
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (quranStage?.requiresMonthlyTarget == true) {
                    OutlinedTextField(
                        value = monthlyTarget,
                        onValueChange = { monthlyTarget = it },
                        label = { Text(lbl("9.3 Burin Wata-Wata (Juzu'i) *", "٩.٣ الهدف الشهري *", "9.3 Monthly Target (required) *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = BorderWarm)
                Text(lbl("Tarihin Makaranta da Karatu na Baya (Zaɓi)", "الخلفية الدراسية والقرآنية السابقة (اختياري)", "Previous School & Qur'an Background (Optional)"), style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                OutlinedTextField(value = prevLevelCompleted, onValueChange = { prevLevelCompleted = it }, label = { Text(lbl("Matakin da aka kammala", "آخر مستوى مكتمل", "Last level completed")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrevQuranStatus.entries.forEach { ps ->
                        FilterChip(
                            selected = prevQuranStatus == ps,
                            onClick = { prevQuranStatus = ps },
                            label = { Text(ps.label(language)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(value = prevQuranTeachers, onValueChange = { prevQuranTeachers = it }, label = { Text(lbl("Malaman baya", "المعلمون السابقون", "Previous Qur'an teachers")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reasonForLeaving, onValueChange = { reasonForLeaving = it }, label = { Text(lbl("Dalilin barin makarantar baya", "سبب ترك المدرسة السابقة", "Reason for leaving previous school")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = additionalNotes, onValueChange = { additionalNotes = it }, label = { Text(lbl("Ƙarin bayani", "ملاحظات إضافية", "Additional notes")) }, modifier = Modifier.fillMaxWidth())
            }

            // 5. Rules & Regulations (from PDF 2-5_974af21c.pdf)
            FormCard(title = lbl("Dokoki da Ƙa'idojin DH 01", "قوانين ولوائح دار الحكم ٠١", "DH 01 Rules and Regulations")) {
                Text(
                    lbl(
                        "Karanta cikakkun dokokin makaranta (jadawali, sutura, lafiya, kuɗaɗe, halarta, ladabtarwa, da tunatarwar Suratul Anfal 8:25).",
                        "اقرأ جميع لوائح المدرسة (الجدول، الزي، الصحة، الرسوم، الحضور، الانضباط وتذكير سورة الأنفال ٨:٢٥).",
                        "Review all school rules (timetable, uniform, health, fees, attendance, discipline, and Surah Al-Anfal 8:25 reminder)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                OutlinedButton(
                    onClick = { showRulesDialog = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_rules_pdf_btn"),
                    border = BorderStroke(1.dp, EmeraldDeep)
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(lbl("Buɗe Dokoki da Ƙa'idoji", "عرض القوانين واللوائح", "Read Rules & Regulations"))
                }
            }

            // 6. Declaration and Agreement
            FormCard(title = lbl("Yarjejeniya da Sa Hannu", "الإقرار والموافقة", "Declaration and Agreement")) {
                Text(OfficialStudentRulesCatalog.uniformDeclarationText(language), style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = uniformAgreed,
                        onCheckedChange = { uniformAgreed = it },
                        modifier = Modifier.testTag("uniform_agree_checkbox")
                    )
                    Text(lbl("Na amince *", "أوافق *", "I agree *"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(value = uniformSignature, onValueChange = { uniformSignature = it }, label = { Text(lbl("Sa Hannu (Sutura) *", "التوقيع (الزي) *", "Signature (Uniform) *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DhCalendarDateField(label = lbl("Ranar Sa Hannu *", "التاريخ *", "Date *"), valueIso = uniformDate, onDateSelected = { uniformDate = it })

                HorizontalDivider(color = BorderWarm)

                Text(OfficialStudentRulesCatalog.fullAgreementDeclarationText(language), style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = declarationAgreed,
                        onCheckedChange = { declarationAgreed = it },
                        modifier = Modifier.testTag("declaration_agree_checkbox")
                    )
                    Text(lbl("Na amince da dukkan dokoki *", "أوافق على جميع اللوائح *", "I agree to all rules *"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(value = declarationStudentName, onValueChange = { declarationStudentName = it }, label = { Text(lbl("Cikakken Sunan Ɗalibi *", "الاسم الكامل للطالب *", "Student Full Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = declarationParentName, onValueChange = { declarationParentName = it }, label = { Text(lbl("Cikakken Sunan Mahaifi / Mai Kula *", "الاسم الكامل لولي الأمر *", "Parent/Guardian Full Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = declarationSignature, onValueChange = { declarationSignature = it }, label = { Text(lbl("Sa Hannu *", "التوقيع *", "Signature *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DhCalendarDateField(label = lbl("Rana *", "التاريخ *", "Date *"), valueIso = declarationDate, onDateSelected = { declarationDate = it })
            }

            if (!formError.isNullOrBlank()) {
                val errMsg = formError.orEmpty()
                Surface(shape = RoundedCornerShape(12.dp), color = DangerRed.copy(alpha = 0.1f), border = BorderStroke(1.dp, DangerRed)) {
                    Text(errMsg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = DangerRed)
                }
            }

            Button(
                onClick = {
                    val error = StudentFormValidator.validate(
                        StudentFormValidationInput(
                            isOwner = isOwner,
                            manualStudentId = manualStudentId,
                            manualPassword = manualPassword,
                            firstName = firstName,
                            surname = surname,
                            dateOfBirth = dateOfBirth,
                            registrationDate = registrationDate,
                            address = address,
                            gender = studentGender?.label.orEmpty(),
                            hasLevel = selectedLevel != null,
                            hasClass = selectedClass != null,
                            hasMedicalCondition = hasMedicalCondition,
                            medicalConditionDetails = medicalConditionDetails,
                            needsMedicationAtSchool = needsMedicationAtSchool,
                            medicationDetails = medicationDetails,
                            hasOtherMedicalIssues = hasOtherMedicalIssues,
                            otherMedicalIssuesDetails = otherMedicalIssuesDetails,
                            guardianName = guardianName,
                            guardianPhone = guardianPhone,
                            guardianGender = guardianGender?.label.orEmpty(),
                            guardianRelationship = guardianRelationship,
                            guardianAddress = guardianAddress,
                            quranStage = quranStage,
                            canReadArabic = canReadArabic,
                            quranStageStatus = quranStageStatus,
                            monthlyTargetJuz = monthlyTarget,
                            uniformRulesAgreed = uniformAgreed,
                            uniformSignature = uniformSignature,
                            uniformSignedDate = uniformDate,
                            declarationAgreed = declarationAgreed,
                            declarationStudentFullName = declarationStudentName,
                            declarationParentFullName = declarationParentName,
                            declarationSignature = declarationSignature,
                            declarationSignedDate = declarationDate
                        ),
                        language
                    )
                    if (error != null) {
                        formError = error
                        viewModel.emitMessage(error)
                        return@Button
                    }
                    if (isOwner && (manualConfirm1 != manualPassword || manualConfirm2 != manualPassword || manualConfirm3 != manualPassword)) {
                        val mismatch = lbl(
                            "Tabbatar da kalmar sirri sau 3 ba su yi daidai ba.",
                            "تأكيدات كلمة المرور الثلاث غير متطابقة.",
                            "All 3 password confirmation entries must match exactly."
                        )
                        formError = mismatch
                        viewModel.emitMessage(mismatch)
                        return@Button
                    }
                    formError = null
                    val fullName = listOf(firstName.trim(), middleName.trim(), surname.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    val lvl = selectedLevel ?: run {
                        formError = "Please select a Hikmah learning level."
                        return@Button
                    }
                    val clazz = selectedClass ?: run {
                        formError = "Please select a class."
                        return@Button
                    }
                    val sGender = studentGender ?: run {
                        formError = "Please select student gender."
                        return@Button
                    }
                    val gGender = guardianGender ?: run {
                        formError = "Please select guardian gender."
                        return@Button
                    }
                    val qStage = quranStage ?: run {
                        formError = "Please select Qur'an stage."
                        return@Button
                    }
                    val branch = selectedBranch ?: BranchEntity(1L, "DH-MAIN", "DARUL HIKAM01 Main Campus", "", "", "")
                    val draft = StudentEntity(
                        studentCode = "",
                        fullName = fullName,
                        dateOfBirth = dateOfBirth,
                        gender = sGender.label,
                        photoUri = photoUri,
                        homeAddress = address.trim(),
                        parentName = guardianName.trim(),
                        parentPhone = guardianPhone.trim(),
                        parentEmail = guardianEmail.trim(),
                        emergencyContact = guardianPhone.trim(),
                        previousExperience = prevLevelCompleted.trim(),
                        learningLevelId = lvl.id,
                        learningLevelName = OfficialSchoolHierarchy.localizedLevelName(lvl.orderIndex, lvl.name, language),
                        classId = clazz.id,
                        className = clazz.name,
                        branchId = branch.id,
                        branchName = branch.name,
                        admissionYear = registrationDate.take(4).toIntOrNull() ?: 2026,
                        admissionDate = registrationDate,
                        accountRole = UserRole.STUDENT.name,
                        quickPreset = quickPreset.key,
                        firstName = firstName.trim(),
                        middleName = middleName.trim(),
                        surname = surname.trim(),
                        ageYears = calculatedAge,
                        houseNo = houseNo.trim(),
                        lastSchoolAttended = lastSchool.trim(),
                        studentPhone = studentPhone.trim(),
                        studentEmail = studentEmail.trim(),
                        hasMedicalCondition = hasMedicalCondition == true,
                        medicalConditionDetails = if (hasMedicalCondition == true) medicalConditionDetails.trim() else "",
                        needsMedicationAtSchool = needsMedicationAtSchool == true,
                        medicationDetails = if (needsMedicationAtSchool == true) medicationDetails.trim() else "",
                        hasOtherMedicalIssues = hasOtherMedicalIssues == true,
                        otherMedicalIssuesDetails = if (hasOtherMedicalIssues == true) otherMedicalIssuesDetails.trim() else "",
                        guardianGender = gGender.label,
                        guardianRelationship = guardianRelationship,
                        guardianAddress = guardianAddress.trim(),
                        guardianHouseNo = guardianHouseNo.trim(),
                        quranStage = qStage.key,
                        canReadArabic = canReadArabic,
                        quranStageStatus = quranStageStatus.trim(),
                        monthlyTargetJuz = if (qStage.requiresMonthlyTarget) monthlyTarget.trim() else "",
                        prevLevelCompleted = prevLevelCompleted.trim(),
                        prevQuranLevelStatus = prevQuranStatus?.key.orEmpty(),
                        prevQuranTeachers = prevQuranTeachers.trim(),
                        reasonForLeavingPrevSchool = reasonForLeaving.trim(),
                        additionalNotes = additionalNotes.trim(),
                        uniformRulesAgreed = uniformAgreed,
                        uniformSignature = uniformSignature.trim(),
                        uniformSignedDate = uniformDate,
                        declarationAgreed = declarationAgreed,
                        declarationStudentFullName = declarationStudentName.trim(),
                        declarationParentFullName = declarationParentName.trim(),
                        declarationSignature = declarationSignature.trim(),
                        declarationSignedDate = declarationDate
                    )
                    viewModel.registerStudentWithFullProfile(
                        studentDraft = draft,
                        manualStudentId = manualStudentId,
                        manualPassword = manualPassword,
                        onDone = { saved -> onStudentCreated(saved.id) }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_full_student_profile"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
            ) {
                Text(
                    if (isOwner) lbl("Yi Rijista da Lambar ID ta Hannu", "تسجيل الطالب بالمعرف اليدوي", "Register Student with Manual ID")
                    else lbl("Aika zuwa ga Mai Makaranta", "إرسال إلى المالك للاعتماد", "Submit for Owner Approval"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showRulesDialog) {
        StudentRulesAndRegulationsDialog(language = language, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun FormCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderWarm)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = BorderWarm)
            content()
        }
    }
}
