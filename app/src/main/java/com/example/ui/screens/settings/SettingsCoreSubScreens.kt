package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExtendedSettingsPrefs
import com.example.data.local.NotificationPrefs
import com.example.data.model.ApprovedDeviceEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.repository.UserDevicePolicyHelper
import com.example.ui.SchoolViewModel
import com.example.ui.sound.DhVoiceCatalog
import com.example.ui.sound.IslamicSoundCue
import com.example.ui.components.UserDeviceOptionTabsCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.OwnerSecurityControlsCard
import com.example.ui.screens.PermissionsControlPanelCard
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PureWhite
import java.util.Locale

@Composable
fun AccountsCenterSubScreen(
    viewModel: SchoolViewModel,
    activeUser: UserAccountEntity?,
    role: UserRole?,
    isOwner: Boolean,
    allDevices: List<ApprovedDeviceEntity>,
    language: AppLanguage,
    onSignOutClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val myDevices = remember(allDevices, activeUser?.id) {
        if (activeUser == null) emptyList()
        else {
            val uid = activeUser.id.toString()
            allDevices.filter {
                (it.assignedUserId == uid || (activeUser.schoolIdNo.isNotBlank() && it.assignedUserId.equals(activeUser.schoolIdNo, ignoreCase = true))) && !it.isRevoked
            }
        }
    }
    val devicePolicyLabel = remember(activeUser?.boundDeviceId, myDevices.size) {
        val raw = activeUser?.boundDeviceId.orEmpty()
        when {
            UserDevicePolicyHelper.isMultiDevicePolicy(raw) -> {
                val limit = UserDevicePolicyHelper.parseMaxDevices(raw)
                "Multiple devices (up to $limit) • ${myDevices.count { it.isApproved }} active"
            }
            myDevices.isNotEmpty() -> "Single device (${myDevices.count { it.isApproved }} approved)"
            else -> "Managed by School Owner"
        }
    }

    val avatarsMap by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val currentAvatar = remember(avatarsMap, activeUser?.schoolIdNo, activeUser?.email, activeUser?.connectedGoogleEmail) {
        if (activeUser == null) "" else com.example.data.repository.UserAvatarCodec.lookupAvatar(
            avatarsMap = avatarsMap,
            schoolIdNo = activeUser.schoolIdNo,
            email = activeUser.email,
            connectedGoogleEmail = activeUser.connectedGoogleEmail
        )
    }
    val hasPendingDeactivation = remember(auditLogs, activeUser?.schoolIdNo, activeUser?.email) {
        val myKey = activeUser?.schoolIdNo?.ifBlank { activeUser.email }.orEmpty()
        if (myKey.isBlank()) false
        else com.example.data.repository.SchoolRepository.resolvePendingDeactivationRequests(auditLogs)
            .any { it.targetRef.equals(myKey, ignoreCase = true) }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editFullName by remember(activeUser?.id, activeUser?.fullName) { mutableStateOf(activeUser?.fullName.orEmpty()) }
    var editPhone by remember(activeUser?.id, activeUser?.phone) { mutableStateOf(activeUser?.phone.orEmpty()) }
    var editAvatarDataUrl by remember(activeUser?.id, currentAvatar) { mutableStateOf(currentAvatar) }
    var editProfileError by remember { mutableStateOf<String?>(null) }

    var showDeactivationDialog by remember { mutableStateOf(false) }
    var deactivationReason by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AccountsCenterTopCard(
            fullName = activeUser?.fullName.orEmpty(),
            schoolIdNo = activeUser?.schoolIdNo.orEmpty(),
            roleLabel = role?.let { strings.roleLabel(it) } ?: activeUser?.role.orEmpty(),
            isOwner = isOwner,
            language = language,
            avatarDataUrl = currentAvatar,
            onClick = {
                if (activeUser != null) {
                    editFullName = activeUser.fullName
                    editPhone = activeUser.phone
                    editAvatarDataUrl = currentAvatar
                    editProfileError = null
                    showEditProfileDialog = true
                }
            }
        )

        if (activeUser != null) {
            com.example.ui.components.InlineMandatoryPhotoPicker(
                avatarDataUrl = currentAvatar,
                fullName = activeUser.fullName,
                language = language,
                onAvatarEncoded = { encoded ->
                    viewModel.saveMandatoryUserAvatar(encoded, activeUser)
                }
            )
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Bayanan Asusu"
                AppLanguage.ARABIC -> "بيانات الحساب"
                AppLanguage.ENGLISH -> "Profile & Identity"
            }
        ) {
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Suna"
                    AppLanguage.ARABIC -> "الاسم الكامل"
                    AppLanguage.ENGLISH -> "Full Name"
                },
                value = activeUser?.fullName.orEmpty()
            )
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Lambar ID ta Makaranta"
                    AppLanguage.ARABIC -> "الرقم المدرسي"
                    AppLanguage.ENGLISH -> "School ID"
                },
                value = activeUser?.schoolIdNo.orEmpty()
            )
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Matsayi"
                    AppLanguage.ARABIC -> "الدور"
                    AppLanguage.ENGLISH -> "Role"
                },
                value = role?.let { strings.roleLabel(it) } ?: activeUser?.role.orEmpty()
            )
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Imel"
                    AppLanguage.ARABIC -> "البريد الإلكتروني"
                    AppLanguage.ENGLISH -> "Email"
                },
                value = activeUser?.email.orEmpty().ifBlank { "—" }
            )
            SettingsInfoRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Lambar Waya"
                    AppLanguage.ARABIC -> "رقم الهاتف"
                    AppLanguage.ENGLISH -> "Phone"
                },
                value = activeUser?.phone.orEmpty().ifBlank { "—" },
                showDivider = false
            )
        }

        // User-Selectable Device Options (1. Change device, 2. Lose device, 3. Multiple device)
        UserDeviceOptionTabsCard(
            viewModel = viewModel,
            language = language,
            prefilledSchoolId = activeUser?.schoolIdNo.orEmpty()
        )

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Na'urori da Zaman Shiga"
                AppLanguage.ARABIC -> "الأجهزة وجلسات الدخول"
                AppLanguage.ENGLISH -> "Active Login Sessions & Devices"
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Devices, contentDescription = null, tint = EmeraldDeep)
                Column(modifier = Modifier.weight(1f)) {
                    Text(devicePolicyLabel, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Ana buƙatar shiga da School ID da Kalmar Sirri duk lokacin da aka buɗe DH 01."
                            AppLanguage.ARABIC -> "يلزم تسجيل الدخول بالرقم المدرسي وكلمة المرور في كل فتح للتطبيق."
                            AppLanguage.ENGLISH -> "Fresh School ID & Password authentication is required on every launch."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            if (myDevices.isNotEmpty()) {
                HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
                myDevices.take(5).forEachIndexed { idx, device ->
                    SettingsInfoRow(
                        label = device.deviceName.ifBlank { "Android Device" },
                        value = if (device.isApproved) "Active ✓" else "Pending",
                        showDivider = idx < myDevices.take(5).lastIndex
                    )
                }
            }
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Kalmar Sirri da Rufe Asusu"
                AppLanguage.ARABIC -> "كلمة المرور وإدارة الحساب"
                AppLanguage.ENGLISH -> "Password & Account Actions"
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Domin tsaron makaranta, Owner (@Darul Hikam 01) kaɗai ke iya canza kalmar sirri, kashewa, ko cire asusu daga DH 01."
                        AppLanguage.ARABIC -> "لحماية المدرسة، المالك (@Darul Hikam 01) وحده يمكنه تغيير كلمات المرور أو تعطيل الحسابات أو حذفها."
                        AppLanguage.ENGLISH -> "For school security, only the School Owner (@Darul Hikam 01) can reset passwords, deactivate, or remove accounts."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                if (!isOwner && activeUser != null) {
                    if (hasPendingDeactivation) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldLight.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.fillMaxWidth().testTag("settings_deactivation_pending_banner")
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Buƙatar rufe asusunka tana jiran amincewar @Darul Hikam 01."
                                    AppLanguage.ARABIC -> "طلب تعطيل حسابك بانتظار موافقة @Darul Hikam 01."
                                    AppLanguage.ENGLISH -> "Your account deactivation request is pending review by @Darul Hikam 01."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                deactivationReason = ""
                                showDeactivationDialog = true
                            },
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_request_deactivation_btn")
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Nemi Rufe Asusu (Deactivation)"
                                    AppLanguage.ARABIC -> "طلب تعطيل الحساب"
                                    AppLanguage.ENGLISH -> "Request Account Deactivation"
                                },
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Button(
                    onClick = onSignOutClick,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOutLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showEditProfileDialog && activeUser != null) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            modifier = Modifier.testTag("accounts_edit_profile_dialog"),
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Gyara Profile da Hoto"
                        AppLanguage.ARABIC -> "تعديل الملف الشخصي والصورة"
                        AppLanguage.ENGLISH -> "Edit Profile & Avatar"
                    },
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.components.InlineMandatoryPhotoPicker(
                        avatarDataUrl = editAvatarDataUrl,
                        fullName = editFullName.ifBlank { activeUser.fullName },
                        language = language,
                        onAvatarEncoded = { encoded ->
                            editAvatarDataUrl = encoded
                            editProfileError = null
                        }
                    )
                    OutlinedTextField(
                        value = editFullName,
                        onValueChange = { editFullName = it; editProfileError = null },
                        label = { Text(if (language == AppLanguage.HAUSA) "Cikakken Suna" else "Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("accounts_edit_name_input")
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text(if (language == AppLanguage.HAUSA) "Lambar Waya" else "Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("accounts_edit_phone_input")
                    )
                    if (!editProfileError.isNullOrBlank()) {
                        Text(
                            text = editProfileError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOwnProfileDetails(
                            fullName = editFullName,
                            phone = editPhone,
                            avatarDataUrl = editAvatarDataUrl
                        ) { res ->
                            if (res.isSuccess) {
                                showEditProfileDialog = false
                            } else {
                                editProfileError = res.exceptionOrNull()?.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("accounts_edit_profile_save_btn")
                ) {
                    Text(if (language == AppLanguage.HAUSA) "Adana" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditProfileDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (language == AppLanguage.HAUSA) "Soke" else "Cancel")
                }
            }
        )
    }

    if (showDeactivationDialog && activeUser != null) {
        AlertDialog(
            onDismissRequest = { showDeactivationDialog = false },
            modifier = Modifier.testTag("deactivation_request_dialog"),
            title = {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Nemi Rufe Asusu"
                        AppLanguage.ARABIC -> "طلب تعطيل الحساب"
                        AppLanguage.ENGLISH -> "Request Account Deactivation"
                    },
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Wannan buƙata za ta je ga @Darul Hikam 01 domin nazari. Ba za a rufe asusunka ba har sai Owner ya amince."
                            AppLanguage.ARABIC -> "سيُرسل هذا الطلب إلى @Darul Hikam 01 للمراجعة ولن يتم تعطيل الحساب إلا بموافقة المالك."
                            AppLanguage.ENGLISH -> "This submits a pending request to @Darul Hikam 01 in Owner Command. Your account stays active until the owner approves it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = deactivationReason,
                        onValueChange = { deactivationReason = it },
                        label = { Text(if (language == AppLanguage.HAUSA) "Dalili (na zaɓi)" else "Reason (optional)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("deactivation_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitAccountDeactivationRequest(deactivationReason) { res ->
                            if (res.isSuccess) showDeactivationDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("deactivation_confirm_btn")
                ) {
                    Text(if (language == AppLanguage.HAUSA) "Tura Buƙata" else "Send Request")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeactivationDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (language == AppLanguage.HAUSA) "Soke" else "Cancel")
                }
            }
        )
    }
}

@Composable
fun PrivacySecuritySubScreen(
    viewModel: SchoolViewModel,
    extPrefs: ExtendedSettingsPrefs,
    allDevices: List<ApprovedDeviceEntity>,
    language: AppLanguage
) {
    val revokedCount = remember(allDevices) { allDevices.count { it.isRevoked } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Sirrin Bayanan Mutum"
                AppLanguage.ARABIC -> "إعدادات الخصوصية"
                AppLanguage.ENGLISH -> "Privacy Controls"
            }
        ) {
            SettingsChoiceChipRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Wanda Zai Ga Bayananka"
                    AppLanguage.ARABIC -> "من يمكنه رؤية ملفك الشخصي"
                    AppLanguage.ENGLISH -> "Profile Visibility"
                },
                options = listOf(
                    "SCHOOL_ONLY" to when (language) {
                        AppLanguage.HAUSA -> "Makaranta Kaɗai"
                        AppLanguage.ARABIC -> "المدرسة فقط"
                        AppLanguage.ENGLISH -> "School Only"
                    },
                    "ADMINS_ONLY" to when (language) {
                        AppLanguage.HAUSA -> "Hukuma Kaɗai"
                        AppLanguage.ARABIC -> "الإدارة فقط"
                        AppLanguage.ENGLISH -> "Admins Only"
                    },
                    "PRIVATE" to when (language) {
                        AppLanguage.HAUSA -> "Sirri"
                        AppLanguage.ARABIC -> "خاص"
                        AppLanguage.ENGLISH -> "Private"
                    }
                ),
                selectedKey = extPrefs.profileVisibility,
                tagPrefix = "privacy_profile",
                onSelect = { viewModel.updateExtendedSettings(extPrefs.copy(profileVisibility = it)) }
            )
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsChoiceChipRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Ganin Maki da Sakamakon Karatu"
                    AppLanguage.ARABIC -> "ظهور الدرجات والنتائج"
                    AppLanguage.ENGLISH -> "Scores & Results Visibility"
                },
                options = listOf(
                    "TEACHERS_PARENTS" to when (language) {
                        AppLanguage.HAUSA -> "Malamai & Iyaye"
                        AppLanguage.ARABIC -> "المعلمون وأولياء الأمور"
                        AppLanguage.ENGLISH -> "Teachers & Parents"
                    },
                    "PRIVATE" to when (language) {
                        AppLanguage.HAUSA -> "Ni Kaɗai"
                        AppLanguage.ARABIC -> "أنا فقط"
                        AppLanguage.ENGLISH -> "Private"
                    },
                    "CLASS" to when (language) {
                        AppLanguage.HAUSA -> "Aji"
                        AppLanguage.ARABIC -> "الفصل"
                        AppLanguage.ENGLISH -> "Class"
                    }
                ),
                selectedKey = extPrefs.scoreVisibility,
                tagPrefix = "privacy_scores",
                onSelect = { viewModel.updateExtendedSettings(extPrefs.copy(scoreVisibility = it)) }
            )
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Raba Bayanan Amfani da Makaranta"
                    AppLanguage.ARABIC -> "مشاركة بيانات الاستخدام مع المدرسة"
                    AppLanguage.ENGLISH -> "Share Diagnostics with School Admins"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Taimaka wajen gano kuskure ko gyaran aikin manhaja"
                    AppLanguage.ARABIC -> "يساعد في تحسين الاستقرار ومعالجة الأعطال"
                    AppLanguage.ENGLISH -> "Helps school admins resolve sync or app issues"
                },
                checked = extPrefs.dataSharingEnabled,
                testTag = "privacy_data_sharing_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.updateExtendedSettings(extPrefs.copy(dataSharingEnabled = it)) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Kulle Manhaja (Ana Bukatar Shiga Kullum)"
                    AppLanguage.ARABIC -> "قفل التطبيق (إعادة الدخول إلزامية)"
                    AppLanguage.ENGLISH -> "Mandatory Re-Authentication Lock"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "DH 01 na buƙatar School ID da Kalmar Sirri duk lokacin da aka buɗe"
                    AppLanguage.ARABIC -> "يُطلب الرقم المدرسي وكلمة المرور عند كل دخول"
                    AppLanguage.ENGLISH -> "Always active for school accounts on launch and re-entry"
                },
                checked = true,
                enabled = false,
                testTag = "privacy_app_lock_toggle",
                onCheckedChange = {}
            )
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Na'urorin da Aka Kange / Soke"
                AppLanguage.ARABIC -> "الأجهزة المحظورة أو الملغاة"
                AppLanguage.ENGLISH -> "Blocked & Revoked Devices"
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldDeep)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "$revokedCount ${if (revokedCount == 1) "device" else "devices"} revoked",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        when (language) {
                            AppLanguage.HAUSA -> "Na'urorin da suka ɓace ko aka cire ba za su iya shiga DH 01 ba."
                            AppLanguage.ARABIC -> "الأجهزة المفقودة أو الملغاة لا يمكنها الدخول إلى DH 01."
                            AppLanguage.ENGLISH -> "Lost or revoked devices are blocked from accessing DH 01."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
        }

        // Owner-Only Security & Privacy Controls
        OwnerSecurityControlsCard(viewModel = viewModel)

        // Play-Compliant 18-Category App Permissions Panel
        PermissionsControlPanelCard()
    }
}

