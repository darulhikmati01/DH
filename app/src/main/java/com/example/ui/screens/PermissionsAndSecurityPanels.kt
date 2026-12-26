package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DailyWelcomeHelper
import com.example.data.model.OfficialSchoolHierarchy
import com.example.data.model.UserAccountEntity
import com.example.ui.SchoolViewModel
import com.example.ui.components.ConfirmPassword3xBlock
import com.example.ui.components.SchoolLogoEmblem
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.security.SecurityNotificationHelper
import com.example.ui.sound.DhVoiceCatalog
import com.example.ui.sound.VoiceGender
import com.example.ui.theme.*

/**
 * Full-screen white-background Welcome & Daily Seasonal Prophetic Du'a Sequence (Item #17).
 * Speaks the exact Arabic opening, personalized role/gender/name greeting, and daily Du'a
 * in the selected language using the chosen voice profile.
 */
@Composable
fun WelcomeAndSeasonalDuaOverlay(
    user: UserAccountEntity?,
    isRegistered: Boolean,
    viewModel: SchoolViewModel,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val hasLocation = remember(context) { SecurityNotificationHelper.hasCoarseLocationPermission(context) }
    val season = remember { DailyWelcomeHelper.currentSeasonForLagos() }
    val dua = remember(season) { DailyWelcomeHelper.seasonalDua(season) }
    val welcomeLine = remember(user, isRegistered, language) {
        DailyWelcomeHelper.personalizedWelcomeMessage(user, isRegistered, language)
    }
    val duaBadge = when (language) {
        AppLanguage.ARABIC -> dua.badgeAr
        AppLanguage.HAUSA -> dua.badgeHa
        AppLanguage.ENGLISH -> dua.badgeEn
    }
    val duaTranslation = when (language) {
        AppLanguage.ARABIC -> dua.translationAr
        AppLanguage.HAUSA -> dua.translationHa
        AppLanguage.ENGLISH -> dua.translationEn
    }
    val locationNotice = DailyWelcomeHelper.locationWeatherNotice(hasLocation, language)

    LaunchedEffect(user?.id, language) {
        viewModel.speakWelcomeSequence(
            arabicOpening = OfficialSchoolHierarchy.EXACT_WELCOME_ARABIC_OPENING,
            welcomeLine = welcomeLine,
            arabicDua = dua.arabicDua,
            duaTranslation = duaTranslation
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize().background(PureWhite),
        color = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
        ) {
            SchoolLogoEmblem(size = 86.dp, transparent = true)

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = OfficialSchoolHierarchy.EXACT_WELCOME_ARABIC_OPENING,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp),
                    color = EmeraldDeep,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.6f))

            Text(
                text = welcomeLine,
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldSoft.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusPill(text = duaBadge, backgroundColor = EmeraldDeep, contentColor = GoldLight)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = dua.arabicDua,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp),
                            color = EmeraldDeep,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (language != AppLanguage.ARABIC) {
                        Text(
                            text = duaTranslation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = locationNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.speakWelcomeSequence(
                            arabicOpening = OfficialSchoolHierarchy.EXACT_WELCOME_ARABIC_OPENING,
                            welcomeLine = welcomeLine,
                            arabicDua = dua.arabicDua,
                            duaTranslation = duaTranslation
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("welcome_replay_voice_btn"),
                    border = BorderStroke(1.dp, EmeraldDeep)
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Sake ji"
                            AppLanguage.ARABIC -> "إعادة"
                            AppLanguage.ENGLISH -> "Replay"
                        }
                    )
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("welcome_continue_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Ci gaba"
                            AppLanguage.ARABIC -> "متابعة"
                            AppLanguage.ENGLISH -> "Continue"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * 10-Voice Selector Dialog (5 Female + 5 Male) for Item #13.
 */
@Composable
fun VoiceProfilePickerDialog(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.voicePickerTitle, color = EmeraldDeep, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DhVoiceCatalog.profiles.forEach { profile ->
                    val isSelected = profile.index == selectedIndex
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("voice_option_${profile.index}")
                            .clickable { onSelect(profile.index) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) EmeraldSoft else PureWhite,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) EmeraldDeep else BorderWarm)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (profile.gender == VoiceGender.FEMALE) Icons.Default.RecordVoiceOver else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldDeep else InkMuted
                            )
                            Text(
                                text = profile.localizedName(language),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = InkPrimary
                            )
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldDeep)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeLabel, color = EmeraldDeep) }
        }
    )
}

