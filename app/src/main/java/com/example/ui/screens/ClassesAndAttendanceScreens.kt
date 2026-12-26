package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*

@Composable
fun ClassManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Class Management", subtitle = "Levels, Capacity & Student Counts", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) == true) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Create Class")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (classes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Class, "No Classes Configured", "Create classes and assign official Hikmah learning levels, teachers, and capacity.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(classes, key = { it.id }) { c ->
                    val enrolled = students.count { it.classId == c.id }
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                StatusPill("$enrolled / ${c.capacity} Students")
                            }
                            Text("Level: ${c.levelName} • Teacher: ${c.teacherName}", color = EmeraldMedium)
                            Text("Session: ${c.academicSession}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var capacity by remember { mutableStateOf("25") }
        var pickedLevel by remember(levels) { mutableStateOf(levels.firstOrNull()) }
        var pickedTeacher by remember(teachers) { mutableStateOf(teachers.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Create Class") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Class Name (e.g. Halqah Al-Fajr A)") })
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it.filter(Char::isDigit) }, label = { Text("Capacity") })
                    Text("Learning Level", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        levels.forEach { l ->
                            FilterChip(selected = pickedLevel?.id == l.id, onClick = { pickedLevel = l }, label = { Text(l.name) })
                        }
                    }
                    if (teachers.isNotEmpty()) {
                        Text("Assigned Teacher", style = MaterialTheme.typography.labelLarge)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            teachers.forEach { t ->
                                FilterChip(selected = pickedTeacher?.id == t.id, onClick = { pickedTeacher = t }, label = { Text(t.fullName) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lvl = pickedLevel
                        if (name.isNotBlank() && lvl != null) {
                            viewModel.saveClass(
                                SchoolClassEntity(
                                    name = name.trim(),
                                    levelId = lvl.id,
                                    levelName = lvl.name,
                                    teacherId = pickedTeacher?.id ?: 0L,
                                    teacherName = pickedTeacher?.fullName ?: "Unassigned",
                                    academicSession = config.academicYear,
                                    capacity = capacity.toIntOrNull() ?: 25
                                )
                            )
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Create Class") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SubjectManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Subject Management", subtitle = "Qur'an & Islamic Studies", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) == true) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Add Subject")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (subjects.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Book, "No Subjects Created", "Administrators can create examination subjects (e.g., Tajweed, Hifz, Fiqh, Hadith, Arabic) and assign teachers.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(subjects, key = { it.id }) { sub ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${sub.code} — ${sub.name}", style = MaterialTheme.typography.titleMedium)
                                StatusPill(sub.category, GoldLight, GoldDark)
                            }
                            Text("Class: ${sub.className} • Teacher: ${sub.teacherName} • Max Score: ${sub.maxScore}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Qur'an Studies") }
        var maxScore by remember { mutableStateOf("100") }
        var pickedClass by remember(classes) { mutableStateOf<SchoolClassEntity?>(null) }
        var pickedTeacher by remember(teachers) { mutableStateOf<TeacherEntity?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Create Subject") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name (e.g. Tajweed)") })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. QRN-101)") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    OutlinedTextField(value = maxScore, onValueChange = { maxScore = it.filter(Char::isDigit) }, label = { Text("Max Score") })
                    if (classes.isNotEmpty()) {
                        Text("Assign Class", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(classes) { c ->
                                FilterChip(selected = pickedClass?.id == c.id, onClick = { pickedClass = c }, label = { Text(c.name) })
                            }
                        }
                    }
                    if (teachers.isNotEmpty()) {
                        Text("Responsible Teacher", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(teachers) { t ->
                                FilterChip(selected = pickedTeacher?.id == t.id, onClick = { pickedTeacher = t }, label = { Text(t.fullName) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.saveSubject(
                                SubjectEntity(
                                    name = name.trim(),
                                    code = code.trim().uppercase().ifBlank { "SUB" },
                                    category = category.trim(),
                                    classId = pickedClass?.id ?: 0L,
                                    className = pickedClass?.name ?: "All Classes",
                                    teacherId = pickedTeacher?.id ?: 0L,
                                    teacherName = pickedTeacher?.fullName ?: "Unassigned",
                                    maxScore = maxScore.toIntOrNull() ?: 100
                                )
                            )
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Subject") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun TeacherAssignmentScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var pickedTeacher by remember(teachers) { mutableStateOf(teachers.firstOrNull()) }
    var pickedClass by remember(classes) { mutableStateOf(classes.firstOrNull()) }
    var pickedSubject by remember(subjects) { mutableStateOf(subjects.firstOrNull()) }
    var pickedLevel by remember(levels) { mutableStateOf(levels.firstOrNull()) }

    Scaffold(
        topBar = { DarulTopBar(title = "Teacher Assignment", subtitle = "Classes, Subjects & Levels", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Owner Permission Required", "Only the Owner or a delegated staff member can change teacher assignments.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (teachers.isEmpty()) {
                EmptyStatePanel(Icons.Default.Badge, "No Teachers Available", "Register teachers in Teacher Management first.")
            } else {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Teacher", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(teachers) { t ->
                                FilterChip(selected = pickedTeacher?.id == t.id, onClick = { pickedTeacher = t }, label = { Text(t.fullName) })
                            }
                        }
                        if (classes.isNotEmpty()) {
                            Text("Assign Class", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(classes) { c ->
                                    FilterChip(selected = pickedClass?.id == c.id, onClick = { pickedClass = c }, label = { Text(c.name) })
                                }
                            }
                        }
                        if (subjects.isNotEmpty()) {
                            Text("Assign Subject", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(subjects) { s ->
                                    FilterChip(selected = pickedSubject?.id == s.id, onClick = { pickedSubject = s }, label = { Text(s.name) })
                                }
                            }
                        }
                        Text("Assign Qur'an Learning Level", style = MaterialTheme.typography.labelLarge)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            levels.forEach { l ->
                                FilterChip(selected = pickedLevel?.id == l.id, onClick = { pickedLevel = l }, label = { Text(l.name) })
                            }
                        }
                        Button(
                            onClick = {
                                val t = pickedTeacher ?: return@Button
                                pickedClass?.let { c ->
                                    viewModel.saveClass(c.copy(teacherId = t.id, teacherName = t.fullName))
                                }
                                pickedSubject?.let { s ->
                                    viewModel.saveSubject(s.copy(teacherId = t.id, teacherName = t.fullName))
                                }
                                viewModel.saveTeacher(
                                    t.copy(
                                        assignedClassesSummary = pickedClass?.name ?: t.assignedClassesSummary,
                                        assignedSubjectsSummary = pickedSubject?.name ?: t.assignedSubjectsSummary,
                                        assignedLevelsSummary = pickedLevel?.name ?: t.assignedLevelsSummary
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) {
                            Text("Save Teacher Assignment")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimetableScreen(
    viewModel: SchoolViewModel,
    onOpenCalendar: () -> Unit = {},
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val slots by viewModel.timetable.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val canManageTimetable = isOwner ||
        activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) == true ||
        activeUser?.hasPermission(DelegatedPermission.MANAGE_SETTINGS) == true

    var selectedFilter by remember { mutableStateOf("ALL") }
    var editingSlot by remember { mutableStateOf<TimetableSlotEntity?>(null) }
    var showAddSlot by remember { mutableStateOf(false) }
    var deletingSlot by remember { mutableStateOf<TimetableSlotEntity?>(null) }
    var pendingSaveSlot by remember { mutableStateOf<Pair<TimetableSlotEntity, Boolean>?>(null) }
    var showScheduleSettings by remember { mutableStateOf(false) }
    var pendingSaveConfig by remember { mutableStateOf<SchoolConfigEntity?>(null) }

    val filters = listOf(
        "ALL" to "All (${slots.size})",
        "MON_WED" to "Mon–Wed",
        "THU_FRI" to "Alhamis & Jumma'a",
        "SAT_SUN" to "Sat–Sun (≤12:30)",
        "NIGHT" to "Zuwa da Daddare",
        "BOARDING" to "Masu Kwana"
    )

    val displayedSlots = remember(slots, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> slots
            "THU_FRI" -> slots.filter {
                val g = it.dayGroup.uppercase()
                g == "THU" || g == "FRI" || g == "THU_FRI" ||
                    it.daysLabel.contains("Thu", true) || it.daysLabel.contains("Fri", true)
            }
            "BOARDING" -> slots.filter {
                it.dayGroup.equals("BOARDING", true) ||
                    it.daysLabel.contains("Boarding", true) ||
                    it.daysLabel.contains("Kwana", true) ||
                    it.levelName.contains("Boarding", true)
            }
            else -> slots.filter { it.dayGroup.equals(selectedFilter, true) }
        }
    }

    val tableHScroll = rememberScrollState()

    Scaffold(
        topBar = {
            DarulTopBar(
                title = when (language) {
                    AppLanguage.HAUSA -> "Jadawalin Karatu (Table)"
                    AppLanguage.ARABIC -> "الجدول الدراسي (جدول منظم)"
                    AppLanguage.ENGLISH -> "School Timetable (Table)"
                },
                subtitle = "${config.timeZoneId} • Weekly & Boarding Schedule",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier.testTag("timetable_open_calendar_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Open Hijri Calendar")
                    }
                    if (canManageTimetable) {
                        IconButton(
                            onClick = { showScheduleSettings = true },
                            modifier = Modifier.testTag("timetable_policy_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Configure Schedule Times")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (canManageTimetable) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingSlot = null
                        showAddSlot = true
                    },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("add_timetable_slot_fab"),
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Timetable Session") },
                    text = { Text("Add Session") }
                )
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IslamicHeroHeader(
                    title = "Official Weekly Timetable",
                    subtitle = "Mon–Wed • Alhamis & Jumma'a (Morning ends ${config.thuFriMorningEndTime}) • Sat–Sun (≤12:30 PM) • Zuwa da Daddare • Ɗalibai Masu Kwana",
                    badgeText = "TIME ZONE: ${config.timeZoneId.uppercase()}"
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("timetable_dual_calendar_shortcut"),
                        border = BorderStroke(1.dp, EmeraldDeep)
                    ) {
                        Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hijri & Future Calendar", maxLines = 1)
                    }
                    if (canManageTimetable) {
                        OutlinedButton(
                            onClick = { showScheduleSettings = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Text("Policy")
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("timetable_filter_$key")
                        )
                    }
                }
            }

            // Structured Scrollable Table
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(tableHScroll)
                    ) {
                        // Table Header Row
                        Row(
                            modifier = Modifier
                                .background(EmeraldDeep)
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Day / Group", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(150.dp))
                            Text("Time (Start – End)", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(145.dp))
                            Text("Session / Activity", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(190.dp))
                            Text("Group / Level", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(115.dp))
                            Text("Teacher / Ustadh", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(135.dp))
                            if (canManageTimetable) {
                                Text("Actions", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(100.dp))
                            }
                        }

                        if (displayedSlots.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .width(740.dp)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No timetable sessions in this filter. Tap '+ Add Session' to create one.", color = InkMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            displayedSlots.forEachIndexed { idx, slot ->
                                val rowBg = if (idx % 2 == 0) PureWhite else CreamBackground.copy(alpha = 0.65f)
                                Row(
                                    modifier = Modifier
                                        .background(rowBg)
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.width(150.dp).padding(end = 6.dp)) {
                                        Text(slot.daysLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EmeraldDeep)
                                        Text(slot.dayGroup, fontSize = 10.sp, color = InkMuted)
                                    }
                                    Text(
                                        "${slot.startTime}\n→ ${slot.endTime}",
                                        fontSize = 11.sp,
                                        color = if (slot.isMorningAttendanceOnly) GoldDark else InkPrimary,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.width(145.dp).padding(end = 6.dp)
                                    )
                                    Text(slot.sessionTitle, fontSize = 12.sp, color = InkPrimary, modifier = Modifier.width(190.dp).padding(end = 6.dp))
                                    Text(slot.levelName, fontSize = 11.sp, color = EmeraldDeep, modifier = Modifier.width(115.dp).padding(end = 6.dp))
                                    Text(slot.teacherName, fontSize = 11.sp, color = InkMuted, modifier = Modifier.width(135.dp).padding(end = 6.dp))
                                    if (canManageTimetable) {
                                        Row(Modifier.width(100.dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingSlot = slot
                                                    showAddSlot = true
                                                },
                                                modifier = Modifier.testTag("edit_timetable_slot_${slot.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Slot", tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { deletingSlot = slot },
                                                modifier = Modifier.testTag("delete_timetable_slot_${slot.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Slot", tint = DangerRed, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Tip: Scroll the table left/right to see all columns. The School Owner can manage Thursday/Friday times, Night sessions (Zuwa da Daddare), and Boarding schedules (Masu Kwana).",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }
    }

    if (showScheduleSettings) {
        var fajrLabel by remember(config) { mutableStateOf(config.fajrStartTimeLabel) }
        var thuFriEnd by remember(config) { mutableStateOf(config.thuFriMorningEndTime) }
        AlertDialog(
            onDismissRequest = { showScheduleSettings = false },
            title = { Text("Schedule Policy (${config.timeZoneId})", color = EmeraldDeep, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fajrLabel,
                        onValueChange = { fajrLabel = it },
                        label = { Text("Fajr Start Label (e.g. After Fajr)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = thuFriEnd,
                        onValueChange = { thuFriEnd = it },
                        label = { Text("Thu–Fri Morning End Time (HH:mm or AM/PM)") },
                        singleLine = true
                    )
                    Text(
                        "Weekend (Sat–Sun) sessions are capped at 12:30 PM unless the School Owner enables override on a special/boarding slot.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = config.copy(
                            fajrStartTimeLabel = fajrLabel.trim().ifBlank { "After Fajr" },
                            thuFriMorningEndTime = thuFriEnd.trim().ifBlank { "09:00" }
                        )
                        if (confirmBeforeActions) {
                            pendingSaveConfig = updated
                        } else {
                            viewModel.saveSchoolConfig(updated)
                            showScheduleSettings = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Policy") }
            },
            dismissButton = { TextButton(onClick = { showScheduleSettings = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
        )
    }

    if (showAddSlot) {
        val current = editingSlot
        var dayGroup by remember(current) { mutableStateOf(current?.dayGroup ?: "THU") }
        var daysLabel by remember(current) { mutableStateOf(current?.daysLabel ?: "Thursday (Alhamis)") }
        var start by remember(current) { mutableStateOf(current?.startTime ?: "After Subh (Prayer)") }
        var end by remember(current) { mutableStateOf(current?.endTime ?: "09:00 AM") }
        var title by remember(current) { mutableStateOf(current?.sessionTitle.orEmpty()) }
        var levelName by remember(current) { mutableStateOf(current?.levelName ?: "All Levels") }
        var teacher by remember(current) { mutableStateOf(current?.teacherName ?: "Assigned Ustadh / Ustadhah") }
        var isMorningOnly by remember(current) { mutableStateOf(current?.isMorningAttendanceOnly ?: false) }
        var ownerOverride by remember { mutableStateOf(false) }

        val presets = listOf(
            "THU" to "Thursday (Alhamis)",
            "FRI" to "Friday (Jumma'a)",
            "MON_WED" to "Mon – Wed",
            "SAT_SUN" to "Sat & Sun",
            "NIGHT" to "Zuwa da Daddare (Night)",
            "BOARDING" to "Masu Kwana (Boarding)"
        )

        AlertDialog(
            onDismissRequest = {
                showAddSlot = false
                editingSlot = null
            },
            title = {
                Text(
                    if (current == null) "Add Timetable Session" else "Edit Session: ${current.daysLabel}",
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Day Group Preset", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        presets.forEach { (code, label) ->
                            FilterChip(
                                selected = dayGroup == code,
                                onClick = {
                                    dayGroup = code
                                    daysLabel = label
                                    if (code == "NIGHT") {
                                        start = "After Maghrib (Prayer)"
                                        end = "08:30 PM"
                                    } else if (code == "BOARDING") {
                                        levelName = "Boarding Group"
                                        start = "After Isha"
                                        end = "09:30 PM"
                                    } else if (code == "SAT_SUN") {
                                        start = "After Subh (Prayer)"
                                        end = "12:30 PM"
                                    }
                                },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = daysLabel, onValueChange = { daysLabel = it }, label = { Text("Days Label *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Session Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Time") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = levelName, onValueChange = { levelName = it }, label = { Text("Group / Level (e.g. Boarding / All Levels)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Assigned Teacher / Supervisor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Morning Attendance Only", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isMorningOnly, onCheckedChange = { isMorningOnly = it })
                    }
                    if (isOwner && dayGroup == "SAT_SUN") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Owner Override (allow >12:30 PM)", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            Switch(checked = ownerOverride, onCheckedChange = { ownerOverride = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && daysLabel.isNotBlank()) {
                            val updated = TimetableSlotEntity(
                                id = current?.id ?: 0L,
                                dayGroup = dayGroup,
                                daysLabel = daysLabel.trim(),
                                startTime = start.trim(),
                                endTime = end.trim(),
                                sessionTitle = title.trim(),
                                levelName = levelName.trim().ifBlank { "All Levels" },
                                teacherName = teacher.trim().ifBlank { "Assigned Ustadh / Ustadhah" },
                                isMorningAttendanceOnly = isMorningOnly
                            )
                            if (confirmBeforeActions) {
                                pendingSaveSlot = updated to ownerOverride
                            } else {
                                if (updated.id == 0L) viewModel.addTimetableSlot(updated, allowOwnerOverride = ownerOverride)
                                else viewModel.updateTimetableSlot(updated, allowOwnerOverride = ownerOverride)
                                showAddSlot = false
                                editingSlot = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_timetable_slot_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddSlot = false
                        editingSlot = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }

    pendingSaveSlot?.let { (target, override) ->
        ConfirmActionDialog(
            title = if (target.id == 0L) "Add Timetable Session?" else "Save Timetable Changes?",
            message = "Save \"${target.sessionTitle}\" (${target.daysLabel} • ${target.startTime} – ${target.endTime})?",
            confirmTag = "confirm_save_timetable_slot_btn",
            onConfirm = {
                if (target.id == 0L) viewModel.addTimetableSlot(target, allowOwnerOverride = override)
                else viewModel.updateTimetableSlot(target, allowOwnerOverride = override)
                pendingSaveSlot = null
                showAddSlot = false
                editingSlot = null
            },
            onDismiss = { pendingSaveSlot = null }
        )
    }

    pendingSaveConfig?.let { targetConfig ->
        ConfirmActionDialog(
            title = "Save Schedule Policy?",
            message = "Update Fajr label to \"${targetConfig.fajrStartTimeLabel}\" and Thu–Fri end to \"${targetConfig.thuFriMorningEndTime}\"?",
            onConfirm = {
                viewModel.saveSchoolConfig(targetConfig)
                pendingSaveConfig = null
                showScheduleSettings = false
            },
            onDismiss = { pendingSaveConfig = null }
        )
    }

    deletingSlot?.let { target ->
        ConfirmActionDialog(
            title = "Delete Timetable Session?",
            message = "Remove \"${target.sessionTitle}\" (${target.daysLabel}) from the school timetable?",
            isDestructive = true,
            confirmTag = "confirm_delete_timetable_slot_btn",
            onConfirm = {
                viewModel.deleteTimetableSlot(target)
                deletingSlot = null
            },
            onDismiss = { deletingSlot = null }
        )
    }
}

@Composable
fun DailyAttendanceScreen(
    viewModel: SchoolViewModel,
    onNavigateReports: () -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var dateLabel by remember { mutableStateOf(viewModel.todayDate()) }
    var selectedSlot by remember { mutableStateOf("MORNING") }
    var pendingCorrection by remember { mutableStateOf<Triple<StudentEntity, AttendanceStatus, String>?>(null) }

    val sessionSlots = remember {
        listOf(
            "MORNING" to "Morning",
            "AFTERNOON" to "Afternoon (12:00–15:00)",
            "WEEKEND_MORNING" to "Weekend (≤12:30)"
        )
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Daily Attendance",
                subtitle = "$dateLabel • ${if (isOnline) "Online" else "Offline (Queued)"}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onNavigateReports) {
                        Icon(Icons.Default.Assessment, contentDescription = "Attendance Reports")
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        if (role?.canMarkAttendance() != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Teacher or Admin Access Required", "Only authorized teachers and administrators can mark daily student attendance.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Session Date (YYYY-MM-DD • Africa/Lagos)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Session Slot (Duplicate Guard Active)", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sessionSlots) { (slotCode, slotLabel) ->
                            FilterChip(
                                selected = selectedSlot == slotCode,
                                onClick = { selectedSlot = slotCode },
                                label = { Text(slotLabel) }
                            )
                        }
                    }
                }
            }
            if (students.isEmpty()) {
                item {
                    EmptyStatePanel(Icons.Default.PeopleOutline, "No Students Enrolled", "Enroll students first before marking daily attendance.")
                }
            } else {
                items(students, key = { it.id }) { s ->
                    val existing = attendance.firstOrNull {
                        it.studentId == s.id && it.dateLabel == dateLabel && it.sessionSlot == selectedSlot
                    }
                    val current = existing?.status
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text("${s.studentCode} • ${s.className}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                    if (!existing?.correctionReason.isNullOrBlank()) {
                                        Text(
                                            "Corrected: ${existing?.correctionReason}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldDark
                                        )
                                    }
                                }
                                if (current != null) StatusPill(current)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttendanceStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = current == st.name,
                                        onClick = {
                                            if (existing == null) {
                                                viewModel.markAttendance(s, dateLabel, st, "", selectedSlot, "")
                                            } else {
                                                pendingCorrection = Triple(s, st, existing.status)
                                            }
                                        },
                                        label = { Text(st.label, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCorrection?.let { (student, newStatus, previousStatus) ->
        var reason by remember(student.id, newStatus) { mutableStateOf("") }
        var remarks by remember(student.id, newStatus) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { pendingCorrection = null },
            title = { Text("Documented Attendance Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${student.fullName} (${student.studentCode}) is already marked $previousStatus for $dateLabel ($selectedSlot). Silent duplicates are blocked — provide an audit reason to update to ${newStatus.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Correction Reason *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Additional Remarks (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markAttendance(
                            student = student,
                            dateLabel = dateLabel,
                            status = newStatus,
                            remarks = remarks.trim(),
                            sessionSlot = selectedSlot,
                            correctionReason = reason.trim()
                        )
                        pendingCorrection = null
                    },
                    enabled = reason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Record Correction") }
            },
            dismissButton = { TextButton(onClick = { pendingCorrection = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AttendanceReportScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    var datePrefix by remember { mutableStateOf("") }

    val filtered = attendance.filter { datePrefix.isBlank() || it.dateLabel.startsWith(datePrefix.trim()) }
    val present = filtered.count { it.status == AttendanceStatus.PRESENT.name }
    val absent = filtered.count { it.status == AttendanceStatus.ABSENT.name }
    val late = filtered.count { it.status == AttendanceStatus.LATE.name }
    val excused = filtered.count { it.status == AttendanceStatus.EXCUSED.name }
    val overallPct = if (filtered.isEmpty()) 0 else ((present + late) * 100) / filtered.size

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Attendance Reports",
                subtitle = "Daily, Weekly & Monthly Summaries",
                onBack = onBack,
                actions = {
                    if (filtered.isNotEmpty()) {
                        IconButton(onClick = {
                            val rows = filtered.take(50).joinToString("") {
                                "<tr><td>${it.dateLabel}</td><td>${it.studentCode}</td><td>${it.studentName}</td><td>${it.status}</td></tr>"
                            }
                            PrintHelper.printHtmlDocument(
                                context,
                                "DARUL_HIKAM01_Attendance_Report",
                                "<html><body style='font-family:sans-serif;padding:24px'><h2 style='color:#123d2b'>DARUL HIKAM01 — Attendance Report ($overallPct%)</h2><p>Present: $present | Absent: $absent | Late: $late | Excused: $excused</p><table border='1' cellpadding='6' cellspacing='0' width='100%'><tr><th>Date</th><th>Student ID</th><th>Name</th><th>Status</th></tr>$rows</table></body></html>"
                            )
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "Print Attendance Report")
                        }
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = datePrefix,
                    onValueChange = { datePrefix = it },
                    label = { Text("Filter by Year-Month or Date (e.g. 2026-12)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard("Rate", "$overallPct%", Icons.Default.Percent, Modifier.weight(1f))
                    MetricCard("Present", "$present", Icons.Default.CheckCircle, Modifier.weight(1f), accentColor = SuccessGreen)
                    MetricCard("Absent", "$absent", Icons.Default.Cancel, Modifier.weight(1f), accentColor = DangerRed)
                    MetricCard("Late/Exc", "${late + excused}", Icons.Default.Schedule, Modifier.weight(1f), accentColor = GoldDark)
                }
            }
            if (students.isNotEmpty() && filtered.isNotEmpty()) {
                item { SectionHeader("Student Attendance Percentages") }
                items(students, key = { it.id }) { s ->
                    val recs = filtered.filter { it.studentId == s.id }
                    val sPresent = recs.count { it.status == AttendanceStatus.PRESENT.name }
                    val pct = if (recs.isEmpty()) 0 else (sPresent * 100) / recs.size
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${s.studentCode} • ${s.fullName}", style = MaterialTheme.typography.titleSmall)
                                Text("Sessions: ${recs.size} (Present: $sPresent)", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                            StatusPill("$pct%")
                        }
                    }
                }
            } else {
                item {
                    EmptyStatePanel(Icons.Default.Assessment, "No Attendance Records", "Mark daily attendance to view attendance summaries and printable reports.")
                }
            }
        }
    }
}
