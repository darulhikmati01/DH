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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnnouncementEntity
import com.example.data.model.CommunityPostEntity
import com.example.data.model.SchoolClassEntity
import com.example.data.model.StaffEntity
import com.example.data.model.StudentEntity
import com.example.data.model.TeacherEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.OwnerArchiveRecord
import com.example.data.repository.OwnerManagedEntityType
import com.example.data.repository.OwnerTrashRecord
import com.example.data.repository.OwnerUserLifecycle
import com.example.ui.SchoolViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface OwnerEditTarget {
    data class User(val value: UserAccountEntity) : OwnerEditTarget
    data class Student(val value: StudentEntity) : OwnerEditTarget
    data class Teacher(val value: TeacherEntity) : OwnerEditTarget
    data class Staff(val value: StaffEntity) : OwnerEditTarget
    data class SchoolClass(val value: SchoolClassEntity) : OwnerEditTarget
    data class Post(val value: CommunityPostEntity) : OwnerEditTarget
    data class Announcement(val value: AnnouncementEntity) : OwnerEditTarget
    data class ArchiveItem(val value: OwnerArchiveRecord) : OwnerEditTarget
}

@Composable
internal fun OwnerDirectorRestoreBanner(
    language: AppLanguage,
    isMissing: Boolean,
    isRevoked: Boolean,
    effectiveState: OwnerUserLifecycle,
    onRestoreNow: (String) -> Unit
) {
    val colors = rememberDhFeedColors()
    var showPasswordDialog by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.softEmeraldSurface,
        border = BorderStroke(1.5.dp, GoldAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_restore_director_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = GoldDark
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Mayar da DH-D001 (DIRECTOR)"
                            AppLanguage.ARABIC -> "استعادة حساب DH-D001 (المدير)"
                            AppLanguage.ENGLISH -> "Restore DH-D001 (DIRECTOR)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.titleText,
                        fontWeight = FontWeight.Bold
                    )
                    val reason = when {
                        isMissing -> "Missing from active users"
                        isRevoked -> "Revoked in security registry"
                        else -> "Status: ${effectiveState.labelEn}"
                    }
                    Text(
                        text = "$reason • Clears stale revocation & enables fresh device binding",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onRestoreNow("") },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("owner_restore_director_now_btn")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Mayar Yanzu"
                            AppLanguage.ARABIC -> "استعادة الآن"
                            AppLanguage.ENGLISH -> "Restore Now"
                        },
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = { showPasswordDialog = true },
                    border = BorderStroke(1.dp, GoldDark),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("owner_restore_director_with_pass_btn")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Sabon Pass"
                            AppLanguage.ARABIC -> "كلمة مرور"
                            AppLanguage.ENGLISH -> "New Pass"
                        },
                        color = GoldDark,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Restore DH-D001 & Re-issue Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a new password (min 6 characters) to store a fresh salted PBKDF2 verifier for DH-D001 (DIRECTOR).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("restore_director_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newPassword.trim().length >= 6,
                    onClick = {
                        val p = newPassword.trim()
                        newPassword = ""
                        showPasswordDialog = false
                        onRestoreNow(p)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("restore_director_password_confirm")
                ) {
                    Text("Restore & Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPasswordDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun OwnerLifecycleBadge(state: OwnerUserLifecycle, language: AppLanguage) {
    val label = when (language) {
        AppLanguage.HAUSA -> state.labelHa
        AppLanguage.ARABIC -> state.labelAr
        AppLanguage.ENGLISH -> state.labelEn
    }
    val (bg, fg) = when (state) {
        OwnerUserLifecycle.ACTIVE -> EmeraldMedium.copy(alpha = 0.14f) to EmeraldDeep
        OwnerUserLifecycle.BLOCKED -> DangerRed.copy(alpha = 0.14f) to DangerRed
        OwnerUserLifecycle.ARCHIVED -> GoldAccent.copy(alpha = 0.22f) to GoldDark
        OwnerUserLifecycle.TRASHED -> DangerRed.copy(alpha = 0.20f) to DangerRed
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label.uppercase(Locale.US),
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OwnerArchivedTab(
    viewModel: SchoolViewModel,
    language: AppLanguage,
    onRequestConfirm: (String, String, () -> Unit) -> Unit
) {
    val colors = rememberDhFeedColors()
    val archived by viewModel.ownerArchiveRecords.collectAsStateWithLifecycle()
    var filterType by remember { mutableStateOf("ALL") }
    var query by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf<OwnerEditTarget?>(null) }

    val q = query.trim().lowercase(Locale.US)
    val filtered = remember(archived, filterType, q) {
        archived.filter { rec ->
            (filterType == "ALL" || rec.entityType == filterType) &&
                (q.isBlank() || rec.title.lowercase(Locale.US).contains(q) || rec.subtitle.lowercase(Locale.US).contains(q))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Nema cikin Ajiya (Archive)..."
                            AppLanguage.ARABIC -> "ابحث في الأرشيف..."
                            AppLanguage.ENGLISH -> "Search archived records..."
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("owner_archive_search")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val chips = listOf("ALL" to "All (${archived.size})") +
                    OwnerManagedEntityType.entries.map { t ->
                        t.name to "${t.label} (${archived.count { it.entityType == t.name }})"
                    }
                chips.forEach { (key, label) ->
                    FilterChip(
                        selected = filterType == key,
                        onClick = { filterType = key },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Babu bayani da aka ajiye a Archive tukuna."
                        AppLanguage.ARABIC -> "لا توجد سجلات مؤرشفة حالياً."
                        AppLanguage.ENGLISH -> "No archived records yet."
                    },
                    color = colors.mutedText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.archiveId }) { rec ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldAccent.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        rec.entityType,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    rec.title,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.titleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "${rec.subtitle} • ${formatOwnerDate(rec.archivedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { editTarget = OwnerEditTarget.ArchiveItem(rec) },
                                    modifier = Modifier.testTag("owner_archive_edit_${rec.archiveId}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Archived Record", tint = GoldDark)
                                }
                                Button(
                                    onClick = { viewModel.unarchiveRecordByOwner(rec.archiveId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_archive_restore_${rec.archiveId}")
                                ) {
                                    Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRequestConfirm(
                                            "Move to Trash?",
                                            "Move archived ${rec.entityType} '${rec.title}' to Trash?"
                                        ) {
                                            viewModel.moveArchiveToTrashByOwner(rec.archiveId)
                                        }
                                    },
                                    border = BorderStroke(1.dp, DangerRed),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_archive_trash_${rec.archiveId}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = DangerRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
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
internal fun OwnerTrashTab(
    viewModel: SchoolViewModel,
    language: AppLanguage,
    onRequestConfirm: (String, String, () -> Unit) -> Unit
) {
    val colors = rememberDhFeedColors()
    val trash by viewModel.ownerTrashRecords.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = colors.cardSurface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = DangerRed)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Kwandon Shara (${trash.size})"
                            AppLanguage.ARABIC -> "سلة المهملات (${trash.size})"
                            AppLanguage.ENGLISH -> "Trash Bin (${trash.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.titleText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Maido da bayanan da aka goge ko goge su har abada"
                            AppLanguage.ARABIC -> "استعد العناصر المحذوفة أو أفرغ السلة نهائياً"
                            AppLanguage.ENGLISH -> "Restore soft-deleted records or permanently empty Trash"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }
                Button(
                    enabled = trash.isNotEmpty(),
                    onClick = {
                        onRequestConfirm(
                            "Empty Trash Permanently?",
                            "This will permanently erase all ${trash.size} record(s) from the Trash bin. This cannot be undone."
                        ) {
                            viewModel.emptyTrashByOwner()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("owner_empty_trash_btn")
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Fitar Duka"
                            AppLanguage.ARABIC -> "إفراغ السلة"
                            AppLanguage.ENGLISH -> "Empty Trash"
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (trash.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Kwandon shara ba komai a ciki."
                        AppLanguage.ARABIC -> "سلة المهملات فارغة."
                        AppLanguage.ENGLISH -> "Trash bin is empty."
                    },
                    color = colors.mutedText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(trash, key = { it.trashId }) { rec ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DangerRed.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        rec.entityType,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DangerRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    rec.title,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.titleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "${rec.subtitle} • Deleted ${formatOwnerDate(rec.deletedAt)}${if (rec.deletedBy.isNotBlank()) " by ${rec.deletedBy}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.restoreTrashRecordByOwner(rec.trashId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_trash_restore_${rec.trashId}")
                                ) {
                                    Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRequestConfirm(
                                            "Delete Forever?",
                                            "Permanently delete '${rec.title}' from Trash? It cannot be restored afterward."
                                        ) {
                                            viewModel.permanentDeleteTrashRecordByOwner(rec.trashId)
                                        }
                                    },
                                    border = BorderStroke(1.dp, DangerRed),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_trash_delete_${rec.trashId}")
                                ) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete Forever", tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete", color = DangerRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerEditRecordDialog(
    target: OwnerEditTarget,
    viewModel: SchoolViewModel,
    onDismiss: () -> Unit
) {
    when (target) {
        is OwnerEditTarget.User -> {
            val u = target.value
            var fullName by remember(u.id) { mutableStateOf(u.fullName) }
            var email by remember(u.id) { mutableStateOf(u.email) }
            var phone by remember(u.id) { mutableStateOf(u.phone) }
            var department by remember(u.id) { mutableStateOf(u.classOrDepartment) }
            var role by remember(u.id) {
                mutableStateOf(UserRole.entries.firstOrNull { it.name == u.role } ?: UserRole.STUDENT)
            }
            var newPassword by remember(u.id) { mutableStateOf("") }
            var clearDeviceLock by remember(u.id) { mutableStateOf(false) }
            var roleExpanded by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit User • ${u.schoolIdNo.ifBlank { u.email }}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, enabled = !u.isSingleOwnerAccount(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Class / Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (!u.isSingleOwnerAccount()) {
                            Box {
                                OutlinedButton(onClick = { roleExpanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Role: ${role.name}")
                                }
                                DropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                                    UserRole.entries.filter { it != UserRole.SUPER_ADMIN }.forEach { r ->
                                        DropdownMenuItem(text = { Text(r.name) }, onClick = { role = r; roleExpanded = false })
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("Re-issue Password (optional, min 6)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = clearDeviceLock, onCheckedChange = { clearDeviceLock = it })
                                Text("Clear bound device lock & unrevoke", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = fullName.isNotBlank() && (newPassword.isBlank() || newPassword.trim().length >= 6),
                        onClick = {
                            viewModel.editUserByOwner(u, fullName, email, phone, role, department, newPassword, clearDeviceLock)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("owner_edit_user_save_btn")
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                }
            )
        }
        is OwnerEditTarget.Student -> {
            val s = target.value
            var name by remember(s.id) { mutableStateOf(s.fullName) }
            var parent by remember(s.id) { mutableStateOf(s.parentName) }
            var phone by remember(s.id) { mutableStateOf(s.parentPhone) }
            var cls by remember(s.id) { mutableStateOf(s.className) }
            var status by remember(s.id) { mutableStateOf(s.status) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Student • ${s.studentCode}") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = parent, onValueChange = { parent = it }, label = { Text("Parent Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Parent Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editStudentByOwner(s, name, parent, phone, cls, status); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.Teacher -> {
            val t = target.value
            var name by remember(t.id) { mutableStateOf(t.fullName) }
            var phone by remember(t.id) { mutableStateOf(t.phone) }
            var email by remember(t.id) { mutableStateOf(t.email) }
            var quals by remember(t.id) { mutableStateOf(t.qualifications) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Teacher") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = quals, onValueChange = { quals = it }, label = { Text("Qualifications") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editTeacherByOwner(t, name, phone, email, quals); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.Staff -> {
            val st = target.value
            var name by remember(st.id) { mutableStateOf(st.fullName) }
            var job by remember(st.id) { mutableStateOf(st.jobTitle) }
            var dept by remember(st.id) { mutableStateOf(st.department) }
            var phone by remember(st.id) { mutableStateOf(st.phone) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Staff") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = job, onValueChange = { job = it }, label = { Text("Job Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editStaffByOwner(st, name, job, dept, phone); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.SchoolClass -> {
            val c = target.value
            var name by remember(c.id) { mutableStateOf(c.name) }
            var level by remember(c.id) { mutableStateOf(c.levelName) }
            var teacher by remember(c.id) { mutableStateOf(c.teacherName) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Class") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Class Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Level") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editClassByOwner(c, name, level, teacher); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.Post -> {
            val p = target.value
            var title by remember(p.id) { mutableStateOf(p.title) }
            var caption by remember(p.id) { mutableStateOf(p.caption) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Post") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editPostByOwner(p, title, caption); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.Announcement -> {
            val a = target.value
            var title by remember(a.id) { mutableStateOf(a.title) }
            var body by remember(a.id) { mutableStateOf(a.body) }
            var category by remember(a.id) { mutableStateOf(a.category) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Announcement") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editAnnouncementByOwner(a, title, body, category); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
        is OwnerEditTarget.ArchiveItem -> {
            val r = target.value
            var title by remember(r.archiveId) { mutableStateOf(r.title) }
            var subtitle by remember(r.archiveId) { mutableStateOf(r.subtitle) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Archived ${r.entityType}") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.editArchiveRecordByOwner(r.archiveId, title, subtitle); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep), modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
            )
        }
    }
}

private fun formatOwnerDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))
}
