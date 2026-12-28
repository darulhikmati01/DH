package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun StudentDashboardScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val students by viewModel.students.collectAsStateWithLifecycle()
    val admissions by viewModel.admissions.collectAsStateWithLifecycle()
    val activeCount = students.count { it.status == StudentStatus.ACTIVE.name }
    val graduatedCount = students.count { it.status == StudentStatus.GRADUATED.name }
    val transferredCount = students.count { it.status == StudentStatus.TRANSFERRED.name }
    val pendingAdmissions = admissions.count { it.status == AdmissionStatus.PENDING.name }

    Scaffold(
        topBar = { DarulTopBar(title = "Student Management", subtitle = "DARUL HIKAM01 Registry", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Total Students", "${students.size}", Icons.Default.People, Modifier.weight(1f))
                    MetricCard("New Admissions", "$pendingAdmissions", Icons.Default.HourglassTop, Modifier.weight(1f), accentColor = GoldDark)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Active", "$activeCount", Icons.Default.CheckCircle, Modifier.weight(1f), accentColor = SuccessGreen)
                    MetricCard("Graduated", "$graduatedCount", Icons.Default.WorkspacePremium, Modifier.weight(1f), accentColor = GoldDark)
                    MetricCard("Transferred", "$transferredCount", Icons.Default.SwapHoriz, Modifier.weight(1f), accentColor = EmeraldMedium)
                }
            }
            item {
                SectionHeader("Student Operations")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleCard(
                        title = "Student Registration Profile",
                        subtitle = "Complete DH 01 form • Manual Owner ID & Password",
                        icon = Icons.Default.PersonAdd,
                        tag = "nav_student_reg",
                        onClick = { onNavigate(AppRoutes.STUDENT_REGISTRATION) }
                    )
                    QuickModuleCard(
                        title = "Admission Management",
                        subtitle = "$pendingAdmissions pending applications awaiting review",
                        icon = Icons.Default.AssignmentTurnedIn,
                        tag = "nav_admissions",
                        onClick = { onNavigate(AppRoutes.ADMISSIONS) }
                    )
                    QuickModuleCard(
                        title = "Student Search & Records",
                        subtitle = "Search by name, Student ID, class, level or branch",
                        icon = Icons.Default.Search,
                        tag = "nav_student_records",
                        onClick = { onNavigate(AppRoutes.STUDENT_RECORDS) }
                    )
                    QuickModuleCard(
                        title = "Student Promotion & Level Transfer",
                        subtitle = "Promote between Hikmah levels while keeping records",
                        icon = Icons.Default.TrendingUp,
                        tag = "nav_promotion",
                        onClick = { onNavigate(AppRoutes.STUDENT_PROMOTION) }
                    )
                    QuickModuleCard(
                        title = "Student Branch Transfer",
                        subtitle = "Transfer between branches without changing Student ID",
                        icon = Icons.Default.SyncAlt,
                        tag = "nav_transfer",
                        onClick = { onNavigate(AppRoutes.STUDENT_TRANSFER) }
                    )
                }
            }
        }
    }
}

@Composable
fun StudentRegistrationScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit,
    onStudentCreated: (Long) -> Unit
) {
    StudentFullRegistrationScreen(
        viewModel = viewModel,
        onBack = onBack,
        onStudentCreated = onStudentCreated
    )
}

