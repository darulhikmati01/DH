package com.example.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Locale

const val DEVICE_NOT_REGISTERED_MESSAGE =
    "This device is not registered for DH01. Request a device change or owner approval."

const val MANDATORY_PHOTO_ERROR_MESSAGE =
    "Hoton profile yana wajibi ga kowane mai amfani (ciki har da Owner). / Profile photo is required for all accounts, including the Owner."

/**
 * Rich device metadata captured on registration, login, and session heartbeat.
 * Stored in DataStore AND mirrored into cloud live_state so the Owner Device
 * Management panel shows full device details across devices and after Clear App Data.
 */
data class DeviceMetadataRecord(
    val deviceId: String,
    val deviceName: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val boardHardware: String = "",
    val platform: String = "Android",
    val osVersion: String = "",
    val viewportInfo: String = "",
    val timeZoneId: String = "",
    val languageTag: String = "",
    val capturedAt: Long = System.currentTimeMillis(),
    val lastSeenLabel: String = ""
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("deviceId", deviceId)
        put("deviceName", deviceName)
        put("manufacturer", manufacturer)
        put("model", model)
        put("boardHardware", boardHardware)
        put("platform", platform)
        put("osVersion", osVersion)
        put("viewportInfo", viewportInfo)
        put("timeZoneId", timeZoneId)
        put("languageTag", languageTag)
        put("capturedAt", capturedAt)
        put("lastSeenLabel", lastSeenLabel)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): DeviceMetadataRecord? {
            val id = obj.optString("deviceId").trim()
            if (id.isBlank()) return null
            return DeviceMetadataRecord(
                deviceId = id,
                deviceName = obj.optString("deviceName"),
                manufacturer = obj.optString("manufacturer"),
                model = obj.optString("model"),
                boardHardware = obj.optString("boardHardware"),
                platform = obj.optString("platform").ifBlank { "Android" },
                osVersion = obj.optString("osVersion"),
                viewportInfo = obj.optString("viewportInfo"),
                timeZoneId = obj.optString("timeZoneId"),
                languageTag = obj.optString("languageTag"),
                capturedAt = obj.optLong("capturedAt", 0L),
                lastSeenLabel = obj.optString("lastSeenLabel")
            )
        }

        fun mapFromJson(jsonStr: String?): Map<String, DeviceMetadataRecord> {
            if (jsonStr.isNullOrBlank()) return emptyMap()
            return runCatching {
                val root = JSONObject(jsonStr)
                val out = LinkedHashMap<String, DeviceMetadataRecord>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val rec = fromJsonObject(obj) ?: continue
                    out[rec.deviceId] = rec
                }
                out
            }.getOrDefault(emptyMap())
        }

        fun mapToJson(map: Map<String, DeviceMetadataRecord>): String {
            val root = JSONObject()
            map.values.sortedByDescending { it.capturedAt }.take(80).forEach { rec ->
                root.put(rec.deviceId, rec.toJsonObject())
            }
            return root.toString()
        }

        fun upsert(existingJson: String?, record: DeviceMetadataRecord): String {
            val merged = LinkedHashMap(mapFromJson(existingJson))
            val prev = merged[record.deviceId]
            merged[record.deviceId] = if (prev == null) {
                record
            } else {
                record.copy(
                    deviceName = record.deviceName.ifBlank { prev.deviceName },
                    manufacturer = record.manufacturer.ifBlank { prev.manufacturer },
                    model = record.model.ifBlank { prev.model },
                    boardHardware = record.boardHardware.ifBlank { prev.boardHardware },
                    platform = record.platform.ifBlank { prev.platform },
                    osVersion = record.osVersion.ifBlank { prev.osVersion },
                    viewportInfo = record.viewportInfo.ifBlank { prev.viewportInfo },
                    timeZoneId = record.timeZoneId.ifBlank { prev.timeZoneId },
                    languageTag = record.languageTag.ifBlank { prev.languageTag },
                    lastSeenLabel = record.lastSeenLabel.ifBlank { prev.lastSeenLabel }
                )
            }
            return mapToJson(merged)
        }

        fun mergeJson(localJson: String?, cloudJson: String?): String {
            val local = mapFromJson(localJson)
            val cloud = mapFromJson(cloudJson)
            if (cloud.isEmpty()) return mapToJson(local)
            val merged = LinkedHashMap<String, DeviceMetadataRecord>()
            (local.keys + cloud.keys).forEach { key ->
                val l = local[key]
                val c = cloud[key]
                merged[key] = when {
                    l == null -> c!!
                    c == null -> l
                    c.capturedAt >= l.capturedAt -> c.copy(
                        viewportInfo = c.viewportInfo.ifBlank { l.viewportInfo },
                        boardHardware = c.boardHardware.ifBlank { l.boardHardware },
                        timeZoneId = c.timeZoneId.ifBlank { l.timeZoneId },
                        languageTag = c.languageTag.ifBlank { l.languageTag }
                    )
                    else -> l.copy(
                        viewportInfo = l.viewportInfo.ifBlank { c.viewportInfo },
                        boardHardware = l.boardHardware.ifBlank { c.boardHardware },
                        timeZoneId = l.timeZoneId.ifBlank { c.timeZoneId },
                        languageTag = l.languageTag.ifBlank { c.languageTag }
                    )
                }
            }
            return mapToJson(merged)
        }
    }
}

