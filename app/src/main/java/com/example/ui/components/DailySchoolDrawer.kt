package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OfficialSchoolHierarchy
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorBar
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

private data class DailyMenuEntry(
    val label: String,
    val route: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun DailySchoolDrawer(
    activeUser: UserAccountEntity?,
    currentRoute: String,
    islamicSoundsEnabled: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleIslamicSounds: (Boolean) -> Unit,
    onNavigate: (String) -> Unit,
    onSignOutPortal: () -> Unit,
    onCloseDrawer: () -> Unit,
    avatarDataUrl: String = "",
    immersiveFullscreenEnabled: Boolean = false,
    onToggleImmersiveFullscreen: ((Boolean) -> Unit)? = null,
    modernUiModeEnabled: Boolean = true,
    onToggleModernUiMode: ((Boolean) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val role = activeUser?.let { u -> enumValues<UserRole>().firstOrNull { it.name == u.role } }
    val isOwner = activeUser?.isSingleOwnerAccount() == true

    val dailyEntries = listOf(
        DailyMenuEntry(strings.menuHome, AppRoutes.HOME, Icons.Default.Home, "drawer_home"),
        DailyMenuEntry(strings.menuClassrooms, AppRoutes.CLASSROOMS, Icons.Default.School, "drawer_classrooms"),
        DailyMenuEntry(strings.menuCommunity, AppRoutes.COMMUNITY, Icons.Default.DynamicFeed, "drawer_community"),
        DailyMenuEntry(strings.menuMushafDocs, AppRoutes.DOCUMENTS_LIBRARY, Icons.Default.MenuBook, "drawer_mushaf"),
        DailyMenuEntry(strings.menuAttendanceDaily, AppRoutes.ATTENDANCE_DAILY, Icons.Default.FactCheck, "drawer_attendance"),
        DailyMenuEntry(strings.menuQuranReading, AppRoutes.QURAN_READING, Icons.Default.BookmarkAdded, "drawer_reading"),
        DailyMenuEntry(strings.menuHifzTracker, AppRoutes.QURAN_HIFZ, Icons.Default.AutoStories, "drawer_hifz"),
        DailyMenuEntry("Khatmul Qur'an & Walima", AppRoutes.KHATMUL_QURAN, Icons.Default.WorkspacePremium, "drawer_khatmul"),
        DailyMenuEntry(strings.menuTimetable, AppRoutes.TIMETABLE, Icons.Default.Schedule, "drawer_timetable"),
        DailyMenuEntry(strings.menuMessaging, AppRoutes.MESSAGING, Icons.Default.Forum, "drawer_messaging"),
        DailyMenuEntry(strings.menuAnnouncements, AppRoutes.ANNOUNCEMENTS, Icons.Default.Campaign, "drawer_announcements"),
        DailyMenuEntry(strings.menuFeesReceipts, AppRoutes.FEES_DASHBOARD, Icons.Default.Payments, "drawer_fees"),
        DailyMenuEntry(strings.menuGeminiAssistant, AppRoutes.GEMINI_ASSISTANT, Icons.Default.AutoAwesome, "drawer_gemini"),
        DailyMenuEntry(strings.menuGoogleBrowser, AppRoutes.IN_APP_BROWSER, Icons.Default.Public, "drawer_google"),
        DailyMenuEntry(strings.menuQuranGuidance40, AppRoutes.quranGuidance(0), Icons.Default.MenuBook, "drawer_guidance40"),
        DailyMenuEntry(strings.menuAccountProfile, AppRoutes.AUTH, Icons.Default.AccountCircle, "drawer_account")
    )

    ModalDrawerSheet(
        modifier = Modifier.widthIn(min = 290.dp, max = 330.dp),
        drawerContainerColor = CreamBackground,
        drawerContentColor = InkPrimary
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Emerald & Gold Academy Drawer Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldMedium)))
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.bismillah,
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = onCloseDrawer,
                            modifier = Modifier.size(48.dp).testTag("drawer_back_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backLabel,
                                tint = GoldLight
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (avatarDataUrl.isNotBlank()) {
                            UserAvatarCircle(
                                avatarDataUrl = avatarDataUrl,
                                fullName = activeUser?.fullName ?: strings.appTitle,
                                size = 48.dp
                            )
                        } else {
                            SchoolLogoEmblem(size = 48.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeUser?.fullName ?: strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    val userId = activeUser?.schoolIdNo
                                    if (!userId.isNullOrBlank()) {
                                        append(userId)
                                        append(" • ")
                                    }
                                    append(role?.let { strings.roleLabel(it) } ?: strings.appTitle)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Edition Badge (Owner Command Edition vs Public School Portal)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOwner) GoldAccent else PureWhite.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isOwner) Icons.Default.VerifiedUser else Icons.Default.School,
                                contentDescription = null,
                                tint = if (isOwner) EmeraldDeep else GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOwner) strings.ownerEditionBadge else strings.publicPortalBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOwner) EmeraldDeep else PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Instant Tri-Lingual Switcher (Hausa | Arabic | English)
                    LanguageSelectorBar(
                        selected = currentLanguage,
                        onSelect = onSelectLanguage,
                        darkSurface = true
                    )

                    // Quick Islamic Sound Toggle Pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("drawer_sound_toggle")
                            .clickable { onToggleIslamicSounds(!islamicSoundsEnabled) },
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (islamicSoundsEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (islamicSoundsEnabled) {
                                        strings.menuIslamicSoundsOn
                                    } else {
                                        strings.menuIslamicSoundsOff
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = islamicSoundsEnabled,
                                onCheckedChange = onToggleIslamicSounds,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldDeep,
                                    checkedTrackColor = GoldAccent
                                )
                            )
                        }
                    }

                    if (onToggleImmersiveFullscreen != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drawer_immersive_fullscreen_toggle")
                                .clickable { onToggleImmersiveFullscreen(!immersiveFullscreenEnabled) },
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (immersiveFullscreenEnabled) GoldAccent else GoldLight.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (immersiveFullscreenEnabled) {
                                            Icons.Default.FullscreenExit
                                        } else {
                                            Icons.Default.Fullscreen
                                        },
                                        contentDescription = null,
                                        tint = GoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.HAUSA -> if (immersiveFullscreenEnabled) "Cikakken Allo: A Kunne" else "Cikakken Allo (Fullscreen)"
                                            AppLanguage.ARABIC -> if (immersiveFullscreenEnabled) "ملء الشاشة: مفعّل" else "وضع ملء الشاشة"
                                            AppLanguage.ENGLISH -> if (immersiveFullscreenEnabled) "Fullscreen Mode: On" else "Immersive Fullscreen"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = immersiveFullscreenEnabled,
                                    onCheckedChange = onToggleImmersiveFullscreen,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EmeraldDeep,
                                        checkedTrackColor = GoldAccent
                                    )
                                )
                            }
                        }
                    }

                    if (onToggleModernUiMode != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drawer_modern_ui_toggle")
                                .clickable { onToggleModernUiMode(!modernUiModeEnabled) },
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (modernUiModeEnabled) GoldAccent else GoldLight.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = GoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.HAUSA -> if (modernUiModeEnabled) "Modern UI: A Kunne" else "Modern UI Mode"
                                            AppLanguage.ARABIC -> if (modernUiModeEnabled) "الوضع العصري: مفعّل" else "الوضع العصري"
                                            AppLanguage.ENGLISH -> if (modernUiModeEnabled) "Modern UI: On" else "Modern UI Mode"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = modernUiModeEnabled,
                                    onCheckedChange = onToggleModernUiMode,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EmeraldDeep,
                                        checkedTrackColor = GoldAccent
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Daily-Use Modules Scrollable List
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(
                            text = strings.menuDailyHeader,
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.menuDailySubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }

                items(dailyEntries, key = { it.tag }) { entry ->
                    val isSelected = currentRoute == entry.route ||
                        (entry.route.startsWith("quran_guidance") && currentRoute.startsWith("quran_guidance"))
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = entry.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        selected = isSelected,
                        onClick = {
                            onCloseDrawer()
                            onNavigate(entry.route)
                        },
                        icon = {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = entry.label
                            )
                        },
                        modifier = Modifier.testTag(entry.tag),
                        shape = RoundedCornerShape(12.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = EmeraldSoft,
                            selectedIconColor = EmeraldDeep,
                            selectedTextColor = EmeraldDeep,
                            unselectedContainerColor = CreamBackground,
                            unselectedIconColor = InkMuted,
                            unselectedTextColor = InkPrimary
                        )
                    )
                }

                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = BorderWarm
                    )
                }

                // Moved from Home: Rawdah & Darul Hikam Sections (7 Official Levels)
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.hikmahLevelsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        listOf("RAWDAH", "DARUL_HIKAM").forEach { sectionKey ->
                            val sectionLevels = OfficialSchoolHierarchy.officialLevels.filter { it.sectionKey == sectionKey }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onCloseDrawer()
                                        onNavigate(AppRoutes.QURAN_LEVELS)
                                    }
                                    .testTag("drawer_section_${sectionKey.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = OfficialSchoolHierarchy.sectionDisplayName(sectionKey, currentLanguage),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    sectionLevels.forEach { spec ->
                                        val lvlName = OfficialSchoolHierarchy.localizedLevelName(spec.orderIndex, spec.nameEn, currentLanguage)
                                        val targetLabel = OfficialSchoolHierarchy.localizedTargetLabel(spec.orderIndex, spec.targetLabelEn, currentLanguage)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${spec.orderIndex}. $lvlName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = targetLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldDark,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = BorderWarm
                    )
                }

                // Quick Access Modules link (moved from Home)
                item {
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = strings.dailyActionsHeader,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        selected = currentRoute == AppRoutes.ALL_MODULES,
                        onClick = {
                            onCloseDrawer()
                            onNavigate(AppRoutes.ALL_MODULES)
                        },
                        icon = {
                            Icon(Icons.Default.Apps, contentDescription = strings.dailyActionsHeader)
                        },
                        modifier = Modifier.testTag("drawer_all_modules"),
                        shape = RoundedCornerShape(12.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = EmeraldSoft,
                            selectedIconColor = EmeraldDeep,
                            selectedTextColor = EmeraldDeep,
                            unselectedContainerColor = CreamBackground,
                            unselectedIconColor = GoldDark,
                            unselectedTextColor = EmeraldDeep
                        )
                    )
                }

                item {
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = strings.signOutPortal,
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        selected = false,
                        onClick = {
                            onCloseDrawer()
                            onSignOutPortal()
                        },
                        icon = {
                            Icon(Icons.Default.Logout, contentDescription = strings.signOutPortal, tint = DangerRed)
                        },
                        modifier = Modifier.testTag("drawer_sign_out"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }
    }
}
