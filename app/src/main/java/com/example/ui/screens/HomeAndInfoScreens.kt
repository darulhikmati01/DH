package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnnouncementEntity
import com.example.data.model.CalendarEventEntity
import com.example.data.model.ClassLessonEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.DelegatedPermission
import com.example.data.model.GuidanceCategory
import com.example.data.model.OfficialSchoolHierarchy
import com.example.data.model.QuranHadithRepository
import com.example.data.model.UserRole
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface HomeFeedEntry {
    val sortTime: Long
    val stableKey: String
    val searchText: String

    data class PostItem(val post: CommunityPostEntity, override val sortTime: Long) : HomeFeedEntry {
        override val stableKey: String get() = "post_${post.id}"
        override val searchText: String get() = "${post.title} ${post.caption} ${post.authorName} ${post.classTag}"
    }
    data class EventItem(val event: CalendarEventEntity, override val sortTime: Long) : HomeFeedEntry {
        override val stableKey: String get() = "event_${event.id}"
        override val searchText: String get() = "${event.title} ${event.description} ${event.eventType} ${event.dateLabel}"
    }
    data class AssignmentItem(val lesson: ClassLessonEntity, override val sortTime: Long) : HomeFeedEntry {
        override val stableKey: String get() = "lesson_${lesson.id}"
        override val searchText: String get() = "${lesson.title} ${lesson.topicSummary} ${lesson.className} ${lesson.teacherName}"
    }
    data class AnnouncementItem(val announcement: AnnouncementEntity, override val sortTime: Long) : HomeFeedEntry {
        override val stableKey: String get() = "ann_${announcement.id}"
        override val searchText: String get() = "${announcement.title} ${announcement.body} ${announcement.category}"
    }
    data class MessageItem(val message: com.example.data.model.SchoolMessageEntity, override val sortTime: Long) : HomeFeedEntry {
        override val stableKey: String get() = "msg_${message.id}"
        override val searchText: String get() = "${message.senderName} ${message.subject} ${message.body}"
    }
}