@Composable
fun StudentRecordsScreen(
    viewModel: SchoolViewModel,
    onOpenProfile: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedLevelFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val canManageAnyStudent = activeUser?.let {
        it.isSingleOwnerAccount() ||
            it.role == UserRole.SUPER_ADMIN.name ||
            it.role == UserRole.DIRECTOR.name
    } == true
    var actionStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var actionType by remember { mutableStateOf("") } // "PROMOTE" | "TRANSFER" | "REMOVE"

    val staffCanViewRecords = role in setOf(
        UserRole.SUPER_ADMIN,
        UserRole.DIRECTOR,
        UserRole.ADMIN,
        UserRole.ACADEMIC_MANAGER,
        UserRole.ACCOUNTANT,
        UserRole.REGISTRAR,
        UserRole.TEACHER
    )

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Student Search & Records",
                subtitle = "Permanent DH-ID Directory",
                onBack = onBack,
                actions = {
                    if (staffCanViewRecords && students.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val csv = viewModel.exportStudentsCsv()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "DARUL_HIKAM01_Students.csv")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export Students CSV"))
                            },
                            modifier = Modifier.testTag("export_students_csv_btn")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export Students CSV")
                        }
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        if (!staffCanViewRecords) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Lock,
                    title = "Authorized Staff Access Only",
                    message = "Private student records are protected. Parents and students should use their dedicated Portals."
                )
            }
            return@Scaffold
        }

        val filtered = students.filter { s ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                s.fullName.lowercase().contains(q) ||
                s.studentCode.lowercase().contains(q) ||
                s.registrationNumber.lowercase().contains(q) ||
                s.admissionYear.toString().contains(q) ||
                s.className.lowercase().contains(q) ||
                s.branchName.lowercase().contains(q)
            val matchesLevel = selectedLevelFilter == "ALL" || s.learningLevelName == selectedLevelFilter
            val matchesStatus = selectedStatusFilter == "ALL" || s.status == selectedStatusFilter
            matchesQuery && matchesLevel && matchesStatus
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search name, DH-000001, year, class, branch") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth().testTag("student_search_input"),
                    singleLine = true
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedLevelFilter == "ALL",
                            onClick = { selectedLevelFilter = "ALL" },
                            label = { Text("All Levels") }
                        )
                    }
                    items(levels) { lvl ->
                        FilterChip(
                            selected = selectedLevelFilter == lvl.name,
                            onClick = { selectedLevelFilter = lvl.name },
                            label = { Text(lvl.name) }
                        )
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatusFilter == "ALL",
                            onClick = { selectedStatusFilter = "ALL" },
                            label = { Text("All Statuses") }
                        )
                    }
                    items(StudentStatus.entries) { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st.name,
                            onClick = { selectedStatusFilter = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.PeopleOutline,
                        title = "No Student Records Found",
                        message = "No enrolled students match your current filter. Approve admissions or register students to populate records."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { s ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenProfile(s.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PersonPhotoAvatar(s.photoUri, s.fullName)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(s.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text("${s.studentCode} • ${s.learningLevelName}", style = MaterialTheme.typography.labelLarge, color = EmeraldMedium)
                                    Text("${s.className} • ${s.branchName}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                }
                                StatusPill(
                                    text = enumValues<StudentStatus>().firstOrNull { it.name == s.status }?.label ?: s.status,
                                    backgroundColor = if (s.status == StudentStatus.ACTIVE.name) EmeraldSoft else GoldLight,
                                    contentColor = if (s.status == StudentStatus.ACTIVE.name) EmeraldDeep else GoldDark
                                )
                            }
                            if (canManageAnyStudent) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { actionStudent = s; actionType = "PROMOTE" },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("promote_student_btn_${s.studentCode}"),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text("Promote", style = MaterialTheme.typography.labelMedium, color = EmeraldDeep)
                                    }
                                    OutlinedButton(
                                        onClick = { actionStudent = s; actionType = "TRANSFER" },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("transfer_student_btn_${s.studentCode}"),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text("Transfer", style = MaterialTheme.typography.labelMedium, color = GoldDark)
                                    }
                                    OutlinedButton(
                                        onClick = { actionStudent = s; actionType = "REMOVE" },
                                        border = BorderStroke(1.dp, DangerRed),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("remove_student_btn_${s.studentCode}"),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text("Remove", style = MaterialTheme.typography.labelMedium, color = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = actionStudent
    if (target != null && actionType == "REMOVE") {
        AlertDialog(
            onDismissRequest = { actionStudent = null; actionType = "" },
            title = { Text("Remove Student") },
            text = { Text("Remove ${target.fullName} (${target.studentCode}) permanently? This cross-creator action is recorded in the audit log.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.ownerDeleteStudent(target)
                        actionStudent = null
                        actionType = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { actionStudent = null; actionType = "" }) { Text("Cancel") }
            }
        )
    } else if (target != null && actionType == "PROMOTE") {
        var pickedLvl by remember(target.id) { mutableStateOf(levels.firstOrNull()) }
        var notes by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { actionStudent = null; actionType = "" },
            title = { Text("Promote ${target.studentCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(levels, key = { it.id }) { l ->
                            FilterChip(selected = pickedLvl?.id == l.id, onClick = { pickedLvl = l }, label = { Text(l.name) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Reason / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val l = pickedLvl
                        if (l != null) viewModel.promoteStudent(target, l, notes)
                        actionStudent = null
                        actionType = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Confirm Promote") }
            },
            dismissButton = {
                TextButton(onClick = { actionStudent = null; actionType = "" }) { Text("Cancel") }
            }
        )
    } else if (target != null && actionType == "TRANSFER") {
        var pickedBranch by remember(target.id) { mutableStateOf(branches.firstOrNull()) }
        var notes by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { actionStudent = null; actionType = "" },
            title = { Text("Transfer ${target.studentCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(branches, key = { it.id }) { b ->
                            FilterChip(selected = pickedBranch?.id == b.id, onClick = { pickedBranch = b }, label = { Text(b.name) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Reason / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val b = pickedBranch
                        if (b != null) viewModel.transferStudent(target, b, notes)
                        actionStudent = null
                        actionType = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                ) { Text("Confirm Transfer") }
            },
            dismissButton = {
                TextButton(onClick = { actionStudent = null; actionType = "" }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun StudentProfileScreen(
    studentId: Long,
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val reading by viewModel.readingLogs.collectAsStateWithLifecycle()
    val hifz by viewModel.hifzRecords.collectAsStateWithLifecycle()
    val movements by viewModel.studentMovements.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()

    val student = students.firstOrNull { it.id == studentId }
    val language = LocalAppLanguage.current
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }
    val isSingleOwner = activeUser?.isSingleOwnerAccount() == true
    val canManageStudents = activeUser?.hasPermission(DelegatedPermission.MANAGE_STUDENTS) == true
    var showEditDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showReactivateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = student?.studentCode ?: "Student Profile",
                subtitle = student?.fullName ?: "DARUL HIKAM01",
                onBack = onBack,
                actions = {
                    if (student != null && isSingleOwner) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("owner_edit_student_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Student")
                        }
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        if (student == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.PersonOff, "Student Not Found", "This student record may have been removed.")
            }
            return@Scaffold
        }

        val studentAtt = attendance.filter { it.studentId == student.id }
        val presentCount = studentAtt.count { it.status == AttendanceStatus.PRESENT.name }
        val attRate = if (studentAtt.isEmpty()) 0 else (presentCount * 100) / studentAtt.size
        val studentPayments = payments.filter { it.studentId == student.id }
        val totalPaid = studentPayments.sumOf { it.amountNgn }
        val studentReadings = reading.filter { it.studentId == student.id }
        val studentHifz = hifz.filter { it.studentId == student.id }
        val studentMoves = movements.filter { it.studentId == student.id }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    border = BorderStroke(1.5.dp, GoldAccent)
                ) {
                    Row(
                        Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PersonPhotoAvatar(student.photoUri, student.fullName, size = 68.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(student.studentCode, GoldAccent, InkPrimary)
                                StatusPill(
                                    text = enumValues<StudentStatus>().firstOrNull { it.name == student.status }?.label ?: student.status,
                                    backgroundColor = if (student.status == StudentStatus.ACTIVE.name) EmeraldSoft else GoldLight,
                                    contentColor = if (student.status == StudentStatus.ACTIVE.name) EmeraldDeep else DangerRed
                                )
                            }
                            Text(student.fullName, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                            Text("${student.learningLevelName} • ${student.className}", color = GoldLight, style = MaterialTheme.typography.bodyMedium)
                            if (student.registrationNumber.isNotBlank()) {
                                Text("Reg No: ${student.registrationNumber}", color = GoldLight, style = MaterialTheme.typography.labelMedium)
                            }
                            Text("Branch: ${student.branchName} • Admitted ${student.admissionYear}", color = PureWhite.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Attendance", "$attRate%", Icons.Default.FactCheck, Modifier.weight(1f))
                    MetricCard("Paid Total", formatNaira(totalPaid), Icons.Default.ReceiptLong, Modifier.weight(1f))
                    MetricCard("Arrears", formatNaira(student.arrearsBalanceNgn), Icons.Default.Warning, Modifier.weight(1f), accentColor = if (student.arrearsBalanceNgn > 0) DangerRed else SuccessGreen)
                }
            }

            item {
                StudentFullProfileDetailCards(
                    student = student,
                    language = language,
                    onOpenRules = { showRulesDialog = true }
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Qur'an Learning Progress", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        Text("Reading Sessions Logged: ${studentReadings.size}", style = MaterialTheme.typography.bodyMedium)
                        Text("Hifz Memorization Entries: ${studentHifz.size}", style = MaterialTheme.typography.bodyMedium)
                        studentReadings.firstOrNull()?.let { latest ->
                            Text("Latest Reading: ${latest.surahName} (${latest.ayahRange}), Juz ${latest.juzNumber} — ${latest.quality}", style = MaterialTheme.typography.bodyMedium, color = EmeraldMedium)
                        }
                    }
                }
            }

            if (canManageStudents && (student.status == StudentStatus.ACTIVE.name || student.status == StudentStatus.WITHDRAWN.name)) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, if (student.status == StudentStatus.WITHDRAWN.name) GoldAccent else BorderWarm)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Student Lifecycle & Permanent ID Protection", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                            Text(
                                "Permanent ID ${student.studentCode} is never edited or reused. Withdrawn students retain their full academic & financial history and any unpaid arrears upon reactivation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            if (student.status == StudentStatus.ACTIVE.name) {
                                OutlinedButton(
                                    onClick = { showWithdrawDialog = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("withdraw_student_btn"),
                                    border = BorderStroke(1.dp, DangerRed)
                                ) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Withdraw Student (Keep Permanent ID)", color = DangerRed)
                                }
                            } else if (student.status == StudentStatus.WITHDRAWN.name) {
                                Button(
                                    onClick = { showReactivateDialog = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reactivate_student_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Reactivate Student (${student.studentCode})")
                                }
                            }
                        }
                    }
                }
            }

            if (studentMoves.isNotEmpty()) {
                item { SectionHeader("Promotion & Transfer History") }
                items(studentMoves, key = { it.id }) { m ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${m.fromValue} → ${m.toValue}", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                            Text("${m.effectiveDate} • ${m.notes}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog && student != null) {
        var withdrawReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("Withdraw ${student.fullName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Permanent ID ${student.studentCode} will remain permanently locked (never reassigned). Attendance, Qur'an progress, payments, and arrears (${formatNaira(student.arrearsBalanceNgn)}) will stay preserved.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = withdrawReason,
                        onValueChange = { withdrawReason = it },
                        label = { Text("Reason for Withdrawal *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.withdrawStudent(student, withdrawReason.trim().ifBlank { "Parent / Guardian withdrawal request" })
                        showWithdrawDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Confirm Withdrawal") }
            },
            dismissButton = { TextButton(onClick = { showWithdrawDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReactivateDialog && student != null) {
        var reactivateReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReactivateDialog = false },
            title = { Text("Reactivate ${student.studentCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${student.fullName} will return to Active status using the original permanent ID ${student.studentCode}. Outstanding arrears (${formatNaira(student.arrearsBalanceNgn)}) remain intact.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reactivateReason,
                        onValueChange = { reactivateReason = it },
                        label = { Text("Reactivation Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reactivateStudent(student, reactivateReason.trim().ifBlank { "Returning student reactivated" })
                        showReactivateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Confirm Reactivation") }
            },
            dismissButton = { TextButton(onClick = { showReactivateDialog = false }) { Text("Cancel") } }
        )
    }

    if (showEditDialog && student != null && isSingleOwner) {
        OwnerEditStudentDialog(
            student = student,
            classes = classes,
            levels = levels,
            language = language,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                viewModel.updateStudent(updated)
                showEditDialog = false
            }
        )
    }

    if (showRulesDialog) {
        StudentRulesAndRegulationsDialog(
            language = language,
            onDismiss = { showRulesDialog = false }
        )
    }
}

@Composable
fun AdmissionsManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val admissions by viewModel.admissions.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var reviewingApp by remember { mutableStateOf<AdmissionApplicationEntity?>(null) }

    Scaffold(
        topBar = { DarulTopBar(title = "Admission Management", subtitle = "Approve & Assign DH-IDs", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (activeUser?.hasPermission(DelegatedPermission.MANAGE_STUDENTS) != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.AdminPanelSettings, "Owner Permission Required", "Only the Owner or a delegated staff member can approve or reject student applications.")
            }
            return@Scaffold
        }

        if (admissions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    Icons.Default.Assignment,
                    "No Admission Applications",
                    "Online student registration applications submitted by parents or prospective students will appear here for review."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(admissions, key = { it.id }) { app ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(app.fullName, style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = app.status,
                                    backgroundColor = when (app.status) {
                                        AdmissionStatus.APPROVED.name -> EmeraldSoft
                                        AdmissionStatus.REJECTED.name -> DangerRed.copy(alpha = 0.12f)
                                        else -> GoldLight
                                    },
                                    contentColor = when (app.status) {
                                        AdmissionStatus.APPROVED.name -> EmeraldDeep
                                        AdmissionStatus.REJECTED.name -> DangerRed
                                        else -> GoldDark
                                    }
                                )
                            }
                            Text("Requested Level: ${app.requestedLevelName}", style = MaterialTheme.typography.bodyMedium, color = EmeraldMedium)
                            Text("Parent: ${app.parentName} (${app.parentPhone})", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            if (app.assignedStudentCode.isNotBlank()) {
                                Text("Assigned Permanent ID: ${app.assignedStudentCode}", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                            }
                            if (app.status == AdmissionStatus.PENDING.name) {
                                Button(
                                    onClick = { reviewingApp = app },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) {
                                    Text("Review Application")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingApp?.let { app ->
        var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
        var selectedBranch by remember { mutableStateOf(branches.firstOrNull { it.id == app.branchId } ?: branches.firstOrNull()) }
        var rejectReason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { reviewingApp = null },
            title = { Text("Review: ${app.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Requested Level: ${app.requestedLevelName}")
                    if (classes.isNotEmpty()) {
                        Text("Assign Class", style = MaterialTheme.typography.labelLarge)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { c ->
                                FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Rejection Reason (if rejecting)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedBranch?.let { b -> viewModel.approveAdmission(app, selectedClass, b) }
                        reviewingApp = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Approve & Generate ID") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.rejectAdmission(app, rejectReason)
                    reviewingApp = null
                }) { Text("Reject", color = DangerRed) }
            }
        )
    }
}

@Composable
fun StudentPromotionScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()
    val movements by viewModel.studentMovements.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var selectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var targetLevel by remember { mutableStateOf<QuranLevelEntity?>(null) }
    var notes by remember { mutableStateOf("") }

    Scaffold(
        topBar = { DarulTopBar(title = "Student Promotion", subtitle = "Level Transfer Preserving DH-ID", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        val isPrivileged = activeUser?.let {
            it.isSingleOwnerAccount() ||
                it.role == UserRole.SUPER_ADMIN.name ||
                it.role == UserRole.DIRECTOR.name
        } == true
        if (!isPrivileged && activeUser?.hasPermission(DelegatedPermission.MANAGE_STUDENTS) != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Owner or Director Required", "Only SUPER_ADMIN and DIRECTOR can promote students across creators.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Promote Student to Next Hikmah Level", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        if (students.isEmpty()) {
                            Text("No enrolled students available yet.", color = InkMuted)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(
                                        selected = selectedStudent?.id == s.id,
                                        onClick = { selectedStudent = s },
                                        label = { Text("${s.studentCode} (${s.fullName})") }
                                    )
                                }
                            }
                            Text("Target Learning Level", style = MaterialTheme.typography.labelLarge)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                levels.forEach { l ->
                                    FilterChip(
                                        selected = targetLevel?.id == l.id,
                                        onClick = { targetLevel = l },
                                        label = { Text("${l.orderIndex}. ${l.name}") }
                                    )
                                }
                            }
                            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Promotion Notes") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    val s = selectedStudent
                                    val l = targetLevel
                                    if (s == null || l == null) {
                                        viewModel.emitMessage("Select a student and target level.")
                                    } else {
                                        viewModel.promoteStudent(s, l, notes)
                                        notes = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) { Text("Confirm Level Promotion") }
                        }
                    }
                }
            }

            val promos = movements.filter { it.movementType == MovementType.LEVEL_PROMOTION.name }
            if (promos.isNotEmpty()) {
                item { SectionHeader("Promotion Records") }
                items(promos, key = { it.id }) { m ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${m.studentCode} — ${m.studentName}", style = MaterialTheme.typography.titleSmall)
                            Text("${m.fromValue} → ${m.toValue} (${m.effectiveDate})", color = EmeraldMedium, fontWeight = FontWeight.SemiBold)
                            Text("Authorized by ${m.authorizedBy}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentTransferScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val movements by viewModel.studentMovements.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var selectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var targetBranch by remember { mutableStateOf<BranchEntity?>(null) }
    var notes by remember { mutableStateOf("") }

    Scaffold(
        topBar = { DarulTopBar(title = "Branch Transfer", subtitle = "Preserves Permanent DH-000001 ID", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        val isPrivileged = activeUser?.let {
            it.isSingleOwnerAccount() ||
                it.role == UserRole.SUPER_ADMIN.name ||
                it.role == UserRole.DIRECTOR.name
        } == true
        if (!isPrivileged && activeUser?.hasPermission(DelegatedPermission.MANAGE_STUDENTS) != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Owner or Director Required", "Only SUPER_ADMIN and DIRECTOR can transfer students across creators.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Transfer Student Between Branches", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        Text(
                            "Permanent Student IDs (DH-000001), attendance, payment history, exams, and Qur'an records remain intact.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        if (students.isEmpty()) {
                            Text("No students enrolled yet.", color = InkMuted)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(
                                        selected = selectedStudent?.id == s.id,
                                        onClick = { selectedStudent = s },
                                        label = { Text("${s.studentCode} (${s.fullName})") }
                                    )
                                }
                            }
                            Text("Destination Branch", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(branches, key = { it.id }) { b ->
                                    FilterChip(
                                        selected = targetBranch?.id == b.id,
                                        onClick = { targetBranch = b },
                                        label = { Text(b.name) }
                                    )
                                }
                            }
                            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Transfer Reason / Notes") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    val s = selectedStudent
                                    val b = targetBranch
                                    if (s == null || b == null) {
                                        viewModel.emitMessage("Select a student and destination branch.")
                                    } else {
                                        viewModel.transferStudent(s, b, notes)
                                        notes = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) { Text("Transfer Student") }
                        }
                    }
                }
            }

            val transfers = movements.filter { it.movementType == MovementType.BRANCH_TRANSFER.name }
            if (transfers.isNotEmpty()) {
                item { SectionHeader("Transfer Log") }
                items(transfers, key = { it.id }) { m ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${m.studentCode} — ${m.studentName}", style = MaterialTheme.typography.titleSmall)
                            Text("${m.fromValue} → ${m.toValue} (${m.effectiveDate})", color = EmeraldMedium)
                            Text(m.notes, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}
