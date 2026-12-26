package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "darul_hikam_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val PORTAL_CREDENTIALS_VERIFIED = booleanPreferencesKey("portal_credentials_verified")
        val PRE_LOGIN_V5_PURGE_DONE = booleanPreferencesKey("pre_login_v5_purge_done")
        val PRE_LOGIN_V6_PURGE_DONE = booleanPreferencesKey("pre_login_v6_purge_done")
        val LAST_ROUTE = stringPreferencesKey("last_route")
        val NOTIFY_ATTENDANCE = booleanPreferencesKey("notify_attendance")
        val NOTIFY_FEES = booleanPreferencesKey("notify_fees")
        val NOTIFY_EXAMS = booleanPreferencesKey("notify_exams")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
        val LAST_BACKUP_LABEL = stringPreferencesKey("last_backup_label")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ISLAMIC_SOUNDS_ENABLED = booleanPreferencesKey("islamic_sounds_enabled")
        val OWNER_DEVICE_RESET_V9_DONE = booleanPreferencesKey("owner_device_reset_v9_done")
        val ALL_DEVICES_RESET_V13_DONE = booleanPreferencesKey("all_devices_reset_v13_done")
        val ALL_DEVICES_RESET_V14_DONE = booleanPreferencesKey("all_devices_reset_v14_done")
        val INITIAL_GOOGLE_EMAIL_VERIFIED = booleanPreferencesKey("initial_google_email_verified")
        val VERIFIED_GOOGLE_EMAIL = stringPreferencesKey("verified_google_email")
        val SELECTED_VOICE_INDEX = androidx.datastore.preferences.core.intPreferencesKey("selected_voice_index")
        val LAST_KNOWN_MEMBER_NAME = stringPreferencesKey("last_known_member_name")
        val DEVICE_FINGERPRINT_ID = stringPreferencesKey("device_fingerprint_id")
        val VIDEO_AUTO_PLAY = booleanPreferencesKey("video_auto_play")
        val VIDEO_AUTO_SCROLL = booleanPreferencesKey("video_auto_scroll")
        val TTS_SPEECH_RATE = androidx.datastore.preferences.core.floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = androidx.datastore.preferences.core.floatPreferencesKey("tts_pitch")
        val TTS_AUTO_SPEAK = booleanPreferencesKey("tts_auto_speak")
        val OWNER_DEVICE_TRANSFER_JSON = stringPreferencesKey("owner_device_transfer_json")
        val CONFIRM_BEFORE_ACTIONS = booleanPreferencesKey("confirm_before_actions")
        val HIJRI_OFFSET_DAYS = androidx.datastore.preferences.core.intPreferencesKey("hijri_offset_days")
        val LAST_NOTIFIED_UPDATE_VERSION = androidx.datastore.preferences.core.intPreferencesKey("last_notified_update_version")
        val LAST_PRE_UPDATE_SYNC_LABEL = stringPreferencesKey("last_pre_update_sync_label")
        val LAST_PRE_UPDATE_SYNC_VERSION = androidx.datastore.preferences.core.intPreferencesKey("last_pre_update_sync_version")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_LABEL = stringPreferencesKey("quiet_hours_label")
        val NOTIFICATION_VIBRATION_ENABLED = booleanPreferencesKey("notification_vibration_enabled")
        val PROFILE_VISIBILITY = stringPreferencesKey("profile_visibility")
        val SCORE_VISIBILITY = stringPreferencesKey("score_visibility")
        val DATA_SHARING_ENABLED = booleanPreferencesKey("data_sharing_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val DISPLAY_THEME_MODE = stringPreferencesKey("display_theme_mode")
        val FONT_SCALE = androidx.datastore.preferences.core.floatPreferencesKey("font_scale")
        val DEFAULT_MUSHAF_RIWAYAH = stringPreferencesKey("default_mushaf_riwayah")
        val LOW_DATA_MODE = booleanPreferencesKey("low_data_mode")
        val REVOKED_REGISTRY_JSON = stringPreferencesKey("revoked_registry_json")
        val DEVICE_CHANGE_REQUESTS_JSON = stringPreferencesKey("device_change_requests_json")
        val OTP_RATE_LIMIT_JSON = stringPreferencesKey("otp_rate_limit_json")
        val ACTIVE_SESSION_TOKEN = stringPreferencesKey("active_session_token")
        val REMOVAL_BLOCK_MESSAGE = stringPreferencesKey("removal_block_message")
        val USER_AVATARS_JSON = stringPreferencesKey("user_avatars_json")
        val DEVICE_METADATA_JSON = stringPreferencesKey("device_metadata_json")
        val OWNER_TRASH_JSON = stringPreferencesKey("owner_trash_json")
        val OWNER_ARCHIVE_JSON = stringPreferencesKey("owner_archive_json")
        val OWNER_USER_LIFECYCLE_JSON = stringPreferencesKey("owner_user_lifecycle_json")
        val DIRECTOR_RESTORE_V1_DONE = booleanPreferencesKey("director_restore_v1_done")
        val IMMERSIVE_FULLSCREEN_ENABLED = booleanPreferencesKey("immersive_fullscreen_enabled")
        val MODERN_UI_MODE_ENABLED = booleanPreferencesKey("modern_ui_mode_enabled")
        val CHROME_FULLSCREEN_ENABLED = booleanPreferencesKey("chrome_fullscreen_enabled")
        val DH_ASSISTANT_FULLSCREEN_ENABLED = booleanPreferencesKey("dh_assistant_fullscreen_enabled")
        val VIDEO_PLAYER_FULLSCREEN_ENABLED = booleanPreferencesKey("video_player_fullscreen_enabled")
        val HIDDEN_SOCIAL_ITEMS_JSON = stringPreferencesKey("hidden_social_items_json")
        val INTERESTING_SOCIAL_ITEMS_JSON = stringPreferencesKey("interesting_social_items_json")
        val SAVED_SOCIAL_ITEMS_JSON = stringPreferencesKey("saved_social_items_json")
    }

    val activeUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.ACTIVE_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val portalCredentialsVerified: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PORTAL_CREDENTIALS_VERIFIED] ?: false
    }

    val preLoginV5PurgeDone: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRE_LOGIN_V5_PURGE_DONE] ?: false
    }

    val preLoginV6PurgeDone: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRE_LOGIN_V6_PURGE_DONE] ?: false
    }

    val lastRoute: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_ROUTE] ?: "home"
    }

    val appLanguageCode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.APP_LANGUAGE] ?: "ha"
    }

    val islamicSoundsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ISLAMIC_SOUNDS_ENABLED] ?: true
    }

    val ownerDeviceResetV9Done: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.OWNER_DEVICE_RESET_V9_DONE] ?: false
    }

    val allDevicesResetV13Done: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ALL_DEVICES_RESET_V13_DONE] ?: false
    }

    val allDevicesResetV14Done: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ALL_DEVICES_RESET_V14_DONE] ?: false
    }

    val initialGoogleEmailVerified: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INITIAL_GOOGLE_EMAIL_VERIFIED] ?: false
    }

    val verifiedGoogleEmail: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.VERIFIED_GOOGLE_EMAIL] ?: ""
    }

    val selectedVoiceIndex: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.SELECTED_VOICE_INDEX] ?: 0).coerceIn(0, 9)
    }

    val lastKnownMemberName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_KNOWN_MEMBER_NAME] ?: ""
    }

    val deviceFingerprintId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_FINGERPRINT_ID] ?: ""
    }

    val videoAutoPlay: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.VIDEO_AUTO_PLAY] ?: false
    }

    val videoAutoScroll: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.VIDEO_AUTO_SCROLL] ?: false
    }

    val ttsSpeechRate: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[Keys.TTS_SPEECH_RATE] ?: 0.94f).coerceIn(0.6f, 1.5f)
    }

    val ttsPitch: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.7f, 1.4f)
    }

    val hijriOffsetDays: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.HIJRI_OFFSET_DAYS] ?: 0).coerceIn(-2, 2)
    }

    val ttsAutoSpeak: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.TTS_AUTO_SPEAK] ?: true
    }

    val ownerDeviceTransferJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OWNER_DEVICE_TRANSFER_JSON] ?: ""
    }

    val confirmBeforeActions: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.CONFIRM_BEFORE_ACTIONS] ?: true
    }

    val notificationSettings: Flow<NotificationPrefs> = context.dataStore.data.map { prefs ->
        NotificationPrefs(
            attendanceAlerts = prefs[Keys.NOTIFY_ATTENDANCE] ?: true,
            feeReminders = prefs[Keys.NOTIFY_FEES] ?: true,
            examUpdates = prefs[Keys.NOTIFY_EXAMS] ?: true,
            announcements = prefs[Keys.NOTIFY_ANNOUNCEMENTS] ?: true
        )
    }

    val lastBackupLabel: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_BACKUP_LABEL] ?: "No backup exported yet"
    }

    val lastNotifiedUpdateVersion: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] ?: 0
    }

    val lastPreUpdateSyncLabel: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_PRE_UPDATE_SYNC_LABEL] ?: ""
    }

    val lastPreUpdateSyncVersion: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_PRE_UPDATE_SYNC_VERSION] ?: 0
    }

    val extendedSettings: Flow<ExtendedSettingsPrefs> = context.dataStore.data.map { prefs ->
        ExtendedSettingsPrefs(
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursLabel = prefs[Keys.QUIET_HOURS_LABEL] ?: "22:00 – 05:00",
            notificationVibrationEnabled = prefs[Keys.NOTIFICATION_VIBRATION_ENABLED] ?: true,
            profileVisibility = prefs[Keys.PROFILE_VISIBILITY] ?: "SCHOOL_ONLY",
            scoreVisibility = prefs[Keys.SCORE_VISIBILITY] ?: "TEACHERS_PARENTS",
            dataSharingEnabled = prefs[Keys.DATA_SHARING_ENABLED] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: true,
            displayThemeMode = prefs[Keys.DISPLAY_THEME_MODE] ?: "LIGHT",
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            defaultMushafRiwayah = prefs[Keys.DEFAULT_MUSHAF_RIWAYAH] ?: "HAFS",
            lowDataMode = prefs[Keys.LOW_DATA_MODE] ?: false,
            immersiveFullscreenEnabled = prefs[Keys.IMMERSIVE_FULLSCREEN_ENABLED] ?: false,
            modernUiModeEnabled = prefs[Keys.MODERN_UI_MODE_ENABLED] ?: true,
            chromeFullscreenEnabled = prefs[Keys.CHROME_FULLSCREEN_ENABLED] ?: true,
            dhAssistantFullscreenEnabled = prefs[Keys.DH_ASSISTANT_FULLSCREEN_ENABLED] ?: true,
            videoPlayerFullscreenEnabled = prefs[Keys.VIDEO_PLAYER_FULLSCREEN_ENABLED] ?: true
        )
    }

    val revokedRegistryJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.REVOKED_REGISTRY_JSON] ?: ""
    }

    val deviceChangeRequestsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_CHANGE_REQUESTS_JSON] ?: ""
    }

    val otpRateLimitJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OTP_RATE_LIMIT_JSON] ?: ""
    }

    val activeSessionToken: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SESSION_TOKEN] ?: ""
    }

    val removalBlockMessage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.REMOVAL_BLOCK_MESSAGE] ?: ""
    }

    val userAvatarsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.USER_AVATARS_JSON] ?: ""
    }

    val deviceMetadataJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_METADATA_JSON] ?: ""
    }

    val ownerTrashJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OWNER_TRASH_JSON] ?: ""
    }

    val ownerArchiveJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OWNER_ARCHIVE_JSON] ?: ""
    }

    val ownerUserLifecycleJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OWNER_USER_LIFECYCLE_JSON] ?: ""
    }

    val directorRestoreV1Done: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DIRECTOR_RESTORE_V1_DONE] ?: false
    }

    suspend fun setActiveUserId(userId: Long?, credentialsVerified: Boolean = false) {
        context.dataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.ACTIVE_USER_ID)
                prefs[Keys.PORTAL_CREDENTIALS_VERIFIED] = false
            } else {
                prefs[Keys.ACTIVE_USER_ID] = userId
                prefs[Keys.PORTAL_CREDENTIALS_VERIFIED] = credentialsVerified
            }
        }
    }

    suspend fun markPreLoginV5PurgeDone() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRE_LOGIN_V5_PURGE_DONE] = true
        }
    }

    suspend fun markPreLoginV6PurgeDone() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRE_LOGIN_V6_PURGE_DONE] = true
        }
    }

    suspend fun setLastRoute(route: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ROUTE] = route
        }
    }

    val hiddenSocialItemsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.HIDDEN_SOCIAL_ITEMS_JSON] ?: "[]"
    }

    val interestingSocialItemsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.INTERESTING_SOCIAL_ITEMS_JSON] ?: "[]"
    }

    val savedSocialItemsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAVED_SOCIAL_ITEMS_JSON] ?: "[]"
    }

    suspend fun setHiddenSocialItemsJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.HIDDEN_SOCIAL_ITEMS_JSON] = json }
    }

    suspend fun setInterestingSocialItemsJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.INTERESTING_SOCIAL_ITEMS_JSON] = json }
    }

    suspend fun setSavedSocialItemsJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.SAVED_SOCIAL_ITEMS_JSON] = json }
    }

    suspend fun setAppLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = code
        }
    }

    suspend fun setIslamicSoundsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ISLAMIC_SOUNDS_ENABLED] = enabled
        }
    }

    suspend fun updateNotificationPrefs(updated: NotificationPrefs) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_ATTENDANCE] = updated.attendanceAlerts
            prefs[Keys.NOTIFY_FEES] = updated.feeReminders
            prefs[Keys.NOTIFY_EXAMS] = updated.examUpdates
            prefs[Keys.NOTIFY_ANNOUNCEMENTS] = updated.announcements
        }
    }

    suspend fun setLastBackupLabel(label: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_LABEL] = label
        }
    }

    suspend fun markOwnerDeviceResetV9Done() {
        context.dataStore.edit { prefs ->
            prefs[Keys.OWNER_DEVICE_RESET_V9_DONE] = true
        }
    }

    suspend fun markAllDevicesResetV13Done() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ALL_DEVICES_RESET_V13_DONE] = true
        }
    }

    suspend fun markAllDevicesResetV14Done() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ALL_DEVICES_RESET_V14_DONE] = true
        }
    }

    suspend fun setInitialGoogleEmailVerified(email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INITIAL_GOOGLE_EMAIL_VERIFIED] = true
            if (email.isNotBlank()) {
                prefs[Keys.VERIFIED_GOOGLE_EMAIL] = email.trim().lowercase()
            }
        }
    }

    suspend fun setSelectedVoiceIndex(index: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_INDEX] = index.coerceIn(0, 9)
        }
    }

    suspend fun setLastKnownMemberName(name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_KNOWN_MEMBER_NAME] = name.trim()
        }
    }

    suspend fun setDeviceFingerprintId(deviceId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEVICE_FINGERPRINT_ID] = deviceId
        }
    }

    suspend fun setVideoAutoPlay(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.VIDEO_AUTO_PLAY] = enabled }
    }

    suspend fun setVideoAutoScroll(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.VIDEO_AUTO_SCROLL] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { prefs -> prefs[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { prefs -> prefs[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setTtsAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.TTS_AUTO_SPEAK] = enabled }
    }

    suspend fun setOwnerDeviceTransferJson(json: String) {
        context.dataStore.edit { prefs ->
            if (json.isBlank()) prefs.remove(Keys.OWNER_DEVICE_TRANSFER_JSON)
            else prefs[Keys.OWNER_DEVICE_TRANSFER_JSON] = json
        }
    }

    suspend fun setConfirmBeforeActions(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CONFIRM_BEFORE_ACTIONS] = enabled
        }
    }

    suspend fun setHijriOffsetDays(offsetDays: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIJRI_OFFSET_DAYS] = offsetDays.coerceIn(-2, 2)
        }
    }

    suspend fun setLastNotifiedUpdateVersion(versionCode: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] = versionCode
        }
    }

    suspend fun setPreUpdateSyncMetadata(versionCode: Int, label: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_PRE_UPDATE_SYNC_VERSION] = versionCode
            prefs[Keys.LAST_PRE_UPDATE_SYNC_LABEL] = label
        }
    }

    suspend fun updateExtendedSettings(updated: ExtendedSettingsPrefs) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIET_HOURS_ENABLED] = updated.quietHoursEnabled
            prefs[Keys.QUIET_HOURS_LABEL] = updated.quietHoursLabel.ifBlank { "22:00 – 05:00" }
            prefs[Keys.NOTIFICATION_VIBRATION_ENABLED] = updated.notificationVibrationEnabled
            prefs[Keys.PROFILE_VISIBILITY] = updated.profileVisibility
            prefs[Keys.SCORE_VISIBILITY] = updated.scoreVisibility
            prefs[Keys.DATA_SHARING_ENABLED] = updated.dataSharingEnabled
            prefs[Keys.APP_LOCK_ENABLED] = updated.appLockEnabled
            prefs[Keys.DISPLAY_THEME_MODE] = updated.displayThemeMode
            prefs[Keys.FONT_SCALE] = updated.fontScale.coerceIn(0.85f, 1.25f)
            prefs[Keys.DEFAULT_MUSHAF_RIWAYAH] = updated.defaultMushafRiwayah
            prefs[Keys.LOW_DATA_MODE] = updated.lowDataMode
            prefs[Keys.IMMERSIVE_FULLSCREEN_ENABLED] = updated.immersiveFullscreenEnabled
            prefs[Keys.MODERN_UI_MODE_ENABLED] = updated.modernUiModeEnabled
            prefs[Keys.CHROME_FULLSCREEN_ENABLED] = updated.chromeFullscreenEnabled
            prefs[Keys.DH_ASSISTANT_FULLSCREEN_ENABLED] = updated.dhAssistantFullscreenEnabled
            prefs[Keys.VIDEO_PLAYER_FULLSCREEN_ENABLED] = updated.videoPlayerFullscreenEnabled
        }
    }

    suspend fun setRevokedRegistryJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.REVOKED_REGISTRY_JSON] = json }
    }

    suspend fun setDeviceChangeRequestsJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.DEVICE_CHANGE_REQUESTS_JSON] = json }
    }

    suspend fun setOtpRateLimitJson(json: String) {
        context.dataStore.edit { prefs -> prefs[Keys.OTP_RATE_LIMIT_JSON] = json }
    }

    suspend fun setActiveSessionToken(token: String) {
        context.dataStore.edit { prefs ->
            if (token.isBlank()) prefs.remove(Keys.ACTIVE_SESSION_TOKEN)
            else prefs[Keys.ACTIVE_SESSION_TOKEN] = token
        }
    }

    suspend fun setRemovalBlockMessage(message: String) {
        context.dataStore.edit { prefs ->
            if (message.isBlank()) prefs.remove(Keys.REMOVAL_BLOCK_MESSAGE)
            else prefs[Keys.REMOVAL_BLOCK_MESSAGE] = message
        }
    }

    suspend fun setUserAvatarsJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_AVATARS_JSON] = json
        }
    }

    suspend fun setDeviceMetadataJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEVICE_METADATA_JSON] = json
        }
    }

    suspend fun setOwnerTrashJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OWNER_TRASH_JSON] = json
        }
    }

    suspend fun setOwnerArchiveJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OWNER_ARCHIVE_JSON] = json
        }
    }

    suspend fun setOwnerUserLifecycleJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OWNER_USER_LIFECYCLE_JSON] = json
        }
    }

    suspend fun markDirectorRestoreV1Done() {
        context.dataStore.edit { prefs ->
            prefs[Keys.DIRECTOR_RESTORE_V1_DONE] = true
        }
    }

    suspend fun clearAllSessionCredentialsForRemoval(blockMessage: String) {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
            prefs[Keys.PORTAL_CREDENTIALS_VERIFIED] = false
            prefs.remove(Keys.ACTIVE_SESSION_TOKEN)
            prefs.remove(Keys.LAST_KNOWN_MEMBER_NAME)
            prefs[Keys.REMOVAL_BLOCK_MESSAGE] = blockMessage
        }
    }
}

