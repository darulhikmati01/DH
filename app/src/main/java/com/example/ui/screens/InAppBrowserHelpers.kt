package com.example.ui.screens

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal const val DEFAULT_CHROME_HOME_URL = "https://www.google.com/"
internal const val CHROME_PACKAGE = "com.android.chrome"
internal const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
private const val BROWSER_PREFS_NAME = "dh01_browser_prefs"
private const val KEY_CUSTOM_BOOKMARKS = "custom_bookmarks_json"

internal data class BrowserBookmark(
    val label: String,
    val url: String,
    val isCustom: Boolean = false
)

internal val SCHOOL_RESEARCH_BOOKMARKS = listOf(
    BrowserBookmark("Google", "https://www.google.com/"),
    BrowserBookmark("Chrome Search", "https://www.google.com/search?q=DARUL+HIKAM"),
    BrowserBookmark("Quran.com", "https://quran.com/"),
    BrowserBookmark("Sunnah.com", "https://sunnah.com/"),
    BrowserBookmark("Google Scholar", "https://scholar.google.com/")
)

internal fun loadSavedBookmarks(context: Context): List<BrowserBookmark> {
    val raw = context.getSharedPreferences(BROWSER_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_CUSTOM_BOOKMARKS, null)
    val custom = if (raw.isNullOrBlank()) {
        emptyList()
    } else {
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val label = obj.optString("label").trim()
                val url = obj.optString("url").trim()
                if (label.isNotBlank() && isAllowedBrowserScheme(url.toUri())) {
                    BrowserBookmark(label = label, url = url, isCustom = true)
                } else null
            }
        }.getOrDefault(emptyList())
    }
    return SCHOOL_RESEARCH_BOOKMARKS + custom
}

internal fun saveCustomBookmarks(context: Context, bookmarks: List<BrowserBookmark>) {
    val arr = JSONArray()
    bookmarks.filter { it.isCustom }.forEach { bm ->
        arr.put(JSONObject().put("label", bm.label).put("url", bm.url))
    }
    context.getSharedPreferences(BROWSER_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_CUSTOM_BOOKMARKS, arr.toString())
        .apply()
}

fun normalizeBrowserInput(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return DEFAULT_CHROME_HOME_URL
    val lower = trimmed.lowercase()
    return when {
        lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
        !trimmed.contains(" ") && trimmed.contains(".") -> "https://$trimmed"
        else -> "https://www.google.com/search?q=${Uri.encode(trimmed)}"
    }
}

fun isAllowedBrowserScheme(uri: Uri?): Boolean {
    val scheme = uri?.scheme?.lowercase() ?: return false
    return scheme == "https" || scheme == "http"
}

internal fun extractDisplayHost(url: String): String {
    return runCatching {
        val host = url.toUri().host.orEmpty()
        host.removePrefix("www.").ifBlank { url }
    }.getOrDefault(url)
}

/**
 * Creates a safe content:// URI backed by FileProvider for camera capture inside
 * both the in-app WebView file chooser and DH Assistant camera attachment.
 */
fun createTempCameraCaptureUri(context: Context): Uri? {
    return runCatching {
        val folder = File(context.cacheDir, "camera_captures").apply {
            if (!exists()) mkdirs()
        }
        val file = File(folder, "dh_cam_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

/**
 * Launches Chrome Custom Tabs themed in DH 01 EmeraldDeep (#123D2B) and GoldAccent (#C9A44C).
 */
internal fun openInChromeCustomTab(context: Context, rawUrl: String): Boolean {
    val safeUrl = normalizeBrowserInput(rawUrl)
    val parsedUri = safeUrl.toUri()
    if (!isAllowedBrowserScheme(parsedUri)) return false

    val colorParams = CustomTabColorSchemeParams.Builder()
        .setToolbarColor(EmeraldDeep.toArgb())
        .setSecondaryToolbarColor(GoldAccent.toArgb())
        .setNavigationBarColor(EmeraldDeep.toArgb())
        .setNavigationBarDividerColor(GoldAccent.toArgb())
        .build()

    val customTabsIntent = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(colorParams)
        .setShowTitle(true)
        .setShareState(CustomTabsIntent.SHARE_STATE_ON)
        .setUrlBarHidingEnabled(true)
        .build()

    return try {
        customTabsIntent.intent.setPackage(CHROME_PACKAGE)
        customTabsIntent.launchUrl(context, parsedUri)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            customTabsIntent.intent.setPackage(null)
            customTabsIntent.launchUrl(context, parsedUri)
            true
        } catch (_: Exception) {
            false
        }
    } catch (_: Exception) {
        false
    }
}

/**
 * Explicitly launches the full Chrome app (`com.android.chrome`) with safe fallback
 * to the system default browser chooser if Chrome is not installed.
 */
internal fun openInChromeApp(context: Context, rawUrl: String): Boolean {
    val safeUrl = normalizeBrowserInput(rawUrl)
    val parsedUri = safeUrl.toUri()
    if (!isAllowedBrowserScheme(parsedUri)) return false

    val chromeIntent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        setPackage(CHROME_PACKAGE)
    }
    return try {
        context.startActivity(chromeIntent)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            val fallback = Intent(Intent.ACTION_VIEW, parsedUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, "Open link with"))
            true
        } catch (_: Exception) {
            false
        }
    } catch (_: Exception) {
        false
    }
}

