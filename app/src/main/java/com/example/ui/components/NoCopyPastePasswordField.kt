package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium

/**
 * Custom empty TextToolbar that disables Copy, Paste, Cut, and Select All
 * floating menus strictly inside password inputs across the entire app.
 */
private object NoCopyPasteTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun hide() = Unit
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit
}

/**
 * Secure password field that blocks copy, paste, cut, and select-all menus/shortcuts
 * for everyone (Login, Registration, Reset, Approval, and Owner).
 */
@Composable
fun NoCopyPastePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    allowVisibilityToggle: Boolean = true,
    showLeadingLock: Boolean = true,
    testTagName: String? = null
) {
    val language = LocalAppLanguage.current
    var visible by remember { mutableStateOf(false) }

    val showDesc = when (language) {
        AppLanguage.HAUSA -> "Nuna kalmar sirri"
        AppLanguage.ARABIC -> "إظهار كلمة المرور"
        AppLanguage.ENGLISH -> "Show password"
    }
    val hideDesc = when (language) {
        AppLanguage.HAUSA -> "Ɓoye kalmar sirri"
        AppLanguage.ARABIC -> "إخفاء كلمة المرور"
        AppLanguage.ENGLISH -> "Hide password"
    }

    CompositionLocalProvider(LocalTextToolbar provides NoCopyPasteTextToolbar) {
        OutlinedTextField(
            value = value,
            onValueChange = { updated ->
                // Block sudden bulk paste bursts (>3 chars added at once) while keeping normal typing & backspace intact
                val delta = updated.length - value.length
                if (delta <= 3) {
                    onValueChange(updated)
                }
            },
            label = { Text(label) },
            leadingIcon = if (showLeadingLock) {
                { Icon(Icons.Default.Lock, contentDescription = null) }
            } else null,
            trailingIcon = if (allowVisibilityToggle) {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (visible) hideDesc else showDesc
                        )
                    }
                }
            } else null,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            isError = isError,
            supportingText = supportingText?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = modifier
                .onPreviewKeyEvent { event ->
                    if (event.isCtrlPressed || event.isMetaPressed) {
                        when (event.key) {
                            Key.C, Key.V, Key.X, Key.A -> true
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        )
    }
}

/**
 * Mandatory 4-entry registration password confirmation block:
 * Password + Confirm 1 + Confirm 2 + Confirm 3 (all 4 must match, copy/paste blocked).
 */
@Composable
fun ConfirmPassword3xBlock(
    password: String,
    onPasswordChange: (String) -> Unit,
    confirm1: String,
    onConfirm1Change: (String) -> Unit,
    confirm2: String,
    onConfirm2Change: (String) -> Unit,
    confirm3: String,
    onConfirm3Change: (String) -> Unit,
    minLength: Int = 6,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "reg_pass"
) {
    val language = LocalAppLanguage.current
    val allMatch = password.length >= minLength &&
        confirm1 == password &&
        confirm2 == password &&
        confirm3 == password
    val anyMismatch = (confirm1.isNotEmpty() && confirm1 != password) ||
        (confirm2.isNotEmpty() && confirm2 != password) ||
        (confirm3.isNotEmpty() && confirm3 != password)

    val labels = remember(language, minLength) {
        when (language) {
            AppLanguage.HAUSA -> listOf(
                "Kalmar Sirri (aƙalla haruffa $minLength)",
                "Tabbatar da Kalmar Sirri (1/3)",
                "Tabbatar da Kalmar Sirri (2/3)",
                "Tabbatar da Kalmar Sirri (3/3)",
                "Dukkan kalmomin sirri 4 sun yi daidai ✓",
                "Kalmomin sirri ba su yi daidai ba — babu copy/paste",
                "An hana copy da paste — rubuta da hannu sau 3 don tabbatarwa."
            )
            AppLanguage.ARABIC -> listOf(
                "كلمة المرور ($minLength أحرف على الأقل)",
                "تأكيد كلمة المرور (١/٣)",
                "تأكيد كلمة المرور (٢/٣)",
                "تأكيد كلمة المرور (٣/٣)",
                "تطابقت جميع كلمات المرور الأربع بنجاح ✓",
                "كلمات المرور غير متطابقة — النسخ واللصق معطل",
                "يُمنع النسخ واللصق — اكتب كلمة المرور وأكدها ٣ مرات يدوياً."
            )
            AppLanguage.ENGLISH -> listOf(
                "Password ($minLength+ chars, manual entry)",
                "Confirm Password (1 of 3)",
                "Confirm Password (2 of 3)",
                "Confirm Password (3 of 3)",
                "All 4 password entries match ✓",
                "Passwords do not match — copy/paste is disabled",
                "Copy & paste blocked — type and confirm 3× manually."
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = labels[6],
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldDeep,
            fontWeight = FontWeight.SemiBold
        )
        NoCopyPastePasswordField(
            value = password,
            onValueChange = onPasswordChange,
            label = labels[0],
            isError = password.isNotEmpty() && password.length < minLength,
            modifier = Modifier.fillMaxWidth(),
            testTagName = "${testTagPrefix}_main"
        )
        NoCopyPastePasswordField(
            value = confirm1,
            onValueChange = onConfirm1Change,
            label = labels[1],
            isError = confirm1.isNotEmpty() && confirm1 != password,
            modifier = Modifier.fillMaxWidth(),
            testTagName = "${testTagPrefix}_confirm_1"
        )
        NoCopyPastePasswordField(
            value = confirm2,
            onValueChange = onConfirm2Change,
            label = labels[2],
            isError = confirm2.isNotEmpty() && confirm2 != password,
            modifier = Modifier.fillMaxWidth(),
            testTagName = "${testTagPrefix}_confirm_2"
        )
        NoCopyPastePasswordField(
            value = confirm3,
            onValueChange = onConfirm3Change,
            label = labels[3],
            isError = confirm3.isNotEmpty() && confirm3 != password,
            modifier = Modifier.fillMaxWidth(),
            testTagName = "${testTagPrefix}_confirm_3"
        )

        if (allMatch) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldMedium, modifier = Modifier.size(16.dp))
                Text(labels[4], style = MaterialTheme.typography.labelSmall, color = EmeraldMedium, fontWeight = FontWeight.Bold)
            }
        } else if (anyMismatch) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                Text(labels[5], style = MaterialTheme.typography.labelSmall, color = DangerRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
