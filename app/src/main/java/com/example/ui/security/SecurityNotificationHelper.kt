package com.example.ui.security

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.repository.DeterministicDeviceFingerprint
import com.example.ui.i18n.AppLanguage
import java.util.Locale
import java.util.TimeZone

enum class LoginFailureNoticeType {
    INVALID_ID,
    WRONG_PASSWORD,
    BLOCKED_DEVICE,
    PENDING_APPROVAL,
    DEACTIVATED_ACCOUNT,
    INVALID_CREDENTIALS
}

data class LoginFailureNotificationContent(
    val title: String,
    val message: String
)

data class DeviceTelemetryInfo(
    val manufacturerModel: String,
    val osVersion: String,
    val timeZoneId: String,
    val locationLabel: String,
    val hasLocationPermission: Boolean,
    val deviceName: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val boardHardware: String = "",
    val platformLabel: String = "Android",
    val viewportInfo: String = "",
    val languageTag: String = ""
)

object SecurityNotificationHelper {
    private const val CHANNEL_SECURITY_ID = "dh_security_alerts"
    private const val NOTIFICATION_OWNER_CHALLENGE = 1041
    private const val NOTIFICATION_INTRUSION_ALERT = 1042
    private const val NOTIFICATION_APP_UPDATE = 1044

    fun classifyLoginFailure(errorMessage: String?): LoginFailureNoticeType {
        val msg = errorMessage?.trim()?.lowercase(Locale.US).orEmpty()
        if (msg.isBlank()) return LoginFailureNoticeType.INVALID_CREDENTIALS
        return when {
            msg.contains("blocked") ||
                msg.contains("toshe") ||
                msg.contains("revoked") ||
                msg.contains("device is not registered") ||
                msg.contains("another device") ||
                msg.contains("wani device ya riga") ||
                msg.contains("already registered to another") ||
                msg.contains("already activated on another") ||
                msg.contains("tana da wani asusu") ||
                msg.contains("different google email") -> LoginFailureNoticeType.BLOCKED_DEVICE

            msg.contains("incorrect password") ||
                msg.contains("wrong password") ||
                msg.contains("invalid password") ||
                msg.contains("incorrect owner password") ||
                msg.contains("kalmar sirri") -> LoginFailureNoticeType.WRONG_PASSWORD

            msg.contains("awaiting") ||
                msg.contains("pending") ||
                msg.contains("not activated") ||
                msg.contains("not yet issued") -> LoginFailureNoticeType.PENDING_APPROVAL

            msg.contains("deactivated") ||
                msg.contains("suspended") -> LoginFailureNoticeType.DEACTIVATED_ACCOUNT

            msg.contains("not registered") ||
                msg.contains("account not found") ||
                msg.contains("invalid id") ||
                msg.contains("email login is disabled") ||
                msg.contains("enter the valid owner school id") -> LoginFailureNoticeType.INVALID_ID

            else -> LoginFailureNoticeType.INVALID_CREDENTIALS
        }
    }

