package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserAccountEntity
import com.example.data.repository.DeviceChangeRequestRecord
import com.example.data.repository.SchoolRepository.OwnerBulkWipeTarget
import com.example.data.repository.UserDevicePolicyHelper
import com.example.ui.SchoolViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OwnerManageRecordsTab(
    viewModel: SchoolViewModel,
    language: AppLanguage,
    onNavigate: (String) -> Unit,
    onRequestConfirm: (String, String, () -> Unit) -> Unit
) {
    val users by viewModel.users.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val staff by viewModel.staffMembers.collectAsStateWithLifecycle()
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val timetable by viewModel.timetable.collectAsStateWithLifecycle()
    val lastRemovalFeedback by viewModel.lastUserRemovalFeedback.collectAsStateWithLifecycle()
    val deletingUserId by viewModel.deletingUserId.collectAsStateWithLifecycle()
    val deviceChangeRequests by viewModel.deviceChangeRequests.collectAsStateWithLifecycle()
    val pendingDeviceRequests = remember(deviceChangeRequests) {
        deviceChangeRequests.filter { it.status == DeviceChangeRequestRecord.STATUS_PENDING }
    }
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val revokedRegistry by viewModel.revokedRegistryState.collectAsStateWithLifecycle()
    val lifecycleMap by viewModel.ownerUserLifecycleMap.collectAsStateWithLifecycle()
    val pendingDeactivationRequests = remember(auditLogs) {
        com.example.data.repository.SchoolRepository.resolvePendingDeactivationRequests(auditLogs)
    }

    var section by remember { mutableStateOf("USERS") }
    var searchQuery by remember { mutableStateOf("") }
    var managedDeviceUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var editTarget by remember { mutableStateOf<OwnerEditTarget?>(null) }
    val q = searchQuery.trim().lowercase()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, ID, email, title...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("owner_manage_search")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "USERS" to "Users (${users.size})",
                    "STUDENTS" to "Students (${students.size})",
                    "TEACHERS" to "Teachers (${teachers.size})",
                    "STAFF" to "Staff (${staff.size})",
                    "POSTS" to "Posts (${posts.size})",
                    "ANNOUNCE" to "Notices (${announcements.size})",
                    "CLASSES" to "Classes (${classes.size})",
                    "SUBJECTS" to "Subjects (${subjects.size})",
                    "CALENDAR" to "Calendar (${calendarEvents.size})",
                    "TIMETABLE" to "Timetable (${timetable.size})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = section == key,
                        onClick = { section = key },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (section) {
                "USERS" -> {
                    val director = users.firstOrNull {
                        it.schoolIdNo.equals(com.example.data.repository.SchoolRepository.DIRECTOR_ID, ignoreCase = true) ||
                            it.email.equals(com.example.data.repository.SchoolRepository.DIRECTOR_EMAIL, ignoreCase = true)
                    }
                    val directorRevoked = revokedRegistry.isUserRevoked(
                        schoolIdNo = com.example.data.repository.SchoolRepository.DIRECTOR_ID,
                        email = com.example.data.repository.SchoolRepository.DIRECTOR_EMAIL,
                        connectedGoogleEmail = com.example.data.repository.SchoolRepository.DIRECTOR_EMAIL,
                        userId = director?.id?.toString().orEmpty()
                    )
                    val directorState = if (director == null) {
                        com.example.data.repository.OwnerUserLifecycle.TRASHED
                    } else {
                        com.example.data.repository.OwnerUserLifecycleCodec.resolveEffectiveState(director, lifecycleMap, revokedRegistry)
                    }
                    if (director == null || directorRevoked || directorState != com.example.data.repository.OwnerUserLifecycle.ACTIVE || !director.isOwnerApproved) {
                        item(key = "restore_director_banner") {
                            OwnerDirectorRestoreBanner(
                                language = language,
                                isMissing = director == null,
                                isRevoked = directorRevoked,
                                effectiveState = directorState,
                                onRestoreNow = { newPass -> viewModel.restoreDirectorAccountByOwner(newPass) }
                            )
                        }
                    }

                    if (!lastRemovalFeedback.isNullOrBlank()) {
                        item(key = "removal_feedback_banner") {
                            val isErr = lastRemovalFeedback.orEmpty().startsWith("Removal failed", ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isErr) DangerRed.copy(alpha = 0.1f) else EmeraldSoft,
                                border = BorderStroke(1.dp, if (isErr) DangerRed else EmeraldMedium),
                                modifier = Modifier.fillMaxWidth().testTag("owner_user_removal_feedback")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isErr) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isErr) DangerRed else EmeraldDeep
                                    )
                                    Text(
                                        text = lastRemovalFeedback.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isErr) DangerRed else EmeraldDeep,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { viewModel.clearLastUserRemovalFeedback() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = if (isErr) DangerRed else EmeraldDeep)
                                    }
                                }
                            }
                        }
                    }

                    if (pendingDeviceRequests.isNotEmpty()) {
                        item(key = "pending_device_change_header") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldLight.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, GoldDark),
                                modifier = Modifier.fillMaxWidth().testTag("owner_pending_device_changes_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Pending Device-Change Requests (${pendingDeviceRequests.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GoldDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    pendingDeviceRequests.forEach { req ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PureWhite,
                                            border = BorderStroke(1.dp, BorderWarm),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${req.userFullName} (${req.userSchoolId})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldDeep
                                                )
                                                Text(
                                                    text = "${req.currentDeviceLabel} → ${req.newDeviceLabel}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkMuted
                                                )
                                                Text(
                                                    text = "Reason: ${req.reason}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkMuted
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.padding(top = 4.dp)
                                                ) {
                                                    Button(
                                                        onClick = { viewModel.approveDeviceChangeRequestByOwner(req.requestId) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("approve_device_change_${req.requestId}")
                                                    ) {
                                                        Text("Approve & Rebind", fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.rejectDeviceChangeRequestByOwner(req.requestId) },
                                                        border = BorderStroke(1.dp, DangerRed),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("reject_device_change_${req.requestId}")
                                                    ) {
                                                        Text("Reject", color = DangerRed, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (pendingDeactivationRequests.isNotEmpty()) {
                        item(key = "pending_deactivation_requests_card") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DangerRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth().testTag("owner_pending_deactivations_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Pending Deactivation Requests (${pendingDeactivationRequests.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DangerRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    pendingDeactivationRequests.forEach { req ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PureWhite,
                                            border = BorderStroke(1.dp, BorderWarm),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${req.actorName} (${req.targetRef})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldDeep
                                                )
                                                Text(
                                                    text = "Role: ${req.actorRole} • Reason: ${req.details}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkMuted
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.padding(top = 4.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            onRequestConfirm(
                                                                "Deactivate ${req.actorName}?",
                                                                "This will deactivate ${req.targetRef} per their request."
                                                            ) {
                                                                viewModel.resolveAccountDeactivationRequest(req.targetRef, approve = true)
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("approve_deactivation_${req.targetRef}")
                                                    ) {
                                                        Text("Deactivate", fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.resolveAccountDeactivationRequest(req.targetRef, approve = false) },
                                                        border = BorderStroke(1.dp, EmeraldMedium),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("dismiss_deactivation_${req.targetRef}")
                                                    ) {
                                                        Text("Dismiss", color = EmeraldDeep, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val filtered = users.filter {
                        q.isBlank() || it.fullName.lowercase().contains(q) || it.schoolIdNo.lowercase().contains(q) || it.email.lowercase().contains(q)
                    }
                    items(filtered, key = { "u_${it.id}" }) { u ->
                        val isSelfOwner = u.isSingleOwnerAccount()
                        val deviceBadge = UserDevicePolicyHelper.formatCompactBadge(u.boundDeviceId)
                        val lifeState = com.example.data.repository.OwnerUserLifecycleCodec.resolveEffectiveState(u, lifecycleMap, revokedRegistry)
                        val isBlocked = lifeState == com.example.data.repository.OwnerUserLifecycle.BLOCKED
                        OwnerRecordRow(
                            title = u.fullName,
                            subtitle = "${u.schoolIdNo.ifBlank { "No ID" }} • ${u.role}${if (deviceBadge.isNotBlank()) " • $deviceBadge" else ""}",
                            badge = { OwnerLifecycleBadge(lifeState, language) },
                            trailing = {
                                if (!isSelfOwner) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editTarget = OwnerEditTarget.User(u) },
                                            modifier = Modifier.testTag("owner_edit_user_${u.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit User", tint = GoldDark)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (isBlocked) viewModel.unblockUserByOwner(u)
                                                else viewModel.blockUserByOwner(u)
                                            },
                                            modifier = Modifier.testTag("owner_block_toggle_user_${u.id}")
                                        ) {
                                            Icon(
                                                if (isBlocked) Icons.Default.LockOpen else Icons.Default.Block,
                                                contentDescription = if (isBlocked) "Unblock User" else "Block User",
                                                tint = if (isBlocked) EmeraldDeep else DangerRed
                                            )
                                        }
                                        IconButton(
                                            onClick = { managedDeviceUser = u },
                                            modifier = Modifier.testTag("owner_manage_devices_${u.id}")
                                        ) {
                                            Icon(Icons.Default.Devices, contentDescription = "Manage Devices", tint = EmeraldDeep)
                                        }
                                        IconButton(
                                            onClick = {
                                                onRequestConfirm("Archive User?", "Archive ${u.fullName} and deactivate their login?") {
                                                    viewModel.archiveUserByOwner(u)
                                                }
                                            },
                                            modifier = Modifier.testTag("owner_archive_user_${u.id}")
                                        ) {
                                            Icon(Icons.Default.Archive, contentDescription = "Archive User", tint = GoldDark)
                                        }
                                        val isDeletingThis = deletingUserId == u.id
                                        IconButton(
                                            enabled = deletingUserId == null,
                                            onClick = {
                                                onRequestConfirm(
                                                    "Move User to Trash?",
                                                    "This removes ${u.fullName} (${u.schoolIdNo.ifBlank { u.email }}) from active accounts, revokes sessions/devices, and saves a recoverable snapshot in Trash."
                                                ) {
                                                    viewModel.removeUserByOwner(u)
                                                }
                                            },
                                            modifier = Modifier.testTag("owner_delete_user_${u.id}")
                                        ) {
                                            if (isDeletingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DangerRed)
                                            } else {
                                                Icon(Icons.Default.Delete, contentDescription = "Move User to Trash", tint = DangerRed)
                                            }
                                        }
                                    }
                                } else {
                                    Text("OWNER", color = EmeraldDeep, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
                                }
                            }
                        )
                    }
                }
                "STUDENTS" -> {
                    val filtered = students.filter {
                        q.isBlank() || it.fullName.lowercase().contains(q) || it.studentCode.lowercase().contains(q) || it.parentPhone.lowercase().contains(q)
                    }
                    items(filtered, key = { "s_${it.id}" }) { s ->
                        OwnerRecordRow(
                            title = s.fullName,
                            subtitle = "${s.studentCode} • ${s.className} • ${s.status}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.Student(s) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Student", tint = GoldDark)
                                    }
                                    IconButton(onClick = { onNavigate(AppRoutes.studentProfile(s.id)) }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = "Open Profile", tint = EmeraldDeep)
                                    }
                                    IconButton(onClick = { viewModel.archiveStudentByOwner(s) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Student", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Student to Trash?", "Move ${s.fullName} (${s.studentCode}) to Trash?") {
                                                viewModel.trashStudentByOwner(s)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Trash Student", tint = DangerRed)
                                    }
                                }
                            }
                        )
                    }
                }
                "TEACHERS" -> {
                    val filtered = teachers.filter {
                        q.isBlank() || it.fullName.lowercase().contains(q) || it.phone.lowercase().contains(q)
                    }
                    items(filtered, key = { "t_${it.id}" }) { t ->
                        OwnerRecordRow(
                            title = t.fullName,
                            subtitle = "${t.phone.ifBlank { t.email }} • ${t.assignedClassesSummary.ifBlank { t.qualifications }}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.Teacher(t) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Teacher", tint = GoldDark)
                                    }
                                    IconButton(onClick = { viewModel.archiveTeacherByOwner(t) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Teacher", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Teacher to Trash?", "Move teacher record ${t.fullName} to Trash?") {
                                                viewModel.trashTeacherByOwner(t)
                                            }
                                        }
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Trash Teacher", tint = DangerRed) }
                                }
                            }
                        )
                    }
                }
                "STAFF" -> {
                    val filtered = staff.filter {
                        q.isBlank() || it.fullName.lowercase().contains(q) || it.jobTitle.lowercase().contains(q)
                    }
                    items(filtered, key = { "st_${it.id}" }) { st ->
                        OwnerRecordRow(
                            title = st.fullName,
                            subtitle = "${st.jobTitle} • ${st.department} • ${st.phone}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.Staff(st) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Staff", tint = GoldDark)
                                    }
                                    IconButton(onClick = { viewModel.archiveStaffByOwner(st) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Staff", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Staff to Trash?", "Move staff record ${st.fullName} to Trash?") {
                                                viewModel.trashStaffByOwner(st)
                                            }
                                        }
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Trash Staff", tint = DangerRed) }
                                }
                            }
                        )
                    }
                }
                "POSTS" -> {
                    val filtered = posts.filter {
                        q.isBlank() || it.title.lowercase().contains(q) || it.caption.lowercase().contains(q) || it.authorName.lowercase().contains(q)
                    }
                    items(filtered, key = { "p_${it.id}" }) { p ->
                        OwnerRecordRow(
                            title = p.title.ifBlank { p.postType },
                            subtitle = "${p.postType} • ${p.authorName} • ${p.createdDateLabel}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.Post(p) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Post", tint = GoldDark)
                                    }
                                    IconButton(onClick = { viewModel.archivePostByOwner(p) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Post", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Post to Trash?", "Move '${p.title.ifBlank { p.postType }}' to Trash?") {
                                                viewModel.trashPostByOwner(p)
                                            }
                                        }
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Trash Post", tint = DangerRed) }
                                }
                            }
                        )
                    }
                }
                "ANNOUNCE" -> {
                    val filtered = announcements.filter {
                        q.isBlank() || it.title.lowercase().contains(q) || it.body.lowercase().contains(q)
                    }
                    items(filtered, key = { "a_${it.id}" }) { a ->
                        OwnerRecordRow(
                            title = a.title,
                            subtitle = "${a.category} • ${a.publishedDateLabel}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.Announcement(a) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Notice", tint = GoldDark)
                                    }
                                    IconButton(onClick = { viewModel.archiveAnnouncementByOwner(a) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Notice", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Announcement to Trash?", "Move '${a.title}' to Trash?") {
                                                viewModel.trashAnnouncementByOwner(a)
                                            }
                                        }
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Trash Announcement", tint = DangerRed) }
                                }
                            }
                        )
                    }
                }
                "CLASSES" -> {
                    items(classes.filter { q.isBlank() || it.name.lowercase().contains(q) }, key = { "c_${it.id}" }) { c ->
                        OwnerRecordRow(
                            title = c.name,
                            subtitle = "${c.levelName} • Teacher: ${c.teacherName}",
                            trailing = {
                                Row {
                                    IconButton(onClick = { editTarget = OwnerEditTarget.SchoolClass(c) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Class", tint = GoldDark)
                                    }
                                    IconButton(onClick = { viewModel.archiveClassByOwner(c) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive Class", tint = GoldDark)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRequestConfirm("Move Class to Trash?", "Move class ${c.name} to Trash?") {
                                                viewModel.trashClassByOwner(c)
                                            }
                                        }
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Trash Class", tint = DangerRed) }
                                }
                            }
                        )
                    }
                }
                "SUBJECTS" -> {
                    items(subjects.filter { q.isBlank() || it.name.lowercase().contains(q) }, key = { "sb_${it.id}" }) { sb ->
                        OwnerRecordRow(
                            title = sb.name,
                            subtitle = "${sb.code} • ${sb.className}",
                            trailing = {
                                IconButton(
                                    onClick = {
                                        onRequestConfirm("Delete Subject?", "Delete subject ${sb.name}?") {
                                            viewModel.ownerDeleteSubject(sb)
                                        }
                                    }
                                ) { Icon(Icons.Default.Delete, contentDescription = "Delete Subject", tint = DangerRed) }
                            }
                        )
                    }
                }
                "CALENDAR" -> {
                    items(calendarEvents.filter { q.isBlank() || it.title.lowercase().contains(q) }, key = { "ev_${it.id}" }) { ev ->
                        OwnerRecordRow(
                            title = ev.title,
                            subtitle = "${ev.dateLabel} • ${ev.eventType}",
                            trailing = {
                                IconButton(
                                    onClick = {
                                        onRequestConfirm("Delete Event?", "Delete calendar event '${ev.title}'?") {
                                            viewModel.deleteCalendarEvent(ev)
                                        }
                                    }
                                ) { Icon(Icons.Default.Delete, contentDescription = "Delete Event", tint = DangerRed) }
                            }
                        )
                    }
                }
                "TIMETABLE" -> {
                    items(timetable.filter { q.isBlank() || it.sessionTitle.lowercase().contains(q) || it.dayGroup.lowercase().contains(q) }, key = { "tt_${it.id}" }) { tt ->
                        OwnerRecordRow(
                            title = tt.sessionTitle,
                            subtitle = "${tt.dayGroup} • ${tt.startTime}–${tt.endTime}",
                            trailing = {
                                IconButton(
                                    onClick = {
                                        onRequestConfirm("Delete Slot?", "Delete timetable slot '${tt.sessionTitle}'?") {
                                            viewModel.deleteTimetableSlot(tt)
                                        }
                                    }
                                ) { Icon(Icons.Default.Delete, contentDescription = "Delete Timetable Slot", tint = DangerRed) }
                            }
                        )
                    }
                }
            }
        }
    }

    managedDeviceUser?.let { target ->
        OwnerUserDeviceManagerDialog(
            user = target,
            viewModel = viewModel,
            language = language,
            onDismiss = { managedDeviceUser = null }
        )
    }

    editTarget?.let { target ->
        OwnerEditRecordDialog(
            target = target,
            viewModel = viewModel,
            onDismiss = { editTarget = null }
        )
    }
}

