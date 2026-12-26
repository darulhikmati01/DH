package com.example.data.repository

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

const val ACCOUNT_OR_DEVICE_REMOVED_MESSAGE =
    "An cire wannan asusu ko na'ura daga DH01. (This account or device has been removed by the owner.)"

const val EMAIL_SUSPENDED_MESSAGE =
    "An dakatar da wannan imel ɗin har sai Mai Makaranta ya buɗe shi. • تم تعليق هذا البريد الإلكتروني حتى يعيد المالك تفعيله. • This email address has been suspended until the School Owner unblocks it."

fun emailSuspendedMessage(languageCode: String): String = when (languageCode.lowercase(Locale.US)) {
    "ar" -> "تم تعليق هذا البريد الإلكتروني من طرف المالك. لا يمكن تسجيل الدخول حتى يعيد المالك تفعيله."
    "en" -> "This email has been suspended by the School Owner until it is unblocked."
    else -> "An dakatar da wannan imel ɗin daga DH 01 har sai Mai Makaranta ya buɗe shi."
}

/**
 * Persistent tombstone & revoked-session registry used locally (DataStore) and in
 * Cloud Firestore (`/school_config/revoked_registry`) to guarantee that:
 * 1) Deleted users and revoked devices never resurrect during cloud snapshot merges.
 * 2) Active sessions on removed accounts or revoked devices are rejected immediately.
 */
