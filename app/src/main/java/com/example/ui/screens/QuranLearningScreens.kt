package com.example.ui.screens

import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun QuranLevelsScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val canConfigureLevels = activeUser?.hasPermission(DelegatedPermission.MANAGE_SETTINGS) == true ||
        activeUser?.hasPermission(DelegatedPermission.MANAGE_CLASSES) == true

    var editingLevel by remember { mutableStateOf<QuranLevelEntity?>(null) }

    Scaffold(
        topBar = { DarulTopBar(title = "Qur'an Learning Levels", subtitle = "7 Official Hikmah Stages", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = EmeraldDeep), border = BorderStroke(1.dp, GoldAccent)) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_quran_hero),
                            contentDescription = "Illuminated Qur'an",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("DARUL HIKAM01 Qur'an Curriculum", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                            Text("Seven official Hikmah progression stages (Rawdah: 3 • Darul Hikam: 4). Reading & Hifz Juz are strictly validated (1–30); Baitul (40) & Darul (60) milestone units are Admin-configurable.", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onNavigate(AppRoutes.QURAN_READING) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary)) {
                                    Text("Reading", maxLines = 1)
                                }
                                Button(onClick = { onNavigate(AppRoutes.QURAN_HIFZ) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldMedium)) {
                                    Text("Hifz", maxLines = 1)
                                }
                                Button(onClick = { onNavigate(AppRoutes.QURAN_MURAJAAH) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldMedium)) {
                                    Text("Revision", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { onNavigate(AppRoutes.KHATMUL_QURAN) },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, GoldLight),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                            ) {
                                Text("Khatmul Qur'an Management & Graduation")
                            }
                        }
                    }
                }
            }

            items(levels, key = { it.id }) { lvl ->
                val count = students.count { it.learningLevelId == lvl.id }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, if (!lvl.isUnitConfirmed) GoldAccent else BorderWarm)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                text = "Stage ${lvl.orderIndex} • ${lvl.formattedMilestoneLabel()}",
                                backgroundColor = if (!lvl.isUnitConfirmed) GoldLight else EmeraldSoft,
                                contentColor = if (!lvl.isUnitConfirmed) GoldDark else EmeraldDeep
                            )
                            StatusPill("$count Students", GoldLight, GoldDark)
                        }
                        if (!lvl.isUnitConfirmed) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldLight.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, GoldAccent)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Unit Pending Confirmation • Stored as numeric milestone ${lvl.milestoneValue} (never mislabeled as Juz ${lvl.milestoneValue}).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                        Text(lvl.name, style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                        Text(lvl.arabicTitle, style = MaterialTheme.typography.titleMedium, color = GoldDark)
                        Text(lvl.description, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Text("Objectives: ${lvl.objectives}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        if (canConfigureLevels) {
                            OutlinedButton(
                                onClick = { editingLevel = lvl },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("configure_level_${lvl.orderIndex}"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (!lvl.isUnitConfirmed) "Confirm Official Milestone Unit" else "Configure Stage Milestone")
                            }
                        }
                    }
                }
            }
        }
    }

    editingLevel?.let { lvl ->
        var valueStr by remember(lvl.id) { mutableStateOf(lvl.milestoneValue.toString()) }
        var unit by remember(lvl.id) { mutableStateOf(lvl.milestoneUnit) }
        var confirmed by remember(lvl.id) { mutableStateOf(lvl.isUnitConfirmed) }
        var desc by remember(lvl.id) { mutableStateOf(lvl.description) }
        var objectives by remember(lvl.id) { mutableStateOf(lvl.objectives) }
        val numericVal = valueStr.toIntOrNull() ?: lvl.milestoneValue
        val quickUnits = if (numericVal > 30) {
            listOf("Hizb", "Parts", "School Units")
        } else {
            listOf("Juz", "Hizb", "Parts", "Letters")
        }

        AlertDialog(
            onDismissRequest = { editingLevel = null },
            title = { Text("Configure ${lvl.name}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Qur'an Juz never exceeds 30. For values 40 or 60, select the school's confirmed official unit (e.g. Hizb, Parts, or School Units).",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = valueStr,
                        onValueChange = { valueStr = it.filter(Char::isDigit) },
                        label = { Text("Numeric Milestone Value") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Quick Unit Presets", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickUnits.forEach { preset ->
                            FilterChip(
                                selected = unit.equals(preset, ignoreCase = true),
                                onClick = {
                                    unit = preset
                                    confirmed = true
                                },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Official Unit Label (leave blank if pending)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mark Unit Officially Confirmed", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = confirmed, onCheckedChange = { confirmed = it })
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Stage Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = objectives, onValueChange = { objectives = it }, label = { Text("Learning Objectives") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateQuranLevelMilestone(
                            level = lvl,
                            milestoneValue = valueStr.toIntOrNull() ?: lvl.milestoneValue,
                            milestoneUnit = unit.trim(),
                            isUnitConfirmed = confirmed,
                            description = desc.trim(),
                            objectives = objectives.trim()
                        )
                        editingLevel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Stage") }
            },
            dismissButton = { TextButton(onClick = { editingLevel = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun QuranReadingTrackerScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val logs by viewModel.readingLogs.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Qur'an Reading Tracker", subtitle = "Surah, Ayah, Page & Juz (1–30)", onBack = onBack) },
        floatingActionButton = {
            if (role?.canRecordLearning() == true && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Log Reading")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (logs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.MenuBook,
                    title = "No Reading Sessions Logged",
                    message = if (students.isEmpty()) "Enroll students first, then teachers can log daily Surah, Ayah, page, and Juz reading progress." else "Tap + to record a student's Qur'an reading session."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${log.studentCode} • ${log.studentName}", style = MaterialTheme.typography.titleMedium)
                                StatusPill(log.quality)
                            }
                            Text("Surah ${log.surahName} (${log.ayahRange}) • Page ${log.pageNumber} • Juz ${log.juzNumber}", color = EmeraldMedium, style = MaterialTheme.typography.bodyMedium)
                            if (log.teacherComments.isNotBlank()) Text("Comment: ${log.teacherComments}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            Text("${log.readingDate} • Recorded by ${log.recordedBy}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var surah by remember { mutableStateOf("") }
        var ayah by remember { mutableStateOf("") }
        var page by remember { mutableStateOf("1") }
        var juz by remember { mutableStateOf("1") }
        var quality by remember { mutableStateOf(AssessmentQuality.EXCELLENT) }
        var comment by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Log Qur'an Reading") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s ->
                            FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") })
                        }
                    }
                    OutlinedTextField(value = surah, onValueChange = { surah = it }, label = { Text("Surah Name") })
                    OutlinedTextField(value = ayah, onValueChange = { ayah = it }, label = { Text("Ayah Range (e.g. 1–15)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = page,
                            onValueChange = { page = it.filter(Char::isDigit) },
                            label = { Text("Page (1–604)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = juz,
                            onValueChange = { juz = it.filter(Char::isDigit) },
                            label = { Text("Juz (1–30)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssessmentQuality.entries.forEach { q ->
                            FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q.label) })
                        }
                    }
                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Teacher Comments") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (surah.isNotBlank()) {
                            viewModel.recordReadingLog(
                                QuranReadingLogEntity(
                                    studentId = selectedStudent.id,
                                    studentCode = selectedStudent.studentCode,
                                    studentName = selectedStudent.fullName,
                                    surahName = surah.trim(),
                                    ayahRange = ayah.trim().ifBlank { "1–10" },
                                    pageNumber = page.toIntOrNull() ?: 0,
                                    juzNumber = juz.toIntOrNull() ?: 0,
                                    readingDate = viewModel.todayDate(),
                                    quality = quality.label,
                                    teacherComments = comment.trim(),
                                    recordedBy = activeUser?.fullName ?: "Teacher"
                                )
                            )
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Log") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun HifzTrackerScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val records by viewModel.hifzRecords.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Hifz Tracker", subtitle = "Qur'an Memorization Records", onBack = onBack) },
        floatingActionButton = {
            if (role?.canRecordLearning() == true && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Record Hifz")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (records.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.AutoStories, "No Hifz Records Yet", "Teachers can record memorized Surahs, Ayahs, Juz, assessments, and revision status here.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(records, key = { it.id }) { rec ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rec.studentCode} • ${rec.studentName}", style = MaterialTheme.typography.titleMedium)
                                StatusPill(rec.revisionStatus, GoldLight, GoldDark)
                            }
                            Text("Memorized: Surah ${rec.surahName} (${rec.ayahRange}) • Juz ${rec.juzNumber}", color = EmeraldMedium)
                            Text("Assessment: ${rec.teacherAssessment} • ${rec.memorizationDate}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var surah by remember { mutableStateOf("") }
        var ayah by remember { mutableStateOf("") }
        var juz by remember { mutableStateOf("30") }
        var assessment by remember { mutableStateOf(AssessmentQuality.EXCELLENT.label) }
        var status by remember { mutableStateOf("Solid / Ready") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Record Memorization (Hifz)") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s ->
                            FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") })
                        }
                    }
                    OutlinedTextField(value = surah, onValueChange = { surah = it }, label = { Text("Memorized Surah") })
                    OutlinedTextField(value = ayah, onValueChange = { ayah = it }, label = { Text("Ayahs (e.g. 1–20 or Full)") })
                    OutlinedTextField(value = juz, onValueChange = { juz = it.filter(Char::isDigit) }, label = { Text("Juz Number (1–30)") })
                    OutlinedTextField(value = assessment, onValueChange = { assessment = it }, label = { Text("Teacher Assessment") })
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Revision Status") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (surah.isNotBlank()) {
                            viewModel.recordHifz(
                                HifzRecordEntity(
                                    studentId = selectedStudent.id,
                                    studentCode = selectedStudent.studentCode,
                                    studentName = selectedStudent.fullName,
                                    surahName = surah.trim(),
                                    ayahRange = ayah.trim().ifBlank { "Complete" },
                                    juzNumber = juz.toIntOrNull() ?: 0,
                                    memorizationDate = viewModel.todayDate(),
                                    teacherAssessment = assessment.trim(),
                                    revisionStatus = status.trim(),
                                    recordedBy = activeUser?.fullName ?: "Teacher"
                                )
                            )
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Hifz") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun MurajaahTrackerScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val logs by viewModel.murajaahLogs.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Muraja'ah Revision", subtitle = "Revision Assignments & Feedback", onBack = onBack) },
        floatingActionButton = {
            if (role?.canRecordLearning() == true && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Log Revision")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (logs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Replay, "No Muraja'ah Records Yet", "Track assigned revision portions, mistakes count, performance, and teacher feedback.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { m ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${m.studentCode} • ${m.studentName}", style = MaterialTheme.typography.titleMedium)
                                StatusPill(m.performance)
                            }
                            Text("Assigned: ${m.assignedPortion} | Completed: ${m.completedPortion}", color = EmeraldMedium)
                            Text("Mistakes: ${m.mistakesCount} • ${m.revisionDate}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            if (m.teacherFeedback.isNotBlank()) Text("Feedback: ${m.teacherFeedback}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var assigned by remember { mutableStateOf("") }
        var completed by remember { mutableStateOf("") }
        var mistakes by remember { mutableStateOf("0") }
        var perf by remember { mutableStateOf(AssessmentQuality.VERY_GOOD.label) }
        var feedback by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Record Muraja'ah Revision") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s ->
                            FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") })
                        }
                    }
                    OutlinedTextField(value = assigned, onValueChange = { assigned = it }, label = { Text("Assigned Portion (e.g. Juz 29)") })
                    OutlinedTextField(value = completed, onValueChange = { completed = it }, label = { Text("Completed Portion") })
                    OutlinedTextField(value = mistakes, onValueChange = { mistakes = it.filter(Char::isDigit) }, label = { Text("Mistakes Count") })
                    OutlinedTextField(value = perf, onValueChange = { perf = it }, label = { Text("Performance Rating") })
                    OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("Teacher Feedback") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (assigned.isNotBlank()) {
                            viewModel.recordMurajaah(
                                MurajaahLogEntity(
                                    studentId = selectedStudent.id,
                                    studentCode = selectedStudent.studentCode,
                                    studentName = selectedStudent.fullName,
                                    assignedPortion = assigned.trim(),
                                    completedPortion = completed.trim().ifBlank { assigned.trim() },
                                    revisionDate = viewModel.todayDate(),
                                    mistakesCount = mistakes.toIntOrNull() ?: 0,
                                    performance = perf.trim(),
                                    teacherFeedback = feedback.trim(),
                                    recordedBy = activeUser?.fullName ?: "Teacher"
                                )
                            )
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Revision") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun KhatmulQuranScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val records by viewModel.khatmulRecords.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var selectedWalimaCert by remember { mutableStateOf<OfficialWalimaCertificate?>(null) }

    val officialCertNumbers = remember {
        OfficialWalimaCatalog.certificates.map { it.certificateNumber }.toSet()
    }
    val additionalRecords = remember(records) {
        records.filter { it.certificateNumber !in officialCertNumbers }
    }
    val viewerWatermark = remember(activeUser) {
        val viewerId = activeUser?.schoolIdNo?.ifBlank { "DH-MEMBER" } ?: "DH-MEMBER"
        val viewerName = activeUser?.fullName?.ifBlank { "Member" } ?: "Member"
        "DH PROTECTED • $viewerId • $viewerName • ${viewModel.todayDate()}"
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Khatmul Qur'an & Walima",
                subtitle = "Protected Official Certificates (No Capture)",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_QURAN_LOGS) == true && students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("verify_khatmul_fab")
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = "Verify Khatmul")
                }
            }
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
            // Strict Anti-Screenshot / Anti-Recording / Anti-External-Camera Banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3F2)),
                    border = BorderStroke(1.5.dp, DangerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khatmul_security_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NoPhotography,
                                contentDescription = "Anti-capture protection active",
                                tint = DangerRed,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(24.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "KARIYA MAI TSAURI • ANTI-CAPTURE ACTIVE",
                                style = MaterialTheme.typography.titleSmall,
                                color = DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Babu Screenshot, babu Screen Record, kuma Haramci ne (strictly forbidden) ɗaukar hoton waɗannan takardun shaida da wani waya ko kyamara. Kowane kallo yana ɗauke da lambar ID ɗinka a matsayin shaida.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "حماية مشددة: يُمنع منعًا باتًا تصوير الشاشة أو تسجيلها أو التقاط صورة بكاميرا خارجية.",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Section Header for Previous Walima Graduates
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Official Walima Khatmul Qur'an Certificates",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Takardun Shaidar Saukan Al-Qur'ani na Walimar Shekarar da ta Wuce (${OfficialWalimaCatalog.certificates.size} Graduates • DARUL HIKAM01, Yola)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }
                    }
                }
            }

            // 5 Official Walima Certificate Cards
            items(OfficialWalimaCatalog.certificates, key = { it.certificateNumber }) { cert ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.5.dp, GoldAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("walima_cert_card_${cert.certificateNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(cert.certificateNumber, EmeraldSoft, EmeraldDeep)
                            StatusPill("Walima Verified", GoldLight, GoldDark)
                        }

                        Text(
                            text = cert.studentName,
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cert.arabicName,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Date / Ranar Sauka: ${cert.combinedDateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Medium
                        )

                        // Protected Certificate Preview with Dynamic Anti-Camera Watermark Overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.41f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldDeep.copy(alpha = 0.06f))
                                .clickable { selectedWalimaCert = cert }
                        ) {
                            Image(
                                painter = painterResource(id = cert.imageResId),
                                contentDescription = "Protected Walima Certificate for ${cert.studentName}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            ProtectedWatermarkOverlay(
                                watermarkText = viewerWatermark,
                                compact = true
                            )
                        }

                        Text(
                            text = "Signatories: ${cert.headTeacher} (Head Teacher) • ${cert.director} (Director) • ${cert.secretary} (Secretary)",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )

                        Button(
                            onClick = { selectedWalimaCert = cert },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_walima_cert_${cert.certificateNumber}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDeep,
                                contentColor = PureWhite
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("View Protected Certificate (No Capture)")
                        }
                    }
                }
            }

            // Additional Newly Verified Khatmul Records (if any)
            if (additionalRecords.isNotEmpty()) {
                item {
                    SectionHeader(title = "Additional Verified Graduates")
                }
                items(additionalRecords, key = { it.id }) { k ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${k.studentCode} • ${k.studentName}", style = MaterialTheme.typography.titleMedium)
                                StatusPill(k.verificationStatus, EmeraldSoft, EmeraldDeep)
                            }
                            Text(
                                "Certificate: ${k.certificateNumber} • Completed ${k.completionDate}",
                                color = GoldDark,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text("Supervising Teacher: ${k.supervisingTeacher}", style = MaterialTheme.typography.bodyMedium)
                            if (k.graduationNotes.isNotBlank()) {
                                Text(k.graduationNotes, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-Screen Protected Certificate Viewer Dialog (FLAG_SECURE enforced on Dialog Window)
    selectedWalimaCert?.let { cert ->
        ProtectedWalimaCertificateDialog(
            certificate = cert,
            viewerWatermark = viewerWatermark,
            onDismiss = { selectedWalimaCert = null }
        )
    }

    if (showDialog) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var date by remember { mutableStateOf(viewModel.todayDate()) }
        var teacher by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("Verified complete recitation and memorization of the Noble Qur'an.") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Verify Khatmul Qur'an Completion") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s ->
                            FilterChip(
                                selected = selectedStudent.id == s.id,
                                onClick = { selectedStudent = s },
                                label = { Text("${s.studentCode} ${s.fullName}") }
                            )
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Completion Date") })
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Supervising Teacher") })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Graduation Remarks") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.recordKhatmulQuran(selectedStudent, date, teacher.ifBlank { "Senior Ustadh" }, notes)
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Verify & Issue Certificate") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProtectedWatermarkOverlay(
    watermarkText: String,
    compact: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .rotate(-22f),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val rows = if (compact) 3 else 5
            repeat(rows) { idx ->
                Text(
                    text = if (idx % 2 == 0) {
                        "HARAMCI • NO SCREENSHOT / NO CAMERA"
                    } else {
                        watermarkText
                    },
                    color = EmeraldDeep.copy(alpha = if (compact) 0.16f else 0.19f),
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center
                )
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd),
            shape = RoundedCornerShape(6.dp),
            color = EmeraldDeep.copy(alpha = 0.84f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "NO CAPTURE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProtectedWalimaCertificateDialog(
    certificate: OfficialWalimaCertificate,
    viewerWatermark: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        // Apply FLAG_SECURE to the Dialog's own Android Window to block OS screenshots & screen recording
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
            onDispose { }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("protected_walima_dialog"),
            color = Color(0xFF0A1F16)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = certificate.certificateNumber,
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = certificate.studentName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_walima_cert_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Protected Certificate",
                            tint = PureWhite
                        )
                    }
                }

                // Protected Certificate Full View (No Download, Share, or Print)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = certificate.imageResId),
                        contentDescription = "Official Khatmul Qur'an Certificate of ${certificate.studentName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    ProtectedWatermarkOverlay(
                        watermarkText = viewerWatermark,
                        compact = false
                    )
                }

                // Strict Islamic & Technical Anti-Capture Notice
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRed.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "PROTECTED VIEW ONLY • Babu Screenshot, babu Screen Record, kuma Haramci ne ɗaukar hoto da wani waya ko kyamara ($viewerWatermark).",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}

