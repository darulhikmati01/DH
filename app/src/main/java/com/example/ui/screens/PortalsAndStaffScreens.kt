package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PersistentMediaHelper
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun ParentPortalScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val reading by viewModel.readingLogs.collectAsStateWithLifecycle()
    val results by viewModel.examResults.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { DarulTopBar(title = "Parent & Guardian Portal", subtitle = "Verified Child Access", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        val user = activeUser
        if (user == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.FamilyRestroom,
                    title = "Sign In Required",
                    message = "Parents and guardians must sign in to view only children officially linked to their verified account.",
                    actionLabel = "Sign In",
                    onAction = { onNavigate(AppRoutes.AUTH) }
                )
            }
            return@Scaffold
        }

        val linkedCodes = user.linkedStudentCodesCsv.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }
        val linkedChildren = students.filter { s ->
            s.studentCode.uppercase() in linkedCodes ||
                (s.parentEmail.isNotBlank() && s.parentEmail.equals(user.email, ignoreCase = true))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (linkedChildren.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.LinkOff,
                        title = "No Linked Children Found",
                        message = "Ask an administrator to link your child's permanent ID (e.g. DH-000001) to your account (${user.email}) in User Permissions.",
                        actionLabel = "Message Administration",
                        onAction = { onNavigate(AppRoutes.MESSAGING) }
                    )
                }
            } else {
                items(linkedChildren, key = { it.id }) { child ->
                    val childAtt = attendance.filter { it.studentId == child.id }
                    val presentCount = childAtt.count { it.status == AttendanceStatus.PRESENT.name }
                    val childPaid = payments.filter { it.studentId == child.id }.sumOf { it.amountNgn }
                    val childReadings = reading.filter { it.studentId == child.id }
                    val childResults = results.filter { it.studentId == child.id && it.approvalStatus == ApprovalStatus.APPROVED.name }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PersonPhotoAvatar(child.photoUri, child.fullName)
                                Column(Modifier.weight(1f)) {
                                    Text(child.fullName, style = MaterialTheme.typography.titleLarge)
                                    Text("${child.studentCode} • ${child.learningLevelName}", color = EmeraldMedium, style = MaterialTheme.typography.labelLarge)
                                    Text("${child.className} • ${child.branchName}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill("Attendance: $presentCount/${childAtt.size}")
                                StatusPill("Paid: ${formatNaira(childPaid)}", GoldLight, GoldDark)
                                StatusPill(
                                    "Arrears: ${formatNaira(child.arrearsBalanceNgn)}",
                                    if (child.arrearsBalanceNgn > 0) DangerRed.copy(alpha = 0.12f) else EmeraldSoft,
                                    if (child.arrearsBalanceNgn > 0) DangerRed else EmeraldDeep
                                )
                            }
                            childReadings.firstOrNull()?.let { r ->
                                Text("Latest Qur'an Reading: ${r.surahName} (${r.ayahRange}) — ${r.quality}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (childResults.isNotEmpty()) {
                                Text("Latest Exam: ${childResults.first().subjectName} (${childResults.first().score}/${childResults.first().maxScore}, Grade ${childResults.first().gradeLetter})", style = MaterialTheme.typography.bodyMedium, color = EmeraldDeep)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onNavigate(AppRoutes.studentProfile(child.id)) }, modifier = Modifier.weight(1f)) {
                                    Text("Full Profile")
                                }
                                Button(
                                    onClick = { onNavigate(AppRoutes.PAYMENT_RECEIPTS) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) {
                                    Text("Receipts")
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeader("School Fees & Payment Notice") }
            item {
                OfficialFeeScheduleCard(config = config)
            }
            item {
                SchoolFeesPaymentNoticeCard(
                    config = config,
                    onMessage = { viewModel.emitMessage(it) }
                )
            }

            if (announcements.isNotEmpty()) {
                item { SectionHeader("School Announcements") }
                items(announcements.take(3), key = { it.id }) { ann ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                            Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentPortalScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val hifz by viewModel.hifzRecords.collectAsStateWithLifecycle()
    val murajaah by viewModel.murajaahLogs.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val results by viewModel.examResults.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { DarulTopBar(title = "Student Portal", subtitle = "Personal Learning Dashboard", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        val user = activeUser
        if (user == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.AccountCircle,
                    title = "Sign In Required",
                    message = "Sign in with your student account to access your profile, Qur'an progress, attendance, and exam results.",
                    actionLabel = "Sign In",
                    onAction = { onNavigate(AppRoutes.AUTH) }
                )
            }
            return@Scaffold
        }

        val linkedCodes = user.linkedStudentCodesCsv.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }
        val student = students.firstOrNull { it.studentCode.uppercase() in linkedCodes }

        if (student == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Badge,
                    title = "Register as a Student",
                    message = "Your account (${user.email}) is signed in! Complete your student registration to receive a permanent DH-ID and enter your Class (Aji).",
                    actionLabel = "Complete Student Registration",
                    onAction = { onNavigate(AppRoutes.STUDENT_REGISTRATION) }
                )
            }
            return@Scaffold
        }

        val myAtt = attendance.filter { it.studentId == student.id }
        val myHifz = hifz.filter { it.studentId == student.id }
        val myMurajaah = murajaah.filter { it.studentId == student.id }
        val myResults = results.filter { it.studentId == student.id && it.approvalStatus == ApprovalStatus.APPROVED.name }
        val myCerts = certificates.filter { it.studentId == student.id }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IslamicHeroHeader(
                    title = student.fullName,
                    subtitle = "${student.studentCode} • ${student.learningLevelName} • ${student.className}",
                    badgeText = "STUDENT PORTAL"
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Attendance", "${myAtt.count { it.status == AttendanceStatus.PRESENT.name }}/${myAtt.size}", Icons.Default.FactCheck, Modifier.weight(1f))
                    MetricCard("Hifz Entries", "${myHifz.size}", Icons.Default.AutoStories, Modifier.weight(1f))
                    MetricCard("Certificates", "${myCerts.size}", Icons.Default.WorkspacePremium, Modifier.weight(1f), accentColor = GoldDark)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onNavigate(AppRoutes.CLASSROOMS) }, modifier = Modifier.weight(1f)) {
                        Text("My Class (Aji)")
                    }
                    Button(
                        onClick = { onNavigate(AppRoutes.COMMUNITY) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) { Text("Community & Reels") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onNavigate(AppRoutes.TIMETABLE) }, modifier = Modifier.weight(1f)) {
                        Text("School Timetable")
                    }
                    Button(
                        onClick = { onNavigate(AppRoutes.REPORT_CARD) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                    ) { Text("Report Card") }
                }
            }
            if (myMurajaah.isNotEmpty()) {
                item { SectionHeader("Recent Muraja'ah Revisions") }
                items(myMurajaah.take(4), key = { it.id }) { m ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${m.assignedPortion} — ${m.performance}", style = MaterialTheme.typography.titleSmall)
                            Text("Completed: ${m.completedPortion} • Mistakes: ${m.mistakesCount}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                }
            }
            if (myResults.isNotEmpty()) {
                item { SectionHeader("Approved Exam Results") }
                items(myResults, key = { it.id }) { r ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(r.subjectName, style = MaterialTheme.typography.titleSmall)
                                Text(r.examTitle, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                            StatusPill("${r.score}/${r.maxScore} (${r.gradeLetter})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val canManageStaff = activeUser?.hasPermission(DelegatedPermission.MANAGE_STAFF) == true
    val language = LocalAppLanguage.current
    val context = LocalContext.current

    var showDialog by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherEntity?>(null) }
    var pendingSaveTeacher by remember { mutableStateOf<TeacherEntity?>(null) }
    var deletingTeacher by remember { mutableStateOf<TeacherEntity?>(null) }

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var qualifications by remember { mutableStateOf("") }
    var assignedClassesSummary by remember { mutableStateOf("") }
    var employmentStatus by remember { mutableStateOf(EmploymentStatus.ACTIVE.name) }
    var photoUri by remember { mutableStateOf("") }

    fun openAddDialog() {
        editingTeacher = null
        fullName = ""; phone = ""; email = ""; qualifications = ""
        assignedClassesSummary = ""; employmentStatus = EmploymentStatus.ACTIVE.name; photoUri = ""
        showDialog = true
    }

    fun openEditDialog(t: TeacherEntity) {
        editingTeacher = t
        fullName = t.fullName
        phone = t.phone
        email = t.email
        qualifications = t.qualifications
        assignedClassesSummary = t.assignedClassesSummary
        employmentStatus = t.employmentStatus
        photoUri = t.photoUri
        showDialog = true
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val copied = PersistentMediaHelper.copyIntoPersistentStorage(context, uri, isAssistantLibrary = false)
            photoUri = copied?.fileUri ?: uri.toString()
        }
    }

    Scaffold(
        topBar = { DarulTopBar(title = "Teacher Management", subtitle = "Asatidhah Directory", onBack = onBack) },
        floatingActionButton = {
            if (canManageStaff) {
                FloatingActionButton(
                    onClick = { openAddDialog() },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("add_teacher_fab")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Teacher")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (teachers.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Badge,
                    title = "No Teachers Registered",
                    message = "Administrators can register teachers with qualifications, contact info, photos, and assigned classes."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(teachers, key = { it.id }) { t ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PersonPhotoAvatar(t.photoUri, t.fullName)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(t.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(6.dp))
                                        StatusPill(t.employmentStatus)
                                    }
                                    Text(t.qualifications, style = MaterialTheme.typography.bodyMedium, color = EmeraldMedium)
                                    Text("${t.phone} • ${t.email}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                    if (t.assignedClassesSummary.isNotBlank()) {
                                        Text("Classes: ${t.assignedClassesSummary}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                }
                            }
                            if (canManageStaff || isOwner) {
                                HorizontalDivider(color = BorderWarm)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { openEditDialog(t) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("edit_teacher_${t.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Teacher", modifier = Modifier.size(18.dp), tint = EmeraldDeep)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Gyara"
                                                AppLanguage.ARABIC -> "تعديل"
                                                AppLanguage.ENGLISH -> "Edit"
                                            },
                                            color = EmeraldDeep
                                        )
                                    }
                                    if (isOwner) {
                                        TextButton(
                                            onClick = { deletingTeacher = t },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("delete_teacher_${t.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Teacher", modifier = Modifier.size(18.dp), tint = DangerRed)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                when (language) {
                                                    AppLanguage.HAUSA -> "Goge"
                                                    AppLanguage.ARABIC -> "حذف"
                                                    AppLanguage.ENGLISH -> "Delete"
                                                },
                                                color = DangerRed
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
    }

    if (showDialog) {
        val current = editingTeacher
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    if (current == null) "Register Teacher" else when (language) {
                        AppLanguage.HAUSA -> "Gyara Bayanan Malami"
                        AppLanguage.ARABIC -> "تعديل بيانات المعلم"
                        AppLanguage.ENGLISH -> "Edit Teacher"
                    }
                )
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qualifications, onValueChange = { qualifications = it }, label = { Text("Qualifications (e.g. Hafiz, Ijazah)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = assignedClassesSummary, onValueChange = { assignedClassesSummary = it }, label = { Text("Assigned Classes") }, modifier = Modifier.fillMaxWidth())
                    Text("Employment Status", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmploymentStatus.entries.forEach { st ->
                            FilterChip(
                                selected = employmentStatus == st.name,
                                onClick = { employmentStatus = st.name },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (photoUri.isBlank()) "Pick Photo" else "Replace Photo ✓")
                        }
                        if (photoUri.isNotBlank()) {
                            TextButton(onClick = { photoUri = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Remove", color = DangerRed)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.isNotBlank()) {
                            val updated = if (current == null) {
                                TeacherEntity(
                                    fullName = fullName.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    photoUri = photoUri,
                                    qualifications = qualifications.trim(),
                                    assignedClassesSummary = assignedClassesSummary.trim(),
                                    employmentStatus = employmentStatus,
                                    branchId = branches.firstOrNull()?.id ?: 1L,
                                    joinedDate = viewModel.todayDate()
                                )
                            } else {
                                current.copy(
                                    fullName = fullName.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    photoUri = photoUri,
                                    qualifications = qualifications.trim(),
                                    assignedClassesSummary = assignedClassesSummary.trim(),
                                    employmentStatus = employmentStatus
                                )
                            }
                            if (confirmBeforeActions) {
                                pendingSaveTeacher = updated
                            } else {
                                viewModel.saveTeacher(updated)
                                showDialog = false
                                editingTeacher = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_teacher_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text(if (current == null) "Save Teacher" else "Save Changes") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
        )
    }

    pendingSaveTeacher?.let { target ->
        ConfirmActionDialog(
            title = if (editingTeacher == null) {
                when (language) {
                    AppLanguage.HAUSA -> "Ajiye Sabon Malami?"
                    AppLanguage.ARABIC -> "حفظ المعلم الجديد؟"
                    AppLanguage.ENGLISH -> "Save New Teacher?"
                }
            } else {
                when (language) {
                    AppLanguage.HAUSA -> "Ajiye Gyaran Malami?"
                    AppLanguage.ARABIC -> "حفظ تعديل المعلم؟"
                    AppLanguage.ENGLISH -> "Save Teacher Changes?"
                }
            },
            message = "Save teacher record for ${target.fullName}?",
            confirmTag = "confirm_save_teacher_btn",
            onConfirm = {
                viewModel.saveTeacher(target)
                pendingSaveTeacher = null
                showDialog = false
                editingTeacher = null
            },
            onDismiss = { pendingSaveTeacher = null }
        )
    }

    deletingTeacher?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTeacher = null },
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Goge Malami?"
                        AppLanguage.ARABIC -> "حذف المعلم؟"
                        AppLanguage.ENGLISH -> "Delete Teacher?"
                    }
                )
            },
            text = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Ka tabbata kana son goge ${target.fullName} daga jerin malamai?"
                        AppLanguage.ARABIC -> "هل أنت متأكد من حذف ${target.fullName} من سجل المعلمين؟"
                        AppLanguage.ENGLISH -> "Are you sure you want to delete ${target.fullName} from the teacher directory?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTeacher(target)
                        deletingTeacher = null
                    },
                    modifier = Modifier.testTag("confirm_delete_teacher"),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Eh, Goge"
                            AppLanguage.ARABIC -> "نعم، حذف"
                            AppLanguage.ENGLISH -> "Delete"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTeacher = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun StaffManagementScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val staffList by viewModel.staffMembers.collectAsStateWithLifecycle()
    val isOwner = activeUser?.isSingleOwnerAccount() == true
    val confirmBeforeActions by viewModel.confirmBeforeActions.collectAsStateWithLifecycle()
    val canManageStaff = activeUser?.hasPermission(DelegatedPermission.MANAGE_STAFF) == true
    val language = LocalAppLanguage.current

    var showDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var pendingSaveStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var deletingStaff by remember { mutableStateOf<StaffEntity?>(null) }

    var fullName by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("Administration") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var responsibilities by remember { mutableStateOf("") }
    var employmentStatus by remember { mutableStateOf(EmploymentStatus.ACTIVE.name) }

    fun openAddStaff() {
        editingStaff = null
        fullName = ""; jobTitle = ""; department = "Administration"
        phone = ""; email = ""; responsibilities = ""; employmentStatus = EmploymentStatus.ACTIVE.name
        showDialog = true
    }

    fun openEditStaff(st: StaffEntity) {
        editingStaff = st
        fullName = st.fullName
        jobTitle = st.jobTitle
        department = st.department
        phone = st.phone
        email = st.email
        responsibilities = st.responsibilities
        employmentStatus = st.employmentStatus
        showDialog = true
    }

    Scaffold(
        topBar = { DarulTopBar(title = "Staff Management", subtitle = "Departments & Responsibilities", onBack = onBack) },
        floatingActionButton = {
            if (canManageStaff) {
                FloatingActionButton(
                    onClick = { openAddStaff() },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("add_staff_fab")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Staff")
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (!canManageStaff) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Owner Permission Required", "Staff directory and employment records require Owner approval or delegation.")
            }
            return@Scaffold
        }

        if (staffList.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.WorkOutline, "No Non-Teaching Staff Records", "Tap + to register administrative, finance, or support staff.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(staffList, key = { it.id }) { st ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(st.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(6.dp))
                                StatusPill(st.employmentStatus)
                            }
                            Text("${st.jobTitle} • ${st.department}", color = EmeraldMedium, style = MaterialTheme.typography.labelLarge)
                            Text("${st.phone} • ${st.email}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            Text("Responsibilities: ${st.responsibilities}", style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider(color = BorderWarm)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { openEditStaff(st) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("edit_staff_${st.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Staff", modifier = Modifier.size(18.dp), tint = EmeraldDeep)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when (language) {
                                            AppLanguage.HAUSA -> "Gyara"
                                            AppLanguage.ARABIC -> "تعديل"
                                            AppLanguage.ENGLISH -> "Edit"
                                        },
                                        color = EmeraldDeep
                                    )
                                }
                                if (isOwner) {
                                    TextButton(
                                        onClick = { deletingStaff = st },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("delete_staff_${st.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Staff", modifier = Modifier.size(18.dp), tint = DangerRed)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            when (language) {
                                                AppLanguage.HAUSA -> "Goge"
                                                AppLanguage.ARABIC -> "حذف"
                                                AppLanguage.ENGLISH -> "Delete"
                                            },
                                            color = DangerRed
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

    if (showDialog) {
        val current = editingStaff
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (current == null) "Register Staff Member" else "Edit Staff Member") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("Job Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text("Responsibilities") }, modifier = Modifier.fillMaxWidth())
                    Text("Employment Status", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmploymentStatus.entries.forEach { st ->
                            FilterChip(
                                selected = employmentStatus == st.name,
                                onClick = { employmentStatus = st.name },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.isNotBlank() && jobTitle.isNotBlank()) {
                            val updated = if (current == null) {
                                StaffEntity(
                                    fullName = fullName.trim(),
                                    jobTitle = jobTitle.trim(),
                                    department = department.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    responsibilities = responsibilities.trim(),
                                    employmentStatus = employmentStatus,
                                    assignedPermissions = "Standard Staff Access",
                                    joinedDate = viewModel.todayDate()
                                )
                            } else {
                                current.copy(
                                    fullName = fullName.trim(),
                                    jobTitle = jobTitle.trim(),
                                    department = department.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    responsibilities = responsibilities.trim(),
                                    employmentStatus = employmentStatus
                                )
                            }
                            if (confirmBeforeActions) {
                                pendingSaveStaff = updated
                            } else {
                                viewModel.saveStaff(updated)
                                showDialog = false
                                editingStaff = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_staff_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text(if (current == null) "Save" else "Save Changes") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
        )
    }

    pendingSaveStaff?.let { target ->
        ConfirmActionDialog(
            title = if (editingStaff == null) {
                when (language) {
                    AppLanguage.HAUSA -> "Ajiye Sabon Ma'aikaci?"
                    AppLanguage.ARABIC -> "حفظ الموظف الجديد؟"
                    AppLanguage.ENGLISH -> "Save New Staff?"
                }
            } else {
                when (language) {
                    AppLanguage.HAUSA -> "Ajiye Gyaran Ma'aikaci?"
                    AppLanguage.ARABIC -> "حفظ تعديل الموظف؟"
                    AppLanguage.ENGLISH -> "Save Staff Changes?"
                }
            },
            message = "Save staff record for ${target.fullName} (${target.jobTitle})?",
            confirmTag = "confirm_save_staff_btn",
            onConfirm = {
                viewModel.saveStaff(target)
                pendingSaveStaff = null
                showDialog = false
                editingStaff = null
            },
            onDismiss = { pendingSaveStaff = null }
        )
    }

    deletingStaff?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingStaff = null },
            title = { Text("Delete Staff Record?") },
            text = { Text("Are you sure you want to delete ${target.fullName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStaff(target)
                        deletingStaff = null
                    },
                    modifier = Modifier.testTag("confirm_delete_staff"),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingStaff = null }) { Text("Cancel") }
            }
        )
    }
}
