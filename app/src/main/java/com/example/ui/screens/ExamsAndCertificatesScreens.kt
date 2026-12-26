package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { DarulTopBar(title = "Certificates", subtitle = "Official Qur'an Achievements", onBack = onBack) },
        floatingActionButton = {
            if (activeUser?.hasPermission(DelegatedPermission.MANAGE_EXAMS) == true && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = EmeraldDeep, contentColor = PureWhite) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = "Issue Certificate")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (certificates.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.WorkspacePremium, "No Certificates Issued", "Approved Qur'an achievements and Khatmul Qur'an completions appear here as printable certificates.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(certificates, key = { it.id }) { cert ->
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.5.dp, GoldAccent)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_certificate_seal),
                                    contentDescription = "Certificate Seal",
                                    modifier = Modifier.size(56.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(cert.title, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                                    Text("${cert.studentName} (${cert.studentCode})", style = MaterialTheme.typography.titleSmall)
                                    Text("No: ${cert.certificateNumber} • ${cert.completionDate}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                }
                            }
                            Text(cert.achievement, style = MaterialTheme.typography.bodyMedium)
                            Text("Signed by: ${cert.signedBy}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Button(
                                onClick = {
                                    PrintHelper.printHtmlDocument(
                                        context,
                                        cert.certificateNumber,
                                        """
                                        <html><body style="font-family:Georgia,serif;padding:36px;border:8px double #c9a44c;text-align:center;background:#faf7f0">
                                        <h1 style="color:#123d2b">${config.schoolName}</h1>
                                        <p style="color:#8c6d23">${config.organizationName}</p>
                                        <h2 style="margin-top:24px">${cert.title}</h2>
                                        <p>This certifies that</p>
                                        <h1 style="color:#123d2b">${cert.studentName}</h1>
                                        <p><strong>Student ID:</strong> ${cert.studentCode} | <strong>Certificate No:</strong> ${cert.certificateNumber}</p>
                                        <p style="margin:20px auto;max-width:540px">${cert.achievement}</p>
                                        <p>Date: ${cert.completionDate} &nbsp;&nbsp;|&nbsp;&nbsp; Authorized Signature: ${cert.signedBy}</p>
                                        </body></html>
                                        """.trimIndent()
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Print Official Certificate")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var pickedStudent by remember { mutableStateOf(students.first()) }
        var title by remember { mutableStateOf("Certificate of Qur'an Merit") }
        var achievement by remember { mutableStateOf("Achieved excellence in Qur'anic recitation and memorization.") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Issue Official Certificate") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students) { s -> FilterChip(selected = pickedStudent.id == s.id, onClick = { pickedStudent = s }, label = { Text("${s.studentCode} ${s.fullName}") }) }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Certificate Title") })
                    OutlinedTextField(value = achievement, onValueChange = { achievement = it }, label = { Text("Achievement Description") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.issueCertificate(pickedStudent, title, achievement)
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Issue Certificate") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
