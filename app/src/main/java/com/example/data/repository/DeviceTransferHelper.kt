package com.example.data.repository

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

/**
 * Pure-Kotlin helper for Owner-only WhatsApp-style Device 1 -> Device 2 transfer.
 *
 * Security design:
 * - Generates a cryptographically random 6-digit transfer code using SecureRandom.
 * - Stores ONLY a random-salted SHA-256 hash of the code (never plaintext in Room or Firestore).
 * - Enforces a strict 10-minute expiry window and single-use ("PENDING" -> "USED" / "CANCELLED").
 * - Uses constant-time hash comparison to prevent timing leaks.
 */
object DeviceTransferHelper {
    const val TRANSFER_EXPIRY_MILLIS: Long = 10L * 60L * 1000L
    const val STATUS_PENDING = "PENDING"
    const val STATUS_USED = "USED"
    const val STATUS_CANCELLED = "CANCELLED"

    data class OwnerDeviceTransferRecord(
        val transferId: String,
        val codeSaltHex: String,
        val codeHashHex: String,
        val sourceDeviceId: String,
        val sourceDeviceName: String,
        val createdAtMillis: Long,
        val expiresAtMillis: Long,
        val status: String = STATUS_PENDING,
        val targetDeviceId: String = "",
        val targetDeviceName: String = "",
        val usedAtMillis: Long = 0L
    )

    fun generateSixDigitCode(random: SecureRandom = SecureRandom()): String {
        val number = random.nextInt(1_000_000)
        return String.format(Locale.US, "%06d", number)
    }

    fun formatCodeForDisplay(code: String): String {
        val digits = code.filter { it.isDigit() }.take(6)
        return if (digits.length == 6) "${digits.substring(0, 3)} ${digits.substring(3, 6)}" else digits
    }

    fun generateSaltHex(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashTransferCode(code: String, saltHex: String): String {
        val normalized = code.filter { it.isDigit() }
        val payload = "dh_owner_xfer_v1:$saltHex:$normalized".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun createPendingRecord(
        sourceDeviceId: String,
        sourceDeviceName: String,
        rawCode: String,
        nowMillis: Long = System.currentTimeMillis(),
        random: SecureRandom = SecureRandom()
    ): OwnerDeviceTransferRecord {
        val saltHex = generateSaltHex(random)
        val cleanCode = rawCode.filter { it.isDigit() }
        require(cleanCode.length == 6) { "Transfer code must be exactly 6 digits." }
        return OwnerDeviceTransferRecord(
            transferId = "DH-XFER-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase(Locale.US)}",
            codeSaltHex = saltHex,
            codeHashHex = hashTransferCode(cleanCode, saltHex),
            sourceDeviceId = sourceDeviceId.trim(),
            sourceDeviceName = sourceDeviceName.trim().ifBlank { "Owner Device 1" }.take(120),
            createdAtMillis = nowMillis,
            expiresAtMillis = nowMillis + TRANSFER_EXPIRY_MILLIS,
            status = STATUS_PENDING
        )
    }

    fun isExpired(record: OwnerDeviceTransferRecord, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return nowMillis > record.expiresAtMillis
    }

    fun verifyCode(
        record: OwnerDeviceTransferRecord,
        inputCode: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (record.status != STATUS_PENDING) return false
        if (isExpired(record, nowMillis)) return false
        val digits = inputCode.filter { it.isDigit() }
        if (digits.length != 6) return false
        val actualHash = hashTransferCode(digits, record.codeSaltHex)
        return constantTimeEquals(actualHash, record.codeHashHex)
    }

    fun markUsed(
        record: OwnerDeviceTransferRecord,
        targetDeviceId: String,
        targetDeviceName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): OwnerDeviceTransferRecord {
        return record.copy(
            status = STATUS_USED,
            targetDeviceId = targetDeviceId.trim(),
            targetDeviceName = targetDeviceName.trim().ifBlank { "Owner Device 2" }.take(120),
            usedAtMillis = nowMillis
        )
    }

    fun markCancelled(
        record: OwnerDeviceTransferRecord,
        nowMillis: Long = System.currentTimeMillis()
    ): OwnerDeviceTransferRecord {
        return record.copy(
            status = STATUS_CANCELLED,
            usedAtMillis = nowMillis
        )
    }

    fun toJson(record: OwnerDeviceTransferRecord): String {
        fun esc(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")
        return buildString {
            append('{')
            append("\"transferId\":\"").append(esc(record.transferId)).append("\",")
            append("\"codeSaltHex\":\"").append(esc(record.codeSaltHex)).append("\",")
            append("\"codeHashHex\":\"").append(esc(record.codeHashHex)).append("\",")
            append("\"sourceDeviceId\":\"").append(esc(record.sourceDeviceId)).append("\",")
            append("\"sourceDeviceName\":\"").append(esc(record.sourceDeviceName)).append("\",")
            append("\"createdAtMillis\":").append(record.createdAtMillis).append(',')
            append("\"expiresAtMillis\":").append(record.expiresAtMillis).append(',')
            append("\"status\":\"").append(esc(record.status)).append("\",")
            append("\"targetDeviceId\":\"").append(esc(record.targetDeviceId)).append("\",")
            append("\"targetDeviceName\":\"").append(esc(record.targetDeviceName)).append("\",")
            append("\"usedAtMillis\":").append(record.usedAtMillis)
            append('}')
        }
    }

    fun fromJson(json: String?): OwnerDeviceTransferRecord? {
        if (json.isNullOrBlank()) return null
        fun extractString(key: String): String? {
            val regex = Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
            val match = regex.find(json) ?: return null
            return match.groupValues[1]
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        }
        fun extractLong(key: String): Long? {
            val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
            return regex.find(json)?.groupValues?.get(1)?.toLongOrNull()
        }
        val transferId = extractString("transferId")?.takeIf { it.isNotBlank() } ?: return null
        val codeSaltHex = extractString("codeSaltHex")?.takeIf { it.isNotBlank() } ?: return null
        val codeHashHex = extractString("codeHashHex")?.takeIf { it.isNotBlank() } ?: return null
        val sourceDeviceId = extractString("sourceDeviceId").orEmpty()
        val sourceDeviceName = extractString("sourceDeviceName").orEmpty()
        val createdAtMillis = extractLong("createdAtMillis") ?: 0L
        val expiresAtMillis = extractLong("expiresAtMillis") ?: 0L
        val status = extractString("status") ?: STATUS_CANCELLED
        val targetDeviceId = extractString("targetDeviceId").orEmpty()
        val targetDeviceName = extractString("targetDeviceName").orEmpty()
        val usedAtMillis = extractLong("usedAtMillis") ?: 0L
        return OwnerDeviceTransferRecord(
            transferId = transferId,
            codeSaltHex = codeSaltHex,
            codeHashHex = codeHashHex,
            sourceDeviceId = sourceDeviceId,
            sourceDeviceName = sourceDeviceName,
            createdAtMillis = createdAtMillis,
            expiresAtMillis = expiresAtMillis,
            status = status,
            targetDeviceId = targetDeviceId,
            targetDeviceName = targetDeviceName,
            usedAtMillis = usedAtMillis
        )
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