data class RevokedSessionRegistry(
    val revokedSchoolIds: Set<String> = emptySet(),
    val revokedEmails: Set<String> = emptySet(),
    val revokedDeviceIds: Set<String> = emptySet(),
    val revokedUserIds: Set<String> = emptySet(),
    val revokedSessionTokens: Set<String> = emptySet(),
    val updatedAt: Long = 0L,
    val revokedAtByKey: Map<String, Long> = emptyMap(),
    val restoredAtByKey: Map<String, Long> = emptyMap()
) {
    fun mergeWith(other: RevokedSessionRegistry): RevokedSessionRegistry {
        val mergedRevokedAt = LinkedHashMap<String, Long>()
        (revokedAtByKey.keys + other.revokedAtByKey.keys).forEach { k ->
            val maxTs = maxOf(revokedAtByKey[k] ?: 0L, other.revokedAtByKey[k] ?: 0L)
            if (maxTs > 0L) mergedRevokedAt[k] = maxTs
        }
        val mergedRestoredAt = LinkedHashMap<String, Long>()
        (restoredAtByKey.keys + other.restoredAtByKey.keys).forEach { k ->
            val maxTs = maxOf(restoredAtByKey[k] ?: 0L, other.restoredAtByKey[k] ?: 0L)
            if (maxTs > 0L) mergedRestoredAt[k] = maxTs
        }

        fun resolveSet(
            candidates: Iterable<String>,
            normalize: (String) -> String,
            prefix: String
        ): Set<String> {
            val out = LinkedHashSet<String>()
            candidates.forEach { raw ->
                val clean = normalize(raw)
                if (clean.isBlank()) return@forEach
                val key = "$prefix:$clean"
                val revTs = mergedRevokedAt[key] ?: 0L
                val resTs = mergedRestoredAt[key] ?: 0L
                // If explicitly restored AFTER the latest revocation (or restored over an untimestamped legacy entry), drop it.
                if (resTs == 0L || revTs >= resTs) {
                    out.add(clean)
                }
            }
            return out
        }

        val resolvedIds = resolveSet(revokedSchoolIds + other.revokedSchoolIds, { it.trim().uppercase(Locale.US) }, "id")
        val resolvedEmails = resolveSet(revokedEmails + other.revokedEmails, { it.trim().lowercase(Locale.US) }, "email")
        val resolvedDevices = resolveSet(revokedDeviceIds + other.revokedDeviceIds, { it.trim() }, "device")
        val resolvedUsers = resolveSet(revokedUserIds + other.revokedUserIds, { it.trim() }, "uid")
        val resolvedTokens = resolveSet(revokedSessionTokens + other.revokedSessionTokens, { it.trim() }, "token")

        return RevokedSessionRegistry(
            revokedSchoolIds = resolvedIds,
            revokedEmails = resolvedEmails,
            revokedDeviceIds = resolvedDevices,
            revokedUserIds = resolvedUsers,
            revokedSessionTokens = resolvedTokens,
            updatedAt = maxOf(updatedAt, other.updatedAt),
            revokedAtByKey = mergedRevokedAt,
            restoredAtByKey = mergedRestoredAt
        )
    }

    fun revokeEntries(
        schoolIds: Collection<String> = emptyList(),
        emails: Collection<String> = emptyList(),
        deviceIds: Collection<String> = emptyList(),
        userIds: Collection<String> = emptyList(),
        sessionTokens: Collection<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): RevokedSessionRegistry {
        val ts = maxOf(nowMillis, updatedAt + 1L)
        val normIds = schoolIds.map { it.trim().uppercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val normEmails = emails.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val normDevices = deviceIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val normUsers = userIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val normTokens = sessionTokens.map { it.trim() }.filter { it.isNotBlank() }.toSet()

        val nextRevokedAt = LinkedHashMap(revokedAtByKey)
        normIds.forEach { nextRevokedAt["id:$it"] = ts }
        normEmails.forEach { nextRevokedAt["email:$it"] = ts }
        normDevices.forEach { nextRevokedAt["device:$it"] = ts }
        normUsers.forEach { nextRevokedAt["uid:$it"] = ts }
        normTokens.forEach { nextRevokedAt["token:$it"] = ts }

        return copy(
            revokedSchoolIds = revokedSchoolIds + normIds,
            revokedEmails = revokedEmails + normEmails,
            revokedDeviceIds = revokedDeviceIds + normDevices,
            revokedUserIds = revokedUserIds + normUsers,
            revokedSessionTokens = revokedSessionTokens + normTokens,
            updatedAt = ts,
            revokedAtByKey = nextRevokedAt
        )
    }

    fun unrevokeEntries(
        schoolIds: Collection<String> = emptyList(),
        emails: Collection<String> = emptyList(),
        deviceIds: Collection<String> = emptyList(),
        userIds: Collection<String> = emptyList(),
        sessionTokens: Collection<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): RevokedSessionRegistry {
        val ts = maxOf(nowMillis, updatedAt + 1L)
        val normIds = schoolIds.map { it.trim().uppercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val normEmails = emails.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val normDevices = deviceIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val normUsers = userIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val normTokens = sessionTokens.map { it.trim() }.filter { it.isNotBlank() }.toSet()

        val nextRestoredAt = LinkedHashMap(restoredAtByKey)
        normIds.forEach { nextRestoredAt["id:$it"] = ts }
        normEmails.forEach { nextRestoredAt["email:$it"] = ts }
        normDevices.forEach { nextRestoredAt["device:$it"] = ts }
        normUsers.forEach { nextRestoredAt["uid:$it"] = ts }
        normTokens.forEach { nextRestoredAt["token:$it"] = ts }

        return copy(
            revokedSchoolIds = revokedSchoolIds - normIds,
            revokedEmails = revokedEmails - normEmails,
            revokedDeviceIds = revokedDeviceIds - normDevices,
            revokedUserIds = revokedUserIds - normUsers,
            revokedSessionTokens = revokedSessionTokens - normTokens,
            updatedAt = ts,
            restoredAtByKey = nextRestoredAt
        )
    }

    fun isDeviceExplicitlyRestored(deviceId: String): Boolean {
        val clean = deviceId.trim()
        if (clean.isBlank() || isDeviceRevoked(clean)) return false
        val key = "device:$clean"
        val resTs = restoredAtByKey[key] ?: 0L
        val revTs = revokedAtByKey[key] ?: 0L
        return resTs > 0L && resTs > revTs
    }

    fun isUserRevoked(schoolIdNo: String, email: String, connectedGoogleEmail: String = "", userId: String = ""): Boolean {
        val cleanId = schoolIdNo.trim().uppercase(Locale.US)
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanGoogle = connectedGoogleEmail.trim().lowercase(Locale.US)
        val cleanUid = userId.trim()
        if (cleanId.isNotBlank() && cleanId in revokedSchoolIds) return true
        if (cleanEmail.isNotBlank() && cleanEmail in revokedEmails) return true
        if (cleanGoogle.isNotBlank() && cleanGoogle in revokedEmails) return true
        if (cleanUid.isNotBlank() && cleanUid in revokedUserIds) return true
        return false
    }

    fun isEmailRevoked(email: String): Boolean {
        val clean = email.trim().lowercase(Locale.US)
        return clean.isNotBlank() && clean in revokedEmails
    }

    fun isDeviceRevoked(deviceId: String): Boolean {
        val clean = deviceId.trim()
        return clean.isNotBlank() && clean in revokedDeviceIds
    }

    fun isSessionTokenRevoked(token: String): Boolean {
        val clean = token.trim()
        return clean.isNotBlank() && clean in revokedSessionTokens
    }

    fun toJson(): String {
        val obj = JSONObject()
        obj.put("revokedSchoolIds", JSONArray(revokedSchoolIds.toList().sorted()))
        obj.put("revokedEmails", JSONArray(revokedEmails.toList().sorted()))
        obj.put("revokedDeviceIds", JSONArray(revokedDeviceIds.toList().sorted()))
        obj.put("revokedUserIds", JSONArray(revokedUserIds.toList().sorted()))
        obj.put("revokedSessionTokens", JSONArray(revokedSessionTokens.toList().sorted()))
        obj.put("updatedAt", updatedAt)
        obj.put("revokedAtByKey", JSONObject().apply {
            revokedAtByKey.toSortedMap().forEach { (k, v) -> put(k, v) }
        })
        obj.put("restoredAtByKey", JSONObject().apply {
            restoredAtByKey.toSortedMap().forEach { (k, v) -> put(k, v) }
        })
        return obj.toString()
    }

    companion object {
        fun fromJson(json: String?): RevokedSessionRegistry {
            if (json.isNullOrBlank()) return RevokedSessionRegistry()
            return runCatching {
                val obj = JSONObject(json)
                RevokedSessionRegistry(
                    revokedSchoolIds = obj.optStringSet("revokedSchoolIds").map { it.uppercase(Locale.US) }.toSet(),
                    revokedEmails = obj.optStringSet("revokedEmails").map { it.lowercase(Locale.US) }.toSet(),
                    revokedDeviceIds = obj.optStringSet("revokedDeviceIds"),
                    revokedUserIds = obj.optStringSet("revokedUserIds"),
                    revokedSessionTokens = obj.optStringSet("revokedSessionTokens"),
                    updatedAt = obj.optLong("updatedAt", 0L),
                    revokedAtByKey = obj.optLongMap("revokedAtByKey"),
                    restoredAtByKey = obj.optLongMap("restoredAtByKey")
                )
            }.getOrDefault(RevokedSessionRegistry())
        }

        private fun JSONObject.optStringSet(key: String): Set<String> {
            val arr = optJSONArray(key) ?: return emptySet()
            val out = LinkedHashSet<String>()
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotBlank()) out.add(v)
            }
            return out
        }

        private fun JSONObject.optLongMap(key: String): Map<String, Long> {
            val mapObj = optJSONObject(key) ?: return emptyMap()
            val out = LinkedHashMap<String, Long>()
            val iter = mapObj.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                val v = mapObj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) out[k] = v
            }
            return out
        }
    }
}

