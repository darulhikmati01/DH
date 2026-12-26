package com.example.data.repository

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

/**
 * Zero-migration per-user device policy codec stored inside `UserAccountEntity.boundDeviceId`
 * (compatible with Room v13 and Firestore `/portal_accounts` `boundDeviceId.size() <= 100`).
 *
 * - Single device (default): `""` (unbound) or `"<deviceId>"` (locked to 1 device)
 * - Multiple devices (Owner-granted): `"MULTI:<2..5>"`, with active/revoked devices tracked
 *   individually in the existing `approved_devices` table.
 */
object UserDevicePolicyHelper {
    const val MULTI_PREFIX = "MULTI:"
    const val MIN_DEVICES = 1
    const val MAX_DEVICES = 5

    private val secureRandom = SecureRandom()

    fun isMultiDevicePolicy(boundDeviceId: String): Boolean {
        return boundDeviceId.trim().startsWith(MULTI_PREFIX, ignoreCase = true)
    }

    fun parseMaxDevices(boundDeviceId: String): Int {
        val trimmed = boundDeviceId.trim()
        if (!isMultiDevicePolicy(trimmed)) return MIN_DEVICES
        val rawNum = trimmed.substring(MULTI_PREFIX.length).trim().toIntOrNull() ?: return 2
        return rawNum.coerceIn(2, MAX_DEVICES)
    }

    fun encodeMaxDevices(maxDevices: Int): String {
        val clamped = maxDevices.coerceIn(MIN_DEVICES, MAX_DEVICES)
        return if (clamped <= MIN_DEVICES) "" else "$MULTI_PREFIX$clamped"
    }

    fun formatCompactBadge(boundDeviceId: String): String {
        return when {
            isMultiDevicePolicy(boundDeviceId) -> "Multi (${parseMaxDevices(boundDeviceId)})"
            boundDeviceId.isNotBlank() -> "Device Locked"
            else -> ""
        }
    }

    fun generateSixDigitTransferCode(): String {
        val num = 100_000 + secureRandom.nextInt(900_000)
        return String.format(Locale.US, "%06d", num)
    }

    fun hashTransferCode(salt: String, rawCode: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:${rawCode.trim()}".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
