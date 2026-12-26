package com.example.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldDeep

/**
 * Reusable localized (Hausa / Arabic / English) confirmation dialog
 * used before destructive, saving, publishing, sign-out, and app exit actions.
 */
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String? = null,
    cancelLabel: String? = null,
    isDestructive: Boolean = false,
    confirmTag: String = "confirm_action_button",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val resolvedConfirm = confirmLabel ?: when (language) {
        AppLanguage.HAUSA -> if (isDestructive) "Eh, Tabbatar" else "Eh, Ci gaba"
        AppLanguage.ARABIC -> if (isDestructive) "نعم، تأكيد" else "نعم، متابعة"
        AppLanguage.ENGLISH -> if (isDestructive) "Yes, Confirm" else "Confirm"
    }
    val resolvedCancel = cancelLabel ?: when (language) {
        AppLanguage.HAUSA -> "Soke"
        AppLanguage.ARABIC -> "إلغاء"
        AppLanguage.ENGLISH -> "Cancel"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = if (isDestructive) DangerRed else EmeraldDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(confirmTag),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) DangerRed else EmeraldDeep
                )
            ) {
                Text(resolvedConfirm)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(resolvedCancel)
            }
        }
    )
}

@Composable
fun LogoutConfirmationDialog(
    confirmTag: String = "confirm_sign_out_btn",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    ConfirmActionDialog(
        title = when (language) {
            AppLanguage.HAUSA -> "Fita Daga Asusu?"
            AppLanguage.ARABIC -> "تسجيل الخروج"
            AppLanguage.ENGLISH -> "Log Out"
        },
        message = when (language) {
            AppLanguage.HAUSA -> "Ka tabbata kana son fita daga asusunka?"
            AppLanguage.ARABIC -> "هل أنت متأكد أنك تريد تسجيل الخروج؟"
            AppLanguage.ENGLISH -> "Are you sure you want to log out?"
        },
        confirmLabel = when (language) {
            AppLanguage.HAUSA -> "Eh, Fita"
            AppLanguage.ARABIC -> "نعم، تسجيل الخروج"
            AppLanguage.ENGLISH -> "Yes, Log Out"
        },
        cancelLabel = when (language) {
            AppLanguage.HAUSA -> "Soke"
            AppLanguage.ARABIC -> "إلغاء"
            AppLanguage.ENGLISH -> "Cancel"
        },
        isDestructive = true,
        confirmTag = confirmTag,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun ExitAppConfirmationDialog(
    confirmTag: String = "confirm_exit_app_btn",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    ConfirmActionDialog(
        title = when (language) {
            AppLanguage.HAUSA -> "Fita Daga DARUL HIKAM01"
            AppLanguage.ARABIC -> "الخروج من DARUL HIKAM01"
            AppLanguage.ENGLISH -> "Exit DARUL HIKAM01"
        },
        message = when (language) {
            AppLanguage.HAUSA -> "Ka tabbata kana son fita daga DARUL HIKAM01?"
            AppLanguage.ARABIC -> "هل أنت متأكد أنك تريد الخروج من DARUL HIKAM01؟"
            AppLanguage.ENGLISH -> "Are you sure you want to exit DARUL HIKAM01?"
        },
        confirmLabel = when (language) {
            AppLanguage.HAUSA -> "Fita"
            AppLanguage.ARABIC -> "خروج"
            AppLanguage.ENGLISH -> "Exit"
        },
        cancelLabel = when (language) {
            AppLanguage.HAUSA -> "Ci gaba da amfani"
            AppLanguage.ARABIC -> "البقاء في التطبيق"
            AppLanguage.ENGLISH -> "Stay in App"
        },
        isDestructive = false,
        confirmTag = confirmTag,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