    fun formatLoginFailureNotification(
        failureType: LoginFailureNoticeType,
        deviceModel: String,
        language: AppLanguage
    ): LoginFailureNotificationContent {
        val safeDevice = deviceModel.trim().ifBlank { "Device" }
        return when (language) {
            AppLanguage.HAUSA -> when (failureType) {
                LoginFailureNoticeType.INVALID_ID -> LoginFailureNotificationContent(
                    title = "Gargaɗin Tsaro na DH 01",
                    message = "An yi ƙoƙarin shiga da ID na ƙarya ko wanda ba a yi wa rajista ba a $safeDevice. Bayanan da aka shigar ba daidai ba ne."
                )
                LoginFailureNoticeType.WRONG_PASSWORD -> LoginFailureNotificationContent(
                    title = "Gargaɗin Tsaro na DH 01",
                    message = "An shigar da kalmar sirri (PASSWORD) ba daidai ba a $safeDevice. Duba ka sake gwadawa."
                )
                LoginFailureNoticeType.BLOCKED_DEVICE -> LoginFailureNotificationContent(
                    title = "Gargaɗin Tsaro na DH 01",
                    message = "An toshe ƙoƙarin shiga daga na'urar da ba a amince da ita ba ($safeDevice)."
                )
                LoginFailureNoticeType.PENDING_APPROVAL -> LoginFailureNotificationContent(
                    title = "Shiga DH 01 na Jira",
                    message = "Wannan asusu na jiran amincewar Mai Makaranta (Owner) kafin a iya shiga a $safeDevice."
                )
                LoginFailureNoticeType.DEACTIVATED_ACCOUNT -> LoginFailureNotificationContent(
                    title = "Gargaɗin Tsaro na DH 01",
                    message = "An yi ƙoƙarin shiga asusun da Owner ya dakatar a $safeDevice."
                )
                LoginFailureNoticeType.INVALID_CREDENTIALS -> LoginFailureNotificationContent(
                    title = "Gargaɗin Tsaro na DH 01",
                    message = "Bayanan shiga (ID ko PASSWORD) da aka shigar ba daidai ba ne a $safeDevice."
                )
            }
            AppLanguage.ARABIC -> when (failureType) {
                LoginFailureNoticeType.INVALID_ID -> LoginFailureNotificationContent(
                    title = "تنبيه أمني - DH 01",
                    message = "تمت محاولة تسجيل الدخول بمعرف غير صالح أو غير مسجل على $safeDevice. البيانات المدخلة غير صحيحة."
                )
                LoginFailureNoticeType.WRONG_PASSWORD -> LoginFailureNotificationContent(
                    title = "تنبيه أمني - DH 01",
                    message = "تم إدخال كلمة مرور غير صحيحة على $safeDevice. يرجى التحقق والمحاولة مرة أخرى."
                )
                LoginFailureNoticeType.BLOCKED_DEVICE -> LoginFailureNotificationContent(
                    title = "تنبيه أمني - DH 01",
                    message = "تم حظر محاولة تسجيل الدخول من جهاز غير مصرح به ($safeDevice)."
                )
                LoginFailureNoticeType.PENDING_APPROVAL -> LoginFailureNotificationContent(
                    title = "تسجيل الدخول قيد الانتظار - DH 01",
                    message = "هذا الحساب بانتظار موافقة المالك قبل تسجيل الدخول على $safeDevice."
                )
                LoginFailureNoticeType.DEACTIVATED_ACCOUNT -> LoginFailureNotificationContent(
                    title = "تنبيه أمني - DH 01",
                    message = "تمت محاولة الدخول إلى حساب موقوف على $safeDevice."
                )
                LoginFailureNoticeType.INVALID_CREDENTIALS -> LoginFailureNotificationContent(
                    title = "تنبيه أمني - DH 01",
                    message = "بيانات الدخول (المعرف أو كلمة المرور) المدخلة غير صحيحة على $safeDevice."
                )
            }
            AppLanguage.ENGLISH -> when (failureType) {
                LoginFailureNoticeType.INVALID_ID -> LoginFailureNotificationContent(
                    title = "DH 01 Security Warning",
                    message = "An invalid or unregistered ID was entered on $safeDevice. The submitted details are incorrect."
                )
                LoginFailureNoticeType.WRONG_PASSWORD -> LoginFailureNotificationContent(
                    title = "DH 01 Security Warning",
                    message = "An incorrect password was entered on $safeDevice. Please verify your password and try again."
                )
                LoginFailureNoticeType.BLOCKED_DEVICE -> LoginFailureNotificationContent(
                    title = "DH 01 Security Warning",
                    message = "A sign-in attempt was blocked from an unauthorized device ($safeDevice)."
                )
                LoginFailureNoticeType.PENDING_APPROVAL -> LoginFailureNotificationContent(
                    title = "DH 01 Access Pending",
                    message = "This account is awaiting School Owner approval before sign-in on $safeDevice."
                )
                LoginFailureNoticeType.DEACTIVATED_ACCOUNT -> LoginFailureNotificationContent(
                    title = "DH 01 Security Warning",
                    message = "A sign-in attempt was made to a deactivated account on $safeDevice."
                )
                LoginFailureNoticeType.INVALID_CREDENTIALS -> LoginFailureNotificationContent(
                    title = "DH 01 Security Warning",
                    message = "The sign-in details (ID or password) entered on $safeDevice are incorrect."
                )
            }
        }
    }

