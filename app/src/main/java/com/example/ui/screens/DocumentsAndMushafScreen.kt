package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.DarulTopBar
import com.example.ui.components.ImmersiveFullscreenEffect
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsAndMushafScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit,
    onFullscreenChanged: (Boolean) -> Unit = {}
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val extendedSettings by viewModel.extendedSettingsPrefs.collectAsStateWithLifecycle()
    val canManageDocuments = activeUser?.hasPermission(DelegatedPermission.MANAGE_DOCUMENTS) == true
    val language = LocalAppLanguage.current
    val appThemeIsDark = MaterialTheme.colorScheme.background == DarkSurface

    var selectedTab by remember(extendedSettings.defaultMushafRiwayah) {
        mutableIntStateOf(if (extendedSettings.defaultMushafRiwayah.equals("WARSH", ignoreCase = true)) 1 else 0)
    } // 0 = Hafs, 1 = Warsh, 2 = Documents
    var selectedShade by remember(appThemeIsDark) {
        mutableStateOf(if (appThemeIsDark) ReaderShade.EMERALD_NIGHT else ReaderShade.PARCHMENT)
    }
    var arabicFontSizeSp by remember { mutableFloatStateOf(26f) }
    var showTajweedColors by remember { mutableStateOf(true) }
    var isFullscreenReading by remember { mutableStateOf(false) }
    var selectedDocCategory by remember { mutableStateOf<DocumentCategory?>(null) }
    var activeReaderDoc by remember { mutableStateOf<SchoolDocumentEntity?>(null) }
    var showAddDocDialog by remember { mutableStateOf(false) }

    val effectiveFullscreen = isFullscreenReading && (selectedTab == 0 || selectedTab == 1)
    LaunchedEffect(effectiveFullscreen) {
        onFullscreenChanged(effectiveFullscreen)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChanged(false) }
    }
    if (effectiveFullscreen) {
        ImmersiveFullscreenEffect(enabled = true, restoreOnDispose = false)
    }

    val palette = remember(selectedShade) { MushafLibraryData.paletteFor(selectedShade) }

    val strings = LocalAppStrings.current
    val mushafCountLabel = when (language) {
        AppLanguage.HAUSA -> "Surori 114 • Shafuka 604"
        AppLanguage.ARABIC -> "١١٤ سورة • ٦٠٤ صفحات"
        AppLanguage.ENGLISH -> "114 Surahs • 604 Pages"
    }
    Scaffold(
        containerColor = palette.pageBackground,
        contentWindowInsets = if (effectiveFullscreen) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!effectiveFullscreen) {
                DarulTopBar(
                    title = strings.menuMushafDocs,
                    subtitle = if (selectedTab == 2) strings.subMushafDocs else mushafCountLabel,
                    onBack = onBack,
                    actions = {
                        if (selectedTab == 0 || selectedTab == 1) {
                            IconButton(
                                onClick = { isFullscreenReading = true },
                                modifier = Modifier.testTag("mushaf_topbar_fullscreen_btn")
                            ) {
                                Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen Reading")
                            }
                        }
                        if (selectedTab == 2 && canManageDocuments) {
                            IconButton(
                                onClick = { showAddDocDialog = true },
                                modifier = Modifier.testTag("add_document_button")
                            ) {
                                Icon(Icons.Default.NoteAdd, contentDescription = "Add Document")
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.pageBackground)
        ) {
            // Primary 3-Tab Switcher: Mushaf Hafs | Mushaf Warsh | Documents (hidden in fullscreen reading)
            if (!effectiveFullscreen) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = EmeraldDeep,
                    contentColor = GoldLight
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("tab_mushaf_hafs"),
                        text = {
                            Text(
                                "Mushaf Hafs",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selectedTab == 0) GoldAccent else PureWhite.copy(alpha = 0.78f),
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("tab_mushaf_warsh"),
                        text = {
                            Text(
                                "Mushaf Warsh",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selectedTab == 1) GoldAccent else PureWhite.copy(alpha = 0.78f),
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("tab_documents_library"),
                        text = {
                            Text(
                                "Documents (${documents.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selectedTab == 2) GoldAccent else PureWhite.copy(alpha = 0.78f),
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // Multi-Shade Selector ("Inuwa Dayawa") shown directly on Documents tab;
            // Mushaf tabs expose reading shades inside the Display Settings sheet for extra reading space.
            if (selectedTab == 2) {
                ShadeSelectorBar(
                    selectedShade = selectedShade,
                    palette = palette,
                    onSelectShade = { selectedShade = it }
                )
            }

            when (selectedTab) {
                0 -> FullQuranReaderPane(
                    riwayah = MushafRiwayah.HAFS,
                    selectedShade = selectedShade,
                    palette = palette,
                    arabicFontSizeSp = arabicFontSizeSp,
                    showTajweedColors = showTajweedColors,
                    isFullscreen = effectiveFullscreen,
                    onToggleFullscreen = { isFullscreenReading = !isFullscreenReading },
                    onSwitchRiwayah = { r -> selectedTab = if (r == MushafRiwayah.WARSH) 1 else 0 },
                    onSelectShade = { selectedShade = it },
                    onFontSizeChange = { arabicFontSizeSp = it },
                    onToggleTajweed = { showTajweedColors = !showTajweedColors }
                )
                1 -> FullQuranReaderPane(
                    riwayah = MushafRiwayah.WARSH,
                    selectedShade = selectedShade,
                    palette = palette,
                    arabicFontSizeSp = arabicFontSizeSp,
                    showTajweedColors = showTajweedColors,
                    isFullscreen = effectiveFullscreen,
                    onToggleFullscreen = { isFullscreenReading = !isFullscreenReading },
                    onSwitchRiwayah = { r -> selectedTab = if (r == MushafRiwayah.WARSH) 1 else 0 },
                    onSelectShade = { selectedShade = it },
                    onFontSizeChange = { arabicFontSizeSp = it },
                    onToggleTajweed = { showTajweedColors = !showTajweedColors }
                )
                else -> DocumentsLibraryTabContent(
                    documents = documents,
                    selectedCategory = selectedDocCategory,
                    palette = palette,
                    canManageDocuments = canManageDocuments,
                    onSelectCategory = { selectedDocCategory = it },
                    onOpenDocument = { doc ->
                        val docShade = ReaderShade.entries.firstOrNull { it.name == doc.shadeTheme }
                        if (docShade != null) selectedShade = docShade
                        activeReaderDoc = doc
                    },
                    onDeleteDocument = { viewModel.deleteSchoolDocument(it) },
                    onAddClick = { showAddDocDialog = true }
                )
            }
        }
    }

    activeReaderDoc?.let { doc ->
        DocumentFullReaderDialog(
            document = doc,
            selectedShade = selectedShade,
            onSelectShade = { selectedShade = it },
            onDismiss = { activeReaderDoc = null }
        )
    }

    if (showAddDocDialog && canManageDocuments) {
        AddSchoolDocumentDialog(
            onDismiss = { showAddDocDialog = false },
            onSave = { title, category, summary, body, arabic, shade ->
                viewModel.addSchoolDocument(title, category, summary, body, arabic, shade)
                showAddDocDialog = false
            }
        )
    }
}

@Composable
private fun ShadeSelectorBar(
    selectedShade: ReaderShade,
    palette: ShadePalette,
    onSelectShade: (ReaderShade) -> Unit
) {
    Surface(
        color = palette.cardBackground,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, palette.borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = palette.accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Inuwa:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            ReaderShade.entries.forEach { shade ->
                val itemPalette = MushafLibraryData.paletteFor(shade)
                val selected = shade == selectedShade
                FilterChip(
                    selected = selected,
                    onClick = { onSelectShade(shade) },
                    modifier = Modifier.testTag("shade_chip_${shade.name.lowercase()}"),
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(itemPalette.pageBackground)
                                .padding(1.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(itemPalette.accentColor.copy(alpha = 0.65f))
                            )
                        }
                    },
                    label = {
                        Text(
                            text = shade.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                )
            }
        }
    }
}


@Composable
private fun DocumentsLibraryTabContent(
    documents: List<SchoolDocumentEntity>,
    selectedCategory: DocumentCategory?,
    palette: ShadePalette,
    canManageDocuments: Boolean,
    onSelectCategory: (DocumentCategory?) -> Unit,
    onOpenDocument: (SchoolDocumentEntity) -> Unit,
    onDeleteDocument: (SchoolDocumentEntity) -> Unit,
    onAddClick: () -> Unit
) {
    val filteredDocs = remember(documents, selectedCategory) {
        if (selectedCategory == null) documents
        else documents.filter { it.category == selectedCategory.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("documents_library_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                border = BorderStroke(1.dp, palette.borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Takardu da Littattafai (Documents)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Text(
                            text = "Ka karanta takardu daban-daban da inuwa dayawa a cikin App ɗin DARUL HIKAM01.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText
                        )
                    }
                    if (canManageDocuments) {
                        FilledTonalButton(
                            onClick = onAddClick,
                            modifier = Modifier.testTag("documents_inline_add_btn")
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${documents.size})") }
                )
                DocumentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        if (filteredDocs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    border = BorderStroke(1.dp, palette.borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Description, null, tint = palette.secondaryText, modifier = Modifier.size(36.dp))
                        Text(
                            text = "No documents in this category yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            items(filteredDocs, key = { it.id }) { doc ->
                val docShade = ReaderShade.entries.firstOrNull { it.name == doc.shadeTheme } ?: ReaderShade.PARCHMENT
                val docPalette = MushafLibraryData.paletteFor(docShade)
                val categoryLabel = DocumentCategory.entries.firstOrNull { it.name == doc.category }?.label ?: doc.category

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDocument(doc) }
                        .testTag("document_card_${doc.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = docPalette.cardBackground),
                    border = BorderStroke(1.2.dp, docPalette.borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = docPalette.badgeBg
                                ) {
                                    Text(
                                        text = categoryLabel,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = docPalette.accentColor
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = docPalette.pageBackground,
                                    border = BorderStroke(1.dp, docPalette.borderColor)
                                ) {
                                    Text(
                                        text = docShade.label,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = docPalette.secondaryText
                                    )
                                }
                            }
                            if (canManageDocuments) {
                                IconButton(
                                    onClick = { onDeleteDocument(doc) },
                                    modifier = Modifier.testTag("delete_document_${doc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete document",
                                        tint = DangerRed
                                    )
                                }
                            }
                        }

                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = docPalette.primaryText
                        )

                        if (doc.arabicExcerpt.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = doc.arabicExcerpt,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = docPalette.accentColor,
                                    textAlign = TextAlign.Right
                                )
                            }
                        }

                        Text(
                            text = doc.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = docPalette.secondaryText,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${doc.authorName} • ${doc.publishedDateLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = docPalette.secondaryText
                            )
                            Text(
                                text = "Read Full →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = docPalette.accentColor
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DocumentFullReaderDialog(
    document: SchoolDocumentEntity,
    selectedShade: ReaderShade,
    onSelectShade: (ReaderShade) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MushafLibraryData.paletteFor(selectedShade)
    val categoryLabel = DocumentCategory.entries.firstOrNull { it.name == document.category }?.label ?: document.category

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBackground,
        titleContentColor = palette.primaryText,
        textContentColor = palette.primaryText,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = categoryLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReaderShade.entries.forEach { shade ->
                        FilterChip(
                            selected = shade == selectedShade,
                            onClick = { onSelectShade(shade) },
                            label = { Text(shade.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (document.arabicExcerpt.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.badgeBg,
                        border = BorderStroke(1.dp, palette.borderColor)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = document.arabicExcerpt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                fontSize = 20.sp,
                                lineHeight = 32.sp,
                                color = palette.accentColor,
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                }

                Text(
                    text = document.contentBody,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = palette.primaryText
                )

                HorizontalDivider(color = palette.borderColor)
                Text(
                    text = "Published by ${document.authorName} • ${document.publishedDateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite)
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun AddSchoolDocumentDialog(
    onDismiss: () -> Unit,
    onSave: (String, DocumentCategory, String, String, String, ReaderShade) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var contentBody by remember { mutableStateOf("") }
    var arabicExcerpt by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DocumentCategory.CIRCULAR) }
    var shade by remember { mutableStateOf(ReaderShade.PARCHMENT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = "Add School Document",
                style = MaterialTheme.typography.titleLarge,
                color = EmeraldDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doc_title_input")
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DocumentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Reading Shade (Inuwa)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReaderShade.entries.forEach { s ->
                        FilterChip(
                            selected = shade == s,
                            onClick = { shade = s },
                            label = { Text(s.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = arabicExcerpt,
                    onValueChange = { arabicExcerpt = it },
                    label = { Text("Arabic Ayah / Heading (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short Summary") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contentBody,
                    onValueChange = { contentBody = it },
                    label = { Text("Full Document Content *") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("doc_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, summary, contentBody, arabicExcerpt, shade) },
                enabled = title.isNotBlank() && contentBody.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                modifier = Modifier.testTag("doc_save_button")
            ) {
                Text("Save Document")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    )
}
