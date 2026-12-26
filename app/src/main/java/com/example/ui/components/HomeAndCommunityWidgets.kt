package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnouncementEntity
import com.example.data.model.CalendarEventEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.GuidanceCategory
import com.example.data.model.PostType
import com.example.data.model.QuranHadithRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*
import kotlinx.coroutines.delay

enum class CommunityFeedFilter(val testKey: String) {
    ALL("all"),
    ANNOUNCEMENTS("announcements"),
    LESSONS("lessons"),
    REELS("reels"),
    EVENTS("events"),
    MEMBERS("members");

    fun label(language: AppLanguage): String = when (this) {
        ALL -> when (language) {
            AppLanguage.HAUSA -> "Duka"
            AppLanguage.ARABIC -> "الكل"
            AppLanguage.ENGLISH -> "All"
        }
        ANNOUNCEMENTS -> when (language) {
            AppLanguage.HAUSA -> "Sanarwa"
            AppLanguage.ARABIC -> "الإعلانات"
            AppLanguage.ENGLISH -> "Announcements"
        }
        LESSONS -> when (language) {
            AppLanguage.HAUSA -> "Darussa"
            AppLanguage.ARABIC -> "الدروس"
            AppLanguage.ENGLISH -> "Lessons"
        }
        REELS -> when (language) {
            AppLanguage.HAUSA -> "Reels"
            AppLanguage.ARABIC -> "ريلز"
            AppLanguage.ENGLISH -> "Reels"
        }
        EVENTS -> when (language) {
            AppLanguage.HAUSA -> "Ayyuka"
            AppLanguage.ARABIC -> "الفعاليات"
            AppLanguage.ENGLISH -> "Events"
        }
        MEMBERS -> when (language) {
            AppLanguage.HAUSA -> "Hira / Follow"
            AppLanguage.ARABIC -> "المحادثة"
            AppLanguage.ENGLISH -> "Members"
        }
    }
}

fun matchesCommunityPostFilter(post: CommunityPostEntity, filter: CommunityFeedFilter): Boolean {
    return when (filter) {
        CommunityFeedFilter.ALL -> true
        CommunityFeedFilter.REELS ->
            post.postType == PostType.REEL.name ||
                post.postType == PostType.VIDEO.name ||
                post.mediaType == "VIDEO"
        CommunityFeedFilter.EVENTS ->
            post.postType == PostType.EVENT_HIGHLIGHT.name || post.eventDateLabel.isNotBlank()
        CommunityFeedFilter.ANNOUNCEMENTS ->
            post.authorRole.equals("SUPER_ADMIN", ignoreCase = true) ||
                post.authorRole.equals("ADMIN", ignoreCase = true) ||
                post.authorRole.equals("DIRECTOR", ignoreCase = true) ||
                post.authorName.contains("Darul Hikam", ignoreCase = true) ||
                post.title.contains("Notice", ignoreCase = true) ||
                post.title.contains("Announcement", ignoreCase = true) ||
                post.title.contains("Sanarwa", ignoreCase = true)
        CommunityFeedFilter.LESSONS ->
            post.postType == PostType.LIVE_CLASS.name ||
                (post.classTag.isNotBlank() && !post.classTag.equals("All Classes", ignoreCase = true)) ||
                post.authorRole.equals("TEACHER", ignoreCase = true)
        CommunityFeedFilter.MEMBERS -> false
    }
}

/**
 * WhatsApp + Facebook hybrid Top App Bar for DH 01 Home screen.
 * EmeraldDeep (#123D2B) header with GoldAccent (#C9A44C) accents, search toggle,
 * notification bell with unread badge, and user avatar profile shortcut.
 */
