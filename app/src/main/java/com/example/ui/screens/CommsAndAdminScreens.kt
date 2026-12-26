package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import com.example.ui.screens.settings.titleFor
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.data.remote.CloudUiState
import com.example.data.repository.DeviceTransferHelper
import com.example.ui.SchoolViewModel
import com.example.ui.auth.signOutGoogleAndFirebase
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorBar
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoutes
import android.provider.Settings
import com.example.ui.security.SecurityNotificationHelper
import com.example.ui.sound.DhVoiceCatalog
import com.example.ui.sound.IslamicSoundCue
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnnouncementsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val hiddenKeys by viewModel.hiddenSocialItemKeys.collectAsStateWithLifecycle()
    val interestingKeys by viewModel.interestingSocialItemKeys.collectAsStateWithLifecycle()
    val savedKeys by viewModel.savedSocialItemKeys.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDialog by remember { mutableStateOf(false) }
    var forwardingItem by remember { mutableStateOf<com.example.ui.social.ForwardableItem?>(null) }
    val visibleAnnouncements = remember(announcements, hiddenKeys) {
        announcements.filter { "announcement:${it.id}" !in hiddenKeys }
    }
    val eligibleRecipients = remember(users, activeUser?.id) {
        users.filter { viewModel.isUserAllowedForForwarding(it) }
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = when (language) {
                    AppLanguage.HAUSA -> "Sanarwar Makaranta"
                    AppLanguage.ARABIC -> "إعلانات المدرسة"
                    AppLanguage.ENGLISH -> "School Announcements"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Labarai, Hutu da Koma Karatu"
                    AppLanguage.ARABIC -> "الأخبار والعطلات ومواعيد العودة"
                    AppLanguage.ENGLISH -> "News, Holidays & Resumption"
                },
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_COMMS) == true) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Publish Announcement")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (visibleAnnouncements.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    Icons.Default.Campaign,
                    when (language) {
                        AppLanguage.HAUSA -> "Babu Sanarwa Tukuna"
                        AppLanguage.ARABIC -> "لا توجد إعلانات بعد"
                        AppLanguage.ENGLISH -> "No Announcements Published"
                    },
                    when (language) {
                        AppLanguage.HAUSA -> "Masu gudanarwa na iya wallafa sanarwar makaranta, hutu da ranar komawa."
                        AppLanguage.ARABIC -> "يمكن للإدارة نشر أخبار المدرسة والعطلات ومواعيد العودة."
                        AppLanguage.ENGLISH -> "Administrators can publish school updates, holiday notices, and resumption dates."
                    }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleAnnouncements, key = { it.id }) { ann ->
                    val itemKey = "announcement:${ann.id}"
                    val isInteresting = itemKey in interestingKeys
                    val isSaved = itemKey in savedKeys
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(ann.category, GoldLight, GoldDark)
                                Text(ann.publishedDateLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            if (ann.imageUri.isNotBlank()) {
                                AsyncImage(
                                    model = ann.imageUri,
                                    contentDescription = ann.title,
                                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Text(ann.title, style = MaterialTheme.typography.titleLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            Text(ann.body, style = MaterialTheme.typography.bodyLarge, color = InkPrimary)
                            Text(
                                when (language) {
                                    AppLanguage.HAUSA -> "Daga: ${ann.publishedBy}"
                                    AppLanguage.ARABIC -> "نُشر بواسطة: ${ann.publishedBy}"
                                    AppLanguage.ENGLISH -> "Published by ${ann.publishedBy}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                            HorizontalDivider(color = BorderWarm)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleInterestingSocialItem(itemKey) },
                                    modifier = Modifier.testTag("ann_interesting_${ann.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isInteresting) Icons.Default.Star else Icons.Default.StarOutline,
                                        contentDescription = when (language) {
                                            AppLanguage.HAUSA -> "Mai Ban Sha'awa"
                                            AppLanguage.ARABIC -> "مهم"
                                            AppLanguage.ENGLISH -> "Interesting"
                                        },
                                        tint = if (isInteresting) GoldAccent else EmeraldDeep
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleBookmarkSocialItem(itemKey) },
                                    modifier = Modifier.testTag("ann_save_${ann.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = when (language) {
                                            AppLanguage.HAUSA -> "Ajiye"
                                            AppLanguage.ARABIC -> "حفظ"
                                            AppLanguage.ENGLISH -> "Save"
                                        },
                                        tint = if (isSaved) GoldAccent else EmeraldDeep
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val link = com.example.ui.social.buildItemDeepLink("announcement", ann.id.toString(), ann.title, viewModel.activeDownloadUrl())
                                        copyTextToClipboard(context, link)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(com.example.ui.social.socialFeedbackLabel("copied_link", language))
                                        }
                                    },
                                    modifier = Modifier.testTag("ann_copy_link_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = "Copy Link", tint = GoldDark)
                                }
                                IconButton(
                                    onClick = {
                                        forwardingItem = com.example.ui.social.ForwardableItem(
                                            itemType = "announcement",
                                            itemId = ann.id.toString(),
                                            title = ann.title,
                                            body = ann.body,
                                            author = ann.publishedBy
                                        )
                                    },
                                    modifier = Modifier.testTag("ann_forward_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Forward, contentDescription = "Forward Inside DH 01", tint = EmeraldDeep)
                                }
                                IconButton(
                                    onClick = {
                                        val payload = com.example.ui.social.buildExternalSharePayload(
                                            title = ann.title,
                                            body = ann.body,
                                            author = ann.publishedBy,
                                            itemType = "announcement",
                                            itemId = ann.id.toString(),
                                            language = language,
                                            downloadUrl = viewModel.activeDownloadUrl()
                                        )
                                        shareTextExternally(context, payload)
                                    },
                                    modifier = Modifier.testTag("ann_share_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share Externally", tint = EmeraldDeep)
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.hideSocialItemLocally(itemKey)
                                        scope.launch {
                                            val res = snackbarHostState.showSnackbar(
                                                message = com.example.ui.social.socialFeedbackLabel("hidden_item", language),
                                                actionLabel = com.example.ui.social.socialFeedbackLabel("undo", language),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                viewModel.unhideSocialItemLocally(itemKey)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("ann_hide_${ann.id}")
                                ) {
                                    Icon(Icons.Default.VisibilityOff, contentDescription = "Hide", tint = InkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    forwardingItem?.let { item ->
        com.example.ui.social.ForwardRecipientPickerDialog(
            item = item,
            recipients = eligibleRecipients,
            language = language,
            onSelectRecipient = { recipient ->
                viewModel.forwardItemInsideDh01(item, recipient)
                forwardingItem = null
            },
            onDismiss = { forwardingItem = null }
        )
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Academic Update") }
        var imageUri by remember { mutableStateOf("") }
        var isPinned by remember { mutableStateOf(true) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) imageUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (News / Holiday / Resumption)") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (imageUri.isBlank()) "Attach Image (optional)" else "Image Selected")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin to Top")
                        Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            viewModel.publishAnnouncement(title, body, category, imageUri, isPinned)
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val prefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { DarulTopBar(title = "Notifications", subtitle = "Alerts & Preferences", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.fillMaxWidth().testTag("notification_channels_card")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Delivery Channels Status", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                        ChannelStatusRow("In-App Notifications", "Operational", true)
                        ChannelStatusRow("Push Notifications (FCM)", "Unavailable — Provider Not Configured", false)
                        ChannelStatusRow("SMS Gateway", "Unavailable — Provider Not Configured", false)
                        ChannelStatusRow("Email Delivery", "Unavailable — Provider Not Configured", false)
                        ChannelStatusRow("WhatsApp Business API", "Unavailable — Manual Share Only", false)
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("In-App Alert Preferences", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        PrefRow("Attendance Alerts", prefs.attendanceAlerts) { viewModel.updateNotificationPrefs(prefs.copy(attendanceAlerts = it)) }
                        PrefRow("Fee Reminders & Receipts", prefs.feeReminders) { viewModel.updateNotificationPrefs(prefs.copy(feeReminders = it)) }
                        PrefRow("Examination & Results", prefs.examUpdates) { viewModel.updateNotificationPrefs(prefs.copy(examUpdates = it)) }
                        PrefRow("School Announcements", prefs.announcements) { viewModel.updateNotificationPrefs(prefs.copy(announcements = it)) }
                    }
                }
            }
            if (notifications.isEmpty()) {
                item {
                    EmptyStatePanel(Icons.Default.NotificationsNone, "No Notifications Yet", "Attendance alerts, fee receipts, exam results, and school updates will appear here.")
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.markNotificationRead(n.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.isRead) PureWhite else GoldLight),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(n.category)
                                if (!n.isRead) StatusPill("Unread", EmeraldDeep, PureWhite)
                            }
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.message, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun ChannelStatusRow(channel: String, status: String, operational: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(channel, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, modifier = Modifier.weight(1f).padding(end = 8.dp))
        StatusPill(
            text = status,
            backgroundColor = if (operational) EmeraldSoft else GoldLight,
            contentColor = if (operational) EmeraldDeep else GoldDark
        )
    }
}

@Composable
fun MessagingScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val hiddenKeys by viewModel.hiddenSocialItemKeys.collectAsStateWithLifecycle()
    val savedKeys by viewModel.savedSocialItemKeys.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(0) } // 0: Direct Chat (Hira), 1: Official Notices/Messages
    var chattingMember by remember { mutableStateOf<UserAccountEntity?>(null) }
    var forwardingItem by remember { mutableStateOf<com.example.ui.social.ForwardableItem?>(null) }
    var showCompose by remember { mutableStateOf(false) }

    val myFollowerKey = activeUser?.schoolIdNo?.ifBlank { viewModel.currentUserId } ?: viewModel.currentUserId
    val followedIds = remember(follows, myFollowerKey) {
        follows.filter { it.followerUid == myFollowerKey || it.followerUid == viewModel.currentUserId }
            .map { it.targetId }
            .toSet()
    }
    val myId = activeUser?.schoolIdNo?.ifBlank { activeUser?.email.orEmpty() }?.uppercase().orEmpty()
    val otherMembers = remember(users, activeUser?.id) {
        users.filter { viewModel.isUserAllowedForForwarding(it) }
    }
    val officialMessages = remember(messages, hiddenKeys) {
        messages.filterNot { it.subject.startsWith("CHAT:") || "message:${it.id}" in hiddenKeys }
    }

    Scaffold(
        topBar = { DarulTopBar(title = "Hira & Messaging", subtitle = "Teachers, Students, Parents, Guardians & Admins", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeUser != null) {
                FloatingActionButton(onClick = { showCompose = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Send, contentDescription = "Compose Message")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (activeUser == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Sign In Required", "Sign in to chat or send school messages.")
            }
            return@Scaffold
        }

        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Direct Chat / Hira (${otherMembers.size})") },
                    modifier = Modifier.weight(1f).testTag("messaging_tab_chat")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("School Inbox (${officialMessages.size})") },
                    modifier = Modifier.weight(1f).testTag("messaging_tab_inbox")
                )
            }

            if (selectedTab == 0) {
                if (otherMembers.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(
                            Icons.Default.Forum,
                            "No Registered Members to Chat With Yet",
                            "Once the School Owner registers Teachers, Students, Parents, Guardians, or Admins, you can follow and chat with them directly here."
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(otherMembers, key = { it.id }) { member ->
                            val memberId = member.schoolIdNo.ifBlank { member.email }.uppercase()
                            val targetKey = "MEMBER_$memberId"
                            val isFollowing = targetKey in followedIds
                            val followerCount = follows.count { it.targetId == targetKey }
                            val memberRoleLabel = enumValues<UserRole>().firstOrNull { it.name == member.role }?.label ?: member.role
                            val threadKey = listOf(myId, memberId).sorted().joinToString("|")
                            val chatCount = messages.count { it.subject == "CHAT:$threadKey" }
                            MemberFollowAndChatRow(
                                name = member.fullName,
                                schoolId = memberId,
                                roleLabel = memberRoleLabel,
                                department = member.classOrDepartment,
                                followerCount = followerCount,
                                chatCount = chatCount,
                                isFollowing = isFollowing,
                                onToggleFollow = {
                                    viewModel.toggleFollow(targetKey, member.fullName, memberRoleLabel, "MEMBER")
                                },
                                onOpenChat = { chattingMember = member }
                            )
                        }
                    }
                }
            } else {
                if (officialMessages.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        EmptyStatePanel(Icons.Default.Forum, "No Official Messages Yet", "Tap the send button to send an official message to Teachers, Parents, Guardians, or Administrators.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(officialMessages, key = { it.id }) { m ->
                            val msgKey = "message:${m.id}"
                            val isSaved = msgKey in savedKeys
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(m.subject, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(m.timestampLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    Text("${m.senderName} (${m.senderRole}) → ${m.recipientRole}", color = EmeraldMedium, style = MaterialTheme.typography.labelSmall)
                                    if (m.studentCodeRef.isNotBlank()) Text("ID: ${m.studentCodeRef}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                    Text(m.body, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                    HorizontalDivider(color = BorderWarm)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { viewModel.toggleBookmarkSocialItem(msgKey) }) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "Save Message",
                                                tint = if (isSaved) GoldAccent else EmeraldDeep
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val link = com.example.ui.social.buildItemDeepLink("message", m.id.toString(), m.subject, viewModel.activeDownloadUrl())
                                                copyTextToClipboard(context, link)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(com.example.ui.social.socialFeedbackLabel("copied_link", language))
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = "Copy Link", tint = GoldDark)
                                        }
                                        IconButton(
                                            onClick = {
                                                forwardingItem = com.example.ui.social.ForwardableItem(
                                                    itemType = "message",
                                                    itemId = m.id.toString(),
                                                    title = m.subject,
                                                    body = m.body,
                                                    author = m.senderName
                                                )
                                            },
                                            modifier = Modifier.testTag("msg_forward_${m.id}")
                                        ) {
                                            Icon(Icons.Default.Forward, contentDescription = "Forward Inside DH 01", tint = EmeraldDeep)
                                        }
                                        IconButton(
                                            onClick = {
                                                val payload = com.example.ui.social.buildExternalSharePayload(
                                                    title = m.subject,
                                                    body = m.body,
                                                    author = m.senderName,
                                                    itemType = "message",
                                                    itemId = m.id.toString(),
                                                    language = language,
                                                    downloadUrl = viewModel.activeDownloadUrl()
                                                )
                                                shareTextExternally(context, payload)
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share Externally", tint = EmeraldDeep)
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.hideSocialItemLocally(msgKey)
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = com.example.ui.social.socialFeedbackLabel("hidden_item", language),
                                                        actionLabel = com.example.ui.social.socialFeedbackLabel("undo", language),
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        viewModel.unhideSocialItemLocally(msgKey)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.VisibilityOff, contentDescription = "Hide Message", tint = InkMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    chattingMember?.let { target ->
        DirectMemberChatDialog(
            activeUser = activeUser,
            targetMember = target,
            allMessages = messages,
            onSend = { body -> viewModel.sendDirectChatMessage(target, body) },
            onDismiss = { chattingMember = null }
        )
    }

    forwardingItem?.let { item ->
        com.example.ui.social.ForwardRecipientPickerDialog(
            item = item,
            recipients = otherMembers,
            language = language,
            onSelectRecipient = { recipient ->
                viewModel.forwardItemInsideDh01(item, recipient)
                forwardingItem = null
            },
            onDismiss = { forwardingItem = null }
        )
    }

    if (showCompose) {
        var recipient by remember { mutableStateOf("Administrator") }
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var studentRef by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCompose = false },
            title = { Text("New School Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient (Administrator / Teacher / Parent)") })
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") })
                    OutlinedTextField(value = studentRef, onValueChange = { studentRef = it }, label = { Text("Student ID (optional)") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isNotBlank() && body.isNotBlank()) {
                            viewModel.sendMessage(recipient, subject, body, studentRef)
                            showCompose = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showCompose = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ReportsAnalyticsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val reading by viewModel.readingLogs.collectAsStateWithLifecycle()
    val hifz by viewModel.hifzRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val results by viewModel.examResults.collectAsStateWithLifecycle()

    val attPct = if (attendance.isEmpty()) 0 else (attendance.count { it.status == AttendanceStatus.PRESENT.name } * 100) / attendance.size
    val totalRevenue = payments.sumOf { it.effectiveAmountNgn() }
    val avgExam = if (results.isEmpty()) 0 else results.map { it.score }.average().toInt()

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Reports & Analytics",
                subtitle = "Executive School Summary",
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        PrintHelper.printHtmlDocument(
                            context,
                            "DARUL_HIKAM01_Analytics",
                            """
                            <html><body style="font-family:sans-serif;padding:24px">
                            <h1 style="color:#123d2b">DARUL HIKAM01 — Executive Analytics Report</h1>
                            <ul>
                            <li>Total Enrolled Students: ${students.size}</li>
                            <li>Total Registered Teachers: ${teachers.size}</li>
                            <li>Attendance Rate: $attPct% (${attendance.size} logs)</li>
                            <li>Qur'an Reading Logs: ${reading.size} | Hifz Logs: ${hifz.size}</li>
                            <li>Total Fee Collections: ${formatNaira(totalRevenue)} (${payments.size} receipts)</li>
                            <li>Average Examination Score: $avgExam% (${results.size} entries)</li>
                            </ul></body></html>
                            """.trimIndent()
                        )
                    }) {
                        Icon(Icons.Default.Print, contentDescription = "Print Analytics Report")
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Students", "${students.size}", Icons.Default.School, Modifier.weight(1f))
                    MetricCard("Teachers", "${teachers.size}", Icons.Default.Badge, Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Attendance Rate", "$attPct%", Icons.Default.FactCheck, Modifier.weight(1f), accentColor = SuccessGreen)
                    MetricCard("Collections", formatNaira(totalRevenue), Icons.Default.Payments, Modifier.weight(1f), accentColor = GoldDark)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Reading & Hifz", "${reading.size + hifz.size}", Icons.Default.MenuBook, Modifier.weight(1f))
                    MetricCard("Exam Avg", "$avgExam%", Icons.Default.Grading, Modifier.weight(1f))
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("CSV Data Exports (RFC-4180)", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                        Text(
                            "Export real Student Registry or Fee Payment ledgers as CSV files via Android Share Sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val csv = viewModel.exportStudentsCsv()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_SUBJECT, "DARUL_HIKAM01_Students.csv")
                                        putExtra(Intent.EXTRA_TEXT, csv)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export Students CSV"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reports_export_students_csv_btn"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Students CSV", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val csv = viewModel.exportPaymentsCsv()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_SUBJECT, "DARUL_HIKAM01_Payments.csv")
                                        putExtra(Intent.EXTRA_TEXT, csv)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export Payments CSV"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reports_export_payments_csv_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Payments CSV", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BranchManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Branch Management", subtitle = "Multi-Campus Administration", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_BRANCHES) == true) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.AddBusiness, contentDescription = "Add Branch")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(branches, key = { it.id }) { b ->
                val count = students.count { it.branchId == b.id }
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${b.code} — ${b.name}", style = MaterialTheme.typography.titleMedium)
                            StatusPill("$count Students")
                        }
                        Text("Manager: ${b.managerName} • ${b.phone}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        Text(b.address, style = MaterialTheme.typography.bodyMedium)
                        if (!b.isPrimary && activeUser?.hasPermission(DelegatedPermission.MANAGE_BRANCHES) == true) {
                            TextButton(onClick = { viewModel.deleteSecondaryBranch(b) }) {
                                Text("Remove Branch", color = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var manager by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add School Branch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Branch Code (e.g. DH-NORTH)") })
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Branch Name") })
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") })
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("Branch Administrator") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addBranch(code, name, address, phone, manager)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Create Branch") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AuditBackupScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val lastBackup by viewModel.lastBackupLabel.collectAsStateWithLifecycle()
    val cloudBackupsState by viewModel.cloudBackupsState.collectAsStateWithLifecycle()
    val cloudStudentsState by viewModel.cloudStudentsState.collectAsStateWithLifecycle()
    val cloudPaymentsState by viewModel.cloudPaymentsState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val supabaseHealth by viewModel.supabaseHealthStatus.collectAsStateWithLifecycle()
    val offlineQueue by viewModel.offlineSyncQueue.collectAsStateWithLifecycle()
    val approvedDevices by viewModel.approvedDevices.collectAsStateWithLifecycle()
    val activeTransferCode by viewModel.activeTransferCode.collectAsStateWithLifecycle()
    val activeTransferExpiresAt by viewModel.activeTransferExpiresAtMillis.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val supabaseStatus = viewModel.supabaseConfigStatus

    LaunchedEffect(activeUser?.id) {
        if (activeUser != null) viewModel.registerCurrentDeviceHeartbeat()
    }

    val pendingCount = offlineQueue.count { it.status == "PENDING" || it.status == "FAILED" }
    val conflictCount = offlineQueue.count { it.status == "CONFLICT" }
    val syncedCount = offlineQueue.count { it.status == "SYNCED" }
    val activeQueueItems = offlineQueue.filter { it.status != "SYNCED" }

    Scaffold(
        topBar = { DarulTopBar(title = "Database Backup & Audit", subtitle = "Supabase RLS, Offline Queue & Logs", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (activeUser?.hasPermission(DelegatedPermission.MANAGE_SETTINGS) != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Owner Access Required", "Audit logs and database backups are protected by the School Owner.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.5.dp, if (isOnline) EmeraldDeep else DangerRed),
                    modifier = Modifier.fillMaxWidth().testTag("supabase_sync_status_card")
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Supabase PostgreSQL (RLS) & Offline Queue", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = if (isOnline) "Online" else "Offline",
                                backgroundColor = if (isOnline) EmeraldSoft else DangerRed.copy(alpha = 0.12f),
                                contentColor = if (isOnline) EmeraldDeep else DangerRed
                            )
                        }
                        StatusPill(
                            text = supabaseStatus.statusSummary,
                            backgroundColor = if (supabaseStatus.isConfigured) EmeraldSoft else GoldLight,
                            contentColor = if (supabaseStatus.isConfigured) EmeraldDeep else GoldDark
                        )
                        Text(supabaseStatus.setupGuidance, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text("Health Check: $supabaseHealth", style = MaterialTheme.typography.labelMedium, color = EmeraldMedium)
                        Text(
                            "Queue Summary — Pending: $pendingCount • Conflicts: $conflictCount • Synced: $syncedCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                        Text(
                            "Safe Offline Policy: Only attendance, Qur'an reading, Hifz, and Muraja'ah queue offline with UUID idempotency. Fee posting & receipts remain strictly online-only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.checkSupabaseHealth() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_supabase_btn"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Text("Test Supabase", maxLines = 1)
                            }
                            Button(
                                onClick = { viewModel.triggerBackgroundSync() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sync_offline_queue_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Text("Sync Queue Now", maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (activeQueueItems.isNotEmpty()) {
                item { SectionHeader("Pending & Conflicted Sync Operations (${activeQueueItems.size})") }
                items(activeQueueItems, key = { it.operationId }) { op ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, if (op.status == "CONFLICT") DangerRed else BorderWarm)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${op.tableName} (${op.entityType})", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                                StatusPill(
                                    text = op.status,
                                    backgroundColor = if (op.status == "CONFLICT") DangerRed.copy(alpha = 0.14f) else GoldLight,
                                    contentColor = if (op.status == "CONFLICT") DangerRed else GoldDark
                                )
                            }
                            Text(op.summaryLabel, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                            Text("Idempotency Key: ${op.operationId.take(12)}…", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            val detailNote = op.serverConflictNote.ifBlank { op.errorMessage }
                            if (detailNote.isNotBlank()) {
                                Text(detailNote, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            }
                            if (op.status == "CONFLICT" || op.status == "FAILED") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.resolveSyncConflict(op, keepServerRecord = true) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Keep Server") }
                                    Button(
                                        onClick = { viewModel.resolveSyncConflict(op, keepServerRecord = false) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                                    ) { Text("Re-Queue Local") }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, GoldAccent)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Firebase Cloud Firestore & Backup", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        Text(lastBackup, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        val cloudStatusText = when (cloudBackupsState) {
                            is CloudUiState.Loading -> "Loading cloud sync status..."
                            is CloudUiState.Error -> "Cloud error: ${(cloudBackupsState as CloudUiState.Error).message}"
                            is CloudUiState.Success -> {
                                val backupsCount = (cloudBackupsState as CloudUiState.Success).data.size
                                val studentsCount = (cloudStudentsState as? CloudUiState.Success)?.data?.size ?: 0
                                val paymentsCount = (cloudPaymentsState as? CloudUiState.Success)?.data?.size ?: 0
                                "Cloud Synced: $studentsCount students • $paymentsCount receipts • $backupsCount snapshots"
                            }
                        }
                        Text(cloudStatusText, style = MaterialTheme.typography.labelLarge, color = EmeraldMedium)
                        Button(
                            onClick = { viewModel.syncAllLocalToCloud() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                        ) {
                            Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Local Records to Cloud")
                        }
                        Button(
                            onClick = {
                                viewModel.generateBackupSnapshot { json ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "DARUL_HIKAM01_Backup.json")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export School Backup JSON"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) {
                            Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate & Export Backup JSON")
                        }
                    }
                }
            }
            if (activeUser?.isSingleOwnerAccount() == true) {
                item {
                    var remainingSeconds by remember(activeTransferExpiresAt) {
                        mutableLongStateOf(((activeTransferExpiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
                    }
                    var isGeneratingTransfer by remember { mutableStateOf(false) }

                    LaunchedEffect(activeTransferCode, activeTransferExpiresAt) {
                        while (!activeTransferCode.isNullOrBlank() && activeTransferExpiresAt > 0L) {
                            val left = ((activeTransferExpiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                            remainingSeconds = left
                            if (left <= 0L) break
                            delay(1000L)
                        }
                    }

                    val mins = remainingSeconds / 60L
                    val secs = remainingSeconds % 60L
                    val countdownText = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
                    val codeActive = !activeTransferCode.isNullOrBlank() && remainingSeconds > 0L

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (codeActive) GoldLight else PureWhite),
                        border = BorderStroke(1.5.dp, if (codeActive) GoldDark else EmeraldDeep),
                        modifier = Modifier.fillMaxWidth().testTag("owner_device_transfer_card")
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PhonelinkSetup, contentDescription = null, tint = EmeraldDeep)
                                    Text(
                                        text = when (language) {
                                            AppLanguage.HAUSA -> "Transfer: Device 1 → Device 2 (Owner kaɗai)"
                                            AppLanguage.ARABIC -> "نقل الجهاز: ١ ← ٢ (للمالك فقط)"
                                            AppLanguage.ENGLISH -> "Transfer Device 1 → Device 2 (Owner only)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                StatusPill(
                                    text = if (codeActive) countdownText else "Owner Only",
                                    backgroundColor = if (codeActive) EmeraldDeep else EmeraldSoft,
                                    contentColor = if (codeActive) PureWhite else EmeraldDeep
                                )
                            }

                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Kamar canza waya a WhatsApp: Ƙirƙiri lambar lambobi 6 a wannan wayar (Device 1). A sabuwar wayar (Device 2), shigar da Owner ID, Password da wannan lambar don canja wuri lafiya. Device 1 zai fita ta atomatik."
                                    AppLanguage.ARABIC -> "مثل تغيير الجهاز في واتساب: أنشئ رمزاً من ٦ أرقام على هذا الجهاز (١). في الجهاز الجديد (٢)، أدخل معرف المالك وكلمة المرور والرمز للنقل بأمان. سيتم تسجيل الخروج من الجهاز ١ تلقائياً."
                                    AppLanguage.ENGLISH -> "Works like WhatsApp Change Device: generate a one-time 6-digit code here (Device 1). On your new phone (Device 2), enter Owner ID, Password, and this code. Device 1 signs out automatically once transferred."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )

                            if (codeActive) {
                                val displayCode = DeviceTransferHelper.formatCodeForDisplay(activeTransferCode.orEmpty())
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.5.dp, EmeraldDeep)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = displayCode,
                                            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 6.sp),
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("owner_transfer_code_text")
                                        )
                                        Text(
                                            text = when (language) {
                                                AppLanguage.HAUSA -> "Yana ƙarewa a cikin $countdownText (amfani sau 1 kaɗai)"
                                                AppLanguage.ARABIC -> "تنتهي الصلاحية خلال $countdownText (استخدام واحد فقط)"
                                                AppLanguage.ENGLISH -> "Expires in $countdownText (single-use code)"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldDark,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val raw = activeTransferCode.orEmpty()
                                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("DH Transfer Code", raw))
                                            viewModel.emitMessage(
                                                when (language) {
                                                    AppLanguage.HAUSA -> "An kwafi lambar transfer."
                                                    AppLanguage.ARABIC -> "تم نسخ رمز النقل."
                                                    AppLanguage.ENGLISH -> "Transfer code copied."
                                                }
                                            )
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_copy_transfer_code_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Kwafi"
                                                AppLanguage.ARABIC -> "نسخ"
                                                AppLanguage.ENGLISH -> "Copy"
                                            }
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.cancelOwnerTransferCode() },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("owner_cancel_transfer_code_btn"),
                                        border = BorderStroke(1.dp, DangerRed)
                                    ) {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Soke"
                                                AppLanguage.ARABIC -> "إلغاء"
                                                AppLanguage.ENGLISH -> "Cancel"
                                            },
                                            color = DangerRed
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (isGeneratingTransfer) return@Button
                                        isGeneratingTransfer = true
                                        viewModel.generateOwnerTransferCode(
                                            onGenerated = { isGeneratingTransfer = false },
                                            onError = { isGeneratingTransfer = false }
                                        )
                                    },
                                    enabled = !isGeneratingTransfer,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_generate_transfer_code_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) {
                                    if (isGeneratingTransfer) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                                    } else {
                                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Ƙirƙiri Transfer Code (Lambobi 6)"
                                            AppLanguage.ARABIC -> "إنشاء رمز النقل (٦ أرقام)"
                                            AppLanguage.ENGLISH -> "Generate 6-Digit Transfer Code"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, BorderWarm),
                    modifier = Modifier.fillMaxWidth().testTag("approved_devices_card")
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tracked Devices & Security Blocking (${approvedDevices.size})", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                        Text(
                            "1 User = 1 Device (including Owner DH-S001). Track phone name, model, location, and block unauthorized devices or fake login attempts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        if (approvedDevices.isEmpty()) {
                            Text("No registered devices recorded yet.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        } else {
                            approvedDevices.forEach { dev ->
                                HorizontalDivider(color = BorderWarm.copy(alpha = 0.6f))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(dev.deviceName, style = MaterialTheme.typography.titleSmall, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                                            Text("${dev.assignedUserId} • ${dev.assignedUserName} (${dev.assignedRole})", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                            Text("Device ID: ${dev.deviceId} • Last Seen: ${dev.lastSeenLabel}", style = MaterialTheme.typography.labelSmall, color = EmeraldMedium)
                                            if (dev.approvedBy.isNotBlank()) {
                                                Text(dev.approvedBy, style = MaterialTheme.typography.labelSmall, color = if (dev.isRevoked) DangerRed else InkMuted)
                                            }
                                        }
                                        val statusText = when {
                                            dev.isRevoked -> "Blocked"
                                            dev.isApproved -> "1st Device"
                                            else -> "Attempt"
                                        }
                                        StatusPill(
                                            text = statusText,
                                            backgroundColor = when {
                                                dev.isRevoked -> DangerRed.copy(alpha = 0.14f)
                                                dev.isApproved -> EmeraldSoft
                                                else -> GoldLight
                                            },
                                            contentColor = when {
                                                dev.isRevoked -> DangerRed
                                                dev.isApproved -> EmeraldDeep
                                                else -> GoldDark
                                            }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!dev.isApproved || dev.isRevoked) {
                                            Button(
                                                onClick = { viewModel.setDeviceApproval(dev, approved = true, revoked = false) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                            ) { Text(if (dev.isRevoked) "Unblock" else "Approve") }
                                        }
                                        if (!dev.isRevoked) {
                                            OutlinedButton(
                                                onClick = { viewModel.setDeviceApproval(dev, approved = false, revoked = true) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                border = BorderStroke(1.dp, DangerRed)
                                            ) { Text("Block Device", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }
                        if (activeUser?.isSingleOwnerAccount() == true) {
                            var showResetAllDevicesConfirm by remember { mutableStateOf(false) }
                            HorizontalDivider(color = BorderWarm)
                            OutlinedButton(
                                onClick = { showResetAllDevicesConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("owner_reset_all_devices_btn"),
                                border = BorderStroke(1.dp, DangerRed)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (language) {
                                        AppLanguage.HAUSA -> "Cire Dukkan Users Daga Dukkan Devices (Reset)"
                                        AppLanguage.ARABIC -> "إزالة جميع المستخدمين من جميع الأجهزة"
                                        AppLanguage.ENGLISH -> "Remove All Users From All Devices"
                                    },
                                    color = DangerRed,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (showResetAllDevicesConfirm) {
                                AlertDialog(
                                    onDismissRequest = { showResetAllDevicesConfirm = false },
                                    title = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Cire Dukkan Users Daga Devices?"
                                                AppLanguage.ARABIC -> "إزالة جميع الأجهزة؟"
                                                AppLanguage.ENGLISH -> "Remove All Users From All Devices?"
                                            },
                                            color = DangerRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    text = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Wannan zai cire dukkan users (har da Owner DH-S001) daga dukkan wayoyi domin kowa ya sake yin rijista a waya 1 ta farko. Ba za a goge bayanan makaranta ko ɗalibai ba."
                                                AppLanguage.ARABIC -> "سيؤدي هذا إلى فك ارتباط جميع المستخدمين (بما في ذلك المالك) من جميع الأجهزة لإعادة التسجيل على جهاز واحد فقط دون حذف بيانات المدرسة."
                                                AppLanguage.ENGLISH -> "This removes all users (including Owner DH-S001) from all bound devices so every account registers cleanly on 1st device only. No school or member records will be deleted."
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                showResetAllDevicesConfirm = false
                                                viewModel.resetAllUsersFromAllDevices()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                            modifier = Modifier.testTag("confirm_reset_all_devices_btn")
                                        ) {
                                            Text(
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Eh, Cire Duka"
                                                    AppLanguage.ARABIC -> "نعم، إزالة الكل"
                                                    AppLanguage.ENGLISH -> "Yes, Reset All"
                                                }
                                            )
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showResetAllDevicesConfirm = false }) {
                                            Text(
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Soke"
                                                    AppLanguage.ARABIC -> "إلغاء"
                                                    AppLanguage.ENGLISH -> "Cancel"
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            item { SectionHeader("System Activity & Security Alerts (${auditLogs.size})") }
            items(auditLogs, key = { it.id }) { log ->
                val isAlert = log.category == "SECURITY_ALERT"
                val hasBlockableDevice = log.details.contains("DevID:") || log.targetRef.contains("[")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isAlert) DangerRed.copy(alpha = 0.06f) else PureWhite),
                    border = BorderStroke(1.dp, if (isAlert) DangerRed.copy(alpha = 0.45f) else BorderWarm)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall, color = if (isAlert) DangerRed else EmeraldDeep, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = log.category,
                                backgroundColor = if (isAlert) DangerRed.copy(alpha = 0.14f) else EmeraldSoft,
                                contentColor = if (isAlert) DangerRed else EmeraldDeep
                            )
                        }
                        Text("${log.targetRef} — ${log.details}", style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("By ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = InkMuted, modifier = Modifier.weight(1f))
                            if (isAlert && hasBlockableDevice) {
                                OutlinedButton(
                                    onClick = { viewModel.blockDeviceFromAuditLog(log) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("block_alert_device_${log.id}"),
                                    border = BorderStroke(1.dp, DangerRed)
                                ) {
                                    Text("Block", color = DangerRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
fun GeneralSettingsScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val extPrefs by viewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val islamicSoundsEnabled by viewModel.islamicSoundsEnabled.collectAsStateWithLifecycle()
    val selectedVoiceIndex by viewModel.selectedVoiceIndex.collectAsStateWithLifecycle()
    val videoAutoPlay by viewModel.videoAutoPlay.collectAsStateWithLifecycle()
    val videoAutoScroll by viewModel.videoAutoScroll.collectAsStateWithLifecycle()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsStateWithLifecycle()
    val ttsPitch by viewModel.ttsPitch.collectAsStateWithLifecycle()
    val ttsAutoSpeak by viewModel.ttsAutoSpeak.collectAsStateWithLifecycle()
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val releaseNotice by viewModel.appReleaseNotice.collectAsStateWithLifecycle()
    val isPreUpdateSyncing by viewModel.isPreUpdateSyncing.collectAsStateWithLifecycle()
    val preUpdateSyncLabel by viewModel.preUpdateSyncLabel.collectAsStateWithLifecycle()
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val allTeachers by viewModel.teachers.collectAsStateWithLifecycle()
    val allStaff by viewModel.staffMembers.collectAsStateWithLifecycle()
    val allStudents by viewModel.students.collectAsStateWithLifecycle()
    val allPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val allAuditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val allDevices by viewModel.approvedDevices.collectAsStateWithLifecycle()

    var currentSection by remember {
        mutableStateOf(com.example.ui.screens.settings.SettingsSection.HOME)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showVoicePickerDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var pendingSaveConfig by remember { mutableStateOf<SchoolConfigEntity?>(null) }
    var pendingOwnerAction by remember { mutableStateOf<String?>(null) }
    var healthRefreshTick by remember { mutableIntStateOf(0) }

    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val canManageSettings = activeUser?.hasPermission(DelegatedPermission.MANAGE_SETTINGS) == true

    val notifAllowed = remember(context, healthRefreshTick) {
        SecurityNotificationHelper.hasNotificationPermission(context)
    }
    val channelBlocked = remember(context, healthRefreshTick) {
        SecurityNotificationHelper.isChannelBlocked(context)
    }
    val ttsReady = remember(healthRefreshTick) { viewModel.isTtsEngineReady() }
    val arabicTtsReady = remember(healthRefreshTick) { viewModel.isArabicTtsAvailable() }
    val cloudSignedIn = remember(healthRefreshTick) {
        runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
    }

    val allCategories = remember(currentLanguage) {
        com.example.ui.screens.settings.buildSettingsCategories(currentLanguage)
    }
    val trimmedQuery = searchQuery.trim().lowercase()
    val filteredCategories = remember(allCategories, trimmedQuery) {
        if (trimmedQuery.isBlank()) allCategories
        else allCategories.filter { cat ->
            cat.title.lowercase().contains(trimmedQuery) ||
                cat.subtitle.lowercase().contains(trimmedQuery) ||
                cat.keywords.lowercase().contains(trimmedQuery)
        }
    }

    androidx.activity.compose.BackHandler(
        enabled = currentSection != com.example.ui.screens.settings.SettingsSection.HOME
    ) {
        currentSection = com.example.ui.screens.settings.SettingsSection.HOME
    }

    val topTitle = if (currentSection == com.example.ui.screens.settings.SettingsSection.HOME) {
        strings.settingsTitle
    } else {
        currentSection.titleFor(currentLanguage)
    }
    val topSubtitle = if (currentSection == com.example.ui.screens.settings.SettingsSection.HOME) {
        "DH 01 • DARUL HIKAM01"
    } else {
        strings.settingsTitle
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = topTitle,
                subtitle = topSubtitle,
                onBack = {
                    if (currentSection != com.example.ui.screens.settings.SettingsSection.HOME) {
                        currentSection = com.example.ui.screens.settings.SettingsSection.HOME
                    } else {
                        onBack()
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        androidx.compose.animation.AnimatedContent(
            targetState = currentSection,
            transitionSpec = {
                androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
            },
            label = "dh01_settings_section_transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { section ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (section) {
                    com.example.ui.screens.settings.SettingsSection.HOME -> {
                        com.example.ui.screens.settings.SettingsSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            language = currentLanguage
                        )

                        if (trimmedQuery.isBlank() && activeUser != null) {
                            val settingsAvatars by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
                            val activeAvatar = com.example.data.repository.UserAvatarCodec.lookupAvatar(
                                avatarsMap = settingsAvatars,
                                schoolIdNo = activeUser?.schoolIdNo.orEmpty(),
                                email = activeUser?.email.orEmpty(),
                                connectedGoogleEmail = activeUser?.connectedGoogleEmail.orEmpty()
                            )
                            com.example.ui.screens.settings.AccountsCenterTopCard(
                                fullName = activeUser?.fullName.orEmpty(),
                                schoolIdNo = activeUser?.schoolIdNo.orEmpty(),
                                roleLabel = role?.let { strings.roleLabel(it) } ?: activeUser?.role.orEmpty(),
                                isOwner = isOwner,
                                language = currentLanguage,
                                avatarDataUrl = activeAvatar,
                                onClick = {
                                    currentSection = com.example.ui.screens.settings.SettingsSection.ACCOUNTS_CENTER
                                }
                            )
                        }

                        if (trimmedQuery.isNotBlank()) {
                            if (filteredCategories.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, BorderWarm),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.HAUSA -> "Ba a sami sakamakon bincike ga \"$searchQuery\" ba."
                                            AppLanguage.ARABIC -> "لا توجد نتائج مطابقة لـ \"$searchQuery\"."
                                            AppLanguage.ENGLISH -> "No settings matched \"$searchQuery\"."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMuted,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                com.example.ui.screens.settings.SettingsGroupCard(
                                    title = when (currentLanguage) {
                                        AppLanguage.HAUSA -> "Sakamakon Bincike"
                                        AppLanguage.ARABIC -> "نتائج البحث"
                                        AppLanguage.ENGLISH -> "Matching Settings"
                                    }
                                ) {
                                    filteredCategories.forEachIndexed { idx, cat ->
                                        com.example.ui.screens.settings.SettingsCategoryRow(
                                            icon = cat.icon,
                                            title = cat.title,
                                            subtitle = cat.subtitle,
                                            badgeBg = cat.badgeBg,
                                            badgeTint = cat.badgeTint,
                                            testTag = cat.testTag,
                                            showDivider = idx < filteredCategories.lastIndex,
                                            onClick = { currentSection = cat.section }
                                        )
                                    }
                                }
                            }
                        } else {
                            // Group 1: Accounts, Privacy, Notifications (WhatsApp / Facebook Core)
                            val coreSections = allCategories.filter {
                                it.section in listOf(
                                    com.example.ui.screens.settings.SettingsSection.PRIVACY_SECURITY,
                                    com.example.ui.screens.settings.SettingsSection.NOTIFICATIONS,
                                    com.example.ui.screens.settings.SettingsSection.LANGUAGE_DISPLAY
                                )
                            }
                            com.example.ui.screens.settings.SettingsGroupCard(
                                title = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Asusu, Sirri da Kama"
                                    AppLanguage.ARABIC -> "الحساب والخصوصية والمظهر"
                                    AppLanguage.ENGLISH -> "Account, Privacy & Display"
                                }
                            ) {
                                coreSections.forEachIndexed { idx, cat ->
                                    val trailing = if (cat.section == com.example.ui.screens.settings.SettingsSection.LANGUAGE_DISPLAY) {
                                        when (currentLanguage) {
                                            AppLanguage.HAUSA -> "HA"
                                            AppLanguage.ARABIC -> "AR"
                                            AppLanguage.ENGLISH -> "EN"
                                        }
                                    } else null
                                    com.example.ui.screens.settings.SettingsCategoryRow(
                                        icon = cat.icon,
                                        title = cat.title,
                                        subtitle = cat.subtitle,
                                        badgeBg = cat.badgeBg,
                                        badgeTint = cat.badgeTint,
                                        trailingText = trailing,
                                        testTag = cat.testTag,
                                        showDivider = idx < coreSections.lastIndex,
                                        onClick = { currentSection = cat.section }
                                    )
                                }
                            }

                            // Group 2: DH 01 Preferences, Storage & Data, All Modules
                            val schoolSections = allCategories.filter {
                                it.section in listOf(
                                    com.example.ui.screens.settings.SettingsSection.SCHOOL_PREFERENCES,
                                    com.example.ui.screens.settings.SettingsSection.STORAGE_DATA,
                                    com.example.ui.screens.settings.SettingsSection.MODULES_DIRECTORY
                                )
                            }
                            com.example.ui.screens.settings.SettingsGroupCard(
                                title = when (currentLanguage) {
                                    AppLanguage.HAUSA -> "Zaɓuɓɓukan DH 01 da Bayanai"
                                    AppLanguage.ARABIC -> "تفضيلات DH 01 والبيانات"
                                    AppLanguage.ENGLISH -> "DH 01 Preferences & Data"
                                }
                            ) {
                                schoolSections.forEachIndexed { idx, cat ->
                                    com.example.ui.screens.settings.SettingsCategoryRow(
                                        icon = cat.icon,
                                        title = cat.title,
                                        subtitle = cat.subtitle,
                                        badgeBg = cat.badgeBg,
                                        badgeTint = cat.badgeTint,
                                        testTag = cat.testTag,
                                        showDivider = idx < schoolSections.lastIndex,
                                        onClick = { currentSection = cat.section }
                                    )
                                }
                                if (isOwner) {
                                    HorizontalDivider(
                                        color = BorderWarm.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(start = 68.dp, end = 14.dp)
                                    )
                                    val ownerMeta = com.example.ui.screens.settings.buildOwnerShortcutMeta(currentLanguage)
                                    com.example.ui.screens.settings.SettingsCategoryRow(
                                        icon = ownerMeta.icon,
                                        title = ownerMeta.title,
                                        subtitle = ownerMeta.subtitle,
                                        badgeBg = ownerMeta.badgeBg,
                                        badgeTint = ownerMeta.badgeTint,
                                        testTag = ownerMeta.testTag,
                                        showDivider = false,
                                        onClick = {
                                            currentSection = com.example.ui.screens.settings.SettingsSection.STORAGE_DATA
                                        }
                                    )
                                }
                            }

                            // Group 3: Help & About
                            val helpCat = allCategories.first {
                                it.section == com.example.ui.screens.settings.SettingsSection.HELP_ABOUT
                            }
                            com.example.ui.screens.settings.SettingsGroupCard {
                                com.example.ui.screens.settings.SettingsCategoryRow(
                                    icon = helpCat.icon,
                                    title = helpCat.title,
                                    subtitle = helpCat.subtitle,
                                    badgeBg = helpCat.badgeBg,
                                    badgeTint = helpCat.badgeTint,
                                    trailingText = "v${com.example.BuildConfig.VERSION_NAME}",
                                    testTag = helpCat.testTag,
                                    showDivider = false,
                                    onClick = { currentSection = helpCat.section }
                                )
                            }

                            // Quick Sign Out row on home hub (keeps settings_sign_out_btn easily accessible)
                            OutlinedButton(
                                onClick = { showSignOutConfirm = true },
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_home_sign_out_btn")
                            ) {
                                Text(strings.signOutLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    com.example.ui.screens.settings.SettingsSection.ACCOUNTS_CENTER -> {
                        com.example.ui.screens.settings.AccountsCenterSubScreen(
                            viewModel = viewModel,
                            activeUser = activeUser,
                            role = role,
                            isOwner = isOwner,
                            allDevices = allDevices,
                            language = currentLanguage,
                            onSignOutClick = { showSignOutConfirm = true }
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.PRIVACY_SECURITY -> {
                        com.example.ui.screens.settings.PrivacySecuritySubScreen(
                            viewModel = viewModel,
                            extPrefs = extPrefs,
                            allDevices = allDevices,
                            language = currentLanguage
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.NOTIFICATIONS -> {
                        com.example.ui.screens.settings.NotificationsSubScreen(
                            viewModel = viewModel,
                            notificationPrefs = notificationPrefs,
                            extPrefs = extPrefs,
                            islamicSoundsEnabled = islamicSoundsEnabled,
                            notifAllowed = notifAllowed,
                            channelBlocked = channelBlocked,
                            ttsReady = ttsReady,
                            arabicTtsReady = arabicTtsReady,
                            language = currentLanguage,
                            onHealthChanged = { healthRefreshTick++ }
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.LANGUAGE_DISPLAY -> {
                        com.example.ui.screens.settings.LanguageDisplaySubScreen(
                            viewModel = viewModel,
                            extPrefs = extPrefs,
                            language = currentLanguage,
                            islamicSoundsEnabled = islamicSoundsEnabled,
                            selectedVoiceIndex = selectedVoiceIndex,
                            ttsSpeechRate = ttsSpeechRate,
                            ttsPitch = ttsPitch,
                            ttsAutoSpeak = ttsAutoSpeak,
                            onOpenVoicePicker = { showVoicePickerDialog = true }
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.SCHOOL_PREFERENCES -> {
                        com.example.ui.screens.settings.SchoolPreferencesSubScreen(
                            viewModel = viewModel,
                            config = config,
                            extPrefs = extPrefs,
                            videoAutoPlay = videoAutoPlay,
                            videoAutoScroll = videoAutoScroll,
                            confirmBeforeActions = confirmBeforeActions,
                            canManageSettings = canManageSettings,
                            language = currentLanguage,
                            onRequestSaveConfig = { updated ->
                                if (confirmBeforeActions) pendingSaveConfig = updated
                                else viewModel.saveSchoolConfig(updated)
                            }
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.STORAGE_DATA -> {
                        com.example.ui.screens.settings.StorageDataSubScreen(
                            viewModel = viewModel,
                            extPrefs = extPrefs,
                            isOwner = isOwner,
                            allUsers = allUsers,
                            allTeachers = allTeachers,
                            allStaff = allStaff,
                            allStudents = allStudents,
                            allPosts = allPosts,
                            allAuditLogs = allAuditLogs,
                            allDevices = allDevices,
                            cloudSignedIn = cloudSignedIn,
                            notifAllowed = notifAllowed,
                            channelBlocked = channelBlocked,
                            ttsReady = ttsReady,
                            arabicTtsReady = arabicTtsReady,
                            isPreUpdateSyncing = isPreUpdateSyncing,
                            preUpdateSyncLabel = preUpdateSyncLabel,
                            confirmBeforeActions = confirmBeforeActions,
                            language = currentLanguage,
                            onNavigate = onNavigate,
                            onRequestOwnerAction = { pendingOwnerAction = it },
                            onHealthChanged = { healthRefreshTick++ }
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.HELP_ABOUT -> {
                        com.example.ui.screens.settings.HelpAboutSubScreen(
                            releaseNotice = releaseNotice,
                            language = currentLanguage,
                            onNavigate = onNavigate
                        )
                    }

                    com.example.ui.screens.settings.SettingsSection.MODULES_DIRECTORY -> {
                        com.example.ui.screens.settings.ModulesDirectorySubScreen(onNavigate = onNavigate)
                    }
                }
            }
        }
    }

    if (showVoicePickerDialog) {
        VoiceProfilePickerDialog(
            selectedIndex = selectedVoiceIndex,
            onSelect = { idx -> viewModel.setSelectedVoiceIndex(idx, preview = true) },
            onDismiss = { showVoicePickerDialog = false }
        )
    }

    if (showSignOutConfirm) {
        LogoutConfirmationDialog(
            confirmTag = "confirm_settings_sign_out_btn",
            onConfirm = {
                showSignOutConfirm = false
                signOutGoogleAndFirebase(
                    credentialManager = credentialManager,
                    scope = scope,
                    onBeforeFirebaseSignOut = { viewModel.prepareSignOut() }
                )
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }

    pendingSaveConfig?.let { targetConfig ->
        ConfirmActionDialog(
            title = when (currentLanguage) {
                AppLanguage.HAUSA -> "Ajiye Saitunan Makaranta?"
                AppLanguage.ARABIC -> "حفظ إعدادات المدرسة؟"
                AppLanguage.ENGLISH -> "Save Official Settings?"
            },
            message = when (currentLanguage) {
                AppLanguage.HAUSA -> "Ka tabbata kana son sabunta saitunan makaranta (${targetConfig.schoolName})?"
                AppLanguage.ARABIC -> "هل أنت متأكد من حفظ تحديثات إعدادات المدرسة؟"
                AppLanguage.ENGLISH -> "Save these updated official school settings for ${targetConfig.schoolName}?"
            },
            confirmTag = "confirm_save_official_settings_btn",
            onConfirm = {
                viewModel.saveSchoolConfig(targetConfig)
                pendingSaveConfig = null
            },
            onDismiss = { pendingSaveConfig = null }
        )
    }

    pendingOwnerAction?.let { actionKey ->
        val (title, msg, isDestructive) = when (actionKey) {
            "push_cloud" -> Triple(
                "Push Local → Cloud?",
                "Upload all current local DH 01 records to Cloud Firestore now?",
                false
            )
            "pull_cloud" -> Triple(
                "Merge Cloud → Local?",
                "Safely merge Cloud records into this device without deleting or downgrading approved users?",
                false
            )
            "repair_defaults" -> Triple(
                "Repair Official Defaults?",
                "Verify and restore missing official school defaults without deleting any user records?",
                false
            )
            "repair_sound" -> Triple(
                "Repair Sound & Notifications?",
                "Restart TTS voice engine, recreate notification channels, and send a test alert?",
                false
            )
            else -> Triple(
                "Clear Pending Login Challenges?",
                "Clear stale pending login challenge prompts only? Registered users and devices stay untouched.",
                true
            )
        }
        ConfirmActionDialog(
            title = title,
            message = msg,
            isDestructive = isDestructive,
            confirmTag = "confirm_owner_action_btn",
            onConfirm = {
                when (actionKey) {
                    "push_cloud" -> viewModel.pushWorkspaceToCloudByOwner()
                    "pull_cloud" -> viewModel.pullAndMergeCloudWorkspaceByOwner()
                    "repair_defaults" -> viewModel.repairOfficialDefaultsByOwner()
                    "repair_sound" -> {
                        viewModel.repairSoundAndNotifications()
                        healthRefreshTick++
                    }
                    "clear_challenges" -> viewModel.clearPendingLoginChallengesByOwner()
                }
                pendingOwnerAction = null
            },
            onDismiss = { pendingOwnerAction = null }
        )
    }
}

@Composable
fun AllModulesDirectoryScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit
) {
    val modules = remember {
        listOf(
            Triple("Documents & Mushaf (Hafs & Warsh)", "In-app Tajweed Qur'an (Hafs & Warsh) & multi-shade documents", AppRoutes.DOCUMENTS_LIBRARY) to Icons.Default.MenuBook,
            Triple("Classrooms (Aji-Aji LMS)", "Class-by-class lessons, student study & teacher review", AppRoutes.CLASSROOMS) to Icons.Default.School,
            Triple("Owner Command Center (/command)", "Full master control: instant add, single & bulk wipe", AppRoutes.OWNER_COMMAND) to Icons.Default.Terminal,
            Triple("Live Class, Video & Chat", "Live video links, voice notes, video clips & chat", AppRoutes.LIVE_CLASS) to Icons.Default.VideoCall,
            Triple("Campus Community", "Student posts, reels, videos, events RSVP & follow", AppRoutes.COMMUNITY) to Icons.Default.DynamicFeed,
            Triple("Darajar Alƙur'ani & Hadisai (40)", "Ayoyi 20 & Hadisai Ingantattu 20 (Daraja da Uƙuba)", AppRoutes.quranGuidance(0)) to Icons.Default.AutoAwesome,
            Triple("School Information", "About DARUL HIKAM01, mission & vision", AppRoutes.SCHOOL_INFO) to Icons.Default.Info,
            Triple("Student Registration", "Owner / delegated student enrollment (DH-000001)", AppRoutes.STUDENT_REGISTRATION) to Icons.Default.PersonAdd,
            Triple("Student Dashboard & Records", "KPIs, search, profiles, promotions & transfers", AppRoutes.STUDENT_DASHBOARD) to Icons.Default.People,
            Triple("Admissions Management", "Review & approve pending applications", AppRoutes.ADMISSIONS) to Icons.Default.AssignmentTurnedIn,
            Triple("Parent Portal", "Verified parent view of linked children", AppRoutes.PARENT_PORTAL) to Icons.Default.FamilyRestroom,
            Triple("Student Portal", "Personal Qur'an progress, attendance & results", AppRoutes.STUDENT_PORTAL) to Icons.Default.AccountCircle,
            Triple("Teacher & Staff Management", "Teachers, staff & departmental records", AppRoutes.TEACHER_MANAGEMENT) to Icons.Default.Badge,
            Triple("Staff Directory", "Departments, roles & responsibilities", AppRoutes.STAFF_MANAGEMENT) to Icons.Default.Work,
            Triple("Owner Member Registration & Permissions", "Register users by ID No & grant 16 granular permissions", AppRoutes.USER_PERMISSIONS) to Icons.Default.AdminPanelSettings,
            Triple("Qur'an Learning Levels", "Rawdah (3) & Darul Hikam (4): Atfalul Hikmah through Darul Hikam", AppRoutes.QURAN_LEVELS) to Icons.Default.MenuBook,
            Triple("Qur'an Reading Tracker", "Surah, Ayah, page, Juz & teacher comments", AppRoutes.QURAN_READING) to Icons.Default.BookmarkAdded,
            Triple("Hifz Tracker", "Memorized Surahs, Ayahs & Juz progress", AppRoutes.QURAN_HIFZ) to Icons.Default.AutoStories,
            Triple("Muraja'ah Revision", "Revision assignments & mistake tracking", AppRoutes.QURAN_MURAJAAH) to Icons.Default.Replay,
            Triple("Khatmul Qur'an", "Completion verification & certificates", AppRoutes.KHATMUL_QURAN) to Icons.Default.WorkspacePremium,
            Triple("Classes & Subjects", "Classes, capacity & examination subjects", AppRoutes.CLASSES) to Icons.Default.Class,
            Triple("Subject Management", "Manage Qur'an & Islamic study subjects", AppRoutes.SUBJECTS) to Icons.Default.Book,
            Triple("Teacher Assignment", "Assign teachers to classes & levels", AppRoutes.TEACHER_ASSIGNMENT) to Icons.Default.AssignmentInd,
            Triple("School Timetable", "Official Fajr, afternoon & weekend schedule", AppRoutes.TIMETABLE) to Icons.Default.Schedule,
            Triple("Daily Attendance", "Present, Absent, Late & Excused marking", AppRoutes.ATTENDANCE_DAILY) to Icons.Default.FactCheck,
            Triple("Attendance Reports", "Percentages, trends & printable summaries", AppRoutes.ATTENDANCE_REPORTS) to Icons.Default.Assessment,
            Triple("School Fees & Finance", "5-tier fees (₦5k/₦1k/₦50k), OPay bank & receipts", AppRoutes.FEES_DASHBOARD) to Icons.Default.Payments,
            Triple("Payment Receipts", "Printable official receipts", AppRoutes.PAYMENT_RECEIPTS) to Icons.Default.ReceiptLong,
            Triple("Examinations & Grading", "Exams, grading scale, results & report cards", AppRoutes.EXAMS) to Icons.Default.Quiz,
            Triple("Certificates", "Official downloadable & printable certificates", AppRoutes.CERTIFICATES) to Icons.Default.Verified,
            Triple("Announcements & Messaging", "School notices, alerts & messaging", AppRoutes.ANNOUNCEMENTS) to Icons.Default.Campaign,
            Triple("School Messaging", "Direct parent, teacher & admin messages", AppRoutes.MESSAGING) to Icons.Default.Forum,
            Triple("Reports & Analytics", "Executive analytics & printable summaries", AppRoutes.REPORTS_ANALYTICS) to Icons.Default.BarChart,
            Triple("School Gallery & Calendar", "Campus photos & Ramadan/Eid dates", AppRoutes.GALLERY) to Icons.Default.PhotoLibrary,
            Triple("School Calendar & Events", "Ramadan, Eid al-Fitr, Eid al-Adha & resumption", AppRoutes.CALENDAR) to Icons.Default.Event,
            Triple("Contact & Support", "Address, phone, email & inquiry form", AppRoutes.CONTACT) to Icons.Default.SupportAgent,
            Triple("Branch Management", "Multiple DARUL HIKAM01 branches", AppRoutes.BRANCHES) to Icons.Default.AccountTree,
            Triple("Audit Logs & Backup", "Activity trail & JSON backup export", AppRoutes.AUDIT_BACKUP) to Icons.Default.Backup,
            Triple("General Settings", "Owner-locked school config, fees & sign out", AppRoutes.GENERAL_SETTINGS) to Icons.Default.Settings
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IslamicHeroHeader(
                title = "All School Modules",
                subtitle = "DARUL HIKAM01 — Complete Centre for Qur'an and Islamic Educations Directory",
                badgeText = "${modules.size + 2} MODULES"
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickModuleCard(
                    title = "GOOGLE Browser",
                    subtitle = "In-App Google Research Browser",
                    icon = Icons.Default.Public,
                    tag = "mod_google",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppRoutes.IN_APP_BROWSER) }
                )
                QuickModuleCard(
                    title = "DH ASSISTANT",
                    subtitle = "In-App School Guide",
                    icon = Icons.Default.AutoAwesome,
                    tag = "mod_help_dh_assistant",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppRoutes.GEMINI_ASSISTANT) }
                )
            }
        }
        items(modules) { (info, icon) ->
            QuickModuleCard(
                title = info.first,
                subtitle = info.second,
                icon = icon,
                tag = "mod_${info.third}",
                onClick = { onNavigate(info.third) }
            )
        }
    }
}
