package com.example

import androidx.core.net.toUri
import com.example.ui.ai.DhAssistantPreset
import com.example.ui.ai.GeminiAssistantViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.screens.isAllowedBrowserScheme
import com.example.ui.screens.normalizeBrowserInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowserAndAssistantUpgradeTest {

    @Test
    fun normalizeBrowserInput_handlesUrlsDomainsAndQueries() {
        assertEquals("https://www.google.com/", normalizeBrowserInput(""))
        assertEquals("https://quran.com", normalizeBrowserInput("https://quran.com"))
        assertEquals("http://example.com", normalizeBrowserInput("http://example.com"))
        assertEquals("https://sunnah.com/bukhari", normalizeBrowserInput("sunnah.com/bukhari"))
        assertEquals(
            "https://www.google.com/search?q=Darul%20Hikam%2001",
            normalizeBrowserInput("Darul Hikam 01")
        )
    }

    @Test
    fun isAllowedBrowserScheme_blocksUnsafeSchemes() {
        assertTrue(isAllowedBrowserScheme("https://quran.com".toUri()))
        assertTrue(isAllowedBrowserScheme("http://example.com".toUri()))
        assertFalse(isAllowedBrowserScheme("javascript:alert(1)".toUri()))
        assertFalse(isAllowedBrowserScheme("file:///etc/passwd".toUri()))
        assertFalse(isAllowedBrowserScheme("content://com.example/secret".toUri()))
        assertFalse(isAllowedBrowserScheme("intent://scan".toUri()))
        assertFalse(isAllowedBrowserScheme(null))
    }

    @Test
    fun assistantPresets_haveTrilingualLabelsAndSystemAddons() {
        DhAssistantPreset.entries.forEach { preset ->
            assertTrue(preset.label(AppLanguage.ENGLISH).isNotBlank())
            assertTrue(preset.label(AppLanguage.HAUSA).isNotBlank())
            assertTrue(preset.label(AppLanguage.ARABIC).isNotBlank())
            assertTrue(preset.systemAddon().isNotBlank())
        }
        assertTrue(DhAssistantPreset.SHAWARMA_QUIZ.systemAddon().contains("Shawarma da Tambayoyi"))
        assertEquals("Shawarma da Tambayoyi", DhAssistantPreset.SHAWARMA_QUIZ.label(AppLanguage.HAUSA))
    }

    @Test
    fun assistantViewModel_enforcesLoginOnlyLockAndExportTranscript() {
        val guestVm = GeminiAssistantViewModel(loginOnlyMode = true)
        guestVm.selectPreset(DhAssistantPreset.SHAWARMA_QUIZ)
        assertEquals(DhAssistantPreset.GENERAL_DH01, guestVm.uiState.value.activePreset)

        val memberVm = GeminiAssistantViewModel(loginOnlyMode = false)
        memberVm.selectPreset(DhAssistantPreset.QURAN_ISLAMIC_STUDIES)
        assertEquals(DhAssistantPreset.QURAN_ISLAMIC_STUDIES, memberVm.uiState.value.activePreset)
        memberVm.stopGenerating()
        assertTrue(memberVm.exportTranscript().contains("Qur'an & Studies"))
    }
}