@Composable
fun DhHomeHybridTopBar(
    schoolTitle: String,
    subtitle: String,
    unreadCount: Int,
    avatarDataUrl: String,
    userFullName: String,
    isOwner: Boolean,
    language: AppLanguage,
    searchActive: Boolean,
    searchQuery: String,
    onSearchToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Surface(
        color = EmeraldDeep,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Logo + DH 01 Title on the left (tapping opens Daily Slide Menu)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenMenu)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("home_open_daily_menu"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.testTag("hero_dh_top_left_logo")) {
                        SchoolLogoEmblem(size = 38.dp, transparent = true)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = schoolTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isOwner) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "@Darul Hikam 01 Owner",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick Search Icon
                IconButton(
                    onClick = onSearchToggle,
                    modifier = Modifier.testTag("home_search_btn")
                ) {
                    Icon(
                        imageVector = if (searchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = when (language) {
                            AppLanguage.HAUSA -> "Bincika"
                            AppLanguage.ARABIC -> "بحث"
                            AppLanguage.ENGLISH -> "Quick Search"
                        },
                        tint = GoldLight
                    )
                }

                // Notification Bell with Live Badge
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("topbar_notifications")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = GoldAccent,
                                    contentColor = EmeraldDeep
                                ) {
                                    Text(
                                        text = if (unreadCount > 99) "99+" else "$unreadCount",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = LocalAppStrings.current.notificationsDesc,
                            tint = GoldLight
                        )
                    }
                }

                // Circular User Avatar / Profile Shortcut
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("topbar_account"),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatarCircle(
                        avatarDataUrl = avatarDataUrl,
                        fullName = userFullName.ifBlank { "DH" },
                        size = 36.dp
                    )
                }
            }

            AnimatedVisibility(
                visible = searchActive,
                enter = expandVertically(animationSpec = spring()),
                exit = shrinkVertically(animationSpec = spring())
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Bincika sanarwa, posts, saƙo, ko darasi..."
                                AppLanguage.ARABIC -> "ابحث في الإعلانات والمنشورات والرسائل..."
                                AppLanguage.ENGLISH -> "Search announcements, posts, messages, classes..."
                            },
                            color = GoldLight.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldAccent) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = GoldLight)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = EmeraldMedium.copy(alpha = 0.55f),
                        unfocusedContainerColor = EmeraldMedium.copy(alpha = 0.42f),
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = GoldAccent.copy(alpha = 0.55f),
                        cursorColor = GoldLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                        .testTag("home_search_input")
                )
            }

            // Signature subtle GoldAccent bottom hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                GoldAccent.copy(alpha = 0.2f),
                                GoldAccent,
                                GoldAccent.copy(alpha = 0.2f)
                            )
                        )
                    )
            )
        }
    }
}

private data class QuickActionShortcut(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val route: String,
    val isGold: Boolean = false
)

/**
 * Horizontal scrolling Quick Actions Strip for the DH 01 Home screen.
 */
