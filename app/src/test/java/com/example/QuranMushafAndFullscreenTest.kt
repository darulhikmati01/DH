package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExtendedSettingsPrefs
import com.example.data.local.FullQuranRepository
import com.example.data.local.SessionPreferences
import com.example.data.model.MushafLibraryData
import com.example.data.model.ReaderShade
import com.example.data.model.TajweedRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranMushafAndFullscreenTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun fullQuranCorpusHas114Surahs604Pages30Juz60HizbAndValidHafsWarsh() = runTest {
        val corpus = FullQuranRepository.getCorpus(context)

        assertEquals(114, corpus.index.surahs.size)
        assertEquals(30, corpus.index.juzs.size)
        assertEquals(60, corpus.index.hizbs.size)
        assertEquals(604, corpus.ayahsByPage.keys.maxOrNull())
        assertEquals(1, corpus.ayahsByPage.keys.minOrNull())
        assertEquals(6236, corpus.allAyahs.size)

        // Page 1 must be Surah Al-Fatihah (1:1–7)
        val page1 = corpus.ayahsByPage[1].orEmpty()
        assertEquals(7, page1.size)
        assertTrue(page1.all { it.surahNumber == 1 })
        assertTrue(page1.all { it.hafsArabic.isNotBlank() && it.warshArabic.isNotBlank() })

        // Page 604 must contain Al-Ikhlas (112), Al-Falaq (113), and An-Nas (114)
        val page604 = corpus.ayahsByPage[604].orEmpty()
        val page604Surahs = page604.map { it.surahNumber }.toSet()
        assertTrue(112 in page604Surahs)
        assertTrue(113 in page604Surahs)
        assertTrue(114 in page604Surahs)
        assertTrue(page604.all { it.hafsArabic.isNotBlank() && it.warshArabic.isNotBlank() })
    }

    @Test
    fun surahPageAndJuzJumpsResolveCoherently() = runTest {
        val corpus = FullQuranRepository.getCorpus(context)

        for (surahNum in 1..114) {
            val meta = corpus.index.surahByNumber(surahNum)
            assertNotNull("Missing surah metadata for $surahNum", meta)
            val ayahs = corpus.ayahsBySurah[surahNum].orEmpty()
            assertTrue("Empty ayahs for surah $surahNum", ayahs.isNotEmpty())
            assertTrue("Surah startPage out of bounds for $surahNum", meta!!.startPage in 1..604)
        }

        for (pageNum in 1..604) {
            val ayahs = corpus.ayahsByPage[pageNum].orEmpty()
            assertTrue("Empty page $pageNum", ayahs.isNotEmpty())
        }

        for (juzNum in 1..30) {
            val meta = corpus.index.juzs.firstOrNull { it.number == juzNum }
            assertNotNull("Missing juz metadata for $juzNum", meta)
            val ayahs = corpus.ayahsByJuz[juzNum].orEmpty()
            assertTrue("Empty juz $juzNum", ayahs.isNotEmpty())
        }
    }

    @Test
    fun tajweedAnnotationsCoverAllSixRulesWithColorOnlySpansAndHighContrast() {
        val sample = buildString {
            append("إِنَّ ") // Ghunnah (نّ)
            append("مِنْ يَعْمَلْ ") // Idgham (نْ + ي)
            append("مِنْ قَبْلُ ") // Ikhfa (نْ + ق) + Qalqalah (بْ)
            append("مِنْ بَعْدِ ") // Iqlab (نْ + ب)
            append("الضَّآلِّينَ ") // Madd (آ)
            append("الرَّحْمَٰنِ") // Madd dagger alif (ٰ)
        }

        val lightPalette = MushafLibraryData.paletteFor(ReaderShade.PARCHMENT)
        val darkPalette = MushafLibraryData.paletteFor(ReaderShade.EMERALD_NIGHT)

        listOf(false to lightPalette.pageBackground, true to darkPalette.pageBackground).forEach { (isNight, bg) ->
            val annotated = MushafLibraryData.buildTajweedAnnotatedText(sample, isNightTheme = isNight)
            val emittedColors = annotated.spanStyles.map { it.item.color }.toSet()

            // Every span must be color-only (no fontWeight changes mid-word)
            annotated.spanStyles.forEach { range ->
                assertNull("Tajweed span must not override fontWeight", range.item.fontWeight)
            }

            // All 6 Tajweed rules must be emitted with strong readability contrast (>= 3.5)
            TajweedRule.entries.forEach { rule ->
                val expectedColor = MushafLibraryData.tajweedColor(rule, isNight)
                assertTrue(
                    "Missing Tajweed rule ${rule.name} (night=$isNight)",
                    expectedColor in emittedColors
                )
                val ratio = contrastRatio(expectedColor, bg)
                assertTrue(
                    "Low contrast $ratio for ${rule.name} (night=$isNight)",
                    ratio >= 3.5
                )
            }
        }
    }

    @Test
    fun immersiveFullscreenPreferencePersistsInSessionPreferences() = runTest {
        val prefs = SessionPreferences(context)
        val initial = prefs.extendedSettings.first()
        assertFalse(initial.immersiveFullscreenEnabled)

        prefs.updateExtendedSettings(ExtendedSettingsPrefs(immersiveFullscreenEnabled = true))
        val updated = prefs.extendedSettings.first()
        assertTrue(updated.immersiveFullscreenEnabled)

        prefs.updateExtendedSettings(updated.copy(immersiveFullscreenEnabled = false))
        assertFalse(prefs.extendedSettings.first().immersiveFullscreenEnabled)
    }

    @Test
    fun modernUiPresetAndIndividualFullscreenTogglesPersist() = runTest {
        val prefs = SessionPreferences(context)
        val disabledPreset = ExtendedSettingsPrefs().withModernUiPreset(false)
        prefs.updateExtendedSettings(disabledPreset)
        val loadedOff = prefs.extendedSettings.first()
        assertFalse(loadedOff.modernUiModeEnabled)
        assertFalse(loadedOff.chromeFullscreenEnabled)
        assertFalse(loadedOff.dhAssistantFullscreenEnabled)
        assertFalse(loadedOff.videoPlayerFullscreenEnabled)
        assertFalse(loadedOff.immersiveFullscreenEnabled)

        val enabledPreset = loadedOff.withModernUiPreset(true)
        prefs.updateExtendedSettings(enabledPreset)
        val loadedOn = prefs.extendedSettings.first()
        assertTrue(loadedOn.modernUiModeEnabled)
        assertTrue(loadedOn.chromeFullscreenEnabled)
        assertTrue(loadedOn.dhAssistantFullscreenEnabled)
        assertTrue(loadedOn.videoPlayerFullscreenEnabled)
        assertTrue(loadedOn.immersiveFullscreenEnabled)
    }
}
