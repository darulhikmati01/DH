package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.components.ImmersiveFullscreenEffect
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppBrowserScreen(
    onBack: () -> Unit,
    initialUrl: String = DEFAULT_CHROME_HOME_URL,
    fullscreenOnOpen: Boolean = true,
    onFullscreenChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val feedColors = rememberDhFeedColors()
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val browserDefaultTitle = when (language) {
        AppLanguage.HAUSA -> "Chrome Browser"
        AppLanguage.ARABIC -> "متصفح كروم"
        AppLanguage.ENGLISH -> "Chrome Browser"
    }
    val urlPlaceholder = when (language) {
        AppLanguage.HAUSA -> "Bincika a Chrome ko rubuta URL..."
        AppLanguage.ARABIC -> "ابحث في كروم أو اكتب الرابط..."
        AppLanguage.ENGLISH -> "Search in Chrome or type URL..."
    }
    val openInChromeTabLabel = when (language) {
        AppLanguage.HAUSA -> "Chrome Tab"
        AppLanguage.ARABIC -> "تبويب كروم"
        AppLanguage.ENGLISH -> "Chrome Tab"
    }
    val blockedMsg = when (language) {
        AppLanguage.HAUSA -> "An toshe hanyar haɗi marar aminci (%s). Ana ci gaba a cikin DH 01 Chrome."
        AppLanguage.ARABIC -> "تم حظر رابط غير آمن (%s). البقاء داخل متصفح DH 01 كروم."
        AppLanguage.ENGLISH -> "Blocked unsafe or external link scheme (%s). Staying inside DH 01 Chrome."
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var mobileUserAgent by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf(normalizeBrowserInput(initialUrl)) }
    var addressInput by remember { mutableStateOf(currentUrl) }
    var isEditingAddress by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf(browserDefaultTitle) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var blockedSchemeBanner by remember { mutableStateOf<String?>(null) }
    var showBookmarksStrip by remember { mutableStateOf(true) }
    var desktopMode by remember { mutableStateOf(false) }
    var incognitoMode by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(loadSavedBookmarks(context)) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var sslWarningUrl by remember { mutableStateOf<String?>(null) }
    var isImmersiveChrome by remember(fullscreenOnOpen) { mutableStateOf(fullscreenOnOpen) }
    var hideChromeBars by remember { mutableStateOf(false) }

    LaunchedEffect(isImmersiveChrome) {
        onFullscreenChanged(isImmersiveChrome)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChanged(false) }
    }
    ImmersiveFullscreenEffect(enabled = isImmersiveChrome, restoreOnDispose = false)

    // Fullscreen video state
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // WebView file & camera chooser state
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var showUploadSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        pendingFileCallback?.onReceiveValue(if (success && uri != null) arrayOf(uri) else emptyArray())
        pendingFileCallback = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val tempUri = createTempCameraCaptureUri(context)
            if (tempUri != null) {
                pendingCameraUri = tempUri
                cameraLauncher.launch(tempUri)
            } else {
                pendingFileCallback?.onReceiveValue(emptyArray())
                pendingFileCallback = null
            }
        } else {
            pendingFileCallback?.onReceiveValue(emptyArray())
            pendingFileCallback = null
            scope.launch {
                snackbarHostState.showSnackbar("Camera permission denied. Choose a file instead.")
            }
        }
    }

    fun showToast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val isSecureHttps = currentUrl.lowercase().startsWith("https://")
    val displayHost = remember(currentUrl) { extractDisplayHost(currentUrl) }
    val isCurrentBookmarked = remember(bookmarks, currentUrl) {
        val norm = currentUrl.removeSuffix("/")
        bookmarks.any { it.url.removeSuffix("/") == norm }
    }

    BackHandler(enabled = customVideoView != null || hideChromeBars || canGoBack) {
        when {
            customVideoView != null -> {
                customViewCallback?.onCustomViewHidden()
                customVideoView = null
                customViewCallback = null
            }
            hideChromeBars -> {
                hideChromeBars = false
            }
            else -> webViewRef?.goBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(emptyArray())
            pendingFileCallback = null
            if (incognitoMode) {
                clearWebViewSessionAndData(webViewRef)
            }
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    fun loadNormalized(raw: String) {
        blockedSchemeBanner = null
        pageError = null
        val target = normalizeBrowserInput(raw)
        currentUrl = target
        addressInput = target
        isEditingAddress = false
        keyboardController?.hide()
        webViewRef?.loadUrl(target)
    }

    fun launchChromeTab(url: String) {
        if (!openInChromeCustomTab(context, url)) {
            showToast(
                when (language) {
                    AppLanguage.HAUSA -> "Babu Chrome Custom Tab a wannan na'ura — ana ci gaba a cikin Chromium na DH 01."
                    AppLanguage.ARABIC -> "تبويب كروم غير متاح على هذا الجهاز — المتابعة داخل متصفح DH 01."
                    AppLanguage.ENGLISH -> "Chrome Custom Tabs unavailable on this device — continuing in built-in Chromium."
                }
            )
        }
    }

    fun launchExternalChrome(url: String) {
        if (!openInChromeApp(context, url)) {
            showToast("Unable to open external browser on this device.")
        }
    }

    fun toggleDesktopSite() {
        val next = !desktopMode
        desktopMode = next
        webViewRef?.apply {
            settings.userAgentString = if (next) DESKTOP_USER_AGENT else mobileUserAgent
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            reload()
        }
        showToast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleBookmarkCurrentPage() {
        val normalized = normalizeBrowserInput(currentUrl)
        val existing = bookmarks.firstOrNull { it.url.removeSuffix("/") == normalized.removeSuffix("/") }
        if (existing != null) {
            if (!existing.isCustom) {
                showToast("Default DH 01 bookmark kept.")
                return
            }
            val updated = bookmarks.filterNot { it.isCustom && it.url.removeSuffix("/") == normalized.removeSuffix("/") }
            bookmarks = updated
            saveCustomBookmarks(context, updated)
            showToast("Bookmark removed")
        } else {
            val label = currentTitle.takeIf { it.isNotBlank() && it != browserDefaultTitle }?.take(22)
                ?: extractDisplayHost(normalized).take(22)
            val updated = bookmarks + BrowserBookmark(label = label, url = normalized, isCustom = true)
            bookmarks = updated
            saveCustomBookmarks(context, updated)
            showToast("Bookmarked $label")
        }
    }

    fun clearSessionNow() {
        clearWebViewSessionAndData(webViewRef)
        showToast(
            when (language) {
                AppLanguage.HAUSA -> "An share cookies, cache, da tarihin bincike."
                AppLanguage.ARABIC -> "تم مسح ملفات تعريف الارتباط والذاكرة المؤقتة والسجل."
                AppLanguage.ENGLISH -> "Cleared cookies, cache, storage, and browsing history."
            }
        )
    }

    // Upload Source Chooser Dialog (File Picker vs Camera Capture)
    if (showUploadSourceDialog) {
        AlertDialog(
            onDismissRequest = {
                showUploadSourceDialog = false
                pendingFileCallback?.onReceiveValue(emptyArray())
                pendingFileCallback = null
            },
            containerColor = feedColors.cardSurface,
            title = { Text("Choose Upload Source", color = feedColors.titleText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showUploadSourceDialog = false
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = GoldLight)
                    ) {
                        Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Files / Photos / PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            showUploadSourceDialog = false
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val tempUri = createTempCameraCaptureUri(context)
                                if (tempUri != null) {
                                    pendingCameraUri = tempUri
                                    cameraLauncher.launch(tempUri)
                                } else {
                                    pendingFileCallback?.onReceiveValue(emptyArray())
                                    pendingFileCallback = null
                                }
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, feedColors.accentEmeraldText)
                    ) {
                        Icon(Icons.Default.PhotoCamera, null, tint = feedColors.accentEmeraldText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Capture with Camera", color = feedColors.accentEmeraldText)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showUploadSourceDialog = false
                    pendingFileCallback?.onReceiveValue(emptyArray())
                    pendingFileCallback = null
                }) {
                    Text("Cancel", color = feedColors.accentEmeraldText)
                }
            }
        )
    }

    sslWarningUrl?.let { badUrl ->
        SslWarningDialog(
            url = badUrl,
            language = language,
            onDismiss = {
                sslWarningUrl = null
                if (canGoBack) webViewRef?.goBack() else loadNormalized(DEFAULT_CHROME_HOME_URL)
            },
            onOpenInChrome = {
                sslWarningUrl = null
                launchExternalChrome(badUrl)
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = feedColors.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!hideChromeBars) {
                Surface(
                    color = EmeraldDeep,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("browser_exit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to app",
                                    tint = PureWhite
                                )
                            }

                            // Chrome-style Pill Omnibox
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("browser_omnibox"),
                                shape = RoundedCornerShape(24.dp),
                                color = if (incognitoMode) DarkSurfaceElevated else PureWhite,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        incognitoMode -> GoldAccent
                                        isSecureHttps -> GoldAccent.copy(alpha = 0.65f)
                                        else -> BorderWarm
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (incognitoMode) {
                                        Icon(
                                            imageVector = Icons.Default.VisibilityOff,
                                            contentDescription = "Incognito session active",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        ChromeEmblemIcon(modifier = Modifier.size(20.dp))
                                    }

                                    if (!isEditingAddress) {
                                        Icon(
                                            imageVector = if (isSecureHttps) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = if (isSecureHttps) "Secure HTTPS" else "Not HTTPS",
                                            tint = if (isSecureHttps) {
                                                if (incognitoMode) GoldLight else EmeraldDeep
                                            } else WarningAmber,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (addressInput.isEmpty()) {
                                            Text(
                                                text = urlPlaceholder,
                                                color = if (incognitoMode) GoldLight.copy(alpha = 0.65f) else InkMuted,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = if (isEditingAddress) addressInput else displayHost,
                                            onValueChange = {
                                                isEditingAddress = true
                                                addressInput = it
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = if (incognitoMode) PureWhite else InkPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            cursorBrush = SolidColor(if (incognitoMode) GoldAccent else EmeraldDeep),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                            keyboardActions = KeyboardActions(onGo = { loadNormalized(addressInput) }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("browser_url_input")
                                        )
                                    }

                                    if (isEditingAddress && addressInput.isNotBlank()) {
                                        IconButton(onClick = { addressInput = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear address",
                                                tint = if (incognitoMode) GoldLight else InkMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                pageError = null
                                                if (isLoading) webViewRef?.stopLoading() else webViewRef?.reload()
                                            },
                                            modifier = Modifier.testTag("browser_reload_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                                contentDescription = if (isLoading) "Stop loading" else "Reload page",
                                                tint = if (incognitoMode) GoldLight else EmeraldDeep,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Fullscreen / Expand WebView toggle
                            IconButton(
                                onClick = {
                                    isImmersiveChrome = true
                                    hideChromeBars = !hideChromeBars
                                },
                                modifier = Modifier.testTag("browser_fullscreen_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isImmersiveChrome) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Toggle Chrome fullscreen",
                                    tint = GoldLight
                                )
                            }

                            // Launch Chrome Custom Tab
                            IconButton(
                                onClick = { launchChromeTab(currentUrl) },
                                modifier = Modifier.testTag("browser_open_chrome_tab_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = openInChromeTabLabel,
                                    tint = GoldAccent
                                )
                            }

                            // Overflow Menu (Open in Chrome App, Desktop Mode, Incognito, Bookmark, Clear Data)
                            Box {
                                IconButton(
                                    onClick = { moreMenuOpen = true },
                                    modifier = Modifier.testTag("browser_more_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Browser options",
                                        tint = PureWhite
                                    )
                                }
                                DropdownMenu(
                                    expanded = moreMenuOpen,
                                    onDismissRequest = { moreMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { ChromeEmblemIcon(modifier = Modifier.size(20.dp)) },
                                        text = { Text("Open in Chrome App") },
                                        onClick = {
                                            moreMenuOpen = false
                                            launchExternalChrome(currentUrl)
                                        },
                                        modifier = Modifier.testTag("browser_menu_open_chrome_app")
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.OpenInBrowser, null, tint = EmeraldDeep) },
                                        text = { Text("Open in Chrome Custom Tab") },
                                        onClick = {
                                            moreMenuOpen = false
                                            launchChromeTab(currentUrl)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                null,
                                                tint = GoldDark
                                            )
                                        },
                                        text = { Text(if (isCurrentBookmarked) "Remove Bookmark" else "Bookmark This Page") },
                                        onClick = {
                                            moreMenuOpen = false
                                            toggleBookmarkCurrentPage()
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.DesktopWindows,
                                                null,
                                                tint = if (desktopMode) EmeraldMedium else InkMuted
                                            )
                                        },
                                        text = { Text(if (desktopMode) "Desktop Site ✓" else "Desktop Site") },
                                        onClick = {
                                            moreMenuOpen = false
                                            toggleDesktopSite()
                                        },
                                        modifier = Modifier.testTag("browser_menu_desktop_mode")
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.VisibilityOff,
                                                null,
                                                tint = if (incognitoMode) GoldDark else InkMuted
                                            )
                                        },
                                        text = { Text(if (incognitoMode) "Private Session ✓" else "Private Session") },
                                        onClick = {
                                            moreMenuOpen = false
                                            val next = !incognitoMode
                                            incognitoMode = next
                                            webViewRef?.apply {
                                                settings.cacheMode = if (next) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                                                if (next) clearWebViewSessionAndData(this)
                                            }
                                            CookieManager.getInstance().setAcceptCookie(!next)
                                            showToast(
                                                if (next) "Private session on — data cleared on exit"
                                                else "Standard session restored"
                                            )
                                        },
                                        modifier = Modifier.testTag("browser_menu_incognito")
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.DeleteSweep, null, tint = DangerRed) },
                                        text = { Text("Clear Cookies & Cache", color = DangerRed) },
                                        onClick = {
                                            moreMenuOpen = false
                                            clearSessionNow()
                                        },
                                        modifier = Modifier.testTag("browser_menu_clear_session")
                                    )
                                }
                            }
                        }

                        // Subtitle strip with page title + active mode pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSecureHttps) GoldAccent else WarningAmber)
                                )
                                Text(
                                    text = currentTitle.ifBlank { browserDefaultTitle },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isEditingAddress) {
                                TextButton(
                                    onClick = { loadNormalized(addressInput) },
                                    modifier = Modifier.testTag("browser_go_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Go",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            } else {
                                Text(
                                    text = buildString {
                                        append("DH 01 • Chrome")
                                        if (desktopMode) append(" • PC")
                                        if (incognitoMode) append(" • Private")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (isLoading && loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = GoldAccent,
                                trackColor = DarkSurface
                            )
                        }
                    }
                }
                }
            },
            bottomBar = {
                if (!hideChromeBars) {
                Surface(
                    color = feedColors.cardSurface,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, feedColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack,
                            modifier = Modifier.testTag("browser_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Page back",
                                tint = if (canGoBack) feedColors.accentEmeraldText else feedColors.mutedText.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward,
                            modifier = Modifier.testTag("browser_forward_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Page forward",
                                tint = if (canGoForward) feedColors.accentEmeraldText else feedColors.mutedText.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { loadNormalized(DEFAULT_CHROME_HOME_URL) },
                            modifier = Modifier.testTag("browser_home_button")
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = "Chrome Home",
                                tint = feedColors.accentEmeraldText
                            )
                        }
                        IconButton(
                            onClick = { showBookmarksStrip = !showBookmarksStrip },
                            modifier = Modifier.testTag("browser_bookmarks_toggle")
                        ) {
                            Icon(
                                imageVector = if (showBookmarksStrip) Icons.Default.Bookmarks else Icons.Default.BookmarkBorder,
                                contentDescription = "Toggle bookmarks",
                                tint = if (showBookmarksStrip) feedColors.accentEmeraldText else feedColors.mutedText
                            )
                        }
                        IconButton(
                            onClick = { shareBrowserUrl(context, currentTitle, currentUrl) },
                            modifier = Modifier.testTag("browser_share_button")
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Share link",
                                tint = feedColors.accentEmeraldText
                            )
                        }
                        IconButton(
                            onClick = { launchExternalChrome(currentUrl) },
                            modifier = Modifier.testTag("browser_bottom_chrome_tab")
                        ) {
                            ChromeEmblemIcon(modifier = Modifier.size(22.dp))
                        }
                    }
                }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBookmarksStrip && !hideChromeBars) {
                    Surface(
                        color = feedColors.cardSurface,
                        border = BorderStroke(0.5.dp, feedColors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bookmarks.forEach { bm ->
                                val isActive = currentUrl.removeSuffix("/").startsWith(bm.url.removeSuffix("/"))
                                FilterChip(
                                    selected = isActive,
                                    onClick = { loadNormalized(bm.url) },
                                    modifier = Modifier.testTag("browser_chip_${bm.label.lowercase().replace(" ", "_")}"),
                                    leadingIcon = if (bm.label == "Google" || bm.label == "Chrome Search") {
                                        { ChromeEmblemIcon(modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    label = {
                                        Text(
                                            text = bm.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                            AssistChip(
                                onClick = { toggleBookmarkCurrentPage() },
                                modifier = Modifier.testTag("browser_chip_add_bookmark"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkAdd,
                                        contentDescription = null,
                                        tint = feedColors.accentGoldText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (isCurrentBookmarked) "Saved" else "Save",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = feedColors.titleText
                                    )
                                }
                            )
                            AssistChip(
                                onClick = { launchChromeTab(currentUrl) },
                                modifier = Modifier.testTag("browser_chip_open_chrome_tab"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = null,
                                        tint = feedColors.accentEmeraldText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = openInChromeTabLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = feedColors.titleText
                                    )
                                }
                            )
                        }
                    }
                }

                blockedSchemeBanner?.let { msg ->
                    Surface(
                        color = WarningAmber.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = feedColors.bodyText,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { blockedSchemeBanner = null }) {
                                Text("OK", color = feedColors.accentEmeraldText)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("in_app_google_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                val wv = this
                                mobileUserAgent = settings.userAgentString
                                CookieManager.getInstance().apply {
                                    setAcceptCookie(!incognitoMode)
                                    setAcceptThirdPartyCookies(wv, !incognitoMode)
                                }
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    mediaPlaybackRequiresUserGesture = false
                                    allowFileAccess = false
                                    allowContentAccess = true
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    cacheMode = if (incognitoMode) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                                }
                                setDownloadListener { url, ua, contentDisposition, mimeType, _ ->
                                    enqueueBrowserDownload(context, url, ua, contentDisposition, mimeType)
                                        .onSuccess { fileName -> showToast("Downloading: $fileName") }
                                        .onFailure { showToast("Could not start download.") }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUri = request?.url
                                        return if (isAllowedBrowserScheme(targetUri)) {
                                            false
                                        } else {
                                            val scheme = targetUri?.scheme ?: "unknown"
                                            blockedSchemeBanner = blockedMsg.replace("%s", scheme)
                                            true
                                        }
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        pageError = null
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                            if (!isEditingAddress) addressInput = url
                                        }
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        loadProgress = 100
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                            if (!isEditingAddress) addressInput = url
                                        }
                                        currentTitle = view?.title?.takeIf { it.isNotBlank() } ?: browserDefaultTitle
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            pageError = error?.description?.toString().orEmpty()
                                                .ifBlank { "Network error while loading page." }
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        // Play Security Policy: never silently proceed on invalid SSL certificates.
                                        handler?.cancel()
                                        isLoading = false
                                        sslWarningUrl = error?.url ?: currentUrl
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        isLoading = newProgress < 100
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) currentTitle = title
                                    }

                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?
                                    ): Boolean {
                                        pendingFileCallback?.onReceiveValue(emptyArray())
                                        pendingFileCallback = filePathCallback
                                        showUploadSourceDialog = true
                                        return true
                                    }

                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        if (customVideoView != null) {
                                            callback?.onCustomViewHidden()
                                            return
                                        }
                                        customVideoView = view
                                        customViewCallback = callback
                                    }

                                    override fun onHideCustomView() {
                                        customVideoView = null
                                        customViewCallback?.onCustomViewHidden()
                                        customViewCallback = null
                                    }
                                }
                                webViewRef = this
                                loadUrl(normalizeBrowserInput(initialUrl))
                            }
                        }
                    )

                    pageError?.let { err ->
                        Surface(
                            color = feedColors.background,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            BrowserErrorOverlay(
                                host = displayHost,
                                description = err,
                                language = language,
                                onRetry = {
                                    pageError = null
                                    webViewRef?.reload()
                                },
                                onOpenInChrome = { launchExternalChrome(currentUrl) }
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen Video Overlay
        customVideoView?.let { videoView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .testTag("browser_fullscreen_video_overlay")
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (videoView.parent as? ViewGroup)?.removeView(videoView)
                            addView(
                                videoView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = {
                        customViewCallback?.onCustomViewHidden()
                        customVideoView = null
                        customViewCallback = null
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = "Exit fullscreen video",
                        tint = Color.White
                    )
                }
            }
        }

        // Persistent easy-to-tap Exit / Back to DH 01 floating pill when toolbar is collapsed
        if (hideChromeBars && customVideoView == null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldDeep.copy(alpha = 0.94f),
                border = BorderStroke(1.2.dp, GoldAccent),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .testTag("browser_exit_fullscreen_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    TextButton(
                        onClick = { hideChromeBars = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Show toolbar",
                            tint = GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Toolbar", color = GoldLight, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("browser_floating_exit_to_dh01")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit to DH 01",
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("DH 01", color = PureWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
