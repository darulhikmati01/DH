package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DelegatedPermission
import com.example.data.model.StudentEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.SchoolViewModel
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal data class OwnerVaultLabels(
    val fullDetailsBtn: String,
    val dialogTitle: String,
    val credentialsSection: String,
    val idLabel: String,
    val passwordLabel: String,
    val showPasswordDesc: String,
    val hidePasswordDesc: String,
    val copyIdDesc: String,
    val copyPassDesc: String,
    val copiedIdMsg: String,
    val copiedPassMsg: String,
    val awaitingOwnerPass: String,
    val legacyHashNotice: String,
    val resetToStoreBtn: String,
    val profileSection: String,
    val studentProfileSection: String,
    val medicalSection: String,
    val guardianSection: String,
    val quranSection: String,
    val declarationSection: String,
    val permissionsSection: String,
    val closeBtn: String,
    val editBtn: String,
    val resetPassBtn: String,
    val searchHint: String,
    val allRoles: String,
    val ownerNoticeTitle: String,
    val ownerNoticeBody: String,
    val ownerOnlyPassNote: String,
    val yesText: String,
    val noText: String,
    val registeredAtLabel: String,
    val deviceBoundLabel: String,
    val noDeviceBound: String,
    val fatherLabel: String,
    val genderLabel: String,
    val dobLabel: String,
    val phoneLabel: String,
    val emailLabel: String,
    val addressLabel: String,
    val classDeptLabel: String,
    val linkedStudentsLabel: String,
    val googleLabel: String,
    val facebookLabel: String,
    val statusLabel: String,
    val approvedText: String,
    val pendingText: String,
    val activeText: String,
    val inactiveText: String
)

