package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FullQuranCorpus
import com.example.data.local.FullQuranRepository
import com.example.data.model.MushafLibraryData
import com.example.data.model.MushafRiwayah
import com.example.data.model.ShadePalette
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.QuranHafsFontFamily
import com.example.ui.theme.QuranWarshFontFamily
import com.example.ui.theme.GoldLight
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranSearchSelectorSheet(
    corpus: FullQuranCorpus,
    riwayah: MushafRiwayah,
    initialTab: Int,
    currentSurah: Int,
    currentPage: Int,
    currentJuz: Int,
    currentHizb: Int,
    bookmarkedSurahs: Set<Int>,
    bookmarkedPages: Set<Int>,
    palette: ShadePalette,
    onDismiss: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onSelectHizb: (Int) -> Unit,
    onToggleSurahBookmark: (Int) -> Unit
) {
    val language = LocalAppLanguage.current
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var searchQuery by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf(currentPage.toString()) }

    val tabTitles = when (language) {
        AppLanguage.HAUSA -> listOf("Sura (114)", "Shafi (604)", "Juzu'i (30)", "Hizbi (60)")
        AppLanguage.ARABIC -> listOf("السورة", "الصفحة", "الجزء", "الحزب")
        AppLanguage.ENGLISH -> listOf("Surah", "Page", "Juz", "Hizb")
    }

    val filteredSurahs = remember(corpus, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) corpus.index.surahs
        else {
            val normQ = FullQuranRepository.normalizeForSearch(q)
            corpus.index.surahs.filter { s ->
                s.number.toString() == q ||
                    s.nameLatin.contains(q, ignoreCase = true) ||
                    s.translationEn.contains(q, ignoreCase = true) ||
                    FullQuranRepository.normalizeForSearch(s.nameArabic).contains(normQ) ||
                    FullQuranRepository.normalizeForSearch(s.nameLatin).contains(normQ)
            }
        }
    }

    val filteredJuzs = remember(corpus, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) corpus.index.juzs
        else corpus.index.juzs.filter { j ->
            val startMeta = corpus.index.surahByNumber(j.startSurah)
            j.number.toString() == q ||
                "juz ${j.number}".contains(q, ignoreCase = true) ||
                "juzu'i ${j.number}".contains(q, ignoreCase = true) ||
                startMeta?.nameLatin?.contains(q, ignoreCase = true) == true
        }
    }

    val filteredHizbs = remember(corpus, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) corpus.index.hizbs
        else corpus.index.hizbs.filter { h ->
            val startMeta = corpus.index.surahByNumber(h.startSurah)
            h.number.toString() == q ||
                "hizb ${h.number}".contains(q, ignoreCase = true) ||
                "juz ${h.juz}".contains(q, ignoreCase = true) ||
                startMeta?.nameLatin?.contains(q, ignoreCase = true) == true
        }
    }

    val ayahSearchHits = remember(corpus, searchQuery, riwayah) {
        if (searchQuery.trim().length >= 3 && searchQuery.trim().toIntOrNull() == null) {
            corpus.searchAyahs(searchQuery, riwayah, maxResults = 25)
        } else emptyList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Zaɓi ko Bincika Alƙur'ani"
                        AppLanguage.ARABIC -> "اختر أو ابحث في القرآن الكريم"
                        AppLanguage.ENGLISH -> "Select or Search Noble Qur'an"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentColor
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.primaryText)
                }
            }

            // Unified Search Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Rubuta sunan Sura, lambar Shafi/Juzu'i/Hizbi ko kalma..."
                            AppLanguage.ARABIC -> "اكتب اسم السورة أو رقم الصفحة/الجزء/الحزب أو آية..."
                            AppLanguage.ENGLISH -> "Type Surah name, Page/Juz/Hizb #, or Ayah keyword..."
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentColor) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_selector_search_input")
            )

            // 4 Selector Tabs: Surah | Page | Juz | Hizb
            PrimaryTabRow(
                selectedTabIndex = activeTab,
                containerColor = EmeraldDeep,
                contentColor = GoldLight,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        modifier = Modifier.testTag("selector_tab_$idx"),
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (activeTab == idx) GoldAccent else PureWhite.copy(alpha = 0.78f),
                                fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Medium,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            // Live Ayah Text Search Matches (when typing words)
            if (ayahSearchHits.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.badgeBg,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Sakamakon binciken Ayoyi (${ayahSearchHits.size}):"
                                AppLanguage.ARABIC -> "نتائج البحث في الآيات (${ayahSearchHits.size}):"
                                AppLanguage.ENGLISH -> "Ayah Keyword Matches (${ayahSearchHits.size}):"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentColor
                        )
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 170.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(ayahSearchHits) { hit ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.cardBackground,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectPage(hit.page) }
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${hit.surahNameLatin} ${hit.surahNumber}:${hit.ayahNumber} • P.${hit.page} • J.${hit.juz} • H.${hit.hizb}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentColor
                                        )
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (hit.isArabicPreview) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = hit.previewText,
                                                style = if (hit.isArabicPreview) {
                                                    androidx.compose.ui.text.TextStyle(
                                                        fontFamily = if (riwayah == MushafRiwayah.HAFS) QuranHafsFontFamily else QuranWarshFontFamily,
                                                        fontWeight = FontWeight.Normal,
                                                        fontSize = 18.sp,
                                                        lineHeight = 34.sp,
                                                        fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                                        color = palette.primaryText,
                                                        textAlign = TextAlign.Right
                                                    )
                                                } else {
                                                    MaterialTheme.typography.bodySmall.copy(
                                                        color = palette.primaryText,
                                                        textAlign = TextAlign.Start
                                                    )
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab Content
            when (activeTab) {
                0 -> {
                    // 1. ALL 114 SURAHS
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredSurahs, key = { it.number }) { surah ->
                            val isSelected = surah.number == currentSurah
                            val isBookmarked = surah.number in bookmarkedSurahs
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) palette.badgeBg else palette.pageBackground,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) GoldAccent else palette.borderColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectSurah(surah.number) }
                                    .testTag("surah_item_${surah.number}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmeraldDeep
                                    ) {
                                        Text(
                                            text = "${surah.number}",
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = surah.nameLatin,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText
                                        )
                                        Text(
                                            text = "${surah.translationEn} • ${surah.revelationPlace} • ${surah.ayahCount} Ayat",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "P.${surah.startPage} • J.${surah.startJuz} • H.${surah.startHizb}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentColor
                                        )
                                    }
                                    Text(
                                        text = surah.nameArabic,
                                        style = androidx.compose.ui.text.TextStyle(
                                            fontFamily = QuranWarshFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 19.sp,
                                            lineHeight = 30.sp,
                                            fontFeatureSettings = "liga, kern, calt, mark, mkmk",
                                            color = palette.accentColor
                                        )
                                    )
                                    IconButton(onClick = { onToggleSurahBookmark(surah.number) }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmark Surah",
                                            tint = if (isBookmarked) GoldAccent else palette.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // 2. ALL 604 PAGES
                    var sliderPage by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = pageInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    pageInput = digits
                                    digits.toIntOrNull()?.takeIf { it in 1..604 }?.let { sliderPage = it.toFloat() }
                                },
                                label = { Text("Page (1–604)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quran_page_jump_input")
                            )
                            Button(
                                onClick = {
                                    val target = pageInput.toIntOrNull() ?: sliderPage.toInt()
                                    onSelectPage(target.coerceIn(1, 604))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("quran_page_jump_go")
                            ) {
                                Text("Go")
                            }
                        }

                        Column {
                            Text(
                                text = "Shafi / Page ${sliderPage.toInt()} / 604",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentColor
                            )
                            Slider(
                                value = sliderPage,
                                onValueChange = {
                                    sliderPage = it
                                    pageInput = it.toInt().toString()
                                },
                                valueRange = 1f..604f
                            )
                        }

                        if (bookmarkedPages.isNotEmpty()) {
                            Text("Bookmarked Pages", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.primaryText)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bookmarkedPages.sorted().forEach { bp ->
                                    FilterChip(
                                        selected = bp == currentPage,
                                        onClick = { onSelectPage(bp) },
                                        leadingIcon = { Icon(Icons.Default.Bookmark, null, tint = GoldAccent, modifier = Modifier.size(14.dp)) },
                                        label = { Text("Page $bp") }
                                    )
                                }
                            }
                        }

                        // Quick milestone pages grid (Every 20 pages + Page 1, 604)
                        val quickPages = remember(searchQuery) {
                            val num = searchQuery.trim().toIntOrNull()
                            if (num != null && num in 1..604) listOf(num)
                            else listOf(1, 2, 50, 77, 106, 128, 151, 177, 208, 221, 249, 282, 293, 305, 342, 367, 404, 440, 477, 502, 542, 562, 582, 604)
                        }
                        Text("Quick Page Jumps", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 72.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(quickPages) { p ->
                                val firstSurah = corpus.ayahsByPage[p]?.firstOrNull()?.surahNumber
                                val sName = firstSurah?.let { corpus.index.surahByNumber(it)?.nameLatin }.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (p == currentPage) EmeraldDeep else palette.pageBackground,
                                    border = BorderStroke(1.dp, if (p == currentPage) GoldAccent else palette.borderColor),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectPage(p) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            "$p",
                                            fontWeight = FontWeight.Bold,
                                            color = if (p == currentPage) GoldLight else palette.primaryText,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            sName,
                                            color = if (p == currentPage) PureWhite.copy(alpha = 0.8f) else palette.secondaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // 3. ALL 30 JUZ
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredJuzs, key = { it.number }) { juz ->
                            val selected = juz.number == currentJuz
                            val sMeta = corpus.index.surahByNumber(juz.startSurah)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmeraldDeep else palette.pageBackground,
                                border = BorderStroke(1.dp, if (selected) GoldAccent else palette.borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectJuz(juz.number) }
                                    .testTag("juz_item_${juz.number}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Juz ${juz.number}",
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) GoldLight else palette.accentColor,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            "الجزء ${MushafLibraryData.toArabicIndicNumber(juz.number)}",
                                            color = if (selected) PureWhite else palette.primaryText,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Text(
                                        "${sMeta?.nameLatin ?: ""} ${juz.startSurah}:${juz.startAyah}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PureWhite.copy(alpha = 0.9f) else palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Page ${juz.startPage} • Hizb ${juz.startHizb}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) GoldLight else palette.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // 4. ALL 60 HIZB
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredHizbs, key = { it.number }) { hizb ->
                            val selected = hizb.number == currentHizb
                            val sMeta = corpus.index.surahByNumber(hizb.startSurah)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) EmeraldDeep else palette.pageBackground,
                                border = BorderStroke(1.dp, if (selected) GoldAccent else palette.borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 66.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectHizb(hizb.number) }
                                    .testTag("hizb_item_${hizb.number}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Hizb ${hizb.number}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) GoldLight else palette.accentColor,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        "Juz ${hizb.juz} • P.${hizb.startPage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PureWhite else palette.secondaryText
                                    )
                                    Text(
                                        sMeta?.nameLatin.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PureWhite.copy(alpha = 0.85f) else palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
