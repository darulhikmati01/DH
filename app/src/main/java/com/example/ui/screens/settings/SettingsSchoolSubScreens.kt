package com.example.ui.screens.settings

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.ExtendedSettingsPrefs
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.SchoolConfigEntity
import com.example.data.model.StaffEntity
import com.example.data.model.StudentEntity
import com.example.data.model.TeacherEntity
import com.example.data.model.UserAccountEntity
import com.example.data.remote.AppReleaseNotice
import com.example.ui.SchoolViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.QuickModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PureWhite

@Composable
fun SchoolPreferencesSubScreen(
    viewModel: SchoolViewModel,
    config: SchoolConfigEntity,
    extPrefs: ExtendedSettingsPrefs,
    videoAutoPlay: Boolean,
    videoAutoScroll: Boolean,
    confirmBeforeActions: Boolean,
    canManageSettings: Boolean,
    language: AppLanguage,
    onRequestSaveConfig: (SchoolConfigEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var schoolName by remember(config) { mutableStateOf(config.schoolName) }
    var arabicName by remember(config) { mutableStateOf(config.arabicName) }
    var motto by remember(config) { mutableStateOf(config.motto) }
    var phone by remember(config) { mutableStateOf(config.phone) }
    var email by remember(config) { mutableStateOf(config.email) }
    var address by remember(config) { mutableStateOf(config.address) }
    var academicYear by remember(config) { mutableStateOf(config.academicYear) }
    var curriculumLang by remember(config) { mutableStateOf(config.language) }
    var fajrStartLabel by remember(config) { mutableStateOf(config.fajrStartTimeLabel) }
    var thuFriEndTime by remember(config) { mutableStateOf(config.thuFriMorningEndTime) }
    var eidFitrDays by remember(config) { mutableStateOf(config.eidAlFitrDays.toString()) }
    var eidAdhaDays by remember(config) { mutableStateOf(config.eidAlAdhaDays.toString()) }
    var admissionFee by remember(config) { mutableStateOf(config.admissionFeeNgn.toString()) }
    var monthlyFee by remember(config) { mutableStateOf(config.monthlyFeeNgn.toString()) }
    var walimaFee by remember(config) { mutableStateOf(config.walimaSaukaFeeNgn.toString()) }
    var annualFee by remember(config) { mutableStateOf(config.annualFeeNgn.toString()) }
    var khatmulFee by remember(config) { mutableStateOf(config.khatmulFeeNgn.toString()) }
    var khatmulApproved by remember(config) { mutableStateOf(config.khatmulFeePolicyApproved) }
    var bankAccountName by remember(config) { mutableStateOf(config.bankAccountName) }
    var bankAccountNumber by remember(config) { mutableStateOf(config.bankAccountNumber) }
    var bankName by remember(config) { mutableStateOf(config.bankName) }
    var paymentWhatsapp by remember(config) { mutableStateOf(config.paymentWhatsappNumber) }
    var registrationNumberFormat by remember(config) { mutableStateOf(config.registrationNumberFormat) }
    var hijriEnabled by remember(config) { mutableStateOf(config.hijriCalendarEnabled) }
    var settingsValidationError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Zaɓuɓɓukan Karatu da Bidiyo na DH 01"
                AppLanguage.ARABIC -> "تفضيلات القراءة والفيديو في DH 01"
                AppLanguage.ENGLISH -> "Study, Reading & Playback Preferences"
            }
        ) {
            SettingsChoiceChipRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Riwayar Mushaf (Zaɓin Asali)"
                    AppLanguage.ARABIC -> "رواية المصحف الافتراضية"
                    AppLanguage.ENGLISH -> "Default Mushaf Riwayah"
                },
                options = listOf(
                    "HAFS" to "Hafs 'an 'Asim",
                    "WARSH" to "Warsh 'an Nafi'"
                ),
                selectedKey = extPrefs.defaultMushafRiwayah,
                tagPrefix = "pref_riwayah",
                onSelect = { viewModel.updateExtendedSettings(extPrefs.copy(defaultMushafRiwayah = it)) }
            )
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Bidiyo Auto-Play (Na Zaɓi)"
                    AppLanguage.ARABIC -> "التشغيل التلقائي للفيديو"
                    AppLanguage.ENGLISH -> "Video Auto-Play (Optional)"
                },
                checked = videoAutoPlay,
                testTag = "pref_video_autoplay_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.setVideoAutoPlay(it) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Bidiyo Auto-Scroll (Na Zaɓi)"
                    AppLanguage.ARABIC -> "التمرير التلقائي للفيديو"
                    AppLanguage.ENGLISH -> "Video Auto-Scroll (Optional)"
                },
                checked = videoAutoScroll,
                testTag = "pref_video_autoscroll_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.setVideoAutoScroll(it) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Tabbatarwa Kafin Aiki (Goge, Wallafa, Ajiye, Fita)"
                    AppLanguage.ARABIC -> "التأكيد قبل الإجراءات (حذف، نشر، حفظ، خروج)"
                    AppLanguage.ENGLISH -> "Confirm Before Actions (Delete, Post, Save, Exit)"
                },
                checked = confirmBeforeActions,
                testTag = "pref_confirm_actions_toggle",
                onCheckedChange = { viewModel.setConfirmBeforeActions(it) }
            )
        }

        SectionHeader(strings.sectionGovernanceAndEdition)
        if (canManageSettings) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Official School Settings (NGN • ${config.timeZoneId})", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("School Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = arabicName, onValueChange = { arabicName = it }, label = { Text("Arabic Institution Name (دار الحكم)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = motto, onValueChange = { motto = it }, label = { Text("Motto") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Academic Year") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = curriculumLang, onValueChange = { curriculumLang = it }, label = { Text("Curriculum Languages") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Official Address (Damare, Yola South)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    HorizontalDivider(color = BorderWarm)
                    Text("Schedule & Holiday Governance (${config.timeZoneId})", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fajrStartLabel, onValueChange = { fajrStartLabel = it }, label = { Text("Fajr Start Label") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = thuFriEndTime, onValueChange = { thuFriEndTime = it }, label = { Text("Thu–Fri End (HH:mm)") }, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = eidFitrDays, onValueChange = { eidFitrDays = it.filter(Char::isDigit) }, label = { Text("Eid al-Fitr Days") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = eidAdhaDays, onValueChange = { eidAdhaDays = it.filter(Char::isDigit) }, label = { Text("Eid al-Adha Days") }, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider(color = BorderWarm)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = admissionFee, onValueChange = { admissionFee = it.filter(Char::isDigit) }, label = { Text("Admission Fee (₦)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = monthlyFee, onValueChange = { monthlyFee = it.filter(Char::isDigit) }, label = { Text("Monthly Fee (₦)") }, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = walimaFee, onValueChange = { walimaFee = it.filter(Char::isDigit) }, label = { Text("Walima / Sauka (₦)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = annualFee, onValueChange = { annualFee = it.filter(Char::isDigit) }, label = { Text("Annual Fee (₦)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = khatmulFee, onValueChange = { khatmulFee = it.filter(Char::isDigit) }, label = { Text("Proposed Graduation / Khatmul Fee (₦)") }, modifier = Modifier.fillMaxWidth())
                    HorizontalDivider(color = BorderWarm)
                    Text("Official Payment Bank & WhatsApp", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    OutlinedTextField(value = bankAccountName, onValueChange = { bankAccountName = it }, label = { Text("Bank Account Name") }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bankAccountNumber, onValueChange = { bankAccountNumber = it.filter(Char::isDigit) }, label = { Text("Account Number") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = paymentWhatsapp, onValueChange = { paymentWhatsapp = it }, label = { Text("Receipt WhatsApp Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = registrationNumberFormat,
                        onValueChange = { registrationNumberFormat = it },
                        label = { Text("Registration Number Format (Admin-Configurable)") },
                        supportingText = { Text("Leave blank if not yet defined. Permanent Student IDs remain immutable.") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_reg_format_input"),
                        singleLine = true
                    )
                    SettingsToggleRow(
                        title = "Formally Approve Khatmul Fee Policy (₦50,000 — Under Review)",
                        checked = khatmulApproved,
                        onCheckedChange = { khatmulApproved = it }
                    )
                    SettingsToggleRow(
                        title = "Hijri Calendar Integration",
                        checked = hijriEnabled,
                        onCheckedChange = { hijriEnabled = it }
                    )
                    settingsValidationError?.let { errText ->
                        Text(errText, color = DangerRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val trimmedName = schoolName.trim()
                            val trimmedEmail = email.trim()
                            val fitrParsed = eidFitrDays.toIntOrNull()
                            val adhaParsed = eidAdhaDays.toIntOrNull()
                            val feesValid = listOf(admissionFee, monthlyFee, walimaFee, annualFee, khatmulFee)
                                .all { it.isBlank() || (it.toIntOrNull() ?: -1) >= 0 }
                            when {
                                trimmedName.isBlank() -> settingsValidationError = when (language) {
                                    AppLanguage.HAUSA -> "Rubuta sunan makaranta kafin ajiyewa."
                                    AppLanguage.ARABIC -> "يرجى إدخال اسم المدرسة قبل الحفظ."
                                    AppLanguage.ENGLISH -> "School Name cannot be blank."
                                }
                                trimmedEmail.isNotBlank() && !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> settingsValidationError = when (language) {
                                    AppLanguage.HAUSA -> "Imel ɗin bai dace ba."
                                    AppLanguage.ARABIC -> "البريد الإلكتروني غير صالح."
                                    AppLanguage.ENGLISH -> "Please enter a valid email address."
                                }
                                fitrParsed == null || fitrParsed !in 1..7 || adhaParsed == null || adhaParsed !in 1..7 -> settingsValidationError = when (language) {
                                    AppLanguage.HAUSA -> "Kwanakin Idin Sallah su kasance tsakanin 1 zuwa 7."
                                    AppLanguage.ARABIC -> "أيام العيد يجب أن تكون بين 1 و 7."
                                    AppLanguage.ENGLISH -> "Eid holiday days must be between 1 and 7."
                                }
                                !feesValid -> settingsValidationError = when (language) {
                                    AppLanguage.HAUSA -> "Kuɗaɗen makaranta su zama lambobi masu inganci."
                                    AppLanguage.ARABIC -> "يجب أن تكون الرسوم أرقاماً صحيحة."
                                    AppLanguage.ENGLISH -> "Fees must be valid non-negative numbers."
                                }
                                else -> {
                                    settingsValidationError = null
                                    onRequestSaveConfig(
                                        config.copy(
                                            schoolName = trimmedName,
                                            arabicName = arabicName.trim().ifBlank { "دار الحكم" },
                                            motto = motto.trim(),
                                            academicYear = academicYear.trim(),
                                            language = curriculumLang.trim(),
                                            address = address.trim(),
                                            phone = phone.trim(),
                                            email = trimmedEmail,
                                            fajrStartTimeLabel = fajrStartLabel.trim().ifBlank { "After Fajr (Configurable)" },
                                            thuFriMorningEndTime = thuFriEndTime.trim().ifBlank { "09:00" },
                                            eidAlFitrDays = fitrParsed,
                                            eidAlAdhaDays = adhaParsed,
                                            admissionFeeNgn = admissionFee.toIntOrNull() ?: 5000,
                                            monthlyFeeNgn = monthlyFee.toIntOrNull() ?: 1000,
                                            walimaSaukaFeeNgn = walimaFee.toIntOrNull() ?: 1000,
                                            annualFeeNgn = annualFee.toIntOrNull() ?: 1000,
                                            khatmulFeeNgn = khatmulFee.toIntOrNull() ?: 50000,
                                            khatmulFeePolicyApproved = khatmulApproved,
                                            bankAccountName = bankAccountName.trim(),
                                            bankAccountNumber = bankAccountNumber.trim(),
                                            bankName = bankName.trim(),
                                            paymentWhatsappNumber = paymentWhatsapp.trim(),
                                            registrationNumberFormat = registrationNumberFormat.trim(),
                                            hijriCalendarEnabled = hijriEnabled
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_official_settings_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) { Text(strings.saveOfficialSettingsBtn) }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GoldLight),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldDeep)
                        Text(strings.ownerLockedSettingsTitle, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    }
                    Text(strings.ownerLockedSettingsBody, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageDataSubScreen(
    viewModel: SchoolViewModel,
    extPrefs: ExtendedSettingsPrefs,
    isOwner: Boolean,
    allUsers: List<UserAccountEntity>,
    allTeachers: List<TeacherEntity>,
    allStaff: List<StaffEntity>,
    allStudents: List<StudentEntity>,
    allPosts: List<CommunityPostEntity>,
    allAuditLogs: List<AuditLogEntity>,
    allDevices: List<ApprovedDeviceEntity>,
    cloudSignedIn: Boolean,
    notifAllowed: Boolean,
    channelBlocked: Boolean,
    ttsReady: Boolean,
    arabicTtsReady: Boolean,
    isPreUpdateSyncing: Boolean,
    preUpdateSyncLabel: String,
    confirmBeforeActions: Boolean,
    language: AppLanguage,
    onNavigate: (String) -> Unit,
    onRequestOwnerAction: (String) -> Unit,
    onHealthChanged: () -> Unit
) {
    val context = LocalContext.current
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var cacheStatusMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Ajiya da Sabunta Bayanai"
                AppLanguage.ARABIC -> "مزامنة التحديثات والبيانات"
                AppLanguage.ENGLISH -> "Pre-Update Cloud Sync & Data Usage"
            }
        ) {
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Sabuntawar Ƙarshe"
                    AppLanguage.ARABIC -> "آخر مزامنة"
                    AppLanguage.ENGLISH -> "Last Pre-Update Sync"
                },
                value = preUpdateSyncLabel.ifBlank { "Not synced yet" }
            )
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.syncAllUpdatesBeforeAppUpdate(silent = false) },
                    enabled = !isPreUpdateSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_sync_now_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isPreUpdateSyncing) "Syncing..." else when (language) {
                            AppLanguage.HAUSA -> "Ajiye & Dauki Sabbin Bayanai Yanzu"
                            AppLanguage.ARABIC -> "مزامنة آخر التحديثات الآن"
                            AppLanguage.ENGLISH -> "Sync Latest Updates Now"
                        }
                    )
                }
            }
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Yanayin Rage Data (Low-Data Mode)"
                    AppLanguage.ARABIC -> "وضع توفير البيانات"
                    AppLanguage.ENGLISH -> "Low-Data Mode"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Rage amfani da intanet wajen loda hotuna da bidiyo"
                    AppLanguage.ARABIC -> "تقليل استهلاك الإنترنت للصور ومقاطع الفيديو"
                    AppLanguage.ENGLISH -> "Reduces mobile data usage for media previews"
                },
                checked = extPrefs.lowDataMode,
                testTag = "storage_low_data_toggle",
                onCheckedChange = { viewModel.updateExtendedSettings(extPrefs.copy(lowDataMode = it)) }
            )
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Ma'ajiyar Wucin Gadi (Cache) da Backup"
                AppLanguage.ARABIC -> "ذاكرة التخزين المؤقت والنسخ الاحتياطي"
                AppLanguage.ENGLISH -> "Cache & Backup"
            }
        ) {
            SettingsCategoryRow(
                icon = Icons.Default.Backup,
                title = "Database Backup & Audit",
                subtitle = "Cloud sync, activity logs & JSON backup export",
                testTag = "storage_open_backup_row",
                onClick = { onNavigate(AppRoutes.AUDIT_BACKUP) }
            )
            SettingsCategoryRow(
                icon = Icons.Default.DeleteSweep,
                title = when (language) {
                    AppLanguage.HAUSA -> "Share Cache (Ba a Goge Bayanan Makaranta)"
                    AppLanguage.ARABIC -> "مسح الملفات المؤقتة فقط"
                    AppLanguage.ENGLISH -> "Clear Temporary Cache"
                },
                subtitle = cacheStatusMsg ?: when (language) {
                    AppLanguage.HAUSA -> "Yana share fayilolin wucin gadi kaɗai ba tare da taɓa asusu ba"
                    AppLanguage.ARABIC -> "يمسح الملفات المؤقتة فقط دون حذف أي حساب أو سجل"
                    AppLanguage.ENGLISH -> "Safely clears temp files only — never removes accounts or records"
                },
                badgeBg = Color(0xFFFDECEC),
                badgeTint = DangerRed,
                testTag = "storage_clear_cache_row",
                showDivider = false,
                onClick = { showClearCacheConfirm = true }
            )
        }

        if (isOwner) {
            val activeUsersCount = allUsers.count { it.isActive && it.isOwnerApproved }
            val pendingUsersCount = allUsers.count { !it.isOwnerApproved }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.5.dp, GoldAccent),
                modifier = Modifier.testTag("owner_full_control_panel")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.BuildCircle, contentDescription = null, tint = EmeraldDeep)
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Cikakken Ikon Owner da Gyaran Kuskure"
                                AppLanguage.ARABIC -> "التحكم الكامل للمالك وتشخيص الأخطاء"
                                AppLanguage.ENGLISH -> "Owner Full Control & Error Diagnostics"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Users: ${allUsers.size} (Active $activeUsersCount • Pending $pendingUsersCount) • Devices: ${allDevices.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Teachers: ${allTeachers.size} • Staff: ${allStaff.size} • Students: ${allStudents.size} • Posts: ${allPosts.size} • Audit: ${allAuditLogs.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                            Text(
                                "Cloud Auth: ${if (cloudSignedIn) "Connected ✓" else "Offline / Sign in"} • Alerts: ${if (notifAllowed && !channelBlocked) "OK ✓" else "Needs Fix !"} • TTS: ${if (ttsReady) "Ready ✓" else "Fallback"} • AR: ${if (arabicTtsReady) "OK" else "Missing"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cloudSignedIn && notifAllowed && !channelBlocked) EmeraldDeep else DangerRed,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Button(
                        onClick = { onNavigate(AppRoutes.OWNER_COMMAND) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_open_owner_command_btn")
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Buɗe Cibiyar Umarni (/command)"
                                AppLanguage.ARABIC -> "فتح مركز الأوامر (/command)"
                                AppLanguage.ENGLISH -> "Open Owner Command Center (/command)"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (confirmBeforeActions) onRequestOwnerAction("push_cloud")
                                else viewModel.pushWorkspaceToCloudByOwner()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_push_cloud_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) { Text("Push → Cloud", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = {
                                if (confirmBeforeActions) onRequestOwnerAction("pull_cloud")
                                else viewModel.pullAndMergeCloudWorkspaceByOwner()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_pull_cloud_btn")
                        ) { Text("Merge ← Cloud", fontSize = 12.sp) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (confirmBeforeActions) onRequestOwnerAction("repair_defaults")
                                else viewModel.repairOfficialDefaultsByOwner()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_repair_defaults_btn")
                        ) { Text("Repair Defaults", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = {
                                if (confirmBeforeActions) onRequestOwnerAction("repair_sound")
                                else {
                                    viewModel.repairSoundAndNotifications()
                                    onHealthChanged()
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_repair_sound_btn")
                        ) { Text("Repair Sound", fontSize = 12.sp) }
                    }
                    OutlinedButton(
                        onClick = {
                            if (confirmBeforeActions) onRequestOwnerAction("clear_challenges")
                            else viewModel.clearPendingLoginChallengesByOwner()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_clear_challenges_btn"),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Share Tsoffin Buƙatun Shiga (Ba a Goge Users)"
                                AppLanguage.ARABIC -> "مسح طلبات الدخول المعلقة فقط"
                                AppLanguage.ENGLISH -> "Clear Stale Pending Login Challenges Only"
                            }
                        )
                    }
                    HorizontalDivider(color = BorderWarm)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(onClick = { onNavigate(AppRoutes.USER_PERMISSIONS) }, label = { Text("Users & RBAC") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.TEACHER_MANAGEMENT) }, label = { Text("Teachers") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.STAFF_MANAGEMENT) }, label = { Text("Staff") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.COMMUNITY) }, label = { Text("Posts & Reels") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.LIVE_CLASS) }, label = { Text("Live Class") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.TIMETABLE) }, label = { Text("Timetable") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.CALENDAR) }, label = { Text("Hijri Calendar") }, modifier = Modifier.heightIn(min = 48.dp))
                        AssistChip(onClick = { onNavigate(AppRoutes.AUDIT_BACKUP) }, label = { Text("Audit & Backup") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }
    }

    if (showClearCacheConfirm) {
        ConfirmActionDialog(
            title = when (language) {
                AppLanguage.HAUSA -> "Share Cache?"
                AppLanguage.ARABIC -> "مسح الملفات المؤقتة؟"
                AppLanguage.ENGLISH -> "Clear Temporary Cache?"
            },
            message = when (language) {
                AppLanguage.HAUSA -> "Wannan zai share fayilolin wucin gadi kaɗai. Ba zai goge asusu, bayanan ɗalibai, ko kalmomin sirri ba."
                AppLanguage.ARABIC -> "سيتم مسح الملفات المؤقتة فقط دون حذف أي حساب أو بيانات مدرسية."
                AppLanguage.ENGLISH -> "This only removes temporary cache files. Your school records, users, and passwords remain completely safe."
            },
            confirmTag = "confirm_clear_cache_btn",
            onConfirm = {
                val cleared = runCatching { context.cacheDir?.deleteRecursively() == true }.getOrDefault(false)
                cacheStatusMsg = if (cleared) "Temporary cache cleared ✓" else "Cache is already clean ✓"
                showClearCacheConfirm = false
            },
            onDismiss = { showClearCacheConfirm = false }
        )
    }
}

@Composable
fun HelpAboutSubScreen(
    releaseNotice: AppReleaseNotice?,
    language: AppLanguage,
    onNavigate: (String) -> Unit
) {
    var activePolicyDialog by remember { mutableStateOf<String?>(null) }
    val hasNewerRelease = releaseNotice != null && releaseNotice.isUpdateAvailableFor(BuildConfig.VERSION_CODE)
    val requiresUpdate = releaseNotice != null && releaseNotice.isUpdateRequiredFor(BuildConfig.VERSION_CODE)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = EmeraldDeep,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    text = when {
                        requiresUpdate -> when (language) {
                            AppLanguage.HAUSA -> "Ana Buƙatar Sabuntawa: v${releaseNotice?.latestVersionName}"
                            AppLanguage.ARABIC -> "التحديث مطلوب: v${releaseNotice?.latestVersionName}"
                            AppLanguage.ENGLISH -> "Update Required: v${releaseNotice?.latestVersionName}"
                        }
                        hasNewerRelease -> when (language) {
                            AppLanguage.HAUSA -> "Akwai Sabon Sifa: v${releaseNotice?.latestVersionName}"
                            AppLanguage.ARABIC -> "يتوفر تحديث: v${releaseNotice?.latestVersionName}"
                            AppLanguage.ENGLISH -> "Update Available: v${releaseNotice?.latestVersionName}"
                        }
                        else -> when (language) {
                            AppLanguage.HAUSA -> "Sabuwar Siga ce ✓"
                            AppLanguage.ARABIC -> "أحدث إصدار ✓"
                            AppLanguage.ENGLISH -> "Up to date ✓"
                        }
                    },
                    backgroundColor = if (requiresUpdate) DangerRed else if (hasNewerRelease) GoldAccent else PureWhite.copy(alpha = 0.16f),
                    contentColor = if (requiresUpdate) PureWhite else if (hasNewerRelease) EmeraldDeep else GoldLight
                )
                Text("DH 01 • DARUL HIKAM01", style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldLight
                )
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Manhajar tafiyar da makarantar Alƙur'ani ta DARUL HIKAM01."
                        AppLanguage.ARABIC -> "التطبيق الرسمي لإدارة مدرسة دار الحكم 01 لتحفيظ القرآن الكريم."
                        AppLanguage.ENGLISH -> "Official Qur'an School Management App for DARUL HIKAM01."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.9f)
                )
            }
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Taimako da Tuntuɓa"
                AppLanguage.ARABIC -> "المساعدة والتواصل"
                AppLanguage.ENGLISH -> "Support & Information"
            }
        ) {
            SettingsCategoryRow(
                icon = Icons.Default.Info,
                title = "School Information",
                subtitle = "About DARUL HIKAM01, mission, vision & emblem",
                testTag = "help_school_info_row",
                onClick = { onNavigate(AppRoutes.SCHOOL_INFO) }
            )
            SettingsCategoryRow(
                icon = Icons.Default.ContactPhone,
                title = "Contact & Support",
                subtitle = "Address, WhatsApp, phone, email & inquiry form",
                testTag = "help_contact_row",
                onClick = { onNavigate(AppRoutes.CONTACT) }
            )
            SettingsCategoryRow(
                icon = Icons.Default.AutoAwesome,
                title = "DH Assistant Help",
                subtitle = "Guided study & school management assistant",
                badgeBg = GoldLight,
                badgeTint = GoldDark,
                testTag = "help_assistant_row",
                onClick = { onNavigate(AppRoutes.GEMINI_ASSISTANT) }
            )
            SettingsCategoryRow(
                icon = Icons.Default.Apps,
                title = "Complete Directory (All Modules)",
                subtitle = "Browse every DH 01 module in one list",
                testTag = "help_all_modules_row",
                showDivider = false,
                onClick = { onNavigate(AppRoutes.ALL_MODULES) }
            )
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Dokoki da Sirri"
                AppLanguage.ARABIC -> "السياسات والشروط"
                AppLanguage.ENGLISH -> "Legal & Policies"
            }
        ) {
            SettingsCategoryRow(
                icon = Icons.Default.Policy,
                title = "Privacy Policy",
                subtitle = "How DH 01 protects accounts, IDs & school data",
                testTag = "help_privacy_policy_row",
                onClick = { activePolicyDialog = "privacy" }
            )
            SettingsCategoryRow(
                icon = Icons.Default.Description,
                title = "Terms of Service",
                subtitle = "Official school portal usage & device rules",
                testTag = "help_terms_row",
                showDivider = false,
                onClick = { activePolicyDialog = "terms" }
            )
        }
    }

    activePolicyDialog?.let { kind ->
        AlertDialog(
            onDismissRequest = { activePolicyDialog = null },
            title = { Text(if (kind == "privacy") "DH 01 Privacy Policy" else "DH 01 Terms of Service") },
            text = {
                Text(
                    if (kind == "privacy") {
                        "DH 01 (DARUL HIKAM01) stores school records securely on your device and in the school's protected Cloud Firestore workspace. Passwords are always stored as salted PBKDF2 hashes — never in plain text. Only authorized school roles and the School Owner can access protected administrative records."
                    } else {
                        "Access to DH 01 requires an approved School ID and Password issued by DARUL HIKAM01 leadership. Users must authenticate on each launch, keep credentials confidential, and request Owner approval for device changes, lost-device recovery, or multi-device access."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { activePolicyDialog = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun ModulesDirectorySubScreen(
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(strings.sectionGovernanceAndEdition)
        QuickModuleCard("Owner Registration & 16-Toggle Delegation", "Register members by ID No & toggle Teacher/Manager/Admin duties", Icons.Default.AdminPanelSettings, "set_rbac") { onNavigate(AppRoutes.USER_PERMISSIONS) }
        QuickModuleCard("Branch Management", "Create & manage multiple school branches", Icons.Default.AccountTree, "set_branches") { onNavigate(AppRoutes.BRANCHES) }
        QuickModuleCard("Database Backup & Audit", "Cloud sync, activity logs & JSON backup export", Icons.Default.Backup, "set_backup") { onNavigate(AppRoutes.AUDIT_BACKUP) }
        QuickModuleCard("Notification Settings", "Attendance, fee & exam alerts", Icons.Default.NotificationsActive, "set_notif") { onNavigate(AppRoutes.NOTIFICATIONS) }

        SectionHeader(strings.sectionAcademicModules)
        QuickModuleCard("Student Dashboard & Records", "KPIs, search, profiles, promotions & transfers", Icons.Default.People, "set_students_dash") { onNavigate(AppRoutes.STUDENT_DASHBOARD) }
        QuickModuleCard("Student Registration", "Owner / delegated student enrollment (DH-000001)", Icons.Default.PersonAdd, "set_student_reg") { onNavigate(AppRoutes.STUDENT_REGISTRATION) }
        QuickModuleCard("Admissions Management", "Review & approve pending applications", Icons.Default.AssignmentTurnedIn, "set_admissions") { onNavigate(AppRoutes.ADMISSIONS) }
        QuickModuleCard("Student Promotions & Transfers", "Promote Hikmah levels or transfer branches", Icons.Default.TrendingUp, "set_promotions") { onNavigate(AppRoutes.STUDENT_PROMOTION) }
        QuickModuleCard("Teacher & Staff Directory", "Teachers, staff & departmental responsibilities", Icons.Default.Badge, "set_teachers") { onNavigate(AppRoutes.TEACHER_MANAGEMENT) }
        QuickModuleCard("Staff Management", "Departments, roles & admin roster", Icons.Default.Work, "set_staff") { onNavigate(AppRoutes.STAFF_MANAGEMENT) }
        QuickModuleCard("Classes & Subjects", "Manage classes, capacities & Islamic subjects", Icons.Default.Class, "set_classes") { onNavigate(AppRoutes.CLASSES) }
        QuickModuleCard("Subject Management", "Qur'an, Tajweed, Fiqh, Arabic & Hadith subjects", Icons.Default.Book, "set_subjects") { onNavigate(AppRoutes.SUBJECTS) }
        QuickModuleCard("Teacher Assignment", "Assign teachers to classes & Hikmah levels", Icons.Default.AssignmentInd, "set_teacher_assign") { onNavigate(AppRoutes.TEACHER_ASSIGNMENT) }
        QuickModuleCard("Seven Official Hikmah Levels", "Rawdah (3) & Darul Hikam (4): Atfalul Hikmah through Darul Hikam", Icons.Default.MenuBook, "set_quran_levels") { onNavigate(AppRoutes.QURAN_LEVELS) }
        QuickModuleCard("Muraja'ah & Khatmul Qur'an", "Revision logs & official Khatmul completion", Icons.Default.WorkspacePremium, "set_khatmul") { onNavigate(AppRoutes.KHATMUL_QURAN) }
        QuickModuleCard("Examinations, Grading & Report Cards", "Exams, grading scale, results & report cards", Icons.Default.Quiz, "set_exams") { onNavigate(AppRoutes.EXAMS) }
        QuickModuleCard("Official Certificates", "Downloadable & printable school certificates", Icons.Default.Verified, "set_certs") { onNavigate(AppRoutes.CERTIFICATES) }
        QuickModuleCard("Parent & Student Portals", "Dedicated Parent & Student progress views", Icons.Default.FamilyRestroom, "set_parent_portal") { onNavigate(AppRoutes.PARENT_PORTAL) }

        SectionHeader(strings.sectionFinanceModules)
        QuickModuleCard("Fees Arrears & Balances", "Track unpaid fees & overdue balances", Icons.Default.MoneyOff, "set_arrears") { onNavigate(AppRoutes.FEES_ARREARS) }
        QuickModuleCard("Payment Receipts & Corrections", "Official receipts & Owner-controlled adjustments", Icons.Default.ReceiptLong, "set_receipts") { onNavigate(AppRoutes.PAYMENT_RECEIPTS) }
        QuickModuleCard("Attendance & Executive Analytics", "Attendance trends & printable school reports", Icons.Default.BarChart, "set_analytics") { onNavigate(AppRoutes.REPORTS_ANALYTICS) }

        SectionHeader(strings.sectionCampusModules)
        QuickModuleCard("School Information", "About DARUL HIKAM01, mission, vision & emblem", Icons.Default.Info, "set_school_info") { onNavigate(AppRoutes.SCHOOL_INFO) }
        QuickModuleCard("School Gallery", "Campus & Walima graduation photos", Icons.Default.PhotoLibrary, "set_gallery") { onNavigate(AppRoutes.GALLERY) }
        QuickModuleCard("Islamic Calendar & Events", "Ramadan, Eid al-Fitr, Eid al-Adha & resumption", Icons.Default.Event, "set_calendar") { onNavigate(AppRoutes.CALENDAR) }
        QuickModuleCard("Contact & Support", "Address, WhatsApp, phone, email & inquiry form", Icons.Default.ContactPhone, "set_contact") { onNavigate(AppRoutes.CONTACT) }
        QuickModuleCard("Complete Directory (All Modules)", "Browse every module in one list", Icons.Default.Apps, "set_all_modules") { onNavigate(AppRoutes.ALL_MODULES) }
    }
}