private enum class PermissionCategoryStatus { RUNTIME, ZERO_PERM_INTENT, APP_INFO, POLICY_BLOCKED }

private data class AppPermissionRow(
    val number: Int,
    val titleEn: String,
    val titleHa: String,
    val titleAr: String,
    val status: PermissionCategoryStatus,
    val manifestPermission: String? = null,
    val noteEn: String
)

private val ALL_18_PERMISSION_CATEGORIES = listOf(
    AppPermissionRow(1, "Calendar", "Kalanda", "التقويم", PermissionCategoryStatus.ZERO_PERM_INTENT, null, "Uses built-in school calendar & event intents"),
    AppPermissionRow(2, "Call logs", "Tarihin kira", "سجل المكالمات", PermissionCategoryStatus.POLICY_BLOCKED, null, "Blocked by Google Play & security policy (not requested)"),
    AppPermissionRow(3, "Camera", "Kyamara", "الكاميرا", PermissionCategoryStatus.RUNTIME, Manifest.permission.CAMERA, "Optional for profile & classroom submissions"),
    AppPermissionRow(4, "Contacts and accounts", "Lambobi da asusu", "جهات الاتصال والحسابات", PermissionCategoryStatus.ZERO_PERM_INTENT, null, "Managed via secure Google Sign-In picker"),
    AppPermissionRow(5, "Health, fitness and wellness", "Lafiya da motsa jiki", "الصحة واللياقة", PermissionCategoryStatus.APP_INFO, null, "Not collected by DH 01"),
    AppPermissionRow(6, "Location", "Wuri", "الموقع", PermissionCategoryStatus.RUNTIME, Manifest.permission.ACCESS_COARSE_LOCATION, "Optional for seasonal Du'a & login security audit"),
    AppPermissionRow(7, "Microphone", "Maki magana", "الميكروفون", PermissionCategoryStatus.RUNTIME, Manifest.permission.RECORD_AUDIO, "Optional for recitation audio clips"),
    AppPermissionRow(8, "Music and audio", "Sauti da murya", "الصوتيات", PermissionCategoryStatus.APP_INFO, null, "Controlled in DH 01 Voice Studio"),
    AppPermissionRow(9, "Nearby devices", "Na'urori na kusa", "الأجهزة القريبة", PermissionCategoryStatus.APP_INFO, null, "Not required by DH 01"),
    AppPermissionRow(10, "Notification", "Sanarwa", "الإشعارات", PermissionCategoryStatus.RUNTIME, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null, "Alerts for Owner device codes & security warnings"),
    AppPermissionRow(11, "Phone", "Wayar kira", "الهاتف", PermissionCategoryStatus.ZERO_PERM_INTENT, null, "Opens system dialer with zero permission"),
    AppPermissionRow(12, "Photos and videos", "Hotuna da bidiyo", "الصور والفيديو", PermissionCategoryStatus.ZERO_PERM_INTENT, null, "Uses zero-permission Android Photo Picker"),
    AppPermissionRow(13, "Physical activity", "Ayyukan jiki", "النشاط البدني", PermissionCategoryStatus.APP_INFO, null, "Not collected by DH 01"),
    AppPermissionRow(14, "SMS", "Saƙon SMS", "الرسائل النصية", PermissionCategoryStatus.POLICY_BLOCKED, null, "Blocked by Google Play policy (uses system SMS app fallback)"),
    AppPermissionRow(15, "Messages", "Saƙonnin manhaja", "الرسائل الداخلية", PermissionCategoryStatus.APP_INFO, null, "Handled securely inside DH 01 messaging"),
    AppPermissionRow(16, "Car information", "Bayanan mota", "معلومات المركبة", PermissionCategoryStatus.APP_INFO, null, "Not collected by DH 01"),
    AppPermissionRow(17, "Files", "Fayiloli", "الملفات", PermissionCategoryStatus.ZERO_PERM_INTENT, null, "Uses zero-permission Storage Access Framework"),
    AppPermissionRow(18, "Weather", "Yanayin sama", "الطقس", PermissionCategoryStatus.APP_INFO, null, "Uses regional season or Location permission when granted")
)