data class NotificationPrefs(
    val attendanceAlerts: Boolean = true,
    val feeReminders: Boolean = true,
    val examUpdates: Boolean = true,
    val announcements: Boolean = true
)

data class ExtendedSettingsPrefs(
    val quietHoursEnabled: Boolean = false,
    val quietHoursLabel: String = "22:00 – 05:00",
    val notificationVibrationEnabled: Boolean = true,
    val profileVisibility: String = "SCHOOL_ONLY",
    val scoreVisibility: String = "TEACHERS_PARENTS",
    val dataSharingEnabled: Boolean = false,
    val appLockEnabled: Boolean = true,
    val displayThemeMode: String = "LIGHT",
    val fontScale: Float = 1.0f,
    val defaultMushafRiwayah: String = "HAFS",
    val lowDataMode: Boolean = false,
    val immersiveFullscreenEnabled: Boolean = false,
    val modernUiModeEnabled: Boolean = true,
    val chromeFullscreenEnabled: Boolean = true,
    val dhAssistantFullscreenEnabled: Boolean = true,
    val videoPlayerFullscreenEnabled: Boolean = true
) {
    /** Applies the all-in-one Modern UI preset or relaxes individual fullscreen flags. */
    fun withModernUiPreset(enabled: Boolean): ExtendedSettingsPrefs = copy(
        modernUiModeEnabled = enabled,
        chromeFullscreenEnabled = enabled,
        dhAssistantFullscreenEnabled = enabled,
        videoPlayerFullscreenEnabled = enabled,
        immersiveFullscreenEnabled = enabled
    )
}
