package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.GoldDark

enum class SettingsSection {
    HOME,
    ACCOUNTS_CENTER,
    PRIVACY_SECURITY,
    NOTIFICATIONS,
    LANGUAGE_DISPLAY,
    SCHOOL_PREFERENCES,
    STORAGE_DATA,
    HELP_ABOUT,
    MODULES_DIRECTORY
}

data class SettingsCategoryMeta(
    val section: SettingsSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val badgeTint: Color,
    val keywords: String,
    val testTag: String
)

fun SettingsSection.titleFor(language: AppLanguage): String = when (this) {
    SettingsSection.HOME -> when (language) {
        AppLanguage.HAUSA -> "Saituna"
        AppLanguage.ARABIC -> "الإعدادات"
        AppLanguage.ENGLISH -> "Settings"
    }
    SettingsSection.ACCOUNTS_CENTER -> when (language) {
        AppLanguage.HAUSA -> "Cibiyar Asusu"
        AppLanguage.ARABIC -> "مركز الحسابات"
        AppLanguage.ENGLISH -> "Accounts Center"
    }
    SettingsSection.PRIVACY_SECURITY -> when (language) {
        AppLanguage.HAUSA -> "Sirri da Tsaro"
        AppLanguage.ARABIC -> "الخصوصية والأمان"
        AppLanguage.ENGLISH -> "Privacy & Security"
    }
    SettingsSection.NOTIFICATIONS -> when (language) {
        AppLanguage.HAUSA -> "Sanarwa"
        AppLanguage.ARABIC -> "الإشعارات"
        AppLanguage.ENGLISH -> "Notifications"
    }
    SettingsSection.LANGUAGE_DISPLAY -> when (language) {
        AppLanguage.HAUSA -> "Harshe da Kama"
        AppLanguage.ARABIC -> "اللغة والمظهر"
        AppLanguage.ENGLISH -> "App Language & Display"
    }
    SettingsSection.SCHOOL_PREFERENCES -> when (language) {
        AppLanguage.HAUSA -> "Zaɓuɓɓukan DH 01"
        AppLanguage.ARABIC -> "تفضيلات مدرسة DH 01"
        AppLanguage.ENGLISH -> "DH 01 School Preferences"
    }
    SettingsSection.STORAGE_DATA -> when (language) {
        AppLanguage.HAUSA -> "Ma'ajiyar Bayanai da Intanet"
        AppLanguage.ARABIC -> "التخزين والبيانات"
        AppLanguage.ENGLISH -> "Storage & Data"
    }
    SettingsSection.HELP_ABOUT -> when (language) {
        AppLanguage.HAUSA -> "Taimako da Bayani"
        AppLanguage.ARABIC -> "المساعدة وحول التطبيق"
        AppLanguage.ENGLISH -> "Help & About"
    }
    SettingsSection.MODULES_DIRECTORY -> when (language) {
        AppLanguage.HAUSA -> "Duk Sassan Makaranta"
        AppLanguage.ARABIC -> "دليل أقسام المدرسة"
        AppLanguage.ENGLISH -> "School Modules Directory"
    }
}

