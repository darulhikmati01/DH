package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.data.repository.SchoolRepository.OwnerBulkWipeTarget
import com.example.ui.SchoolViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TerminalBg = Color(0xFF0B221D)
private val TerminalBorder = Color(0xFF285E52)
private val TerminalGreen = Color(0xFF7CE8B5)
private val TerminalGold = Color(0xFFF3CF7A)
private val TerminalError = Color(0xFFFF8F8F)

data class OwnerCmdLog(
    val timestamp: String,
    val command: String,
    val output: String,
    val isError: Boolean = false
)

private fun nowTimeLabel(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

private fun generateStrongTempPassword(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
    val rng = SecureRandom()
    return "DH-" + (1..8).map { chars[rng.nextInt(chars.length)] }.joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OwnerCommandConsoleScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val language = LocalAppLanguage.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val isOwner = activeUser?.isSingleOwnerAccount() == true

    val users by viewModel.users.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val staff by viewModel.staffMembers.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val timetable by viewModel.timetable.collectAsStateWithLifecycle()
    val levels by viewModel.quranLevels.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var commandInput by remember { mutableStateOf("") }
    var cmdLogs by remember {
        mutableStateOf(
            listOf(
                OwnerCmdLog(
                    timestamp = nowTimeLabel(),
                    command = "/status",
                    output = when (language) {
                        AppLanguage.HAUSA -> "Cibiyar Umarnin Owner ta DH 01 a shirye take. Rubuta /help don ganin duka umarni."
                        AppLanguage.ARABIC -> "مركز أوامر المالك جاهز. اكتب /help لعرض جميع الأوامر."
                        AppLanguage.ENGLISH -> "DH 01 Owner Command Center ready. Type /help for all commands."
                    }
                )
            )
        )
    }

    var pendingWipeTarget by remember { mutableStateOf<OwnerBulkWipeTarget?>(null) }
    var pendingWipeFromCmd by remember { mutableStateOf<String?>(null) }
    var deleteConfirmTyped by remember { mutableStateOf("") }
    var pendingSimpleConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    fun appendLog(cmd: String, out: String, isError: Boolean = false) {
        cmdLogs = (listOf(OwnerCmdLog(nowTimeLabel(), cmd, out, isError)) + cmdLogs).take(40)
    }

    fun requestWipe(target: OwnerBulkWipeTarget, fromCmd: String? = null) {
        deleteConfirmTyped = ""
        pendingWipeTarget = target
        pendingWipeFromCmd = fromCmd
    }

    fun runCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val cmd = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        val lower = cmd.lowercase(Locale.US)
        commandInput = ""

        when {
            lower == "/help" || lower == "/commands" -> {
                appendLog(
                    cmd,
                    """
                    /status
                    /add teacher Name | Phone | Password
                    /add student Name | ParentPhone
                    /add staff Name | JobTitle | Phone
                    /approve all
                    /unlock devices
                    /device lost SCHOOL_ID
                    /device change SCHOOL_ID
                    /device multi SCHOOL_ID 1..5
                    /notify update CODE | NAME | NOTES
                    /sync push   |   /sync pull
                    /repair      |   /clear challenges
                    /delete students   |   /delete teachers
                    /delete staff      |   /delete users
                    /delete posts      |   /delete announcements
                    /delete attendance |   /delete quran
                    /delete exams      |   /delete payments
                    /delete messages   |   /delete notifications
                    /delete timetable  |   /delete calendar
                    /delete gallery    |   /delete audit
                    /factory wipe
                    """.trimIndent()
                )
            }
            lower == "/status" -> {
                val pending = users.count { !it.isOwnerApproved || !it.isActive }
                appendLog(
                    cmd,
                    "Users=${users.size} (Pending=$pending) | Students=${students.size} | Teachers=${teachers.size} | Staff=${staff.size} | Classes=${classes.size} | Posts=${posts.size} | Announcements=${announcements.size} | Attendance=${attendance.size} | Payments=${payments.size} | Calendar=${calendarEvents.size} | Timetable=${timetable.size}"
                )
            }
            lower == "/approve all" -> {
                pendingSimpleConfirm = Triple(
                    when (language) {
                        AppLanguage.HAUSA -> "Amince Duka Users?"
                        AppLanguage.ARABIC -> "الموافقة على جميع المستخدمين؟"
                        AppLanguage.ENGLISH -> "Approve ALL Pending Users?"
                    },
                    "Approve and activate every pending or inactive user account locally and in Cloud?"
                ) {
                    viewModel.ownerApproveAllPendingUsers { res ->
                        res.onSuccess { c -> appendLog(cmd, "Approved & activated $c account(s) ✓") }
                            .onFailure { appendLog(cmd, it.message ?: "Failed", isError = true) }
                    }
                }
            }
            lower == "/unlock devices" || lower == "/reset devices" -> {
                pendingSimpleConfirm = Triple(
                    "Unlock ALL Devices?",
                    "Clear bound device locks for ALL accounts (including Owner) so every user registers fresh on their 1st device?"
                ) {
                    viewModel.resetAllUsersFromAllDevices {
                        appendLog(cmd, "All bound device locks cleared ✓")
                    }
                }
            }
            lower.startsWith("/device lost ") -> {
                val idArg = cmd.substringAfter("/device lost ", "").trim()
                val target = users.find { it.schoolIdNo.equals(idArg, ignoreCase = true) || it.email.equals(idArg, ignoreCase = true) }
                if (idArg.isBlank() || target == null) {
                    appendLog(cmd, "Usage: /device lost <SCHOOL_ID> (User not found for '$idArg')", isError = true)
                } else {
                    viewModel.ownerReportUserLostDevice(target, null) { res ->
                        res.onSuccess {
                            appendLog(cmd, "Revoked lost device(s) for ${target.fullName} (${target.schoolIdNo}) & unlocked for replacement ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed", isError = true)
                        }
                    }
                }
            }
            lower.startsWith("/device change ") -> {
                val idArg = cmd.substringAfter("/device change ", "").trim()
                val target = users.find { it.schoolIdNo.equals(idArg, ignoreCase = true) || it.email.equals(idArg, ignoreCase = true) }
                if (idArg.isBlank() || target == null) {
                    appendLog(cmd, "Usage: /device change <SCHOOL_ID> (User not found for '$idArg')", isError = true)
                } else {
                    viewModel.ownerGenerateUserDeviceChange(target) { res ->
                        res.onSuccess { code ->
                            appendLog(cmd, "Device change authorized for ${target.fullName} (${target.schoolIdNo}) • One-Time Code: $code ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed", isError = true)
                        }
                    }
                }
            }
            lower.startsWith("/device multi ") -> {
                val args = cmd.substringAfter("/device multi ", "").trim().split(Regex("\\s+"))
                val idArg = args.getOrNull(0).orEmpty()
                val limit = args.getOrNull(1)?.toIntOrNull()
                val target = users.find { it.schoolIdNo.equals(idArg, ignoreCase = true) || it.email.equals(idArg, ignoreCase = true) }
                if (idArg.isBlank() || limit == null || limit !in 1..5 || target == null) {
                    appendLog(cmd, "Usage: /device multi <SCHOOL_ID> <1..5>", isError = true)
                } else {
                    viewModel.ownerSetUserDeviceLimit(target, limit) { res ->
                        res.onSuccess {
                            appendLog(cmd, "Set device limit for ${target.fullName} (${target.schoolIdNo}) to $limit device(s) ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed", isError = true)
                        }
                    }
                }
            }
            lower.startsWith("/notify update ") -> {
                val parts = cmd.substringAfter("/notify update ", "").split("|").map { it.trim() }
                val code = parts.getOrNull(0)?.toIntOrNull()
                val name = parts.getOrNull(1).orEmpty().ifBlank { code?.let { "$it.0" }.orEmpty() }
                val notes = parts.getOrNull(2).orEmpty()
                if (code == null || code <= 0) {
                    appendLog(cmd, "Usage: /notify update <versionCode> | <versionName> | <releaseNotes>", isError = true)
                } else {
                    viewModel.ownerPublishAppUpdateNotice(code, name, notes, isMandatory = false) { res ->
                        res.onSuccess {
                            appendLog(cmd, "Broadcasted update notice v$name (code $code) to ALL users ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed to publish update notice", isError = true)
                        }
                    }
                }
            }
            lower == "/sync push" -> {
                viewModel.pushWorkspaceToCloudByOwner()
                appendLog(cmd, "Triggered Cloud push snapshot → Firestore ✓")
            }
            lower == "/sync pull" -> {
                viewModel.pullAndMergeCloudWorkspaceByOwner()
                appendLog(cmd, "Triggered Cloud merge ← Firestore ✓")
            }
            lower == "/restore dh-d001" || lower == "/restore director" -> {
                viewModel.restoreDirectorAccountByOwner("") { res ->
                    res.onSuccess { r ->
                        appendLog(cmd, "Restored DH-D001 (DIRECTOR) • Unrevoked ${r.unrevokedDevices.size} device(s) ✓")
                    }.onFailure {
                        appendLog(cmd, it.message ?: "Restore failed", isError = true)
                    }
                }
            }
            lower.startsWith("/block ") -> {
                val idArg = cmd.substringAfter("/block ", "").trim()
                val target = users.find { it.schoolIdNo.equals(idArg, ignoreCase = true) || it.email.equals(idArg, ignoreCase = true) }
                if (target == null) {
                    appendLog(cmd, "Usage: /block <SCHOOL_ID> (User not found for '$idArg')", isError = true)
                } else {
                    viewModel.blockUserByOwner(target)
                    appendLog(cmd, "Blocking ${target.fullName} (${target.schoolIdNo}) ✓")
                }
            }
            lower.startsWith("/unblock ") -> {
                val idArg = cmd.substringAfter("/unblock ", "").trim()
                val target = users.find { it.schoolIdNo.equals(idArg, ignoreCase = true) || it.email.equals(idArg, ignoreCase = true) }
                if (target == null) {
                    appendLog(cmd, "Usage: /unblock <SCHOOL_ID> (User not found for '$idArg')", isError = true)
                } else {
                    viewModel.unblockUserByOwner(target)
                    appendLog(cmd, "Unblocking ${target.fullName} (${target.schoolIdNo}) ✓")
                }
            }
            lower == "/trash" -> {
                selectedTab = 4
                appendLog(cmd, "Opened Owner Trash Bin tab ✓")
            }
            lower == "/empty trash" -> {
                pendingSimpleConfirm = Triple(
                    "Empty Trash Permanently?",
                    "Permanently delete ALL records inside the Owner Trash bin?"
                ) {
                    viewModel.emptyTrashByOwner { count ->
                        appendLog(cmd, "Emptied $count record(s) from Trash ✓")
                    }
                }
            }
            lower == "/repair" -> {
                viewModel.repairOfficialDefaultsByOwner()
                viewModel.repairSoundAndNotifications()
                appendLog(cmd, "Repaired official school defaults, timetable slots & sound channels ✓")
            }
            lower == "/clear challenges" -> {
                viewModel.clearPendingLoginChallengesByOwner()
                appendLog(cmd, "Cleared stale pending login challenges ✓")
            }
            lower.startsWith("/add teacher ") -> {
                val payload = cmd.substringAfter("/add teacher ", missingDelimiterValue = "").trim()
                    .ifBlank { cmd.substring(cmd.indexOf(' ', cmd.indexOf(' ') + 1) + 1).trim() }
                val parts = payload.split("|").map { it.trim() }
                val name = parts.getOrNull(0).orEmpty()
                val phone = parts.getOrNull(1).orEmpty()
                val typedPass = parts.getOrNull(2).orEmpty()
                if (typedPass.isNotEmpty() && typedPass.length < 6) {
                    appendLog(cmd, "Password must be at least 6 characters.", isError = true)
                    return
                }
                val pass = typedPass.ifBlank { generateStrongTempPassword() }
                if (name.isBlank()) {
                    appendLog(cmd, "Usage: /add teacher Full Name | Phone | Password", isError = true)
                } else {
                    viewModel.ownerQuickRegisterMember(
                        fullName = name,
                        role = UserRole.TEACHER,
                        requestedSchoolIdNo = "",
                        phone = phone,
                        email = "",
                        classOrDepartment = "Teaching",
                        password = pass,
                        alsoAddToDirectory = true
                    ) { res ->
                        res.onSuccess { u ->
                            appendLog(cmd, "Added Teacher ${u.fullName} • ID=${u.schoolIdNo} • TempPass=$pass ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed to add teacher", isError = true)
                        }
                    }
                }
            }
            lower.startsWith("/add student ") -> {
                val payload = cmd.substringAfter("/add student ", missingDelimiterValue = "").trim()
                    .ifBlank { cmd.substring(cmd.indexOf(' ', cmd.indexOf(' ') + 1) + 1).trim() }
                val parts = payload.split("|").map { it.trim() }
                val name = parts.getOrNull(0).orEmpty()
                val phone = parts.getOrNull(1).orEmpty()
                if (name.isBlank()) {
                    appendLog(cmd, "Usage: /add student Full Name | ParentPhone", isError = true)
                } else {
                    viewModel.ownerQuickAddStudent(
                        fullName = name,
                        gender = "Male",
                        parentName = "Guardian of $name",
                        parentPhone = phone,
                        level = levels.firstOrNull(),
                        schoolClass = classes.firstOrNull()
                    ) { res ->
                        res.onSuccess { s ->
                            appendLog(cmd, "Added Student ${s.fullName} • Code=${s.studentCode} ✓")
                        }.onFailure {
                            appendLog(cmd, it.message ?: "Failed to add student", isError = true)
                        }
                    }
                }
            }
            lower.startsWith("/add staff ") -> {
                val payload = cmd.substringAfter("/add staff ", missingDelimiterValue = "").trim()
                    .ifBlank { cmd.substring(cmd.indexOf(' ', cmd.indexOf(' ') + 1) + 1).trim() }
                val parts = payload.split("|").map { it.trim() }
                val name = parts.getOrNull(0).orEmpty()
                val job = parts.getOrNull(1).orEmpty().ifBlank { "Staff" }
                val phone = parts.getOrNull(2).orEmpty()
                if (name.isBlank()) {
                    appendLog(cmd, "Usage: /add staff Full Name | JobTitle | Phone", isError = true)
                } else {
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    viewModel.saveStaff(
                        StaffEntity(
                            fullName = name,
                            jobTitle = job,
                            department = "Administration",
                            phone = phone,
                            email = "",
                            responsibilities = "Owner-added $job",
                            assignedPermissions = "",
                            employmentStatus = EmploymentStatus.ACTIVE.name,
                            joinedDate = today
                        )
                    )
                    appendLog(cmd, "Added Staff $name ($job) ✓")
                }
            }
            lower == "/delete students" -> requestWipe(OwnerBulkWipeTarget.STUDENTS, cmd)
            lower == "/delete teachers" -> requestWipe(OwnerBulkWipeTarget.TEACHERS, cmd)
            lower == "/delete staff" -> requestWipe(OwnerBulkWipeTarget.STAFF, cmd)
            lower == "/delete users" -> requestWipe(OwnerBulkWipeTarget.NON_OWNER_USERS, cmd)
            lower == "/delete posts" -> requestWipe(OwnerBulkWipeTarget.POSTS_AND_COMMENTS, cmd)
            lower == "/delete announcements" -> requestWipe(OwnerBulkWipeTarget.ANNOUNCEMENTS, cmd)
            lower == "/delete attendance" -> requestWipe(OwnerBulkWipeTarget.ATTENDANCE, cmd)
            lower == "/delete quran" -> requestWipe(OwnerBulkWipeTarget.QURAN_LOGS, cmd)
            lower == "/delete exams" -> requestWipe(OwnerBulkWipeTarget.EXAMS_AND_RESULTS, cmd)
            lower == "/delete certificates" -> requestWipe(OwnerBulkWipeTarget.CERTIFICATES, cmd)
            lower == "/delete payments" || lower == "/delete invoices" -> requestWipe(OwnerBulkWipeTarget.PAYMENTS_AND_INVOICES, cmd)
            lower == "/delete messages" -> requestWipe(OwnerBulkWipeTarget.MESSAGES, cmd)
            lower == "/delete notifications" -> requestWipe(OwnerBulkWipeTarget.NOTIFICATIONS, cmd)
            lower == "/delete timetable" -> requestWipe(OwnerBulkWipeTarget.TIMETABLE, cmd)
            lower == "/delete calendar" -> requestWipe(OwnerBulkWipeTarget.CALENDAR, cmd)
            lower == "/delete gallery" || lower == "/delete docs" || lower == "/delete documents" -> requestWipe(OwnerBulkWipeTarget.GALLERY_AND_DOCS, cmd)
            lower == "/delete audit" -> requestWipe(OwnerBulkWipeTarget.AUDIT_LOGS, cmd)
            lower == "/factory wipe" -> requestWipe(OwnerBulkWipeTarget.FACTORY_KEEP_OWNER, cmd)
            else -> appendLog(cmd, "Unknown command. Type /help to see valid commands.", isError = true)
        }
    }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Cibiyar Umarnin Owner (/command)"
                                AppLanguage.ARABIC -> "مركز أوامر المالك (/command)"
                                AppLanguage.ENGLISH -> "Owner Command Center"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Full Master Control • DH-S001",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("owner_command_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldDeep,
                    titleContentColor = PureWhite
                )
            )
        }
    ) { padding ->
        if (!isOwner) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.5.dp, DangerRed)
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Owner Only", tint = DangerRed, modifier = Modifier.size(44.dp))
                        Text("Owner Access Only", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DangerRed)
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Wannan cibiyar umarni (/command) ta Mai Makaranta (DH-S001) kaɗai ce."
                                AppLanguage.ARABIC -> "مركز الأوامر هذا مخصص للمالك فقط (DH-S001)."
                                AppLanguage.ENGLISH -> "This master command console is restricted strictly to the School Owner (DH-S001)."
                            },
                            color = InkPrimary
                        )
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Luxury Emerald/Gold KPI Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(EmeraldDeep, Color(0xFF134E43))))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandKpiPill("Users", "${users.size}", GoldLight)
                    CommandKpiPill("Students", "${students.size}", TerminalGreen)
                    CommandKpiPill("Teachers", "${teachers.size}", GoldLight)
                    CommandKpiPill("Staff", "${staff.size}", PureWhite)
                    CommandKpiPill("Classes", "${classes.size}", TerminalGreen)
                    CommandKpiPill("Subjects", "${subjects.size}", PureWhite)
                    CommandKpiPill("Posts", "${posts.size}", GoldLight)
                    CommandKpiPill("Attendance", "${attendance.size}", PureWhite)
                    CommandKpiPill("Payments", "${payments.size}", TerminalGreen)
                }
            }

            // Tab Strip
            val trashRecords by viewModel.ownerTrashRecords.collectAsStateWithLifecycle()
            val archiveRecords by viewModel.ownerArchiveRecords.collectAsStateWithLifecycle()
            val tabs = listOf(
                when (language) {
                    AppLanguage.HAUSA -> "Umarni"
                    AppLanguage.ARABIC -> "الأوامر"
                    AppLanguage.ENGLISH -> "/command"
                },
                when (language) {
                    AppLanguage.HAUSA -> "Ƙara Kai Tsaye"
                    AppLanguage.ARABIC -> "إضافة سريعة"
                    AppLanguage.ENGLISH -> "Quick Add"
                },
                when (language) {
                    AppLanguage.HAUSA -> "Sarrafa"
                    AppLanguage.ARABIC -> "إدارة"
                    AppLanguage.ENGLISH -> "Manage"
                },
                when (language) {
                    AppLanguage.HAUSA -> "Ajiya (${archiveRecords.size})"
                    AppLanguage.ARABIC -> "الأرشيف (${archiveRecords.size})"
                    AppLanguage.ENGLISH -> "Archive (${archiveRecords.size})"
                },
                when (language) {
                    AppLanguage.HAUSA -> "Shara (${trashRecords.size})"
                    AppLanguage.ARABIC -> "السلة (${trashRecords.size})"
                    AppLanguage.ENGLISH -> "Trash (${trashRecords.size})"
                },
                when (language) {
                    AppLanguage.HAUSA -> "Goge Duka"
                    AppLanguage.ARABIC -> "حذف الكل"
                    AppLanguage.ENGLISH -> "Bulk Wipe"
                }
            )
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp,
                containerColor = PureWhite,
                contentColor = EmeraldDeep
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("owner_cmd_tab_$idx"),
                        text = {
                            Text(
                                label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if ((idx == 4 || idx == 5) && selectedTab == idx) DangerRed else if (selectedTab == idx) EmeraldDeep else InkMuted
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> OwnerTerminalTab(
                    commandInput = commandInput,
                    onCommandInputChange = { commandInput = it },
                    onRunCommand = { runCommand(it) },
                    logs = cmdLogs,
                    onClearLogs = { cmdLogs = emptyList() }
                )
                1 -> OwnerQuickAddTab(
                    viewModel = viewModel,
                    levels = levels,
                    classes = classes,
                    language = language,
                    onLog = { cmd, out, err -> appendLog(cmd, out, err) }
                )
                2 -> OwnerManageRecordsTab(
                    viewModel = viewModel,
                    language = language,
                    onNavigate = onNavigate,
                    onRequestConfirm = { title, msg, action -> pendingSimpleConfirm = Triple(title, msg, action) }
                )
                3 -> OwnerArchivedTab(
                    viewModel = viewModel,
                    language = language,
                    onRequestConfirm = { title, msg, action -> pendingSimpleConfirm = Triple(title, msg, action) }
                )
                4 -> OwnerTrashTab(
                    viewModel = viewModel,
                    language = language,
                    onRequestConfirm = { title, msg, action -> pendingSimpleConfirm = Triple(title, msg, action) }
                )
                5 -> OwnerBulkWipeTab(
                    viewModel = viewModel,
                    language = language,
                    onRequestWipe = { target -> requestWipe(target) },
                    onRequestConfirm = { title, msg, action -> pendingSimpleConfirm = Triple(title, msg, action) }
                )
            }
        }
    }

    pendingSimpleConfirm?.let { (title, msg, action) ->
        ConfirmActionDialog(
            title = title,
            message = msg,
            confirmTag = "owner_cmd_simple_confirm",
            onConfirm = {
                pendingSimpleConfirm = null
                action()
            },
            onDismiss = { pendingSimpleConfirm = null }
        )
    }

    pendingWipeTarget?.let { target ->
        val requiresKeyword = target.isCatastrophic
        val canExecute = !requiresKeyword || deleteConfirmTyped.trim().equals("DELETE", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { pendingWipeTarget = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed) },
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Goge ${target.labelHa}?"
                        AppLanguage.ARABIC -> "حذف ${target.labelEn}؟"
                        AppLanguage.ENGLISH -> "Delete ${target.labelEn}?"
                    },
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Wannan aikin zai goge ${target.labelHa} gaba ɗaya daga wayar da Cloud. Asusun Owner (DH-S001) yana nan lafiya."
                            AppLanguage.ARABIC -> "سيؤدي هذا الإجراء إلى حذف ${target.labelEn} نهائياً. حساب المالك يبقى آمناً."
                            AppLanguage.ENGLISH -> "This permanently clears ${target.labelEn} locally and syncs the wipe to Cloud. Owner account DH-S001 stays completely safe."
                        },
                        color = InkPrimary
                    )
                    if (requiresKeyword) {
                        OutlinedTextField(
                            value = deleteConfirmTyped,
                            onValueChange = { deleteConfirmTyped = it },
                            label = { Text("Type DELETE to confirm") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("owner_wipe_keyword_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val originCmd = pendingWipeFromCmd ?: "/delete ${target.name.lowercase(Locale.US)}"
                        pendingWipeTarget = null
                        pendingWipeFromCmd = null
                        viewModel.ownerBulkWipe(target) { res ->
                            res.onSuccess { msg -> appendLog(originCmd, "$msg ✓") }
                                .onFailure { err -> appendLog(originCmd, err.message ?: "Failed", isError = true) }
                        }
                    },
                    enabled = canExecute,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("owner_wipe_confirm_btn")
                ) {
                    Text("DELETE NOW", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingWipeTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CommandKpiPill(label: String, count: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(label, color = PureWhite.copy(alpha = 0.9f), fontSize = 10.sp, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerTerminalTab(
    commandInput: String,
    onCommandInputChange: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    logs: List<OwnerCmdLog>,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Command Input Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TerminalBg),
            border = BorderStroke(1.5.dp, GoldAccent)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = TerminalGold)
                    Text(
                        "DH 01 Master Command Bar",
                        color = TerminalGold,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = onCommandInputChange,
                        placeholder = { Text("/help or /delete students", color = PureWhite.copy(alpha = 0.55f), fontFamily = FontFamily.Monospace) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("owner_command_input"),
                        textStyle = LocalTextStyle.current.copy(color = TerminalGreen, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TerminalGold,
                            unfocusedBorderColor = TerminalBorder,
                            cursorColor = TerminalGold
                        )
                    )
                    Button(
                        onClick = { onRunCommand(commandInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("owner_command_run_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run Command")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "/status",
                        "/help",
                        "/approve all",
                        "/sync push",
                        "/sync pull",
                        "/repair",
                        "/add teacher ",
                        "/add student ",
                        "/delete students",
                        "/delete teachers",
                        "/delete posts"
                    ).forEach { chipCmd ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, if (chipCmd.startsWith("/delete")) TerminalError.copy(alpha = 0.5f) else TerminalBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    if (chipCmd.endsWith(" ")) onCommandInputChange(chipCmd)
                                    else onRunCommand(chipCmd)
                                }
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    chipCmd.trim(),
                                    color = if (chipCmd.startsWith("/delete")) TerminalError else TerminalGold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Terminal Output Log
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TerminalBg),
            border = BorderStroke(1.dp, TerminalBorder)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Command Output (${logs.size})",
                        color = PureWhite.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    TextButton(onClick = onClearLogs, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Clear Log", color = TerminalGold, fontSize = 12.sp)
                    }
                }
                if (logs.isEmpty()) {
                    Text("No output yet. Run /status or /help.", color = PureWhite.copy(alpha = 0.6f), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                } else {
                    logs.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "[${entry.timestamp}] > ${entry.command}",
                                color = TerminalGold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                entry.output,
                                color = if (entry.isError) TerminalError else TerminalGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerQuickAddTab(
    viewModel: SchoolViewModel,
    levels: List<QuranLevelEntity>,
    classes: List<SchoolClassEntity>,
    language: AppLanguage,
    onLog: (String, String, Boolean) -> Unit
) {
    var mName by remember { mutableStateOf("") }
    var mRole by remember { mutableStateOf(UserRole.TEACHER) }
    var mPhone by remember { mutableStateOf("") }
    var mEmail by remember { mutableStateOf("") }
    var mId by remember { mutableStateOf("") }
    var mDept by remember { mutableStateOf("") }
    var mPass by remember { mutableStateOf("") }
    var addToDir by remember { mutableStateOf(true) }

    var sName by remember { mutableStateOf("") }
    var sGender by remember { mutableStateOf("Male") }
    var sParent by remember { mutableStateOf("") }
    var sPhone by remember { mutableStateOf("") }
    var sPass by remember { mutableStateOf("") }

    var aTitle by remember { mutableStateOf("") }
    var aBody by remember { mutableStateOf("") }
    var aPinned by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Quick Add User / Teacher / Staff / Admin
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, GoldAccent)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Ƙara Malami / User Kai Tsaye"
                        AppLanguage.ARABIC -> "إضافة معلم / مستخدم فوراً"
                        AppLanguage.ENGLISH -> "Instant Add Teacher / User / Admin"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(UserRole.TEACHER, UserRole.DIRECTOR, UserRole.MANAGER, UserRole.ADMIN, UserRole.ACCOUNTANT, UserRole.PARENT, UserRole.STUDENT).forEach { r ->
                        FilterChip(
                            selected = mRole == r,
                            onClick = { mRole = r },
                            label = { Text(r.name, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(mName, { mName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("owner_quick_user_name"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(mPhone, { mPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(mId, { mId = it }, label = { Text("Custom ID (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(mEmail, { mEmail = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mDept, { mDept = it }, label = { Text("Class / Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(mPass, { mPass = it }, label = { Text("Password (min 6) *") }, singleLine = true, modifier = Modifier.weight(1f).testTag("owner_quick_user_pass"))
                    OutlinedButton(onClick = { mPass = generateStrongTempPassword() }, modifier = Modifier.heightIn(min = 52.dp)) {
                        Text("Auto", fontWeight = FontWeight.Bold)
                    }
                }
                if (mRole == UserRole.TEACHER || mRole == UserRole.DIRECTOR || mRole == UserRole.MANAGER || mRole == UserRole.ADMIN || mRole == UserRole.ACCOUNTANT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addToDir, onCheckedChange = { addToDir = it })
                        Text("Also add to Teachers/Staff Directory", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = {
                        val typed = mPass.trim()
                        if (typed.isNotEmpty() && typed.length < 6) {
                            onLog("/add ${mRole.name.lowercase()}", "Password must be at least 6 characters.", true)
                            return@Button
                        }
                        val wasAuto = typed.isEmpty()
                        val effectivePass = typed.ifBlank { generateStrongTempPassword() }
                        viewModel.ownerQuickRegisterMember(
                            fullName = mName,
                            role = mRole,
                            requestedSchoolIdNo = mId,
                            phone = mPhone,
                            email = mEmail,
                            classOrDepartment = mDept,
                            password = effectivePass,
                            alsoAddToDirectory = addToDir
                        ) { res ->
                            res.onSuccess { u ->
                                val passNote = if (wasAuto) " • TempPass=$effectivePass" else ""
                                onLog("/add ${mRole.name.lowercase()}", "Added ${u.fullName} (${u.schoolIdNo})$passNote ✓", false)
                                mName = ""; mPhone = ""; mEmail = ""; mId = ""; mDept = ""; mPass = ""
                            }.onFailure { err ->
                                onLog("/add ${mRole.name.lowercase()}", err.message ?: "Failed", true)
                            }
                        }
                    },
                    enabled = mName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_quick_user_submit")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Register & Approve Immediately")
                }
            }
        }

        // 2. Quick Add Student
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, BorderWarm)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Ƙara Ɗalibi Kai Tsaye"
                        AppLanguage.ARABIC -> "إضافة طالب فوراً"
                        AppLanguage.ENGLISH -> "Instant Add Student"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(sName, { sName = it }, label = { Text("Student Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("owner_quick_student_name"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Male", "Female").forEach { g ->
                        FilterChip(selected = sGender == g, onClick = { sGender = g }, label = { Text(g) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sParent, { sParent = it }, label = { Text("Parent Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(sPhone, { sPhone = it }, label = { Text("Parent Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(sPass, { sPass = it }, label = { Text("Optional Portal Password (6+)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val trimmedPass = sPass.trim()
                        if (trimmedPass.isNotEmpty() && trimmedPass.length < 6) {
                            onLog("/add student", "Optional portal password must be at least 6 characters.", true)
                            return@Button
                        }
                        viewModel.ownerQuickAddStudent(
                            fullName = sName,
                            gender = sGender,
                            parentName = sParent,
                            parentPhone = sPhone,
                            level = levels.firstOrNull(),
                            schoolClass = classes.firstOrNull(),
                            initialPassword = trimmedPass
                        ) { res ->
                            res.onSuccess { st ->
                                onLog("/add student", "Added ${st.fullName} (${st.studentCode}) ✓", false)
                                sName = ""; sParent = ""; sPhone = ""; sPass = ""
                            }.onFailure { err ->
                                onLog("/add student", err.message ?: "Failed", true)
                            }
                        }
                    },
                    enabled = sName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_quick_student_submit")
                ) {
                    Icon(Icons.Default.School, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Student Now")
                }
            }
        }

        // 3. Instant Announcement Broadcast
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, BorderWarm)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Instant Announcement Broadcast", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                OutlinedTextField(aTitle, { aTitle = it }, label = { Text("Headline *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(aBody, { aBody = it }, label = { Text("Announcement Message *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = aPinned, onCheckedChange = { aPinned = it })
                    Text("Pin to top", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        viewModel.publishAnnouncement(aTitle.trim(), aBody.trim(), "General", "", aPinned)
                        onLog("/broadcast", "Published announcement '${aTitle.trim()}' ✓", false)
                        aTitle = ""; aBody = ""
                    },
                    enabled = aTitle.isNotBlank() && aBody.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Publish Announcement Now")
                }
            }
        }

        // 4. Broadcast App Update Notice to ALL Users (triggers pre-update sync + notification)
        var uCode by remember { mutableStateOf("${com.example.BuildConfig.VERSION_CODE + 1}") }
        var uName by remember { mutableStateOf("${com.example.BuildConfig.VERSION_CODE + 1}.0") }
        var uNotes by remember { mutableStateOf("") }
        var uMandatory by remember { mutableStateOf(false) }
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, GoldDark),
            modifier = Modifier.testTag("owner_app_update_broadcast_card")
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Sanar da Sabon Update ga Duka Users"
                        AppLanguage.ARABIC -> "إشعار تحديث التطبيق لجميع المستخدمين"
                        AppLanguage.ENGLISH -> "Notify All Users About App Update"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Kowace na'ura za ta ɗauki sabbin bayanai ta atomatik kafin ta sanar da user cewa ya yi update."
                        AppLanguage.ARABIC -> "سيقوم كل جهاز بمزامنة أحدث البيانات تلقائياً قبل إشعار المستخدم بالتحديث."
                        AppLanguage.ENGLISH -> "Every device auto-syncs latest updates before notifying users to update (Current: v${com.example.BuildConfig.VERSION_NAME})."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uCode,
                        onValueChange = { uCode = it.filter(Char::isDigit) },
                        label = { Text("Version Code *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("owner_update_version_code")
                    )
                    OutlinedTextField(
                        value = uName,
                        onValueChange = { uName = it },
                        label = { Text("Version Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("owner_update_version_name")
                    )
                }
                OutlinedTextField(
                    value = uNotes,
                    onValueChange = { uNotes = it },
                    label = { Text("Update Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("owner_update_notes")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = uMandatory, onCheckedChange = { uMandatory = it })
                    Text("Mark update as mandatory", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val parsed = uCode.toIntOrNull()
                        if (parsed == null || parsed <= 0) {
                            onLog("/notify update", "Enter a valid positive Version Code.", true)
                            return@Button
                        }
                        viewModel.ownerPublishAppUpdateNotice(
                            versionCode = parsed,
                            versionName = uName.trim().ifBlank { "$parsed.0" },
                            releaseNotes = uNotes.trim(),
                            isMandatory = uMandatory
                        ) { res ->
                            res.onSuccess { n ->
                                onLog("/notify update", "Update notice v${n.latestVersionName} sent to ALL users ✓", false)
                                uNotes = ""
                            }.onFailure { err ->
                                onLog("/notify update", err.message ?: "Failed", true)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_update_publish_btn")
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync & Notify All Users to Update")
                }
            }
        }
    }
}
