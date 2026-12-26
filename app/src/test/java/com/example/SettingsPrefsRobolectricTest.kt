package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExtendedSettingsPrefs
import com.example.data.local.SessionPreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.screens.settings.SettingsSection
import com.example.ui.screens.settings.buildSettingsCategories
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsPrefsRobolectricTest {

    @Test
    fun extendedSettingsPersistAcrossReadsAndClampFontScale() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SessionPreferences(context)

        val updated = ExtendedSettingsPrefs(
            quietHoursEnabled = true,
            quietHoursLabel = "23:00 – 05:30",
            notificationVibrationEnabled = false,
            profileVisibility = "ADMINS_ONLY",
            scoreVisibility = "PRIVATE",
            dataSharingEnabled = true,
            appLockEnabled = true,
            displayThemeMode = "DARK",
            fontScale = 1.9f, // should clamp to 1.25f
            defaultMushafRiwayah = "WARSH",
            lowDataMode = true
        )
        prefs.updateExtendedSettings(updated)

        val loaded = prefs.extendedSettings.first()
        assertTrue(loaded.quietHoursEnabled)
        assertEquals("23:00 – 05:30", loaded.quietHoursLabel)
        assertFalse(loaded.notificationVibrationEnabled)
        assertEquals("ADMINS_ONLY", loaded.profileVisibility)
        assertEquals("PRIVATE", loaded.scoreVisibility)
        assertTrue(loaded.dataSharingEnabled)
        assertTrue(loaded.appLockEnabled)
        assertEquals("DARK", loaded.displayThemeMode)
        assertEquals(1.25f, loaded.fontScale, 0.001f)
        assertEquals("WARSH", loaded.defaultMushafRiwayah)
        assertTrue(loaded.lowDataMode)
    }

    @Test
    fun settingsCatalogContainsAllSevenCoreSectionsAndNoOffDomainCopy() {
        val languages = listOf(AppLanguage.HAUSA, AppLanguage.ARABIC, AppLanguage.ENGLISH)
        val required = setOf(
            SettingsSection.ACCOUNTS_CENTER,
            SettingsSection.PRIVACY_SECURITY,
            SettingsSection.NOTIFICATIONS,
            SettingsSection.LANGUAGE_DISPLAY,
            SettingsSection.SCHOOL_PREFERENCES,
            SettingsSection.STORAGE_DATA,
            SettingsSection.HELP_ABOUT,
            SettingsSection.MODULES_DIRECTORY
        )
        languages.forEach { lang ->
            val categories = buildSettingsCategories(lang)
            assertEquals(required, categories.map { it.section }.toSet())
            categories.forEach { cat ->
                assertFalse(cat.title.contains("shawarma", ignoreCase = true))
                assertFalse(cat.subtitle.contains("shawarma", ignoreCase = true))
                assertFalse(cat.keywords.contains("shawarma", ignoreCase = true))
            }
        }
    }
}
