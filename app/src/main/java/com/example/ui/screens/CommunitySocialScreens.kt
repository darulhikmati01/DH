package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.PersistentMediaHelper
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun CampusFeedScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val comments by viewModel.postComments.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()
    val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val rsvps by viewModel.eventRsvps.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()

    val savedCollections by viewModel.savedCollections.collectAsStateWithLifecycle()
    val savedCollectionItems by viewModel.savedCollectionItems.collectAsStateWithLifecycle()
    val avatarsMap by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val videoAutoPlay by viewModel.videoAutoPlay.collectAsStateWithLifecycle()
    val videoAutoScroll by viewModel.videoAutoScroll.collectAsStateWithLifecycle()
    val extPrefs by viewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val hiddenSocialKeys by viewModel.hiddenSocialItemKeys.collectAsStateWithLifecycle()
    val interestingSocialKeys by viewModel.interestingSocialItemKeys.collectAsStateWithLifecycle()
    val effectiveAutoPlay = videoAutoPlay && !extPrefs.lowDataMode
    val effectiveAutoScroll = videoAutoScroll && !extPrefs.lowDataMode
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val feedColors = rememberDhFeedColors()

    var selectedFilter by remember { mutableStateOf(CommunityFeedFilter.ALL) }
    var selectedRoleFilter by remember { mutableStateOf<UserRole?>(null) }
    var chattingMember by remember { mutableStateOf<UserAccountEntity?>(null) }
    var showComposer by remember { mutableStateOf(false) }
    var composerInitialType by remember { mutableStateOf(PostType.POST) }
    var editingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var deletingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var commentingPost by remember { mutableStateOf<CommunityPostEntity?>(null) }
    var savingItem by remember { mutableStateOf<Triple<Long, String, String>?>(null) } // postId, itemType, title
    var forwardingItem by remember { mutableStateOf<com.example.ui.social.ForwardableItem?>(null) }
    var playingPostId by remember { mutableStateOf<Long?>(null) }
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val language = LocalAppLanguage.current
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val eligibleForwardRecipients = remember(users, activeUser?.id) {
        users.filter { viewModel.isUserAllowedForForwarding(it) }
    }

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

    Scaffold(
        topBar = {
            DarulTopBar(
                title = when (language) {
                    AppLanguage.HAUSA -> "Al'ummar DH 01"
                    AppLanguage.ARABIC -> "مجتمع DH 01"
                    AppLanguage.ENGLISH -> "DH 01 Community"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Sanarwa, Darussa, Reels, Ayyuka & Hira"
                    AppLanguage.ARABIC -> "الإعلانات والدروس والريلز والمحادثة"
                    AppLanguage.ENGLISH -> "Posts, Announcements, Lessons, Reels & Chat"
                },
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { onNavigate(AppRoutes.CLASSROOMS) },
                        modifier = Modifier.testTag("community_open_classrooms")
                    ) {
                        Icon(Icons.Default.School, contentDescription = "Open Classrooms", tint = GoldLight)
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeUser != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        composerInitialType = PostType.POST
                        showComposer = true
                    },
                    containerColor = EmeraldDeep,
                    contentColor = GoldLight,
                    modifier = Modifier.testTag("community_create_post_fab"),
                    icon = { Icon(Icons.Default.VideoCall, contentDescription = "Create Post or Reel") },
                    text = {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Saka Post"
                                AppLanguage.ARABIC -> "نشر"
                                AppLanguage.ENGLISH -> "Post / Reel"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = feedColors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(feedColors.background)
                .padding(padding)
        ) {
            // Facebook-style "Create Post" Composer Bar at the top
            if (activeUser != null) {
                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)) {
                    DhCommunityComposerBar(
                        avatarDataUrl = currentAvatar,
                        userFullName = activeUser?.fullName.orEmpty(),
                        language = language,
                        onCreatePost = {
                            composerInitialType = PostType.POST
                            showComposer = true
                        },
                        onPickPhoto = {
                            composerInitialType = PostType.POST
                            showComposer = true
                        },
                        onPickVideo = {
                            composerInitialType = PostType.REEL
                            showComposer = true
                        }
                    )
                }
            }

            // Filter Chips Row: All, Announcements, Lessons, Reels, Events (+ Members)
            DhFeedFilterChipsRow(
                selectedFilter = selectedFilter,
                language = language,
                onSelect = { selectedFilter = it }
            )

            if (selectedFilter == CommunityFeedFilter.ALL || selectedFilter == CommunityFeedFilter.REELS) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = videoAutoPlay && !extPrefs.lowDataMode,
                        onClick = { viewModel.setVideoAutoPlay(!videoAutoPlay) },
                        label = { Text("Auto-Play", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.PlayCircleOutline, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("community_toggle_autoplay")
                    )
                    FilterChip(
                        selected = videoAutoScroll && !extPrefs.lowDataMode,
                        onClick = { viewModel.setVideoAutoScroll(!videoAutoScroll) },
                        label = { Text("Auto-Scroll", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.SwapVert, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("community_toggle_autoscroll")
                    )
                    if (extPrefs.lowDataMode) {
                        StatusPill(
                            text = "Low Data",
                            backgroundColor = feedColors.softGoldSurface,
                            contentColor = feedColors.accentGoldText
                        )
                    }
                }
            }

            when (selectedFilter) {
                CommunityFeedFilter.ALL,
                CommunityFeedFilter.ANNOUNCEMENTS,
                CommunityFeedFilter.LESSONS,
                CommunityFeedFilter.REELS -> {
                    val visiblePosts = posts.filter {
                        it.feedbackState != "HIDDEN" &&
                            it.feedbackState != "NOT_INTERESTED" &&
                            "post:${it.id}" !in hiddenSocialKeys
                    }
                    val displayedPosts = remember(visiblePosts, selectedFilter) {
                        visiblePosts.filter { matchesCommunityPostFilter(it, selectedFilter) }
                    }
                    val showOfficialNotices = selectedFilter == CommunityFeedFilter.ANNOUNCEMENTS && announcements.isNotEmpty()

                    if (displayedPosts.isEmpty() && !showOfficialNotices) {
                        Box(Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStatePanel(
                                icon = if (selectedFilter == CommunityFeedFilter.REELS) Icons.Default.SmartDisplay else Icons.Default.DynamicFeed,
                                title = if (selectedFilter == CommunityFeedFilter.REELS) "No Reels or Videos Yet" else "No Posts in ${selectedFilter.label(language)} Yet",
                                message = "Tap 'Share an update...' above to share a Qur'an recitation reel, lesson, or announcement.",
                                actionLabel = "Create Post or Reel",
                                onAction = {
                                    composerInitialType = if (selectedFilter == CommunityFeedFilter.REELS) PostType.REEL else PostType.POST
                                    showComposer = true
                                }
                            )
                        }
                    } else {
                        LazyColumn(
                            state = feedListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (showOfficialNotices) {
                                items(announcements, key = { "notice_${it.id}" }) { ann ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill(
                                                    text = "@Darul Hikam 01 • ${ann.category}",
                                                    backgroundColor = GoldAccent,
                                                    contentColor = EmeraldDeep
                                                )
                                                Text(ann.publishedDateLabel, style = MaterialTheme.typography.labelSmall, color = feedColors.mutedText)
                                            }
                                            Text(ann.title, style = MaterialTheme.typography.titleMedium, color = feedColors.titleText, fontWeight = FontWeight.Bold)
                                            Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = feedColors.bodyText)
                                        }
                                    }
                                }
                            }
                            itemsIndexed(displayedPosts, key = { _, it -> it.id }) { idx, post ->
                                val authorKey = "USER_${post.authorUid.ifBlank { post.authorName }}"
                                val isFollowingAuthor = authorKey in followedIds
                                val postCommentCount = comments.count { it.postId == post.id }.coerceAtLeast(post.commentsCount)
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
                                        if (effectiveAutoScroll && idx + 1 < displayedPosts.size) {
                                            val nextPost = displayedPosts[idx + 1]
                                            playingPostId = nextPost.id
                                            scope.launch { feedListState.animateScrollToItem(idx + 1) }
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
                                    isInteresting = "post:${post.id}" in interestingSocialKeys || post.feedbackState == "INTERESTED",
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
                                        val key = "post:${post.id}"
                                        viewModel.hideSocialItemLocally(key)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = com.example.ui.social.socialFeedbackLabel("hidden_item", language),
                                                actionLabel = com.example.ui.social.socialFeedbackLabel("undo", language),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.unhideSocialItemLocally(key)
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
                        }
                    }
                }

                CommunityFeedFilter.EVENTS -> {
                    val eventPosts = remember(posts) {
                        posts.filter {
                            it.feedbackState != "HIDDEN" &&
                                it.feedbackState != "NOT_INTERESTED" &&
                                matchesCommunityPostFilter(it, CommunityFeedFilter.EVENTS)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            IslamicHeroHeader(
                                title = "School Events & Gatherings",
                                subtitle = "RSVP to Ramadan circles, Eid holidays, Walima, and class competitions.",
                                badgeText = "${events.size} EVENTS"
                            )
                        }
                        items(events, key = { it.id }) { event ->
                            val rsvp = rsvps.firstOrNull { it.eventId == event.id && it.userUid == viewModel.currentUserId }
                            val totalGoing = rsvps.count { it.eventId == event.id }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
                                border = BorderStroke(1.dp, feedColors.cardBorder)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        StatusPill(event.eventType, feedColors.softEmeraldSurface, if (feedColors.isDark) GoldLight else EmeraldDeep)
                                        Text("${event.dateLabel} • ${event.hijriNote}", style = MaterialTheme.typography.labelSmall, color = feedColors.accentGoldText)
                                    }
                                    Text(event.title, style = MaterialTheme.typography.titleMedium, color = feedColors.titleText)
                                    Text(event.description, style = MaterialTheme.typography.bodyMedium, color = feedColors.mutedText)
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("$totalGoing attending", style = MaterialTheme.typography.labelLarge, color = feedColors.accentEmeraldText)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.toggleEventRsvp(event, "INTERESTED") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(if (rsvp?.status == "INTERESTED") "Interested ✓" else "Interested")
                                            }
                                            Button(
                                                onClick = { viewModel.toggleEventRsvp(event, "GOING") },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (rsvp?.status == "GOING") GoldDark else EmeraldDeep,
                                                    contentColor = PureWhite
                                                )
                                            ) {
                                                Text(if (rsvp?.status == "GOING") "Going ✓" else "RSVP Going")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(eventPosts, key = { "ev_post_${it.id}" }) { post ->
                            val authorKey = "USER_${post.authorUid.ifBlank { post.authorName }}"
                            val isFollowingAuthor = authorKey in followedIds
                            val postCommentCount = comments.count { it.postId == post.id }.coerceAtLeast(post.commentsCount)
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
                                autoPlayEnabled = false,
                                autoScrollEnabled = false,
                                onTogglePlayVideo = { playingPostId = if (playingPostId == post.id) null else post.id },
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
                                onSave = { savingItem = Triple(post.id, post.postType, post.title) },
                                isInteresting = "post:${post.id}" in interestingSocialKeys || post.feedbackState == "INTERESTED",
                                onToggleInteresting = { viewModel.toggleInterestingSocialItem("post:${post.id}", post) },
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
                                    val key = "post:${post.id}"
                                    viewModel.hideSocialItemLocally(key)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = com.example.ui.social.socialFeedbackLabel("hidden_item", language),
                                            actionLabel = com.example.ui.social.socialFeedbackLabel("undo", language),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.unhideSocialItemLocally(key)
                                        }
                                    }
                                },
                                onFeedback = { state -> viewModel.setPostFeedback(post, state) },
                                onCopyText = { copyTextToClipboard(context, "${post.title}\n${post.caption}") },
                                onFollowAuthor = {
                                    viewModel.toggleFollow(authorKey, post.authorName, post.authorRole, "USER")
                                },
                                canManagePost = isOwner || post.authorUid == viewModel.currentUserId,
                                onEditOrReplace = { editingPost = post },
                                onDelete = { deletingPost = post }
                            )
                        }
                    }
                }

                CommunityFeedFilter.MEMBERS -> {
                    val myId = activeUser?.schoolIdNo?.ifBlank { activeUser?.email.orEmpty() }?.uppercase().orEmpty()
                    val allOtherMembers = remember(users, activeUser?.id) {
                        users.filter { it.id != activeUser?.id && it.isActive }
                    }
                    val filteredMembers = remember(allOtherMembers, selectedRoleFilter) {
                        val roleFilter = selectedRoleFilter
                        if (roleFilter == null) allOtherMembers
                        else allOtherMembers.filter { it.role == roleFilter.name }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            IslamicHeroHeader(
                                title = "Follow & Hira (Direct Chat)",
                                subtitle = "Follow & chat between Teachers, Students, Parents, Guardians & Administrators.",
                                badgeText = "${allOtherMembers.size} MEMBERS • ${followedIds.size} FOLLOWING"
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedRoleFilter == null,
                                        onClick = { selectedRoleFilter = null },
                                        label = { Text("All Roles") },
                                        modifier = Modifier.testTag("member_filter_all")
                                    )
                                }
                                items(UserRole.entries) { roleOption ->
                                    FilterChip(
                                        selected = selectedRoleFilter == roleOption,
                                        onClick = { selectedRoleFilter = roleOption },
                                        label = { Text(roleOption.label) },
                                        modifier = Modifier.testTag("member_filter_${roleOption.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        item {
                            SectionHeader("DH Members (${filteredMembers.size})")
                        }
                        if (filteredMembers.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.PeopleOutline,
                                    title = "No Other Members in This Filter Yet",
                                    message = "Once the School Owner registers Teachers, Students, Parents, Guardians, and Admins, they will appear here for Follow and Direct Chat (Hira)."
                                )
                            }
                        } else {
                            items(filteredMembers, key = { "member_${it.id}" }) { member ->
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
                        item {
                            SectionHeader("Follow Classes (Aji-Aji)")
                        }
                        items(classes, key = { "class_${it.id}" }) { clazz ->
                            val targetKey = "CLASS_${clazz.id}"
                            val isFollowing = targetKey in followedIds
                            FollowDirectoryRow(
                                name = clazz.name,
                                subtitle = "${clazz.levelName} • ${clazz.teacherName}",
                                badge = "CLASS",
                                isFollowing = isFollowing,
                                onToggle = {
                                    viewModel.toggleFollow(targetKey, clazz.name, clazz.levelName, "CLASS")
                                }
                            )
                        }
                        if (teachers.isNotEmpty()) {
                            item { SectionHeader("Follow Teachers Directory") }
                            items(teachers, key = { "teacher_${it.id}" }) { teacher ->
                                val targetKey = "TEACHER_${teacher.id}"
                                val isFollowing = targetKey in followedIds
                                FollowDirectoryRow(
                                    name = teacher.fullName,
                                    subtitle = teacher.qualifications,
                                    badge = "TEACHER",
                                    isFollowing = isFollowing,
                                    onToggle = {
                                        viewModel.toggleFollow(targetKey, teacher.fullName, "TEACHER", "USER")
                                    }
                                )
                            }
                        }
                        if (students.isNotEmpty()) {
                            item { SectionHeader("Follow Students Directory (${students.size})") }
                            items(students, key = { "student_${it.id}" }) { student ->
                                val targetKey = "STUDENT_${student.studentCode}"
                                val isFollowing = targetKey in followedIds
                                FollowDirectoryRow(
                                    name = student.fullName,
                                    subtitle = "${student.studentCode} • ${student.className}",
                                    badge = "STUDENT",
                                    isFollowing = isFollowing,
                                    onToggle = {
                                        viewModel.toggleFollow(targetKey, student.fullName, student.className, "USER")
                                    }
                                )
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

    if (showComposer) {
        CreateOrEditCommunityPostDialog(
            classes = classes,
            existingPost = null,
            initialPostType = composerInitialType,
            confirmBeforePublish = confirmBeforeActions,
            onDismiss = { showComposer = false },
            onPublish = { classTag, postType, title, caption, mediaUri, mediaType, eventDate ->
                viewModel.createCommunityPost(
                    classTag = classTag,
                    postType = postType,
                    title = title,
                    caption = caption,
                    mediaUri = mediaUri,
                    mediaType = mediaType,
                    eventDateLabel = eventDate
                )
                showComposer = false
            }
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

    commentingPost?.let { targetPost ->
        CommunityCommentDialog(
            targetPost = targetPost,
            postComments = comments.filter { it.postId == targetPost.id },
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

    forwardingItem?.let { item ->
        com.example.ui.social.ForwardRecipientPickerDialog(
            item = item,
            recipients = eligibleForwardRecipients,
            language = language,
            onSelectRecipient = { recipient ->
                viewModel.forwardItemInsideDh01(item, recipient)
                forwardingItem = null
            },
            onDismiss = { forwardingItem = null }
        )
    }
}

fun shareTextExternally(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
    }
}

fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("DH 01", text))
}

@Composable
fun CommunityCommentDialog(
    targetPost: CommunityPostEntity,
    postComments: List<PostCommentEntity>,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    var draftComment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = feedColors.cardSurface,
        title = {
            Text(
                "Comments • ${targetPost.title}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = feedColors.titleText
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (postComments.isEmpty()) {
                    Text("Be the first classmate or teacher to comment.", color = feedColors.mutedText)
                } else {
                    Column(
                        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        postComments.forEach { c ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = feedColors.background,
                                border = BorderStroke(1.dp, feedColors.cardBorder)
                            ) {
                                Column(Modifier.padding(10.dp).fillMaxWidth()) {
                                    Text("${c.authorName} (${c.authorRole})", style = MaterialTheme.typography.labelLarge, color = feedColors.accentEmeraldText)
                                    Text(c.body, style = MaterialTheme.typography.bodyMedium, color = feedColors.bodyText)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draftComment,
                    onValueChange = { draftComment = it },
                    label = { Text("Write a respectful comment...") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (draftComment.isNotBlank()) {
                        onSend(draftComment)
                        draftComment = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = GoldLight)
            ) { Text("Send") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = feedColors.accentEmeraldText) }
        }
    )
}

@Composable
fun SaveToCollectionDialog(
    collections: List<SavedCollectionEntity>,
    itemTitle: String,
    onCreateAndSave: (String) -> Unit,
    onSaveToExisting: (SavedCollectionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    val language = LocalAppLanguage.current
    var newCollectionName by remember { mutableStateOf("") }
    val dialogTitle = when (language) {
        AppLanguage.HAUSA -> "Ajiye a Tarin Ajiya (Collection)"
        AppLanguage.ARABIC -> "حفظ في مجموعة"
        AppLanguage.ENGLISH -> "Save to Collection"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = feedColors.cardSurface,
        title = { Text(dialogTitle, color = feedColors.titleText, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(itemTitle, style = MaterialTheme.typography.bodySmall, color = feedColors.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (collections.isNotEmpty()) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Zaɓi Tarin da Ake da Shi"
                            AppLanguage.ARABIC -> "اختر مجموعة موجودة"
                            AppLanguage.ENGLISH -> "Existing Collections"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = feedColors.accentEmeraldText
                    )
                    collections.forEach { col ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSaveToExisting(col) }
                                .testTag("save_collection_existing_${col.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = feedColors.background,
                            border = BorderStroke(1.dp, feedColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.BookmarkBorder, null, tint = feedColors.accentEmeraldText)
                                Column(Modifier.weight(1f)) {
                                    Text(col.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = feedColors.titleText)
                                    Text(col.ownerName, style = MaterialTheme.typography.labelSmall, color = feedColors.mutedText)
                                }
                                Icon(Icons.Default.AddCircleOutline, null, tint = feedColors.accentGoldText)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    label = {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Ƙirƙiri Sabon Tari (misali: Tajweed, Hadda)"
                                AppLanguage.ARABIC -> "إنشاء مجموعة جديدة (مثل: تجويد، حفظ)"
                                AppLanguage.ENGLISH -> "Create New Collection (e.g. Tajweed)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_collection_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newCollectionName.isNotBlank()) onCreateAndSave(newCollectionName)
                },
                enabled = newCollectionName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier.testTag("create_and_save_collection_btn")
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Ƙirƙira & Ajiye"
                        AppLanguage.ARABIC -> "إنشاء وحفظ"
                        AppLanguage.ENGLISH -> "Create & Save"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CommunityPostCard(
    post: CommunityPostEntity,
    commentCount: Int,
    isFollowingAuthor: Boolean,
    isOwnPost: Boolean,
    isPlayingVideo: Boolean,
    authorAvatarDataUrl: String = "",
    savedCount: Int = 0,
    isSavedByMe: Boolean = false,
    lowDataMode: Boolean = false,
    autoPlayEnabled: Boolean = false,
    autoScrollEnabled: Boolean = false,
    onToggleAutoPlay: (Boolean) -> Unit = {},
    onToggleAutoScroll: (Boolean) -> Unit = {},
    onVideoCompleted: () -> Unit = {},
    onTogglePlayVideo: () -> Unit,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit = {},
    onSave: () -> Unit = {},
    isInteresting: Boolean = false,
    onToggleInteresting: () -> Unit = {},
    onCopyLink: () -> Unit = {},
    onForward: () -> Unit = {},
    onHideWithUndo: () -> Unit = {},
    onFeedback: (String) -> Unit = {},
    onCopyText: () -> Unit = {},
    onFollowAuthor: () -> Unit,
    canManagePost: Boolean = false,
    onEditOrReplace: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val language = LocalAppLanguage.current
    val feedColors = rememberDhFeedColors()
    var showMoreMenu by remember { mutableStateOf(false) }
    var imageLoadedInLowData by remember(post.id, lowDataMode) { mutableStateOf(!lowDataMode) }
    val isReelOrVideo = post.postType == PostType.REEL.name ||
        post.postType == PostType.VIDEO.name ||
        post.mediaType == "VIDEO"
    val isOwnerAuthor = post.authorRole.equals("SUPER_ADMIN", ignoreCase = true) ||
        post.authorName.contains("Darul Hikam", ignoreCase = true)
    val postTypeLabel = enumValues<PostType>().firstOrNull { it.name == post.postType }?.label ?: post.postType
    val likeScale by animateFloatAsState(
        targetValue = if (post.isLikedByMe) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_scale"
    )
    val saveScale by animateFloatAsState(
        targetValue = if (isSavedByMe) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "save_scale"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
        border = BorderStroke(
            width = if (isReelOrVideo || isOwnerAuthor) 1.2.dp else 1.dp,
            color = if (isReelOrVideo || isOwnerAuthor) GoldAccent.copy(alpha = 0.85f) else feedColors.cardBorder
        )
    ) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // a) Header: Author avatar, name, role badge (@Darul Hikam 01 owner badge in GoldAccent), timestamp & overflow menu
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatarCircle(
                        avatarDataUrl = authorAvatarDataUrl,
                        fullName = post.authorName,
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = feedColors.titleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isOwnerAuthor) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "@Darul Hikam 01 Verified Owner",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isOwnerAuthor) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldAccent
                                ) {
                                    Text(
                                        text = "@Darul Hikam 01",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = feedColors.softEmeraldSurface
                                ) {
                                    Text(
                                        text = post.authorRole.replace('_', ' '),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (feedColors.isDark) GoldLight else EmeraldDeep,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = "${post.createdDateLabel.ifBlank { "Now" }} • ${post.classTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = feedColors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isOwnPost && post.authorUid != "system") {
                        TextButton(
                            onClick = onFollowAuthor,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (isFollowingAuthor) "Following" else "Follow",
                                color = if (isFollowingAuthor) feedColors.accentGoldText else feedColors.accentEmeraldText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("post_more_${post.id}")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = feedColors.mutedText)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            if (canManagePost) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Gyara ko Sauya (Post/Video/Reel)"
                                                AppLanguage.ARABIC -> "تعديل أو استبدال (منشور/فيديو/ريل)"
                                                AppLanguage.ENGLISH -> "Edit / Replace Post or Media"
                                            },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.Edit, null, tint = EmeraldDeep) },
                                    onClick = {
                                        showMoreMenu = false
                                        onEditOrReplace()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Goge (Delete)"
                                                AppLanguage.ARABIC -> "حذف"
                                                AppLanguage.ENGLISH -> "Delete Post / Media"
                                            },
                                            color = DangerRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = DangerRed) },
                                    onClick = {
                                        showMoreMenu = false
                                        onDelete()
                                    }
                                )
                                HorizontalDivider(color = feedColors.divider)
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> if (isInteresting) "Cire Mai Ban Sha'awa" else "Mai Ban Sha'awa"
                                            AppLanguage.ARABIC -> if (isInteresting) "إلغاء علامة مهم" else "مهم ومفيد"
                                            AppLanguage.ENGLISH -> if (isInteresting) "Remove Interesting" else "Interesting"
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isInteresting) Icons.Default.Star else Icons.Default.StarOutline,
                                        null,
                                        tint = if (isInteresting) GoldAccent else EmeraldMedium
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleInteresting()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Tura a Cikin DH 01"
                                            AppLanguage.ARABIC -> "إعادة توجيه داخل DH 01"
                                            AppLanguage.ENGLISH -> "Forward Inside DH 01"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Forward, null, tint = EmeraldDeep) },
                                onClick = {
                                    showMoreMenu = false
                                    onForward()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Kwafi Hanyar Haɗi"
                                            AppLanguage.ARABIC -> "نسخ الرابط"
                                            AppLanguage.ENGLISH -> "Copy Link"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Link, null, tint = GoldDark) },
                                onClick = {
                                    showMoreMenu = false
                                    onCopyLink()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Ɓoye daga Shafina"
                                            AppLanguage.ARABIC -> "إخفاء من صفحتي"
                                            AppLanguage.ENGLISH -> "Hide Post"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.VisibilityOff, null, tint = InkMuted) },
                                onClick = {
                                    showMoreMenu = false
                                    onHideWithUndo()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Kwafi Rubutu"
                                            AppLanguage.ARABIC -> "نسخ النص"
                                            AppLanguage.ENGLISH -> "Copy Text"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = GoldDark) },
                                onClick = {
                                    showMoreMenu = false
                                    onCopyText()
                                }
                            )
                        }
                    }
                }
            }

            // b) Body: Clean readable text + image/reel preview (respecting lowDataMode)
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = feedColors.titleText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = feedColors.bodyText
                )
                if (post.eventDateLabel.isNotBlank() || post.feedbackState == "INTERESTED") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (post.eventDateLabel.isNotBlank()) {
                            StatusPill("Event: ${post.eventDateLabel}", feedColors.softGoldSurface, feedColors.accentGoldText)
                        }
                        if (post.feedbackState == "INTERESTED") {
                            StatusPill(
                                when (language) {
                                    AppLanguage.HAUSA -> "Ina Sha'awa ✓"
                                    AppLanguage.ARABIC -> "مهتم ✓"
                                    AppLanguage.ENGLISH -> "Interested ✓"
                                },
                                feedColors.softEmeraldSurface,
                                if (feedColors.isDark) GoldLight else EmeraldDeep
                            )
                        }
                    }
                }
            }

            if (post.mediaUri.isNotBlank()) {
                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                    if (post.mediaType == "VIDEO") {
                        if (isPlayingVideo || (autoPlayEnabled && !lowDataMode)) {
                            InteractiveReelPlayer(
                                uriString = post.mediaUri,
                                isPlaying = isPlayingVideo || (autoPlayEnabled && !lowDataMode),
                                autoPlayEnabled = autoPlayEnabled && !lowDataMode,
                                autoScrollEnabled = autoScrollEnabled && !lowDataMode,
                                onToggleAutoPlay = onToggleAutoPlay,
                                onToggleAutoScroll = onToggleAutoScroll,
                                onRequestPlayPause = { onTogglePlayVideo() },
                                onVideoCompleted = onVideoCompleted,
                                lowDataMode = lowDataMode
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(225.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(EmeraldDeep)
                                    .clickable { onTogglePlayVideo() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledIconButton(
                                        onClick = onTogglePlayVideo,
                                        modifier = Modifier.size(56.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = GoldAccent, contentColor = EmeraldDeep)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play Video Reel", modifier = Modifier.size(32.dp))
                                    }
                                    Text(
                                        text = if (lowDataMode) "Low Data • Tap to play $postTypeLabel" else "Tap to Play $postTypeLabel",
                                        color = GoldLight,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    } else if (!imageLoadedInLowData) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (feedColors.isDark) DarkSurface else CreamBackground,
                            border = BorderStroke(1.dp, feedColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clickable { imageLoadedInLowData = true }
                                .testTag("post_lowdata_load_${post.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Default.DataSaverOn, contentDescription = "Load image", tint = GoldAccent, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = when (language) {
                                        AppLanguage.HAUSA -> "Low Data Mode • Danna don buɗe hoto"
                                        AppLanguage.ARABIC -> "وضع توفير البيانات • اضغط لعرض الصورة"
                                        AppLanguage.ENGLISH -> "Low Data Mode • Tap to load image"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = feedColors.mutedText
                                )
                            }
                        }
                    } else {
                        AsyncImage(
                            model = post.mediaUri,
                            contentDescription = post.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            // c) Facebook-Style Action Bar: Like, Comment, Share, and Save with live counts & smooth visual feedback
            HorizontalDivider(color = feedColors.divider, thickness = 0.8.dp, modifier = Modifier.padding(horizontal = 14.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeedActionPill(
                    icon = if (post.isLikedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (post.likesCount > 0) "${post.likesCount}" else when (language) {
                        AppLanguage.HAUSA -> "So"
                        AppLanguage.ARABIC -> "إعجاب"
                        AppLanguage.ENGLISH -> "Like"
                    },
                    tint = if (post.isLikedByMe) DangerRed else feedColors.accentEmeraldText,
                    iconScale = likeScale,
                    tag = "post_like_${post.id}",
                    onClick = onLike,
                    modifier = Modifier.weight(1f)
                )
                FeedActionPill(
                    icon = Icons.Default.ChatBubbleOutline,
                    label = if (commentCount > 0) "$commentCount" else when (language) {
                        AppLanguage.HAUSA -> "Sharhi"
                        AppLanguage.ARABIC -> "تعليق"
                        AppLanguage.ENGLISH -> "Comment"
                    },
                    tint = feedColors.accentEmeraldText,
                    tag = "post_comment_${post.id}",
                    onClick = onComment,
                    modifier = Modifier.weight(1f)
                )
                FeedActionPill(
                    icon = Icons.Default.Forward,
                    label = when (language) {
                        AppLanguage.HAUSA -> "Tura"
                        AppLanguage.ARABIC -> "توجيه"
                        AppLanguage.ENGLISH -> "Forward"
                    },
                    tint = feedColors.accentEmeraldText,
                    tag = "post_forward_${post.id}",
                    onClick = onForward,
                    modifier = Modifier.weight(1f)
                )
                FeedActionPill(
                    icon = Icons.Default.Share,
                    label = if (post.sharesCount > 0) "${post.sharesCount}" else when (language) {
                        AppLanguage.HAUSA -> "Raba"
                        AppLanguage.ARABIC -> "مشاركة"
                        AppLanguage.ENGLISH -> "Share"
                    },
                    tint = feedColors.accentEmeraldText,
                    tag = "post_share_${post.id}",
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                )
                FeedActionPill(
                    icon = if (isSavedByMe) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    label = if (savedCount > 0) "$savedCount" else when (language) {
                        AppLanguage.HAUSA -> "Ajiye"
                        AppLanguage.ARABIC -> "حفظ"
                        AppLanguage.ENGLISH -> "Save"
                    },
                    tint = if (isSavedByMe) GoldAccent else feedColors.accentGoldText,
                    iconScale = saveScale,
                    tag = "post_save_${post.id}",
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FeedActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconScale: Float = 1f
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(19.dp).scale(iconScale)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun InlineVideoPlayer(uriString: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.parse(uriString))
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    start()
                }
            }
        },
        update = { view ->
            val currentTag = view.tag as? String
            if (currentTag != uriString) {
                view.tag = uriString
                view.setVideoURI(Uri.parse(uriString))
                view.start()
            }
        }
    )
}

@Composable
fun MemberFollowAndChatRow(
    name: String,
    schoolId: String,
    roleLabel: String,
    department: String,
    followerCount: Int,
    chatCount: Int,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onOpenChat: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
        border = BorderStroke(1.dp, feedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PersonPhotoAvatar("", name, size = 46.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(roleLabel, feedColors.softEmeraldSurface, feedColors.accentEmeraldText)
                        StatusPill(schoolId, feedColors.softGoldSurface, feedColors.accentGoldText)
                    }
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = feedColors.titleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        buildString {
                            if (department.isNotBlank()) append("$department • ")
                            append("$followerCount followers")
                            if (chatCount > 0) append(" • $chatCount msgs")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = feedColors.mutedText
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleFollow,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("follow_member_$schoolId"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) GoldLight else EmeraldDeep,
                        contentColor = if (isFollowing) EmeraldDeep else GoldLight
                    )
                ) {
                    Icon(
                        if (isFollowing) Icons.Default.HowToReg else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFollowing) "Following ✓" else "Follow")
                }
                OutlinedButton(
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("chat_member_$schoolId"),
                    border = BorderStroke(1.dp, feedColors.accentEmeraldText)
                ) {
                    Icon(Icons.Default.Forum, contentDescription = null, tint = feedColors.accentEmeraldText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hira (Chat)", color = feedColors.accentEmeraldText, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DirectMemberChatDialog(
    activeUser: UserAccountEntity?,
    targetMember: UserAccountEntity,
    allMessages: List<SchoolMessageEntity>,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val myId = activeUser?.schoolIdNo?.ifBlank { activeUser.email }?.uppercase().orEmpty()
    val targetId = targetMember.schoolIdNo.ifBlank { targetMember.email }.uppercase()
    val threadKey = remember(myId, targetId) { listOf(myId, targetId).sorted().joinToString("|") }
    val threadMessages = remember(allMessages, threadKey) {
        allMessages.filter { it.subject == "CHAT:$threadKey" }.sortedBy { it.createdAt }
    }
    var draft by remember { mutableStateOf("") }
    val targetRole = enumValues<UserRole>().firstOrNull { it.name == targetMember.role }?.label ?: targetMember.role

    val feedColors = rememberDhFeedColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = feedColors.cardSurface,
        title = {
            Column {
                Text("Hira (Chat) • ${targetMember.fullName}", style = MaterialTheme.typography.titleMedium, color = feedColors.titleText)
                Text("$targetId • $targetRole", style = MaterialTheme.typography.labelSmall, color = if (feedColors.isDark) GoldLight else GoldDark)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (threadMessages.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Assalamu Alaikum! Fara hira mai albarka da ${targetMember.fullName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = feedColors.mutedText
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        threadMessages.forEach { msg ->
                            val isMine = msg.senderName.contains("($myId)", ignoreCase = true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isMine) EmeraldDeep else if (feedColors.isDark) feedColors.background else EmeraldSoft,
                                    border = if (!isMine && feedColors.isDark) BorderStroke(1.dp, feedColors.cardBorder) else null,
                                    modifier = Modifier.widthIn(max = 260.dp)
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMine) PureWhite else feedColors.bodyText
                                        )
                                        Text(
                                            text = msg.timestampLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) GoldLight else feedColors.mutedText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Rubuta saƙo (Write message)...") },
                    modifier = Modifier.fillMaxWidth().testTag("direct_chat_input"),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("direct_chat_send"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = GoldLight)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = feedColors.accentEmeraldText) }
        }
    )
}

@Composable
private fun FollowDirectoryRow(
    name: String,
    subtitle: String,
    badge: String,
    isFollowing: Boolean,
    onToggle: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
        border = BorderStroke(1.dp, feedColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PersonPhotoAvatar("", name, size = 44.dp)
            Column(Modifier.weight(1f)) {
                StatusPill(badge, feedColors.softEmeraldSurface, feedColors.accentEmeraldText)
                Spacer(Modifier.height(4.dp))
                Text(name, style = MaterialTheme.typography.titleSmall, color = feedColors.titleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = feedColors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onToggle,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowing) GoldLight else EmeraldDeep,
                    contentColor = if (isFollowing) EmeraldDeep else GoldLight
                )
            ) {
                Text(if (isFollowing) "Following ✓" else "Follow")
            }
        }
    }
}

@Composable
fun ConfirmDeletePostDialog(
    post: CommunityPostEntity,
    language: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (language) {
                    AppLanguage.HAUSA -> "Goge Post / Bidiyo / Reel?"
                    AppLanguage.ARABIC -> "حذف المنشور أو الفيديو؟"
                    AppLanguage.ENGLISH -> "Delete Post / Media?"
                }
            )
        },
        text = {
            Text(
                when (language) {
                    AppLanguage.HAUSA -> "Ka tabbata kana son goge '${post.title}' daga cikin app da Cloud?"
                    AppLanguage.ARABIC -> "هل أنت متأكد من حذف '${post.title}' من التطبيق والسحابة؟"
                    AppLanguage.ENGLISH -> "Are you sure you want to permanently delete '${post.title}' from the app and Cloud?"
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_post"),
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Eh, Goge"
                        AppLanguage.ARABIC -> "نعم، حذف"
                        AppLanguage.ENGLISH -> "Delete"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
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

@Composable
fun CreateOrEditCommunityPostDialog(
    classes: List<SchoolClassEntity>,
    existingPost: CommunityPostEntity? = null,
    initialPostType: PostType = PostType.POST,
    confirmBeforePublish: Boolean = true,
    onDismiss: () -> Unit,
    onPublish: (
        classTag: String,
        postType: PostType,
        title: String,
        caption: String,
        mediaUri: String,
        mediaType: String,
        eventDate: String
    ) -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val isEditing = existingPost != null
    var showPublishConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var postType by remember(existingPost, initialPostType) {
        mutableStateOf(
            enumValues<PostType>().firstOrNull { it.name == existingPost?.postType } ?: initialPostType
        )
    }
    var selectedClass by remember(existingPost) {
        mutableStateOf(existingPost?.classTag?.ifBlank { "All Classes" } ?: "All Classes")
    }
    var title by remember(existingPost) { mutableStateOf(existingPost?.title.orEmpty()) }
    var caption by remember(existingPost) { mutableStateOf(existingPost?.caption.orEmpty()) }
    var eventDate by remember(existingPost) { mutableStateOf(existingPost?.eventDateLabel.orEmpty()) }
    var mediaUri by remember(existingPost) { mutableStateOf(existingPost?.mediaUri.orEmpty()) }
    var mediaType by remember(existingPost) { mutableStateOf(existingPost?.mediaType?.ifBlank { "TEXT" } ?: "TEXT") }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            // Persist inside app-internal storage so Posts, Reels & Videos survive updates & restarts
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = false)
            if (copied != null) {
                mediaUri = copied.fileUri
                mediaType = if (copied.mimeType.startsWith("video")) "VIDEO" else "IMAGE"
            } else {
                mediaUri = uri.toString()
                val mime = context.contentResolver.getType(uri).orEmpty()
                mediaType = if (mime.startsWith("video")) "VIDEO" else "IMAGE"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEditing) {
                    when (language) {
                        AppLanguage.HAUSA -> "Gyara / Sauya Post, Reel ko Bidiyo"
                        AppLanguage.ARABIC -> "تعديل أو استبدال منشور / ريل / فيديو"
                        AppLanguage.ENGLISH -> "Edit / Replace Post, Reel or Video"
                    }
                } else {
                    when (language) {
                        AppLanguage.HAUSA -> "Saka Post, Reel ko Bidiyo"
                        AppLanguage.ARABIC -> "مشاركة منشور أو ريل أو فيديو"
                        AppLanguage.ENGLISH -> "Share Post, Reel or Video"
                    }
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Format", style = MaterialTheme.typography.labelLarge)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PostType.entries.forEach { t ->
                        FilterChip(
                            selected = postType == t,
                            onClick = { postType = t },
                            label = { Text(t.label) }
                        )
                    }
                }

                if (classes.isNotEmpty()) {
                    Text("Class (Aji)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClass == "All Classes",
                                onClick = { selectedClass = "All Classes" },
                                label = { Text("All Classes") }
                            )
                        }
                        items(classes, key = { it.id }) { c ->
                            FilterChip(
                                selected = selectedClass == c.name,
                                onClick = { selectedClass = c.name },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    modifier = Modifier.fillMaxWidth().testTag("post_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption / Message *") },
                    modifier = Modifier.fillMaxWidth().testTag("post_caption_input"),
                    minLines = 3
                )
                if (postType == PostType.EVENT_HIGHLIGHT) {
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = { Text("Event Date / Hijri Info") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                OutlinedButton(
                    onClick = {
                        val visualType = if (postType == PostType.REEL || postType == PostType.VIDEO) {
                            ActivityResultContracts.PickVisualMedia.VideoOnly
                        } else {
                            ActivityResultContracts.PickVisualMedia.ImageAndVideo
                        }
                        mediaPicker.launch(PickVisualMediaRequest(visualType))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("post_replace_media_button")
                ) {
                    Icon(
                        if (postType == PostType.REEL || postType == PostType.VIDEO) Icons.Default.VideoLibrary else Icons.Default.PermMedia,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            mediaUri.isBlank() -> when (language) {
                                AppLanguage.HAUSA -> "Zaɓi Hoto ko Bidiyo"
                                AppLanguage.ARABIC -> "اختر صورة أو فيديو"
                                AppLanguage.ENGLISH -> "Attach Photo or Video Clip"
                            }
                            else -> when (language) {
                                AppLanguage.HAUSA -> "Sauya ($mediaType) ✓"
                                AppLanguage.ARABIC -> "استبدال ($mediaType) ✓"
                                AppLanguage.ENGLISH -> "Replace ($mediaType) ✓"
                            }
                        }
                    )
                }
                if (mediaUri.isNotBlank()) {
                    TextButton(
                        onClick = {
                            mediaUri = ""
                            mediaType = "TEXT"
                        },
                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).testTag("post_remove_media_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, null, tint = DangerRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Cire Media"
                                AppLanguage.ARABIC -> "إزالة الوسائط"
                                AppLanguage.ENGLISH -> "Remove Media"
                            },
                            color = DangerRed
                        )
                    }
                }
                validationError?.let { err ->
                    Text(err, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || caption.isBlank()) {
                        validationError = when (language) {
                            AppLanguage.HAUSA -> "Rubuta take da saƙo kafin wallafawa."
                            AppLanguage.ARABIC -> "يرجى كتابة العنوان والوصف قبل النشر."
                            AppLanguage.ENGLISH -> "Please enter both a title and caption."
                        }
                    } else {
                        validationError = null
                        if (confirmBeforePublish) {
                            showPublishConfirm = true
                        } else {
                            onPublish(selectedClass, postType, title.trim(), caption.trim(), mediaUri, mediaType, eventDate.trim())
                        }
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("publish_community_post"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
            ) {
                Text(
                    if (isEditing) {
                        when (language) {
                            AppLanguage.HAUSA -> "Ajiye Gyara"
                            AppLanguage.ARABIC -> "حفظ التعديلات"
                            AppLanguage.ENGLISH -> "Save Changes"
                        }
                    } else {
                        when (language) {
                            AppLanguage.HAUSA -> "Wallafa"
                            AppLanguage.ARABIC -> "نشر"
                            AppLanguage.ENGLISH -> "Publish"
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )

    if (showPublishConfirm) {
        ConfirmActionDialog(
            title = if (isEditing) {
                when (language) {
                    AppLanguage.HAUSA -> "Ajiye Gyara / Sauya?"
                    AppLanguage.ARABIC -> "حفظ التعديل أو الاستبدال؟"
                    AppLanguage.ENGLISH -> "Save Edit / Replacement?"
                }
            } else {
                when (language) {
                    AppLanguage.HAUSA -> "Wallafa Yanzu?"
                    AppLanguage.ARABIC -> "نشر الآن؟"
                    AppLanguage.ENGLISH -> "Publish Now?"
                }
            },
            message = if (isEditing) {
                "Save changes to \"${title.trim()}\" (${postType.label})?"
            } else {
                "Publish \"${title.trim()}\" (${postType.label}) to Campus Community?"
            },
            confirmTag = "confirm_publish_community_post_btn",
            onConfirm = {
                showPublishConfirm = false
                onPublish(selectedClass, postType, title.trim(), caption.trim(), mediaUri, mediaType, eventDate.trim())
            },
            onDismiss = { showPublishConfirm = false }
        )
    }
}
