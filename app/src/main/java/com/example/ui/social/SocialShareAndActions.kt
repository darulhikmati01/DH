package com.example.ui.social

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*

const val DH01_DEFAULT_APP_URL =
    "https://ais-pre-5ln55r2oro5dcffysgenjw-594846657885.europe-west2.run.app"

data class ForwardableItem(
    val itemType: String,   // "post" | "announcement" | "message"
    val itemId: String,
    val title: String,
    val body: String,
    val author: String
)

fun buildItemDeepLink(
    itemType: String,
    itemId: String,
    title: String,
    baseUrl: String = DH01_DEFAULT_APP_URL
): String {
    val cleanBase = baseUrl.trim().ifBlank { DH01_DEFAULT_APP_URL }.trimEnd('/')
    val encodedType = Uri.encode(itemType.trim().lowercase())
    val encodedId = Uri.encode(itemId.trim())
    val encodedTitle = Uri.encode(title.trim().take(80))
    return "$cleanBase/?type=$encodedType&id=$encodedId&title=$encodedTitle"
}

fun buildExternalSharePayload(
    title: String,
    body: String,
    author: String,
    itemType: String,
    itemId: String,
    language: AppLanguage,
    downloadUrl: String = DH01_DEFAULT_APP_URL
): String {
    val safeUrl = downloadUrl.trim().ifBlank { DH01_DEFAULT_APP_URL }
    val deepLink = buildItemDeepLink(itemType, itemId, title, safeUrl)
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    val cleanAuthor = author.trim().ifBlank { "@Darul Hikam 01" }

    return when (language) {
        AppLanguage.HAUSA -> buildString {
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) {
                appendLine()
                appendLine(cleanBody)
            }
            appendLine()
            appendLine("Daga: $cleanAuthor")
            appendLine("Duba wannan abu: $deepLink")
            appendLine()
            append("Sauke ko buɗe manhajar DH 01: $safeUrl")
        }
        AppLanguage.ARABIC -> buildString {
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) {
                appendLine()
                appendLine(cleanBody)
            }
            appendLine()
            appendLine("من: $cleanAuthor")
            appendLine("رابط العنصر: $deepLink")
            appendLine()
            append("حمّل أو افتح تطبيق DH 01: $safeUrl")
        }
        AppLanguage.ENGLISH -> buildString {
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) {
                appendLine()
                appendLine(cleanBody)
            }
            appendLine()
            appendLine("By: $cleanAuthor")
            appendLine("View item: $deepLink")
            appendLine()
            append("Open or download DH 01: $safeUrl")
        }
    }
}

fun buildForwardedMessageBody(
    title: String,
    body: String,
    originalAuthor: String,
    itemType: String,
    language: AppLanguage
): String {
    val cleanAuthor = originalAuthor.trim().ifBlank { "@Darul Hikam 01" }
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    val typeLabel = when (language) {
        AppLanguage.HAUSA -> when (itemType.lowercase()) {
            "announcement" -> "Sanarwa"
            "message" -> "Saƙo"
            else -> "Rubutu"
        }
        AppLanguage.ARABIC -> when (itemType.lowercase()) {
            "announcement" -> "إعلان"
            "message" -> "رسالة"
            else -> "منشور"
        }
        AppLanguage.ENGLISH -> when (itemType.lowercase()) {
            "announcement" -> "Announcement"
            "message" -> "Message"
            else -> "Post"
        }
    }
    return when (language) {
        AppLanguage.HAUSA -> buildString {
            appendLine("↪ An turo ($typeLabel) daga: $cleanAuthor")
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) append(cleanBody)
        }.trim()
        AppLanguage.ARABIC -> buildString {
            appendLine("↪ مُعاد توجيهه ($typeLabel) من: $cleanAuthor")
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) append(cleanBody)
        }.trim()
        AppLanguage.ENGLISH -> buildString {
            appendLine("↪ Forwarded ($typeLabel) from: $cleanAuthor")
            if (cleanTitle.isNotBlank()) appendLine(cleanTitle)
            if (cleanBody.isNotBlank()) append(cleanBody)
        }.trim()
    }
}