fun buildSettingsCategories(language: AppLanguage): List<SettingsCategoryMeta> = listOf(
    SettingsCategoryMeta(
        section = SettingsSection.ACCOUNTS_CENTER,
        title = SettingsSection.ACCOUNTS_CENTER.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Bayanan asusu, ID na makaranta, na'urori da fita"
            AppLanguage.ARABIC -> "الملف الشخصي، الرقم المدرسي، الأجهزة، تسجيل الخروج"
            AppLanguage.ENGLISH -> "Profile, School ID, devices, sessions & sign out"
        },
        icon = Icons.Default.ManageAccounts,
        badgeBg = Color(0xFFE7F0EB),
        badgeTint = EmeraldDeep,
        keywords = "account profile name school id email phone password login session device change lose multiple sign out logout deactivate delete asusu fita na'ura kalmar sirri",
        testTag = "settings_cat_accounts"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.PRIVACY_SECURITY,
        title = SettingsSection.PRIVACY_SECURITY.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Ganin bayani, maki, kulle manhaja da izini"
            AppLanguage.ARABIC -> "ظهور الملف، الدرجات، قفل التطبيق والأذونات"
            AppLanguage.ENGLISH -> "Visibility, app lock, security logs & permissions"
        },
        icon = Icons.Default.Lock,
        badgeBg = Color(0xFFE3F2ED),
        badgeTint = EmeraldMedium,
        keywords = "privacy security visibility profile score data sharing app lock pin blocked revoked permissions owner rbac sirri tsaro izini kulle",
        testTag = "settings_cat_privacy"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.NOTIFICATIONS,
        title = SettingsSection.NOTIFICATIONS.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Sanarwar halarta, kuɗi, jarrabawa da lokacin shiru"
            AppLanguage.ARABIC -> "تنبيهات الحضور والرسوم والاختبارات وساعات الهدوء"
            AppLanguage.ENGLISH -> "Alerts, sound, vibration, reminders & quiet hours"
        },
        icon = Icons.Default.Notifications,
        badgeBg = Color(0xFFF6EED9),
        badgeTint = GoldDark,
        keywords = "notification alert push sound vibration reminder attendance fee exam announcement quiet hours dnd health sanarwa sauti jijjiga shiru",
        testTag = "settings_cat_notifications"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.LANGUAGE_DISPLAY,
        title = SettingsSection.LANGUAGE_DISPLAY.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Hausa • العربية • English, girman rubutu da murya"
            AppLanguage.ARABIC -> "اللغة، المظهر، حجم الخط والأصوات الإسلامية"
            AppLanguage.ENGLISH -> "Language, theme, text size, voices & Tasbih sounds"
        },
        icon = Icons.Default.Palette,
        badgeBg = Color(0xFFE9F2EC),
        badgeTint = EmeraldDeep,
        keywords = "language hausa arabic english rtl theme dark light system font size text scale voice tts speech pitch tasbih islamic sound harshe murya sauti rubutu",
        testTag = "settings_cat_language_display"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.SCHOOL_PREFERENCES,
        title = SettingsSection.SCHOOL_PREFERENCES.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Riwayah, bidiyo, tabbatarwa da saitunan DH 01"
            AppLanguage.ARABIC -> "الرواية، تشغيل الفيديو، التأكيد وإعدادات المدرسة"
            AppLanguage.ENGLISH -> "Mushaf reading, video playback & official DH 01 config"
        },
        icon = Icons.Default.MenuBook,
        badgeBg = Color(0xFFF6EED9),
        badgeTint = GoldDark,
        keywords = "school dh 01 preferences mushaf hafs warsh video auto play scroll confirm actions fees bank whatsapp hijri khatmul registration format makaranta bidiyo kudi",
        testTag = "settings_cat_school_prefs"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.STORAGE_DATA,
        title = SettingsSection.STORAGE_DATA.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Sabuntawa, cache, ajiyar bayanai da low-data"
            AppLanguage.ARABIC -> "المزامنة، ذاكرة التخزين، النسخ الاحتياطي وتوفير البيانات"
            AppLanguage.ENGLISH -> "Update sync, cache, backup, low-data & diagnostics"
        },
        icon = Icons.Default.Storage,
        badgeBg = Color(0xFFE7F0EB),
        badgeTint = EmeraldMedium,
        keywords = "storage data sync update cache clear backup export cloud diagnostics owner command low data push pull repair bayanai sabuntawa",
        testTag = "settings_cat_storage"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.HELP_ABOUT,
        title = SettingsSection.HELP_ABOUT.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Bayani, tuntuɓa, dokoki da sigar app (v${com.example.BuildConfig.VERSION_NAME})"
            AppLanguage.ARABIC -> "معلومات المدرسة، الدعم، السياسات والإصدار"
            AppLanguage.ENGLISH -> "School info, support, privacy policy & version"
        },
        icon = Icons.Default.HelpOutline,
        badgeBg = Color(0xFFF6EED9),
        badgeTint = GoldDark,
        keywords = "help about faq support contact feedback privacy policy terms version dh 01 darul hikam01 assistant taimako bayani sigar dokoki",
        testTag = "settings_cat_help"
    ),
    SettingsCategoryMeta(
        section = SettingsSection.MODULES_DIRECTORY,
        title = SettingsSection.MODULES_DIRECTORY.titleFor(language),
        subtitle = when (language) {
            AppLanguage.HAUSA -> "Ɗalibai, malamai, azuzuwa, kuɗi da shahada"
            AppLanguage.ARABIC -> "الطلاب، المعلمون، الفصول، الرسوم والشهادات"
            AppLanguage.ENGLISH -> "Students, teachers, classes, fees, exams & campus"
        },
        icon = Icons.Default.Apps,
        badgeBg = Color(0xFFE7F0EB),
        badgeTint = EmeraldDeep,
        keywords = "modules directory rbac branches students admissions promotions teachers staff classes subjects quran levels khatmul exams certificates parent portal fees receipts analytics gallery calendar",
        testTag = "settings_cat_modules"
    )
)

fun buildOwnerShortcutMeta(language: AppLanguage): SettingsCategoryMeta = SettingsCategoryMeta(
    section = SettingsSection.STORAGE_DATA,
    title = when (language) {
        AppLanguage.HAUSA -> "Cibiyar Sarrafawa ta Owner"
        AppLanguage.ARABIC -> "تشخيص وتحكم المالك"
        AppLanguage.ENGLISH -> "Owner Command & Diagnostics"
    },
    subtitle = when (language) {
        AppLanguage.HAUSA -> "Sarrafa bayanai, gyara da tura sanarwar sabuntawa"
        AppLanguage.ARABIC -> "المزامنة السحابية، الإصلاح، وإشعارات التحديث"
        AppLanguage.ENGLISH -> "Cloud sync, repair tools & update broadcast controls"
    },
    icon = Icons.Default.AdminPanelSettings,
    badgeBg = Color(0xFFF6EED9),
    badgeTint = GoldDark,
    keywords = "owner command diagnostics cloud sync repair",
    testTag = "settings_owner_shortcut_row"
)
