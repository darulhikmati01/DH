package com.example

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.VideocamOff
import java.util.function.Consumer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UserRole
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.configureAppCheck
import com.example.data.repository.SchoolRepository
import com.example.ui.SchoolViewModel
import com.example.ui.auth.authStateFlow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.unit.sp
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DailySchoolDrawer
import com.example.ui.components.DarulTopBar
import com.example.ui.components.ExitAppConfirmationDialog
import com.example.ui.components.LogoutConfirmationDialog
import com.example.ui.components.SchoolLogoEmblem
import com.example.ui.screens.WelcomeAndSeasonalDuaOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.AdmissionsManagementScreen
import com.example.ui.screens.AllModulesDirectoryScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.AttendanceReportScreen
import com.example.ui.screens.AuditBackupScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BranchManagementScreen
import com.example.ui.screens.CalendarEventsScreen
import com.example.ui.screens.CampusFeedScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.ClassManagementScreen
import com.example.ui.screens.ClassroomsHubScreen
import com.example.ui.screens.ContactSupportScreen
import com.example.ui.screens.DailyAttendanceScreen
import com.example.ui.screens.DocumentsAndMushafScreen
import com.example.ui.screens.ExamResultsScreen
import com.example.ui.screens.ExaminationsScreen
import com.example.ui.screens.FeesArrearsScreen
import com.example.ui.screens.LiveClassHubScreen
import com.example.ui.screens.OwnerCommandConsoleScreen
import com.example.ui.screens.FeesCollectScreen
import com.example.ui.screens.FeesDashboardScreen
import com.example.ui.screens.GeminiAssistantScreen
import com.example.ui.screens.GeneralSettingsScreen
import com.example.ui.screens.GoogleSignInGateScreen
import com.example.ui.screens.GradingScaleScreen
import com.example.ui.screens.HifzTrackerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InAppBrowserScreen
import com.example.ui.screens.KhatmulQuranScreen
import com.example.ui.screens.MessagingScreen
import com.example.ui.screens.MurajaahTrackerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ParentPortalScreen
import com.example.ui.screens.PaymentCorrectionsScreen
import com.example.ui.screens.PaymentReceiptsScreen
import com.example.ui.screens.PendingOwnerApprovalScreen
import com.example.ui.screens.PortalLoginGateScreen
import com.example.ui.screens.QuranHadithGuidanceScreen
import com.example.ui.screens.QuranLevelsScreen
import com.example.ui.screens.QuranReadingTrackerScreen
import com.example.ui.screens.ReportCardScreen
import com.example.ui.screens.ReportsAnalyticsScreen
import com.example.ui.screens.SchoolGalleryScreen
import com.example.ui.screens.SchoolInfoScreen
import com.example.ui.screens.StaffManagementScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.StudentPromotionScreen
import com.example.ui.screens.StudentRecordsScreen
import com.example.ui.screens.StudentRegistrationScreen
import com.example.ui.screens.StudentTransferScreen
import com.example.ui.screens.SubjectManagementScreen
import com.example.ui.screens.TeacherAssignmentScreen
import com.example.ui.screens.TeacherManagementScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.UserPermissionsScreen
import com.example.ui.sound.IslamicSoundManager
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DarulHikamTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val isScreenCaptureActive = mutableStateOf(false)
    private var displayManager: DisplayManager? = null
    private var recordingCallback: Consumer<Int>? = null

    private var allowPrivilegedScreenshots = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = evaluateCaptureDisplays()
        override fun onDisplayRemoved(displayId: Int) = evaluateCaptureDisplays()
        override fun onDisplayChanged(displayId: Int) = evaluateCaptureDisplays()
    }

    private fun enforceSecureWindowFlags() {
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    fun updateScreenshotPolicy(allowForPrivilegedRole: Boolean) {
        if (allowPrivilegedScreenshots == allowForPrivilegedRole) {
            if (!allowForPrivilegedRole) enforceSecureWindowFlags()
            return
        }
        allowPrivilegedScreenshots = allowForPrivilegedRole
        if (allowForPrivilegedRole) {
            // ONLY SUPER_ADMIN (Owner) and DIRECTOR are allowed screenshots when permitted by screenshotPolicy.
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            isScreenCaptureActive.value = false
        } else {
            // Strictly block screenshots & recording for ADMIN, teachers, students, guests, and pre-login screens.
            enforceSecureWindowFlags()
            evaluateCaptureDisplays()
        }
    }

    private fun evaluateCaptureDisplays() {
        if (allowPrivilegedScreenshots) {
            isScreenCaptureActive.value = false
            return
        }
        val dm = displayManager ?: return
        val suspiciousDisplay = dm.displays.any { d ->
            if (d.displayId == Display.DEFAULT_DISPLAY) return@any false
            val lower = (d.name ?: "").lowercase()
            val isMirrorName = listOf("scrcpy", "mirror", "record", "capture", "cast", "screencast", "virtual")
                .any { lower.contains(it) }
            val isPresentation = (d.flags and Display.FLAG_PRESENTATION) != 0
            isMirrorName || isPresentation
        }
        if (suspiciousDisplay) {
            isScreenCaptureActive.value = true
            IslamicSoundManager.getInstance(applicationContext).stopSpeaking()
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            isScreenCaptureActive.value = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Strict anti-screenshot lock enabled by default before login; cleared only for verified Owner.
        enforceSecureWindowFlags()
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            DarulHikamApp(isScreenRecording = isScreenCaptureActive.value)
        }
    }

    override fun onStart() {
        super.onStart()
        if (!allowPrivilegedScreenshots) {
            enforceSecureWindowFlags()
        }
        displayManager?.registerDisplayListener(displayListener, null)
        evaluateCaptureDisplays()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val cb = Consumer<Int> { state ->
                if (allowPrivilegedScreenshots) {
                    isScreenCaptureActive.value = false
                    return@Consumer
                }
                val active = state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
                isScreenCaptureActive.value = active
                if (active) {
                    IslamicSoundManager.getInstance(applicationContext).stopSpeaking()
                }
            }
            recordingCallback = cb
            val initialState = windowManager.addScreenRecordingCallback(mainExecutor, cb)
            val activeNow = !allowPrivilegedScreenshots && initialState == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
            isScreenCaptureActive.value = activeNow
            if (activeNow) {
                IslamicSoundManager.getInstance(applicationContext).stopSpeaking()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (allowPrivilegedScreenshots) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            isScreenCaptureActive.value = false
        } else {
            enforceSecureWindowFlags()
            evaluateCaptureDisplays()
        }
    }

    override fun onStop() {
        super.onStop()
        displayManager?.unregisterDisplayListener(displayListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            recordingCallback?.let { cb ->
                runCatching { windowManager.removeScreenRecordingCallback(cb) }
            }
            recordingCallback = null
        }
    }
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun DarulHikamApp(isScreenRecording: Boolean = false) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { SchoolRepository.getInstance(context) }
    val appLanguageCode by repository.appLanguageCode.collectAsStateWithLifecycle(initialValue = AppLanguage.HAUSA.code)
    val appLanguage = remember(appLanguageCode) { AppLanguage.fromCode(appLanguageCode) }
    val appStrings = remember(appLanguage) { stringsFor(appLanguage) }
    val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Automatic update purges are permanently disabled so users, approvals, and school records persist across updates.

    val extendedSettings by repository.extendedSettingsPrefs.collectAsStateWithLifecycle(
        initialValue = com.example.data.local.ExtendedSettingsPrefs()
    )
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (extendedSettings.displayThemeMode.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, extendedSettings.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = extendedSettings.fontScale.coerceIn(0.85f, 1.25f)
        )
    }

    val authStateFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authStateFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val hostActivity = LocalActivity.current as? MainActivity

    LaunchedEffect(currentUser?.uid) {
        if (currentUser == null) {
            hostActivity?.updateScreenshotPolicy(allowForPrivilegedRole = false)
        }
    }

    // Global app-wide immersive fullscreen (hides status bar, notification icons & nav bars)
    com.example.ui.components.ImmersiveFullscreenEffect(
        enabled = extendedSettings.immersiveFullscreenEnabled,
        restoreOnDispose = false
    )

    DarulHikamTheme(darkTheme = useDarkTheme) {
        CompositionLocalProvider(
            LocalAppLanguage provides appLanguage,
            LocalAppStrings provides appStrings,
            LocalLayoutDirection provides layoutDirection,
            LocalDensity provides scaledDensity
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isScreenRecording) {
                    ScreenRecordingBlockedOverlay(language = appLanguage)
                } else if (currentUser == null) {
                    GoogleSignInGateScreen(onAuthSuccess = {})
                } else {
                    val uid = currentUser?.uid
                    if (uid != null) {
                        key(uid) {
                            DarulHikamAuthenticatedApp(currentUserId = uid)
                        }
                    } else {
                        GoogleSignInGateScreen(onAuthSuccess = {})
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenRecordingBlockedOverlay(language: AppLanguage) {
    val title = when (language) {
        AppLanguage.HAUSA -> "An Hana Daukar Bidiyon Allo"
        AppLanguage.ARABIC -> "تسجيل الشاشة محظور"
        AppLanguage.ENGLISH -> "Screen Recording Blocked"
    }
    val body = when (language) {
        AppLanguage.HAUSA -> "An haramta daukar hoton allo ko bidiyon allo (Screen Record) a cikin DH 01 don kare sirrin makaranta. Tsayar da daukar bidiyo don ci gaba."
        AppLanguage.ARABIC -> "يُمنع التقاط الشاشة أو تسجيلها داخل تطبيق دار الحكم ٠١ لحماية خصوصية المدرسة. أوقف التسجيل للمتابعة."
        AppLanguage.ENGLISH -> "Screenshots and screen recording are strictly prohibited in DH 01 to protect school privacy. Stop recording to continue."
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(28.dp)
            .testTag("screen_recording_blocked_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VideocamOff,
                contentDescription = title,
                tint = GoldAccent,
                modifier = Modifier.sizeIn(minWidth = 64.dp, minHeight = 64.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DarulHikamAuthenticatedApp(currentUserId: String) {
    val activity = LocalActivity.current
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { SchoolRepository.getInstance(context) }
    val cloudRepository = remember(context) { CloudSyncRepository(context) }
    val soundManager = remember(context) { IslamicSoundManager.getInstance(context) }
    val viewModel: SchoolViewModel = viewModel(
        key = currentUserId,
        factory = SchoolViewModel.factory(repository, cloudRepository, currentUserId, soundManager, context)
    )

    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val startupInitialized by viewModel.startupInitialized.collectAsStateWithLifecycle()
    val savedLastRoute by viewModel.lastRoute.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val portalCredentialsVerified by viewModel.portalCredentialsVerified.collectAsStateWithLifecycle()
    val schoolConfig by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val islamicSoundsEnabled by viewModel.islamicSoundsEnabled.collectAsStateWithLifecycle()
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val userAvatarsMap by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
    val extendedSettings by viewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val unreadCount = notifications.count { !it.isRead }
    var showTopMenu by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var didRestoreRoute by remember { mutableStateOf(false) }
    var mushafFullscreenActive by remember { mutableStateOf(false) }
    var browserFullscreenActive by remember { mutableStateOf(false) }
    var assistantFullscreenActive by remember { mutableStateOf(false) }
    val syncStatusBanner by viewModel.syncStatusBanner.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val screenshotPolicy by viewModel.remoteScreenshotPolicy.collectAsStateWithLifecycle()
    val revokedRegistry by viewModel.revokedRegistryState.collectAsStateWithLifecycle()
    val policyActiveUser = activeUser
    val isCurrentUserRevoked = policyActiveUser != null &&
        !policyActiveUser.isSingleOwnerAccount() &&
        revokedRegistry.isUserRevoked(
            schoolIdNo = policyActiveUser.schoolIdNo,
            email = policyActiveUser.email,
            connectedGoogleEmail = policyActiveUser.connectedGoogleEmail,
            userId = policyActiveUser.id.toString()
        )
    // Role-based screenshot policy: ONLY SUPER_ADMIN (Owner) and DIRECTOR may capture screenshots
    // when permitted by remote screenshotPolicy. Re-evaluated on login, role change, policy sync, revocation, and resume.
    val mainActivity = activity as? MainActivity
    val privilegedScreenshotAllowed = portalCredentialsVerified &&
        !isCurrentUserRevoked &&
        policyActiveUser != null &&
        screenshotPolicy.isAllowedForRole(
            role = policyActiveUser.role,
            isSingleOwner = policyActiveUser.isSingleOwnerAccount()
        )
    LaunchedEffect(privilegedScreenshotAllowed, mainActivity) {
        mainActivity?.updateScreenshotPolicy(allowForPrivilegedRole = privilegedScreenshotAllowed)
    }

    // Lock the session whenever the user leaves or backgrounds the app (ignore screen rotation).
    DisposableEffect(lifecycleOwner, viewModel, activity, mainActivity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP &&
                activity?.isChangingConfigurations != true &&
                !com.example.ui.components.MediaLaunchGuard.isExternalPickerActive()
            ) {
                mainActivity?.updateScreenshotPolicy(allowForPrivilegedRole = false)
                showTopMenu = false
                showExitConfirm = false
                showSignOutConfirm = false
                didRestoreRoute = false
                navController.popBackStack(AppRoutes.HOME, inclusive = false)
                viewModel.lockSessionOnAppLeave()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                com.example.ui.components.MediaLaunchGuard.endExternalPicker()
                mainActivity?.updateScreenshotPolicy(allowForPrivilegedRole = privilegedScreenshotAllowed)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            mainActivity?.updateScreenshotPolicy(allowForPrivilegedRole = false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (!startupInitialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SchoolLogoEmblem(size = 96.dp, transparent = true)
                CircularProgressIndicator(color = EmeraldDeep)
                Text(
                    text = "${strings.bismillah}\n${strings.appTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }
        return
    }

    val currentActiveUser = activeUser
    if (!portalCredentialsVerified || currentActiveUser == null) {
        didRestoreRoute = false
        PortalLoginGateScreen(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onRequestExit = { showExitConfirm = true }
        )
        if (showExitConfirm) {
            ExitAppConfirmationDialog(
                confirmTag = "confirm_exit_app_btn",
                onConfirm = {
                    showExitConfirm = false
                    viewModel.terminateSessionForExit {
                        activity?.finish()
                    }
                },
                onDismiss = { showExitConfirm = false }
            )
        }
        return
    }

    val isOwnerBypass = currentActiveUser.isSingleOwnerAccount()
    if ((!currentActiveUser.isOwnerApproved && !isOwnerBypass) || !currentActiveUser.isActive) {
        PendingOwnerApprovalScreen(
            activeUser = currentActiveUser,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState
        )
        return
    }

    LaunchedEffect(currentActiveUser.id) {
        viewModel.verifyActiveSessionOrForceSignOut(fetchCloudFirst = true)
        viewModel.registerCurrentDeviceHeartbeat()
    }

    val currentUserAvatarUrl = remember(userAvatarsMap, currentActiveUser.schoolIdNo, currentActiveUser.email, currentActiveUser.connectedGoogleEmail) {
        com.example.data.repository.UserAvatarCodec.lookupAvatar(
            avatarsMap = userAvatarsMap,
            schoolIdNo = currentActiveUser.schoolIdNo,
            email = currentActiveUser.email,
            connectedGoogleEmail = currentActiveUser.connectedGoogleEmail
        )
    }

    // Strict mandatory profile photo gate for ALL accounts (including Owner @Darul Hikam 01)
    if (!com.example.data.repository.UserAvatarCodec.isValidAvatarValue(currentUserAvatarUrl)) {
        com.example.ui.components.MandatoryProfilePhotoGate(
            user = currentActiveUser,
            language = currentLanguage,
            existingAvatarUrl = currentUserAvatarUrl,
            onSavePhoto = { encodedDataUrl, onDone ->
                viewModel.saveMandatoryUserAvatar(encodedDataUrl, currentActiveUser, onDone)
            },
            onSignOut = {
                viewModel.signOut()
            }
        )
        return
    }

    var welcomeDismissed by remember(currentActiveUser.id) { mutableStateOf(false) }
    if (!welcomeDismissed) {
        WelcomeAndSeasonalDuaOverlay(
            user = currentActiveUser,
            isRegistered = true,
            viewModel = viewModel,
            onContinue = { welcomeDismissed = true }
        )
        return
    }

    val actualResolvedRoute = when (currentRoute) {
        AppRoutes.STUDENT_PROFILE -> {
            val sid = backStackEntry?.arguments?.getLong("studentId") ?: 0L
            if (sid > 0L) AppRoutes.studentProfile(sid) else AppRoutes.STUDENT_RECORDS
        }
        AppRoutes.QURAN_GUIDANCE -> {
            val tabIdx = backStackEntry?.arguments?.getInt("tabIndex") ?: 0
            AppRoutes.quranGuidance(tabIdx)
        }
        else -> currentRoute
    }

    // Always start authenticated sessions at HOME (never jump directly into a previously saved protected route).
    LaunchedEffect(currentActiveUser.id, portalCredentialsVerified) {
        if (portalCredentialsVerified && !didRestoreRoute) {
            didRestoreRoute = true
            navController.popBackStack(AppRoutes.HOME, inclusive = false)
            viewModel.onRouteVisited(AppRoutes.HOME)
        }
    }

    LaunchedEffect(actualResolvedRoute, didRestoreRoute) {
        if (didRestoreRoute && actualResolvedRoute != AppRoutes.AUTH && !actualResolvedRoute.contains("{")) {
            viewModel.onRouteVisited(actualResolvedRoute)
        }
    }

    // 7 Bottom Navigation / Rail Tabs: 5 Daily Core + Google Browser + DH AI (Item #18)
    val topDestinations = remember(strings) {
        listOf(
            TopNavItem(AppRoutes.HOME, strings.navHome, Icons.Default.Home, "nav_home"),
            TopNavItem(AppRoutes.CLASSROOMS, strings.navClasses, Icons.Default.School, "nav_classrooms"),
            TopNavItem(AppRoutes.COMMUNITY, strings.navCommunity, Icons.Default.DynamicFeed, "nav_community"),
            TopNavItem(AppRoutes.DOCUMENTS_LIBRARY, strings.navMushaf, Icons.Default.MenuBook, "nav_mushaf"),
            TopNavItem(AppRoutes.IN_APP_BROWSER, strings.navGoogle, Icons.Default.Public, "nav_google"),
            TopNavItem(AppRoutes.GEMINI_ASSISTANT, strings.navDhAi, Icons.Default.AutoAwesome, "nav_dh_ai"),
            TopNavItem(AppRoutes.GENERAL_SETTINGS, strings.navSettings, Icons.Default.Settings, "nav_settings")
        )
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != AppRoutes.DOCUMENTS_LIBRARY && mushafFullscreenActive) {
            mushafFullscreenActive = false
        }
        if (currentRoute != AppRoutes.IN_APP_BROWSER && browserFullscreenActive) {
            browserFullscreenActive = false
        }
        if (currentRoute != AppRoutes.GEMINI_ASSISTANT && assistantFullscreenActive) {
            assistantFullscreenActive = false
        }
    }

    val routeWantsFullscreen = (currentRoute == AppRoutes.DOCUMENTS_LIBRARY && mushafFullscreenActive) ||
        (currentRoute == AppRoutes.IN_APP_BROWSER && browserFullscreenActive) ||
        (currentRoute == AppRoutes.GEMINI_ASSISTANT && assistantFullscreenActive)

    val effectiveImmersive = extendedSettings.immersiveFullscreenEnabled || routeWantsFullscreen
    com.example.ui.components.ImmersiveFullscreenEffect(
        enabled = effectiveImmersive,
        restoreOnDispose = false
    )

    val topLevelRoutes = remember(topDestinations) { topDestinations.map { it.route }.toSet() }
    val showNavChrome = currentRoute in topLevelRoutes && !routeWantsFullscreen
    val hasOuterTopBar = currentRoute == AppRoutes.ALL_MODULES
    val activeRole = activeUser?.let { raw -> enumValues<UserRole>().firstOrNull { it.name == raw.role } }

    val navigateTo: (String) -> Unit = { route ->
        runCatching {
            if (route in topLevelRoutes) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }
    }

    val navigateBack: () -> Unit = {
        if (!navController.popBackStack()) {
            navigateTo(AppRoutes.HOME)
        }
    }

    val nextLanguage: () -> Unit = {
        val all = AppLanguage.entries
        val next = all[(all.indexOf(currentLanguage) + 1) % all.size]
        viewModel.setAppLanguage(next)
    }

    BackHandler(enabled = currentRoute == AppRoutes.HOME && !drawerState.isOpen) {
        showExitConfirm = true
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showNavChrome || drawerState.isOpen,
        drawerContent = {
            DailySchoolDrawer(
                activeUser = currentActiveUser,
                currentRoute = currentRoute,
                islamicSoundsEnabled = islamicSoundsEnabled,
                onSelectLanguage = { viewModel.setAppLanguage(it) },
                onToggleIslamicSounds = { viewModel.setIslamicSoundsEnabled(it) },
                onNavigate = navigateTo,
                onSignOutPortal = { showSignOutConfirm = true },
                onCloseDrawer = { scope.launch { drawerState.close() } },
                avatarDataUrl = currentUserAvatarUrl,
                immersiveFullscreenEnabled = extendedSettings.immersiveFullscreenEnabled,
                onToggleImmersiveFullscreen = { enabled ->
                    viewModel.updateExtendedSettings(
                        extendedSettings.copy(immersiveFullscreenEnabled = enabled)
                    )
                },
                modernUiModeEnabled = extendedSettings.modernUiModeEnabled,
                onToggleModernUiMode = { enabled ->
                    viewModel.updateExtendedSettings(
                        extendedSettings.withModernUiPreset(enabled)
                    )
                }
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showNavChrome && isWideScreen) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = EmeraldDeep,
                        contentColor = PureWhite
                    ) {
                        topDestinations.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(item.tag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldDeep,
                                    selectedTextColor = GoldLight,
                                    indicatorColor = GoldAccent,
                                    unselectedIconColor = PureWhite.copy(alpha = 0.78f),
                                    unselectedTextColor = PureWhite.copy(alpha = 0.78f)
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (hasOuterTopBar) {
                        WindowInsets.navigationBars
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (hasOuterTopBar) {
                            DarulTopBar(
                                title = if (currentRoute == AppRoutes.ALL_MODULES) strings.menuSettingsAdmin else strings.appTitle,
                                subtitle = activeUser?.let {
                                    "${it.fullName} • ${schoolConfig.organizationName}"
                                } ?: schoolConfig.organizationName,
                                useMarqueeSubtitle = true,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                actions = {
                                    // One-tap Hausa / Arabic / English cycle pill
                                    Surface(
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("topbar_language_switch")
                                            .clickable { nextLanguage() },
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldAccent.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f))
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = currentLanguage.shortBadge,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GoldLight,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { navigateTo(AppRoutes.NOTIFICATIONS) },
                                        modifier = Modifier.testTag("topbar_notifications")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadCount > 0) {
                                                    Badge(containerColor = GoldAccent, contentColor = EmeraldDeep) {
                                                        Text("$unreadCount")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Notifications, contentDescription = strings.notificationsDesc)
                                        }
                                    }
                                    IconButton(
                                        onClick = { navigateTo(AppRoutes.AUTH) },
                                        modifier = Modifier.testTag("topbar_account")
                                    ) {
                                        Icon(Icons.Default.AccountCircle, contentDescription = strings.accountDesc)
                                    }
                                    IconButton(
                                        onClick = { showSignOutConfirm = true },
                                        modifier = Modifier.testTag("topbar_logout_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = strings.signOutPortal
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showTopMenu = true },
                                            modifier = Modifier.testTag("topbar_menu_button")
                                        ) {
                                            Icon(Icons.Default.MoreVert, contentDescription = strings.menuButtonDesc)
                                        }
                                        DropdownMenu(
                                            expanded = showTopMenu,
                                            onDismissRequest = { showTopMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(strings.menuMushafDocs) },
                                                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, tint = EmeraldDeep) },
                                                modifier = Modifier.testTag("menu_item_documents_mushaf"),
                                                onClick = {
                                                    showTopMenu = false
                                                    navigateTo(AppRoutes.DOCUMENTS_LIBRARY)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.menuGoogleBrowser) },
                                                leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, tint = EmeraldDeep) },
                                                modifier = Modifier.testTag("menu_item_google"),
                                                onClick = {
                                                    showTopMenu = false
                                                    navigateTo(AppRoutes.IN_APP_BROWSER)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.menuGeminiAssistant) },
                                                leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = EmeraldDeep) },
                                                modifier = Modifier.testTag("menu_item_help"),
                                                onClick = {
                                                    showTopMenu = false
                                                    navigateTo(AppRoutes.GEMINI_ASSISTANT)
                                                }
                                            )
                                            if (currentActiveUser?.isSingleOwnerAccount() == true) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            when (currentLanguage) {
                                                                AppLanguage.HAUSA -> "Umarnin Owner (/command)"
                                                                AppLanguage.ARABIC -> "مركز أوامر المالك"
                                                                AppLanguage.ENGLISH -> "Owner Command (/command)"
                                                            },
                                                            fontWeight = FontWeight.Bold,
                                                            color = EmeraldDeep
                                                        )
                                                    },
                                                    leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null, tint = GoldAccent) },
                                                    modifier = Modifier.testTag("menu_item_owner_command"),
                                                    onClick = {
                                                        showTopMenu = false
                                                        navigateTo(AppRoutes.OWNER_COMMAND)
                                                    }
                                                )
                                            }
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text(strings.signOutPortal) },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                                modifier = Modifier.testTag("menu_item_sign_out"),
                                                onClick = {
                                                    showTopMenu = false
                                                    showSignOutConfirm = true
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (showNavChrome && !isWideScreen) {
                            val feedColors = com.example.ui.theme.rememberDhFeedColors()
                            Surface(
                                color = feedColors.cardSurface,
                                tonalElevation = 6.dp,
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    HorizontalDivider(color = feedColors.divider, thickness = 0.8.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .height(64.dp)
                                            .padding(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        topDestinations.forEach { item ->
                                            val selected = currentRoute == item.route
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                    .testTag(item.tag)
                                                    .clickable { navigateTo(item.route) }
                                                    .padding(vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            color = if (selected) {
                                                                if (feedColors.isDark) GoldAccent.copy(alpha = 0.22f) else EmeraldSoft
                                                            } else Color.Transparent,
                                                            shape = RoundedCornerShape(16.dp)
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = item.icon,
                                                        contentDescription = item.label,
                                                        modifier = Modifier.size(22.dp),
                                                        tint = if (selected) {
                                                            if (feedColors.isDark) GoldAccent else EmeraldDeep
                                                        } else feedColors.mutedText
                                                    )
                                                }
                                                Spacer(Modifier.height(1.dp))
                                                Text(
                                                    text = item.label,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) {
                                                        if (feedColors.isDark) GoldLight else EmeraldDeep
                                                    } else feedColors.mutedText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val appReleaseNotice by viewModel.appReleaseNotice.collectAsStateWithLifecycle()
                    val isPreUpdateSyncing by viewModel.isPreUpdateSyncing.collectAsStateWithLifecycle()
                    val isPullRefreshing by viewModel.isPullRefreshing.collectAsStateWithLifecycle()
                    val preUpdateSyncLabel by viewModel.preUpdateSyncLabel.collectAsStateWithLifecycle()
                    val preUpdateSyncVersion by viewModel.preUpdateSyncVersion.collectAsStateWithLifecycle()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        com.example.ui.components.AppUpdateBanner(
                            notice = appReleaseNotice,
                            isSyncing = isPreUpdateSyncing,
                            syncedVersion = preUpdateSyncVersion,
                            syncLabel = preUpdateSyncLabel,
                            language = currentLanguage,
                            onSyncNow = { viewModel.syncAllUpdatesBeforeAppUpdate() }
                        )
                        syncStatusBanner?.let { bannerText ->
                            Surface(
                                color = EmeraldDeep,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_sync_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.dismissSyncStatusBanner() },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss sync banner",
                                            tint = GoldLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        com.example.ui.components.DarulPullToRefreshContainer(
                            isRefreshing = isPullRefreshing,
                            onRefresh = { viewModel.refreshCurrentPage() },
                            enabled = currentRoute != AppRoutes.IN_APP_BROWSER,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.HOME,
                                modifier = Modifier.fillMaxSize()
                            ) {
                            composable(AppRoutes.HOME) {
                                HomeDashboardScreen(
                                    viewModel = viewModel,
                                    onNavigate = navigateTo,
                                    onOpenDailyMenu = { scope.launch { drawerState.open() } }
                                )
                            }
                            composable(AppRoutes.SCHOOL_INFO) {
                                SchoolInfoScreen(viewModel = viewModel, onBack = navigateBack, onNavigate = navigateTo)
                            }
                            composable(AppRoutes.GENERAL_SETTINGS) {
                                GeneralSettingsScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.AUTH) {
                                AuthScreen(
                                    viewModel = viewModel,
                                    onAuthenticated = { navigateBack() },
                                    onBack = navigateBack
                                )
                            }
                            composable(AppRoutes.USER_PERMISSIONS) {
                                UserPermissionsScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Student Management
                            composable(AppRoutes.STUDENT_DASHBOARD) {
                                StudentDashboardScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.STUDENT_REGISTRATION) {
                                StudentRegistrationScreen(
                                    viewModel = viewModel,
                                    onBack = navigateBack,
                                    onStudentCreated = { studentId ->
                                        if (studentId > 0L) {
                                            navController.navigate(AppRoutes.studentProfile(studentId)) {
                                                popUpTo(AppRoutes.STUDENT_REGISTRATION) { inclusive = true }
                                            }
                                        } else {
                                            navigateBack()
                                        }
                                    }
                                )
                            }
                            composable(AppRoutes.STUDENT_RECORDS) {
                                StudentRecordsScreen(
                                    viewModel = viewModel,
                                    onOpenProfile = { id -> navigateTo(AppRoutes.studentProfile(id)) },
                                    onBack = navigateBack
                                )
                            }
                            composable(
                                route = AppRoutes.STUDENT_PROFILE,
                                arguments = listOf(navArgument("studentId") { type = NavType.LongType })
                            ) { entry ->
                                val studentId = entry.arguments?.getLong("studentId") ?: 0L
                                StudentProfileScreen(studentId = studentId, viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.ADMISSIONS) {
                                AdmissionsManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.STUDENT_PROMOTION) {
                                StudentPromotionScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.STUDENT_TRANSFER) {
                                StudentTransferScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Portals & Staff
                            composable(AppRoutes.PARENT_PORTAL) {
                                ParentPortalScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.STUDENT_PORTAL) {
                                StudentPortalScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.TEACHER_MANAGEMENT) {
                                TeacherManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.STAFF_MANAGEMENT) {
                                StaffManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Qur'an Learning
                            composable(AppRoutes.QURAN_LEVELS) {
                                QuranLevelsScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.QURAN_READING) {
                                QuranReadingTrackerScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.QURAN_HIFZ) {
                                HifzTrackerScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.QURAN_MURAJAAH) {
                                MurajaahTrackerScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.KHATMUL_QURAN) {
                                KhatmulQuranScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Classes, Timetable & Attendance
                            composable(AppRoutes.CLASSES) {
                                ClassManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.SUBJECTS) {
                                SubjectManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.TEACHER_ASSIGNMENT) {
                                TeacherAssignmentScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.TIMETABLE) {
                                TimetableScreen(
                                    viewModel = viewModel,
                                    onOpenCalendar = { navigateTo(AppRoutes.CALENDAR) },
                                    onBack = navigateBack
                                )
                            }
                            composable(AppRoutes.LIVE_CLASS) {
                                LiveClassHubScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.ATTENDANCE_DAILY) {
                                DailyAttendanceScreen(
                                    viewModel = viewModel,
                                    onNavigateReports = { navigateTo(AppRoutes.ATTENDANCE_REPORTS) },
                                    onBack = navigateBack
                                )
                            }
                            composable(AppRoutes.ATTENDANCE_REPORTS) {
                                AttendanceReportScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // School Fees & Finance
                            composable(AppRoutes.FEES_DASHBOARD) {
                                FeesDashboardScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.FEES_COLLECT) {
                                FeesCollectScreen(
                                    viewModel = viewModel,
                                    onReceiptGenerated = { navigateTo(AppRoutes.PAYMENT_RECEIPTS) },
                                    onBack = navigateBack
                                )
                            }
                            composable(AppRoutes.FEES_ARREARS) {
                                FeesArrearsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.PAYMENT_RECEIPTS) {
                                PaymentReceiptsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.PAYMENT_CORRECTIONS) {
                                PaymentCorrectionsScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Examinations & Certificates
                            composable(AppRoutes.EXAMS) {
                                ExaminationsScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.GRADING_SCALE) {
                                GradingScaleScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.EXAM_RESULTS) {
                                ExamResultsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.REPORT_CARD) {
                                ReportCardScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.CERTIFICATES) {
                                CertificatesScreen(viewModel = viewModel, onBack = navigateBack)
                            }

                            // Communications, Admin & Directory
                            composable(AppRoutes.ANNOUNCEMENTS) {
                                AnnouncementsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.NOTIFICATIONS) {
                                NotificationsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.MESSAGING) {
                                MessagingScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.REPORTS_ANALYTICS) {
                                ReportsAnalyticsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.GALLERY) {
                                SchoolGalleryScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.CALENDAR) {
                                CalendarEventsScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.CONTACT) {
                                ContactSupportScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.BRANCHES) {
                                BranchManagementScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.AUDIT_BACKUP) {
                                AuditBackupScreen(viewModel = viewModel, onBack = navigateBack)
                            }
                            composable(AppRoutes.COMMUNITY) {
                                CampusFeedScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(AppRoutes.CLASSROOMS) {
                                ClassroomsHubScreen(viewModel = viewModel, onNavigate = navigateTo, onBack = navigateBack)
                            }
                            composable(
                                route = AppRoutes.QURAN_GUIDANCE,
                                arguments = listOf(navArgument("tabIndex") { type = NavType.IntType })
                            ) { entry ->
                                val tabIndex = entry.arguments?.getInt("tabIndex") ?: 0
                                QuranHadithGuidanceScreen(initialTabIndex = tabIndex, onBack = navigateBack)
                            }
                            composable(AppRoutes.DOCUMENTS_LIBRARY) {
                                DocumentsAndMushafScreen(
                                    viewModel = viewModel,
                                    onBack = navigateBack,
                                    onFullscreenChanged = { mushafFullscreenActive = it }
                                )
                            }
                            composable(AppRoutes.GEMINI_ASSISTANT) {
                                GeminiAssistantScreen(
                                    schoolViewModel = viewModel,
                                    onBack = navigateBack,
                                    onNavigate = navigateTo,
                                    fullscreenOnOpen = extendedSettings.dhAssistantFullscreenEnabled,
                                    onFullscreenChanged = { assistantFullscreenActive = it }
                                )
                            }
                            composable(AppRoutes.IN_APP_BROWSER) {
                                InAppBrowserScreen(
                                    onBack = navigateBack,
                                    fullscreenOnOpen = extendedSettings.chromeFullscreenEnabled,
                                    onFullscreenChanged = { browserFullscreenActive = it }
                                )
                            }
                            composable(AppRoutes.OWNER_COMMAND) {
                                OwnerCommandConsoleScreen(
                                    viewModel = viewModel,
                                    onNavigate = navigateTo,
                                    onBack = navigateBack
                                )
                            }
                            composable(AppRoutes.ALL_MODULES) {
                                AllModulesDirectoryScreen(viewModel = viewModel, onNavigate = navigateTo)
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        ExitAppConfirmationDialog(
            confirmTag = "confirm_exit_app_btn",
            onConfirm = {
                showExitConfirm = false
                viewModel.terminateSessionForExit {
                    activity?.finish()
                }
            },
            onDismiss = { showExitConfirm = false }
        )
    }

    if (showSignOutConfirm) {
        LogoutConfirmationDialog(
            confirmTag = "confirm_sign_out_btn",
            onConfirm = {
                showSignOutConfirm = false
                didRestoreRoute = false
                navController.popBackStack(AppRoutes.HOME, inclusive = false)
                viewModel.signOut()
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}