fun socialFeedbackLabel(key: String, language: AppLanguage): String = when (key) {
    "copied_link" -> when (language) {
        AppLanguage.HAUSA -> "An kwafi hanyar haɗi ✓"
        AppLanguage.ARABIC -> "تم نسخ الرابط ✓"
        AppLanguage.ENGLISH -> "Link copied ✓"
    }
    "hidden_item" -> when (language) {
        AppLanguage.HAUSA -> "An ɓoye daga shafinka."
        AppLanguage.ARABIC -> "تم الإخفاء من صفحتك."
        AppLanguage.ENGLISH -> "Hidden from your feed."
    }
    "undo" -> when (language) {
        AppLanguage.HAUSA -> "Mayar"
        AppLanguage.ARABIC -> "تراجع"
        AppLanguage.ENGLISH -> "Undo"
    }
    "saved_item" -> when (language) {
        AppLanguage.HAUSA -> "An ajiye ✓"
        AppLanguage.ARABIC -> "تم الحفظ ✓"
        AppLanguage.ENGLISH -> "Saved ✓"
    }
    "removed_saved" -> when (language) {
        AppLanguage.HAUSA -> "An cire daga ajiyayyu."
        AppLanguage.ARABIC -> "تمت الإزالة من المحفوظات."
        AppLanguage.ENGLISH -> "Removed from saved."
    }
    "interesting_on" -> when (language) {
        AppLanguage.HAUSA -> "An yi alama mai ban sha'awa ✓"
        AppLanguage.ARABIC -> "تم التمييز كمهم ✓"
        AppLanguage.ENGLISH -> "Marked interesting ✓"
    }
    "interesting_off" -> when (language) {
        AppLanguage.HAUSA -> "An cire alamar sha'awa."
        AppLanguage.ARABIC -> "تمت إزالة علامة الأهمية."
        AppLanguage.ENGLISH -> "Interesting reaction removed."
    }
    else -> ""
}

@Composable
fun ForwardRecipientPickerDialog(
    item: ForwardableItem,
    recipients: List<UserAccountEntity>,
    language: AppLanguage,
    onSelectRecipient: (UserAccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isDark) DarkSurface else CreamBackground
    val cardColor = if (isDark) EmeraldDeep else PureWhite
    val titleColor = if (isDark) GoldLight else EmeraldDeep
    val bodyColor = if (isDark) PureWhite else InkPrimary
    val mutedColor = if (isDark) GoldLight.copy(alpha = 0.78f) else InkMuted

    val filtered = remember(recipients, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) recipients
        else recipients.filter {
            it.fullName.lowercase().contains(q) ||
                it.schoolIdNo.lowercase().contains(q) ||
                it.role.lowercase().contains(q) ||
                it.classOrDepartment.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Tura a Cikin DH 01"
                        AppLanguage.ARABIC -> "إعادة توجيه داخل DH 01"
                        AppLanguage.ENGLISH -> "Forward Inside DH 01"
                    },
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = item.title.ifBlank { item.body.take(48) },
                    color = mutedColor,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldAccent) },
                    label = {
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Nemo malami, ma'aikaci ko ɗalibi"
                                AppLanguage.ARABIC -> "ابحث عن معلم أو موظف أو طالب"
                                AppLanguage.ENGLISH -> "Search teacher, staff, or student"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forward_search_input")
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Babu wanda ya dace da binciken."
                                AppLanguage.ARABIC -> "لا يوجد مستلمون مطابقون."
                                AppLanguage.ENGLISH -> "No approved recipients found."
                            },
                            color = mutedColor,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { member ->
                            val roleLabel = enumValues<UserRole>()
                                .firstOrNull { it.name == member.role }?.label ?: member.role
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable { onSelectRecipient(member) }
                                    .testTag("forward_recipient_${member.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.fullName,
                                            color = bodyColor,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                roleLabel,
                                                member.schoolIdNo.takeIf { it.isNotBlank() },
                                                member.classOrDepartment.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            color = mutedColor,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Forward,
                                        contentDescription = when (language) {
                                            AppLanguage.HAUSA -> "Tura"
                                            AppLanguage.ARABIC -> "إرسال"
                                            AppLanguage.ENGLISH -> "Forward"
                                        },
                                        tint = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Rufe"
                        AppLanguage.ARABIC -> "إغلاق"
                        AppLanguage.ENGLISH -> "Close"
                    },
                    color = titleColor
                )
            }
        }
    )
}