@Composable
fun NotificationsSubScreen(
    viewModel: SchoolViewModel,
    notificationPrefs: NotificationPrefs,
    extPrefs: ExtendedSettingsPrefs,
    islamicSoundsEnabled: Boolean,
    notifAllowed: Boolean,
    channelBlocked: Boolean,
    ttsReady: Boolean,
    arabicTtsReady: Boolean,
    language: AppLanguage,
    onHealthChanged: () -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Nau'ikan Sanarwa"
                AppLanguage.ARABIC -> "أنواع التنبيهات"
                AppLanguage.ENGLISH -> "Alert Categories"
            }
        ) {
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Sanarwar Halarta (Attendance)"
                    AppLanguage.ARABIC -> "تنبيهات الحضور والغياب"
                    AppLanguage.ENGLISH -> "Attendance Alerts"
                },
                checked = notificationPrefs.attendanceAlerts,
                testTag = "notif_attendance_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.updateNotificationPrefs(notificationPrefs.copy(attendanceAlerts = it)) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Tunatarwar Kuɗin Makaranta"
                    AppLanguage.ARABIC -> "تذكيرات الرسوم المدرسية"
                    AppLanguage.ENGLISH -> "Fee & Receipt Reminders"
                },
                checked = notificationPrefs.feeReminders,
                testTag = "notif_fees_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.updateNotificationPrefs(notificationPrefs.copy(feeReminders = it)) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Jarrabawa da Sakamako"
                    AppLanguage.ARABIC -> "تحديثات الاختبارات والنتائج"
                    AppLanguage.ENGLISH -> "Exam & Result Updates"
                },
                checked = notificationPrefs.examUpdates,
                testTag = "notif_exams_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.updateNotificationPrefs(notificationPrefs.copy(examUpdates = it)) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Sanarwar Makaranta da Sabuntawa"
                    AppLanguage.ARABIC -> "إعلانات المدرسة والتحديثات"
                    AppLanguage.ENGLISH -> "Announcements & App Updates"
                },
                checked = notificationPrefs.announcements,
                testTag = "notif_announcements_toggle",
                onCheckedChange = { viewModel.updateNotificationPrefs(notificationPrefs.copy(announcements = it)) }
            )
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Sauti, Jijjiga da Lokacin Shiru"
                AppLanguage.ARABIC -> "الصوت والاهتزاز وساعات الهدوء"
                AppLanguage.ENGLISH -> "Sound, Vibration & Quiet Hours"
            }
        ) {
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Sautunan Musulunci na Tasbih"
                    AppLanguage.ARABIC -> "أصوات الإشعارات الإسلامية"
                    AppLanguage.ENGLISH -> "Islamic Notification Sounds"
                },
                checked = islamicSoundsEnabled,
                testTag = "notif_sound_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.setIslamicSoundsEnabled(it) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Jijjigar Waya (Vibration)"
                    AppLanguage.ARABIC -> "الاهتزاز عند التنبيه"
                    AppLanguage.ENGLISH -> "Vibration"
                },
                checked = extPrefs.notificationVibrationEnabled,
                testTag = "notif_vibration_toggle",
                showDivider = true,
                onCheckedChange = { viewModel.updateExtendedSettings(extPrefs.copy(notificationVibrationEnabled = it)) }
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Lokacin Shiru (Do Not Disturb)"
                    AppLanguage.ARABIC -> "ساعات الهدوء (عدم الإزعاج)"
                    AppLanguage.ENGLISH -> "Quiet Hours (Do Not Disturb)"
                },
                subtitle = extPrefs.quietHoursLabel,
                checked = extPrefs.quietHoursEnabled,
                testTag = "notif_quiet_hours_toggle",
                onCheckedChange = { viewModel.updateExtendedSettings(extPrefs.copy(quietHoursEnabled = it)) }
            )
            if (extPrefs.quietHoursEnabled) {
                HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
                SettingsChoiceChipRow(
                    label = when (language) {
                        AppLanguage.HAUSA -> "Zaɓi Lokacin Shiru"
                        AppLanguage.ARABIC -> "اختر فترة الهدوء"
                        AppLanguage.ENGLISH -> "Quiet Window"
                    },
                    options = listOf(
                        "21:00 – 04:30" to "21:00 – 04:30",
                        "22:00 – 05:00" to "22:00 – 05:00",
                        "23:00 – 05:30" to "23:00 – 05:30"
                    ),
                    selectedKey = extPrefs.quietHoursLabel,
                    tagPrefix = "quiet_window",
                    onSelect = { viewModel.updateExtendedSettings(extPrefs.copy(quietHoursLabel = it)) }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (notifAllowed && !channelBlocked && ttsReady) EmeraldSoft else GoldLight.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, BorderWarm)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Lafiyar Sanarwa da Sauti"
                        AppLanguage.ARABIC -> "حالة الإشعارات والصوت"
                        AppLanguage.ENGLISH -> "Notification & Sound Health"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append(if (notifAllowed && !channelBlocked) "Notifications: OK ✓" else if (channelBlocked) "Channel: MUTED !" else "Permission: OFF !")
                        append("  •  ")
                        append(if (ttsReady) "TTS: Ready ✓" else "TTS: Fallback")
                        append("  •  ")
                        append(if (arabicTtsReady) "AR Voice: OK" else "AR Voice: Missing")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.sendTestNotification()
                            onHealthChanged()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_test_notif_btn")
                    ) {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Gwada Sanarwa"
                                AppLanguage.ARABIC -> "اختبار إشعار"
                                AppLanguage.ENGLISH -> "Test Alert"
                            }
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.repairSoundAndNotifications()
                            onHealthChanged()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_repair_sound_notif_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Gyara Sauti"
                                AppLanguage.ARABIC -> "إصلاح الصوت"
                                AppLanguage.ENGLISH -> "Repair Sound"
                            }
                        )
                    }
                }
                if (!notifAllowed || channelBlocked) {
                    TextButton(
                        onClick = {
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            } else fallback
                            runCatching { context.startActivity(intent) }.onFailure {
                                runCatching { context.startActivity(fallback) }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Buɗe Saitunan Sanarwa na Waya"
                                AppLanguage.ARABIC -> "فتح إعدادات إشعارات الجهاز"
                                AppLanguage.ENGLISH -> "Open System Notification Settings"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageDisplaySubScreen(
    viewModel: SchoolViewModel,
    extPrefs: ExtendedSettingsPrefs,
    language: AppLanguage,
    islamicSoundsEnabled: Boolean,
    selectedVoiceIndex: Int,
    ttsSpeechRate: Float,
    ttsPitch: Float,
    ttsAutoSpeak: Boolean,
    onOpenVoicePicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    var draftSpeechRate by remember(ttsSpeechRate) { mutableFloatStateOf(ttsSpeechRate) }
    var draftPitch by remember(ttsPitch) { mutableFloatStateOf(ttsPitch) }
    var draftFontScale by remember(extPrefs.fontScale) { mutableFloatStateOf(extPrefs.fontScale) }

    val soundRows = remember(strings) {
        listOf(
            IslamicSoundCue.MESSAGE_SENT to strings.soundMsgSent,
            IslamicSoundCue.MESSAGE_RECEIVED to strings.soundMsgReceived,
            IslamicSoundCue.NOTIFICATION to strings.soundNotification,
            IslamicSoundCue.SUCCESS_ACTION to strings.soundSuccess,
            IslamicSoundCue.STUDY_VERIFIED to strings.soundStudyVerified,
            IslamicSoundCue.PAYMENT_RECEIPT to strings.soundFeeReceipt,
            IslamicSoundCue.LOGIN_WELCOME to strings.soundWelcome,
            IslamicSoundCue.WARNING_ALERT to strings.soundWarning
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(title = strings.languageTitle) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = EmeraldDeep)
                    Text(strings.selectLanguageHint, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                LanguageSelectorBar(selected = language, onSelect = { viewModel.setAppLanguage(it) })
            }
        }

        SettingsGroupCard(
            title = when (language) {
                AppLanguage.HAUSA -> "Kama da Girman Rubutu"
                AppLanguage.ARABIC -> "المظهر وحجم الخط"
                AppLanguage.ENGLISH -> "Display & Text Size"
            }
        ) {
            SettingsChoiceChipRow(
                label = when (language) {
                    AppLanguage.HAUSA -> "Yanayin Launi (Theme)"
                    AppLanguage.ARABIC -> "وضع المظهر"
                    AppLanguage.ENGLISH -> "Theme Preference"
                },
                options = listOf(
                    "SYSTEM" to when (language) {
                        AppLanguage.HAUSA -> "Na Waya"
                        AppLanguage.ARABIC -> "النظام"
                        AppLanguage.ENGLISH -> "System"
                    },
                    "LIGHT" to when (language) {
                        AppLanguage.HAUSA -> "Haske"
                        AppLanguage.ARABIC -> "فاتح"
                        AppLanguage.ENGLISH -> "Light"
                    },
                    "DARK" to when (language) {
                        AppLanguage.HAUSA -> "Duhu"
                        AppLanguage.ARABIC -> "داكن"
                        AppLanguage.ENGLISH -> "Dark"
                    }
                ),
                selectedKey = extPrefs.displayThemeMode,
                tagPrefix = "display_theme",
                onSelect = { viewModel.updateExtendedSettings(extPrefs.copy(displayThemeMode = it)) }
            )
            Text(
                when (language) {
                    AppLanguage.HAUSA -> "DH 01 na amfani da launi mai haske don sauƙin karatu; zaɓinka yana adanawa."
                    AppLanguage.ARABIC -> "تم حفظ تفضيل المظهر؛ تبقى واجهة DH 01 واضحة للقراءة."
                    AppLanguage.ENGLISH -> "Saved across restarts. Core screens keep high-contrast emerald & cream readability."
                },
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
            )
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Girman Rubutu: ${String.format(Locale.US, "%.0f%%", draftFontScale * 100)}"
                        AppLanguage.ARABIC -> "حجم النص: ${String.format(Locale.US, "%.0f%%", draftFontScale * 100)}"
                        AppLanguage.ENGLISH -> "Text Size: ${String.format(Locale.US, "%.0f%%", draftFontScale * 100)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = draftFontScale,
                    onValueChange = { draftFontScale = it },
                    onValueChangeFinished = {
                        viewModel.updateExtendedSettings(extPrefs.copy(fontScale = draftFontScale))
                    },
                    valueRange = 0.85f..1.25f,
                    modifier = Modifier.testTag("settings_font_scale_slider")
                )
            }
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Cikakken Allo (Immersive Fullscreen)"
                    AppLanguage.ARABIC -> "وضع ملء الشاشة الغامر"
                    AppLanguage.ENGLISH -> "Immersive Fullscreen"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Ɓoye mashin sama (status bar) da maɓallan ƙasa; ja gefen allo don dawo da su."
                    AppLanguage.ARABIC -> "إخفاء شريط الحالة وأيقونات الإشعارات وأزرار التنقل؛ اسحب الحافة لإظهارها."
                    AppLanguage.ENGLISH -> "Hide status bar, notification icons & navigation bars. Swipe edge anytime to peek."
                },
                checked = extPrefs.immersiveFullscreenEnabled,
                onCheckedChange = { enabled ->
                    viewModel.updateExtendedSettings(extPrefs.copy(immersiveFullscreenEnabled = enabled))
                },
                testTag = "settings_immersive_fullscreen_toggle"
            )
            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Modern UI Mode (Duka a Lokaci Ɗaya)"
                    AppLanguage.ARABIC -> "الوضع العصري الشامل (الكل دفعة واحدة)"
                    AppLanguage.ENGLISH -> "Modern UI Mode (All-in-One)"
                },
                subtitle = when (language) {
                    AppLanguage.HAUSA -> "Kunna ko kashe cikakken allo na Chrome, DH Assistant, Video da System Bars tare."
                    AppLanguage.ARABIC -> "تفعيل أو إيقاف وضع ملء الشاشة لجميع الأدوات معاً."
                    AppLanguage.ENGLISH -> "Master preset toggling Chrome, DH Assistant, Video Player & system bar fullscreen together."
                },
                checked = extPrefs.modernUiModeEnabled,
                onCheckedChange = { enabled ->
                    viewModel.updateExtendedSettings(extPrefs.withModernUiPreset(enabled))
                },
                testTag = "settings_modern_ui_master_toggle"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Chrome Fullscreen Lokacin Buɗewa"
                    AppLanguage.ARABIC -> "ملء شاشة كروم عند الفتح"
                    AppLanguage.ENGLISH -> "Chrome Fullscreen on Open"
                },
                checked = extPrefs.chromeFullscreenEnabled,
                onCheckedChange = { enabled ->
                    viewModel.updateExtendedSettings(extPrefs.copy(chromeFullscreenEnabled = enabled))
                },
                testTag = "settings_chrome_fullscreen_toggle"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "DH Assistant Fullscreen"
                    AppLanguage.ARABIC -> "ملء شاشة مساعد DH"
                    AppLanguage.ENGLISH -> "DH Assistant Fullscreen"
                },
                checked = extPrefs.dhAssistantFullscreenEnabled,
                onCheckedChange = { enabled ->
                    viewModel.updateExtendedSettings(extPrefs.copy(dhAssistantFullscreenEnabled = enabled))
                },
                testTag = "settings_dh_assistant_fullscreen_toggle"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.HAUSA -> "Video Player Fullscreen"
                    AppLanguage.ARABIC -> "ملء شاشة مشغل الفيديو"
                    AppLanguage.ENGLISH -> "Video Player Fullscreen"
                },
                checked = extPrefs.videoPlayerFullscreenEnabled,
                onCheckedChange = { enabled ->
                    viewModel.updateExtendedSettings(extPrefs.copy(videoPlayerFullscreenEnabled = enabled))
                },
                testTag = "settings_video_fullscreen_toggle"
            )
        }

        SettingsGroupCard(title = strings.islamicSoundStudioTitle) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = EmeraldDeep)
                    Text(strings.islamicSoundStudioDesc, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                SettingsToggleRow(
                    title = strings.islamicSoundMasterToggle,
                    checked = islamicSoundsEnabled,
                    onCheckedChange = { viewModel.setIslamicSoundsEnabled(it) }
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_voice_picker_row")
                        .clickable { onOpenVoicePicker() },
                    shape = RoundedCornerShape(12.dp),
                    color = GoldLight.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.voicePickerTitle, style = MaterialTheme.typography.bodyMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            Text(DhVoiceCatalog.byIndex(selectedVoiceIndex).localizedName(language), style = MaterialTheme.typography.labelSmall, color = InkPrimary)
                        }
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = strings.voicePickerTitle, tint = EmeraldDeep)
                    }
                }
                HorizontalDivider(color = BorderWarm)
                SettingsToggleRow(
                    title = when (language) {
                        AppLanguage.HAUSA -> "Magana ta Kanta (Auto-Speak)"
                        AppLanguage.ARABIC -> "النطق التلقائي"
                        AppLanguage.ENGLISH -> "Auto-Speak Guided Prompts"
                    },
                    checked = ttsAutoSpeak,
                    onCheckedChange = { viewModel.setTtsAutoSpeak(it) }
                )
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Gudun Magana: ${String.format(Locale.US, "%.2fx", draftSpeechRate)}"
                        AppLanguage.ARABIC -> "سرعة النطق: ${String.format(Locale.US, "%.2fx", draftSpeechRate)}"
                        AppLanguage.ENGLISH -> "Speech Speed: ${String.format(Locale.US, "%.2fx", draftSpeechRate)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
                Slider(
                    value = draftSpeechRate,
                    onValueChange = { draftSpeechRate = it },
                    onValueChangeFinished = { viewModel.setTtsSpeechRate(draftSpeechRate) },
                    valueRange = 0.65f..1.5f,
                    modifier = Modifier.testTag("settings_tts_speed_slider")
                )
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Sautin Murya (Pitch): ${String.format(Locale.US, "%.2f", draftPitch)}"
                        AppLanguage.ARABIC -> "نبرة الصوت: ${String.format(Locale.US, "%.2f", draftPitch)}"
                        AppLanguage.ENGLISH -> "Voice Pitch: ${String.format(Locale.US, "%.2f", draftPitch)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
                Slider(
                    value = draftPitch,
                    onValueChange = { draftPitch = it },
                    onValueChangeFinished = { viewModel.setTtsPitch(draftPitch) },
                    valueRange = 0.75f..1.35f,
                    modifier = Modifier.testTag("settings_tts_pitch_slider")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.testDhSpeech(AppLanguage.HAUSA) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_tts_test_ha")
                    ) { Text("Test HA") }
                    OutlinedButton(
                        onClick = { viewModel.testDhSpeech(AppLanguage.ARABIC) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_tts_test_ar")
                    ) { Text("Test AR") }
                    OutlinedButton(
                        onClick = { viewModel.testDhSpeech(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_tts_test_en")
                    ) { Text("Test EN") }
                }
                val arVoiceReady = remember { viewModel.isArabicTtsAvailable() }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (arVoiceReady) EmeraldSoft.copy(alpha = 0.6f) else GoldLight,
                    border = BorderStroke(1.dp, if (arVoiceReady) EmeraldMedium.copy(alpha = 0.35f) else GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> if (arVoiceReady) "Muryar Larabci: A Shirye ✓" else "Muryar Larabci: Ba Ta Cikin Waya"
                                    AppLanguage.ARABIC -> if (arVoiceReady) "صوت العربية: جاهز ✓" else "صوت العربية: غير مثبت"
                                    AppLanguage.ENGLISH -> if (arVoiceReady) "Arabic Voice Pack: Ready ✓" else "Arabic Voice Pack: Missing"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Buɗe saitunan murya don sauke ko zaɓar muryar Larabci mai kyau."
                                    AppLanguage.ARABIC -> "افتح إعدادات تحويل النص إلى كلام لتثبيت أو اختيار صوت عربي واضح."
                                    AppLanguage.ENGLISH -> "Open Android TTS settings to download or select an Arabic voice."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val ttsCtx = androidx.compose.ui.platform.LocalContext.current
                        OutlinedButton(
                            onClick = { com.example.ui.sound.IslamicSoundManager.openAndroidTtsSettings(ttsCtx) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_open_tts_button"),
                            border = BorderStroke(1.dp, EmeraldDeep)
                        ) {
                            Text(
                                when (language) {
                                    AppLanguage.HAUSA -> "Saitin Murya"
                                    AppLanguage.ARABIC -> "إعدادات الصوت"
                                    AppLanguage.ENGLISH -> "TTS Settings"
                                },
                                color = EmeraldDeep
                            )
                        }
                    }
                }
                HorizontalDivider(color = BorderWarm)
                Text(strings.tapToPreviewDhikr, style = MaterialTheme.typography.labelLarge, color = EmeraldMedium)
                soundRows.forEach { (cue, label) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sound_preview_${cue.name.lowercase()}")
                            .clickable { viewModel.previewIslamicSound(cue) },
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                                Text(cue.arabicPhrase, style = MaterialTheme.typography.labelMedium, color = EmeraldDeep)
                            }
                            Icon(Icons.Default.PlayCircle, contentDescription = cue.displayTitle, tint = EmeraldDeep, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
}