@Composable
fun DhQuickActionsStrip(
    language: AppLanguage,
    onNavigate: (String) -> Unit
) {
    val feedColors = rememberDhFeedColors()
    val shortcuts = remember(language) {
        listOf(
            QuickActionShortcut(
                key = "classrooms",
                label = when (language) {
                    AppLanguage.HAUSA -> "Azuzuwa"
                    AppLanguage.ARABIC -> "الفصول"
                    AppLanguage.ENGLISH -> "Classrooms"
                },
                icon = Icons.Default.School,
                route = AppRoutes.CLASSROOMS
            ),
            QuickActionShortcut(
                key = "attendance",
                label = when (language) {
                    AppLanguage.HAUSA -> "Halarta"
                    AppLanguage.ARABIC -> "الحضور"
                    AppLanguage.ENGLISH -> "Attendance"
                },
                icon = Icons.Default.FactCheck,
                route = AppRoutes.ATTENDANCE_DAILY
            ),
            QuickActionShortcut(
                key = "quran_reader",
                label = when (language) {
                    AppLanguage.HAUSA -> "Al-Qur'ani"
                    AppLanguage.ARABIC -> "القرآن"
                    AppLanguage.ENGLISH -> "Qur'an"
                },
                icon = Icons.AutoMirrored.Filled.MenuBook,
                route = AppRoutes.QURAN_READING,
                isGold = true
            ),
            QuickActionShortcut(
                key = "hifz_tracker",
                label = when (language) {
                    AppLanguage.HAUSA -> "Hadda"
                    AppLanguage.ARABIC -> "الحفظ"
                    AppLanguage.ENGLISH -> "Hifz"
                },
                icon = Icons.Default.Psychology,
                route = AppRoutes.QURAN_HIFZ
            ),
            QuickActionShortcut(
                key = "fees_receipts",
                label = when (language) {
                    AppLanguage.HAUSA -> "Kuɗi & Rasit"
                    AppLanguage.ARABIC -> "الرسوم"
                    AppLanguage.ENGLISH -> "Fees"
                },
                icon = Icons.Default.ReceiptLong,
                route = AppRoutes.FEES_DASHBOARD,
                isGold = true
            ),
            QuickActionShortcut(
                key = "dh_ai",
                label = "DH AI",
                icon = Icons.Default.AutoAwesome,
                route = AppRoutes.GEMINI_ASSISTANT
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = feedColors.cardSurface,
        border = BorderStroke(1.dp, feedColors.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("home_quick_actions_strip")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(shortcuts, key = { it.key }) { item ->
                Column(
                    modifier = Modifier
                        .widthIn(min = 66.dp, max = 82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(item.route) }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("home_shortcut_${item.key}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (item.isGold) {
                                    if (feedColors.isDark) EmeraldDeep else GoldLight
                                } else {
                                    if (feedColors.isDark) EmeraldMedium.copy(alpha = 0.55f) else EmeraldSoft
                                }
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (item.isGold) GoldAccent else EmeraldMedium.copy(alpha = 0.45f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (item.isGold) {
                                if (feedColors.isDark) GoldAccent else GoldDark
                            } else {
                                if (feedColors.isDark) GoldLight else EmeraldDeep
                            },
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = feedColors.bodyText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class HighlightTile(
    val id: String,
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val ringColor: Color,
    val onClick: () -> Unit
)

/**
 * WhatsApp Status-style "Today's Highlights" horizontal strip with circular gold-bordered cards
 * for daily Qur'an/Hadith reminder, announcements, and upcoming calendar events.
 */
@Composable
fun DhTodaysHighlightsRow(
    language: AppLanguage,
    isOwner: Boolean,
    announcements: List<AnnouncementEntity>,
    calendarEvents: List<CalendarEventEntity>,
    onOpenGuidance: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenOwnerCommand: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    val tiles = remember(language, isOwner, announcements, calendarEvents) {
        buildList {
            add(
                HighlightTile(
                    id = "guidance",
                    title = when (language) {
                        AppLanguage.HAUSA -> "Ayah & Hadisi"
                        AppLanguage.ARABIC -> "آية وحديث"
                        AppLanguage.ENGLISH -> "Qur'an/Hadith"
                    },
                    badge = "40",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    ringColor = GoldAccent,
                    onClick = onOpenGuidance
                )
            )
            if (isOwner) {
                add(
                    HighlightTile(
                        id = "owner_cmd",
                        title = "@DH 01",
                        badge = "CMD",
                        icon = Icons.Default.Terminal,
                        ringColor = GoldAccent,
                        onClick = onOpenOwnerCommand
                    )
                )
            }
            announcements.take(3).forEachIndexed { i, ann ->
                add(
                    HighlightTile(
                        id = "ann_${ann.id}",
                        title = ann.title.ifBlank { "Notice ${i + 1}" },
                        badge = when (language) {
                            AppLanguage.HAUSA -> "Sabon"
                            AppLanguage.ARABIC -> "جديد"
                            AppLanguage.ENGLISH -> "Notice"
                        },
                        icon = Icons.Default.Campaign,
                        ringColor = GoldAccent,
                        onClick = onOpenAnnouncements
                    )
                )
            }
            if (announcements.isEmpty()) {
                add(
                    HighlightTile(
                        id = "ann_empty",
                        title = when (language) {
                            AppLanguage.HAUSA -> "Sanarwa"
                            AppLanguage.ARABIC -> "الإعلانات"
                            AppLanguage.ENGLISH -> "Notices"
                        },
                        badge = "DH",
                        icon = Icons.Default.Campaign,
                        ringColor = GoldAccent,
                        onClick = onOpenAnnouncements
                    )
                )
            }
            calendarEvents.take(3).forEach { ev ->
                add(
                    HighlightTile(
                        id = "ev_${ev.id}",
                        title = ev.title,
                        badge = ev.dateLabel.take(6).ifBlank { "Event" },
                        icon = Icons.Default.Event,
                        ringColor = EmeraldMedium,
                        onClick = onOpenCalendar
                    )
                )
            }
            if (calendarEvents.isEmpty()) {
                add(
                    HighlightTile(
                        id = "ev_empty",
                        title = when (language) {
                            AppLanguage.HAUSA -> "Kalanda"
                            AppLanguage.ARABIC -> "التقويم"
                            AppLanguage.ENGLISH -> "Calendar"
                        },
                        badge = "Hijri",
                        icon = Icons.Default.CalendarMonth,
                        ringColor = EmeraldMedium,
                        onClick = onOpenCalendar
                    )
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = feedColors.cardSurface,
        border = BorderStroke(1.dp, feedColors.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("home_highlights_strip")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Muhimman Yau"
                            AppLanguage.ARABIC -> "أبرز أحداث اليوم"
                            AppLanguage.ENGLISH -> "Today's Highlights"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = feedColors.titleText
                    )
                }
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Danna don budewa"
                        AppLanguage.ARABIC -> "اضغط للعرض"
                        AppLanguage.ENGLISH -> "Tap to view"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = feedColors.mutedText
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tiles, key = { it.id }) { tile ->
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = tile.onClick)
                            .padding(vertical = 2.dp)
                            .testTag("home_highlight_${tile.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomCenter) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.5.dp,
                                        brush = Brush.sweepGradient(
                                            colors = listOf(GoldAccent, EmeraldMedium, GoldAccent)
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(EmeraldDeep, EmeraldMedium)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = GoldLight,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldAccent,
                                border = BorderStroke(1.dp, feedColors.cardSurface),
                                modifier = Modifier.offset(y = 5.dp)
                            ) {
                                Text(
                                    text = tile.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = feedColors.bodyText,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean dialog displaying the authentic 4x10 Qur'an & Sahih Hadith reminder deck
 * opened from the Today's Highlights status tile.
 */
@Composable
fun DhGuidanceSpotlightDialog(
    onOpenFullGuidance: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val categories = GuidanceCategory.entries
    var selectedCatIndex by remember { mutableIntStateOf(0) }
    var currentItemIndex by remember { mutableIntStateOf(0) }
    val activeCategory = categories[selectedCatIndex]
    val entries = remember(activeCategory) { QuranHadithRepository.byCategory(activeCategory) }
    val safeIndex = currentItemIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val spotlight = entries.getOrNull(safeIndex)
    val tabLabels = remember(strings) {
        listOf(strings.catQuranMerit, strings.catQuranWarning, strings.catHadithMerit, strings.catHadithWarning)
    }

    LaunchedEffect(selectedCatIndex, entries.size) {
        if (entries.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6500L)
            currentItemIndex = (currentItemIndex + 1) % entries.size
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EmeraldDeep,
        titleContentColor = PureWhite,
        textContentColor = PureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = GoldAccent)
                Text(strings.bismillah, color = GoldLight, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(listOf(0, 1), listOf(2, 3)).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { idx ->
                            val isSelected = idx == selectedCatIndex
                            val cat = categories[idx]
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        selectedCatIndex = idx
                                        currentItemIndex = 0
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected && cat.isWarning -> DangerRed
                                    isSelected -> GoldAccent
                                    else -> PureWhite.copy(alpha = 0.12f)
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = tabLabels[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected && !cat.isWarning) EmeraldDeep else PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
                if (spotlight != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${spotlight.number}/10 • ${spotlight.sourceRef} • ${spotlight.authenticityOrSurah}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = spotlight.arabicText,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp),
                                    color = PureWhite
                                )
                            }
                            Text(
                                text = spotlight.hausaTranslation,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.92f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { currentItemIndex = if (safeIndex > 0) safeIndex - 1 else entries.lastIndex }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = strings.backLabel, tint = GoldLight)
                                }
                                IconButton(
                                    onClick = { currentItemIndex = if (safeIndex < entries.lastIndex) safeIndex + 1 else 0 }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.readAll40Btn, tint = GoldLight)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onOpenFullGuidance(selectedCatIndex) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = EmeraldDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.readAll40Btn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.backLabel, color = GoldLight)
            }
        }
    )
}

/**
 * Facebook-style "Create Post" Composer Bar at the top of the Community feed.
 */
@Composable
fun DhCommunityComposerBar(
    avatarDataUrl: String,
    userFullName: String,
    language: AppLanguage,
    onCreatePost: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = feedColors.cardSurface,
        border = BorderStroke(1.dp, feedColors.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("community_composer_bar")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatarCircle(
                    avatarDataUrl = avatarDataUrl,
                    fullName = userFullName.ifBlank { "DH" },
                    size = 42.dp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (feedColors.isDark) DarkSurface else CreamBackground,
                    border = BorderStroke(1.dp, feedColors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCreatePost)
                        .testTag("community_composer_prompt")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Raba sabon bayani ko darasi..."
                                AppLanguage.ARABIC -> "شارك تحديثاً أو درساً..."
                                AppLanguage.ENGLISH -> "Share an update..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = feedColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = feedColors.divider, thickness = 0.8.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ComposerQuickAction(
                    icon = Icons.Default.PhotoLibrary,
                    label = when (language) {
                        AppLanguage.HAUSA -> "Hoto"
                        AppLanguage.ARABIC -> "صورة"
                        AppLanguage.ENGLISH -> "Photo"
                    },
                    iconTint = EmeraldMedium,
                    tag = "community_composer_photo",
                    onClick = onPickPhoto,
                    modifier = Modifier.weight(1f)
                )
                ComposerQuickAction(
                    icon = Icons.Default.VideoCall,
                    label = when (language) {
                        AppLanguage.HAUSA -> "Bidiyo / Reel"
                        AppLanguage.ARABIC -> "فيديو / ريل"
                        AppLanguage.ENGLISH -> "Video / Reel"
                    },
                    iconTint = GoldAccent,
                    tag = "community_composer_video",
                    onClick = onPickVideo,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ComposerQuickAction(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedColors = rememberDhFeedColors()
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = feedColors.bodyText,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Horizontal filter chip row for Community screen:
 * All, Announcements, Lessons, Reels, Events (+ Members/Chat).
 * Selected chip uses EmeraldDeep (#123D2B) background with GoldLight (#F6EED9) text.
 */
@Composable
fun DhFeedFilterChipsRow(
    selectedFilter: CommunityFeedFilter,
    language: AppLanguage,
    onSelect: (CommunityFeedFilter) -> Unit
) {
    val feedColors = rememberDhFeedColors()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(CommunityFeedFilter.entries, key = { it.name }) { filter ->
            val selected = selectedFilter == filter
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) feedColors.chipSelectedBg else feedColors.chipUnselectedBg,
                border = BorderStroke(
                    width = if (selected) 1.2.dp else 1.dp,
                    color = if (selected) feedColors.chipSelectedBorder else feedColors.chipUnselectedBorder
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(filter) }
                    .testTag("community_filter_${filter.testKey}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label(language),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) feedColors.chipSelectedFg else feedColors.chipUnselectedFg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
