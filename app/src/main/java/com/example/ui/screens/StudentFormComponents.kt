package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhCalendarDateField(
    label: String,
    valueIso: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    var showPicker by remember { mutableStateOf(false) }
    val language = LocalAppLanguage.current
    val placeholder = when (language) {
        AppLanguage.HAUSA -> "Zaɓi rana (YYYY-MM-DD)"
        AppLanguage.ARABIC -> "اختر التاريخ (YYYY-MM-DD)"
        AppLanguage.ENGLISH -> "Select date (YYYY-MM-DD)"
    }
    val okLabel = when (language) {
        AppLanguage.HAUSA -> "Yarda"
        AppLanguage.ARABIC -> "موافق"
        AppLanguage.ENGLISH -> "OK"
    }
    val cancelLabel = when (language) {
        AppLanguage.HAUSA -> "Soke"
        AppLanguage.ARABIC -> "إلغاء"
        AppLanguage.ENGLISH -> "Cancel"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .clickable { showPicker = true },
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderWarm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Text(
                    text = valueIso.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (valueIso.isBlank()) InkMuted else InkPrimary,
                    fontWeight = if (valueIso.isBlank()) FontWeight.Normal else FontWeight.SemiBold
                )
            }
            Icon(Icons.Default.CalendarMonth, contentDescription = label, tint = EmeraldDeep)
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = millis
                        }
                        onDateSelected(
                            StudentAgeCalculator.formatDateIso(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        )
                    }
                    showPicker = false
                }) {
                    Text(okLabel, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(cancelLabel) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun YesNoSelectorRow(
    question: String,
    selected: Boolean?,
    language: AppLanguage,
    onSelect: (Boolean) -> Unit,
    testTagPrefix: String
) {
    val yesLabel = when (language) {
        AppLanguage.HAUSA -> "Eh"
        AppLanguage.ARABIC -> "نعم"
        AppLanguage.ENGLISH -> "Yes"
    }
    val noLabel = when (language) {
        AppLanguage.HAUSA -> "A'a"
        AppLanguage.ARABIC -> "لا"
        AppLanguage.ENGLISH -> "No"
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(question, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = selected == true,
                onClick = { onSelect(true) },
                label = { Text(yesLabel, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_yes")
            )
            FilterChip(
                selected = selected == false,
                onClick = { onSelect(false) },
                label = { Text(noLabel, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_no")
            )
        }
    }
}

@Composable
fun StudentRulesAndRegulationsDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val sections = remember(language) { OfficialStudentRulesCatalog.rulesSections(language) }
    val title = when (language) {
        AppLanguage.HAUSA -> "Dokoki da Ƙa'idojin DH 01"
        AppLanguage.ARABIC -> "قوانين ولوائح دار الحكم ٠١"
        AppLanguage.ENGLISH -> "DH 01 Rules and Regulations"
    }
    val closeText = when (language) {
        AppLanguage.HAUSA -> "Rufe"
        AppLanguage.ARABIC -> "إغلاق"
        AppLanguage.ENGLISH -> "Close"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Gavel, contentDescription = null, tint = EmeraldDeep)
                Text(title, color = EmeraldDeep, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEach { sec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSoft.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, BorderWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(sec.title, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            Text(sec.body, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(closeText, color = EmeraldDeep, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
fun StudentFullProfileDetailCards(
    student: StudentEntity,
    language: AppLanguage,
    onOpenRules: () -> Unit
) {
    fun lbl(ha: String, ar: String, en: String) = when (language) {
        AppLanguage.HAUSA -> ha
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
    }
    fun yesNo(v: Boolean?) = when (v) {
        true -> lbl("Eh", "نعم", "Yes")
        false -> lbl("A'a", "لا", "No")
        null -> "—"
    }

    val stage = QuranLearningStage.fromKey(student.quranStage)
    val preset = StudentQuickPreset.entries.firstOrNull { it.key == student.quickPreset }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Enrollment & Student Info
        ProfileSectionCard(
            title = lbl("1. Bayanan Ɗalibi da Rijista", "١. بيانات الطالب والتسجيل", "1. Enrollment & Student Information")
        ) {
            if (student.awaitingOwnerCredentials) {
                StatusPill(
                    text = lbl("Ana Jiran ID da Kalmar Sirri daga Mai Makaranta", "بانتظار إصدار البيانات من المالك", "Awaiting Owner ID & Password"),
                    backgroundColor = GoldLight,
                    contentColor = DangerRed
                )
            }
            ProfileInfoRow(lbl("Matsayi", "نوع الحساب", "Account Role"), lbl("Ɗalibi", "طالب", "Student"))
            ProfileInfoRow(lbl("Nau'in Tsari", "الإعداد السريع", "Quick Preset"), preset?.label(language) ?: student.quickPreset)
            ProfileInfoRow(lbl("Ranar Rijista", "تاريخ التسجيل", "Date of Registration"), student.admissionDate)
            ProfileInfoRow(lbl("Sunan Farko", "الاسم الأول", "First Name"), student.firstName.ifBlank { student.fullName })
            if (student.middleName.isNotBlank()) {
                ProfileInfoRow(lbl("Sunan Tsakiya", "الاسم الأوسط", "Middle Name"), student.middleName)
            }
            if (student.surname.isNotBlank()) {
                ProfileInfoRow(lbl("Sunan Iyali", "اسم العائلة", "Surname"), student.surname)
            }
            ProfileInfoRow(
                lbl("Ranar Haihuwa da Shekaru", "تاريخ الميلاد والعمر", "Date of Birth & Age"),
                "${student.dateOfBirth.ifBlank { "—" }} (${student.ageYears.takeIf { it > 0 } ?: StudentAgeCalculator.calculateAgeYears(student.dateOfBirth)})"
            )
            ProfileInfoRow(lbl("Jinsi", "الجنس", "Gender"), student.gender)
            ProfileInfoRow(lbl("Mataki", "المستوى", "Level"), student.learningLevelName)
            ProfileInfoRow(lbl("Aji", "الفصل", "Class"), student.className)
            ProfileInfoRow(lbl("Adireshi", "العنوان", "Address"), student.homeAddress)
            if (student.houseNo.isNotBlank()) ProfileInfoRow(lbl("Lambar Gida", "رقم المنزل", "House No"), student.houseNo)
            if (student.lastSchoolAttended.isNotBlank()) ProfileInfoRow(lbl("Makarantar Baya", "المدرسة السابقة", "Last School"), student.lastSchoolAttended)
            if (student.studentPhone.isNotBlank()) ProfileInfoRow(lbl("Lambar Waya", "الهاتف", "Phone"), student.studentPhone)
            if (student.studentEmail.isNotBlank()) ProfileInfoRow(lbl("Imel", "البريد الإلكتروني", "Email"), student.studentEmail)
        }

        // Medical Info
        ProfileSectionCard(
            title = lbl("2. Bayanan Lafiya", "٢. المعلومات الطبية", "2. Medical Information")
        ) {
            ProfileInfoRow(
                lbl("Matsalar Lafiya", "حالة طبية", "Medical Condition"),
                if (student.hasMedicalCondition) "${yesNo(true)} — ${student.medicalConditionDetails}" else yesNo(false)
            )
            ProfileInfoRow(
                lbl("Bukatar Magani a Makaranta", "دواء في المدرسة", "Medication at School"),
                if (student.needsMedicationAtSchool) "${yesNo(true)} — ${student.medicationDetails}" else yesNo(false)
            )
            ProfileInfoRow(
                lbl("Sauran Bayanan Lafiya", "ملاحظات طبية أخرى", "Other Medical Issues"),
                if (student.hasOtherMedicalIssues) "${yesNo(true)} — ${student.otherMedicalIssuesDetails}" else yesNo(false)
            )
        }

        // Contact Information
        ProfileSectionCard(
            title = lbl("3. Bayanan Mahaifi / Mai Kula", "٣. بيانات ولي الأمر", "3. Contact Information")
        ) {
            ProfileInfoRow(lbl("Suna", "الاسم", "Name"), student.parentName)
            ProfileInfoRow(lbl("Waya", "الهاتف", "Phone"), student.parentPhone)
            if (student.parentEmail.isNotBlank()) ProfileInfoRow(lbl("Imel", "البريد", "Email"), student.parentEmail)
            if (student.guardianGender.isNotBlank()) ProfileInfoRow(lbl("Jinsi", "الجنس", "Gender"), student.guardianGender)
            if (student.guardianRelationship.isNotBlank()) {
                ProfileInfoRow(lbl("Alaƙa", "صلة القرابة", "Relationship"), StudentRelationshipOptions.label(student.guardianRelationship, language))
            }
            ProfileInfoRow(lbl("Adireshi", "العنوان", "Address"), student.guardianAddress.ifBlank { student.homeAddress })
            if (student.guardianHouseNo.isNotBlank()) ProfileInfoRow(lbl("Lambar Gida", "رقم المنزل", "House No"), student.guardianHouseNo)
        }

        // Qur'an Learning Stage & Background
        ProfileSectionCard(
            title = lbl("4. Matakin Karatun Alƙur'ani", "٤. مرحلة تعلم القرآن", "4. Qur'an Learning Stage")
        ) {
            ProfileInfoRow(lbl("Mataki", "المرحلة", "Stage"), stage?.label(language) ?: "—")
            ProfileInfoRow(lbl("Yana Karanta Larabci", "يجيد قراءة العربية", "Can Read Arabic"), yesNo(student.canReadArabic))
            if (student.quranStageStatus.isNotBlank()) ProfileInfoRow(lbl("Matsayi (Sura/Juzu'i)", "الحالة الحالية", "Status"), student.quranStageStatus)
            if (student.monthlyTargetJuz.isNotBlank()) ProfileInfoRow(lbl("Burin Wata-Wata", "الهدف الشهري", "Monthly Target"), student.monthlyTargetJuz)
            if (student.prevQuranLevelStatus.isNotBlank()) {
                val pStatus = PrevQuranStatus.entries.firstOrNull { it.key == student.prevQuranLevelStatus }
                ProfileInfoRow(lbl("Karatun Baya", "المستوى السابق", "Previous Qur'an Level"), pStatus?.label(language) ?: student.prevQuranLevelStatus)
            }
            if (student.prevQuranTeachers.isNotBlank()) ProfileInfoRow(lbl("Malaman Baya", "المعلمون السابقون", "Previous Teachers"), student.prevQuranTeachers)
            if (student.additionalNotes.isNotBlank()) ProfileInfoRow(lbl("Ƙarin Bayani", "ملاحظات إضافية", "Notes"), student.additionalNotes)
        }

        // Rules & Declarations
        ProfileSectionCard(
            title = lbl("5. Dokoki da Yarjejeniya", "٥. القوانين والإقرار", "5. Rules & Declarations")
        ) {
            ProfileInfoRow(lbl("Dokokin Sutura", "قواعد الزي", "Uniform Rules"), "${yesNo(student.uniformRulesAgreed)} • ${student.uniformSignedDate}")
            if (student.uniformSignature.isNotBlank()) ProfileInfoRow(lbl("Sa Hannu (Sutura)", "توقيع الزي", "Uniform Signature"), student.uniformSignature)
            ProfileInfoRow(lbl("Yarjejeniya Gaba Ɗaya", "الإقرار العام", "Full Agreement"), "${yesNo(student.declarationAgreed)} • ${student.declarationSignedDate}")
            if (student.declarationStudentFullName.isNotBlank()) ProfileInfoRow(lbl("Sunan Ɗalibi", "اسم الطالب", "Student Name"), student.declarationStudentFullName)
            if (student.declarationParentFullName.isNotBlank()) ProfileInfoRow(lbl("Sunan Mai Kula", "اسم ولي الأمر", "Parent/Guardian Name"), student.declarationParentFullName)
            if (student.declarationSignature.isNotBlank()) ProfileInfoRow(lbl("Sa Hannu", "التوقيع", "Signature"), student.declarationSignature)
            OutlinedButton(
                onClick = onOpenRules,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_view_rules_btn"),
                border = BorderStroke(1.dp, EmeraldDeep)
            ) {
                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(lbl("Karanta Dokokin DH 01", "عرض قوانين دار الحكم ٠١", "Read DH 01 Rules & Regulations"))
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderWarm)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = BorderWarm)
            content()
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted, modifier = Modifier.weight(0.42f))
        Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, color = InkPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerEditStudentDialog(
    student: StudentEntity,
    classes: List<SchoolClassEntity>,
    levels: List<QuranLevelEntity>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit
) {
    fun lbl(ha: String, ar: String, en: String) = when (language) {
        AppLanguage.HAUSA -> ha
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
    }

    var firstName by remember(student.id) { mutableStateOf(student.firstName.ifBlank { student.fullName }) }
    var middleName by remember(student.id) { mutableStateOf(student.middleName) }
    var surname by remember(student.id) { mutableStateOf(student.surname) }
    var regNo by remember(student.id) { mutableStateOf(student.registrationNumber) }
    var dob by remember(student.id) { mutableStateOf(student.dateOfBirth) }
    var admissionDate by remember(student.id) { mutableStateOf(student.admissionDate) }
    var studentGender by remember(student.id) {
        mutableStateOf(Gender.entries.firstOrNull { it.label.equals(student.gender, ignoreCase = true) } ?: Gender.MALE)
    }
    var quickPreset by remember(student.id) {
        mutableStateOf(StudentQuickPreset.entries.firstOrNull { it.key == student.quickPreset } ?: StudentQuickPreset.STANDARD_STUDENT)
    }
    var pickedClass by remember(student.id) { mutableStateOf(classes.firstOrNull { it.id == student.classId }) }
    var pickedLevel by remember(student.id) { mutableStateOf(levels.firstOrNull { it.id == student.learningLevelId }) }
    var addr by remember(student.id) { mutableStateOf(student.homeAddress) }
    var houseNo by remember(student.id) { mutableStateOf(student.houseNo) }
    var lastSchool by remember(student.id) { mutableStateOf(student.lastSchoolAttended) }
    var studentPhone by remember(student.id) { mutableStateOf(student.studentPhone) }
    var studentEmail by remember(student.id) { mutableStateOf(student.studentEmail) }

    // Medical
    var hasMedCond by remember(student.id) { mutableStateOf<Boolean?>(student.hasMedicalCondition) }
    var medCondDetails by remember(student.id) { mutableStateOf(student.medicalConditionDetails) }
    var needsMed by remember(student.id) { mutableStateOf<Boolean?>(student.needsMedicationAtSchool) }
    var medDetails by remember(student.id) { mutableStateOf(student.medicationDetails) }
    var hasOtherMed by remember(student.id) { mutableStateOf<Boolean?>(student.hasOtherMedicalIssues) }
    var otherMedDetails by remember(student.id) { mutableStateOf(student.otherMedicalIssuesDetails) }

    // Guardian Contact
    var guardianName by remember(student.id) { mutableStateOf(student.parentName) }
    var guardianPhone by remember(student.id) { mutableStateOf(student.parentPhone) }
    var guardianEmail by remember(student.id) { mutableStateOf(student.parentEmail) }
    var guardianGender by remember(student.id) {
        mutableStateOf(Gender.entries.firstOrNull { it.label.equals(student.guardianGender, ignoreCase = true) } ?: Gender.MALE)
    }
    var guardianRel by remember(student.id) { mutableStateOf(student.guardianRelationship.ifBlank { "FATHER" }) }
    var guardianAddr by remember(student.id) { mutableStateOf(student.guardianAddress.ifBlank { student.homeAddress }) }
    var guardianHouseNo by remember(student.id) { mutableStateOf(student.guardianHouseNo) }

    // Qur'an Learning Stage & Notes
    var stage by remember(student.id) { mutableStateOf(QuranLearningStage.fromKey(student.quranStage)) }
    var canReadArabic by remember(student.id) { mutableStateOf(student.canReadArabic) }
    var stageStatus by remember(student.id) { mutableStateOf(student.quranStageStatus) }
    var monthlyTarget by remember(student.id) { mutableStateOf(student.monthlyTargetJuz) }
    var additionalNotes by remember(student.id) { mutableStateOf(student.additionalNotes) }

    val ageYears = remember(dob) { StudentAgeCalculator.calculateAgeYears(dob) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                lbl("Gyara Bayanan ${student.studentCode}", "تعديل بيانات ${student.studentCode}", "Edit Student ${student.studentCode}"),
                color = EmeraldDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(lbl("Tsarin Rijista", "إعدادات التسجيل", "Enrollment"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                DhCalendarDateField(lbl("Ranar Haihuwa", "تاريخ الميلاد", "Date of Birth"), dob, { dob = it })
                Text("${lbl("Shekaru", "العمر", "Age")}: ${if (ageYears > 0) ageYears else student.ageYears}", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                DhCalendarDateField(lbl("Ranar Rijista", "تاريخ التسجيل", "Date of Registration"), admissionDate, { admissionDate = it })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentQuickPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = quickPreset == preset,
                            onClick = { quickPreset = preset },
                            label = { Text(preset.label(language)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (classes.isNotEmpty()) {
                    Text(lbl("Aji", "الفصل", "Class"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c ->
                            FilterChip(
                                selected = pickedClass?.id == c.id,
                                onClick = { pickedClass = c },
                                label = { Text(c.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                if (levels.isNotEmpty()) {
                    Text(lbl("Mataki", "المستوى", "Level"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        levels.sortedBy { it.orderIndex }.forEach { l ->
                            FilterChip(
                                selected = pickedLevel?.id == l.id,
                                onClick = { pickedLevel = l },
                                label = { Text(OfficialSchoolHierarchy.localizedLevelName(l.orderIndex, l.name, language)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderWarm)
                Text(lbl("Bayanan Ɗalibi", "بيانات الطالب", "Student Info"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text(lbl("Sunan Farko", "الاسم الأول", "First Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = middleName, onValueChange = { middleName = it }, label = { Text(lbl("Sunan Tsakiya", "الاسم الأوسط", "Middle Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = surname, onValueChange = { surname = it }, label = { Text(lbl("Sunan Iyali", "اسم العائلة", "Surname")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text(lbl("Lambar Rijista", "رقم التسجيل", "Registration No")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        val gLabel = when (g) {
                            Gender.MALE -> lbl("Namiji", "ذكر", "Male")
                            Gender.FEMALE -> lbl("Mace", "أنثى", "Female")
                        }
                        FilterChip(selected = studentGender == g, onClick = { studentGender = g }, label = { Text(gLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text(lbl("Adireshi", "العنوان", "Address")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = houseNo, onValueChange = { houseNo = it }, label = { Text(lbl("Lambar Gida", "رقم المنزل", "House No")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lastSchool, onValueChange = { lastSchool = it }, label = { Text(lbl("Makarantar Baya", "المدرسة السابقة", "Last School")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentPhone, onValueChange = { studentPhone = it }, label = { Text(lbl("Wayar Ɗalibi", "هاتف الطالب", "Student Phone")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentEmail, onValueChange = { studentEmail = it }, label = { Text(lbl("Imel ɗin Ɗalibi", "بريد الطالب", "Student Email")) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = BorderWarm)
                Text(lbl("Bayanan Lafiya", "المعلومات الطبية", "Medical Info"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                YesNoSelectorRow(lbl("Matsalar lafiya?", "حالة طبية؟", "Medical condition?"), hasMedCond, language, { hasMedCond = it; if (!it) medCondDetails = "" }, "edit_med1")
                if (hasMedCond == true) OutlinedTextField(value = medCondDetails, onValueChange = { medCondDetails = it }, label = { Text(lbl("Bayani", "التفاصيل", "Details")) }, modifier = Modifier.fillMaxWidth())
                YesNoSelectorRow(lbl("Magani a makaranta?", "دواء في المدرسة؟", "Medication at school?"), needsMed, language, { needsMed = it; if (!it) medDetails = "" }, "edit_med2")
                if (needsMed == true) OutlinedTextField(value = medDetails, onValueChange = { medDetails = it }, label = { Text(lbl("Bayani", "التفاصيل", "Details")) }, modifier = Modifier.fillMaxWidth())
                YesNoSelectorRow(lbl("Sauran bayanan lafiya?", "ملاحظات طبية أخرى؟", "Other medical issues?"), hasOtherMed, language, { hasOtherMed = it; if (!it) otherMedDetails = "" }, "edit_med3")
                if (hasOtherMed == true) OutlinedTextField(value = otherMedDetails, onValueChange = { otherMedDetails = it }, label = { Text(lbl("Bayani", "التفاصيل", "Details")) }, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = BorderWarm)
                Text(lbl("Bayanan Mai Kula", "بيانات ولي الأمر", "Guardian Contact"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text(lbl("Suna", "الاسم", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = guardianPhone, onValueChange = { guardianPhone = it }, label = { Text(lbl("Waya", "الهاتف", "Phone")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = guardianEmail, onValueChange = { guardianEmail = it }, label = { Text(lbl("Imel", "البريد", "Email")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        val gLabel = when (g) {
                            Gender.MALE -> lbl("Namiji", "ذكر", "Male")
                            Gender.FEMALE -> lbl("Mace", "أنثى", "Female")
                        }
                        FilterChip(selected = guardianGender == g, onClick = { guardianGender = g }, label = { Text(gLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentRelationshipOptions.keys.forEach { key ->
                        FilterChip(selected = guardianRel == key, onClick = { guardianRel = key }, label = { Text(StudentRelationshipOptions.label(key, language)) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                OutlinedTextField(value = guardianAddr, onValueChange = { guardianAddr = it }, label = { Text(lbl("Adireshi", "العنوان", "Address")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = guardianHouseNo, onValueChange = { guardianHouseNo = it }, label = { Text(lbl("Lambar Gida", "رقم المنزل", "House No")) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = BorderWarm)
                Text(lbl("Matakin Karatun Alƙur'ani", "مرحلة تعلم القرآن", "Qur'an Stage"), style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuranLearningStage.entries.forEach { st ->
                        FilterChip(
                            selected = stage == st,
                            onClick = { stage = st; if (!st.requiresMonthlyTarget) monthlyTarget = "" },
                            label = { Text(st.label(language)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                YesNoSelectorRow(lbl("Yana karanta Larabci?", "يجيد قراءة العربية؟", "Can read Arabic?"), canReadArabic, language, { canReadArabic = it }, "edit_arabic")
                OutlinedTextField(value = stageStatus, onValueChange = { stageStatus = it }, label = { Text(lbl("Matsayi (Sura/Juzu'i)", "الحالة الحالية", "Status")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (stage?.requiresMonthlyTarget == true) {
                    OutlinedTextField(value = monthlyTarget, onValueChange = { monthlyTarget = it }, label = { Text(lbl("Burin Wata-Wata", "الهدف الشهري", "Monthly Target")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = additionalNotes, onValueChange = { additionalNotes = it }, label = { Text(lbl("Ƙarin Bayani", "ملاحظات إضافية", "Additional Notes")) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val composedFullName = listOf(firstName.trim(), middleName.trim(), surname.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { student.fullName }
                    val lvl = pickedLevel
                    onSave(
                        student.copy(
                            fullName = composedFullName,
                            firstName = firstName.trim(),
                            middleName = middleName.trim(),
                            surname = surname.trim(),
                            registrationNumber = regNo.trim(),
                            dateOfBirth = dob.trim(),
                            ageYears = if (ageYears > 0) ageYears else student.ageYears,
                            admissionDate = admissionDate.trim(),
                            admissionYear = admissionDate.take(4).toIntOrNull() ?: student.admissionYear,
                            gender = studentGender.label,
                            quickPreset = quickPreset.key,
                            classId = pickedClass?.id ?: student.classId,
                            className = pickedClass?.name ?: student.className,
                            learningLevelId = lvl?.id ?: student.learningLevelId,
                            learningLevelName = lvl?.let { OfficialSchoolHierarchy.localizedLevelName(it.orderIndex, it.name, language) } ?: student.learningLevelName,
                            homeAddress = addr.trim(),
                            houseNo = houseNo.trim(),
                            lastSchoolAttended = lastSchool.trim(),
                            studentPhone = studentPhone.trim(),
                            studentEmail = studentEmail.trim(),
                            hasMedicalCondition = hasMedCond == true,
                            medicalConditionDetails = if (hasMedCond == true) medCondDetails.trim() else "",
                            needsMedicationAtSchool = needsMed == true,
                            medicationDetails = if (needsMed == true) medDetails.trim() else "",
                            hasOtherMedicalIssues = hasOtherMed == true,
                            otherMedicalIssuesDetails = if (hasOtherMed == true) otherMedDetails.trim() else "",
                            parentName = guardianName.trim(),
                            parentPhone = guardianPhone.trim(),
                            parentEmail = guardianEmail.trim(),
                            emergencyContact = guardianPhone.trim(),
                            guardianGender = guardianGender.label,
                            guardianRelationship = guardianRel,
                            guardianAddress = guardianAddr.trim(),
                            guardianHouseNo = guardianHouseNo.trim(),
                            quranStage = stage?.key ?: student.quranStage,
                            canReadArabic = canReadArabic,
                            quranStageStatus = stageStatus.trim(),
                            monthlyTargetJuz = if (stage?.requiresMonthlyTarget == true) monthlyTarget.trim() else "",
                            additionalNotes = additionalNotes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier.testTag("owner_edit_save_btn")
            ) {
                Text(lbl("Ajiye", "حفظ", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lbl("Soke", "إلغاء", "Cancel"))
            }
        }
    )
}
