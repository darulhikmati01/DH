package com.example.ui.calendar

import androidx.compose.ui.graphics.Color
import com.example.ui.i18n.AppLanguage
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

/**
 * Pure-Kotlin, API 24-safe Gregorian <-> Hijri (Islamic) dual calendar engine.
 * Avoids java.time.chrono.HijrahDate (API 26+) so devices on Android 7.0+ (minSdk 24)
 * run with zero crashes while supporting Owner moon-sighting offset (-2..+2 days).
 */
data class SimpleDate(val year: Int, val month: Int, val day: Int) : Comparable<SimpleDate> {
    override fun compareTo(other: SimpleDate): Int =
        compareValuesBy(this, other, SimpleDate::year, SimpleDate::month, SimpleDate::day)

    fun toIsoString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    companion object {
        private val ISO_REGEX = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")

        fun parseIsoOrNull(raw: String): SimpleDate? {
            val match = ISO_REGEX.find(raw.trim()) ?: return null
            val y = match.groupValues[1].toIntOrNull() ?: return null
            val m = match.groupValues[2].toIntOrNull() ?: return null
            val d = match.groupValues[3].toIntOrNull() ?: return null
            if (y !in 1900..2200 || m !in 1..12) return null
            val maxDay = DualHijriCalendar.daysInGregorianMonth(y, m)
            if (d !in 1..maxDay) return null
            return SimpleDate(y, m, d)
        }

        fun todayInLagos(): SimpleDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Lagos"))
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class HijriDate(val year: Int, val month: Int, val day: Int) {
    fun monthName(language: AppLanguage): String =
        DualHijriCalendar.hijriMonthName(month, language)

    fun format(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> "$day ${monthName(language)} $year هـ"
        else -> "$day ${monthName(language)} $year AH"
    }
}

data class DualCalendarCell(
    val gregorian: SimpleDate,
    val hijri: HijriDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean
)

enum class CalendarEventCategory(
    val storageKey: String,
    val labelEn: String,
    val labelHa: String,
    val labelAr: String,
    val color: Color
) {
    GRADUATION(
        "Graduation",
        "Graduation (Walima)",
        "Bikin Yaye Ɗalibai",
        "حفل التخرج",
        Color(0xFFB8860B)
    ),
    EXAM(
        "Exam",
        "Examinations",
        "Jarabawa",
        "الاختبارات",
        Color(0xFFC62828)
    ),
    HOLIDAY(
        "Holiday",
        "Holiday / Eid",
        "Hutu / Idi",
        "إجازة / عيد",
        Color(0xFF00695C)
    ),
    RAMADAN(
        "Ramadan",
        "Ramadan Program",
        "Shirin Ramadan",
        "برنامج رمضان",
        Color(0xFF4527A0)
    ),
    RESUMPTION(
        "Resumption",
        "Resumption",
        "Komawa Makaranta",
        "العودة للدراسة",
        Color(0xFF1565C0)
    ),
    BOARDING(
        "Boarding",
        "Boarding Students",
        "Ɗalibai Masu Kwana",
        "طلاب القسم الداخلي",
        Color(0xFF6D4C41)
    ),
    LIVE_CLASS(
        "Live Class",
        "Live Class / Video",
        "Live Class / Bidiyo",
        "حصة مباشرة",
        Color(0xFFAD1457)
    ),
    ACADEMIC(
        "Academic",
        "General Event",
        "Lamarin Makaranta",
        "نشاط مدرسي",
        Color(0xFF2E7D32)
    );

    fun localizedLabel(language: AppLanguage): String = when (language) {
        AppLanguage.HAUSA -> labelHa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromRaw(raw: String): CalendarEventCategory {
            val clean = raw.trim().lowercase(Locale.US)
            return entries.firstOrNull {
                clean == it.storageKey.lowercase(Locale.US) ||
                    clean.contains(it.name.lowercase(Locale.US))
            } ?: when {
                clean.contains("walima") || clean.contains("yaye") || clean.contains("khatm") || clean.contains("sauka") -> GRADUATION
                clean.contains("eid") || clean.contains("idi") || clean.contains("hutu") -> HOLIDAY
                clean.contains("ramadan") || clean.contains("azumi") -> RAMADAN
                clean.contains("jarab") || clean.contains("test") -> EXAM
                clean.contains("kwana") || clean.contains("board") -> BOARDING
                clean.contains("live") -> LIVE_CLASS
                clean.contains("resum") || clean.contains("komawa") -> RESUMPTION
                else -> ACADEMIC
            }
        }
    }
}

object DualHijriCalendar {

    private val HIJRI_MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"
    )

    private val HIJRI_MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val GREGORIAN_MONTHS_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val GREGORIAN_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun hijriMonthName(month: Int, language: AppLanguage): String {
        val idx = (month - 1).coerceIn(0, 11)
        return when (language) {
            AppLanguage.ARABIC -> HIJRI_MONTHS_AR[idx]
            else -> HIJRI_MONTHS_EN[idx]
        }
    }

    fun gregorianMonthName(month: Int, language: AppLanguage): String {
        val idx = (month - 1).coerceIn(0, 11)
        return when (language) {
            AppLanguage.ARABIC -> GREGORIAN_MONTHS_AR[idx]
            else -> GREGORIAN_MONTHS_EN[idx]
        }
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInGregorianMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    /**
     * Converts Gregorian date to Julian Day Number (Fliegel-Van Flandern algorithm).
     */
    fun gregorianToJdn(date: SimpleDate): Long {
        val a = (14 - date.month) / 12
        val y = date.year + 4800 - a
        val m = date.month + 12 * a - 3
        return date.day +
            ((153L * m + 2L) / 5L) +
            365L * y +
            y / 4L -
            y / 100L +
            y / 400L -
            32045L
    }

    /**
     * Converts Julian Day Number back to Gregorian SimpleDate.
     */
    fun jdnToGregorian(jdn: Long): SimpleDate {
        val l0 = jdn + 68569L
        val n = (4L * l0) / 146097L
        val l1 = l0 - (146097L * n + 3L) / 4L
        val i = (4000L * (l1 + 1L)) / 1461001L
        val l2 = l1 - (1461L * i) / 4L + 31L
        val j = (80L * l2) / 2447L
        val day = (l2 - (2447L * j) / 80L).toInt()
        val l3 = j / 11L
        val month = (j + 2L - 12L * l3).toInt()
        val year = (100L * (n - 49L) + i + l3).toInt()
        return SimpleDate(year, month, day)
    }

    /**
     * Converts Gregorian date to tabular Islamic (Hijri) date with optional moon-sighting offset.
     */
    fun gregorianToHijri(date: SimpleDate, offsetDays: Int = 0): HijriDate {
        val jd = gregorianToJdn(date) + offsetDays.coerceIn(-2, 2)
        val l = jd - 1948440L + 10632L
        val n = floor((l - 1.0) / 10631.0).toLong()
        val l1 = l - 10631L * n + 354L
        val j = floor((10985.0 - l1) / 5316.0).toLong() *
            floor((50.0 * l1) / 17719.0).toLong() +
            floor(l1 / 5670.0).toLong() *
            floor((43.0 * l1) / 15238.0).toLong()
        val l2 = l1 -
            floor((30.0 - j) / 15.0).toLong() *
            floor((17719.0 * j) / 50.0).toLong() -
            floor(j / 16.0).toLong() *
            floor((15238.0 * j) / 43.0).toLong() + 29L
        val month = floor((24.0 * l2) / 709.0).toInt()
        val day = (l2 - floor((709.0 * month) / 24.0).toLong()).toInt()
        val year = (30L * n + j - 30L).toInt()
        return HijriDate(
            year = year,
            month = month.coerceIn(1, 12),
            day = day.coerceIn(1, 30)
        )
    }

    /**
     * Day of week where Sunday = 0, Monday = 1, ..., Saturday = 6.
     */
    fun dayOfWeekSundayZero(date: SimpleDate): Int {
        val jdn = gregorianToJdn(date)
        return ((jdn + 1L) % 7L).toInt().let { if (it < 0) it + 7 else it }
    }

    fun plusMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + delta
        val newYear = floor(total / 12.0).toInt()
        val newMonth = total - newYear * 12 + 1
        return newYear to newMonth
    }

    /**
     * Builds a 42-cell (6x7) dual Hijri + Gregorian calendar grid for the given Gregorian month.
     */
    fun buildMonthGrid(
        year: Int,
        month: Int,
        hijriOffsetDays: Int = 0,
        today: SimpleDate = SimpleDate.todayInLagos()
    ): List<DualCalendarCell> {
        val firstOfMonth = SimpleDate(year, month, 1)
        val firstJdn = gregorianToJdn(firstOfMonth)
        val leadingOffset = dayOfWeekSundayZero(firstOfMonth)
        val gridStartJdn = firstJdn - leadingOffset
        return (0 until 42).map { index ->
            val gDate = jdnToGregorian(gridStartJdn + index)
            val hDate = gregorianToHijri(gDate, hijriOffsetDays)
            DualCalendarCell(
                gregorian = gDate,
                hijri = hDate,
                isCurrentMonth = gDate.year == year && gDate.month == month,
                isToday = gDate == today
            )
        }
    }
}