@Composable
internal fun rememberOwnerVaultLabels(): OwnerVaultLabels {
    val language = LocalAppLanguage.current
    return remember(language) {
        when (language) {
            AppLanguage.HAUSA -> OwnerVaultLabels(
                fullDetailsBtn = "Duba Duka",
                dialogTitle = "Cikakkun Bayanai",
                credentialsSection = "ID da Kalmar Sirri (Owner Kaɗai)",
                idLabel = "Lambar ID",
                passwordLabel = "Kalmar Sirri (Password)",
                showPasswordDesc = "Nuna kalmar sirri",
                hidePasswordDesc = "Ɓoye kalmar sirri",
                copyIdDesc = "Kwafi lambar ID",
                copyPassDesc = "Kwafi kalmar sirri",
                copiedIdMsg = "An kwafi lambar ID.",
                copiedPassMsg = "An kwafi kalmar sirri.",
                awaitingOwnerPass = "Ana jiran Owner ya saita ID da Password",
                legacyHashNotice = "Tsohon password (a sake saita shi sau ɗaya don a ganshi)",
                resetToStoreBtn = "Sake Saita",
                profileSection = "Bayanan Asusu",
                studentProfileSection = "Bayanan Rijistar Ɗalibi",
                medicalSection = "Bayanan Lafiya",
                guardianSection = "Bayanan Uba / Mai Kula",
                quranSection = "Matakin Karatun Al-Qur'ani",
                declarationSection = "Alƙawari da Sa Hannu",
                permissionsSection = "Izinin Aiki (Permissions)",
                closeBtn = "Rufe",
                editBtn = "Gyara / Izini",
                resetPassBtn = "Saita Password",
                searchHint = "Nemo suna, ID, lambar waya ko aji...",
                allRoles = "Duka",
                ownerNoticeTitle = "Cikakken Ikon Owner (Owner 1 Kaɗai)",
                ownerNoticeBody = "Owner na iya ganin cikakkun bayanan kowa — suna, lambar waya, adireshi, aji, bayanan ɗalibi, ID da kalmar sirri (password) — a kowane lokaci.",
                ownerOnlyPassNote = "Kalmar sirri tana rufe a asirce a na'urar Owner kaɗai.",
                yesText = "Eh",
                noText = "A'a",
                registeredAtLabel = "Ranar Rijista",
                deviceBoundLabel = "Na'urar da ke haɗe",
                noDeviceBound = "Ba a haɗa na'ura ba tukuna",
                fatherLabel = "Sunan Uba / Famili",
                genderLabel = "Jinsi",
                dobLabel = "Ranar Haihuwa",
                phoneLabel = "Lambar Waya",
                emailLabel = "Imel",
                addressLabel = "Adireshi",
                classDeptLabel = "Aji / Sashe",
                linkedStudentsLabel = "ID na Ɗalibai masu alaƙa",
                googleLabel = "Google",
                facebookLabel = "Facebook",
                statusLabel = "Matsayi",
                approvedText = "An Amince",
                pendingText = "Ana Jira",
                activeText = "Yana Aiki",
                inactiveText = "An Dakatar"
            )
            AppLanguage.ARABIC -> OwnerVaultLabels(
                fullDetailsBtn = "عرض التفاصيل",
                dialogTitle = "البيانات الكاملة",
                credentialsSection = "الرقم التعريفي وكلمة المرور (للمالك فقط)",
                idLabel = "الرقم التعريفي (ID)",
                passwordLabel = "كلمة المرور",
                showPasswordDesc = "إظهار كلمة المرور",
                hidePasswordDesc = "إخفاء كلمة المرور",
                copyIdDesc = "نسخ الرقم التعريفي",
                copyPassDesc = "نسخ كلمة المرور",
                copiedIdMsg = "تم نسخ الرقم التعريفي.",
                copiedPassMsg = "تم نسخ كلمة المرور.",
                awaitingOwnerPass = "بانتظار إصدار الرقم وكلمة المرور من المالك",
                legacyHashNotice = "كلمة مرور قديمة مشفرة (أعد تعيينها مرة واحدة لعرضها)",
                resetToStoreBtn = "إعادة التعيين",
                profileSection = "بيانات الحساب",
                studentProfileSection = "بيانات تسجيل الطالب",
                medicalSection = "المعلومات الصحية",
                guardianSection = "بيانات ولي الأمر",
                quranSection = "مرحلة تعلم القرآن",
                declarationSection = "الإقرار والتوقيع",
                permissionsSection = "الصلاحيات",
                closeBtn = "إغلاق",
                editBtn = "تعديل / صلاحيات",
                resetPassBtn = "تغيير كلمة المرور",
                searchHint = "ابحث بالاسم أو الرقم أو الهاتف أو الفصل...",
                allRoles = "الكل",
                ownerNoticeTitle = "التحكم الكامل للمالك (مالك واحد فقط)",
                ownerNoticeBody = "يمكن للمالك عرض جميع بيانات الأعضاء — الاسم والهاتف والعنوان والفصل وبيانات الطالب والرقم التعريفي وكلمة المرور — في أي وقت.",
                ownerOnlyPassNote = "كلمات المرور محفوظة ومشفرة للمالك فقط.",
                yesText = "نعم",
                noText = "لا",
                registeredAtLabel = "تاريخ التسجيل",
                deviceBoundLabel = "الجهاز المرتبط",
                noDeviceBound = "لم يُربط جهاز بعد",
                fatherLabel = "اسم الأب / العائلة",
                genderLabel = "الجنس",
                dobLabel = "تاريخ الميلاد",
                phoneLabel = "رقم الهاتف",
                emailLabel = "البريد الإلكتروني",
                addressLabel = "العنوان",
                classDeptLabel = "الفصل / القسم",
                linkedStudentsLabel = "أرقام الطلاب المرتبطين",
                googleLabel = "جوجل",
                facebookLabel = "فيسبوك",
                statusLabel = "الحالة",
                approvedText = "معتمد",
                pendingText = "قيد الانتظار",
                activeText = "نشط",
                inactiveText = "موقوف"
            )
            AppLanguage.ENGLISH -> OwnerVaultLabels(
                fullDetailsBtn = "Full Details",
                dialogTitle = "Complete Member Profile",
                credentialsSection = "ID & Password (Owner Only)",
                idLabel = "School ID",
                passwordLabel = "Password",
                showPasswordDesc = "Show password",
                hidePasswordDesc = "Hide password",
                copyIdDesc = "Copy School ID",
                copyPassDesc = "Copy password",
                copiedIdMsg = "School ID copied.",
                copiedPassMsg = "Password copied.",
                awaitingOwnerPass = "Awaiting Owner ID & Password issuance",
                legacyHashNotice = "Legacy encrypted password (reset once to store for viewing)",
                resetToStoreBtn = "Reset Now",
                profileSection = "Account Details",
                studentProfileSection = "Full Student Registration Details",
                medicalSection = "Medical Information",
                guardianSection = "Parent / Guardian Details",
                quranSection = "Qur'an Learning Stage",
                declarationSection = "Declaration & Signatures",
                permissionsSection = "Delegated Permissions",
                closeBtn = "Close",
                editBtn = "Delegate / Edit",
                resetPassBtn = "Reset Password",
                searchHint = "Search name, ID, phone or class...",
                allRoles = "All",
                ownerNoticeTitle = "Owner Full Directory & Vault (Owner: 1 Only)",
                ownerNoticeBody = "The Owner can view every member's complete profile — personal info, student record, School ID, and encrypted password — at any time.",
                ownerOnlyPassNote = "Passwords are encrypted in Android Keystore for Owner view only.",
                yesText = "Yes",
                noText = "No",
                registeredAtLabel = "Registered On",
                deviceBoundLabel = "Bound Device",
                noDeviceBound = "Not bound yet",
                fatherLabel = "Father / Surname",
                genderLabel = "Gender",
                dobLabel = "Date of Birth",
                phoneLabel = "Phone Number",
                emailLabel = "Email",
                addressLabel = "Home Address",
                classDeptLabel = "Class / Department",
                linkedStudentsLabel = "Linked Student IDs",
                googleLabel = "Google",
                facebookLabel = "Facebook",
                statusLabel = "Status",
                approvedText = "Approved",
                pendingText = "Pending",
                activeText = "Active",
                inactiveText = "Inactive"
            )
        }
    }
}

