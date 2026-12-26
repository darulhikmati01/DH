package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.SchoolRepository.UserDeviceOption
import com.example.ui.SchoolViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserDeviceOptionTabsCard(
    viewModel: SchoolViewModel,
    language: AppLanguage,
    prefilledSchoolId: String = "",
    prefilledPassword: String = "",
    initialTab: Int = 0,
    onReadyToSignIn: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val defaultDeviceModel = remember {
        val mfg = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        listOf(mfg, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Android Device" }
    }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var identifierInput by remember(prefilledSchoolId) { mutableStateOf(prefilledSchoolId) }
    var passwordInput by remember(prefilledPassword) { mutableStateOf(prefilledPassword) }
    var currentDeviceLabel by remember { mutableStateOf("") }
    var newDeviceLabel by remember { mutableStateOf(defaultDeviceModel) }
    var noteInput by remember { mutableStateOf("") }
    var requestedDevices by remember { mutableIntStateOf(2) }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var readyNow by remember { mutableStateOf(false) }
    var readyIdentifier by remember { mutableStateOf("") }

    // Change-Device 6-digit OTP state (preview-only banner shown when SMTP/SMS is not configured)
    var activeRequestId by remember { mutableStateOf("") }
    var previewOtpCode by remember { mutableStateOf<String?>(null) }
    var otpInput by remember { mutableStateOf("") }
    var resendSecondsRemaining by remember { mutableIntStateOf(0) }
    var isVerifyingOtp by remember { mutableStateOf(false) }

    LaunchedEffect(resendSecondsRemaining) {
        if (resendSecondsRemaining > 0) {
            delay(1000L)
            resendSecondsRemaining -= 1
        }
    }

    val selectedOption = when (selectedTab) {
        0 -> UserDeviceOption.CHANGE_DEVICE
        1 -> UserDeviceOption.LOSE_DEVICE
        else -> UserDeviceOption.MULTIPLE_DEVICE
    }

    val headerTitle = when (language) {
        AppLanguage.HAUSA -> "Zaɓin Na'ura (Device Options)"
        AppLanguage.ARABIC -> "خيارات الجهاز"
        AppLanguage.ENGLISH -> "Device Login Options"
    }
    val tabLabels = listOf(
        when (language) {
            AppLanguage.HAUSA -> "1. Canja Waya"
            AppLanguage.ARABIC -> "1. تغيير الجهاز"
            AppLanguage.ENGLISH -> "1. Change device"
        },
        when (language) {
            AppLanguage.HAUSA -> "2. Waya Ta Ɓace"
            AppLanguage.ARABIC -> "2. فقدان الجهاز"
            AppLanguage.ENGLISH -> "2. Lose device"
        },
        when (language) {
            AppLanguage.HAUSA -> "3. Na'urori Da Yawa"
            AppLanguage.ARABIC -> "3. أجهزة متعددة"
            AppLanguage.ENGLISH -> "3. Multiple device"
        }
    )

    val optionDescription = when (selectedOption) {
        UserDeviceOption.CHANGE_DEVICE -> when (language) {
            AppLanguage.HAUSA -> "Shigar da School ID, Email, ko Sunanka don karɓar lambar tabbatarwa (OTP) mai lambobi 6 ko jiran amincewar Owner."
            AppLanguage.ARABIC -> "أدخل الرقم التعريفي أو البريد الإلكتروني أو اسم المستخدم لتلقي رمز تحقق من 6 أرقام أو موافقة المالك."
            AppLanguage.ENGLISH -> "Enter your School ID, email, or username to request a 6-digit verification code (10-min expiry) or Owner approval to re-bind your new device."
        }
        UserDeviceOption.LOSE_DEVICE -> when (language) {
            AppLanguage.HAUSA -> "Sanar da Owner cewa wayarka ta ɓace domin a toshe tsohuwar wayar kuma a buɗe sabuwar waya."
            AppLanguage.ARABIC -> "أبلغ المالك بفقدان جهازك لحظر الجهاز القديم ونقل الدخول إلى جهاز جديد."
            AppLanguage.ENGLISH -> "Report a lost or stolen device so the Owner blocks it and unlocks login on your replacement device."
        }
        UserDeviceOption.MULTIPLE_DEVICE -> when (language) {
            AppLanguage.HAUSA -> "Ci gaba da shiga a wata na'ura daban ba tare da cire tsohuwar ba. Duba ko kana da dama ko aika buƙata zuwa Owner."
            AppLanguage.ARABIC -> "تسجيل الدخول على جهاز إضافي دون إزالة الجهاز الحالي. تحقق من الصلاحية أو أرسل طلباً للمالك."
            AppLanguage.ENGLISH -> "Leave your current device active and log in on another device. Check your multi-device allowance or request access from the Owner."
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_device_options_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, EmeraldDeep.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when (selectedOption) {
                        UserDeviceOption.CHANGE_DEVICE -> Icons.Default.PhonelinkSetup
                        UserDeviceOption.LOSE_DEVICE -> Icons.Default.PhonelinkErase
                        UserDeviceOption.MULTIPLE_DEVICE -> Icons.Default.Devices
                    },
                    contentDescription = headerTitle,
                    tint = if (selectedOption == UserDeviceOption.LOSE_DEVICE) DangerRed else EmeraldDeep
                )
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CreamBackground,
                contentColor = EmeraldDeep
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    val tag = when (idx) {
                        0 -> "device_option_tab_change"
                        1 -> "device_option_tab_lose"
                        else -> "device_option_tab_multiple"
                    }
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            feedbackMessage = null
                            readyNow = false
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(tag),
                        text = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    idx == 1 && selectedTab == idx -> DangerRed
                                    selectedTab == idx -> EmeraldDeep
                                    else -> InkMuted
                                }
                            )
                        }
                    )
                }
            }

            Text(
                text = optionDescription,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            OutlinedTextField(
                value = identifierInput,
                onValueChange = { identifierInput = it; feedbackMessage = null },
                label = {
                    Text(
                        if (selectedOption == UserDeviceOption.CHANGE_DEVICE)
                            "School ID, Email, or Username *"
                        else
                            "School ID *"
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_option_school_id")
            )

            if (selectedOption == UserDeviceOption.CHANGE_DEVICE) {
                OutlinedTextField(
                    value = currentDeviceLabel,
                    onValueChange = { currentDeviceLabel = it },
                    label = { Text("Current / Old Device Label (optional)") },
                    placeholder = { Text("e.g. Samsung A14 (lost/old)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_change_current_device")
                )

                OutlinedTextField(
                    value = newDeviceLabel,
                    onValueChange = { newDeviceLabel = it },
                    label = { Text("New Device Label *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_change_new_device")
                )

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Reason for changing device *") },
                    placeholder = { Text("e.g. Upgraded to a new phone") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_option_note")
                )

                if (!previewOtpCode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldLight.copy(alpha = 0.25f),
                        border = BorderStroke(1.5.dp, GoldDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("device_change_preview_otp_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = GoldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Preview Mode OTP (SMTP/SMS not configured)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = previewOtpCode.orEmpty(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                modifier = Modifier.testTag("device_change_preview_otp_value")
                            )
                            Text(
                                text = "Request ID: $activeRequestId • Valid 10 minutes • Max 5 tries. Also sent to Owner approval queue.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isSubmitting || resendSecondsRemaining > 0) return@Button
                        val cleanId = identifierInput.trim()
                        if (cleanId.isBlank()) {
                            feedbackIsError = true
                            feedbackMessage = "Enter your School ID, email, or username."
                            return@Button
                        }
                        if (newDeviceLabel.isBlank()) {
                            feedbackIsError = true
                            feedbackMessage = "Enter a label for this new device."
                            return@Button
                        }
                        isSubmitting = true
                        feedbackMessage = null
                        readyNow = false
                        viewModel.requestDeviceChangeWithOtp(
                            identifier = cleanId,
                            currentDeviceLabel = currentDeviceLabel,
                            newDeviceLabel = newDeviceLabel,
                            reason = noteInput
                        ) { res ->
                            isSubmitting = false
                            res.onSuccess { issued ->
                                activeRequestId = issued.request.requestId
                                previewOtpCode = issued.previewOtpCode
                                otpInput = ""
                                resendSecondsRemaining = 60
                                feedbackIsError = false
                                feedbackMessage = "6-digit verification code generated and request sent to the School Owner. Enter the code below within 10 minutes."
                            }.onFailure { err ->
                                feedbackIsError = true
                                feedbackMessage = err.message ?: "Unable to generate verification code."
                            }
                        }
                    },
                    enabled = !isSubmitting && resendSecondsRemaining == 0,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("device_change_request_otp_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when {
                            resendSecondsRemaining > 0 -> "Resend Code in ${resendSecondsRemaining}s"
                            activeRequestId.isNotBlank() -> "Resend 6-Digit Verification Code"
                            else -> "Send 6-Digit Verification Code"
                        }
                    )
                }

                if (activeRequestId.isNotBlank() && !readyNow) {
                    HorizontalDivider(color = BorderWarm)
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { raw -> otpInput = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("Enter 6-Digit Verification Code") },
                        placeholder = { Text("123456") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("device_change_otp_input")
                    )

                    Button(
                        onClick = {
                            if (isVerifyingOtp) return@Button
                            if (otpInput.length != 6) {
                                feedbackIsError = true
                                feedbackMessage = "Enter the 6-digit verification code."
                                return@Button
                            }
                            isVerifyingOtp = true
                            feedbackMessage = null
                            viewModel.verifyDeviceChangeOtpAndRebind(
                                requestId = activeRequestId,
                                identifier = identifierInput.trim(),
                                otpCode = otpInput,
                                newDeviceLabel = newDeviceLabel
                            ) { res ->
                                isVerifyingOtp = false
                                res.onSuccess { user ->
                                    feedbackIsError = false
                                    feedbackMessage = "Device verified! Old device revoked and this device is now bound to ${user.fullName}."
                                    readyNow = true
                                    readyIdentifier = user.schoolIdNo.ifBlank { user.email }
                                    previewOtpCode = null
                                    otpInput = ""
                                }.onFailure { err ->
                                    feedbackIsError = true
                                    feedbackMessage = err.message ?: "Verification failed."
                                }
                            }
                        },
                        enabled = !isVerifyingOtp,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("device_change_verify_otp_btn")
                    ) {
                        if (isVerifyingOtp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = PureWhite
                            )
                        } else {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Verify Code & Bind New Device")
                    }
                }
            } else {
                // LOSE_DEVICE & MULTIPLE_DEVICE remain password-verified
                NoCopyPastePasswordField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it; feedbackMessage = null },
                    label = "Password *",
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "device_option_password"
                )

                if (selectedOption == UserDeviceOption.MULTIPLE_DEVICE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Yawan na'urorin da kake buƙata:"
                                AppLanguage.ARABIC -> "عدد الأجهزة المطلوب:"
                                AppLanguage.ENGLISH -> "Requested total devices:"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(2, 3, 4, 5).forEach { count ->
                                FilterChip(
                                    selected = requestedDevices == count,
                                    onClick = { requestedDevices = count },
                                    label = { Text("$count", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("device_option_multi_chip_$count")
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = {
                        Text(
                            when (selectedOption) {
                                UserDeviceOption.LOSE_DEVICE -> "Where / how lost (optional)"
                                else -> "Note e.g. Phone + Tablet (optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_option_note")
                )

                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        val cleanId = identifierInput.trim()
                        if (cleanId.isBlank() || passwordInput.isBlank()) {
                            feedbackIsError = true
                            feedbackMessage = "Both School ID and Password are required."
                            return@Button
                        }
                        isSubmitting = true
                        feedbackMessage = null
                        viewModel.submitUserDeviceOptionRequest(
                            schoolIdOrEmail = cleanId,
                            password = passwordInput,
                            option = selectedOption,
                            requestedMaxDevices = requestedDevices,
                            userNote = noteInput
                        ) { res ->
                            isSubmitting = false
                            res.onSuccess { info ->
                                feedbackIsError = false
                                feedbackMessage = info.statusMessage
                                readyNow = info.canSignInImmediately
                                readyIdentifier = cleanId
                                noteInput = ""
                            }.onFailure { err ->
                                feedbackIsError = true
                                feedbackMessage = err.message ?: "Request failed."
                                readyNow = false
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedOption == UserDeviceOption.LOSE_DEVICE) DangerRed else EmeraldDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("device_option_submit_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (selectedOption == UserDeviceOption.LOSE_DEVICE)
                            "Report Lost & Request Transfer"
                        else
                            "Check / Request Multiple Devices"
                    )
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (feedbackIsError) DangerRed.copy(alpha = 0.08f) else EmeraldSoft,
                    border = BorderStroke(
                        1.dp,
                        if (feedbackIsError) DangerRed.copy(alpha = 0.4f) else EmeraldMedium.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_option_feedback")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (!feedbackIsError) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (feedbackIsError) DangerRed else EmeraldDeep
                        )
                    }
                }
            }

            if (readyNow && onReadyToSignIn != null) {
                OutlinedButton(
                    onClick = { onReadyToSignIn(readyIdentifier.ifBlank { identifierInput.trim() }) },
                    border = BorderStroke(1.dp, EmeraldDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("device_option_sign_in_now_btn")
                ) {
                    Text("Sign In on This Device Now", color = EmeraldDeep, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