/**
 * Play-compliant 18-category App Permissions Control Panel (Item #7).
 */
@Composable
fun PermissionsControlPanelCard() {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    var permissionFeedback by remember { mutableStateOf<String?>(null) }

    val runtimeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTick++
        permissionFeedback = if (granted) {
            when (language) {
                AppLanguage.HAUSA -> "An ba da izinin lafiya ✓"
                AppLanguage.ARABIC -> "تم منح الصلاحية بنجاح ✓"
                AppLanguage.ENGLISH -> "Permission granted ✓"
            }
        } else {
            when (language) {
                AppLanguage.HAUSA -> "Ba a bayar da izini ba. Idan bai nuna tambaya ba, danna 'Buɗe Saitin Wayar' don kunnawa."
                AppLanguage.ARABIC -> "لم يتم منح الصلاحية. يمكنك تفعيلها من إعدادات التطبيق بالأسفل."
                AppLanguage.ENGLISH -> "Permission denied. If no prompt appears, open App Settings below to enable it."
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("permissions_18_panel_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderWarm)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = EmeraldDeep)
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Sarrafa Izinin Manhaja (18)"
                        AppLanguage.ARABIC -> "إدارة صلاحيات التطبيق (١٨)"
                        AppLanguage.ENGLISH -> "App Permissions Control Panel (18)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = when (language) {
                    AppLanguage.HAUSA -> "Ana buƙatar izini masu tsaro kaɗai. An toshe Call Logs da SMS saboda dokar tsaro ta Google Play."
                    AppLanguage.ARABIC -> "تُطلب الصلاحيات الآمنة والضرورية فقط. سجلات المكالمات والرسائل النصية محظورة وفق سياسة الأمان."
                    AppLanguage.ENGLISH -> "Only safe runtime permissions are requested. Call Logs and SMS are disabled per Google Play security policy."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            permissionFeedback?.let { feedback ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldLight.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Text(
                        text = feedback,
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep
                    )
                }
            }

            ALL_18_PERMISSION_CATEGORIES.forEach { item ->
                val isNotificationRow = item.number == 10
                val isChannelMuted = remember(isNotificationRow, permissionRefreshTick) {
                    isNotificationRow && com.example.ui.security.SecurityNotificationHelper.isChannelBlocked(context)
                }
                val isGranted = remember(item.manifestPermission, isNotificationRow, permissionRefreshTick) {
                    if (isNotificationRow) {
                        com.example.ui.security.SecurityNotificationHelper.hasNotificationPermission(context) &&
                            !com.example.ui.security.SecurityNotificationHelper.isChannelBlocked(context)
                    } else {
                        val perm = item.manifestPermission
                        if (perm == null) false
                        else ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                    }
                }
                val title = when (language) {
                    AppLanguage.ARABIC -> item.titleAr
                    AppLanguage.HAUSA -> item.titleHa
                    AppLanguage.ENGLISH -> item.titleEn
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.status == PermissionCategoryStatus.POLICY_BLOCKED) DangerRed.copy(alpha = 0.06f) else EmeraldSoft.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.number}. $title", style = MaterialTheme.typography.labelLarge, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isNotificationRow && isChannelMuted) "Security notification channel is muted in system settings" else item.noteEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNotificationRow && isChannelMuted) DangerRed else InkMuted
                            )
                        }
                        when (item.status) {
                            PermissionCategoryStatus.RUNTIME -> {
                                if (isGranted) {
                                    StatusPill("Allowed", EmeraldSoft, EmeraldDeep)
                                } else if (item.manifestPermission != null && !isChannelMuted) {
                                    TextButton(
                                        onClick = { runtimeLauncher.launch(item.manifestPermission) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Allow", color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                            }
                                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                }
                                            } else {
                                                fallback
                                            }
                                            runCatching { context.startActivity(intent) }.onFailure {
                                                runCatching { context.startActivity(fallback) }
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Fix", color = DangerRed, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            PermissionCategoryStatus.ZERO_PERM_INTENT -> {
                                StatusPill("System Picker", GoldLight, GoldDark)
                            }
                            PermissionCategoryStatus.POLICY_BLOCKED -> {
                                StatusPill("Policy Blocked", DangerRed.copy(alpha = 0.14f), DangerRed)
                            }
                            PermissionCategoryStatus.APP_INFO -> {
                                StatusPill("Managed", EmeraldSoft, InkMuted)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val sent = com.example.ui.security.SecurityNotificationHelper.postTestNotification(context, language)
                    permissionRefreshTick++
                    permissionFeedback = if (sent) {
                        when (language) {
                            AppLanguage.HAUSA -> "An tura gwajin sanarwa ✓ — duba saman wayarka."
                            AppLanguage.ARABIC -> "تم إرسال إشعار الاختبار ✓"
                            AppLanguage.ENGLISH -> "Test notification sent ✓ — check your notification shade."
                        }
                    } else {
                        when (language) {
                            AppLanguage.HAUSA -> "Sanarwa a rufe take! Danna 'Allow' ko 'Buɗe Saitin Wayar' don kunnawa."
                            AppLanguage.ARABIC -> "الإشعارات معطلة. قم بتفعيلها من إعدادات التطبيق."
                            AppLanguage.ENGLISH -> "Notifications are blocked. Tap Allow or Open App Settings to enable them."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("permissions_test_notification_btn"),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp), tint = GoldDark)
                Spacer(Modifier.width(8.dp))
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Gwada Sanarwa da Sauti"
                        AppLanguage.ARABIC -> "اختبار الإشعار والصوت"
                        AppLanguage.ENGLISH -> "Send Test Notification"
                    },
                    color = EmeraldDeep
                )
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                border = BorderStroke(1.dp, EmeraldDeep)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Buɗe saitunan izinin waya"
                        AppLanguage.ARABIC -> "فتح إعدادات أذونات النظام"
                        AppLanguage.ENGLISH -> "Open Android App Permission Settings"
                    }
                )
            }
        }
    }
}