@Composable
fun HomeDashboardScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onOpenDailyMenu: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val feedColors = rememberDhFeedColors()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val avatarsMap by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val hiddenSocialKeys by viewModel.hiddenSocialItemKeys.collectAsStateWithLifecycle()
    val interestingSocialKeys by viewModel.interestingSocialItemKeys.collectAsStateWithLifecycle()
    val savedCollectionItems by viewModel.savedCollectionItems.collectAsStateWithLifecycle()
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val homeListState = rememberLazyListState()
    val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val postComments by viewModel.postComments.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val classLessons by viewModel.classLessons.collectAsStateWithLifecycle()
    val savedCollections by viewModel.savedCollections.collectAsStateWithLifecycle()
    val videoAutoPlay by viewModel.videoAutoPlay.collectAsStateWithLifecycle()
    val videoAutoScroll by viewModel.videoAutoScroll.collectAsStateWithLifecycle()
    val extPrefs by viewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val effectiveAutoPlay = videoAutoPlay && !extPrefs.lowDataMode
    val effectiveAutoScroll = videoAutoScroll && !extPrefs.lowDataMode

    var commentingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var editingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var deletingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var forwardingItem by remember { mutableStateOf<com.example.ui.social.ForwardableItem?>(null) }
    var savingItem by remember { mutableStateOf<Triple<Long, String, String>?>(null) }
    var playingPostId by remember { mutableStateOf<Long?>(null) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showGuidanceDialog by remember { mutableStateOf(false) }
    val eligibleRecipients = remember(users, activeUser?.id) {
        users.filter { viewModel.isUserAllowedForForwarding(it) }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val currentAvatar = remember(avatarsMap, activeUser?.schoolIdNo, activeUser?.email, activeUser?.connectedGoogleEmail) {
        if (activeUser == null) "" else com.example.data.repository.UserAvatarCodec.lookupAvatar(
            avatarsMap = avatarsMap,
            schoolIdNo = activeUser?.schoolIdNo.orEmpty(),
            email = activeUser?.email.orEmpty(),
            connectedGoogleEmail = activeUser?.connectedGoogleEmail.orEmpty()
        )
    }
    val savedPostIds = remember(savedCollectionItems) {
        savedCollectionItems.filter { it.postId > 0L }.map { it.postId }.toSet()
    }
    val savedCountByPostId = remember(savedCollectionItems) {
        savedCollectionItems.filter { it.postId > 0L }.groupingBy { it.postId }.eachCount()
    }

    val myFollowerKey = activeUser?.schoolIdNo?.ifBlank { viewModel.currentUserId } ?: viewModel.currentUserId
    val followedIds = remember(follows, myFollowerKey) {
        follows.filter { it.followerUid == myFollowerKey || it.followerUid == viewModel.currentUserId }
            .map { it.targetId }
            .toSet()
    }

    val unifiedFeed = remember(communityPosts, calendarEvents, classLessons, announcements, messages, searchQuery, hiddenSocialKeys) {
        val visiblePosts = communityPosts.filter {
            it.feedbackState != "HIDDEN" &&
                it.feedbackState != "NOT_INTERESTED" &&
                "post:${it.id}" !in hiddenSocialKeys
        }
        val q = searchQuery.trim().lowercase()
        val allEntries = buildList {
            visiblePosts.forEach { add(HomeFeedEntry.PostItem(it, it.createdAt)) }
            classLessons.forEach { add(HomeFeedEntry.AssignmentItem(it, it.createdAt)) }
            announcements.filter { "announcement:${it.id}" !in hiddenSocialKeys }.forEach {
                add(HomeFeedEntry.AnnouncementItem(it, it.createdAt))
            }
            messages.filter { !it.subject.startsWith("CHAT:") && "message:${it.id}" !in hiddenSocialKeys }.take(8).forEach {
                add(HomeFeedEntry.MessageItem(it, it.createdAt))
            }
            calendarEvents.forEach { add(HomeFeedEntry.EventItem(it, it.id)) }
        }
        val filtered = if (q.isBlank()) allEntries else allEntries.filter { it.searchText.lowercase().contains(q) }
        filtered.sortedByDescending { it.sortTime }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(feedColors.background)
    ) {
        // 1. WhatsApp + Facebook Hybrid Top App Bar
        DhHomeHybridTopBar(
            schoolTitle = strings.appTitle,
            subtitle = activeUser?.let {
                "${strings.welcomeSalam}, ${it.fullName}"
            } ?: config.organizationName,
            unreadCount = unreadCount,
            avatarDataUrl = currentAvatar,
            userFullName = activeUser?.fullName.orEmpty(),
            isOwner = isOwner,
            language = language,
            searchActive = searchActive,
            searchQuery = searchQuery,
            onSearchToggle = {
                searchActive = !searchActive
                if (!searchActive) searchQuery = ""
            },
            onSearchQueryChange = { searchQuery = it },
            onOpenMenu = onOpenDailyMenu,
            onOpenNotifications = { onNavigate(AppRoutes.NOTIFICATIONS) },
            onOpenProfile = { onNavigate(AppRoutes.GENERAL_SETTINGS) }
        )

        LazyColumn(
            state = homeListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2. Quick Actions Strip (Horizontal Scroll)
            item(key = "home_quick_actions") {
                DhQuickActionsStrip(
                    language = language,
                    onNavigate = onNavigate
                )
            }

            // 3. "Today's Highlights" / Status Card (WhatsApp Status-style)
            item(key = "home_highlights") {
                DhTodaysHighlightsRow(
                    language = language,
                    isOwner = isOwner,
                    announcements = announcements,
                    calendarEvents = calendarEvents,
                    onOpenGuidance = { showGuidanceDialog = true },
                    onOpenAnnouncements = { onNavigate(AppRoutes.ANNOUNCEMENTS) },
                    onOpenCalendar = { onNavigate(AppRoutes.CALENDAR) },
                    onOpenOwnerCommand = { onNavigate(AppRoutes.OWNER_COMMAND) }
                )
            }

            // Owner Command shortcut card (Owner-only)
            if (isOwner) {
                item(key = "home_owner_cmd_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldDeep,
                        border = BorderStroke(1.5.dp, GoldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("home_owner_command_btn")
                            .clickable { onNavigate(AppRoutes.OWNER_COMMAND) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GoldAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = "Owner Command Center", tint = GoldAccent)
                            }
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Cibiyar Umarnin @Darul Hikam 01"
                                            AppLanguage.ARABIC -> "مركز أوامر @Darul Hikam 01"
                                            AppLanguage.ENGLISH -> "Owner Command (@Darul Hikam 01)"
                                        },
                                        color = PureWhite,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    when (language) {
                                        AppLanguage.HAUSA -> "Sarrafa masu amfani, na'urori, da bayanai nan take"
                                        AppLanguage.ARABIC -> "إدارة المستخدمين والأجهزة والسجلات فوراً"
                                        AppLanguage.ENGLISH -> "Manage users, devices, approvals & records"
                                    },
                                    color = GoldLight,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GoldLight)
                        }
                    }
                }
            }

            // Compact School Stats Strip
            item(key = "home_stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactStatPill(
                        icon = Icons.Default.School,
                        value = "${students.size}",
                        label = strings.metricStudents,
                        modifier = Modifier.weight(1f).testTag("home_stat_students"),
                        onClick = { onNavigate(AppRoutes.STUDENT_DASHBOARD) }
                    )
                    CompactStatPill(
                        icon = Icons.Default.MenuBook,
                        value = "${levels.size}",
                        label = strings.metricLevels,
                        modifier = Modifier.weight(1f).testTag("home_stat_levels"),
                        onClick = { onNavigate(AppRoutes.QURAN_LEVELS) }
                    )
                    CompactStatPill(
                        icon = Icons.Default.Badge,
                        value = "${teachers.size}",
                        label = strings.metricTeachers,
                        modifier = Modifier.weight(1f).testTag("home_stat_teachers"),
                        onClick = { onNavigate(AppRoutes.TEACHER_MANAGEMENT) }
                    )
                    CompactStatPill(
                        icon = Icons.Default.Class,
                        value = "${classes.size}",
                        label = strings.metricClasses,
                        modifier = Modifier.weight(1f).testTag("home_stat_classes"),
                        onClick = { onNavigate(AppRoutes.CLASSROOMS) }
                    )
                }
            }

            // Section header + Community shortcut + Auto-play / Low Data indicator
            item(key = "home_feed_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Ayyukan Kwanan Nan"
                                AppLanguage.ARABIC -> "آخر الأنشطة والتحديثات"
                                AppLanguage.ENGLISH -> "Recent Activity"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = feedColors.titleText
                        )
                        Text(
                            text = if (extPrefs.lowDataMode) {
                                when (language) {
                                    AppLanguage.HAUSA -> "Sanarwa • Saƙo • Darussa (Low Data)"
                                    AppLanguage.ARABIC -> "إعلانات • رسائل • دروس (توفير البيانات)"
                                    AppLanguage.ENGLISH -> "Announcements • Messages • Updates (Low Data)"
                                }
                            } else {
                                when (language) {
                                    AppLanguage.HAUSA -> "Sanarwa • Saƙonni • Darussa • Posts"
                                    AppLanguage.ARABIC -> "الإعلانات • الرسائل • الدروس • المنشورات"
                                    AppLanguage.ENGLISH -> "Announcements • Messages • Class Updates"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = feedColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { onNavigate(AppRoutes.COMMUNITY) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home_open_composer_btn"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldDeep,
                            contentColor = GoldLight
                        )
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Saka Post"
                                AppLanguage.ARABIC -> "نشر"
                                AppLanguage.ENGLISH -> "Post"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. Recent Activity Feed Cards (announcements, messages, class updates, posts, events)
            if (unifiedFeed.isEmpty()) {
                item(key = "home_feed_empty") {
                    EmptyStatePanel(
                        icon = Icons.Default.DynamicFeed,
                        title = if (searchQuery.isNotBlank()) {
                            when (language) {
                                AppLanguage.HAUSA -> "Babu Sakamako"
                                AppLanguage.ARABIC -> "لا توجد نتائج"
                                AppLanguage.ENGLISH -> "No Matching Updates"
                            }
                        } else {
                            when (language) {
                                AppLanguage.HAUSA -> "Babu Sabon Post ko Saƙo Tukuna"
                                AppLanguage.ARABIC -> "لا توجد منشورات أو رسائل بعد"
                                AppLanguage.ENGLISH -> "No Recent Activity Yet"
                            }
                        },
                        message = when (language) {
                            AppLanguage.HAUSA -> "Buɗe sashin Community don raba sanarwa, hoto, ko bidiyo tare da ɗalibai da malamai."
                            AppLanguage.ARABIC -> "افتح المجتمع لمشاركة الإعلانات والصور ومقاطع الفيديو."
                            AppLanguage.ENGLISH -> "Open Community to share updates, photos, or reels with classmates and teachers."
                        },
                        actionLabel = strings.navCommunity,
                        onAction = { onNavigate(AppRoutes.COMMUNITY) }
                    )
                }
            } else {
                itemsIndexed(unifiedFeed, key = { _, entry -> entry.stableKey }) { idx, entry ->
                    when (entry) {
                        is HomeFeedEntry.PostItem -> {
                            val post = entry.post
                            val authorKey = "USER_${post.authorUid.ifBlank { post.authorName }}"
                            val isFollowingAuthor = authorKey in followedIds
                            val postCommentCount = postComments.count { it.postId == post.id }.coerceAtLeast(post.commentsCount)
                            val authorAvatar = com.example.data.repository.UserAvatarCodec.lookupAvatar(
                                avatarsMap = avatarsMap,
                                schoolIdNo = post.authorUid,
                                email = "",
                                connectedGoogleEmail = ""
                            )
                            CommunityPostCard(
                                post = post,
                                authorAvatarDataUrl = authorAvatar,
                                commentCount = postCommentCount,
                                savedCount = savedCountByPostId[post.id] ?: 0,
                                isSavedByMe = post.id in savedPostIds,
                                lowDataMode = extPrefs.lowDataMode,
                                isFollowingAuthor = isFollowingAuthor,
                                isOwnPost = post.authorUid == viewModel.currentUserId,
                                isPlayingVideo = playingPostId == post.id,
                                autoPlayEnabled = effectiveAutoPlay,
                                autoScrollEnabled = effectiveAutoScroll,
                                onToggleAutoPlay = { viewModel.setVideoAutoPlay(it) },
                                onToggleAutoScroll = { viewModel.setVideoAutoScroll(it) },
                                onVideoCompleted = {
                                    if (effectiveAutoScroll && idx + 1 < unifiedFeed.size) {
                                        scope.launch { homeListState.animateScrollToItem(idx + 4) }
                                    }
                                },
                                onTogglePlayVideo = {
                                    playingPostId = if (playingPostId == post.id) null else post.id
                                },
                                onLike = { viewModel.toggleLikePost(post) },
                                onComment = { commentingPost = post },
                                onShare = {
                                    viewModel.incrementPostShare(post)
                                    val payload = com.example.ui.social.buildExternalSharePayload(
                                        title = post.title,
                                        body = post.caption,
                                        author = post.authorName,
                                        itemType = "post",
                                        itemId = post.id.toString(),
                                        language = language,
                                        downloadUrl = viewModel.activeDownloadUrl()
                                    )
                                    shareTextExternally(context, payload)
                                },
                                onSave = {
                                    savingItem = Triple(post.id, post.postType, post.title)
                                },
                                isInteresting = ("post:${post.id}" in interestingSocialKeys) || post.feedbackState == "INTERESTED",
                                onToggleInteresting = {
                                    viewModel.toggleInterestingSocialItem("post:${post.id}", post)
                                },
                                onCopyLink = {
                                    val link = com.example.ui.social.buildItemDeepLink(
                                        itemType = "post",
                                        itemId = post.id.toString(),
                                        title = post.title,
                                        baseUrl = viewModel.activeDownloadUrl()
                                    )
                                    copyTextToClipboard(context, link)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            com.example.ui.social.socialFeedbackLabel("copied_link", language)
                                        )
                                    }
                                },
                                onForward = {
                                    forwardingItem = com.example.ui.social.ForwardableItem(
                                        itemType = "post",
                                        itemId = post.id.toString(),
                                        title = post.title,
                                        body = post.caption,
                                        author = post.authorName
                                    )
                                },
                                onHideWithUndo = {
                                    val hideKey = "post:${post.id}"
                                    viewModel.hideSocialItemLocally(hideKey)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = com.example.ui.social.socialFeedbackLabel("hidden_item", language),
                                            actionLabel = com.example.ui.social.socialFeedbackLabel("undo", language),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.unhideSocialItemLocally(hideKey)
                                        }
                                    }
                                },
                                onFeedback = { state ->
                                    viewModel.setPostFeedback(post, state)
                                },
                                onCopyText = {
                                    copyTextToClipboard(context, "${post.title}\n${post.caption}")
                                },
                                onFollowAuthor = {
                                    viewModel.toggleFollow(
                                        targetId = authorKey,
                                        targetName = post.authorName,
                                        targetRole = post.authorRole,
                                        targetType = "USER"
                                    )
                                },
                                canManagePost = isOwner || post.authorUid == viewModel.currentUserId,
                                onEditOrReplace = { editingPost = post },
                                onDelete = { deletingPost = post }
                            )
                        }

                        is HomeFeedEntry.AssignmentItem -> {
                            val lesson = entry.lesson
                            CompactHomeFeedCard(
                                icon = Icons.Default.School,
                                badgeText = when (language) {
                                    AppLanguage.HAUSA -> "Aikin Aji • ${lesson.className}"
                                    AppLanguage.ARABIC -> "تحديث الفصل • ${lesson.className}"
                                    AppLanguage.ENGLISH -> "Class Update • ${lesson.className}"
                                },
                                badgeBg = feedColors.softEmeraldSurface,
                                badgeFg = if (feedColors.isDark) GoldLight else EmeraldDeep,
                                metaRight = lesson.dueDateLabel.ifBlank { lesson.weekLabel },
                                title = lesson.title,
                                body = lesson.topicSummary,
                                authorLine = lesson.teacherName,
                                onOpen = { onNavigate(AppRoutes.CLASSROOMS) },
                                onShare = {
                                    val payload = com.example.ui.social.buildExternalSharePayload(
                                        title = lesson.title,
                                        body = lesson.topicSummary,
                                        author = lesson.teacherName,
                                        itemType = "lesson",
                                        itemId = lesson.id.toString(),
                                        language = language,
                                        downloadUrl = viewModel.activeDownloadUrl()
                                    )
                                    shareTextExternally(context, payload)
                                },
                                onSave = {
                                    savingItem = Triple(lesson.id, "ASSIGNMENT", lesson.title)
                                }
                            )
                        }

                        is HomeFeedEntry.AnnouncementItem -> {
                            val ann = entry.announcement
                            CompactHomeFeedCard(
                                icon = Icons.Default.Campaign,
                                badgeText = ann.category,
                                badgeBg = if (feedColors.isDark) GoldAccent.copy(alpha = 0.22f) else GoldLight,
                                badgeFg = if (feedColors.isDark) GoldLight else GoldDark,
                                metaRight = ann.publishedDateLabel,
                                title = ann.title,
                                body = ann.body,
                                authorLine = "@Darul Hikam 01",
                                onOpen = { onNavigate(AppRoutes.ANNOUNCEMENTS) },
                                onShare = {
                                    val payload = com.example.ui.social.buildExternalSharePayload(
                                        title = ann.title,
                                        body = ann.body,
                                        author = "@Darul Hikam 01",
                                        itemType = "announcement",
                                        itemId = ann.id.toString(),
                                        language = language,
                                        downloadUrl = viewModel.activeDownloadUrl()
                                    )
                                    shareTextExternally(context, payload)
                                },
                                onSave = {
                                    savingItem = Triple(ann.id, "ANNOUNCEMENT", ann.title)
                                }
                            )
                        }

                        is HomeFeedEntry.MessageItem -> {
                            val msg = entry.message
                            CompactHomeFeedCard(
                                icon = Icons.Default.Forum,
                                badgeText = when (language) {
                                    AppLanguage.HAUSA -> "Saƙo • ${msg.senderRole}"
                                    AppLanguage.ARABIC -> "رسالة • ${msg.senderRole}"
                                    AppLanguage.ENGLISH -> "Message • ${msg.senderRole}"
                                },
                                badgeBg = feedColors.softEmeraldSurface,
                                badgeFg = if (feedColors.isDark) GoldLight else EmeraldMedium,
                                metaRight = msg.timestampLabel,
                                title = msg.subject.ifBlank { msg.senderName },
                                body = msg.body,
                                authorLine = msg.senderName,
                                onOpen = { onNavigate(AppRoutes.MESSAGING) },
                                onShare = {
                                    val payload = com.example.ui.social.buildExternalSharePayload(
                                        title = msg.subject.ifBlank { msg.senderName },
                                        body = msg.body,
                                        author = msg.senderName,
                                        itemType = "message",
                                        itemId = msg.id.toString(),
                                        language = language,
                                        downloadUrl = viewModel.activeDownloadUrl()
                                    )
                                    shareTextExternally(context, payload)
                                },
                                onSave = {
                                    savingItem = Triple(msg.id, "MESSAGE", msg.subject.ifBlank { msg.senderName })
                                }
                            )
                        }

                        is HomeFeedEntry.EventItem -> {
                            val ev = entry.event
                            CompactHomeFeedCard(
                                icon = Icons.Default.CalendarMonth,
                                badgeText = "Event • ${ev.eventType}",
                                badgeBg = if (feedColors.isDark) GoldAccent.copy(alpha = 0.22f) else GoldLight,
                                badgeFg = if (feedColors.isDark) GoldLight else EmeraldDeep,
                                metaRight = "${ev.dateLabel} ${ev.hijriNote}".trim(),
                                title = ev.title,
                                body = ev.description,
                                authorLine = "DH 01 Calendar",
                                onOpen = { onNavigate(AppRoutes.CALENDAR) },
                                onShare = {
                                    val payload = com.example.ui.social.buildExternalSharePayload(
                                        title = ev.title,
                                        body = ev.description,
                                        author = "DH 01 Calendar",
                                        itemType = "event",
                                        itemId = ev.id.toString(),
                                        language = language,
                                        downloadUrl = viewModel.activeDownloadUrl()
                                    )
                                    shareTextExternally(context, payload)
                                },
                                onSave = {
                                    savingItem = Triple(ev.id, "EVENT", ev.title)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
    )
    }

    forwardingItem?.let { target ->
        com.example.ui.social.ForwardRecipientPickerDialog(
            item = target,
            recipients = eligibleRecipients,
            language = language,
            onSelectRecipient = { recipient ->
                viewModel.forwardItemInsideDh01(target, recipient)
                forwardingItem = null
            },
            onDismiss = { forwardingItem = null }
        )
    }

    if (showGuidanceDialog) {
        DhGuidanceSpotlightDialog(
            onOpenFullGuidance = { tabIndex ->
                showGuidanceDialog = false
                onNavigate(AppRoutes.quranGuidance(tabIndex))
            },
            onDismiss = { showGuidanceDialog = false }
        )
    }

    commentingPost?.let { targetPost ->
        CommunityCommentDialog(
            targetPost = targetPost,
            postComments = postComments.filter { it.postId == targetPost.id },
            onSend = { body -> viewModel.addCommentToPost(targetPost, body) },
            onDismiss = { commentingPost = null }
        )
    }

    savingItem?.let { (postId, itemType, title) ->
        SaveToCollectionDialog(
            collections = savedCollections,
            itemTitle = title,
            onCreateAndSave = { colName ->
                viewModel.createCollectionAndSave(colName, postId, itemType, title, "$itemType:$postId:$title")
                savingItem = null
            },
            onSaveToExisting = { col ->
                viewModel.saveItemToCollection(col, postId, itemType, title, "$itemType:$postId:$title")
                savingItem = null
            },
            onDismiss = { savingItem = null }
        )
    }

    editingPost?.let { target ->
        CreateOrEditCommunityPostDialog(
            classes = classes,
            existingPost = target,
            confirmBeforePublish = confirmBeforeActions,
            onDismiss = { editingPost = null },
            onPublish = { classTag, postType, title, caption, mediaUri, mediaType, eventDate ->
                viewModel.updateOrReplaceCommunityPost(
                    original = target,
                    classTag = classTag,
                    postType = postType,
                    title = title,
                    caption = caption,
                    mediaUri = mediaUri,
                    mediaType = mediaType,
                    eventDateLabel = eventDate
                )
                editingPost = null
            }
        )
    }

    deletingPost?.let { target ->
        ConfirmDeletePostDialog(
            post = target,
            language = language,
            onConfirm = {
                viewModel.deleteCommunityPost(target)
                if (playingPostId == target.id) playingPostId = null
                deletingPost = null
            },
            onDismiss = { deletingPost = null }
        )
    }
}

@Composable
private fun CompactStatPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = feedColors.cardSurface,
        border = BorderStroke(1.dp, if (feedColors.isDark) EmeraldMedium else GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(icon, contentDescription = null, tint = if (feedColors.isDark) GoldAccent else EmeraldDeep, modifier = Modifier.size(14.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = feedColors.titleText,
                    maxLines = 1
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = feedColors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactHomeFeedCard(
    icon: ImageVector = Icons.Default.Notifications,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    metaRight: String,
    title: String,
    body: String,
    authorLine: String,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
        border = BorderStroke(1.dp, feedColors.cardBorder)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(16.dp))
                    }
                    StatusPill(badgeText, badgeBg, badgeFg)
                }
                if (metaRight.isNotBlank()) {
                    Text(
                        metaRight,
                        style = MaterialTheme.typography.labelSmall,
                        color = feedColors.mutedText,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = feedColors.titleText,
                fontWeight = FontWeight.Bold
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = feedColors.bodyText,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = feedColors.divider, thickness = 0.8.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    authorLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = feedColors.accentEmeraldText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = feedColors.accentEmeraldText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onSave) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Collection", tint = feedColors.accentGoldText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onOpen) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open", tint = feedColors.titleText, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolInfoScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { DarulTopBar(title = "School Information", subtitle = config.schoolName, onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IslamicHeroHeader(
                title = config.schoolName,
                subtitle = "${config.organizationName}\n\"${config.motto}\"",
                badgeText = "OFFICIAL PROFILE"
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SchoolLogoEmblem(size = 48.dp)
                    Text("Academic Year: ${config.academicYear}", color = GoldLight, style = MaterialTheme.typography.labelLarge)
                }
            }

            InfoCard("Introduction", config.introduction)
            InfoCard("Our Mission", config.mission)
            InfoCard("Our Vision", config.vision)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Contact & Operating Hours", style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                    InfoLine(Icons.Default.LocationOn, "Address", config.address)
                    InfoLine(Icons.Default.Phone, "Phone", config.phone)
                    InfoLine(Icons.Default.Email, "Email", config.email)
                    InfoLine(Icons.Default.Schedule, "Operating Hours", config.openingHours)
                    Button(
                        onClick = { onNavigate(AppRoutes.CONTACT) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        Text("Contact & Support Form")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderWarm)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
            Text(body, style = MaterialTheme.typography.bodyLarge, color = InkPrimary)
        }
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = label, tint = EmeraldMedium, modifier = Modifier.size(20.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
        }
    }
}

@Composable
fun ContactSupportScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var studentRef by remember { mutableStateOf("") }

    Scaffold(
        topBar = { DarulTopBar(title = "Contact & Support", subtitle = config.schoolName, onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Official Channels", style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                    InfoLine(Icons.Default.LocationOn, "School Campus", config.address)
                    InfoLine(Icons.Default.Phone, "Official Phone", config.phone)
                    InfoLine(Icons.Default.Email, "Official Email", config.email)
                    InfoLine(Icons.Default.Schedule, "Hours", config.openingHours)
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Send Inquiry to Administration", style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = studentRef,
                        onValueChange = { studentRef = it },
                        label = { Text("Student ID Reference (optional e.g. DH-000001)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = messageBody,
                        onValueChange = { messageBody = it },
                        label = { Text("Message") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Button(
                        onClick = {
                            if (activeUser == null) {
                                viewModel.emitMessage("Please sign in to send an inquiry.")
                            } else if (subject.isBlank() || messageBody.isBlank()) {
                                viewModel.emitMessage("Enter subject and message.")
                            } else {
                                viewModel.sendMessage(UserRole.ADMIN.label, subject, messageBody, studentRef)
                                subject = ""
                                messageBody = ""
                                studentRef = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        Text("Submit Inquiry")
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolGalleryScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val gallery by viewModel.galleryItems.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Qur'an Sessions") }
    var pickedUri by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri.toString()
    }

    Scaffold(
        topBar = { DarulTopBar(title = "School Gallery", subtitle = "DARUL HIKAM01 Media", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_COMMS) == true) {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Add Photo")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(gallery, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column {
                        when {
                            item.customImageUri.isNotBlank() -> {
                                AsyncImage(
                                    model = item.customImageUri,
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            else -> {
                                val resId = when (item.drawableKey) {
                                    "img_quran_hero" -> R.drawable.img_quran_hero
                                    "img_gallery_hall" -> R.drawable.img_gallery_hall
                                    else -> R.drawable.img_school_banner
                                }
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(item.category, GoldLight, GoldDark)
                                Text(item.eventDateLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Text(item.title, style = MaterialTheme.typography.titleLarge)
                            Text(item.caption, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Gallery Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (pickedUri.isBlank()) "Pick Image from Device" else "Image Selected")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.addGalleryItem(title, caption, category, pickedUri)
                            title = ""
                            caption = ""
                            pickedUri = ""
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CalendarEventsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    DualCalendarScreen(viewModel = viewModel, onBack = onBack)
}
