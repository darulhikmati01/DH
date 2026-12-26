package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CalendarEventEntity
import com.example.data.model.DelegatedPermission
import com.example.ui.SchoolViewModel
import com.example.ui.calendar.*
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*

@Composable
fun DualCalendarScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val hijriOffset by viewModel.hijriOffsetDays.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current

    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val canManage = isOwner || activeUser?.hasPermission(DelegatedPermission.MANAGE_COMMS) == true

    val today = remember { SimpleDate.todayInLagos() }
    var visibleYear by remember { mutableIntStateOf(today.year) }
    var visibleMonth by remember { mutableIntStateOf(today.month) }
    var selectedDate by remember { mutableStateOf(today) }
    var selectedCategory by remember { mutableStateOf<CalendarEventCategory?>(null) }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var deletingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var pendingSaveEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val gridCells = remember(visibleYear, visibleMonth, hijriOffset, today) {
        DualHijriCalendar.buildMonthGrid(visibleYear, visibleMonth, hijriOffset, today)
    }

    val eventsByIsoDate = remember(events) {
        events.mapNotNull { ev ->
            val parsed = SimpleDate.parseIsoOrNull(ev.dateLabel) ?: return@mapNotNull null
            parsed.toIsoString() to ev
        }.groupBy({ it.first }, { it.second })
    }

    val firstOfMonthHijri = remember(visibleYear, visibleMonth, hijriOffset) {
        DualHijriCalendar.gregorianToHijri(SimpleDate(visibleYear, visibleMonth, 1), hijriOffset)
    }
    val lastOfMonthHijri = remember(visibleYear, visibleMonth, hijriOffset) {
        val days = DualHijriCalendar.daysInGregorianMonth(visibleYear, visibleMonth)
        DualHijriCalendar.gregorianToHijri(SimpleDate(visibleYear, visibleMonth, days), hijriOffset)
    }

    val hijriHeaderLabel = remember(firstOfMonthHijri, lastOfMonthHijri, language) {
        if (firstOfMonthHijri.month == lastOfMonthHijri.month) {
            "${firstOfMonthHijri.monthName(language)} ${firstOfMonthHijri.year} AH"
        } else {
            "${firstOfMonthHijri.monthName(language)} / ${lastOfMonthHijri.monthName(language)} ${lastOfMonthHijri.year} AH"
        }
    }
    val gregorianHeaderLabel = remember(visibleYear, visibleMonth, language) {
        "${DualHijriCalendar.gregorianMonthName(visibleMonth, language)} $visibleYear"
    }

    val selectedDayHijri = remember(selectedDate, hijriOffset) {
        DualHijriCalendar.gregorianToHijri(selectedDate, hijriOffset)
    }
    val selectedDayEvents = remember(eventsByIsoDate, selectedDate) {
        eventsByIsoDate[selectedDate.toIsoString()].orEmpty()
    }

    val filteredEvents = remember(events, selectedCategory) {
        val list = if (selectedCategory == null) events else events.filter {
            CalendarEventCategory.fromRaw(it.eventType) == selectedCategory
        }
        list.sortedBy { ev ->
            SimpleDate.parseIsoOrNull(ev.dateLabel)?.toIsoString() ?: "9999-${ev.dateLabel}"
        }
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = when (language) {
                    AppLanguage.HAUSA -> "Kalandar Hijra da Gregorian"
                    AppLanguage.ARABIC -> "التقويم الهجري والميلادي"
                    AppLanguage.ENGLISH -> "Dual Hijri & Gregorian Calendar"
                },
                subtitle = "$hijriHeaderLabel • $gregorianHeaderLabel",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingEvent = null
                        showEditorDialog = true
                    },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("add_calendar_event_fab"),
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Event") },
                    text = {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Ƙara Biki / Tarihi"
                                AppLanguage.ARABIC -> "إضافة حدث"
                                AppLanguage.ENGLISH -> "Add Event"
                            }
                        )
                    }
                )
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val (ny, nm) = DualHijriCalendar.plusMonths(visibleYear, visibleMonth, -1)
                                    visibleYear = ny; visibleMonth = nm
                                },
                                modifier = Modifier.testTag("calendar_prev_month_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = GoldLight)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. $hijriHeaderLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "2. $gregorianHeaderLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center
                                )
                            }
                            IconButton(
                                onClick = {
                                    val (ny, nm) = DualHijriCalendar.plusMonths(visibleYear, visibleMonth, 1)
                                    visibleYear = ny; visibleMonth = nm
                                },
                                modifier = Modifier.testTag("calendar_next_month_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = GoldLight)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    visibleYear = today.year
                                    visibleMonth = today.month
                                    selectedDate = today
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    when (language) {
                                        AppLanguage.HAUSA -> "Yau (Today)"
                                        AppLanguage.ARABIC -> "اليوم"
                                        AppLanguage.ENGLISH -> "Today"
                                    },
                                    color = GoldLight
                                )
                            }
                            if (isOwner) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Hijri:", color = PureWhite.copy(alpha = 0.85f), fontSize = 11.sp)
                                    IconButton(
                                        onClick = { viewModel.setHijriOffsetDays((hijriOffset - 1).coerceIn(-2, 2)) },
                                        modifier = Modifier.testTag("hijri_offset_minus")
                                    ) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Minus 1 Hijri day", tint = GoldLight)
                                    }
                                    Text(
                                        text = "${if (hijriOffset >= 0) "+$hijriOffset" else hijriOffset}d",
                                        color = GoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    IconButton(
                                        onClick = { viewModel.setHijriOffsetDays((hijriOffset + 1).coerceIn(-2, 2)) },
                                        modifier = Modifier.testTag("hijri_offset_plus")
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Plus 1 Hijri day", tint = GoldLight)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dual Hijri + Gregorian Month Grid Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                        Row(Modifier.fillMaxWidth()) {
                            dayNames.forEachIndexed { idx, label ->
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 5) EmeraldDeep else InkMuted
                                )
                            }
                        }
                        gridCells.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                week.forEach { cell ->
                                    val dayEvents = eventsByIsoDate[cell.gregorian.toIsoString()].orEmpty()
                                    val isSelected = cell.gregorian == selectedDate
                                    val bgColor = when {
                                        isSelected -> EmeraldDeep
                                        cell.isToday -> GoldLight.copy(alpha = 0.7f)
                                        cell.isCurrentMonth -> CreamBackground.copy(alpha = 0.6f)
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgColor)
                                            .then(
                                                if (cell.isToday && !isSelected) Modifier.border(1.5.dp, GoldAccent, RoundedCornerShape(10.dp))
                                                else Modifier
                                            )
                                            .clickable { selectedDate = cell.gregorian }
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            // 1. Hijri day prominent
                                            Text(
                                                text = cell.hijri.day.toString(),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    isSelected -> GoldLight
                                                    cell.isCurrentMonth -> EmeraldDeep
                                                    else -> InkMuted.copy(alpha = 0.4f)
                                                }
                                            )
                                            // 2. Gregorian day below
                                            Text(
                                                text = cell.gregorian.day.toString(),
                                                fontSize = 10.sp,
                                                color = when {
                                                    isSelected -> PureWhite.copy(alpha = 0.9f)
                                                    cell.isCurrentMonth -> InkMuted
                                                    else -> InkMuted.copy(alpha = 0.35f)
                                                }
                                            )
                                            if (dayEvents.isNotEmpty()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    dayEvents.take(3).forEach { ev ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) GoldLight else CalendarEventCategory.fromRaw(ev.eventType).color)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Lamba ta sama = Hijra • Lamba ta ƙasa = Gregorian (Miladiyya)"
                                AppLanguage.ARABIC -> "الرقم العلوي = هجري • الرقم السفلي = ميلادي"
                                AppLanguage.ENGLISH -> "Top number = Hijri • Bottom number = Gregorian"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Selected Day Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldLight.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "1. ${selectedDayHijri.format(language)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "2. ${selectedDate.toIsoString()} (${selectedDayEvents.size} event(s))",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                        }
                        if (canManage) {
                            OutlinedButton(
                                onClick = {
                                    editingEvent = CalendarEventEntity(
                                        title = "",
                                        eventType = CalendarEventCategory.GRADUATION.storageKey,
                                        dateLabel = selectedDate.toIsoString(),
                                        hijriNote = selectedDayHijri.format(language),
                                        description = ""
                                    )
                                    showEditorDialog = true
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("+ Here")
                            }
                        }
                    }
                }
            }

            // Category Filter Chips (including Graduation / Bikin Yaye Ɗalibai)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${events.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(CalendarEventCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.localizedLabel(language), maxLines = 1) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(cat.color)
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Future School Events Timetable List
            item {
                SectionHeader(
                    when (language) {
                        AppLanguage.HAUSA -> "Jadawalin Bikukuwa da Lokutan Gaba"
                        AppLanguage.ARABIC -> "جدول المناسبات والأحداث القادمة"
                        AppLanguage.ENGLISH -> "Future School Events Timetable"
                    }
                )
            }

            if (filteredEvents.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.Event,
                        title = "No Events in This Category",
                        message = "The School Owner can schedule graduations (Bikin Yaye Ɗalibai), exams, Eid holidays, boarding events, and live classes."
                    )
                }
            } else {
                items(filteredEvents, key = { it.id }) { ev ->
                    val category = CalendarEventCategory.fromRaw(ev.eventType)
                    val parsedDate = SimpleDate.parseIsoOrNull(ev.dateLabel)
                    val autoHijri = parsedDate?.let { DualHijriCalendar.gregorianToHijri(it, hijriOffset).format(language) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = category.localizedLabel(language),
                                    backgroundColor = category.color.copy(alpha = 0.14f),
                                    contentColor = category.color
                                )
                                if (canManage) {
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingEvent = ev
                                                showEditorDialog = true
                                            },
                                            modifier = Modifier.testTag("edit_calendar_event_${ev.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Event", tint = EmeraldDeep)
                                        }
                                        IconButton(
                                            onClick = { deletingEvent = ev },
                                            modifier = Modifier.testTag("delete_calendar_event_${ev.id}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Event", tint = DangerRed)
                                        }
                                    }
                                }
                            }
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = "1. Hijri: ${ev.hijriNote.ifBlank { autoHijri ?: "Admin-configured" }}  •  2. Gregorian: ${ev.dateLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldDark,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ev.description.isNotBlank()) {
                                Text(ev.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        val base = editingEvent
        var title by remember(base) { mutableStateOf(base?.title.orEmpty()) }
        var category by remember(base) { mutableStateOf(CalendarEventCategory.fromRaw(base?.eventType ?: "Graduation")) }
        var dateLabel by remember(base) { mutableStateOf(base?.dateLabel?.ifBlank { selectedDate.toIsoString() } ?: selectedDate.toIsoString()) }
        var hijriNote by remember(base) {
            val initialParsed = SimpleDate.parseIsoOrNull(base?.dateLabel.orEmpty()) ?: selectedDate
            mutableStateOf(base?.hijriNote?.ifBlank { DualHijriCalendar.gregorianToHijri(initialParsed, hijriOffset).format(language) }
                ?: DualHijriCalendar.gregorianToHijri(selectedDate, hijriOffset).format(language))
        }
        var desc by remember(base) { mutableStateOf(base?.description.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = {
                Text(
                    if (base != null && base.id > 0L) "Edit Calendar Event" else "Add Future School Event",
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Category (e.g. Bikin Yaye Ɗalibai / Exam / Eid)", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CalendarEventCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    if (title.isBlank() && cat == CalendarEventCategory.GRADUATION) {
                                        title = "Bikin Yaye Ɗalibai (Graduation / Walima)"
                                    }
                                },
                                label = { Text(cat.localizedLabel(language), fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Event Title *") },
                        modifier = Modifier.fillMaxWidth().testTag("calendar_title_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { next ->
                            dateLabel = next
                            SimpleDate.parseIsoOrNull(next)?.let { parsed ->
                                hijriNote = DualHijriCalendar.gregorianToHijri(parsed, hijriOffset).format(language)
                            }
                        },
                        label = { Text("Gregorian Date (YYYY-MM-DD)") },
                        supportingText = { Text("Auto-computes Hijri date when formatted as YYYY-MM-DD.") },
                        modifier = Modifier.fillMaxWidth().testTag("calendar_date_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hijriNote,
                        onValueChange = { hijriNote = it },
                        label = { Text("1. Hijri Date") },
                        modifier = Modifier.fillMaxWidth().testTag("calendar_hijri_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Details / Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    err?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            err = "Event title is required."
                        } else {
                            err = null
                            val updated = CalendarEventEntity(
                                id = base?.id ?: 0L,
                                title = title.trim(),
                                eventType = category.storageKey,
                                dateLabel = dateLabel.trim(),
                                hijriNote = hijriNote.trim(),
                                description = desc.trim()
                            )
                            if (confirmBeforeActions) {
                                pendingSaveEvent = updated
                            } else {
                                if (updated.id > 0L) viewModel.updateCalendarEvent(updated)
                                else viewModel.addCalendarEvent(updated.title, updated.eventType, updated.dateLabel, updated.hijriNote, updated.description)
                                showEditorDialog = false
                                editingEvent = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_calendar_event_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Event") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }

    pendingSaveEvent?.let { target ->
        ConfirmActionDialog(
            title = if (target.id > 0L) "Save Event Changes?" else "Add Future Event?",
            message = "Save \"${target.title}\" (${target.hijriNote} • ${target.dateLabel})?",
            confirmTag = "confirm_save_calendar_event_btn",
            onConfirm = {
                if (target.id > 0L) viewModel.updateCalendarEvent(target)
                else viewModel.addCalendarEvent(target.title, target.eventType, target.dateLabel, target.hijriNote, target.description)
                pendingSaveEvent = null
                showEditorDialog = false
                editingEvent = null
            },
            onDismiss = { pendingSaveEvent = null }
        )
    }

    deletingEvent?.let { target ->
        ConfirmActionDialog(
            title = "Delete Calendar Event?",
            message = "Permanently remove \"${target.title}\" (${target.dateLabel}) from the school calendar?",
            isDestructive = true,
            confirmTag = "confirm_delete_calendar_event_btn",
            onConfirm = {
                viewModel.deleteCalendarEvent(target)
                deletingEvent = null
            },
            onDismiss = { deletingEvent = null }
        )
    }
}
