package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.local.PersistentMediaHelper
import com.example.data.model.AssistantLibraryItemEntity
import com.example.data.model.UserRole
import com.example.ui.SchoolViewModel
import com.example.ui.ai.DhAssistantPreset
import com.example.ui.ai.GeminiAssistantViewModel
import com.example.ui.ai.GeminiChatMessage
import com.example.ui.ai.GeminiRequestState
import com.example.ui.components.DarulTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ImmersiveFullscreenEffect
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickHelpPrompt(
    val label: String,
    val prompt: String
)

@Composable
fun GeminiAssistantScreen(
    schoolViewModel: SchoolViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    geminiViewModel: GeminiAssistantViewModel = viewModel(),
    fullscreenOnOpen: Boolean = true,
    onFullscreenChanged: (Boolean) -> Unit = {}
) {
    val activeUser by schoolViewModel.activeUser.collectAsStateWithLifecycle()
    val libraryItems by schoolViewModel.assistantLibraryItems.collectAsStateWithLifecycle()
    val savedCollections by schoolViewModel.savedCollections.collectAsStateWithLifecycle()
    val extPrefs by schoolViewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val lowDataMode = extPrefs.lowDataMode
    val uiState by geminiViewModel.uiState.collectAsStateWithLifecycle()
    var isAssistantFullscreen by remember(fullscreenOnOpen) { mutableStateOf(fullscreenOnOpen) }

    LaunchedEffect(isAssistantFullscreen) {
        onFullscreenChanged(isAssistantFullscreen)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChanged(false) }
    }
    ImmersiveFullscreenEffect(enabled = isAssistantFullscreen, restoreOnDispose = false)
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val feedColors = rememberDhFeedColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Chat, 1: History, 2: Library, 3: Plugins
    var inputText by remember { mutableStateOf("") }
    var pendingAttachment by remember { mutableStateOf<PersistentMediaHelper.CopiedMedia?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var imageModeEnabled by remember { mutableStateOf(false) }
    var speakingMessageId by remember { mutableStateOf<Long?>(null) }
    var saveTargetMessage by remember { mutableStateOf<GeminiChatMessage?>(null) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var pendingTextExport by remember { mutableStateOf<String?>(null) }
    var pendingImageExportUri by remember { mutableStateOf<String?>(null) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val ownerUserKey = activeUser?.schoolIdNo?.ifBlank { activeUser?.email.orEmpty() }?.ifBlank { schoolViewModel.currentUserId }
        ?: schoolViewModel.currentUserId
    val userRoleEnum = remember(activeUser) {
        activeUser?.role?.let { r -> UserRole.entries.firstOrNull { it.name == r } }
    }
    val roleLabel = remember(userRoleEnum, activeUser, strings) {
        userRoleEnum?.let { strings.roleLabel(it) } ?: (activeUser?.role ?: "Student")
    }
    val userName = activeUser?.fullName ?: strings.appTitle
    val schoolIdNo = activeUser?.schoolIdNo ?: ""

    DisposableEffect(Unit) {
        onDispose { schoolViewModel.stopSpeaking() }
    }

    LaunchedEffect(ownerUserKey, isOwner) {
        geminiViewModel.attachPersistence(
            repo = schoolViewModel.schoolRepository(),
            ownerUserId = ownerUserKey,
            isOwner = isOwner
        )
    }

    // Zero-permission CreateDocument launchers for exporting assistant text or images
    val exportTextLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        val contentToSave = pendingTextExport
        pendingTextExport = null
        if (destUri != null && !contentToSave.isNullOrBlank()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            out.write(contentToSave.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                schoolViewModel.emitMessage(
                    if (ok) localizedCopiedOrSaved(language, isSaved = true)
                    else localizedExportFailed(language)
                )
            }
        }
    }

    val exportImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { destUri ->
        val srcUriString = pendingImageExportUri
        pendingImageExportUri = null
        if (destUri != null && !srcUriString.isNullOrBlank()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val srcUri = Uri.parse(srcUriString)
                        val input = if (srcUri.scheme == "file") {
                            FileInputStream(File(srcUri.path ?: return@runCatching false))
                        } else {
                            context.contentResolver.openInputStream(srcUri) ?: return@runCatching false
                        }
                        input.use { inp ->
                            context.contentResolver.openOutputStream(destUri)?.use { out ->
                                inp.copyTo(out)
                            } ?: return@runCatching false
                        }
                        true
                    }.getOrDefault(false)
                }
                schoolViewModel.emitMessage(
                    if (ok) localizedCopiedOrSaved(language, isSaved = true)
                    else localizedExportFailed(language)
                )
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = true)
            if (copied != null) {
                pendingAttachment = copied
                scope.launch {
                    val itemType = when {
                        copied.mimeType.startsWith("video") -> "VIDEO"
                        copied.mimeType.startsWith("image") -> "IMAGE"
                        else -> "DOCUMENT"
                    }
                    schoolViewModel.schoolRepository().addAssistantLibraryItem(
                        AssistantLibraryItemEntity(
                            ownerUserId = ownerUserKey,
                            ownerName = userName,
                            title = copied.displayName,
                            fileUri = copied.fileUri,
                            fileName = copied.displayName,
                            mimeType = copied.mimeType,
                            itemType = itemType
                        )
                    )
                }
            }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = true)
            if (copied != null) {
                pendingAttachment = copied
                scope.launch {
                    val itemType = if (copied.mimeType.startsWith("video")) "VIDEO" else "IMAGE"
                    schoolViewModel.schoolRepository().addAssistantLibraryItem(
                        AssistantLibraryItemEntity(
                            ownerUserId = ownerUserKey,
                            ownerName = userName,
                            title = copied.displayName,
                            fileUri = copied.fileUri,
                            fileName = copied.displayName,
                            mimeType = copied.mimeType,
                            itemType = itemType
                        )
                    )
                }
            }
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = true)
            if (copied != null) {
                pendingAttachment = copied
                scope.launch {
                    schoolViewModel.schoolRepository().addAssistantLibraryItem(
                        AssistantLibraryItemEntity(
                            ownerUserId = ownerUserKey,
                            ownerName = userName,
                            title = "Camera_${copied.displayName}",
                            fileUri = copied.fileUri,
                            fileName = copied.displayName,
                            mimeType = copied.mimeType.ifBlank { "image/jpeg" },
                            itemType = "IMAGE"
                        )
                    )
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraCaptureUri(context)
            if (uri != null) {
                pendingCameraUri = uri
                cameraCaptureLauncher.launch(uri)
            }
        } else {
            schoolViewModel.emitMessage(
                when (language) {
                    AppLanguage.HAUSA -> "An ƙi izinin kamara. Za ku iya zaɓar hoto daga Gallery."
                    AppLanguage.ARABIC -> "تم رفض إذن الكاميرا. يمكنك اختيار صورة من المعرض."
                    AppLanguage.ENGLISH -> "Camera permission denied. You can attach a photo from Gallery instead."
                }
            )
        }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
        if (!spoken.isNullOrBlank()) {
            inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempCameraCaptureUri(context)
            if (uri != null) {
                pendingCameraUri = uri
                cameraCaptureLauncher.launch(uri)
            } else {
                schoolViewModel.emitMessage("Could not prepare camera file.")
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchVoiceInput() {
        val speechLocale = when (language) {
            AppLanguage.HAUSA -> "ha-NG"
            AppLanguage.ARABIC -> "ar-SA"
            AppLanguage.ENGLISH -> "en-US"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                when (language) {
                    AppLanguage.HAUSA -> "Yi magana ga DH ASSISTANT..."
                    AppLanguage.ARABIC -> "تحدث إلى DH ASSISTANT..."
                    AppLanguage.ENGLISH -> "Speak to DH ASSISTANT..."
                }
            )
        }
        try {
            voiceInputLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            schoolViewModel.emitMessage(
                when (language) {
                    AppLanguage.HAUSA -> "Babu sabis na rubutu da murya a wannan na'ura."
                    AppLanguage.ARABIC -> "خدمة الإدخال الصوتي غير متوفرة على هذا الجهاز."
                    AppLanguage.ENGLISH -> "Voice input service is unavailable on this device."
                }
            )
        }
    }

    val quickPrompts = remember(language) {
        when (language) {
            AppLanguage.HAUSA -> listOf(
                QuickHelpPrompt("Shawarma Quiz", "Shirya min tambayoyin Shawarma da Tambayoyi guda 5 masu daɗi game da Alƙur'ani da Tarihin Musulunci tare da amsoshi a ƙarshe."),
                QuickHelpPrompt("Ƙirƙiri Hoto", "Ƙirƙiri hoto mai kyau na masallaci da makarantar Alƙur'ani ta DARUL HIKAM01 mai launin kore da zinariya."),
                QuickHelpPrompt("Rijista da Izini", "Yaya Mai Makaranta ke yin rijista da bayar da izinin aiki a DH 01?"),
                QuickHelpPrompt("Kuɗin Makaranta", "Bayyana min tsarin biyan kuɗin makaranta a DH 01 da yadda ake duba rasiti."),
                QuickHelpPrompt("Mushaf Hafs & Warsh", "Ta yaya zan karanta Mushaf Hafs da Warsh da takardu masu launuka daban-daban?")
            )
            AppLanguage.ARABIC -> listOf(
                QuickHelpPrompt("مسابقة الشاورما", "أنشئ لي 5 أسئلة شيقة بأسلوب الشاورما والأسئلة عن القرآن والتاريخ الإسلامي مع الإجابات في النهاية."),
                QuickHelpPrompt("إنشاء صورة", "أنشئ صورة جميلة لمسجد ومدرسة القرآن دار الحكم ٠١ بألوان الأخضر والذهبي."),
                QuickHelpPrompt("التسجيل والصلاحيات", "كيف يقوم المالك بالتسجيل ومنح الصلاحيات في تطبيق دار الحكم ٠١؟"),
                QuickHelpPrompt("الرسوم الدراسية", "اشرح نظام الرسوم الدراسية وكيفية مراجعة الإيصالات في دار الحكم ٠١."),
                QuickHelpPrompt("المصحف والوثائق", "كيف أقرأ مصحف حفص وورش والوثائق بألوان قراءة متعددة؟")
            )
            AppLanguage.ENGLISH -> listOf(
                QuickHelpPrompt("Shawarma Quiz", "Generate a fun 5-question Shawarma da Tambayoyi quiz about the Qur'an and Islamic history with options A-D and answers at the end."),
                QuickHelpPrompt("Create Image", "Generate an image of an elegant Islamic Qur'an school courtyard with emerald green and gold arches."),
                QuickHelpPrompt("Registration & Duties", "How does the School Owner register members and delegate duties inside DH 01?"),
                QuickHelpPrompt("School Fees", "Explain the school fee structure and how to review payment receipts in DH 01."),
                QuickHelpPrompt("Mushaf & Documents", "How can I read Mushaf Hafs and Warsh with multi-shade documents inside DH 01?")
            )
        }
    }

    val isBusy = uiState.requestState is GeminiRequestState.Loading ||
        uiState.requestState is GeminiRequestState.Streaming

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length, selectedTab) {
        if (selectedTab == 0 && uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    fun triggerSend(prompt: String, overrideImageMode: Boolean? = null) {
        val att = pendingAttachment
        if ((prompt.isBlank() && att == null) || isBusy) return
        val attType = when {
            att == null -> ""
            att.mimeType.startsWith("video") -> "VIDEO"
            att.mimeType.startsWith("image") -> "IMAGE"
            else -> "DOCUMENT"
        }
        val useImageMode = overrideImageMode ?: imageModeEnabled
        inputText = ""
        pendingAttachment = null
        imageModeEnabled = false
        selectedTab = 0
        geminiViewModel.sendMessage(
            rawPrompt = prompt,
            userName = userName,
            userRoleLabel = roleLabel,
            schoolIdNo = schoolIdNo,
            language = language,
            userRole = userRoleEnum,
            attachmentName = att?.displayName.orEmpty(),
            attachmentType = attType,
            attachmentUri = att?.fileUri.orEmpty(),
            attachmentMimeType = att?.mimeType.orEmpty(),
            forceImageMode = useImageMode,
            context = context
        )
    }

    fun downloadAssistantMessage(msg: GeminiChatMessage) {
        if (msg.generatedImageUri.isNotBlank()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        PersistentMediaHelper.saveImageToGallery(context, msg.generatedImageUri)
                    }
                    if (saved) {
                        schoolViewModel.emitMessage(
                            when (language) {
                                AppLanguage.HAUSA -> "An adana hoton a cikin Gallery (Pictures/DH01)."
                                AppLanguage.ARABIC -> "تم حفظ الصورة في المعرض (Pictures/DH01)."
                                AppLanguage.ENGLISH -> "Image saved to Gallery (Pictures/DH01)."
                            }
                        )
                    } else {
                        pendingImageExportUri = msg.generatedImageUri
                        exportImageLauncher.launch("DH01_image_${System.currentTimeMillis()}.png")
                    }
                }
            } else {
                pendingImageExportUri = msg.generatedImageUri
                exportImageLauncher.launch("DH01_image_${System.currentTimeMillis()}.png")
            }
        } else {
            pendingTextExport = msg.text
            exportTextLauncher.launch("DH01_assistant_${System.currentTimeMillis()}.txt")
        }
    }

    val tabLabels = remember(language) {
        when (language) {
            AppLanguage.HAUSA -> listOf("Hira", "Tarihi", "Laburare", "Plugins")
            AppLanguage.ARABIC -> listOf("محادثة", "السجل", "المكتبة", "الإضافات")
            AppLanguage.ENGLISH -> listOf("Chat", "History", "Library", "Plugins")
        }
    }

    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    // Fullscreen Preview Dialog for Generated Images
    previewImageUri?.let { uriStr ->
        Dialog(onDismissRequest = { previewImageUri = null }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = uriStr,
                        contentDescription = "Generated image preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewImageUri = null },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                when (language) {
                                    AppLanguage.HAUSA -> "Rufe"
                                    AppLanguage.ARABIC -> "إغلاق"
                                    AppLanguage.ENGLISH -> "Close"
                                }
                            )
                        }
                        Button(
                            onClick = {
                                downloadAssistantMessage(
                                    GeminiChatMessage(id = -1L, isUser = false, text = "", generatedImageUri = uriStr)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dh_preview_download_btn")
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (language) {
                                    AppLanguage.HAUSA -> "Sauke"
                                    AppLanguage.ARABIC -> "تنزيل"
                                    AppLanguage.ENGLISH -> "Download"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Save to Collection Dialog (wired from the ... More menu)
    saveTargetMessage?.let { targetMsg ->
        SaveToCollectionDialog(
            collections = savedCollections,
            itemTitle = targetMsg.text.take(60),
            onCreateAndSave = { name ->
                schoolViewModel.createCollectionAndSave(
                    collectionName = name,
                    postId = 0L,
                    itemType = if (targetMsg.generatedImageUri.isNotBlank()) "AI_IMAGE" else "AI_NOTE",
                    title = targetMsg.text.take(80),
                    refKey = "assistant_${targetMsg.id}"
                )
                saveTargetMessage = null
            },
            onSaveToExisting = { col ->
                schoolViewModel.saveItemToCollection(
                    collection = col,
                    postId = 0L,
                    itemType = if (targetMsg.generatedImageUri.isNotBlank()) "AI_IMAGE" else "AI_NOTE",
                    title = targetMsg.text.take(80),
                    refKey = "assistant_${targetMsg.id}"
                )
                saveTargetMessage = null
            },
            onDismiss = { saveTargetMessage = null }
        )
    }

    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            containerColor = feedColors.cardSurface,
            title = { Text("Clear Chat View?", color = feedColors.titleText, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Za a share hirar da ke kan allo yanzu (za a iya sake buɗe tsofaffi a shafin Tarihi)."
                        AppLanguage.ARABIC -> "سيتم مسح المحادثة الحالية من الشاشة (يمكنك فتح المحادثات السابقة من السجل)."
                        AppLanguage.ENGLISH -> "This clears the current chat view and starts fresh. Saved conversations remain in History."
                    },
                    color = feedColors.bodyText,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearChatDialog = false
                        schoolViewModel.stopSpeaking()
                        speakingMessageId = null
                        geminiViewModel.clearConversation()
                        selectedTab = 0
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) {
                    Text("Cancel", color = feedColors.accentEmeraldText)
                }
            }
        )
    }

    Scaffold(
        containerColor = feedColors.background,
        topBar = {
            DarulTopBar(
                title = strings.menuGeminiAssistant,
                subtitle = if (lowDataMode) "${strings.subGeminiAi} • Low Data" else strings.subGeminiAi,
                onBack = onBack,
                actions = {
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                pendingTextExport = geminiViewModel.exportTranscript()
                                exportTextLauncher.launch("DH01_chat_${System.currentTimeMillis()}.txt")
                            },
                            modifier = Modifier.testTag("dh_assistant_export_chat_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export chat")
                        }
                        IconButton(
                            onClick = { showClearChatDialog = true },
                            modifier = Modifier.testTag("dh_assistant_clear_chat_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat")
                        }
                    }
                    IconButton(
                        onClick = { isAssistantFullscreen = !isAssistantFullscreen },
                        modifier = Modifier.testTag("dh_assistant_fullscreen_toggle")
                    ) {
                        Icon(
                            imageVector = if (isAssistantFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (isAssistantFullscreen) "Exit fullscreen" else "Enter fullscreen",
                            tint = GoldLight
                        )
                    }
                    IconButton(
                        onClick = {
                            schoolViewModel.stopSpeaking()
                            speakingMessageId = null
                            geminiViewModel.startNewSession()
                            selectedTab = 0
                        },
                        modifier = Modifier.testTag("dh_assistant_new_chat_button")
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = "New Chat")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Navigation Tabs: Chat | History | Library | Plugins
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        leadingIcon = {
                            Icon(
                                imageVector = when (idx) {
                                    0 -> Icons.Default.AutoAwesome
                                    1 -> Icons.Default.History
                                    2 -> Icons.Default.FolderOpen
                                    else -> Icons.Default.Extension
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("dh_assistant_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                // 0: Chat Tab
                0 -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("dh_assistant_messages_list"),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(GoldAccent.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, null, tint = GoldLight)
                                        }
                                        Column {
                                            Text(
                                                "${strings.welcomeSalam}, $userName",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite
                                            )
                                            Text(
                                                roleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldLight
                                            )
                                        }
                                    }
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Zaku iya yin Copy & Paste, saurare, Like/Unlike, Saukewa, sake rubutawa, tura fayiloli/bidiyo/hotuna, da ƙirƙirar hotuna."
                                            AppLanguage.ARABIC -> "يمكنك النسخ واللصق، والاستماع، والإعجاب، والتنزيل، وإعادة التوليد، وإرفاق الملفات والفيديو والصور، وإنشاء الصور."
                                            AppLanguage.ENGLISH -> "Copy, listen, like/dislike, download, regenerate, attach files/videos/photos, and generate images inside DH 01."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // System Instruction Presets
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DhAssistantPreset.entries.forEach { preset ->
                                        val isSelected = uiState.activePreset == preset
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { geminiViewModel.selectPreset(preset) },
                                            enabled = !isBusy,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = EmeraldDeep,
                                                selectedLabelColor = GoldLight,
                                                selectedLeadingIconColor = GoldAccent
                                            ),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = when (preset) {
                                                        DhAssistantPreset.GENERAL_DH01 -> Icons.Default.AutoAwesome
                                                        DhAssistantPreset.QURAN_ISLAMIC_STUDIES -> Icons.Default.MenuBook
                                                        DhAssistantPreset.SCHOOL_ADMIN -> Icons.Default.AdminPanelSettings
                                                        DhAssistantPreset.SHAWARMA_QUIZ -> Icons.Default.Quiz
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(preset.label(language), style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("dh_preset_${preset.testKey}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickPrompts.forEachIndexed { idx, qp ->
                                        AssistChip(
                                            onClick = {
                                                if (qp.label.contains("Shawarma", ignoreCase = true) || qp.label.contains("الشاورما")) {
                                                    geminiViewModel.selectPreset(DhAssistantPreset.SHAWARMA_QUIZ)
                                                }
                                                triggerSend(qp.prompt)
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_quick_chip_$idx"),
                                            leadingIcon = { Icon(Icons.Default.Lightbulb, null, tint = GoldDark, modifier = Modifier.size(16.dp)) },
                                            label = { Text(qp.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }

                        items(uiState.messages, key = { it.id }) { msg ->
                            DhAssistantChatBubble(
                                message = msg,
                                language = language,
                                isSpeaking = speakingMessageId == msg.id,
                                isBusy = isBusy,
                                userLabel = when (language) {
                                    AppLanguage.HAUSA -> "Kai"
                                    AppLanguage.ARABIC -> "أنت"
                                    AppLanguage.ENGLISH -> "You"
                                },
                                assistantLabel = strings.menuGeminiAssistant,
                                onToggleSpeak = {
                                    if (speakingMessageId == msg.id) {
                                        schoolViewModel.stopSpeaking()
                                        speakingMessageId = null
                                    } else {
                                        speakingMessageId = msg.id
                                        schoolViewModel.speakGuidedText(msg.text, forceSpeak = true)
                                    }
                                },
                                onLike = { geminiViewModel.setMessageFeedback(msg.id, "LIKED") },
                                onDislike = { geminiViewModel.setMessageFeedback(msg.id, "DISLIKED") },
                                onCopy = { text ->
                                    copyTextToClipboard(context, text)
                                    schoolViewModel.emitMessage(localizedCopiedOrSaved(language, isSaved = false))
                                },
                                onDownload = { downloadAssistantMessage(msg) },
                                onRegenerate = {
                                    schoolViewModel.stopSpeaking()
                                    speakingMessageId = null
                                    geminiViewModel.regenerateMessage(
                                        message = msg,
                                        userName = userName,
                                        userRoleLabel = roleLabel,
                                        schoolIdNo = schoolIdNo,
                                        language = language,
                                        userRole = userRoleEnum,
                                        context = context
                                    )
                                },
                                onShare = { shareTextExternally(context, msg.text) },
                                onSaveToCollection = { saveTargetMessage = msg },
                                onOpenRoute = { route -> onNavigate(route) },
                                onPreviewImage = { uriStr -> previewImageUri = uriStr }
                            )
                        }

                        val loadingState = uiState.requestState as? GeminiRequestState.Loading
                        if (loadingState != null) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.dp, if (loadingState.isImageGen) GoldAccent else BorderWarm)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = if (loadingState.isImageGen) GoldDark else EmeraldDeep
                                        )
                                        Text(
                                            if (loadingState.isImageGen) {
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Ana ƙirƙirar hoto (yana iya ɗaukar daƙiƙa 30–60)..."
                                                    AppLanguage.ARABIC -> "جاري إنشاء الصورة (قد يستغرق 30–60 ثانية)..."
                                                    AppLanguage.ENGLISH -> "Generating image (may take 30–60s)..."
                                                }
                                            } else {
                                                when (language) {
                                                    AppLanguage.HAUSA -> "DH ASSISTANT yana rubuta amsa..."
                                                    AppLanguage.ARABIC -> "جاري إعداد الإجابة..."
                                                    AppLanguage.ENGLISH -> "DH ASSISTANT is preparing a response..."
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }

                        val errorState = uiState.requestState as? GeminiRequestState.Error
                        if (errorState != null) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
                                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(errorState.message, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                                        OutlinedButton(
                                            onClick = { triggerSend(errorState.lastPrompt, overrideImageMode = errorState.wasImageGen) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_retry_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Sake Gwadawa"
                                                    AppLanguage.ARABIC -> "إعادة المحاولة"
                                                    AppLanguage.ENGLISH -> "Retry"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Composer with Multimodal Pickers (Camera, Gallery, File/PDF, Voice) + Stop/Send
                    Surface(
                        color = feedColors.cardSurface,
                        tonalElevation = 4.dp,
                        border = BorderStroke(1.dp, feedColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = imageModeEnabled,
                                    onClick = { imageModeEnabled = !imageModeEnabled },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Ƙirƙiri Hoto"
                                                AppLanguage.ARABIC -> "إنشاء صورة"
                                                AppLanguage.ENGLISH -> "Create Image"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_image_mode_chip")
                                )
                                AssistChip(
                                    onClick = { launchCameraCapture() },
                                    leadingIcon = { Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp), tint = feedColors.accentEmeraldText) },
                                    label = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Kamara"
                                                AppLanguage.ARABIC -> "كاميرا"
                                                AppLanguage.ENGLISH -> "Camera"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_camera_btn")
                                )
                                AssistChip(
                                    onClick = {
                                        mediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp), tint = feedColors.accentEmeraldText) },
                                    label = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Hoto/Bidiyo"
                                                AppLanguage.ARABIC -> "صورة/فيديو"
                                                AppLanguage.ENGLISH -> "Gallery"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_attach_media")
                                )
                                AssistChip(
                                    onClick = { documentPicker.launch(arrayOf("*/*")) },
                                    leadingIcon = { Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp), tint = feedColors.accentEmeraldText) },
                                    label = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Fayil/PDF"
                                                AppLanguage.ARABIC -> "ملف/PDF"
                                                AppLanguage.ENGLISH -> "File/PDF"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_attach_doc")
                                )
                            }

                            pendingAttachment?.let { att ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = feedColors.softEmeraldSurface
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "📎 ${att.displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = feedColors.accentEmeraldText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { pendingAttachment = null }) {
                                            Icon(Icons.Default.Close, "Remove attachment", tint = feedColors.accentEmeraldText, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { launchVoiceInput() },
                                    enabled = !isBusy,
                                    modifier = Modifier.size(48.dp).testTag("dh_assistant_voice_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = "Voice input",
                                        tint = if (isBusy) feedColors.mutedText.copy(alpha = 0.4f) else feedColors.accentEmeraldText
                                    )
                                }
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    placeholder = {
                                        Text(
                                            if (imageModeEnabled) {
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Bayyana hoton da kuke son ƙirƙira..."
                                                    AppLanguage.ARABIC -> "صف الصورة التي تريد إنشاءها..."
                                                    AppLanguage.ENGLISH -> "Describe the image to create..."
                                                }
                                            } else {
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Tambayi DH ASSISTANT..."
                                                    AppLanguage.ARABIC -> "اسأل DH ASSISTANT..."
                                                    AppLanguage.ENGLISH -> "Ask DH ASSISTANT..."
                                                }
                                            }
                                        )
                                    },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f).testTag("dh_assistant_prompt_input")
                                )
                                if (isBusy) {
                                    FilledIconButton(
                                        onClick = { geminiViewModel.stopGenerating() },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = DangerRed,
                                            contentColor = PureWhite
                                        ),
                                        modifier = Modifier.size(48.dp).testTag("dh_assistant_stop_button")
                                    ) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop generating")
                                    }
                                } else {
                                    FilledIconButton(
                                        onClick = { triggerSend(inputText) },
                                        enabled = inputText.isNotBlank() || pendingAttachment != null,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = if (imageModeEnabled) GoldDark else EmeraldDeep,
                                            contentColor = GoldLight
                                        ),
                                        modifier = Modifier.size(48.dp).testTag("dh_assistant_send_button")
                                    ) {
                                        Icon(
                                            if (imageModeEnabled) Icons.Default.AutoAwesome else Icons.AutoMirrored.Filled.Send,
                                            contentDescription = if (imageModeEnabled) "Generate image" else "Send"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1: History Tab
                1 -> {
                    val sessions = uiState.sessions
                    if (sessions.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Default.History,
                                title = when (language) {
                                    AppLanguage.HAUSA -> "Babu Tarihin Hira Tukuna"
                                    AppLanguage.ARABIC -> "لا يوجد سجل محادثات بعد"
                                    AppLanguage.ENGLISH -> "No Chat History Yet"
                                },
                                message = when (language) {
                                    AppLanguage.HAUSA -> "Duk tambayar da aka yi za a adana ta a nan tare da sunan mai yin ta."
                                    AppLanguage.ARABIC -> "سيتم حفظ جميع المحادثات هنا مع اسم صاحبها."
                                    AppLanguage.ENGLISH -> "Every conversation is saved here permanently with author name and date."
                                },
                                actionLabel = tabLabels[0],
                                onAction = { selectedTab = 0 }
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("dh_assistant_history_list"),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isOwner) {
                                item {
                                    StatusPill("Owner View: All Members' Conversations (${sessions.size})", GoldLight, EmeraldDeep)
                                }
                            }
                            items(sessions, key = { it.id }) { session ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            geminiViewModel.loadSession(session.id)
                                            selectedTab = 0
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (session.id == uiState.activeSessionId) EmeraldSoft else PureWhite
                                    ),
                                    border = BorderStroke(1.dp, BorderWarm)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.Chat, null, tint = EmeraldDeep)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(session.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = EmeraldDeep)
                                            Text(
                                                "${session.ownerName} (${session.ownerRole}) • ${dateFormat.format(Date(session.updatedAt))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { geminiViewModel.deleteSession(session.id) }) {
                                            Icon(Icons.Default.DeleteOutline, "Delete session", tint = DangerRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2: Library Tab (Documents, PDFs, Videos, Images & AI Generated Images)
                2 -> {
                    val visibleLib = if (isOwner) libraryItems else libraryItems.filter { it.ownerUserId == ownerUserKey }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { documentPicker.launch(arrayOf("application/pdf", "text/*", "application/msword", "*/*")) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dh_library_upload_doc"),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Doc / PDF")
                            }
                            OutlinedButton(
                                onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dh_library_upload_media"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Icon(Icons.Default.VideoLibrary, null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Media", color = EmeraldDeep)
                            }
                        }
                        if (visibleLib.isEmpty()) {
                            Box(Modifier.fillMaxSize().padding(16.dp)) {
                                EmptyStatePanel(
                                    icon = Icons.Default.FolderOpen,
                                    title = "DH Assistant Library",
                                    message = "Upload PDFs, guides, photos, or videos here — or generate AI images in Chat — so they stay saved permanently."
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(visibleLib, key = { it.id }) { item ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                                        border = BorderStroke(1.dp, BorderWarm)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (item.itemType == "IMAGE" && item.fileUri.isNotBlank()) {
                                                AsyncImage(
                                                    model = item.fileUri,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { previewImageUri = item.fileUri }
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = when (item.itemType) {
                                                        "VIDEO" -> Icons.Default.SmartDisplay
                                                        "IMAGE" -> Icons.Default.Image
                                                        else -> Icons.Default.Description
                                                    },
                                                    contentDescription = null,
                                                    tint = GoldDark
                                                )
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${item.itemType} • ${item.ownerName}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                            }
                                            IconButton(onClick = {
                                                pendingAttachment = PersistentMediaHelper.CopiedMedia(item.fileUri, item.fileName, item.mimeType)
                                                selectedTab = 0
                                            }) {
                                                Icon(Icons.AutoMirrored.Filled.Send, "Use in Chat", tint = EmeraldDeep)
                                            }
                                            IconButton(onClick = {
                                                scope.launch { schoolViewModel.schoolRepository().deleteAssistantLibraryItem(item.id) }
                                            }) {
                                                Icon(Icons.Default.DeleteOutline, "Delete file", tint = DangerRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3: Role-Gated Plugins Tab
                3 -> {
                    val plugins = remember(userRoleEnum, language) {
                        GeminiAssistantViewModel.pluginsForRole(userRoleEnum, language)
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("dh_assistant_plugins_list"),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            StatusPill(
                                when (language) {
                                    AppLanguage.HAUSA -> "Plugins na Matsayinku: $roleLabel"
                                    AppLanguage.ARABIC -> "الإضافات المخصصة لدورك: $roleLabel"
                                    AppLanguage.ENGLISH -> "Role-Gated Plugins for: $roleLabel"
                                },
                                GoldLight,
                                EmeraldDeep
                            )
                        }
                        items(plugins, key = { it.id }) { plugin ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (plugin.route.isNotBlank()) onNavigate(plugin.route)
                                        else if (plugin.prompt.isNotBlank()) triggerSend(plugin.prompt)
                                    }
                                    .testTag("dh_plugin_${plugin.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Extension, null, tint = EmeraldDeep)
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(plugin.title, style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                        Text(plugin.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldDark)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DhAssistantChatBubble(
    message: GeminiChatMessage,
    language: AppLanguage,
    isSpeaking: Boolean,
    isBusy: Boolean,
    userLabel: String,
    assistantLabel: String,
    onToggleSpeak: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onCopy: (String) -> Unit,
    onDownload: () -> Unit,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    onSaveToCollection: () -> Unit,
    onOpenRoute: (String) -> Unit,
    onPreviewImage: (String) -> Unit
) {
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser) EmeraldDeep else PureWhite
            ),
            border = if (message.isUser) null else BorderStroke(1.dp, BorderWarm)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (message.isUser) Icons.Default.Person else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (message.isUser) GoldLight else EmeraldMedium,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (message.isUser) userLabel else assistantLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (message.isUser) GoldLight else EmeraldDeep
                        )
                    }
                    // Copy icon on user messages (assistant messages use the ChatGPT/Gemini bottom action bar below)
                    if (message.isUser) {
                        IconButton(
                            onClick = { onCopy(message.text) },
                            modifier = Modifier.testTag("dh_assistant_copy_msg_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy prompt",
                                tint = GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (message.attachmentName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (message.isUser) PureWhite.copy(alpha = 0.16f) else EmeraldSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (message.attachmentType == "IMAGE" && message.attachmentUri.isNotBlank()) {
                                AsyncImage(
                                    model = message.attachmentUri,
                                    contentDescription = message.attachmentName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onPreviewImage(message.attachmentUri) }
                                )
                            }
                            Text(
                                text = "📎 ${message.attachmentName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.isUser) PureWhite else EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!message.isUser && message.generatedImageUri.isNotBlank()) {
                    AsyncImage(
                        model = message.generatedImageUri,
                        contentDescription = message.sourcePrompt.ifBlank { "Generated image" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 300.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPreviewImage(message.generatedImageUri) }
                            .testTag("dh_assistant_generated_img_${message.id}")
                    )
                }

                if (message.text.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (message.isUser) PureWhite else InkPrimary
                        )
                    }
                }

                if (!message.isUser && message.suggestedRoute.isNotBlank() && message.suggestedRouteLabel.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenRoute(message.suggestedRoute) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dh_assistant_route_link_${message.id}"),
                        border = BorderStroke(1.dp, EmeraldDeep)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(message.suggestedRouteLabel, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ChatGPT / Gemini-style 7-action bottom toolbar underneath each completed DH ASSISTANT reply:
        // 1. Speeching  2. Liking  3. Unliking  4. Copying  5. Downloading  6. Regenerating  7. ... More
        if (!message.isUser && !message.isStreaming) {
            Row(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .horizontalScroll(rememberScrollState())
                    .testTag("dh_assistant_action_bar_${message.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Speeching
                IconButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier.testTag("dh_action_speak_${message.id}")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Karanta da murya"
                            AppLanguage.ARABIC -> "قراءة صوتية"
                            AppLanguage.ENGLISH -> "Read aloud"
                        },
                        tint = if (isSpeaking) EmeraldDeep else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 2. Liking
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.testTag("dh_action_like_${message.id}")
                ) {
                    Icon(
                        imageVector = if (message.feedbackState == "LIKED") Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Ya yi kyau"
                            AppLanguage.ARABIC -> "أعجبني"
                            AppLanguage.ENGLISH -> "Like"
                        },
                        tint = if (message.feedbackState == "LIKED") EmeraldDeep else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 3. Unliking
                IconButton(
                    onClick = onDislike,
                    modifier = Modifier.testTag("dh_action_dislike_${message.id}")
                ) {
                    Icon(
                        imageVector = if (message.feedbackState == "DISLIKED") Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Bai yi kyau ba"
                            AppLanguage.ARABIC -> "لم يعجبني"
                            AppLanguage.ENGLISH -> "Dislike"
                        },
                        tint = if (message.feedbackState == "DISLIKED") DangerRed else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 4. Copying
                IconButton(
                    onClick = { onCopy(message.text) },
                    modifier = Modifier.testTag("dh_action_copy_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Kwafa"
                            AppLanguage.ARABIC -> "نسخ"
                            AppLanguage.ENGLISH -> "Copy"
                        },
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 5. Downloading
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("dh_action_download_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Sauke"
                            AppLanguage.ARABIC -> "تنزيل"
                            AppLanguage.ENGLISH -> "Download"
                        },
                        tint = if (message.generatedImageUri.isNotBlank()) EmeraldDeep else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 6. Regenerating
                IconButton(
                    onClick = onRegenerate,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("dh_action_regenerate_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Sake samarwa"
                            AppLanguage.ARABIC -> "إعادة التوليد"
                            AppLanguage.ENGLISH -> "Regenerate"
                        },
                        tint = if (isBusy) InkMuted.copy(alpha = 0.4f) else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // 7. ... More
                Box {
                    IconButton(
                        onClick = { moreMenuExpanded = true },
                        modifier = Modifier.testTag("dh_action_more_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = when (language) {
                                AppLanguage.HAUSA -> "Ƙarin zaɓi"
                                AppLanguage.ARABIC -> "المزيد"
                                AppLanguage.ENGLISH -> "More options"
                            },
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Share, null, tint = EmeraldDeep) },
                            text = {
                                Text(
                                    when (language) {
                                        AppLanguage.HAUSA -> "Raba (Share)"
                                        AppLanguage.ARABIC -> "مشاركة"
                                        AppLanguage.ENGLISH -> "Share"
                                    }
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, tint = GoldDark) },
                            text = {
                                Text(
                                    when (language) {
                                        AppLanguage.HAUSA -> "Ajiye a Tarin Ajiya"
                                        AppLanguage.ARABIC -> "حفظ في مجموعة"
                                        AppLanguage.ENGLISH -> "Save to Collection"
                                    }
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onSaveToCollection()
                            }
                        )
                        if (message.sourcePrompt.isNotBlank()) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = InkMuted) },
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Kwafa Tambayar Asali"
                                            AppLanguage.ARABIC -> "نسخ السؤال الأصلي"
                                            AppLanguage.ENGLISH -> "Copy Original Prompt"
                                        }
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onCopy(message.sourcePrompt)
                                }
                            )
                        }
                        if (message.suggestedRoute.isNotBlank() && message.suggestedRouteLabel.isNotBlank()) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = EmeraldDeep) },
                                text = { Text(message.suggestedRouteLabel) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenRoute(message.suggestedRoute)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun localizedCopiedOrSaved(language: AppLanguage, isSaved: Boolean): String = if (isSaved) {
    when (language) {
        AppLanguage.HAUSA -> "An adana fayil ɗin cikin nasara."
        AppLanguage.ARABIC -> "تم حفظ الملف بنجاح."
        AppLanguage.ENGLISH -> "Saved successfully."
    }
} else {
    when (language) {
        AppLanguage.HAUSA -> "An kwafa rubutun."
        AppLanguage.ARABIC -> "تم نسخ النص."
        AppLanguage.ENGLISH -> "Copied to clipboard."
    }
}

private fun localizedExportFailed(language: AppLanguage): String = when (language) {
    AppLanguage.HAUSA -> "Ba a iya adana fayil ɗin ba."
    AppLanguage.ARABIC -> "تعذر حفظ الملف."
    AppLanguage.ENGLISH -> "Could not save file."
}
