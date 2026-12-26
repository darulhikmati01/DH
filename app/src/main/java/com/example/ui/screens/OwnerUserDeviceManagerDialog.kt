package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.UserAccountEntity
import com.example.data.repository.UserDevicePolicyHelper
import com.example.ui.SchoolViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OwnerUserDeviceManagerDialog(
    user: UserAccountEntity,
    viewModel: SchoolViewModel,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val allDevices by viewModel.approvedDevices.collectAsStateWithLifecycle()
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val deviceMetadataMap by viewModel.deviceMetadataMap.collectAsStateWithLifecycle()
    val liveUser = allUsers.find { it.id == user.id } ?: user
    val userKey = liveUser.schoolIdNo.ifBlank { liveUser.email }
    val userDevices = remember(allDevices, userKey) {
        allDevices.filter {
            userKey.isNotBlank() && it.assignedUserId.equals(userKey, ignoreCase = true)
        }.sortedByDescending { it.createdAt }
    }
    val activeCount = userDevices.count { it.isApproved && !it.isRevoked }
    val currentMax = remember(liveUser.boundDeviceId) {
        UserDevicePolicyHelper.parseMaxDevices(liveUser.boundDeviceId)
    }
    var selectedMax by remember(liveUser.id, currentMax) { mutableIntStateOf(currentMax) }
    var generatedCode by remember(liveUser.id) { mutableStateOf<String?>(null) }
    var statusMessage by remember(liveUser.id) { mutableStateOf<String?>(null) }
    var confirmLostAll by remember { mutableStateOf(false) }
    var confirmReleaseId by remember { mutableStateOf(false) }
    val canReleaseId = !liveUser.isSingleOwnerAccount() &&
        liveUser.schoolIdNo.isNotBlank() &&
        !liveUser.schoolIdNo.startsWith("RELEASED_", ignoreCase = true)

    val titleText = when (language) {
        AppLanguage.HAUSA -> "Sarrafa Na'urori (Devices)"
        AppLanguage.ARABIC -> "إدارة أجهزة المستخدم"
        AppLanguage.ENGLISH -> "Manage User Devices"
    }
    val multiTitle = when (language) {
        AppLanguage.HAUSA -> "Yawan Na'urori (Multiple Devices)"
        AppLanguage.ARABIC -> "الحد الأقصى للأجهزة"
        AppLanguage.ENGLISH -> "Allowed Devices Limit (1–5)"
    }
    val applyLimitText = when (language) {
        AppLanguage.HAUSA -> "Aiwatar da Iyakar Na'urori"
        AppLanguage.ARABIC -> "حفظ الحد الأقصى"
        AppLanguage.ENGLISH -> "Apply Device Limit"
    }
    val lostBtnText = when (language) {
        AppLanguage.HAUSA -> "Waya Ta Ɓace (Toshe & Buɗe)"
        AppLanguage.ARABIC -> "جهاز مفقود (حظر وإلغاء الربط)"
        AppLanguage.ENGLISH -> "Lost Device (Block & Unlock)"
    }
    val changeBtnText = when (language) {
        AppLanguage.HAUSA -> "Canja Waya (Code Na Lambobi 6)"
        AppLanguage.ARABIC -> "تغيير الجهاز (رمز من 6 أرقام)"
        AppLanguage.ENGLISH -> "Change Device (Generate Code)"
    }
    val closeText = when (language) {
        AppLanguage.HAUSA -> "Rufe"
        AppLanguage.ARABIC -> "إغلاق"
        AppLanguage.ENGLISH -> "Close"
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, EmeraldDeep.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .testTag("owner_user_device_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${liveUser.fullName} • ${userKey.ifBlank { liveUser.role }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("owner_user_device_close")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = closeText, tint = InkMuted)
                    }
                }

                // Current policy badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBackground,
                    border = BorderStroke(1.dp, BorderWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when {
                                UserDevicePolicyHelper.isMultiDevicePolicy(liveUser.boundDeviceId) ->
                                    when (language) {
                                        AppLanguage.HAUSA -> "Manufa: Na'urori da yawa (har zuwa $currentMax)"
                                        AppLanguage.ARABIC -> "السياسة: أجهزة متعددة (حتى $currentMax)"
                                        AppLanguage.ENGLISH -> "Policy: Multiple devices allowed (up to $currentMax)"
                                    }
                                liveUser.boundDeviceId.isNotBlank() ->
                                    when (language) {
                                        AppLanguage.HAUSA -> "Manufa: Na'ura 1 an kulle (${liveUser.boundDeviceId.take(16)})"
                                        AppLanguage.ARABIC -> "السياسة: جهاز واحد مرتبط"
                                        AppLanguage.ENGLISH -> "Policy: Single device locked (${liveUser.boundDeviceId.take(16)})"
                                    }
                                else ->
                                    when (language) {
                                        AppLanguage.HAUSA -> "Manufa: Na'ura 1 (babu wadda aka ɗaura tukuna)"
                                        AppLanguage.ARABIC -> "السياسة: جهاز واحد (غير مرتبط حالياً)"
                                        AppLanguage.ENGLISH -> "Policy: Single device (unbound — ready to sign in)"
                                    }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Active: $activeCount / $currentMax • Tracked records: ${userDevices.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldDeep.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!generatedCode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GoldDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_user_change_code_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Lambar Canja Waya (Sau 1 kawai)"
                                    AppLanguage.ARABIC -> "رمز تغيير الجهاز (لمرة واحدة)"
                                    AppLanguage.ENGLISH -> "One-Time Device Change Code"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = generatedCode.orEmpty(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                                letterSpacing = 4.sp
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "An buɗe asusun domin sabuwar waya ta shiga. Ana adana hash kaɗai."
                                    AppLanguage.ARABIC -> "تم فك الربط لدخول الجهاز الجديد. يُحفظ التجزئة فقط."
                                    AppLanguage.ENGLISH -> "Account unlocked for Phone 2. Only a salted hash is stored in logs."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderWarm)

                // 1. Multiple devices selector (1..5)
                Text(
                    text = multiTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (UserDevicePolicyHelper.MIN_DEVICES..UserDevicePolicyHelper.MAX_DEVICES).forEach { count ->
                        FilterChip(
                            selected = selectedMax == count,
                            onClick = { selectedMax = count },
                            label = { Text("$count", fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("owner_device_limit_chip_$count")
                        )
                    }
                }
                Button(
                    onClick = {
                        viewModel.ownerSetUserDeviceLimit(liveUser, selectedMax) { res ->
                            res.onSuccess {
                                statusMessage = "Allowed devices updated to $selectedMax ✓"
                            }.onFailure {
                                statusMessage = it.message ?: "Failed to update limit."
                            }
                        }
                    },
                    enabled = selectedMax != currentMax,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("owner_device_apply_limit_btn")
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(applyLimitText)
                }

                HorizontalDivider(color = BorderWarm)

                // 2. Lost Device & Change Device actions
                Button(
                    onClick = {
                        viewModel.ownerGenerateUserDeviceChange(liveUser) { res ->
                            res.onSuccess { code ->
                                generatedCode = code
                                statusMessage = "Device change authorized & unlocked ✓"
                            }.onFailure {
                                statusMessage = it.message ?: "Failed to generate code."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("owner_device_change_btn")
                ) {
                    Icon(Icons.Default.PhonelinkSetup, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(changeBtnText)
                }

                OutlinedButton(
                    onClick = { confirmLostAll = true },
                    border = BorderStroke(1.dp, DangerRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("owner_device_lost_btn")
                ) {
                    Icon(Icons.Default.PhonelinkErase, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(lostBtnText)
                }

                if (canReleaseId) {
                    OutlinedButton(
                        onClick = { confirmReleaseId = true },
                        border = BorderStroke(1.dp, GoldDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("owner_release_school_id_btn")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Saki Lambar ID (${liveUser.schoolIdNo})"
                                AppLanguage.ARABIC -> "تحرير المعرف لإعادة الإصدار (${liveUser.schoolIdNo})"
                                AppLanguage.ENGLISH -> "Release School ID (${liveUser.schoolIdNo})"
                            }
                        )
                    }
                }

                HorizontalDivider(color = BorderWarm)

                // 3. Individual tracked devices list
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Na'urorin da aka gani (${userDevices.size})"
                        AppLanguage.ARABIC -> "الأجهزة المسجلة (${userDevices.size})"
                        AppLanguage.ENGLISH -> "Tracked Devices (${userDevices.size})"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                if (userDevices.isEmpty()) {
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Babu na'ura da ta shiga wannan asusun tukuna."
                            AppLanguage.ARABIC -> "لا توجد أجهزة مسجلة لهذا الحساب بعد."
                            AppLanguage.ENGLISH -> "No devices have signed in with this account yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                } else {
                    userDevices.forEach { dev ->
                        UserDeviceRow(
                            device = dev,
                            metadata = deviceMetadataMap[dev.deviceId],
                            onApprove = {
                                viewModel.unblockDeviceByOwner(dev.deviceId) { msg ->
                                    statusMessage = msg
                                }
                            },
                            onRevokeLost = {
                                viewModel.blockDeviceByOwner(dev.deviceId, liveUser) { msg ->
                                    statusMessage = msg
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmLostAll) {
        AlertDialog(
            onDismissRequest = { confirmLostAll = false },
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Toshe Na'urar da Ta Ɓace?"
                        AppLanguage.ARABIC -> "حظر الجهاز المفقود؟"
                        AppLanguage.ENGLISH -> "Revoke Lost Device(s)?"
                    }
                )
            },
            text = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Za a toshe na'urar ${liveUser.fullName} da ta ɓace kuma a buɗe asusun domin sabuwar waya ta shiga."
                        AppLanguage.ARABIC -> "سيتم حظر الأجهزة النشطة للمستخدم ${liveUser.fullName} والسماح بتسجيل الدخول من جهاز بديل."
                        AppLanguage.ENGLISH -> "All currently bound device(s) for ${liveUser.fullName} will be revoked and blocked so a replacement phone can sign in."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmLostAll = false
                        viewModel.ownerReportUserLostDevice(liveUser, null) { res ->
                            res.onSuccess {
                                statusMessage = "Lost device(s) revoked & account unlocked ✓"
                            }.onFailure {
                                statusMessage = it.message ?: "Failed to revoke lost device."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("owner_device_lost_confirm_btn")
                ) {
                    Text("Revoke & Unlock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmLostAll = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Soke"
                            AppLanguage.ARABIC -> "إلغاء"
                            AppLanguage.ENGLISH -> "Cancel"
                        }
                    )
                }
            }
        )
    }

    if (confirmReleaseId) {
        AlertDialog(
            onDismissRequest = { confirmReleaseId = false },
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Saki Lambar ID ${liveUser.schoolIdNo}?"
                        AppLanguage.ARABIC -> "تحرير المعرف ${liveUser.schoolIdNo}؟"
                        AppLanguage.ENGLISH -> "Release School ID ${liveUser.schoolIdNo}?"
                    }
                )
            },
            text = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Za a toshe tsohon imel da na'urorin ${liveUser.fullName} har abada, sannan a saki lambar ${liveUser.schoolIdNo} domin ka ba wani sabon mutum tare da sabuwar kalmar sirri."
                        AppLanguage.ARABIC -> "سيتم حظر البريد الإلكتروني وأجهزة ${liveUser.fullName} نهائياً، مع تحرير المعرف ${liveUser.schoolIdNo} لمنحه لمستخدم جديد بكلمة مرور جديدة."
                        AppLanguage.ENGLISH -> "The old user's email and device(s) will remain permanently blocked while ${liveUser.schoolIdNo} becomes available to issue with a fresh password to a new person."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReleaseId = false
                        viewModel.ownerReleaseSchoolIdForReassignment(liveUser) { res ->
                            res.onSuccess { msg -> statusMessage = msg }
                                .onFailure { err -> statusMessage = err.message ?: "Failed to release ID." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("owner_release_school_id_confirm_btn")
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Saki ID"
                            AppLanguage.ARABIC -> "تحرير المعرف"
                            AppLanguage.ENGLISH -> "Release ID"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmReleaseId = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Soke"
                            AppLanguage.ARABIC -> "إلغاء"
                            AppLanguage.ENGLISH -> "Cancel"
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun UserDeviceRow(
    device: ApprovedDeviceEntity,
    metadata: com.example.data.repository.DeviceMetadataRecord?,
    onApprove: () -> Unit,
    onRevokeLost: () -> Unit
) {
    val maskedToken = remember(device.deviceId) {
        if (device.deviceId.length > 10) {
            "${device.deviceId.take(10)}…${device.deviceId.takeLast(4)}"
        } else {
            device.deviceId
        }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CreamBackground,
        border = BorderStroke(
            1.dp,
            if (device.isRevoked) DangerRed.copy(alpha = 0.45f) else BorderWarm
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_device_card_${device.deviceId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (device.isRevoked) Icons.Default.Block else Icons.Default.Smartphone,
                    contentDescription = null,
                    tint = if (device.isRevoked) DangerRed else EmeraldDeep
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = metadata?.deviceName?.takeIf { it.isNotBlank() }
                            ?: device.deviceName.ifBlank { device.deviceId.take(18) },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (device.isRevoked) "REVOKED / LOST" else if (device.isApproved) "APPROVED" else "PENDING"} • $maskedToken",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (device.isRevoked) DangerRed else EmeraldDeep,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (device.isRevoked || !device.isApproved) {
                    IconButton(
                        onClick = onApprove,
                        modifier = Modifier.testTag("owner_user_device_approve_${device.deviceId}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Approve Device", tint = EmeraldDeep)
                    }
                }
                if (!device.isRevoked) {
                    IconButton(
                        onClick = onRevokeLost,
                        modifier = Modifier.testTag("owner_user_device_revoke_${device.deviceId}")
                    ) {
                        Icon(Icons.Default.PhonelinkErase, contentDescription = "Reject or Revoke Device", tint = DangerRed)
                    }
                }
            }

            if (metadata != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderWarm.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val modelLine = listOf(metadata.manufacturer, metadata.model)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { device.deviceName }
                        Text(
                            text = "Model: $modelLine • ${metadata.platform}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary
                        )
                        if (metadata.osVersion.isNotBlank()) {
                            Text(
                                text = "OS: ${metadata.osVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        if (metadata.boardHardware.isNotBlank()) {
                            Text(
                                text = "Platform/HW: ${metadata.boardHardware}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (metadata.viewportInfo.isNotBlank()) {
                            Text(
                                text = "UI Viewport: ${metadata.viewportInfo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        val localeLine = listOfNotNull(
                            metadata.timeZoneId.takeIf { it.isNotBlank() }?.let { "TZ: $it" },
                            metadata.languageTag.takeIf { it.isNotBlank() }?.let { "Lang: $it" }
                        ).joinToString(" • ")
                        if (localeLine.isNotBlank()) {
                            Text(
                                text = localeLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }

            if (device.lastSeenLabel.isNotBlank()) {
                Text(
                    text = "Last seen: ${device.lastSeenLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