/**
 * Persistent device-change request storing ONLY salted SHA-256 OTP hash (never plaintext OTP),
 * 10-minute expiration, brute-force attempt count, and 60-second resend cooldown.
 */
data class DeviceChangeRequestRecord(
    val requestId: String,
    val userSchoolId: String,
    val userEmail: String,
    val userFullName: String,
    val oldDeviceId: String,
    val currentDeviceLabel: String,
    val newDeviceId: String,
    val newDeviceLabel: String,
    val reason: String,
    val otpHash: String,
    val otpSalt: String,
    val otpExpiresAt: Long,
    val otpAttempts: Int = 0,
    val resendAvailableAt: Long = 0L,
    val status: String = STATUS_PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long = 0L,
    val resolvedBy: String = ""
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("requestId", requestId)
        put("userSchoolId", userSchoolId)
        put("userEmail", userEmail)
        put("userFullName", userFullName)
        put("oldDeviceId", oldDeviceId)
        put("currentDeviceLabel", currentDeviceLabel)
        put("newDeviceId", newDeviceId)
        put("newDeviceLabel", newDeviceLabel)
        put("reason", reason)
        put("otpHash", otpHash)
        put("otpSalt", otpSalt)
        put("otpExpiresAt", otpExpiresAt)
        put("otpAttempts", otpAttempts)
        put("resendAvailableAt", resendAvailableAt)
        put("status", status)
        put("createdAt", createdAt)
        put("resolvedAt", resolvedAt)
        put("resolvedBy", resolvedBy)
    }

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_VERIFIED = "VERIFIED"
        const val STATUS_REJECTED = "REJECTED"
        const val STATUS_EXPIRED = "EXPIRED"

        const val OTP_EXPIRY_MS = 10L * 60L * 1000L       // 10 minutes
        const val RESEND_COOLDOWN_MS = 60L * 1000L        // 60 seconds
        const val MAX_OTP_ATTEMPTS = 5
        const val MAX_REQUESTS_PER_HOUR = 5
        const val RATE_LIMIT_WINDOW_MS = 60L * 60L * 1000L

        fun fromJsonObject(obj: JSONObject): DeviceChangeRequestRecord = DeviceChangeRequestRecord(
            requestId = obj.optString("requestId"),
            userSchoolId = obj.optString("userSchoolId"),
            userEmail = obj.optString("userEmail"),
            userFullName = obj.optString("userFullName"),
            oldDeviceId = obj.optString("oldDeviceId"),
            currentDeviceLabel = obj.optString("currentDeviceLabel"),
            newDeviceId = obj.optString("newDeviceId"),
            newDeviceLabel = obj.optString("newDeviceLabel"),
            reason = obj.optString("reason"),
            otpHash = obj.optString("otpHash"),
            otpSalt = obj.optString("otpSalt"),
            otpExpiresAt = obj.optLong("otpExpiresAt", 0L),
            otpAttempts = obj.optInt("otpAttempts", 0),
            resendAvailableAt = obj.optLong("resendAvailableAt", 0L),
            status = obj.optString("status", STATUS_PENDING),
            createdAt = obj.optLong("createdAt", 0L),
            resolvedAt = obj.optLong("resolvedAt", 0L),
            resolvedBy = obj.optString("resolvedBy")
        )

        fun listToJson(list: List<DeviceChangeRequestRecord>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJsonObject()) }
            return arr.toString()
        }

        fun listFromJson(json: String?): List<DeviceChangeRequestRecord> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                val out = mutableListOf<DeviceChangeRequestRecord>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val rec = fromJsonObject(obj)
                    if (rec.requestId.isNotBlank()) out.add(rec)
                }
                out.sortedByDescending { it.createdAt }
            }.getOrDefault(emptyList())
        }
    }
}