/**
 * Owner-only security card inside Settings: Change Owner Password (Item #9),
 * View Intrusion / False-Login Logs (Item #10), View Private Email Sign-In Captures (Item #11),
 * and Approve Pending 2-Digit Device Challenges (Item #6).
 */
@Composable
fun OwnerSecurityControlsCard(viewModel: SchoolViewModel) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    if (activeUser?.isSingleOwnerAccount() != true) return

    val language = LocalAppLanguage.current
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val emailCaptures by viewModel.emailSignInCaptures.collectAsStateWithLifecycle()
    val pendingChallenge by viewModel.latestPendingChallenge.collectAsStateWithLifecycle()

    var newOwnerPassword by remember { mutableStateOf("") }
    var ownerPassConfirm1 by remember { mutableStateOf("") }
    var ownerPassConfirm2 by remember { mutableStateOf("") }
    var ownerPassConfirm3 by remember { mutableStateOf("") }
    val ownerPassMatch = newOwnerPassword.length >= 8 &&
        ownerPassConfirm1 == newOwnerPassword &&
        ownerPassConfirm2 == newOwnerPassword &&
        ownerPassConfirm3 == newOwnerPassword
    var showAuditDialog by remember { mutableStateOf(false) }
    var showEmailCaptureDialog by remember { mutableStateOf(false) }

    val intrusionLogs = remember(auditLogs) {
        auditLogs.filter { it.category == "SECURITY_ALERT" }
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("owner_security_controls_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.5.dp, GoldAccent)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = EmeraldDeep)
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Tsaro da Sirrin Mai Makaranta"
                        AppLanguage.ARABIC -> "أمان وخصوصية المالك"
                        AppLanguage.ENGLISH -> "Owner Security & Privacy Controls"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            // Pending 2-digit matching code approval prompt on trusted device
            pendingChallenge?.let { challenge ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldLight.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, GoldDark)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Device approval requested: ${challenge.requestingDeviceName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select the matching 2-digit code shown on the new device (${challenge.expectedCode}):",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            challenge.candidateCodesCsv.split(",").filter { it.isNotBlank() }.forEach { code ->
                                Button(
                                    onClick = { viewModel.respondToOwnerDeviceChallenge(challenge, code) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) { Text(code, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            // Change Owner Password (copy/paste blocked + 3× confirmation)
            ConfirmPassword3xBlock(
                password = newOwnerPassword,
                onPasswordChange = { newOwnerPassword = it },
                confirm1 = ownerPassConfirm1,
                onConfirm1Change = { ownerPassConfirm1 = it },
                confirm2 = ownerPassConfirm2,
                onConfirm2Change = { ownerPassConfirm2 = it },
                confirm3 = ownerPassConfirm3,
                onConfirm3Change = { ownerPassConfirm3 = it },
                minLength = 8,
                testTagPrefix = "owner_new_password"
            )
            Button(
                onClick = {
                    viewModel.changeOwnerPassword(newOwnerPassword) {
                        newOwnerPassword = ""
                        ownerPassConfirm1 = ""
                        ownerPassConfirm2 = ""
                        ownerPassConfirm3 = ""
                    }
                },
                enabled = ownerPassMatch,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_change_password_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
            ) {
                Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Canza kalmar sirri"
                        AppLanguage.ARABIC -> "تحديث كلمة المرور"
                        AppLanguage.ENGLISH -> "Update Owner password"
                    }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showAuditDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_intrusion_logs_btn"),
                    border = BorderStroke(1.dp, DangerRed)
                ) {
                    Text("Alerts (${intrusionLogs.size})", color = DangerRed)
                }
                OutlinedButton(
                    onClick = { showEmailCaptureDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_email_captures_btn"),
                    border = BorderStroke(1.dp, EmeraldDeep)
                ) {
                    Text("Emails (${emailCaptures.size})", color = EmeraldDeep)
                }
            }
        }
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text("Tracked Intrusion & Failed Logins (${intrusionLogs.size})", color = DangerRed) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (intrusionLogs.isEmpty()) {
                        Text("No unauthorized login attempts recorded.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        intrusionLogs.take(30).forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DangerRed.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.25f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${log.action} • ${log.targetRef}", style = MaterialTheme.typography.labelLarge, color = DangerRed, fontWeight = FontWeight.Bold)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("Close") } }
        )
    }

    if (showEmailCaptureDialog) {
        AlertDialog(
            onDismissRequest = { showEmailCaptureDialog = false },
            title = { Text("Private Email Sign-In Captures (${emailCaptures.size})", color = EmeraldDeep) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (emailCaptures.isEmpty()) {
                        Text("No email sign-in records captured yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        emailCaptures.take(30).forEach { cap ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSoft.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, BorderWarm)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(cap.email, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                    Text("Name: ${cap.displayName.ifBlank { "—" }} • ID: ${cap.linkedSchoolIdNo.ifBlank { "Unlinked" }}", style = MaterialTheme.typography.bodySmall)
                                    Text("Device: ${cap.deviceModel} (${cap.osVersion})", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    Text("Location: ${cap.locationLabel} • ${cap.capturedDateLabel}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEmailCaptureDialog = false }) { Text("Close") } }
        )
    }
}