    private const val NOTIFICATION_TEST = 1043

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val soundUri = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_SECURITY_ID,
                "DH 01 Security & Device Verification",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for Owner device approval codes and unauthorized sign-in attempts"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                if (soundUri != null) {
                    setSound(soundUri, audioAttrs)
                }
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun isChannelBlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val channel = manager.getNotificationChannel(CHANNEL_SECURITY_ID) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val systemEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(false)
        return runtimeGranted && systemEnabled
    }

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("HardwareIds")
    fun computePersistentDeviceId(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        return DeterministicDeviceFingerprint.compute(
            androidId = androidId,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            brand = Build.BRAND.orEmpty()
        )
    }

    @SuppressLint("MissingPermission")
    fun captureDeviceInfo(context: Context): DeviceTelemetryInfo {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val rawModel = Build.MODEL?.trim().orEmpty()
        val model = listOfNotNull(
            manufacturer.takeIf { it.isNotBlank() },
            rawModel.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Android Device" }
        val deviceName = runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: model
        val boardHardware = listOfNotNull(
            Build.BRAND?.takeIf { it.isNotBlank() },
            Build.DEVICE?.takeIf { it.isNotBlank() },
            Build.BOARD?.takeIf { it.isNotBlank() },
            Build.HARDWARE?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" / ")
        val os = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT} (API ${Build.VERSION.SDK_INT})"
        val tz = TimeZone.getDefault().id.ifBlank { "Africa/Lagos" }
        val metrics = context.resources?.displayMetrics
        val viewport = if (metrics != null && metrics.widthPixels > 0 && metrics.heightPixels > 0) {
            "${metrics.widthPixels}x${metrics.heightPixels} @ ${metrics.densityDpi}dpi"
        } else {
            ""
        }
        val langTag = Locale.getDefault().toLanguageTag().ifBlank { "en" }
        val locGranted = hasCoarseLocationPermission(context)
        val locationLabel = if (locGranted) {
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val last = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (last != null) {
                    String.format(java.util.Locale.US, "%.3f, %.3f", last.latitude, last.longitude)
                } else {
                    "Permission granted (waiting for fix)"
                }
            }.getOrDefault("Permission granted")
        } else {
            "Location permission not granted"
        }
        return DeviceTelemetryInfo(
            manufacturerModel = model,
            osVersion = os,
            timeZoneId = tz,
            locationLabel = locationLabel,
            hasLocationPermission = locGranted,
            deviceName = deviceName,
            manufacturer = manufacturer,
            model = rawModel,
            boardHardware = boardHardware,
            platformLabel = "Android",
            viewportInfo = viewport,
            languageTag = langTag
        )
    }

    @SuppressLint("MissingPermission")
    fun postOwnerDeviceChallengeNotification(
        context: Context,
        requestingDeviceName: String,
        matchingCode: String
    ) {
        if (!hasNotificationPermission(context) || isChannelBlocked(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_SECURITY_ID)
            .setSmallIcon(R.drawable.ic_stat_dh01)
            .setContentTitle("DH 01 Owner Sign-In Approval Required")
            .setContentText("New device '$requestingDeviceName' requested access. Open DH 01 and tap code $matchingCode.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Someone tried to sign into the DH 01 Owner account from '$requestingDeviceName'. Open DH 01 on your primary device and choose code '$matchingCode' to approve."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_OWNER_CHALLENGE, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun postIntrusionAlertNotification(
        context: Context,
        failureType: LoginFailureNoticeType,
        deviceModel: String,
        language: AppLanguage = AppLanguage.HAUSA
    ) {
        if (!hasNotificationPermission(context) || isChannelBlocked(context)) return
        ensureChannels(context)
        val content = formatLoginFailureNotification(
            failureType = failureType,
            deviceModel = deviceModel,
            language = language
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SECURITY_ID)
            .setSmallIcon(R.drawable.ic_stat_dh01)
            .setContentTitle(content.title)
            .setContentText(content.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_INTRUSION_ALERT, notification)
        }
    }

    /**
     * Parses quiet-hours range strings such as "22:00 – 05:00" or "13:00-15:00"
     * and returns true if the given hour:minute falls inside the muted window.
     */
    fun isWithinQuietHours(
        enabled: Boolean,
        rangeLabel: String,
        hourOfDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
        minuteOfHour: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
    ): Boolean {
        if (!enabled) return false
        val matches = Regex("""(\d{1,2}):(\d{2})""").findAll(rangeLabel).toList()
        if (matches.size < 2) return false
        val startMin = (matches[0].groupValues[1].toIntOrNull() ?: return false).coerceIn(0, 23) * 60 +
            (matches[0].groupValues[2].toIntOrNull() ?: return false).coerceIn(0, 59)
        val endMin = (matches[1].groupValues[1].toIntOrNull() ?: return false).coerceIn(0, 23) * 60 +
            (matches[1].groupValues[2].toIntOrNull() ?: return false).coerceIn(0, 59)
        val currentMin = hourOfDay.coerceIn(0, 23) * 60 + minuteOfHour.coerceIn(0, 59)
        return if (startMin == endMin) {
            false
        } else if (startMin < endMin) {
            currentMin in startMin until endMin
        } else {
            // Overnight range (e.g., 22:00 – 05:00)
            currentMin >= startMin || currentMin < endMin
        }
    }

    @SuppressLint("MissingPermission")
    fun postTestNotification(
        context: Context,
        language: AppLanguage = AppLanguage.HAUSA,
        quietHoursEnabled: Boolean = false,
        quietHoursLabel: String = "22:00 – 05:00"
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context) || isChannelBlocked(context)) return false
        val isQuiet = isWithinQuietHours(quietHoursEnabled, quietHoursLabel)
        val title = when (language) {
            AppLanguage.HAUSA -> "Gwajin Sanarwar DH 01"
            AppLanguage.ARABIC -> "اختبار إشعارات DH 01"
            AppLanguage.ENGLISH -> "DH 01 Notification Test"
        }
        val body = when (language) {
            AppLanguage.HAUSA -> "Alhamdulillah! Sanarwa da sautin gargaɗi na DH 01 suna aiki lafiya."
            AppLanguage.ARABIC -> "الحمد لله! تعمل إشعارات وصوت تنبيهات DH 01 بشكل سليم."
            AppLanguage.ENGLISH -> "Alhamdulillah! DH 01 notifications and alert sound are working properly."
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_SECURITY_ID)
            .setSmallIcon(R.drawable.ic_stat_dh01)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
        if (isQuiet) {
            builder.setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL)
        }
        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_TEST, builder.build())
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun postAppUpdateNotification(
        context: Context,
        versionName: String,
        releaseNotes: String,
        language: AppLanguage = AppLanguage.HAUSA,
        quietHoursEnabled: Boolean = false,
        quietHoursLabel: String = "22:00 – 05:00"
    ) {
        if (!hasNotificationPermission(context) || isChannelBlocked(context)) return
        ensureChannels(context)
        val isQuiet = isWithinQuietHours(quietHoursEnabled, quietHoursLabel)
        val title = when (language) {
            AppLanguage.HAUSA -> "Sabon Update Yana Nan (v$versionName)"
            AppLanguage.ARABIC -> "يتوفر تحديث جديد (v$versionName)"
            AppLanguage.ENGLISH -> "App Update Available (v$versionName)"
        }
        val notesSuffix = if (releaseNotes.isNotBlank()) "\n$releaseNotes" else ""
        val body = when (language) {
            AppLanguage.HAUSA -> "Na'urarka ta ɗauki dukkan sabbin bayanai. Don Allah ka sabunta DARUL HIKAM01 zuwa v$versionName.$notesSuffix"
            AppLanguage.ARABIC -> "تم حفظ ومزامنة أحدث البيانات على جهازك. يرجى تحديث DARUL HIKAM01 إلى v$versionName.$notesSuffix"
            AppLanguage.ENGLISH -> "Your device has synced the latest school updates. Please update DARUL HIKAM01 to v$versionName.$notesSuffix"
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_SECURITY_ID)
            .setSmallIcon(R.drawable.ic_stat_dh01)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
        if (isQuiet) {
            builder.setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_APP_UPDATE, builder.build())
        }
    }
}