/**
 * Computes a deterministic device signature derived from ANDROID_ID + hardware traits.
 * Because ANDROID_ID is scoped per signing-key & OS user (not app storage), this token
 * survives Android "Clear App Data" and prevents bypassing device locks via storage wipe.
 */
object DeterministicDeviceFingerprint {
    fun compute(
        androidId: String,
        manufacturer: String,
        model: String,
        device: String,
        board: String,
        hardware: String,
        brand: String
    ): String {
        val cleanAndroidId = androidId.trim().lowercase(Locale.US)
        if (cleanAndroidId.isBlank() || cleanAndroidId == "9774d56d682e549c") {
            return ""
        }
        val seed = listOf(
            cleanAndroidId,
            manufacturer.trim().lowercase(Locale.US),
            model.trim().lowercase(Locale.US),
            device.trim().lowercase(Locale.US),
            board.trim().lowercase(Locale.US),
            hardware.trim().lowercase(Locale.US),
            brand.trim().lowercase(Locale.US)
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val hex = digest.take(8).joinToString("") { "%02X".format(it) }
        return "DH-DEV-$hex"
    }
}

/**
 * Zero-migration profile avatar registry stored in DataStore and mirrored in cloud live_state.
 * Keys are normalized uppercase School IDs (or lowercase emails when no School ID exists).
 */
object UserAvatarCodec {
    private const val MAX_AVATAR_DATA_URL_CHARS = 180_000

    fun isValidAvatarValue(value: String?): Boolean {
        val clean = value?.trim().orEmpty()
        if (clean.isBlank()) return false
        if (clean.length > MAX_AVATAR_DATA_URL_CHARS) return false
        return clean.startsWith("data:image/", ignoreCase = true) && clean.contains(";base64,") ||
            clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("http://", ignoreCase = true)
    }

    fun normalizeKey(raw: String): String = raw.trim().uppercase(Locale.US)

