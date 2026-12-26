package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GuidanceCategory
import com.example.data.model.QuranHadithRepository
import com.example.ui.components.DarulTopBar
import com.example.ui.components.SchoolLogoEmblem
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@Composable
fun QuranHadithGuidanceScreen(
    initialTabIndex: Int = 0,
    onBack: () -> Unit
) {
    val categories = GuidanceCategory.entries
    var selectedCategory by remember(initialTabIndex) {
        mutableStateOf(categories.getOrElse(initialTabIndex) { GuidanceCategory.QURAN_VIRTUES })
    }
    var searchQuery by remember { mutableStateOf("") }
    var showEnglish by remember { mutableStateOf(true) }

    val filteredEntries = remember(selectedCategory, searchQuery) {
        val base = QuranHadithRepository.byCategory(selectedCategory)
        if (searchQuery.isBlank()) base
        else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.sourceRef.lowercase().contains(q) ||
                    it.hausaTranslation.lowercase().contains(q) ||
                    it.englishTranslation.lowercase().contains(q) ||
                    it.arabicText.contains(searchQuery.trim())
            }
        }
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Darajar Alƙur'ani da Hadisai",
                subtitle = "Ayoyi 20 & Hadisai Ingantattu 20 (Duka 40)",
                onBack = onBack
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    border = BorderStroke(1.5.dp, GoldAccent)
                ) {
                    Column {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_school_banner),
                                contentDescription = "Masallaci da Makarantar DARUL HIKAM01",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.15f),
                                                EmeraldDeep.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                SchoolLogoEmblem(size = 40.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = selectedCategory.hausaTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = selectedCategory.englishSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight
                                )
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(categories) { index, category ->
                        val selected = category == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = category },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("guidance_tab_$index"),
                            label = { Text(category.shortLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (category.isWarning) Icons.Default.WarningAmber else Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (category.isWarning) DangerRed else EmeraldDeep,
                                selectedLabelColor = PureWhite,
                                selectedLeadingIconColor = GoldLight
                            )
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Nemi Aya ko Hadisi...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guidance_search_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    FilterChip(
                        selected = showEnglish,
                        onClick = { showEnglish = !showEnglish },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_english_chip"),
                        label = { Text(if (showEnglish) "Hausa+EN" else "Hausa") }
                    )
                }
            }

            items(filteredEntries, key = { it.id }) { entry ->
                val isWarning = entry.category.isWarning
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(
                        1.dp,
                        if (isWarning) DangerRed.copy(alpha = 0.35f) else GoldAccent.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = "${entry.number} / 10 • ${entry.sourceRef}",
                                backgroundColor = if (isWarning) DangerRed.copy(alpha = 0.12f) else EmeraldSoft,
                                contentColor = if (isWarning) DangerRed else EmeraldDeep
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWarning) Icons.Default.WarningAmber else Icons.Default.Verified,
                                    contentDescription = entry.authenticityOrSurah,
                                    tint = if (isWarning) DangerRed else GoldDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = entry.authenticityOrSurah,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isWarning) DangerRed.copy(alpha = 0.05f) else EmeraldSoft.copy(alpha = 0.55f)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = entry.arabicText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = 32.sp),
                                    color = EmeraldDeep,
                                    textAlign = TextAlign.Start,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Fassarar Hausa",
                                tint = GoldDark,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = entry.hausaTranslation,
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkPrimary
                            )
                        }

                        if (showEnglish) {
                            Text(
                                text = entry.englishTranslation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