object OtpRateLimitCodec {
    fun canRequestOtp(json: String?, key: String, nowMillis: Long): Boolean {
        val recent = recentTimestamps(json, key, nowMillis)
        return recent.size < DeviceChangeRequestRecord.MAX_REQUESTS_PER_HOUR
    }

    fun recordRequest(json: String?, key: String, nowMillis: Long): String {
        val root = runCatching { if (json.isNullOrBlank()) JSONObject() else JSONObject(json) }.getOrDefault(JSONObject())
        val normalizedKey = key.trim().uppercase(Locale.US)
        val filtered = recentTimestamps(root.toString(), normalizedKey, nowMillis) + nowMillis
        val arr = JSONArray()
        filtered.forEach { arr.put(it) }
        root.put(normalizedKey, arr)
        return root.toString()
    }

    private fun recentTimestamps(json: String?, key: String, nowMillis: Long): List<Long> {
        if (json.isNullOrBlank()) return emptyList()
        val normalizedKey = key.trim().uppercase(Locale.US)
        val cutoff = nowMillis - DeviceChangeRequestRecord.RATE_LIMIT_WINDOW_MS
        return runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray(normalizedKey) ?: return emptyList()
            val out = mutableListOf<Long>()
            for (i in 0 until arr.length()) {
                val ts = arr.optLong(i, 0L)
                if (ts >= cutoff) out.add(ts)
            }
            out
        }.getOrDefault(emptyList())
    }
}
