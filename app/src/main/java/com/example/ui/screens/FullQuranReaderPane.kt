package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.model.MushafLibraryData
import com.example.data.model.MushafRiwayah
import com.example.data.model.ReaderShade
import com.example.data.model.ShadePalette
import com.example.data.model.TajweedRule
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.launch

enum class QuranScopeMode {
    SURAH,
    PAGE,
    JUZ,
    HIZB
}

enum class QuranTranslationDisplay {
    HAUSA,
    ENGLISH,
    BOTH,
    OFF
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullQuranReaderPane(
    riwayah: MushafRiwayah,
    selectedShade: ReaderShade,
    palette: ShadePalette,
    arabicFontSizeSp: Float,
    showTajweedColors: Boolean,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onSwitchRiwayah: (MushafRiwayah) -> Unit = {},
    onSelectShade: (ReaderShade) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleTajweed: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val currentFontSize by rememberUpdatedState(arabicFontSizeSp)

    var corpus by remember { mutableStateOf<FullQuranCorpus?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var readingPrefs by remember { mutableStateOf(FullQuranRepository.loadReadingPrefs(context)) }
    var scopeMode by remember { mutableStateOf(QuranScopeMode.PAGE) }
    var currentSurah by remember { mutableIntStateOf(readingPrefs.lastSurah) }
    var currentPage by remember { mutableIntStateOf(readingPrefs.lastPage) }
    var currentJuz by remember { mutableIntStateOf(readingPrefs.lastJuz) }
    var currentHizb by remember { mutableIntStateOf(readingPrefs.lastHizb) }

    var continuousMushafMode by remember { mutableStateOf(true) }
    var translationDisplay by remember { mutableStateOf(QuranTranslationDisplay.HAUSA) }
    var showSelectorSheet by remember { mutableStateOf(false) }
    var selectorInitialTab by remember { mutableIntStateOf(0) }
    var showReaderSettings by remember { mutableStateOf(false) }
    var showTajweedLegend by remember { mutableStateOf(false) }
    var inspectedAyah by remember { mutableStateOf<FullQuranAyah?>(null) }

    LaunchedEffect(Unit) {
        try {
            corpus = FullQuranRepository.getCorpus(context)
        } catch (e: Exception) {
            loadError = e.localizedMessage ?: "Failed to load Qur'an assets."
        }
    }

    fun persistSelection(surah: Int, page: Int, juz: Int, hizb: Int) {
        currentSurah = surah.coerceIn(1, 114)
        currentPage = page.coerceIn(1, 604)
        currentJuz = juz.coerceIn(1, 30)
        currentHizb = hizb.coerceIn(1, 60)
        val updated = readingPrefs.copy(
            lastSurah = currentSurah,
            lastPage = currentPage,
            lastJuz = currentJuz,
            lastHizb = currentHizb
        )
        readingPrefs = updated
        FullQuranRepository.saveReadingPrefs(context, updated)
        scope.launch { listState.scrollToItem(0) }
    }

    fun jumpToSurah(surahNum: Int) {
        val meta = corpus?.index?.surahByNumber(surahNum)
        scopeMode = QuranScopeMode.SURAH
        persistSelection(
            surah = surahNum,
            page = meta?.startPage ?: currentPage,
            juz = meta?.startJuz ?: currentJuz,
            hizb = meta?.startHizb ?: currentHizb
        )
    }

    fun jumpToPage(pageNum: Int) {
        val p = pageNum.coerceIn(1, 604)
        val firstAyah = corpus?.ayahsByPage?.get(p)?.firstOrNull()
        scopeMode = QuranScopeMode.PAGE
        persistSelection(
            surah = firstAyah?.surahNumber ?: currentSurah,
            page = p,
            juz = firstAyah?.juz ?: currentJuz,
            hizb = firstAyah?.hizb ?: currentHizb
        )
    }

    fun jumpToJuz(juzNum: Int) {
        val j = juzNum.coerceIn(1, 30)
        val meta = corpus?.index?.juzs?.firstOrNull { it.number == j }
        scopeMode = QuranScopeMode.JUZ
        persistSelection(
            surah = meta?.startSurah ?: currentSurah,
            page = meta?.startPage ?: currentPage,
            juz = j,
            hizb = meta?.startHizb ?: ((j - 1) * 2 + 1)
        )
    }

    fun jumpToHizb(hizbNum: Int) {
        val h = hizbNum.coerceIn(1, 60)
        val meta = corpus?.index?.hizbs?.firstOrNull { it.number == h }
        scopeMode = QuranScopeMode.HIZB
        persistSelection(
            surah = meta?.startSurah ?: currentSurah,
            page = meta?.startPage ?: currentPage,
            juz = meta?.juz ?: ((h - 1) / 2 + 1),
            hizb = h
        )
    }

    fun toggleCurrentBookmark() {
        val isPageMarked = currentPage in readingPrefs.bookmarkedPages
        val updatedPages = if (isPageMarked) {
            readingPrefs.bookmarkedPages - currentPage
        } else {
            readingPrefs.bookmarkedPages + currentPage
        }
        val updated = readingPrefs.copy(bookmarkedPages = updatedPages)
        readingPrefs = updated
        FullQuranRepository.saveReadingPrefs(context, updated)
        val msg = when (language) {
            AppLanguage.HAUSA -> if (isPageMarked) "An cire alamar Shafi $currentPage" else "An ajiye alamar Shafi $currentPage"
            AppLanguage.ARABIC -> if (isPageMarked) "تمت إزالة علامة الصفحة $currentPage" else "تم حفظ علامة الصفحة $currentPage"
            AppLanguage.ENGLISH -> if (isPageMarked) "Removed bookmark for Page $currentPage" else "Bookmarked Page $currentPage"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun toggleSurahBookmark(surahNum: Int) {
        val marked = surahNum in readingPrefs.bookmarkedSurahs
        val updatedSurahs = if (marked) {
            readingPrefs.bookmarkedSurahs - surahNum
        } else {
            readingPrefs.bookmarkedSurahs + surahNum
        }
        val updated = readingPrefs.copy(bookmarkedSurahs = updatedSurahs)
        readingPrefs = updated
        FullQuranRepository.saveReadingPrefs(context, updated)
    }

    val loadedCorpus = corpus
    if (loadedCorpus == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.pageBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loadError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = DangerRed, modifier = Modifier.size(40.dp))
                    Text(loadError.orEmpty(), color = palette.primaryText, textAlign = TextAlign.Center)
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = palette.accentColor)
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Ana buɗe Alƙur'ani mai girma (Surori 114, Shafuka 604)..."
                            AppLanguage.ARABIC -> "جارٍ فتح المصحف الشريف كاملاً (١١٤ سورة، ٦٠٤ صفحات)..."
                            AppLanguage.ENGLISH -> "Opening complete Noble Qur'an (114 Surahs, 604 Pages)..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val activeAyahs: List<FullQuranAyah> = remember(loadedCorpus, scopeMode, currentSurah, currentPage, currentJuz, currentHizb) {
        when (scopeMode) {
            QuranScopeMode.SURAH -> loadedCorpus.ayahsBySurah[currentSurah].orEmpty()
            QuranScopeMode.PAGE -> loadedCorpus.ayahsByPage[currentPage].orEmpty()
            QuranScopeMode.JUZ -> loadedCorpus.ayahsByJuz[currentJuz].orEmpty()
            QuranScopeMode.HIZB -> loadedCorpus.ayahsByHizb[currentHizb].orEmpty()
        }
    }

    // Group contiguous ayahs by Surah so every Surah transition displays its ornate banner
    val surahSections = remember(activeAyahs) {
        buildList {
            var currentNum = -1
            var bucket = mutableListOf<FullQuranAyah>()
            for (a in activeAyahs) {
                if (a.surahNumber != currentNum) {
                    if (bucket.isNotEmpty()) add(currentNum to bucket.toList())
                    currentNum = a.surahNumber
                    bucket = mutableListOf(a)
                } else {
                    bucket.add(a)
                }
            }
            if (bucket.isNotEmpty()) add(currentNum to bucket.toList())
        }
    }

    val headerAyah = activeAyahs.firstOrNull()
    val headerSurahMeta = headerAyah?.let { loadedCorpus.index.surahByNumber(it.surahNumber) }
    val displayPage = headerAyah?.page ?: currentPage
    val displayJuz = headerAyah?.juz ?: currentJuz
    val displayHizb = headerAyah?.hizb ?: currentHizb
    val isCurrentPageBookmarked = currentPage in readingPrefs.bookmarkedPages

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
    ) {
        // 1. Sleek Search + 4-Way Selector Header (hidden during distraction-free fullscreen reading)
        if (!isFullscreen) {
        Surface(
            color = palette.cardBackground,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, palette.borderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.badgeBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectorInitialTab = scopeMode.ordinal
                                showSelectorSheet = true
                            }
                            .testTag("quran_search_trigger")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentColor, modifier = Modifier.size(18.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Bincika Sura, Shafi, Juzu'i, Hizbi..."
                                    AppLanguage.ARABIC -> "ابحث بالسورة، الصفحة، الجزء، الحزب..."
                                    AppLanguage.ENGLISH -> "Search Surah, Page, Juz, Hizb..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { toggleCurrentBookmark() },
                        modifier = Modifier.testTag("mushaf_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isCurrentPageBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark current page",
                            tint = if (isCurrentPageBookmarked) GoldAccent else palette.accentColor
                        )
                    }

                    IconButton(
                        onClick = { showReaderSettings = true },
                        modifier = Modifier.testTag("mushaf_display_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Reader display settings",
                            tint = palette.accentColor
                        )
                    }
                }

                // 4-Way Selector Pills: Surah | Page | Juz | Hizb
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val labels = when (language) {
                        AppLanguage.HAUSA -> listOf("Sura", "Shafi", "Juzu'i", "Hizbi")
                        AppLanguage.ARABIC -> listOf("السورة", "الصفحة", "الجزء", "الحزب")
                        AppLanguage.ENGLISH -> listOf("Surah", "Page", "Juz", "Hizb")
                    }
                    val subValues = listOf(
                        "$currentSurah/114",
                        "$displayPage/604",
                        "$displayJuz/30",
                        "$displayHizb/60"
                    )
                    QuranScopeMode.entries.forEachIndexed { idx, mode ->
                        val active = scopeMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) EmeraldDeep else palette.pageBackground,
                            border = BorderStroke(1.dp, if (active) GoldAccent else palette.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectorInitialTab = idx
                                    showSelectorSheet = true
                                }
                                .testTag("quran_select_${mode.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = labels[idx],
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) GoldLight else palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subValues[idx],
                                    fontSize = 10.sp,
                                    color = if (active) PureWhite.copy(alpha = 0.85f) else palette.secondaryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Inline Quick Controls: Tajweed / Uthmani toggle | Legend | Riwayah | Fullscreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showTajweedColors,
                        onClick = onToggleTajweed,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_tajweed_switch"),
                        label = {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> if (showTajweedColors) "Tajweed" else "Uthmani"
                                    AppLanguage.ARABIC -> if (showTajweedColors) "تجويد ملون" else "عثماني"
                                    AppLanguage.ENGLISH -> if (showTajweedColors) "Colored Tajweed" else "Plain Uthmani"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showTajweedColors) Icons.Default.Palette else Icons.Default.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = showTajweedLegend,
                        onClick = { showTajweedLegend = !showTajweedLegend },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_tajweed_legend_toggle"),
                        label = {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Ma'anar Launi"
                                    AppLanguage.ARABIC -> "دليل الألوان"
                                    AppLanguage.ENGLISH -> "Color Legend"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    AssistChip(
                        onClick = {
                            val next = if (riwayah == MushafRiwayah.HAFS) MushafRiwayah.WARSH else MushafRiwayah.HAFS
                            onSwitchRiwayah(next)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_riwayah_quick_switch"),
                        label = {
                            Text(
                                text = if (riwayah == MushafRiwayah.HAFS) "Hafs → Warsh" else "Warsh → Hafs",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mushaf_fullscreen_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Fullscreen reading mode",
                            tint = palette.accentColor
                        )
                    }
                }

                // Toggleable 6-Rule Tajweed Color Legend Bar
                AnimatedVisibility(visible = showTajweedLegend) {
                    TajweedColorLegendBar(palette = palette, language = language)
                }
            }
        }
        }

        // 2. Main Illuminated Mushaf Reading Surface (with pinch-to-zoom font scaling)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            val next = (currentFontSize * zoom).coerceIn(18f, 42f)
                            onFontSizeChange(next)
                        }
                    }
                }
                .testTag("mushaf_reader_list_${riwayah.name.lowercase()}"),
            contentPadding = PaddingValues(
                horizontal = if (isFullscreen) 8.dp else 12.dp,
                vertical = if (isFullscreen) 6.dp else 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Running Printed-Mushaf Folio Header
            item(key = "folio_header") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.badgeBg,
                    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "الجزء ${MushafLibraryData.toArabicIndicNumber(displayJuz)} • الحزب ${MushafLibraryData.toArabicIndicNumber(displayHizb)}"
                                AppLanguage.HAUSA -> "Juzu'i $displayJuz • Hizbi $displayHizb"
                                AppLanguage.ENGLISH -> "Juz $displayJuz • Hizb $displayHizb"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentColor
                        )
                        Text(
                            text = headerSurahMeta?.nameArabic ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Text(
                            text = if (riwayah == MushafRiwayah.HAFS) "Hafs" else "Warsh",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    }
                }
            }

            if (continuousMushafMode) {
                // Authentic Continuous Mushaf Page Frame
                item(key = "mushaf_page_folio_${scopeMode}_${currentSurah}_${currentPage}_${currentJuz}_${currentHizb}_${riwayah}") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.cardBackground,
                        border = BorderStroke(2.dp, GoldAccent.copy(alpha = 0.8f)),
                        shadowElevation = 3.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(palette.cardBackground)
                                .padding(1.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                color = palette.cardBackground,
                                border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    surahSections.forEach { (sNum, sectionAyahs) ->
                                        val sMeta = loadedCorpus.index.surahByNumber(sNum)
                                        val startsAtBeginning = sectionAyahs.firstOrNull()?.ayahNumber == 1
                                        if (sMeta != null && startsAtBeginning) {
                                            OrnateSurahBanner(
                                                surah = sMeta,
                                                riwayah = riwayah,
                                                palette = palette,
                                                arabicFontSizeSp = arabicFontSizeSp
                                            )
                                        } else if (sMeta != null) {
                                            Text(
                                                text = "— ${sMeta.nameArabic} (${sMeta.nameLatin}) —",
                                                modifier = Modifier.fillMaxWidth(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.accentColor,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }

                                        val activeQuranFont = if (riwayah == MushafRiwayah.HAFS) QuranHafsFontFamily else QuranWarshFontFamily
                                        val annotatedPage = remember(sectionAyahs, riwayah, palette.isDark, showTajweedColors) {
                                            buildAnnotatedString {
                                                sectionAyahs.forEachIndexed { idx, ayah ->
                                                    if (idx > 0 && ayah.isHizbStart) {
                                                        withStyle(SpanStyle(color = GoldAccent)) {
                                                            append(" ۞ ")
                                                        }
                                                    }
                                                    val arabic = if (riwayah == MushafRiwayah.HAFS) ayah.hafsArabic else ayah.warshArabic
                                                    if (showTajweedColors) {
                                                        append(MushafLibraryData.buildTajweedAnnotatedText(arabic, palette.isDark))
                                                    } else {
                                                        append(arabic)
                                                    }
                                                    withStyle(
                                                        SpanStyle(
                                                            color = if (palette.isDark) GoldLight else EmeraldMedium
                                                        )
                                                    ) {
                                                        append(" ﴿${MushafLibraryData.toArabicIndicNumber(ayah.ayahNumber)}﴾ ")
                                                    }
                                                }
                                            }
                                        }

                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = annotatedPage,
                                                modifier = Modifier.fillMaxWidth(),
                                                style = androidx.compose.ui.text.TextStyle(
                                                    fontFamily = activeQuranFont,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = arabicFontSizeSp.sp,
                                                    lineHeight = (arabicFontSizeSp * 2.15f).sp,
                                                    fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                                    color = palette.primaryText,
                                                    textAlign = TextAlign.Right
                                                )
                                            )
                                        }

                                        // Quick Ayah Chips row to tap any verse for Tafsir / Translation / Copy
                                        if (translationDisplay != QuranTranslationDisplay.OFF) {
                                            HorizontalDivider(color = palette.borderColor.copy(alpha = 0.6f))
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                sectionAyahs.forEach { ayah ->
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { inspectedAyah = ayah }
                                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "${ayah.surahNumber}:${ayah.ayahNumber}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.accentColor
                                                            )
                                                            if (translationDisplay == QuranTranslationDisplay.HAUSA || translationDisplay == QuranTranslationDisplay.BOTH) {
                                                                Text(
                                                                    text = ayah.hausaText,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = palette.secondaryText
                                                                )
                                                            }
                                                        }
                                                        if (translationDisplay == QuranTranslationDisplay.ENGLISH || translationDisplay == QuranTranslationDisplay.BOTH) {
                                                            Text(
                                                                text = ayah.englishText,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.secondaryText.copy(alpha = 0.9f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                sectionAyahs.take(30).forEach { ayah ->
                                                    AssistChip(
                                                        onClick = { inspectedAyah = ayah },
                                                        label = { Text("${ayah.surahNumber}:${ayah.ayahNumber}", style = MaterialTheme.typography.labelSmall) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Ornate Page Number Footer
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = palette.badgeBg,
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                text = "﴿ ${MushafLibraryData.toArabicIndicNumber(displayPage)} ﴾  •  Page $displayPage / 604",
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accentColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Ayah-by-Ayah Translation Cards Mode
                surahSections.forEach { (sNum, sectionAyahs) ->
                    val sMeta = loadedCorpus.index.surahByNumber(sNum)
                    if (sMeta != null && sectionAyahs.firstOrNull()?.ayahNumber == 1) {
                        item(key = "banner_$sNum") {
                            OrnateSurahBanner(
                                surah = sMeta,
                                riwayah = riwayah,
                                palette = palette,
                                arabicFontSizeSp = arabicFontSizeSp
                            )
                        }
                    }
                    items(sectionAyahs, key = { "${riwayah.name}_${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                        val rawArabic = if (riwayah == MushafRiwayah.HAFS) ayah.hafsArabic else ayah.warshArabic
                        val displayText = remember(rawArabic, palette.isDark, showTajweedColors) {
                            if (showTajweedColors) MushafLibraryData.buildTajweedAnnotatedText(rawArabic, palette.isDark)
                            else buildAnnotatedString { append(rawArabic) }
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectedAyah = ayah },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            border = BorderStroke(1.dp, palette.borderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val cardQuranFont = if (riwayah == MushafRiwayah.HAFS) QuranHafsFontFamily else QuranWarshFontFamily
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = displayText,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = androidx.compose.ui.text.TextStyle(
                                            fontFamily = cardQuranFont,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = arabicFontSizeSp.sp,
                                            lineHeight = (arabicFontSizeSp * 2.15f).sp,
                                            fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                            color = palette.primaryText,
                                            textAlign = TextAlign.Right
                                        )
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(50), color = palette.badgeBg) {
                                        Text(
                                            text = "${ayah.surahNumber}:${ayah.ayahNumber}  ﴿${MushafLibraryData.toArabicIndicNumber(ayah.ayahNumber)}﴾",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentColor
                                        )
                                    }
                                    Text(
                                        text = "P.${ayah.page} • J.${ayah.juz} • H.${ayah.hizb}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryText
                                    )
                                }
                                if (translationDisplay == QuranTranslationDisplay.HAUSA || translationDisplay == QuranTranslationDisplay.BOTH) {
                                    Text(ayah.hausaText, style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
                                }
                                if (translationDisplay == QuranTranslationDisplay.ENGLISH || translationDisplay == QuranTranslationDisplay.BOTH) {
                                    Text(ayah.englishText, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // 3. Bottom Page / Surah / Juz / Hizb Navigation Bar
        Surface(
            color = palette.cardBackground,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, palette.borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val (prevEnabled, nextEnabled, labelText, onPrev, onNext) = when (scopeMode) {
                    QuranScopeMode.PAGE -> Quintuple(
                        currentPage > 1,
                        currentPage < 604,
                        "Shafi / Page $currentPage / 604",
                        { jumpToPage(currentPage - 1) },
                        { jumpToPage(currentPage + 1) }
                    )
                    QuranScopeMode.SURAH -> Quintuple(
                        currentSurah > 1,
                        currentSurah < 114,
                        "Sura $currentSurah / 114",
                        { jumpToSurah(currentSurah - 1) },
                        { jumpToSurah(currentSurah + 1) }
                    )
                    QuranScopeMode.JUZ -> Quintuple(
                        currentJuz > 1,
                        currentJuz < 30,
                        "Juzu'i / Juz $currentJuz / 30",
                        { jumpToJuz(currentJuz - 1) },
                        { jumpToJuz(currentJuz + 1) }
                    )
                    QuranScopeMode.HIZB -> Quintuple(
                        currentHizb > 1,
                        currentHizb < 60,
                        "Hizbi / Hizb $currentHizb / 60",
                        { jumpToHizb(currentHizb - 1) },
                        { jumpToHizb(currentHizb + 1) }
                    )
                }

                IconButton(
                    onClick = onPrev,
                    enabled = prevEnabled,
                    modifier = Modifier.testTag("quran_prev_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = "Previous",
                        tint = if (prevEnabled) palette.accentColor else palette.secondaryText.copy(alpha = 0.35f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.badgeBg,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            selectorInitialTab = scopeMode.ordinal
                            showSelectorSheet = true
                        }
                        .padding(horizontal = 4.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentColor,
                            maxLines = 1
                        )
                    }
                }

                if (isFullscreen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleTajweed,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_fs_tajweed_btn")
                        ) {
                            Icon(
                                imageVector = if (showTajweedColors) Icons.Default.Palette else Icons.Default.MenuBook,
                                contentDescription = "Toggle Tajweed colors",
                                tint = if (showTajweedColors) GoldAccent else palette.accentColor
                            )
                        }
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_fs_exit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = palette.accentColor
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    enabled = nextEnabled,
                    modifier = Modifier.testTag("quran_next_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = "Next",
                        tint = if (nextEnabled) palette.accentColor else palette.secondaryText.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    if (showSelectorSheet) {
        QuranSearchSelectorSheet(
            corpus = loadedCorpus,
            riwayah = riwayah,
            initialTab = selectorInitialTab,
            currentSurah = currentSurah,
            currentPage = displayPage,
            currentJuz = displayJuz,
            currentHizb = displayHizb,
            bookmarkedSurahs = readingPrefs.bookmarkedSurahs,
            bookmarkedPages = readingPrefs.bookmarkedPages,
            palette = palette,
            onDismiss = { showSelectorSheet = false },
            onSelectSurah = {
                jumpToSurah(it)
                showSelectorSheet = false
            },
            onSelectPage = {
                jumpToPage(it)
                showSelectorSheet = false
            },
            onSelectJuz = {
                jumpToJuz(it)
                showSelectorSheet = false
            },
            onSelectHizb = {
                jumpToHizb(it)
                showSelectorSheet = false
            },
            onToggleSurahBookmark = { toggleSurahBookmark(it) }
        )
    }

    if (showReaderSettings) {
        ModalBottomSheet(
            onDismissRequest = { showReaderSettings = false },
            containerColor = palette.cardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Tsarin Karatun Alƙur'ani"
                        AppLanguage.ARABIC -> "إعدادات عرض المصحف"
                        AppLanguage.ENGLISH -> "Mushaf Display Settings"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )

                // View Mode: Mushaf Page vs Ayah Cards
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = continuousMushafMode,
                        onClick = { continuousMushafMode = true },
                        modifier = Modifier.weight(1f),
                        label = { Text("Mushaf Page", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = !continuousMushafMode,
                        onClick = { continuousMushafMode = false },
                        modifier = Modifier.weight(1f),
                        label = { Text("Ayah Cards", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.ViewAgenda, null, modifier = Modifier.size(16.dp)) }
                    )
                }

                // Translation Language
                Text("Fassara / Translation", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        QuranTranslationDisplay.HAUSA to "Hausa (Gumi)",
                        QuranTranslationDisplay.ENGLISH to "English (Sahih)",
                        QuranTranslationDisplay.BOTH to "Both",
                        QuranTranslationDisplay.OFF to "Arabic Only"
                    ).forEach { (mode, lbl) ->
                        FilterChip(
                            selected = translationDisplay == mode,
                            onClick = { translationDisplay = mode },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Font size slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Aa ${arabicFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium, color = palette.primaryText)
                    Slider(
                        value = arabicFontSizeSp,
                        onValueChange = onFontSizeChange,
                        valueRange = 18f..42f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tajweed Toggle + Color Key
                FilterChip(
                    selected = showTajweedColors,
                    onClick = onToggleTajweed,
                    label = { Text(if (showTajweedColors) "Colored Tajweed (On)" else "Plain Uthmani") },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
                )
                TajweedColorLegendBar(palette = palette, language = language)

                // Reading Shades
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderShade.entries.forEach { shade ->
                        val p = MushafLibraryData.paletteFor(shade)
                        FilterChip(
                            selected = shade == selectedShade,
                            onClick = { onSelectShade(shade) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(p.pageBackground)
                                        .padding(1.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(p.accentColor)
                                    )
                                }
                            },
                            label = { Text(shade.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    inspectedAyah?.let { ayah ->
        val sMeta = loadedCorpus.index.surahByNumber(ayah.surahNumber)
        ModalBottomSheet(
            onDismissRequest = { inspectedAyah = null },
            containerColor = palette.cardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${sMeta?.nameLatin ?: "Surah ${ayah.surahNumber}"} ${ayah.surahNumber}:${ayah.ayahNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentColor
                    )
                    Text(
                        text = "Page ${ayah.page} • Juz ${ayah.juz} • Hizb ${ayah.hizb}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.badgeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("حفص:", style = MaterialTheme.typography.labelSmall, color = palette.accentColor, fontWeight = FontWeight.Bold)
                            Text(
                                text = ayah.hafsArabic,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFamily = QuranHafsFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 23.sp,
                                    lineHeight = 46.sp,
                                    fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                    color = palette.primaryText,
                                    textAlign = TextAlign.Right
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            HorizontalDivider(color = palette.borderColor)
                            Text("ورش:", style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold)
                            Text(
                                text = ayah.warshArabic,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFamily = QuranWarshFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 23.sp,
                                    lineHeight = 46.sp,
                                    fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                    color = palette.primaryText,
                                    textAlign = TextAlign.Right
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Text("Hausa (Gumi): ${ayah.hausaText}", style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
                Text("English (Sahih): ${ayah.englishText}", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val copyText = "${sMeta?.nameLatin ?: ""} ${ayah.surahNumber}:${ayah.ayahNumber}\n${if (riwayah == MushafRiwayah.HAFS) ayah.hafsArabic else ayah.warshArabic}\n${ayah.hausaText}\n${ayah.englishText}"
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Quran Ayah", copyText))
                            Toast.makeText(context, "Copied Ayah", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            jumpToPage(ayah.page)
                            inspectedAyah = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Page ${ayah.page}")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrnateSurahBanner(
    surah: QuranSurahMeta,
    riwayah: MushafRiwayah,
    palette: ShadePalette,
    arabicFontSizeSp: Float
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            EmeraldDeep,
                            EmeraldMedium,
                            EmeraldDeep
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${surah.revelationPlace}\n${surah.ayahCount} Ayat",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldLight,
                    textAlign = TextAlign.Start
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = surah.nameArabic,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = QuranWarshFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 22.sp,
                            lineHeight = 34.sp,
                            fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                            color = PureWhite
                        )
                    )
                    Text(
                        text = "${surah.number}. ${surah.nameLatin} • ${surah.translationEn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight
                    )
                }
                Text(
                    text = "J.${surah.startJuz}\nP.${surah.startPage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldLight,
                    textAlign = TextAlign.End
                )
            }
        }

        // Surah 1 has Basmalah as Ayah 1; Surah 9 (At-Tawbah) has no Basmalah.
        if (surah.number != 1 && surah.number != 9) {
            val bismillah = if (riwayah == MushafRiwayah.HAFS) MushafLibraryData.BISMILLAH_HAFS else MushafLibraryData.BISMILLAH_WARSH
            val bisFont = if (riwayah == MushafRiwayah.HAFS) QuranHafsFontFamily else QuranWarshFontFamily
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = bismillah,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = bisFont,
                        fontWeight = FontWeight.Normal,
                        fontSize = (arabicFontSizeSp - 1f).coerceAtLeast(20f).sp,
                        lineHeight = (arabicFontSizeSp * 2.0f).sp,
                        fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                        color = palette.primaryText,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TajweedColorLegendBar(
    palette: ShadePalette,
    language: AppLanguage
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.badgeBg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, palette.borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_tajweed_legend_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TajweedRule.entries.forEach { rule ->
                val swatch = MushafLibraryData.tajweedColor(rule, palette.isDark)
                val label = when (language) {
                    AppLanguage.HAUSA -> rule.labelHa
                    AppLanguage.ARABIC -> rule.labelAr
                    AppLanguage.ENGLISH -> rule.labelEn
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatch)
                    )
                    Text(
                        text = "$label (${rule.exampleAr})",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
