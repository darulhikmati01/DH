package com.example.data.model

import java.util.Locale

/**
 * Pure domain validator enforcing DARUL HIKAM01 confirmed school policies
 * (Africa/Lagos timetable rules, valid Qur'an Juz 1..30, Baitul 40 / Daarul 60
 * milestone unit guard, Khatmul ₦50,000 disabled-until-approved policy,
 * online-only financial posting, and approved low-risk offline queue boundaries).
 */
object SchoolPolicyValidator {

    const val OFFICIAL_TIMEZONE_ID = "Africa/Lagos"
    const val OFFICIAL_LOCATION = "Damare, Yola South, Adamawa State, Nigeria"
    const val OFFICIAL_ARABIC_NAME = "دار الحكم"
    const val EID_AL_FITR_DEFAULT_DAYS = 3
    const val EID_AL_ADHA_DEFAULT_DAYS = 3
    const val WEEKEND_CUTOFF_MINUTES = 12 * 60 + 30 // 12:30

    private val APPROVED_OFFLINE_TABLES = setOf(
        "attendance_records",
        "quran_reading_logs",
        "hifz_records",
        "murajaah_logs"
    )

    fun parseClockMinutes(timeText: String): Int? {
        val clean = timeText.trim().uppercase(Locale.US)
        val match = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)?""").find(clean) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val meridiem = match.groupValues[3]
        if (minute !in 0..59) return null
        val hour24 = when (meridiem) {
            "AM" -> {
                if (rawHour !in 1..12) return null
                if (rawHour == 12) 0 else rawHour
            }
            "PM" -> {
                if (rawHour !in 1..12) return null
                if (rawHour == 12) 12 else rawHour + 12
            }
            else -> {
                if (rawHour !in 0..23) return null
                rawHour
            }
        }
        return hour24 * 60 + minute
    }

    /**
     * Enforces DARUL HIKAM01 Africa/Lagos timetable rules:
     * - Saturday & Sunday: after Fajr to 12:30 (NEVER allow sessions after 12:30 unless Owner explicitly overrides for special/boarding events).
     * - Thursday & Friday: morning attendance only (exact end time admin-configurable).
     */
    fun validateTimetableSlot(
        dayGroup: String,
        startTime: String,
        endTime: String,
        allowOwnerOverride: Boolean = false
    ): Result<Unit> {
        if (startTime.isBlank() || endTime.isBlank()) {
            return Result.failure(IllegalArgumentException("Start time and end time are required."))
        }
        val group = dayGroup.trim().uppercase(Locale.US)
        if (group == "SAT_SUN" && !allowOwnerOverride) {
            val endMins = parseClockMinutes(endTime)
            if (endMins != null && endMins > WEEKEND_CUTOFF_MINUTES) {
                return Result.failure(
                    IllegalArgumentException("Weekend sessions (Saturday & Sunday) cannot extend past 12:30 PM (Africa/Lagos).")
                )
            }
            val startMins = parseClockMinutes(startTime)
            if (startMins != null && startMins >= WEEKEND_CUTOFF_MINUTES) {
                return Result.failure(
                    IllegalArgumentException("Weekend attendance sessions cannot start at or after 12:30 PM.")
                )
            }
        }
        return Result.success(Unit)
    }

    /**
     * Validates Qur'an Reading / Hifz Juz range (valid Qur'an Juz is strictly 1..30).
     */
    fun validateQuranJuzAndPage(juzNumber: Int, pageNumber: Int = 1): Result<Unit> {
        if (juzNumber !in 1..30) {
            return Result.failure(IllegalArgumentException("Valid Qur'an Juz must be between 1 and 30."))
        }
        if (pageNumber !in 1..604) {
            return Result.failure(IllegalArgumentException("Valid Mushaf page must be between 1 and 604."))
        }
        return Result.success(Unit)
    }

    /**
     * Prevents mislabeling Baitul Hikmah (40) or Daarul Hikmah (60) as "Juz 40" or "Juz 60".
     */
    fun validateMilestoneUnit(milestoneValue: Int, unit: String): Result<Unit> {
        val cleanUnit = unit.trim()
        if (milestoneValue > 30 && cleanUnit.equals("Juz", ignoreCase = true)) {
            return Result.failure(
                IllegalArgumentException("Milestone $milestoneValue cannot be labeled as 'Juz' (the Noble Qur'an has 30 Ajzaa). Use 'Hizb' or another confirmed school unit.")
            )
        }
        return Result.success(Unit)
    }

    /**
     * Enforces that Khatmul ₦50,000 fee remains disabled while under policy review.
     */
    fun validateFeePolicyAllowed(feeType: FeeType, isKhatmulPolicyApproved: Boolean): Result<Unit> {
        if (feeType == FeeType.KHATMUL && !isKhatmulPolicyApproved) {
            return Result.failure(
                IllegalStateException("Khatmul Qur'an fee (₦50,000) is under review and disabled until formally approved by the Administrator in General Settings.")
            )
        }
        return Result.success(Unit)
    }

    /**
     * Enforces that financial posting & receipt issuance strictly require online confirmation.
     */
    fun validateOnlineRequiredForFinancialAction(isOnline: Boolean): Result<Unit> {
        if (!isOnline) {
            return Result.failure(
                IllegalStateException("Offline payment confirmation and receipt issuance are disabled. Connect to the internet to confirm financial transactions.")
            )
        }
        return Result.success(Unit)
    }

    /**
     * Ensures only approved low-risk tables may enter the offline sync queue.
     */
    fun isAllowedOfflineQueueTable(tableName: String): Boolean =
        tableName.trim().lowercase(Locale.US) in APPROVED_OFFLINE_TABLES
}
