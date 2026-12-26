package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.SchoolViewModel
import com.example.ui.ai.GeminiAssistantViewModel
import com.example.ui.ai.GeminiRequestState
import com.example.ui.auth.signOutGoogleAndFirebase
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.IslamicHeroHeader
import com.example.ui.components.NoCopyPastePasswordField
import com.example.ui.components.SchoolLogoEmblem
import com.example.ui.components.StatusPill
import com.example.ui.components.UserDeviceOptionTabsCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorBar
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.sound.DhVoiceCatalog
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Strict Owner-Registered School ID Login Gate.
 * - Zero example IDs shown on screen (Item #12).
 * - Interactive 10-voice TTS field hints + voice picker (Item #13).
 * - Login-Only DH ASSISTANT helper (Item #14).
 * - Owner 2nd-device 2-digit matching code challenge dialog (Item #6).
 * - Owner emergency lost-device password recovery dialog (Item #9).
 * - Pure single-language copy (Item #15).
 */
@Composable
fun PortalLoginGateScreen(
    viewModel: SchoolViewModel,
    snackbarHostState: SnackbarHostState,
    onRequestExit: () -> Unit = {}
) {
    BackHandler {
        onRequestExit()
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current

    val users by viewModel.users.collectAsStateWithLifecycle()
    val selectedVoiceIndex by viewModel.selectedVoiceIndex.collectAsStateWithLifecycle()
    val lastKnownMemberName by viewModel.lastKnownMemberName.collectAsStateWithLifecycle()
    val activeChallenge by viewModel.activeLoginChallenge.collectAsStateWithLifecycle()
    val appReleaseNotice by viewModel.appReleaseNotice.collectAsStateWithLifecycle()
    val isPreUpdateSyncing by viewModel.isPreUpdateSyncing.collectAsStateWithLifecycle()
    val preUpdateSyncLabel by viewModel.preUpdateSyncLabel.collectAsStateWithLifecycle()
    val preUpdateSyncVersion by viewModel.preUpdateSyncVersion.collectAsStateWithLifecycle()
    val removalBlockMessage by viewModel.removalBlockMessage.collectAsStateWithLifecycle()
    val firebaseUser = Firebase.auth.currentUser
    val googleEmail = (firebaseUser?.email ?: "").trim()

    val isOwnerGoogle = googleEmail.equals(SchoolRepository.OWNER_EMAIL, ignoreCase = true)
    val isOwnerClaimPending = remember(users, isOwnerGoogle) {
        val owner = users.firstOrNull { it.email.equals(SchoolRepository.OWNER_EMAIL, ignoreCase = true) }
        isOwnerGoogle && owner?.passwordHash == SchoolRepository.OWNER_CLAIM_PENDING
    }

    var loginSchoolId by remember { mutableStateOf("") }
    var loginSchoolIdVisible by remember { mutableStateOf(false) }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    var showVoicePicker by remember { mutableStateOf(false) }
    var showLoginAssistant by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showDeviceOptions by remember { mutableStateOf(false) }
    var deviceOptionInitialTab by remember { mutableIntStateOf(0) }

    val loginAssistantVm = remember { GeminiAssistantViewModel(loginOnlyMode = true) }

    val warningHeader = when (currentLanguage) {
        AppLanguage.HAUSA -> "GARGAƊIN TSARO KAFIN SHIGA"
        AppLanguage.ARABIC -> "تحذير أمني قبل تسجيل الدخول"
        AppLanguage.ENGLISH -> "SECURITY WARNING BEFORE SIGN IN"
    }

    val returningGreeting = remember(lastKnownMemberName, currentLanguage) {
        if (lastKnownMemberName.isBlank()) {
            null
        } else {
            when (currentLanguage) {
                AppLanguage.HAUSA -> "Barka da dawowa, $lastKnownMemberName. Shigar da lambar shigarka da kalmar sirri."
                AppLanguage.ARABIC -> "مرحباً بعودتك، $lastKnownMemberName. أدخل رقمك التعريفي وكلمة المرور."
                AppLanguage.ENGLISH -> "Welcome back, $lastKnownMemberName. Enter your issued School ID and Password."
            }
        }
    }

    LaunchedEffect(lastKnownMemberName, currentLanguage) {
        val spokenText = returningGreeting ?: strings.loginPolicyBanner
        viewModel.speakGuidedText(spokenText, forceSpeak = true)
    }

    var idHintSpoken by remember(currentLanguage) { mutableStateOf(false) }
    var passwordHintSpoken by remember(currentLanguage) { mutableStateOf(false) }

    val listenButtonLabel = when (currentLanguage) {
        AppLanguage.HAUSA -> "Saurara"
        AppLanguage.ARABIC -> "استمع"
        AppLanguage.ENGLISH -> "Listen"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Instant Tri-Lingual Language Picker + Voice Guide Button
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    LanguageSelectorBar(
                        selected = currentLanguage,
                        onSelect = { viewModel.setAppLanguage(it) }
                    )
                }
                FilledTonalIconButton(
                    onClick = { showVoicePicker = true },
                    modifier = Modifier.size(48.dp).testTag("login_voice_picker_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = EmeraldSoft,
                        contentColor = EmeraldDeep
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = strings.voicePickerTitle
                    )
                }
            }

            Text(
                text = strings.bismillah,
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldDeep,
                fontWeight = FontWeight.Bold
            )

            SchoolLogoEmblem(size = 82.dp, transparent = true)

            IslamicHeroHeader(
                title = strings.portalTitle,
                subtitle = strings.portalSubtitle,
                badgeText = strings.portalBadge
            )

            AppUpdateBanner(
                notice = appReleaseNotice,
                isSyncing = isPreUpdateSyncing,
                syncedVersion = preUpdateSyncVersion,
                syncLabel = preUpdateSyncLabel,
                language = currentLanguage,
                onSyncNow = { viewModel.syncAllUpdatesBeforeAppUpdate() },
                modifier = Modifier.widthIn(max = 560.dp)
            )

            if (removalBlockMessage.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("login_removed_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = DangerRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, DangerRed)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = removalBlockMessage,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { viewModel.clearRemovalBlockMessage() },
                            modifier = Modifier.testTag("dismiss_removed_banner_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = DangerRed)
                        }
                    }
                }
            }

            if (returningGreeting != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldMedium.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = returningGreeting,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isOwnerClaimPending) {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldLight),
                    border = BorderStroke(1.5.dp, GoldAccent)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.HAUSA -> "Kunna Asusun Mai Makaranta na Farko"
                                AppLanguage.ARABIC -> "التفعيل الأول لحساب المالك الوحيد"
                                AppLanguage.ENGLISH -> "First-Time Single Owner Activation"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.HAUSA -> "An tabbatar da imel din Mai Makaranta. Shigar da lambar shigarka da sabuwar kalmar sirri (haruffa 8 ko fiye)."
                                AppLanguage.ARABIC -> "تم التحقق من بريد المالك. أدخل معرف المالك وكلمة المرور الجديدة (٨ أحرف على الأقل)."
                                AppLanguage.ENGLISH -> "Verified as the School Owner account. Enter your Owner ID and password (8+ characters) below to activate access."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
            }

            // Strong Pre-Login Security & Fraud-Tracking Warning (ZERO Example IDs)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("pre_login_security_warning"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
                border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.GppMaybe,
                        contentDescription = warningHeader,
                        tint = DangerRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = warningHeader,
                            style = MaterialTheme.typography.labelLarge,
                            color = DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.loginPolicyBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                        TextButton(
                            onClick = {
                                val text = "${returningGreeting ?: warningHeader}. ${strings.loginPolicyBanner}. ${strings.idFieldVoiceHint}"
                                viewModel.speakGuidedText(text, forceSpeak = true)
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("login_speak_warning_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = listenButtonLabel, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(listenButtonLabel, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.signInWithIdTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(strings.idOnlyPill, EmeraldSoft, EmeraldDeep)
                    }

                    if (!inlineError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_login_inline_error"),
                            shape = RoundedCornerShape(10.dp),
                            color = DangerRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = inlineError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerRed
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = loginSchoolId,
                        onValueChange = { loginSchoolId = it; inlineError = null },
                        label = { Text(strings.schoolIdLabel) },
                        placeholder = { Text(strings.schoolIdPlaceholder) },
                        leadingIcon = { Icon(Icons.Default.Badge, null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { loginSchoolIdVisible = !loginSchoolIdVisible },
                                modifier = Modifier.testTag("portal_login_toggle_id_visibility")
                            ) {
                                Icon(
                                    imageVector = if (loginSchoolIdVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = strings.schoolIdLabel
                                )
                            }
                        },
                        visualTransformation = if (loginSchoolIdVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focus ->
                                if (focus.isFocused && !idHintSpoken) {
                                    idHintSpoken = true
                                    val spoken = if (lastKnownMemberName.isNotBlank()) {
                                        "$lastKnownMemberName, ${strings.idFieldVoiceHint}"
                                    } else {
                                        strings.idFieldVoiceHint
                                    }
                                    viewModel.speakGuidedText(spoken, forceSpeak = true)
                                }
                            }
                            .testTag("portal_login_id_no"),
                        singleLine = true
                    )

                    NoCopyPastePasswordField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it; inlineError = null },
                        label = strings.passwordLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focus ->
                                if (focus.isFocused && !passwordHintSpoken) {
                                    passwordHintSpoken = true
                                    viewModel.speakGuidedText(strings.passwordFieldVoiceHint, forceSpeak = true)
                                }
                            },
                        testTagName = "portal_login_password"
                    )

                    Button(
                        onClick = {
                            if (isSubmitting) return@Button
                            val cleanId = loginSchoolId.trim()
                            if (cleanId.isBlank() && loginPassword.isBlank()) {
                                val msg = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Dole ne a shigar da lambar shiga (School ID) da kalmar sirri (Password)."
                                    AppLanguage.ARABIC -> "يجب إدخال الرقم التعريفي وكلمة المرور معاً."
                                    AppLanguage.ENGLISH -> "Both School ID and Password are required."
                                }
                                inlineError = msg
                                viewModel.speakGuidedText(msg, forceSpeak = true)
                            } else if (cleanId.isBlank()) {
                                val msg = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Shigar da lambar shigarka (School ID)."
                                    AppLanguage.ARABIC -> "يرجى إدخال الرقم التعريفي للمدرسة."
                                    AppLanguage.ENGLISH -> "Please enter your School ID."
                                }
                                inlineError = msg
                                viewModel.speakGuidedText(msg, forceSpeak = true)
                            } else if (loginPassword.isBlank()) {
                                val msg = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Shigar da kalmar sirrinka (Password)."
                                    AppLanguage.ARABIC -> "يرجى إدخال كلمة المرور."
                                    AppLanguage.ENGLISH -> "Please enter your Password."
                                }
                                inlineError = msg
                                viewModel.speakGuidedText(msg, forceSpeak = true)
                            } else {
                                isSubmitting = true
                                inlineError = null
                                viewModel.signIn(
                                    schoolIdOrOwnerIdentifier = cleanId,
                                    password = loginPassword,
                                    verifiedGoogleEmail = googleEmail,
                                    onSuccess = {
                                        isSubmitting = false
                                        loginSchoolId = ""
                                        loginPassword = ""
                                    },
                                    onError = { errMsg ->
                                        isSubmitting = false
                                        inlineError = errMsg
                                        val lower = errMsg.lowercase()
                                        if (lower.contains("device") || lower.contains("waya") || lower.contains("na'ura")) {
                                            showDeviceOptions = true
                                        }
                                    },
                                    onChallenge = {
                                        isSubmitting = false
                                    }
                                )
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("portal_login_submit"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = PureWhite
                            )
                        } else {
                            Icon(Icons.Default.Login, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (isOwnerClaimPending) strings.activateOwnerBtn else strings.signInBtn)
                    }

                    // Active Voice Guide & Login-Only DH ASSISTANT (Full-width so it never truncates)
                    OutlinedButton(
                        onClick = { showLoginAssistant = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("login_dh_assistant_btn"),
                        border = BorderStroke(1.dp, EmeraldDeep)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldDeep)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.dhAssistantLoginHelpBtn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = EmeraldDeep
                        )
                    }

                    // User-selectable 3-tab device options: 1. Change device (6-digit OTP), 2. Lose device, 3. Multiple device
                    OutlinedButton(
                        onClick = {
                            deviceOptionInitialTab = 0
                            showDeviceOptions = !showDeviceOptions
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("login_device_options_toggle_btn"),
                        border = BorderStroke(1.dp, GoldDark)
                    ) {
                        Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp), tint = GoldDark)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.HAUSA -> "Canja Waya (OTP 6) / Ta Ɓace / Da Yawa"
                                AppLanguage.ARABIC -> "تغيير الجهاز (OTP) / مفقود / متعددة"
                                AppLanguage.ENGLISH -> "Change Device (6-Digit OTP) / Lose / Multiple"
                            },
                            color = GoldDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showDeviceOptions) {
                        UserDeviceOptionTabsCard(
                            viewModel = viewModel,
                            language = currentLanguage,
                            prefilledSchoolId = loginSchoolId,
                            prefilledPassword = loginPassword,
                            initialTab = deviceOptionInitialTab,
                            onReadyToSignIn = { id ->
                                if (id.isNotBlank()) loginSchoolId = id
                                showDeviceOptions = false
                                inlineError = null
                            }
                        )
                    }

                    // STRICTLY OWNER-ONLY: Device 1 -> Device 2 Transfer & Emergency Recovery (hidden for all non-Owners).
                    if (isOwnerGoogle) {
                        OutlinedButton(
                            onClick = { showTransferDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("login_device_transfer_btn"),
                            border = BorderStroke(1.dp, GoldDark)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhonelinkSetup,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Transfer Device 1 → Device 2 (Owner kaɗai)"
                                    AppLanguage.ARABIC -> "نقل الجهاز ١ ← ٢ (للمالك فقط)"
                                    AppLanguage.ENGLISH -> "Transfer Device 1 → Device 2 (Owner only)"
                                },
                                color = GoldDark,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(
                            onClick = { showRecoveryDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("login_forgot_owner_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.forgotPasswordOwnerBtn,
                                color = GoldDark,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.HAUSA -> "Idan ka manta lambar shiga, kalmar sirri, ko wayarka ta ɓata: tuntuɓi Mai Makaranta (Owner) kaɗai."
                                AppLanguage.ARABIC -> "إذا نسيت المعرف أو كلمة المرور أو فقدت جهازك: تواصل مع مالك المدرسة فقط."
                                AppLanguage.ENGLISH -> "Forgot your ID, password, or lost your phone? Contact the School Owner only."
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_non_owner_contact_note"),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldLight.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.needHelpTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${SchoolRepository.OWNER_PHONE} • ${SchoolRepository.OWNER_EMAIL}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                            Text(
                                text = DhVoiceCatalog.byIndex(selectedVoiceIndex).localizedName(currentLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }

                    HorizontalDivider(color = BorderWarm)

                    OutlinedButton(
                        onClick = {
                            signOutGoogleAndFirebase(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeFirebaseSignOut = { viewModel.prepareSignOut() }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("portal_switch_google_account"),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = InkMuted)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (googleEmail.isNotBlank()) "${strings.switchGoogleBtn} ($googleEmail)" else strings.switchGoogleBtn,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showVoicePicker) {
        VoiceProfilePickerDialog(
            selectedIndex = selectedVoiceIndex,
            onSelect = { idx -> viewModel.setSelectedVoiceIndex(idx, preview = true) },
            onDismiss = { showVoicePicker = false }
        )
    }

    if (showLoginAssistant) {
        LoginOnlyDhAssistantDialog(
            assistantViewModel = loginAssistantVm,
            onDismiss = { showLoginAssistant = false }
        )
    }

    if (isOwnerGoogle && showTransferDialog) {
        var transferIdInput by remember { mutableStateOf(loginSchoolId) }
        var transferIdVisible by remember { mutableStateOf(false) }
        var transferPassword by remember { mutableStateOf(loginPassword) }
        var transferCode by remember { mutableStateOf("") }
        var transferError by remember { mutableStateOf<String?>(null) }
        var isTransferring by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isTransferring) showTransferDialog = false },
            title = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.HAUSA -> "Transfer: Device 1 → Device 2"
                        AppLanguage.ARABIC -> "نقل الجهاز: ١ ← ٢"
                        AppLanguage.ENGLISH -> "Transfer Device 1 → Device 2"
                    },
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.HAUSA -> "Na Mai Makaranta (Owner) kaɗai: Buɗe Device 1 → Database Backup & Audit → Ƙirƙiri Transfer Code (lambobi 6), sannan ka shigar da ID, Password da wannan lambar a nan. Device 1 zai fita ta atomatik."
                            AppLanguage.ARABIC -> "للمالك فقط: افتح الجهاز ١ ← النسخ الاحتياطي والتدقيق ← إنشاء رمز النقل (٦ أرقام)، ثم أدخل المعرف وكلمة المرور والرمز هنا. سيتم تسجيل خروج الجهاز ١ تلقائياً."
                            AppLanguage.ENGLISH -> "Owner only: Open Device 1 → Database Backup & Audit → Generate 6-Digit Transfer Code, then enter your Owner ID, Password, and that code below. Device 1 will be signed out automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    if (!transferError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().testTag("device_transfer_inline_error"),
                            shape = RoundedCornerShape(10.dp),
                            color = DangerRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = transferError.orEmpty(),
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerRed
                            )
                        }
                    }
                    OutlinedTextField(
                        value = transferIdInput,
                        onValueChange = { transferIdInput = it; transferError = null },
                        label = { Text(strings.schoolIdLabel) },
                        leadingIcon = { Icon(Icons.Default.Badge, null) },
                        trailingIcon = {
                            IconButton(onClick = { transferIdVisible = !transferIdVisible }) {
                                Icon(
                                    imageVector = if (transferIdVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = strings.schoolIdLabel
                                )
                            }
                        },
                        visualTransformation = if (transferIdVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("device_transfer_owner_id_input")
                    )
                    NoCopyPastePasswordField(
                        value = transferPassword,
                        onValueChange = { transferPassword = it; transferError = null },
                        label = strings.passwordLabel,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "device_transfer_password_input"
                    )
                    OutlinedTextField(
                        value = transferCode,
                        onValueChange = { raw ->
                            transferCode = raw.filter { it.isDigit() }.take(6)
                            transferError = null
                        },
                        label = {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Transfer Code daga Device 1 (lambobi 6)"
                                    AppLanguage.ARABIC -> "رمز النقل من الجهاز ١ (٦ أرقام)"
                                    AppLanguage.ENGLISH -> "6-digit transfer code from Device 1"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Key, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, autoCorrectEnabled = false),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("device_transfer_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isTransferring) return@Button
                        isTransferring = true
                        transferError = null
                        viewModel.transferOwnerFromDevice1ToDevice2(
                            ownerIdInput = transferIdInput.trim(),
                            password = transferPassword,
                            transferCode = transferCode,
                            verifiedGoogleEmail = googleEmail,
                            onSuccess = {
                                isTransferring = false
                                showTransferDialog = false
                            },
                            onError = { errMsg ->
                                isTransferring = false
                                transferError = errMsg
                            }
                        )
                    },
                    enabled = transferIdInput.isNotBlank() && transferPassword.isNotBlank() && transferCode.length == 6 && !isTransferring,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("device_transfer_submit_btn")
                ) {
                    if (isTransferring) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                    } else {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.HAUSA -> "Canja zuwa Device 2"
                                AppLanguage.ARABIC -> "نقل إلى الجهاز ٢"
                                AppLanguage.ENGLISH -> "Transfer Now"
                            }
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTransferDialog = false },
                    enabled = !isTransferring
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (isOwnerGoogle && showRecoveryDialog) {
        var recoveryInput by remember { mutableStateOf("") }
        var recoveryError by remember { mutableStateOf<String?>(null) }
        var isRecovering by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isRecovering) showRecoveryDialog = false },
            title = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.HAUSA -> "Dawo da Na'urar Mai Makaranta"
                        AppLanguage.ARABIC -> "استعادة جهاز المالك الأساسي"
                        AppLanguage.ENGLISH -> "Owner Emergency Recovery"
                    },
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.HAUSA -> "Na Mai Makaranta kaɗai: Idan wayarka ta farko ta ɓata ko ta lalace, shigar da lambar sirrin ceto don mayar da ita zuwa wannan wayar. ID da kalmar sirrin Owner ba su canzawa."
                            AppLanguage.ARABIC -> "للمالك فقط: إذا فقدت جهازك الأساسي، أدخل رمز الاسترداد السري لربط هذا الجهاز. تبقى بيانات دخول المالك الثابتة دون تغيير."
                            AppLanguage.ENGLISH -> "Owner only: If your primary device is lost or damaged, enter your emergency recovery phrase to bind this device as your single Owner device. Your fixed Owner ID and password remain unchanged."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    if (!recoveryError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = DangerRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = recoveryError.orEmpty(),
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerRed
                            )
                        }
                    }
                    NoCopyPastePasswordField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it; recoveryError = null },
                        label = when (currentLanguage) {
                            AppLanguage.HAUSA -> "Lambar sirrin ceto"
                            AppLanguage.ARABIC -> "رمز الاسترداد السري"
                            AppLanguage.ENGLISH -> "Recovery secret phrase"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "owner_recovery_secret_input"
                    )
                    OutlinedButton(
                        onClick = {
                            showRecoveryDialog = false
                            deviceOptionInitialTab = 0
                            showDeviceOptions = true
                        },
                        border = BorderStroke(1.dp, GoldDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("recovery_open_change_device_btn")
                    ) {
                        Icon(Icons.Default.PhonelinkSetup, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use Change Device (6-Digit OTP) Instead", color = GoldDark)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isRecovering) return@Button
                        isRecovering = true
                        recoveryError = null
                        viewModel.recoverOwnerAccess(
                            recoveryInput = recoveryInput,
                            verifiedGoogleEmail = googleEmail,
                            onSuccess = {
                                isRecovering = false
                                showRecoveryDialog = false
                            },
                            onError = { errMsg ->
                                isRecovering = false
                                recoveryError = errMsg
                            }
                        )
                    },
                    enabled = recoveryInput.isNotBlank() && !isRecovering,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("owner_recovery_submit_btn")
                ) {
                    if (isRecovering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                    } else {
                        Text(strings.saveLabel)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRecoveryDialog = false },
                    enabled = !isRecovering
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    // 2nd-Device Owner 2-Digit Matching Code Challenge Dialog (Item #6)
    activeChallenge?.let { challenge ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissActiveChallenge() },
            title = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.HAUSA -> "Tabbatar da Sabuwar Na'ura"
                        AppLanguage.ARABIC -> "التحقق من الجهاز الجديد"
                        AppLanguage.ENGLISH -> "Verify New Owner Device"
                    },
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.HAUSA -> "An aika sanarwa zuwa na'urar Mai Makaranta ta farko. Zaɓi lambar da ta dace:"
                            AppLanguage.ARABIC -> "تم إرسال إشعار إلى جهاز المالك الأول. اختر الرمز المطابق:"
                            AppLanguage.ENGLISH -> "A security alert was sent to your primary Owner device. Confirm the matching 2-digit code:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldLight,
                        border = BorderStroke(1.5.dp, GoldAccent)
                    ) {
                        Text(
                            text = challenge.expectedCode,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.headlineMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        challenge.candidateCodesCsv.split(",").filter { it.isNotBlank() }.forEach { code ->
                            Button(
                                onClick = {
                                    viewModel.respondToOwnerDeviceChallenge(challenge, code) {
                                        viewModel.signIn(
                                            schoolIdOrOwnerIdentifier = loginSchoolId,
                                            password = loginPassword,
                                            verifiedGoogleEmail = googleEmail
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Text(code, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.dismissActiveChallenge() }) { Text(strings.cancelLabel) }
            }
        )
    }
}

@Composable
private fun LoginOnlyDhAssistantDialog(
    assistantViewModel: GeminiAssistantViewModel,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val uiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val isBusy = uiState.requestState is GeminiRequestState.Loading ||
        uiState.requestState is GeminiRequestState.Streaming

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = EmeraldDeep)
                Text(strings.menuGeminiAssistant, color = EmeraldDeep, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Wannan jagora ce ta shiga kaɗai. Tambayi yadda ake shiga da lambar shiga ko samun taimakon Mai Makaranta."
                        AppLanguage.ARABIC -> "هذا المساعد مخصص لتسجيل الدخول فقط. اسأل عن كيفية إدخال بياناتك أو التواصل مع المالك."
                        AppLanguage.ENGLISH -> "Login help only. Ask how to sign in with your issued credentials or contact the School Owner."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                uiState.messages.forEach { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (msg.isUser) EmeraldDeep else EmeraldSoft.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg.text,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.isUser) PureWhite else InkPrimary
                        )
                    }
                }

                if (uiState.requestState is GeminiRequestState.Loading || uiState.requestState is GeminiRequestState.Streaming) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = EmeraldDeep)
                }

                (uiState.requestState as? GeminiRequestState.Error)?.let { err ->
                    Text(
                        text = err.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                when (language) {
                                    AppLanguage.HAUSA -> "Tambaya game da shiga..."
                                    AppLanguage.ARABIC -> "سؤال حول تسجيل الدخول..."
                                    AppLanguage.ENGLISH -> "Ask about signing in..."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("login_assistant_input")
                    )
                    if (isBusy) {
                        FilledIconButton(
                            onClick = { assistantViewModel.stopGenerating() },
                            modifier = Modifier.size(48.dp).testTag("login_assistant_stop"),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                        }
                    } else {
                        FilledIconButton(
                            onClick = {
                                if (input.isNotBlank()) {
                                    val prompt = input
                                    input = ""
                                    assistantViewModel.sendMessage(
                                        rawPrompt = prompt,
                                        userName = "",
                                        userRoleLabel = "Guest",
                                        schoolIdNo = "",
                                        language = language
                                    )
                                }
                            },
                            enabled = input.isNotBlank(),
                            modifier = Modifier.size(48.dp).testTag("login_assistant_send"),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldDeep)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.dhAssistantLoginHelpBtn)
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

@Composable
fun PendingOwnerApprovalScreen(
    activeUser: UserAccountEntity,
    viewModel: SchoolViewModel,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val userRole = enumValues<UserRole>().firstOrNull { it.name == activeUser.role } ?: UserRole.STUDENT

    val pendingSubtitle = if (activeUser.isActive) {
        when (language) {
            AppLanguage.HAUSA -> "Ana jiran amincewar Mai Makaranta da lambar shigarka kafin ka shiga."
            AppLanguage.ARABIC -> "بانتظار موافقة المالك وإصدار بيانات الدخول الخاصة بك."
            AppLanguage.ENGLISH -> "Awaiting Owner approval and credential issuance before entering DH 01."
        }
    } else {
        when (language) {
            AppLanguage.HAUSA -> "Mai Makaranta ya dakatar da wannan asusun. Tuntuɓi ofishin makaranta."
            AppLanguage.ARABIC -> "تم تعليق هذا الحساب من قبل المالك. يرجى التواصل مع الإدارة."
            AppLanguage.ENGLISH -> "This account has been suspended by the School Owner. Contact the school office."
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SchoolLogoEmblem(size = 84.dp, transparent = true)

            IslamicHeroHeader(
                title = if (activeUser.isActive) strings.awaitingApprovalTitle else strings.accountSuspendedTitle,
                subtitle = pendingSubtitle,
                badgeText = if (activeUser.isActive) strings.awaitingApprovalTitle else strings.accountSuspendedTitle
            )

            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeUser.fullName, style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                        StatusPill(
                            text = if (activeUser.isActive) strings.awaitingApprovalTitle else strings.accountSuspendedTitle,
                            backgroundColor = GoldLight,
                            contentColor = DangerRed
                        )
                    }
                    Text(
                        text = "${strings.schoolIdLabel}: ${activeUser.schoolIdNo.ifBlank { strings.awaitingApprovalTitle }}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = strings.roleLabel(userRole),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                    HorizontalDivider(color = BorderWarm)
                    Text(
                        "${SchoolRepository.OWNER_EMAIL} • ${SchoolRepository.OWNER_PHONE}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldDeep
                    )

                    Button(
                        onClick = { viewModel.signOut() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pending_back_to_login"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.backToLoginBtn)
                    }

                    OutlinedButton(
                        onClick = {
                            signOutGoogleAndFirebase(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeFirebaseSignOut = { viewModel.prepareSignOut() }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pending_switch_google"),
                        border = BorderStroke(1.dp, DangerRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.switchGoogleBtn)
                    }
                }
            }
        }
    }
}
