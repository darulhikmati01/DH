package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PersistentMediaHelper
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.io.File

private data class LiveSessionMeta(
    val status: String,
    val scheduleLabel: String,
    val streamUrl: String
) {
    val isLiveNow: Boolean get() = status.equals("LIVE", ignoreCase = true)
}

private fun parseLiveMeta(raw: String): LiveSessionMeta {
    val parts = raw.split("|", limit = 3)
    return LiveSessionMeta(
        status = parts.getOrNull(0).orEmpty().ifBlank { "SCHEDULED" },
        scheduleLabel = parts.getOrNull(1).orEmpty(),
        streamUrl = parts.getOrNull(2).orEmpty()
    )
}

@Composable
fun LiveClassHubScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val allComments by viewModel.postComments.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()

    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }
    val canHost = isOwner || role?.canReviewStudy() == true || activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) == true

    val liveSessions = remember(posts) {
        posts.filter { it.postType == PostType.LIVE_CLASS.name }
            .sortedByDescending { if (parseLiveMeta(it.eventDateLabel).isLiveNow) Long.MAX_VALUE else it.createdAt }
    }

    var selectedSessionId by remember(liveSessions) {
        mutableStateOf(liveSessions.firstOrNull()?.id ?: 0L)
    }
    val activeSession = liveSessions.firstOrNull { it.id == selectedSessionId } ?: liveSessions.firstOrNull()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Live Sessions, 1 = Live Chat (Voice/Video/Text)

    var showEditor by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var deletingSession by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var togglingLiveTarget by remember { mutableStateOf<Pair<CommunityPostEntity, Boolean>?>(null) }
    var playingVideoUri by remember { mutableStateOf<String?>(null) }
    var deletingComment by remember { mutableStateOf<PostCommentEntity?>(null) }

    // Voice Recording State (Real MediaRecorder + runtime RECORD_AUDIO permission)
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var currentVoiceFile by remember { mutableStateOf<File?>(null) }
    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var playingAudioId by remember { mutableStateOf<Long?>(null) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var chatDraft by remember { mutableStateOf("") }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorderRef?.stop() }
            runCatching { recorderRef?.release() }
            runCatching { playerRef?.release() }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds++
            }
        }
    }

    fun startVoiceRecording() {
        runCatching {
            val outDir = File(context.filesDir, "dh01_media").apply { mkdirs() }
            val outFile = File(outDir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorderRef = recorder
            currentVoiceFile = outFile
            isRecording = true
            permissionNotice = null
        }.onFailure { err ->
            permissionNotice = "Microphone error: ${err.message ?: "Unable to record audio"}"
            isRecording = false
        }
    }

    fun stopVoiceRecording(send: Boolean) {
        val recorder = recorderRef
        val file = currentVoiceFile
        recorderRef = null
        isRecording = false
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        if (send && file != null && file.exists() && file.length() > 0 && activeSession != null) {
            val uriString = Uri.fromFile(file).toString()
            viewModel.sendLiveChatMessage(
                post = activeSession,
                kind = "VOICE",
                text = "Voice note (${recordingSeconds}s)",
                mediaUri = uriString
            )
        } else if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
        currentVoiceFile = null
        recordingSeconds = 0
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
        else permissionNotice = when (language) {
            AppLanguage.HAUSA -> "Ana buƙatar izinin Makurofo (RECORD_AUDIO) don yin sakon murya."
            AppLanguage.ARABIC -> "مطلوب إذن الميكروفون لتسجيل الرسائل الصوتية."
            AppLanguage.ENGLISH -> "Microphone permission is required to record voice notes."
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activeSession != null) {
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = false)
            val finalUri = copied?.fileUri ?: uri.toString()
            viewModel.sendLiveChatMessage(
                post = activeSession,
                kind = "VIDEO",
                text = chatDraft.ifBlank { "Shared a video clip" },
                mediaUri = finalUri
            )
            chatDraft = ""
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        } else {
            permissionNotice = "Camera permission denied — opening Gallery Video Picker instead."
            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }
    }

    fun togglePlayVoice(commentId: Long, uriStr: String) {
        if (playingAudioId == commentId) {
            runCatching { playerRef?.stop() }
            runCatching { playerRef?.release() }
            playerRef = null
            playingAudioId = null
            return
        }
        runCatching { playerRef?.release() }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriStr))
                setOnCompletionListener {
                    playingAudioId = null
                    runCatching { release() }
                    playerRef = null
                }
                prepare()
                start()
            }
            playerRef = mp
            playingAudioId = commentId
        }.onFailure { err ->
            permissionNotice = "Unable to play audio: ${err.message ?: "File unavailable"}"
            playingAudioId = null
        }
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = when (language) {
                    AppLanguage.HAUSA -> "Live Class, Bidiyo da Hira"
                    AppLanguage.ARABIC -> "الفصل المباشر والدردشة الصوتية والمرئية"
                    AppLanguage.ENGLISH -> "Live Class, Video & Chat"
                },
                subtitle = "Text • Voice Notes • Video Clips • Live Links",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (canHost && selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingSession = null
                        showEditor = true
                    },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("create_live_class_fab"),
                    icon = { Icon(Icons.Default.VideoCall, contentDescription = "Schedule Live Class") },
                    text = { Text("New Live Class") }
                )
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 2-Tab Selector: Live Classes / Videos vs Live Chat (Voice + Video + Text)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val tabs = listOf("Live Classes (${liveSessions.size})", "Live Chat (Voice/Video)")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("live_tab_$idx"),
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            permissionNotice?.let { note ->
                Surface(
                    color = GoldLight,
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(note, style = MaterialTheme.typography.bodySmall, color = InkPrimary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { permissionNotice = null }) { Text("OK") }
                    }
                }
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "DARUL HIKAM01 Live Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Join live class streams (Google Meet / YouTube Live / Zoom link), watch recorded class videos, and exchange real voice notes, videos, and text inside Live Chat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    if (liveSessions.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.LiveTv,
                                title = "No Live Classes Scheduled Yet",
                                message = "The School Owner or Teacher can schedule a Live Class with a Google Meet / YouTube Live / Zoom link or class video, plus open live voice & video chat."
                            )
                        }
                    } else {
                        items(liveSessions, key = { it.id }) { session ->
                            val meta = parseLiveMeta(session.eventDateLabel)
                            val msgCount = allComments.count { it.postId == session.id }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(
                                    width = if (meta.isLiveNow) 2.dp else 1.dp,
                                    color = if (meta.isLiveNow) DangerRed else BorderWarm
                                )
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(
                                                text = if (meta.isLiveNow) "● LIVE NOW" else meta.status,
                                                backgroundColor = if (meta.isLiveNow) DangerRed.copy(alpha = 0.14f) else EmeraldSoft,
                                                contentColor = if (meta.isLiveNow) DangerRed else EmeraldDeep
                                            )
                                            StatusPill(session.classTag, GoldLight, GoldDark)
                                        }
                                        if (canHost) {
                                            Row {
                                                IconButton(onClick = {
                                                    editingSession = session
                                                    showEditor = true
                                                }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Live Class", tint = EmeraldDeep)
                                                }
                                                if (isOwner || session.authorName == activeUser?.fullName) {
                                                    IconButton(onClick = { deletingSession = session }) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Live Class", tint = DangerRed)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (session.caption.isNotBlank()) {
                                        Text(session.caption, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    Text(
                                        "Host: ${session.authorName} • ${meta.scheduleLabel.ifBlank { "Scheduled by School" }} • $msgCount chat msg(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldDeep
                                    )
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                selectedSessionId = session.id
                                                selectedTab = 1
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_live_chat_${session.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                        ) {
                                            Icon(Icons.Default.Forum, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Live Chat")
                                        }
                                        if (meta.streamUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        val url = if (meta.streamUrl.startsWith("http")) meta.streamUrl else "https://${meta.streamUrl}"
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }.onFailure {
                                                        permissionNotice = "Invalid or unsupported live stream link."
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Join Video Stream")
                                            }
                                        }
                                        if (session.mediaUri.isNotBlank() && session.mediaType == "VIDEO") {
                                            OutlinedButton(
                                                onClick = { playingVideoUri = session.mediaUri },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.PlayCircle, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Watch Video")
                                            }
                                        }
                                        if (canHost) {
                                            OutlinedButton(
                                                onClick = {
                                                    val nextState = !meta.isLiveNow
                                                    if (confirmBeforeActions) {
                                                        togglingLiveTarget = session to nextState
                                                    } else {
                                                        viewModel.setLiveClassLiveStatus(session, nextState)
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                border = BorderStroke(1.dp, if (meta.isLiveNow) DangerRed else GoldAccent)
                                            ) {
                                                Text(
                                                    if (meta.isLiveNow) "End Live" else "Go Live",
                                                    color = if (meta.isLiveNow) DangerRed else EmeraldDeep
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // LIVE CHAT TAB (TEXT + VOICE NOTES + VIDEO CLIPS)
                if (activeSession == null) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Default.Forum,
                            title = "Select or Create a Live Class",
                            message = "Create a Live Class session first to start real-time text, voice note, and video clip chat."
                        )
                    }
                } else {
                    val roomMessages = allComments.filter { it.postId == activeSession.id }
                    Column(Modifier.fillMaxSize()) {
                        Surface(
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, BorderWarm),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(activeSession.title, style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${roomMessages.size} messages • ${activeSession.classTag}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                TextButton(onClick = { selectedTab = 0 }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Switch Room")
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (roomMessages.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        icon = Icons.Default.Mic,
                                        title = "Start the Live Chat",
                                        message = "Send a text message, record a voice note, or attach a short video clip."
                                    )
                                }
                            } else {
                                items(roomMessages, key = { it.id }) { msg ->
                                    val isMe = msg.authorName == activeUser?.fullName
                                    val isVoice = msg.body.startsWith("[VOICE]")
                                    val isVideo = msg.body.startsWith("[VIDEO]")
                                    val payload = when {
                                        isVoice -> msg.body.removePrefix("[VOICE]")
                                        isVideo -> msg.body.removePrefix("[VIDEO]")
                                        else -> msg.body
                                    }
                                    val uriPart = if (isVoice || isVideo) payload.substringBefore("|") else ""
                                    val textPart = if (isVoice || isVideo) payload.substringAfter("|", "") else payload

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                                    ) {
                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isMe) EmeraldDeep else PureWhite
                                            ),
                                            border = if (isMe) null else BorderStroke(1.dp, BorderWarm),
                                            modifier = Modifier.widthIn(max = 300.dp)
                                        ) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = msg.authorName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMe) GoldLight else EmeraldDeep,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (isOwner || isMe) {
                                                        Icon(
                                                            Icons.Default.DeleteOutline,
                                                            contentDescription = "Delete Message",
                                                            tint = if (isMe) PureWhite.copy(alpha = 0.7f) else DangerRed,
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clickable { deletingComment = msg }
                                                        )
                                                    }
                                                }
                                                when {
                                                    isVoice -> {
                                                        val isPlayingThis = playingAudioId == msg.id
                                                        Surface(
                                                            color = if (isMe) PureWhite.copy(alpha = 0.14f) else EmeraldSoft,
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.clickable { togglePlayVoice(msg.id, uriPart) }
                                                        ) {
                                                            Row(
                                                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    if (isPlayingThis) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                                                                    contentDescription = "Play voice note",
                                                                    tint = if (isMe) GoldLight else EmeraldDeep
                                                                )
                                                                Text(
                                                                    text = textPart.ifBlank { "Voice Note" },
                                                                    color = if (isMe) PureWhite else EmeraldDeep,
                                                                    style = MaterialTheme.typography.bodySmall
                                                                )
                                                            }
                                                        }
                                                    }
                                                    isVideo -> {
                                                        Surface(
                                                            color = if (isMe) PureWhite.copy(alpha = 0.14f) else GoldLight.copy(alpha = 0.55f),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.clickable { playingVideoUri = uriPart }
                                                        ) {
                                                            Row(
                                                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Videocam,
                                                                    contentDescription = "Play video clip",
                                                                    tint = if (isMe) GoldLight else EmeraldDeep
                                                                )
                                                                Text(
                                                                    text = "Watch Video: ${textPart.ifBlank { "Clip" }}",
                                                                    color = if (isMe) PureWhite else InkPrimary,
                                                                    style = MaterialTheme.typography.bodySmall
                                                                )
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        Text(
                                                            text = textPart,
                                                            color = if (isMe) PureWhite else InkPrimary,
                                                            style = MaterialTheme.typography.bodyMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Voice Recording Bar + Composer
                        Surface(
                            color = PureWhite,
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isRecording) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(DangerRed.copy(alpha = 0.1f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(10.dp).clip(CircleShape).background(DangerRed))
                                            Text("Recording voice... ${recordingSeconds}s", color = DangerRed, fontWeight = FontWeight.Bold)
                                        }
                                        Row {
                                            TextButton(onClick = { stopVoiceRecording(send = false) }) { Text("Cancel") }
                                            Button(
                                                onClick = { stopVoiceRecording(send = true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Send Voice") }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isRecording) {
                                                stopVoiceRecording(send = true)
                                            } else {
                                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                if (hasMic) startVoiceRecording()
                                                else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        modifier = Modifier.testTag("live_chat_voice_btn")
                                    ) {
                                        Icon(
                                            if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = "Record Voice Note",
                                            tint = if (isRecording) DangerRed else EmeraldDeep
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                            if (hasCam) {
                                                videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            } else {
                                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        modifier = Modifier.testTag("live_chat_video_btn")
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = "Send Video Clip", tint = EmeraldDeep)
                                    }
                                    OutlinedTextField(
                                        value = chatDraft,
                                        onValueChange = { chatDraft = it },
                                        placeholder = { Text("Message live class...", fontSize = 13.sp) },
                                        modifier = Modifier.weight(1f).testTag("live_chat_input"),
                                        singleLine = true
                                    )
                                    IconButton(
                                        onClick = {
                                            if (chatDraft.isNotBlank()) {
                                                viewModel.sendLiveChatMessage(activeSession, "TEXT", chatDraft)
                                                chatDraft = ""
                                            }
                                        },
                                        modifier = Modifier.testTag("live_chat_send_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Message", tint = EmeraldDeep)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val current = editingSession
        val existingMeta = current?.let { parseLiveMeta(it.eventDateLabel) }
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var desc by remember(current) { mutableStateOf(current?.caption.orEmpty()) }
        var classTag by remember(current) { mutableStateOf(current?.classTag?.ifBlank { "All Classes" } ?: "All Classes") }
        var streamUrl by remember(current) { mutableStateOf(existingMeta?.streamUrl.orEmpty()) }
        var schedule by remember(current) { mutableStateOf(existingMeta?.scheduleLabel.orEmpty()) }
        var goLiveNow by remember(current) { mutableStateOf(existingMeta?.isLiveNow ?: true) }
        var mediaUri by remember(current) { mutableStateOf(current?.mediaUri.orEmpty()) }
        var pendingSave by remember { mutableStateOf(false) }

        val attachVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = false)
                mediaUri = copied?.fileUri ?: uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (current == null) "Schedule Live Class" else "Edit Live Class", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Class / Live Session Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Topic / Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Date & Time (e.g. Thu 8:00 PM / After Maghrib)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("Live Video Link (Meet / YouTube / Zoom)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (classes.isNotEmpty()) {
                        OutlinedTextField(value = classTag, onValueChange = { classTag = it }, label = { Text("Class / Group") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedButton(
                        onClick = { attachVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (mediaUri.isBlank()) "Attach Recorded Video (Optional)" else "Replace Attached Video ✓")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Start Live Immediately", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = goLiveNow, onCheckedChange = { goLiveNow = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            if (confirmBeforeActions) pendingSave = true
                            else {
                                viewModel.createOrUpdateLiveClass(
                                    existing = current,
                                    classTag = classTag.ifBlank { "All Classes" },
                                    title = title,
                                    description = desc,
                                    streamUrl = streamUrl,
                                    mediaUri = mediaUri,
                                    mediaType = if (mediaUri.isNotBlank()) "VIDEO" else if (streamUrl.isNotBlank()) "LIVE_LINK" else "TEXT",
                                    scheduleLabel = schedule,
                                    isLiveNow = goLiveNow
                                )
                                showEditor = false
                                editingSession = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
        )

        if (pendingSave) {
            ConfirmActionDialog(
                title = if (current == null) "Create Live Class?" else "Save Live Class Changes?",
                message = "Save \"$title\" (${if (goLiveNow) "LIVE NOW" else "Scheduled"})?",
                onConfirm = {
                    viewModel.createOrUpdateLiveClass(
                        existing = current,
                        classTag = classTag.ifBlank { "All Classes" },
                        title = title,
                        description = desc,
                        streamUrl = streamUrl,
                        mediaUri = mediaUri,
                        mediaType = if (mediaUri.isNotBlank()) "VIDEO" else if (streamUrl.isNotBlank()) "LIVE_LINK" else "TEXT",
                        scheduleLabel = schedule,
                        isLiveNow = goLiveNow
                    )
                    pendingSave = false
                    showEditor = false
                    editingSession = null
                },
                onDismiss = { pendingSave = false }
            )
        }
    }

    playingVideoUri?.let { uriStr ->
        AlertDialog(
            onDismissRequest = { playingVideoUri = null },
            title = { Text("Class Video Player") },
            text = {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(Uri.parse(uriStr))
                            setOnPreparedListener { start() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            },
            confirmButton = {
                Button(onClick = { playingVideoUri = null }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)) {
                    Text("Close")
                }
            }
        )
    }

    togglingLiveTarget?.let { (session, targetLive) ->
        ConfirmActionDialog(
            title = if (targetLive) "Start Live Class Now?" else "End Live Class?",
            message = if (targetLive) "Mark \"${session.title}\" as LIVE NOW?" else "End live status for \"${session.title}\"?",
            isDestructive = !targetLive,
            onConfirm = {
                viewModel.setLiveClassLiveStatus(session, targetLive)
                togglingLiveTarget = null
            },
            onDismiss = { togglingLiveTarget = null }
        )
    }

    deletingSession?.let { target ->
        ConfirmActionDialog(
            title = "Delete Live Class?",
            message = "Delete \"${target.title}\" and all its chat messages?",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteCommunityPost(target)
                deletingSession = null
            },
            onDismiss = { deletingSession = null }
        )
    }

    deletingComment?.let { target ->
        ConfirmActionDialog(
            title = "Delete Chat Message?",
            message = "Remove this message from Live Chat?",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteLiveChatMessage(target)
                deletingComment = null
            },
            onDismiss = { deletingComment = null }
        )
    }
}