@Composable
private fun OwnerRecordRow(
    title: String,
    subtitle: String,
    badge: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val colors = rememberDhFeedColors()
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = colors.titleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                badge?.invoke()
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                trailing()
            }
        }
    }
}

@Composable
internal fun OwnerBulkWipeTab(
    viewModel: SchoolViewModel,
    language: AppLanguage,
    onRequestWipe: (OwnerBulkWipeTarget) -> Unit,
    onRequestConfirm: (String, String, () -> Unit) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Safe Master Actions
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.5.dp, EmeraldDeep)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Ayyukan Gaggawa (Masu Aminci)"
                        AppLanguage.ARABIC -> "إجراءات سريعة آمنة"
                        AppLanguage.ENGLISH -> "Safe Master Actions"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        onRequestConfirm("Approve ALL Users?", "Approve and activate all pending/inactive users locally and in Cloud?") {
                            viewModel.ownerApproveAllPendingUsers()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_bulk_approve_all_btn")
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Approve & Activate ALL Pending Users")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.pushWorkspaceToCloudByOwner() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Push → Cloud", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { viewModel.pullAndMergeCloudWorkspaceByOwner() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Merge ← Cloud", fontSize = 12.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onRequestConfirm("Unlock ALL Devices?", "Clear bound device locks for ALL users (including Owner)?") {
                                viewModel.resetAllUsersFromAllDevices()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Unlock Devices", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { viewModel.repairOfficialDefaultsByOwner() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Repair Defaults", fontSize = 12.sp) }
                }
            }
        }

        // Danger Zone: Bulk Wipe Cards
        Text(
            when (language) {
                AppLanguage.HAUSA -> "Yankin Goge Bayanai Gaba Ɗaya (Owner Kaɗai)"
                AppLanguage.ARABIC -> "منطقة الحذف الجماعي (للمالك فقط)"
                AppLanguage.ENGLISH -> "Bulk Wipe Danger Zone (Owner Only)"
            },
            style = MaterialTheme.typography.titleMedium,
            color = DangerRed,
            fontWeight = FontWeight.Bold
        )
        OwnerBulkWipeTarget.entries.forEach { target ->
            val isFactory = target == OwnerBulkWipeTarget.FACTORY_KEEP_OWNER
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isFactory) DangerRed.copy(alpha = 0.08f) else PureWhite
                ),
                border = BorderStroke(if (isFactory) 2.dp else 1.dp, if (target.isCatastrophic) DangerRed.copy(alpha = 0.65f) else BorderWarm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (language == AppLanguage.HAUSA) target.labelHa else target.labelEn,
                            fontWeight = FontWeight.Bold,
                            color = if (isFactory) DangerRed else InkPrimary
                        )
                        Text(
                            if (target.isCatastrophic) "Requires typing DELETE to confirm" else "Single confirmation dialog",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                    Button(
                        onClick = { onRequestWipe(target) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (target.isCatastrophic) DangerRed else GoldDark),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("owner_wipe_${target.name.lowercase()}")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wipe", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