@Composable
internal fun OwnerCredentialRow(
    user: UserAccountEntity,
    isSingleOwner: Boolean,
    viewModel: SchoolViewModel,
    labels: OwnerVaultLabels,
    onRequestPasswordReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isSingleOwner) return
    val clipboardManager = LocalClipboardManager.current
    var revealedPassword by remember(user.id, user.ownerEncryptedPassword) { mutableStateOf<String?>(null) }
    var passwordVisible by remember(user.id, user.ownerEncryptedPassword) { mutableStateOf(false) }
    var checkedVault by remember(user.id, user.ownerEncryptedPassword) { mutableStateOf(false) }

    val isAwaitingIssue = user.passwordHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS ||
        user.passwordHash == SchoolRepository.OWNER_CLAIM_PENDING ||
        user.passwordHash == "GOOGLE_AUTH" ||
        user.passwordHash == "OWNER_REGISTERED"
    val hasVaultBlob = user.ownerEncryptedPassword.isNotBlank()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CreamBackground,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(labels.idLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Text(
                        text = user.schoolIdNo.ifBlank { "-" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (user.schoolIdNo.isNotBlank()) {
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(user.schoolIdNo))
                            viewModel.emitMessage(labels.copiedIdMsg)
                        },
                        modifier = Modifier.testTag("copy_user_id_${user.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = labels.copyIdDesc,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = BorderWarm)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(labels.passwordLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    when {
                        isAwaitingIssue -> Text(
                            text = labels.awaitingOwnerPass,
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldDark,
                            fontWeight = FontWeight.Medium
                        )
                        !hasVaultBlob || (checkedVault && revealedPassword == null) -> Text(
                            text = labels.legacyHashNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldDark
                        )
                        passwordVisible && revealedPassword != null -> Text(
                            text = revealedPassword ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("revealed_password_text_${user.id}")
                        )
                        else -> Text(
                            text = "••••••••",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = InkPrimary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        isAwaitingIssue || !hasVaultBlob || (checkedVault && revealedPassword == null) -> {
                            TextButton(
                                onClick = onRequestPasswordReset,
                                modifier = Modifier.testTag("vault_reset_btn_${user.id}")
                            ) {
                                Text(labels.resetToStoreBtn, color = GoldDark, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        else -> {
                            if (passwordVisible && revealedPassword != null) {
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(revealedPassword ?: ""))
                                        viewModel.emitMessage(labels.copiedPassMsg)
                                    },
                                    modifier = Modifier.testTag("copy_user_pass_${user.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = labels.copyPassDesc,
                                        tint = GoldDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (passwordVisible) {
                                        passwordVisible = false
                                    } else if (revealedPassword != null) {
                                        passwordVisible = true
                                    } else {
                                        viewModel.revealUserPasswordForOwner(user) { plain, _ ->
                                            checkedVault = true
                                            revealedPassword = plain
                                            if (plain != null) {
                                                passwordVisible = true
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("toggle_reveal_user_pass_${user.id}")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) labels.hidePasswordDesc else labels.showPasswordDesc,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerMemberDetailsDialog(
    user: UserAccountEntity,
    linkedStudent: StudentEntity?,
    isSingleOwner: Boolean,
    viewModel: SchoolViewModel,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onResetPasswordClick: () -> Unit
) {
    val labels = rememberOwnerVaultLabels()
    val userRole = enumValues<UserRole>().firstOrNull { it.name == user.role } ?: UserRole.STUDENT
    val targetIsSingleOwner = user.isSingleOwnerAccount()
    val delegatedSet = user.delegatedPermissions()
    val registeredDate = remember(user.createdAt) {
        if (user.createdAt <= 0L) "-"
        else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Africa/Lagos")
        }.format(Date(user.createdAt))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user.fullName, style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                Text("${labels.dialogTitle} • ${userRole.label}", style = MaterialTheme.typography.labelMedium, color = GoldDark)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = if (user.isOwnerApproved || targetIsSingleOwner) labels.approvedText else labels.pendingText,
                        backgroundColor = if (user.isOwnerApproved || targetIsSingleOwner) EmeraldSoft else GoldLight,
                        contentColor = if (user.isOwnerApproved || targetIsSingleOwner) EmeraldDeep else GoldDark
                    )
                    StatusPill(
                        text = if (user.isActive || targetIsSingleOwner) labels.activeText else labels.inactiveText,
                        backgroundColor = if (user.isActive || targetIsSingleOwner) EmeraldSoft else GoldLight,
                        contentColor = if (user.isActive || targetIsSingleOwner) EmeraldDeep else DangerRed
                    )
                }

                if (isSingleOwner) {
                    Text(labels.credentialsSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    OwnerCredentialRow(
                        user = user,
                        isSingleOwner = true,
                        viewModel = viewModel,
                        labels = labels,
                        onRequestPasswordReset = onResetPasswordClick
                    )
                    Text(labels.ownerOnlyPassNote, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }

                HorizontalDivider(color = BorderWarm)
                Text(labels.profileSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                DetailInfoRow(labels.idLabel, user.schoolIdNo)
                DetailInfoRow(labels.fatherLabel, user.fatherName)
                DetailInfoRow(labels.genderLabel, user.gender)
                DetailInfoRow(labels.dobLabel, user.dateOfBirth)
                DetailInfoRow(labels.phoneLabel, user.phone)
                DetailInfoRow(labels.emailLabel, user.email)
                DetailInfoRow(labels.addressLabel, user.homeAddress)
                DetailInfoRow(labels.classDeptLabel, user.classOrDepartment)
                DetailInfoRow(labels.linkedStudentsLabel, user.linkedStudentCodesCsv)
                DetailInfoRow(labels.googleLabel, user.connectedGoogleEmail)
                DetailInfoRow(labels.facebookLabel, user.connectedFacebookId)
                val devicePolicyLabel = if (com.example.data.repository.UserDevicePolicyHelper.isMultiDevicePolicy(user.boundDeviceId)) {
                    "Multiple devices allowed (up to ${com.example.data.repository.UserDevicePolicyHelper.parseMaxDevices(user.boundDeviceId)})"
                } else {
                    user.boundDeviceId.ifBlank { labels.noDeviceBound }
                }
                DetailInfoRow(labels.deviceBoundLabel, devicePolicyLabel)
                DetailInfoRow(labels.registeredAtLabel, registeredDate)

                HorizontalDivider(color = BorderWarm)
                Text(labels.permissionsSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                Text(
                    text = if (targetIsSingleOwner) {
                        DelegatedPermission.entries.joinToString(", ") { it.label }
                    } else if (delegatedSet.isEmpty()) {
                        "-"
                    } else {
                        delegatedSet.joinToString(", ") { it.label }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary
                )

                if (linkedStudent != null) {
                    HorizontalDivider(color = BorderWarm)
                    Text(labels.studentProfileSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    DetailInfoRow("Registration No", linkedStudent.registrationNumber)
                    DetailInfoRow("First / Middle / Surname", listOf(linkedStudent.firstName, linkedStudent.middleName, linkedStudent.surname).filter { it.isNotBlank() }.joinToString(" "))
                    DetailInfoRow("Age", if (linkedStudent.ageYears > 0) "${linkedStudent.ageYears}" else "")
                    DetailInfoRow("House No", linkedStudent.houseNo)
                    DetailInfoRow("Last School", linkedStudent.lastSchoolAttended)
                    DetailInfoRow("Level", linkedStudent.learningLevelName)
                    DetailInfoRow("Branch", linkedStudent.branchName)
                    DetailInfoRow("Admission Date", linkedStudent.admissionDate)
                    DetailInfoRow("Arrears (₦)", "₦${linkedStudent.arrearsBalanceNgn}")

                    Text(labels.medicalSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    DetailInfoRow(
                        "Medical Condition",
                        if (linkedStudent.hasMedicalCondition) "${labels.yesText} — ${linkedStudent.medicalConditionDetails}" else labels.noText
                    )
                    DetailInfoRow(
                        "Medication at School",
                        if (linkedStudent.needsMedicationAtSchool) "${labels.yesText} — ${linkedStudent.medicationDetails}" else labels.noText
                    )
                    DetailInfoRow(
                        "Other Medical Issues",
                        if (linkedStudent.hasOtherMedicalIssues) "${labels.yesText} — ${linkedStudent.otherMedicalIssuesDetails}" else labels.noText
                    )

                    Text(labels.guardianSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    DetailInfoRow("Parent / Guardian", linkedStudent.parentName)
                    DetailInfoRow("Relationship", linkedStudent.guardianRelationship)
                    DetailInfoRow("Guardian Gender", linkedStudent.guardianGender)
                    DetailInfoRow(labels.phoneLabel, linkedStudent.parentPhone)
                    DetailInfoRow(labels.emailLabel, linkedStudent.parentEmail)
                    DetailInfoRow("Emergency Contact", linkedStudent.emergencyContact)
                    DetailInfoRow("Guardian Address", listOf(linkedStudent.guardianAddress, linkedStudent.guardianHouseNo).filter { it.isNotBlank() }.joinToString(" • "))

                    Text(labels.quranSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    DetailInfoRow("Stage", linkedStudent.quranStage)
                    DetailInfoRow(
                        "Can Read Arabic",
                        when (linkedStudent.canReadArabic) {
                            true -> labels.yesText
                            false -> labels.noText
                            null -> "-"
                        }
                    )
                    DetailInfoRow("Status (Juz/Chapter)", linkedStudent.quranStageStatus)
                    DetailInfoRow("Monthly Target", linkedStudent.monthlyTargetJuz)
                    DetailInfoRow("Previous Level", linkedStudent.prevLevelCompleted)
                    DetailInfoRow("Previous Teachers", linkedStudent.prevQuranTeachers)
                    DetailInfoRow("Reason Leaving", linkedStudent.reasonForLeavingPrevSchool)
                    DetailInfoRow("Additional Notes", linkedStudent.additionalNotes)

                    Text(labels.declarationSection, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    DetailInfoRow("Uniform Rules Agreed", if (linkedStudent.uniformRulesAgreed) "${labels.yesText} (${linkedStudent.uniformSignature} • ${linkedStudent.uniformSignedDate})" else labels.noText)
                    DetailInfoRow("Declaration Agreed", if (linkedStudent.declarationAgreed) "${labels.yesText} (${linkedStudent.declarationSignature} • ${linkedStudent.declarationSignedDate})" else labels.noText)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isSingleOwner) {
                    TextButton(
                        onClick = onResetPasswordClick,
                        modifier = Modifier.testTag("details_reset_pass_btn")
                    ) {
                        Text(labels.resetPassBtn, color = GoldDark)
                    }
                }
                Button(
                    onClick = onEditClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("details_edit_user_btn")
                ) {
                    Text(labels.editBtn)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(labels.closeBtn)
            }
        }
    )
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    val cleanValue = value.trim().ifBlank { "-" }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = cleanValue,
            style = MaterialTheme.typography.bodySmall,
            color = InkPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}