internal fun enqueueBrowserDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String
): Result<String> {
    val parsed = url.toUri()
    if (!isAllowedBrowserScheme(parsed)) {
        return Result.failure(IllegalArgumentException("Unsupported download URL scheme"))
    }
    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
    return runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: throw IllegalStateException("DownloadManager unavailable")
        val request = DownloadManager.Request(parsed).apply {
            setMimeType(mimeType.ifBlank { null })
            addRequestHeader("User-Agent", userAgent)
            CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }?.let {
                addRequestHeader("Cookie", it)
            }
            setTitle(fileName)
            setDescription("DH 01 Chrome download")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        dm.enqueue(request)
        fileName
    }.recoverCatching {
        val viewIntent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(viewIntent)
        fileName
    }
}

internal fun clearWebViewSessionAndData(webView: WebView?) {
    runCatching {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }
    runCatching {
        WebStorage.getInstance().deleteAllData()
    }
    webView?.apply {
        clearCache(true)
        clearHistory()
        clearFormData()
    }
}

internal fun shareBrowserUrl(context: Context, title: String, url: String) {
    val safeUrl = normalizeBrowserInput(url)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$safeUrl")
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, title))
    }
}

@Composable
internal fun BrowserErrorOverlay(
    host: String,
    description: String,
    language: AppLanguage,
    onRetry: () -> Unit,
    onOpenInChrome: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = feedColors.cardSurface),
            border = BorderStroke(1.dp, feedColors.cardBorder),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Ba a iya buɗe shafin ba"
                        AppLanguage.ARABIC -> "تعذر تحميل الصفحة"
                        AppLanguage.ENGLISH -> "Couldn't load page"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = feedColors.titleText
                )
                Text(
                    text = "$host\n$description",
                    style = MaterialTheme.typography.bodySmall,
                    color = feedColors.mutedText,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = GoldLight)
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (language) {
                                AppLanguage.HAUSA -> "Sake Gwadawa"
                                AppLanguage.ARABIC -> "إعادة المحاولة"
                                AppLanguage.ENGLISH -> "Retry"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenInChrome,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, feedColors.accentEmeraldText)
                    ) {
                        Icon(Icons.Default.OpenInNew, null, tint = feedColors.accentEmeraldText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chrome", color = feedColors.accentEmeraldText)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SslWarningDialog(
    url: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenInChrome: () -> Unit
) {
    val feedColors = rememberDhFeedColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = feedColors.cardSurface,
        icon = { Icon(Icons.Default.Security, contentDescription = null, tint = DangerRed) },
        title = {
            Text(
                when (language) {
                    AppLanguage.HAUSA -> "Gargaɗin Tsaro (SSL)"
                    AppLanguage.ARABIC -> "تحذير أمان الشهادة (SSL)"
                    AppLanguage.ENGLISH -> "Connection Not Private (SSL)"
                },
                color = feedColors.titleText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                when (language) {
                    AppLanguage.HAUSA -> "An toshe wannan shafi (${extractDisplayHost(url)}) saboda matsalar takardar tsaron SSL. Don tsaronku, koma baya ko ku buɗe ta a Chrome Safe Browsing."
                    AppLanguage.ARABIC -> "تم حظر هذه الصفحة (${extractDisplayHost(url)}) بسبب خطأ في شهادة الأمان SSL. لحمايتك، عد للخلف أو افتحها في كروم."
                    AppLanguage.ENGLISH -> "Blocked ${extractDisplayHost(url)} because its SSL certificate is invalid. For your safety, go back or verify it in Chrome with Safe Browsing."
                },
                color = feedColors.bodyText,
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = GoldLight)
            ) {
                Text(
                    when (language) {
                        AppLanguage.HAUSA -> "Koma Lafiya"
                        AppLanguage.ARABIC -> "العودة بأمان"
                        AppLanguage.ENGLISH -> "Back to Safety"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenInChrome) {
                Text("Chrome", color = feedColors.accentEmeraldText)
            }
        }
    )
}

/**
 * Crisp 4-color Chrome-style emblem drawn on Compose Canvas (no external bitmap needed).
 */
@Composable
internal fun ChromeEmblemIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val center = Offset(size.width / 2f, size.height / 2f)

        drawArc(color = Color(0xFFEA4335), startAngle = 210f, sweepAngle = 120f, useCenter = true, topLeft = topLeft, size = arcSize)
        drawArc(color = Color(0xFFFBBC05), startAngle = 330f, sweepAngle = 120f, useCenter = true, topLeft = topLeft, size = arcSize)
        drawArc(color = Color(0xFF34A853), startAngle = 90f, sweepAngle = 120f, useCenter = true, topLeft = topLeft, size = arcSize)
        drawCircle(color = Color.White, radius = diameter * 0.27f, center = center)
        drawCircle(color = Color(0xFF4285F4), radius = diameter * 0.20f, center = center)
    }
}