    fun mapFromJson(jsonStr: String?): Map<String, String> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(jsonStr)
            val out = LinkedHashMap<String, String>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = root.optString(k).trim()
                if (k.isNotBlank() && isValidAvatarValue(v)) {
                    out[normalizeKey(k)] = v
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun mapToJson(map: Map<String, String>): String {
        val root = JSONObject()
        map.entries.forEach { (k, v) ->
            if (k.isNotBlank() && isValidAvatarValue(v)) {
                root.put(normalizeKey(k), v.trim())
            }
        }
        return root.toString()
    }

    fun lookupAvatar(
        avatarsMap: Map<String, String>,
        schoolIdNo: String,
        email: String = "",
        connectedGoogleEmail: String = ""
    ): String {
        val candidates = listOf(schoolIdNo, email, connectedGoogleEmail)
            .map { normalizeKey(it) }
            .filter { it.isNotBlank() }
        candidates.forEach { key ->
            val found = avatarsMap[key]
            if (isValidAvatarValue(found)) return found!!
        }
        return ""
    }

    fun setAvatar(existingJson: String?, key: String, avatarDataUrl: String): String {
        val cleanKey = normalizeKey(key)
        require(cleanKey.isNotBlank()) { "User key is required for profile photo." }
        require(isValidAvatarValue(avatarDataUrl)) { MANDATORY_PHOTO_ERROR_MESSAGE }
        val mutable = LinkedHashMap(mapFromJson(existingJson))
        mutable[cleanKey] = avatarDataUrl.trim()
        return mapToJson(mutable)
    }

    fun removeKeys(existingJson: String?, keysToRemove: Collection<String>): String {
        val mutable = LinkedHashMap(mapFromJson(existingJson))
        keysToRemove.map { normalizeKey(it) }.filter { it.isNotBlank() }.forEach { mutable.remove(it) }
        return mapToJson(mutable)
    }

    fun mergeAvatarMaps(localJson: String?, cloudJson: String?): String {
        val local = mapFromJson(localJson)
        val cloud = mapFromJson(cloudJson)
        val merged = LinkedHashMap<String, String>()
        merged.putAll(cloud)
        // Prefer local non-empty updates over older cloud entries if both exist and differ.
        merged.putAll(local)
        return mapToJson(merged)
    }
}

/**
 * Crops, zooms, pans, and compresses a user profile photo to a compact JPEG data URL
 * so it syncs reliably inside cloud live_state while staying crisp in circular avatars.
 */
object AvatarBitmapEncoder {
    fun cropZoomAndEncodeJpegDataUrl(
        source: Bitmap,
        zoom: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        targetSize: Int = 256
    ): String {
        val safeZoom = zoom.coerceIn(1f, 3f)
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val baseSquare = minOf(srcW, srcH).toFloat()
        val cropSize = (baseSquare / safeZoom).coerceAtLeast(16f)

        val maxShiftX = ((srcW - cropSize) / 2f).coerceAtLeast(0f)
        val maxShiftY = ((srcH - cropSize) / 2f).coerceAtLeast(0f)
        val centerX = (srcW / 2f) + (panX.coerceIn(-1f, 1f) * maxShiftX)
        val centerY = (srcH / 2f) + (panY.coerceIn(-1f, 1f) * maxShiftY)

        val left = (centerX - cropSize / 2f).toInt().coerceIn(0, (srcW - 1).coerceAtLeast(0))
        val top = (centerY - cropSize / 2f).toInt().coerceIn(0, (srcH - 1).coerceAtLeast(0))
        val right = (left + cropSize.toInt()).coerceIn(left + 1, srcW)
        val bottom = (top + cropSize.toInt()).coerceIn(top + 1, srcH)

        val output = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left, top, right, bottom),
            Rect(0, 0, targetSize, targetSize),
            paint
        )

        var quality = 82
        var bytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            output.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            bytes = baos.toByteArray()
            quality -= 12
        } while (bytes.size > 40_000 && quality >= 34)

        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (!output.isRecycled) output.recycle()
        return "data:image/jpeg;base64,$b64"
    }

    fun decodeDataUrlToBitmap(dataUrl: String?): Bitmap? {
        val clean = dataUrl?.trim().orEmpty()
        val marker = ";base64,"
        val idx = clean.indexOf(marker, ignoreCase = true)
        if (idx < 0) return null
        return runCatching {
            val b64 = clean.substring(idx + marker.length)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
