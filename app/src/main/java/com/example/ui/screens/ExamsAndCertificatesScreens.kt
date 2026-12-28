package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun ExaminationsScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Examinations", subtitle = "Schedules & Assessments", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_EXAMS) == true) {
                FloatingActionButton(onClick = { showCreate = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.Add, contentDescription = "Create Exam")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigate(AppRoutes.GRADING_SCALE) }, modifier = Modifier.weight(1f)) {
                        Text("Grading Scale", maxLines = 1)
                    }
                    Button(
                        onClick = { onNavigate(AppRoutes.EXAM_RESULTS) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) { Text("Results", maxLines = 1) }
                    OutlinedButton(onClick = { onNavigate(AppRoutes.REPORT_CARD) }, modifier = Modifier.weight(1f)) {
                        Text("Report Card", maxLines = 1)
                    }
                }
            }
            if (exams.isEmpty()) {
                item {
                    EmptyStatePanel(Icons.Default.Quiz, "No Examinations Created", "Administrators can create examinations, dates, classes, subjects, and assigned teachers.")
                }
            } else {
                items(exams, key = { it.id }) { ex ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ex.title, style = MaterialTheme.typography.titleMedium)
                                StatusPill("Max ${ex.maxScore}")
                            }
                            Text("${ex.subjectName} • ${ex.className}", color = EmeraldMedium)
                            Text("${ex.examDateLabel} • ${ex.academicSession} • Teacher: ${ex.assignedTeacher}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var examDate by remember { mutableStateOf(viewModel.todayDate()) }
        var pickedClass by remember(classes) { mutableStateOf(classes.firstOrNull()) }
        var pickedSubject by remember(subjects) { mutableStateOf(subjects.firstOrNull()) }
        var maxScore by remember { mutableStateOf("100") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Examination") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Name (e.g. First Term Qur'an Exam)") })
                    OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Date") })
                    OutlinedTextField(value = maxScore, onValueChange = { maxScore = it.filter(Char::isDigit) }, label = { Text("Max Score") })
                    if (classes.isNotEmpty()) {
                        Text("Class", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(classes) { c -> FilterChip(selected = pickedClass?.id == c.id, onClick = { pickedClass = c }, label = { Text(c.name) }) }
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        Text("Subject", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(subjects) { s -> FilterChip(selected = pickedSubject?.id == s.id, onClick = { pickedSubject = s }, label = { Text(s.name) }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createExam(
                                ExamEntity(
                                    title = title.trim(),
                                    academicSession = config.academicYear,
                                    examDateLabel = examDate.trim(),
                                    classId = pickedClass?.id ?: 0L,
                                    className = pickedClass?.name ?: "General",
                                    subjectId = pickedSubject?.id ?: 0L,
                                    subjectName = pickedSubject?.name ?: "Qur'an Studies",
                                    assignedTeacher = pickedSubject?.teacherName ?: "Assigned Teacher",
                                    maxScore = maxScore.toIntOrNull() ?: 100
                                )
                            )
                            showCreate = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun GradingScaleScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val scales by viewModel.gradeScales.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var editingScale by remember { mutableStateOf<GradeScaleEntity?>(null) }

    Scaffold(
        topBar = { DarulTopBar(title = "Grading System", subtitle = "Score Ranges & Remarks", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(scales, key = { it.id }) { sc ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatusPill("Grade ${sc.gradeLetter}", EmeraldDeep.copy(alpha = 0.1f), EmeraldDeep)
                            Column {
                                Text("${sc.minScore}% – ${sc.maxScore}%", style = MaterialTheme.typography.titleMedium)
                                Text(sc.remark, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                        }
                        if (activeUser?.hasPermission(DelegatedPermission.MANAGE_EXAMS) == true) {
                            TextButton(onClick = { editingScale = sc }) { Text("Edit") }
                        }
                    }
                }
            }
        }
    }

    editingScale?.let { sc ->
        var min by remember(sc.id) { mutableStateOf(sc.minScore.toString()) }
        var max by remember(sc.id) { mutableStateOf(sc.maxScore.toString()) }
        var remark by remember(sc.id) { mutableStateOf(sc.remark) }
        AlertDialog(
            onDismissRequest = { editingScale = null },
            title = { Text("Edit Grade ${sc.gradeLetter}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = min, onValueChange = { min = it.filter(Char::isDigit) }, label = { Text("Min Score") })
                    OutlinedTextField(value = max, onValueChange = { max = it.filter(Char::isDigit) }, label = { Text("Max Score") })
                    OutlinedTextField(value = remark, onValueChange = { remark = it }, label = { Text("Remark") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateGradeScale(sc.copy(minScore = min.toIntOrNull() ?: sc.minScore, maxScore = max.toIntOrNull() ?: sc.maxScore, remark = remark))
                        editingScale = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingScale = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ExamResultsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val results by viewModel.examResults.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showEnterDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Examination Results", subtitle = "Score Entry & Admin Approval", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_EXAMS) == true && exams.isNotEmpty() && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showEnterDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.EditNote, contentDescription = "Enter Score")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (results.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Grading, "No Examination Results Yet", "Create an examination and enroll students so teachers can enter scores for administrator approval.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.id }) { res ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${res.studentCode} • ${res.studentName}", style = MaterialTheme.typography.titleMedium)
                                StatusPill("${res.score}/${res.maxScore} (${res.gradeLetter})")
                            }
                            Text("${res.examTitle} — ${res.subjectName}", color = EmeraldMedium)
                            if (res.teacherComment.isNotBlank()) Text("Teacher: ${res.teacherComment}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    res.approvalStatus,
                                    if (res.approvalStatus == ApprovalStatus.APPROVED.name) EmeraldSoft else GoldLight,
                                    if (res.approvalStatus == ApprovalStatus.APPROVED.name) EmeraldDeep else GoldDark
                                )
                                if (res.approvalStatus != ApprovalStatus.APPROVED.name && activeUser?.hasPermission(DelegatedPermission.MANAGE_EXAMS) == true) {
                                    Button(
                                        onClick = { viewModel.approveExamResult(res, "Verified & Published") },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                    ) { Text("Approve") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEnterDialog) {
        var pickedExam by remember { mutableStateOf(exams.first()) }
        var pickedStudent by remember { mutableStateOf(students.first()) }
        var score by remember { mutableStateOf("85") }
        var comment by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEnterDialog = false },
            title = { Text("Enter Student Score") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Examination", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(exams) { e -> FilterChip(selected = pickedExam.id == e.id, onClick = { pickedExam = e }, label = { Text("${e.title} (${e.subjectName})") }) }
                    }
                    Text("Student", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s -> FilterChip(selected = pickedStudent.id == s.id, onClick = { pickedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") }) }
                    }
                    OutlinedTextField(value = score, onValueChange = { score = it.filter(Char::isDigit) }, label = { Text("Score (Max ${pickedExam.maxScore})") })
                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Teacher Comment") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitExamResult(pickedExam, pickedStudent, score.toIntOrNull() ?: 0, comment)
                        showEnterDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Submit Result") }
            },
            dismissButton = { TextButton(onClick = { showEnterDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ReportCardScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val results by viewModel.examResults.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()

    var pickedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }

    Scaffold(
        topBar = { DarulTopBar(title = "Student Report Card", subtitle = "Printable Academic Summary", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (students.isEmpty()) {
                EmptyStatePanel(Icons.Default.Description, "No Students Enrolled", "Enroll students and approve examination results to generate printable report cards.")
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(students, key = { it.id }) { s ->
                        FilterChip(selected = pickedStudent?.id == s.id, onClick = { pickedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") })
                    }
                }
                pickedStudent?.let { st ->
                    val stResults = results.filter { it.studentId == st.id && it.approvalStatus == ApprovalStatus.APPROVED.name }
                    val stAtt = attendance.filter { it.studentId == st.id }
                    val attPct = if (stAtt.isEmpty()) 0 else (stAtt.count { it.status == AttendanceStatus.PRESENT.name } * 100) / stAtt.size
                    val avgScore = if (stResults.isEmpty()) 0 else stResults.map { it.score }.average().toInt()

                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.5.dp, GoldAccent)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(config.schoolName, style = MaterialTheme.typography.headlineSmall, color = EmeraldDeep)
                            Text("Academic Report Card • ${config.academicYear}", color = GoldDark, style = MaterialTheme.typography.labelLarge)
                            HorizontalDivider(color = BorderWarm)
                            Text("Student: ${st.fullName} (${st.studentCode})")
                            Text("Level: ${st.learningLevelName} • Class: ${st.className}")
                            Text("Attendance Summary: $attPct% (${stAtt.size} recorded sessions) • Average: $avgScore%")
                            if (stResults.isEmpty()) {
                                Text("No approved examination results for this student yet.", color = InkMuted)
                            } else {
                                stResults.forEach { r ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${r.subjectName} (${r.examTitle})", modifier = Modifier.weight(1f))
                                        Text("${r.score}/${r.maxScore} (${r.gradeLetter})", fontWeight = FontWeight.Bold, color = EmeraldDeep)
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val rows = stResults.joinToString("") {
                                        "<tr><td>${it.subjectName}</td><td>${it.examTitle}</td><td>${it.score}/${it.maxScore}</td><td>${it.gradeLetter}</td><td>${it.teacherComment}</td></tr>"
                                    }
                                    PrintHelper.printHtmlDocument(
                                        context,
                                        "ReportCard_${st.studentCode}",
                                        """
                                        <html><body style="font-family:sans-serif;padding:24px;border:3px solid #123d2b">
                                        <h1 style="color:#123d2b">${config.schoolName}</h1>
                                        <p style="color:#8c6d23">${config.organizationName} — Official Report Card (${config.academicYear})</p>
                                        <p><strong>Name:</strong> ${st.fullName} | <strong>ID:</strong> ${st.studentCode} | <strong>Level:</strong> ${st.learningLevelName} | <strong>Attendance:</strong> $attPct%</p>
                                        <table border="1" cellpadding="6" cellspacing="0" width="100%">
                                        <tr><th>Subject</th><th>Exam</th><th>Score</th><th>Grade</th><th>Comment</th></tr>
                                        $rows
                                        </table></body></html>
                                        """.trimIndent()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Print Report Card")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CertificatesScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()

    val canCreateCertificate = activeUser?.let {
        it.isSingleOwnerAccount() ||
            it.role == UserRole.SUPER_ADMIN.name ||
            it.role == UserRole.DIRECTOR.name
    } == true

    var showStudio by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Create Certificate Studio",
                subtitle = "SUPER_ADMIN & DIRECTOR Only",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (canCreateCertificate && students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showStudio = true },
                    containerColor = EmeraldDeep,
                    contentColor = GoldLight,
                    modifier = Modifier.testTag("create_certificate_fab")
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = "Create Certificate")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (!canCreateCertificate) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    Icons.Default.Lock,
                    "Owner & Director Only",
                    "Only SUPER_ADMIN (@Darul Hikam 01) and DIRECTOR may create, edit, or export official certificates."
                )
            }
            return@Scaffold
        }

        if (certificates.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EmptyStatePanel(
                    Icons.Default.WorkspacePremium,
                    "No Certificates Created Yet",
                    "Tap Create Certificate to design official multi-column DH 01 certificates with watermark emblem and dual signature blocks."
                )
                if (students.isNotEmpty()) {
                    Button(
                        onClick = { showStudio = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_certificate_empty_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Official Certificate", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(certificates, key = { it.id }) { cert ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.5.dp, GoldAccent)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Subtle low-opacity background watermark emblem
                            Image(
                                painter = painterResource(id = R.drawable.img_certificate_seal),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(160.dp)
                                    .align(Alignment.Center)
                                    .alpha(0.08f)
                            )
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_certificate_seal),
                                        contentDescription = "Certificate Seal",
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            cert.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text("${cert.studentName} (${cert.studentCode})", style = MaterialTheme.typography.titleSmall)
                                        Text("No: ${cert.certificateNumber} • ${cert.completionDate}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                    }
                                }
                                Text(cert.achievement, style = MaterialTheme.typography.bodyMedium)
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Director", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                        Text(cert.signedBy, style = MaterialTheme.typography.labelMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Owner", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                        Text("@Darul Hikam 01", style = MaterialTheme.typography.labelMedium, color = GoldDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        printStyledCertificate(
                                            context = context,
                                            schoolName = config.schoolName,
                                            organizationName = config.organizationName,
                                            certificateNumber = cert.certificateNumber,
                                            title = cert.title,
                                            studentName = cert.studentName,
                                            studentCode = cert.studentCode,
                                            courseName = "Qur'an & Islamic Studies",
                                            grade = "Distinction (Mumtaz)",
                                            branchName = "DH 01 Main Branch",
                                            completionDate = cert.completionDate,
                                            hijriDate = "",
                                            achievement = cert.achievement,
                                            signedByLeft = cert.signedBy,
                                            signedByRight = "@Darul Hikam 01"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Print / Export Official Certificate")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStudio && students.isNotEmpty()) {
        var pickedStudent by remember { mutableStateOf(students.first()) }
        var title by remember { mutableStateOf("Certificate of Qur'an Merit") }
        var courseName by remember { mutableStateOf("Hifz & Tajweed Excellence") }
        var grade by remember { mutableStateOf("Distinction (Mumtaz)") }
        var hijriDate by remember { mutableStateOf("") }
        var signedByLeft by remember { mutableStateOf(activeUser?.fullName ?: "Director") }
        var signedByRight by remember { mutableStateOf("@Darul Hikam 01") }
        var achievement by remember {
            mutableStateOf("Has successfully demonstrated mastery and exemplary character in Qur'anic recitation and memorization.")
        }

        AlertDialog(
            onDismissRequest = { showStudio = false },
            containerColor = PureWhite,
            title = {
                Text(
                    "Create Certificate Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Select Student", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students, key = { it.id }) { s ->
                            FilterChip(
                                selected = pickedStudent.id == s.id,
                                onClick = { pickedStudent = s },
                                label = { Text("${s.studentCode} ${s.fullName}") }
                            )
                        }
                    }
                    // Multi-column form fields
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = grade,
                            onValueChange = { grade = it },
                            label = { Text("Grade") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = courseName,
                            onValueChange = { courseName = it },
                            label = { Text("Program / Course") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = hijriDate,
                            onValueChange = { hijriDate = it },
                            label = { Text("Hijri Date") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = achievement,
                        onValueChange = { achievement = it },
                        label = { Text("Achievement Citation") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = signedByLeft,
                            onValueChange = { signedByLeft = it },
                            label = { Text("Director Signature") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = signedByRight,
                            onValueChange = { signedByRight = it },
                            label = { Text("Owner Signature") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    // Live Ornamental Certificate Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CreamBackground, RoundedCornerShape(14.dp))
                            .border(3.dp, GoldAccent, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_certificate_seal),
                            contentDescription = null,
                            modifier = Modifier
                                .size(110.dp)
                                .align(Alignment.Center)
                                .alpha(0.09f)
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                config.schoolName.ifBlank { "DARUL HIKAM 01" },
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldDark,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                pickedStudent.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Text("ID: ${pickedStudent.studentCode}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(grade, style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                achievement,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(signedByLeft, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                Text(signedByRight, style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.issueCertificate(
                            student = pickedStudent,
                            title = title,
                            achievement = achievement,
                            courseName = courseName,
                            grade = grade,
                            hijriDate = hijriDate,
                            signedByLeft = signedByLeft,
                            signedByRight = signedByRight
                        )
                        showStudio = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                    modifier = Modifier.testTag("confirm_issue_certificate_btn")
                ) {
                    Text("Save & Issue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStudio = false }) { Text("Cancel") }
            }
        )
    }
}

private fun escapeHtml(raw: String): String = raw
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")

private fun printStyledCertificate(
    context: android.content.Context,
    schoolName: String,
    organizationName: String,
    certificateNumber: String,
    title: String,
    studentName: String,
    studentCode: String,
    courseName: String,
    grade: String,
    branchName: String,
    completionDate: String,
    hijriDate: String,
    achievement: String,
    signedByLeft: String,
    signedByRight: String
) {
    val html = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { margin:0; padding:24px; background:#faf7f0; font-family:Georgia, serif; color:#123d2b; }
            .frame { position:relative; border:10px double #c9a44c; outline:3px solid #123d2b; outline-offset:-18px; padding:38px 42px; background:#fff; text-align:center; overflow:hidden; }
            .watermark { position:absolute; inset:0; display:flex; align-items:center; justify-content:center; font-size:110px; font-weight:bold; color:rgba(18,61,43,0.06); pointer-events:none; transform:rotate(-18deg); }
            .header { position:relative; z-index:1; border-bottom:2px solid #c9a44c; padding-bottom:14px; margin-bottom:20px; }
            .school { font-size:28px; letter-spacing:2px; font-weight:bold; margin:0; color:#123d2b; }
            .org { font-size:13px; color:#8c6d23; margin:4px 0 0; }
            .title { position:relative; z-index:1; font-size:24px; color:#8c6d23; margin:14px 0 6px; text-transform:uppercase; }
            .recipient { position:relative; z-index:1; font-size:30px; font-weight:bold; color:#123d2b; margin:10px 0; border-bottom:1px solid #c9a44c; display:inline-block; padding:0 24px 6px; }
            .cols { position:relative; z-index:1; display:table; width:100%; margin:20px 0; border-collapse:separate; border-spacing:10px; }
            .col { display:table-cell; width:25%; background:#faf7f0; border:1px solid #d9c080; border-radius:8px; padding:10px; font-size:12px; }
            .col strong { display:block; color:#123d2b; font-size:14px; margin-top:4px; }
            .citation { position:relative; z-index:1; max-width:600px; margin:16px auto 26px; font-size:15px; line-height:1.6; font-style:italic; }
            .sigs { position:relative; z-index:1; display:table; width:100%; margin-top:34px; }
            .sig { display:table-cell; width:50%; padding:0 28px; text-align:center; }
            .sig-line { border-top:1.5px solid #123d2b; padding-top:8px; font-weight:bold; font-size:14px; }
            .sig-role { font-size:11px; color:#8c6d23; }
          </style>
        </head>
        <body>
          <div class="frame">
            <div class="watermark">DH 01</div>
            <div class="header">
              <p class="school">${escapeHtml(schoolName)}</p>
              <p class="org">${escapeHtml(organizationName)} • Official Certificate No: ${escapeHtml(certificateNumber)}</p>
            </div>
            <div class="title">${escapeHtml(title)}</div>
            <p style="position:relative;z-index:1;margin:4px 0;">This is proudly presented to</p>
            <div class="recipient">${escapeHtml(studentName)}</div>
            <div class="cols">
              <div class="col">Student ID<strong>${escapeHtml(studentCode)}</strong></div>
              <div class="col">Program<strong>${escapeHtml(courseName)}</strong></div>
              <div class="col">Honors / Grade<strong>${escapeHtml(grade)}</strong></div>
              <div class="col">Date<strong>${escapeHtml(completionDate)}${if (hijriDate.isNotBlank()) " (${escapeHtml(hijriDate)})" else ""}</strong></div>
            </div>
            <div class="citation">${escapeHtml(achievement)}</div>
            <div class="sigs">
              <div class="sig">
                <div class="sig-line">${escapeHtml(signedByLeft)}</div>
                <div class="sig-role">Director • ${escapeHtml(branchName)}</div>
              </div>
              <div class="sig">
                <div class="sig-line">${escapeHtml(signedByRight)}</div>
                <div class="sig-role">Founder / Owner (SUPER_ADMIN)</div>
              </div>
            </div>
          </div>
        </body>
        </html>
    """.trimIndent()
    PrintHelper.printHtmlDocument(context, certificateNumber, html)
}
