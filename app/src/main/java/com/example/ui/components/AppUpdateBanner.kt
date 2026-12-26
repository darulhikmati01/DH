package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.AppReleaseNotice
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*

@Composable
fun AppUpdateBanner(
    notice: AppReleaseNotice?,
    isSyncing: Boolean,
    syncedVersion: Int,
    syncLabel: String,
    language: AppLanguage,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notice == null || !notice.isUpdateAvailableFor(BuildConfig.VERSION_CODE)) return
    val isRequired = notice.isUpdateRequiredFor(BuildConfig.VERSION_CODE)
    var dismissedVersion by remember { mutableIntStateOf(0) }
    if (!isRequired && dismissedVersion == notice.latestVersionCode) return

    val preSynced = syncedVersion >= notice.latestVersionCode

    val title = when (language) {
        AppLanguage.HAUSA -> if (isRequired) "Ana Buƙatar Sabuntawa: v${notice.latestVersionName}" else "Akwai Sabon Sigar Manhaja: v${notice.latestVersionName}"
        AppLanguage.ARABIC -> if (isRequired) "التحديث مطلوب: v${notice.latestVersionName}" else "يتوفر تحديث جديد: v${notice.latestVersionName}"
        AppLanguage.ENGLISH -> if (isRequired) "Update Required: v${notice.latestVersionName}" else "Update Available: v${notice.latestVersionName}"
    }
    val statusText = when {
        isSyncing -> when (language) {
            AppLanguage.HAUSA -> "Ana ɗauko sabbin bayanai kafin ka sabunta manhajar..."
            AppLanguage.ARABIC -> "جارٍ مزامنة جميع التحديثات قبل تحديث التطبيق..."
            AppLanguage.ENGLISH -> "Syncing all latest school updates before you update..."
        }
        preSynced -> when (language) {
            AppLanguage.HAUSA -> "An adana dukkan sabbin bayanai lafiya ($syncLabel). Yanzu za ka iya sabunta manhajar."
            AppLanguage.ARABIC -> "تم حفظ ومزامنة أحدث البيانات ($syncLabel). يمكنك التحديث الآن بأمان."
            AppLanguage.ENGLISH -> "All updates synced safely ($syncLabel). Ready to update to v${notice.latestVersionName}."
        }
        isRequired -> when (language) {
            AppLanguage.HAUSA -> "Wannan sigar ta tsufa. Ajiye bayanai sannan ka sabunta domin ci gaba da samun sabbin abubuwa."
            AppLanguage.ARABIC -> "هذا الإصدار قديم. يرجى المزامنة والتحديث لمتابعة الحصول على أحدث الميزات مع استمرار القراءة الحية."
            AppLanguage.ENGLISH -> "Your installed version is older than the minimum supported version. Sync and update soon; live reading stays active."
        }
        else -> when (language) {
            AppLanguage.HAUSA -> "Danna maɓallin ajiye bayanai domin adana dukkan sabbin bayanai kafin ka sabunta."
            AppLanguage.ARABIC -> "اضغط زر المزامنة لحفظ جميع التحديثات قبل تحديث التطبيق."
            AppLanguage.ENGLISH -> "Tap Sync Updates to save all latest records before updating the app."
        }
    }
    val syncBtnLabel = when (language) {
        AppLanguage.HAUSA -> if (preSynced) "Sake Ajiye Bayanai" else "Ɗauko Sabbin Bayanai"
        AppLanguage.ARABIC -> if (preSynced) "إعادة المزامنة" else "مزامنة الآن"
        AppLanguage.ENGLISH -> if (preSynced) "Re-Sync" else "Sync Updates"
    }
    val versionSummary = when (language) {
        AppLanguage.HAUSA -> "Wadda ke kan waya: v${BuildConfig.VERSION_NAME} → Sabuwa: v${notice.latestVersionName}" +
            if (isRequired) " • Dole ne" else ""
        AppLanguage.ARABIC -> "المثبت: v${BuildConfig.VERSION_NAME} ← الأحدث: v${notice.latestVersionName}" +
            if (isRequired) " • إلزامي" else ""
        AppLanguage.ENGLISH -> "Installed: v${BuildConfig.VERSION_NAME} → Latest: v${notice.latestVersionName}" +
            if (isRequired) " • Required" else ""
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("app_update_banner"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GoldLight),
        border = BorderStroke(1.5.dp, if (isRequired) DangerRed else GoldDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (preSynced) Icons.Default.CloudDone else Icons.Default.SystemUpdate,
                    contentDescription = title,
                    tint = if (preSynced) EmeraldDeep else if (isRequired) DangerRed else GoldDark
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = versionSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                if (!isRequired) {
                    IconButton(
                        onClick = { dismissedVersion = notice.latestVersionCode },
                        modifier = Modifier.testTag("app_update_dismiss_button")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = when (language) {
                                AppLanguage.HAUSA -> "Rufe"
                                AppLanguage.ARABIC -> "إغلاق"
                                AppLanguage.ENGLISH -> "Dismiss"
                            },
                            tint = InkMuted
                        )
                    }
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = InkPrimary
            )
            if (notice.releaseNotes.isNotBlank()) {
                Text(
                    text = notice.releaseNotes,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            Button(
                onClick = onSyncNow,
                enabled = !isSyncing,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("app_update_sync_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PureWhite
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(syncBtnLabel)
            }
        }
    }
}
