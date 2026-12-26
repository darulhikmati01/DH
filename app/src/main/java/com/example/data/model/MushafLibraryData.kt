package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

enum class TajweedRule(
    val labelEn: String,
    val labelHa: String,
    val labelAr: String,
    val exampleAr: String
) {
    GHUNNAH("Ghunnah", "Gunna", "غنة", "نّ / مّ"),
    IDGHAM("Idgham", "Idgami", "إدغام", "نْ + يرملون"),
    IKHFA("Ikhfa", "Ikfa", "إخفاء", "نْ + ١٥ حرف"),
    IQLAB("Iqlab", "Iklabi", "إقلاب", "نْ + ب"),
    QALQALAH("Qalqalah", "Ƙalƙala", "قلقلة", "قُطْبُ جَدٍّ"),
    MADD_HAMZAH("Madd / Hamzah", "Madda / Hamza", "مد / همزة", "آ / ٰ / ٓ")
}

data class MushafAyah(
    val number: Int,
    val hafsArabic: String,
    val warshArabic: String,
    val hausaMeaning: String,
    val warshNote: String = ""
)

data class MushafSurah(
    val number: Int,
    val nameArabic: String,
    val nameLatin: String,
    val hausaTitle: String,
    val revelationPlace: String,
    val totalAyahsInSurah: Int,
    val juzLabel: String,
    val bismillahRequired: Boolean = true,
    val ayahs: List<MushafAyah>
)

data class ShadePalette(
    val shade: ReaderShade,
    val pageBackground: Color,
    val cardBackground: Color,
    val borderColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentColor: Color,
    val badgeBg: Color,
    val isDark: Boolean
)

object MushafLibraryData {

    const val BISMILLAH_HAFS = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    const val BISMILLAH_WARSH = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

    fun paletteFor(shade: ReaderShade): ShadePalette = when (shade) {
        ReaderShade.PARCHMENT -> ShadePalette(
            shade = shade,
            pageBackground = Color(0xFFF7F3E8),
            cardBackground = Color(0xFFFFFDF8),
            borderColor = Color(0xFFD8C9A3),
            primaryText = Color(0xFF1A241E),
            secondaryText = Color(0xFF4F5E55),
            accentColor = Color(0xFF123D2B),
            badgeBg = Color(0xFFEEE5CE),
            isDark = false
        )
        ReaderShade.SEPIA -> ShadePalette(
            shade = shade,
            pageBackground = Color(0xFFF3E7D3),
            cardBackground = Color(0xFFFAF1E2),
            borderColor = Color(0xFFCBB18B),
            primaryText = Color(0xFF2E2114),
            secondaryText = Color(0xFF6B533B),
            accentColor = Color(0xFF7D4B16),
            badgeBg = Color(0xFFE7D4B5),
            isDark = false
        )
        ReaderShade.SOFT_MINT -> ShadePalette(
            shade = shade,
            pageBackground = Color(0xFFEAF4EE),
            cardBackground = Color(0xFFF6FBF8),
            borderColor = Color(0xFFA7CDB9),
            primaryText = Color(0xFF102A20),
            secondaryText = Color(0xFF3E6454),
            accentColor = Color(0xFF0B5D3E),
            badgeBg = Color(0xFFD5EADC),
            isDark = false
        )
        ReaderShade.EMERALD_NIGHT -> ShadePalette(
            shade = shade,
            pageBackground = Color(0xFF0E1D16),
            cardBackground = Color(0xFF152A20),
            borderColor = Color(0xFF284F3F),
            primaryText = Color(0xFFF3EFE2),
            secondaryText = Color(0xFFB5CDBE),
            accentColor = Color(0xFFC9A44C),
            badgeBg = Color(0xFF1E392E),
            isDark = true
        )
    }

    /**
     * High-contrast Tajweed rule colors tuned separately for light cream (#F7F3E8)
     * and dark emerald (#0E1D16) Mushaf reading surfaces.
     */
    fun tajweedColor(rule: TajweedRule, isNightTheme: Boolean): Color = when (rule) {
        TajweedRule.GHUNNAH -> if (isNightTheme) Color(0xFF4ADE80) else Color(0xFF0B6E3D)
        TajweedRule.IDGHAM -> if (isNightTheme) Color(0xFF38BDF8) else Color(0xFF0369A1)
        TajweedRule.IKHFA -> if (isNightTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
        TajweedRule.IQLAB -> if (isNightTheme) Color(0xFFC084FC) else Color(0xFF6D28D9)
        TajweedRule.QALQALAH -> if (isNightTheme) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
        TajweedRule.MADD_HAMZAH -> if (isNightTheme) Color(0xFFF87171) else Color(0xFFB91C1C)
    }

    /**
     * Applies authentic Tajweed color-coding cues across all 6 core rules:
     * - Ghunnah (نّ / مّ — nasalization held 2 harakat)
     * - Idgham (noon sakinah / tanween followed by ي ر م ل و ن)
     * - Ikhfa (noon sakinah / tanween followed by 15 ikhfa letters, or مْ before ب)
     * - Iqlab (noon sakinah / tanween followed by ب, or small high meem \u06E2 / \u06ED)
     * - Qalqalah (ق ط ب ج د with sukoon \u0652 or Uthmani jazm \u06E1)
     * - Madd / Hamzah (آ / ٰ / ٓ / elongated hamzah markers)
     *
     * Uses color-only [SpanStyle]s so Arabic cursive ligatures and shaping never break.
     */
    fun buildTajweedAnnotatedText(arabic: String, isNightTheme: Boolean): AnnotatedString {
        val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
        val idghamLetters = setOf('ي', 'ر', 'م', 'ل', 'و', 'ن')
        val ikhfaLetters = setOf(
            'ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش',
            'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك'
        )
        val tanweenMarks = setOf('\u064B', '\u064C', '\u064D') // Fathatan, Dammatan, Kasratan
        val maddMarks = setOf('آ', '\u0670', '\u0653', '\u06E4', '\u06E5', '\u06E6')
        val hamzahLongMarks = setOf('أ', 'إ', 'ؤ', 'ئ', 'ء')
        val iqlabMarks = setOf('\u06E2', '\u06ED') // Small high / low meem
        val shadda = '\u0651'
        val sukoonMarks = setOf('\u0652', '\u06E1') // Standard sukoon + Uthmani dotless khah head
        val vowels = setOf('\u064E', '\u064F', '\u0650', '\u064B', '\u064C', '\u064D', shadda)

        data class ArabicCluster(val base: Char, val text: String)

        val clusters = ArrayList<ArabicCluster>(arabic.length)
        var i = 0
        while (i < arabic.length) {
            val ch = arabic[i]
            var end = i + 1
            while (end < arabic.length && isArabicDiacritic(arabic[end])) {
                end++
            }
            clusters.add(ArabicCluster(ch, arabic.substring(i, end)))
            i = end
        }

        fun nextMeaningfulLetter(fromIndex: Int): Char? {
            var idx = fromIndex + 1
            while (idx < clusters.size) {
                val b = clusters[idx].base
                if (b.isWhitespace() || b == 'ٱ' || b == '\u06DF' || b == '\u06E0') {
                    idx++
                    continue
                }
                if (b in '\u0621'..'\u064A' || b == 'آ') {
                    return b
                }
                idx++
            }
            return null
        }

        return buildAnnotatedString {
            for (idx in clusters.indices) {
                val cluster = clusters[idx]
                val ch = cluster.base
                val txt = cluster.text
                val hasSukoon = txt.any { it in sukoonMarks }
                val hasTanween = txt.any { it in tanweenMarks }
                val hasShadda = txt.contains(shadda)
                val hasIqlabMark = txt.any { it in iqlabMarks }
                val isNoonSakinah = ch == 'ن' && (hasSukoon || hasIqlabMark || txt.none { it in vowels })
                val isMeemSakinah = ch == 'م' && hasSukoon
                val nextLetter = if (isNoonSakinah || hasTanween || isMeemSakinah) {
                    nextMeaningfulLetter(idx)
                } else null

                val matchedRule: TajweedRule? = when {
                    // 1. Ghunnah (shadda on noon or meem)
                    (ch == 'ن' || ch == 'م') && hasShadda -> TajweedRule.GHUNNAH
                    // 2. Iqlab (small meem marker or noon sakinah / tanween before ب)
                    hasIqlabMark || ((isNoonSakinah || hasTanween) && nextLetter == 'ب') -> TajweedRule.IQLAB
                    // 3. Idgham (noon sakinah / tanween before ي ر م ل و ن)
                    (isNoonSakinah || hasTanween) && nextLetter != null && nextLetter in idghamLetters -> TajweedRule.IDGHAM
                    // 4. Ikhfa (noon sakinah / tanween before 15 ikhfa letters, or meem sakinah before ب)
                    ((isNoonSakinah || hasTanween) && nextLetter != null && nextLetter in ikhfaLetters) ||
                        (isMeemSakinah && nextLetter == 'ب') -> TajweedRule.IKHFA
                    // 5. Qalqalah (ق ط ب ج د with sukoon / Uthmani jazm)
                    ch in qalqalahLetters && hasSukoon -> TajweedRule.QALQALAH
                    // 6. Madd / Hamzah elongation cues
                    ch in maddMarks || txt.any { it in maddMarks } ||
                        (ch in hamzahLongMarks && txt.contains('\u0653')) -> TajweedRule.MADD_HAMZAH
                    else -> null
                }

                if (matchedRule != null) {
                    // Color-only SpanStyle (never change fontWeight mid-word or Arabic cursive shaping breaks)
                    withStyle(SpanStyle(color = tajweedColor(matchedRule, isNightTheme))) {
                        append(txt)
                    }
                } else {
                    append(txt)
                }
            }
        }
    }

    private fun isArabicDiacritic(c: Char): Boolean {
        val code = c.code
        return (code in 0x064B..0x065F) || code == 0x0670 || (code in 0x06D6..0x06ED)
    }

    fun toArabicIndicNumber(number: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }

    val surahs: List<MushafSurah> = listOf(
        MushafSurah(
            number = 1,
            nameArabic = "سُورَةُ الْفَاتِحَةِ",
            nameLatin = "Al-Fatihah",
            hausaTitle = "Suratul Fatiha (Buɗewa)",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 7,
            juzLabel = "Juz 1",
            bismillahRequired = false,
            ayahs = listOf(
                MushafAyah(
                    number = 1,
                    hafsArabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    warshArabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    hausaMeaning = "Da sunan Allah, Mai rahama, Mai jin ƙai.",
                    warshNote = "A riwayar Warsh, Basmalah tana raba surori ne kuma ba a ƙirga ta a matsayin aya ta farko ta Fatiha ba."
                ),
                MushafAyah(
                    number = 2,
                    hafsArabic = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                    warshArabic = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                    hausaMeaning = "Dukkan yabo ya tabbata ga Allah, Ubangijin halittu."
                ),
                MushafAyah(
                    number = 3,
                    hafsArabic = "الرَّحْمَٰنِ الرَّحِيمِ",
                    warshArabic = "الرَّحْمَٰنِ الرَّحِيمِ",
                    hausaMeaning = "Mai rahama, Mai jin ƙai."
                ),
                MushafAyah(
                    number = 4,
                    hafsArabic = "مَالِكِ يَوْمِ الدِّينِ",
                    warshArabic = "مَلِكِ يَوْمِ الدِّينِ",
                    hausaMeaning = "Mai mallakar (Sarkin) ranar sakamako.",
                    warshNote = "Hafs: «مَالِكِ» (da alif) • Warsh: «مَلِكِ» (babu alif — Sarkin ranar sakamako)."
                ),
                MushafAyah(
                    number = 5,
                    hafsArabic = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
                    warshArabic = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
                    hausaMeaning = "Kai kaɗai muke bauta wa, kuma Kai kaɗai muke neman taimako."
                ),
                MushafAyah(
                    number = 6,
                    hafsArabic = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
                    warshArabic = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
                    hausaMeaning = "Ka shiryar da mu ga tafarki madaidaici."
                ),
                MushafAyah(
                    number = 7,
                    hafsArabic = "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّآلِّينَ",
                    warshArabic = "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّآلِّينَ",
                    hausaMeaning = "Tafarkin waɗanda Ka yi musu ni'ima, ba na waɗanda aka yi fushi da su ba, kuma ba na ɓatattu ba.",
                    warshNote = "Madd Lazim Kalimi Muthaqqal a «الضَّآلِّينَ» (harakat 6 a Hafs da Warsh)."
                )
            )
        ),
        MushafSurah(
            number = 2,
            nameArabic = "آيَةُ الْكُرْسِيِّ (البقرة ٢٥٥)",
            nameLatin = "Ayat al-Kursi (2:255)",
            hausaTitle = "Ayatul Kursiyyu (Suratul Baqarah)",
            revelationPlace = "Madinah",
            totalAyahsInSurah = 1,
            juzLabel = "Juz 3",
            bismillahRequired = false,
            ayahs = listOf(
                MushafAyah(
                    number = 255,
                    hafsArabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَآءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                    warshArabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَاخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْاَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَآءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْاَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                    hausaMeaning = "Allah babu abin bautawa da gaskiya sai Shi, Rayayye, Mai tsayuwa da komai. Gyangyaɗi ba ya kama Shi, haka ma barci. Abin da ke cikin sammai da ƙasa nasa ne. Babu mai ceto a wurinSa sai da izininSa.",
                    warshNote = "Warsh: Ibdal a «تَاخُذُهُ», Naql a «الْاَرْضِ», Madd Lin Mahmuz a «بِشَيْءٍ» (4 ko 6), Madd Badal a «يَئُودُهُ» (2, 4, ko 6)."
                )
            )
        ),
        MushafSurah(
            number = 67,
            nameArabic = "سُورَةُ الْمُلْكِ (١–٥)",
            nameLatin = "Al-Mulk (1–5)",
            hausaTitle = "Suratul Mulk (Farkon Juz 29)",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 30,
            juzLabel = "Juz 29",
            ayahs = listOf(
                MushafAyah(
                    number = 1,
                    hafsArabic = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
                    warshArabic = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
                    hausaMeaning = "Albarka ta tabbata ga Wanda mulki ke hannunSa, kuma Shi Mai iko ne a kan komai.",
                    warshNote = "Warsh: Madd Lin Mahmuz a «شَيْءٍ» (harakat 4 ko 6) da Tarqiq Ra a «قَدِيرٌ»."
                ),
                MushafAyah(
                    number = 2,
                    hafsArabic = "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ",
                    warshArabic = "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ",
                    hausaMeaning = "Wanda Ya halicci mutuwa da rayuwa domin Ya jarraba ku wane ne ya fi kyakkyawan aiki.",
                    warshNote = "Warsh: Silat Mim al-Jam' idan ta haɗu da Hamzah («لِيَبْلُوَكُمُو أَيُّكُمُو أَحْسَنُ»)."
                ),
                MushafAyah(
                    number = 3,
                    hafsArabic = "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ",
                    warshArabic = "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ",
                    hausaMeaning = "Wanda Ya halicci sammai bakwai a jere; ba za ka ga wani nakasu a halittar Mai rahama ba.",
                    warshNote = "Warsh: Taqlil a kan «تَرَىٰ»."
                ),
                MushafAyah(
                    number = 4,
                    hafsArabic = "ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ",
                    warshArabic = "ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ",
                    hausaMeaning = "Sa'an nan ka sake mayar da gani sau biyu, ganin zai dawo maka yana ƙasƙantacce cikin gajiya."
                ),
                MushafAyah(
                    number = 5,
                    hafsArabic = "وَلَقَدْ زَيَّنَّا السَّمَآءَ الدُّنْيَا بِمَصَابِيحَ وَجَعَلْنَاهَا رُجُومًا لِّلشَّيَاطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ السَّعِيرِ",
                    warshArabic = "وَلَقَدْ زَيَّنَّا السَّمَآءَ الدُّنْيَا بِمَصَابِيحَ وَجَعَلْنَاهَا رُجُومًا لِّلشَّيَاطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ السَّعِيرِ",
                    hausaMeaning = "Kuma lalle Mun ƙawata saman duniya da fitilu (taurari) kuma Muka sanya su jifa ga shaiɗanu.",
                    warshNote = "Warsh: Madd Muttasil harakat 6 a «السَّمَآءَ» da Taqlil a «الدُّنْيَا»."
                )
            )
        ),
        MushafSurah(
            number = 87,
            nameArabic = "سُورَةُ الْأَعْلَىٰ",
            nameLatin = "Al-A'la",
            hausaTitle = "Suratul A'la (Juz Amma)",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 19,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "سَبِّحِ اسْمَ رَبِّكَ الْأَعْلَى", "سَبِّحِ اسْمَ رَبِّكَ الْاَعْلَىٰ", "Ka tsarkake sunan Ubangijinka Maɗaukaki.", "Warsh: Naql a «الْاَعْلَىٰ» da Taqlil a ƙarshen aya."),
                MushafAyah(2, "الَّذِي خَلَقَ فَسَوَّىٰ", "الَّذِي خَلَقَ فَسَوَّىٰ", "Wanda Ya halitta sa'an nan Ya daidaita."),
                MushafAyah(3, "وَالَّذِي قَدَّرَ فَهَدَىٰ", "وَالَّذِي قَدَّرَ فَهَدَىٰ", "Kuma Wanda Ya ƙaddara sa'an nan Ya shiryar."),
                MushafAyah(4, "وَالَّذِي أَخْرَجَ الْمَرْعَىٰ", "وَالَّذِي أَخْرَجَ الْمَرْعَىٰ", "Kuma Wanda Ya fitar da makiyaya (tsirrai)."),
                MushafAyah(5, "فَجَعَلَهُ غُثَآءً أَحْوَىٰ", "فَجَعَلَهُ غُثَآءً اَحْوَىٰ", "Sa'an nan Ya mayar da shi busasshe baƙi.", "Warsh: Naql a «غُثَآءً اَحْوَىٰ» da Madd harakat 6."),
                MushafAyah(6, "سَنُقْرِئُكَ فَلَا تَنسَىٰ", "سَنُقْرِئُكَ فَلَا تَنسَىٰ", "Za Mu karantar da kai, don haka ba za ka manta ba."),
                MushafAyah(7, "إِلَّا مَا شَآءَ اللَّهُ ۚ إِنَّهُ يَعْلَمُ الْجَهْرَ وَمَا يَخْفَىٰ", "إِلَّا مَا شَآءَ اللَّهُ ۚ إِنَّهُ يَعْلَمُ الْجَهْرَ وَمَا يَخْفَىٰ", "Sai abin da Allah Ya so; lalle Shi Ya san bayyananne da abin da ke ɓoye.")
            )
        ),
        MushafSurah(
            number = 93,
            nameArabic = "سُورَةُ الضُّحَىٰ",
            nameLatin = "Ad-Duha",
            hausaTitle = "Suratud Duha",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 11,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "وَالضُّحَىٰ", "وَالضُّحَىٰ", "Ina rantsuwa da lokacin hantsi.", "Warsh: Taqlil a kan Alif mai ruwa-ruwa a ƙarshen ayoyi."),
                MushafAyah(2, "وَاللَّيْلِ إِذَا سَجَىٰ", "وَاللَّيْلِ إِذَا سَجَىٰ", "Da dare sa'ad da ya yi shiru."),
                MushafAyah(3, "مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ", "مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ", "Ubangijinka bai bar ka ba, kuma bai ƙi ka ba."),
                MushafAyah(4, "وَلَلْآخِرَةُ خَيْرٌ لَّكَ مِنَ الْأُولَىٰ", "وَلَلَاخِرَةُ خَيْرٌ لَّكَ مِنَ الْاوُلَىٰ", "Kuma lalle Lahira ce mafi alheri a gare ka daga duniya.", "Warsh: Naql da Madd Badal a «وَلَلَاخِرَةُ» da «الْاوُلَىٰ»."),
                MushafAyah(5, "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ", "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ", "Kuma lalle Ubangijinka zai ba ka har ka yarda."),
                MushafAyah(6, "أَلَمْ يَجِدْكَ يَتِيمًا فَآوَىٰ", "أَلَمْ يَجِدْكَ يَتِيمًا فَآوَىٰ", "Ashe bai same ka maraya ba sai Ya ba ka mafaka?"),
                MushafAyah(7, "وَوَجَدَكَ ضَآلًّا فَهَدَىٰ", "وَوَجَدَكَ ضَآلًّا فَهَدَىٰ", "Kuma Ya same ka ba ka san shari'a ba sai Ya shiryar da kai."),
                MushafAyah(8, "وَوَجَدَكَ عَآئِلًا فَأَغْنَىٰ", "وَوَجَدَكَ عَآئِلًا فَأَغْنَىٰ", "Kuma Ya same ka matalauci sai Ya wadata ka."),
                MushafAyah(9, "فَأَمَّا الْيَتِيمَ فَلَا تَقْهَرْ", "فَأَمَّا الْيَتِيمَ فَلَا تَقْهَرْ", "To amma maraya, kada ka rinjaye shi."),
                MushafAyah(10, "وَأَمَّا السَّآئِلَ فَلَا تَنْهَرْ", "وَأَمَّا السَّآئِلَ فَلَا تَنْهَرْ", "Kuma mai roƙo, kada ka tsawata masa."),
                MushafAyah(11, "وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ", "وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ", "Amma ni'imar Ubangijinka, to ka bayyana ta.")
            )
        ),
        MushafSurah(
            number = 94,
            nameArabic = "سُورَةُ الشَّرْحِ",
            nameLatin = "Ash-Sharh",
            hausaTitle = "Suratush Sharh (Alam Nashrah)",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 8,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ", "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ", "Ashe ba Mu buɗe maka ƙirjinka ba?"),
                MushafAyah(2, "وَوَضَعْنَا عَنكَ وِزْرَكَ", "وَوَضَعْنَا عَنكَ وِزْرَكَ", "Kuma Muka sauke maka nauyinka."),
                MushafAyah(3, "الَّذِي أَنقَضَ ظَهْرَكَ", "الَّذِي أَنقَضَ ظَهْرَكَ", "Wanda ya nauyaya bayanka."),
                MushafAyah(4, "وَرَفَعْنَا لَكَ ذِكْرَكَ", "وَرَفَعْنَا لَكَ ذِكْرَكَ", "Kuma Muka ɗaukaka ambatonka."),
                MushafAyah(5, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "To lalle tare da tsanani akwai sauƙi."),
                MushafAyah(6, "إِنَّ مَعَ الْعُسْرِ يُسْرًا", "إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Lalle tare da tsanani akwai sauƙi."),
                MushafAyah(7, "فَإِذَا فَرَغْتَ فَانصَبْ", "فَإِذَا فَرَغْتَ فَانصَبْ", "To idan ka gama (aiki) ka dage a ibada."),
                MushafAyah(8, "وَإِلَىٰ رَبِّكَ فَارْغَب", "وَإِلَىٰ رَبِّكَ فَارْغَب", "Kuma zuwa ga Ubangijinka ka nufa.")
            )
        ),
        MushafSurah(
            number = 97,
            nameArabic = "سُورَةُ الْقَدْرِ",
            nameLatin = "Al-Qadr",
            hausaTitle = "Suratul Qadr (Daren Lailatul Qadr)",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 5,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "إِنَّآ أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "إِنَّآ أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "Lalle Mu Muka saukar da shi (Alƙur'ani) a daren Lailatul Qadr.", "Warsh: Madd Munfasil harakat 6 a «إِنَّآ أَنزَلْنَاهُ»."),
                MushafAyah(2, "وَمَآ أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ", "وَمَآ أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ", "Kuma me ya sanar da kai menene daren Lailatul Qadr?", "Warsh: Taqlil a «أَدْرَاكَ»."),
                MushafAyah(3, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنَ اَلْفِ شَهْرٍ", "Daren Lailatul Qadr ya fi watanni dubu alheri.", "Warsh: Naql a «مِّنَ اَلْفِ»."),
                MushafAyah(4, "تَنَزَّلُ الْمَلَآئِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", "تَنَزَّلُ الْمَلَآئِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", "Mala'iku da Jibril suna sauka a cikinsa da izinin Ubangijinsu da kowane al'amari."),
                MushafAyah(5, "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "Aminci ne shi har zuwa ketowar alfijir.")
            )
        ),
        MushafSurah(
            number = 103,
            nameArabic = "سُورَةُ الْعَصْرِ",
            nameLatin = "Al-Asr",
            hausaTitle = "Suratul Asr",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 3,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "وَالْعَصْرِ", "وَالْعَصْرِ", "Ina rantsuwa da zamani (lokacin la'asar)."),
                MushafAyah(2, "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ", "إِنَّ الْاِنسَانَ لَفِي خُسْرٍ", "Lalle mutum yana cikin hasara.", "Warsh: Naql a «الْاِنسَانَ»."),
                MushafAyah(3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "Sai waɗanda suka yi imani, suka yi ayyuka na ƙwarai, suka yi wa juna wasici da gaskiya da haƙuri.", "Warsh: Madd Badal a «آمَنُوا» (2, 4, ko 6).")
            )
        ),
        MushafSurah(
            number = 108,
            nameArabic = "سُورَةُ الْكَوْثَرِ",
            nameLatin = "Al-Kawthar",
            hausaTitle = "Suratul Kauthar",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 3,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "إِنَّآ أَعْطَيْنَاكَ الْكَوْثَرَ", "إِنَّآ أَعْطَيْنَاكَ الْكَوْثَرَ", "Lalle Mu Mun ba ka Kauthar (alheri mai yawa).", "Warsh: Madd Munfasil harakat 6."),
                MushafAyah(2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "Don haka ka yi sallah domin Ubangijinka kuma ka yi layya."),
                MushafAyah(3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "إِنَّ شَانِئَكَ هُوَ الْاَبْتَرُ", "Lalle maƙiyinka shi ne yankakke.", "Warsh: Naql a «الْاَبْتَرُ».")
            )
        ),
        MushafSurah(
            number = 109,
            nameArabic = "سُورَةُ الْكَافِرُونَ",
            nameLatin = "Al-Kafirun",
            hausaTitle = "Suratul Kafirun",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 6,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "قُلْ يَآ أَيُّهَا الْكَافِرُونَ", "قُلْ يَآ أَيُّهَا الْكَافِرُونَ", "Ka ce: Ya ku kafirai!", "Warsh: Taqlil a «الْكَافِرُونَ» (wajibi a riwayar Warsh)."),
                MushafAyah(2, "لَآ أَعْبُدُ مَا تَعْبُدُونَ", "لَآ أَعْبُدُ مَا تَعْبُدُونَ", "Ba na bauta wa abin da kuke bauta wa."),
                MushafAyah(3, "وَلَآ أَنتُمْ عَابِدُونَ مَآ أَعْبُدُ", "وَلَآ أَنتُمْ عَابِدُونَ مَآ أَعْبُدُ", "Kuma ku ba masu bauta wa abin da nake bauta wa ba ne."),
                MushafAyah(4, "وَلَآ أَنَا عَابِدٌ مَّا عَبَدتُّمْ", "وَلَآ أَنَا عَابِدٌ مَّا عَبَدتُّمْ", "Kuma ni ba mai bauta wa abin da kuka bauta wa ba ne."),
                MushafAyah(5, "وَلَآ أَنتُمْ عَابِدُونَ مَآ أَعْبُدُ", "وَلَآ أَنتُمْ عَابِدُونَ مَآ أَعْبُدُ", "Kuma ku ba masu bauta wa abin da nake bauta wa ba ne."),
                MushafAyah(6, "لَكُمْ دِينُكُمْ وَلِيَ دِينِ", "لَكُمْ دِينُكُمْ وَلِيَ دِينِ", "Ku kuna da addininku, ni kuma ina da addinina.", "Warsh: Fathah a kan Ya'ul Idafah «وَلِيَ دِينِ».")
            )
        ),
        MushafSurah(
            number = 110,
            nameArabic = "سُورَةُ النَّصْرِ",
            nameLatin = "An-Nasr",
            hausaTitle = "Suratun Nasr",
            revelationPlace = "Madinah",
            totalAyahsInSurah = 3,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "إِذَا جَآءَ نَصْرُ اللَّهِ وَالْفَتْحُ", "إِذَا جَآءَ نَصْرُ اللَّهِ وَالْفَتْحُ", "Idan taimakon Allah da buɗi suka zo."),
                MushafAyah(2, "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا", "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا", "Kuma ka ga mutane suna shiga addinin Allah ƙungiya-ƙungiya."),
                MushafAyah(3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "To ka tsarkake Ubangijinka da godiya, ka nemi gafararSa; lalle Shi Mai karɓar tuba ne.")
            )
        ),
        MushafSurah(
            number = 112,
            nameArabic = "سُورَةُ الْإِخْلَاصِ",
            nameLatin = "Al-Ikhlas",
            hausaTitle = "Suratul Ikhlas",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 4,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "قُلْ هُوَ اللَّهُ أَحَدٌ", "Ka ce: Shi ne Allah Makaɗaici."),
                MushafAyah(2, "اللَّهُ الصَّمَدُ", "اللَّهُ الصَّمَدُ", "Allah Wanda ake nufa da dukkan buƙatu."),
                MushafAyah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "لَمْ يَلِدْ وَلَمْ يُولَدْ", "Bai haifa ba kuma ba a haife Shi ba."),
                MushafAyah(4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "وَلَمْ يَكُن لَّهُ كُفُوًا اَحَدٌ", "Kuma babu wani mai kama da Shi ko ɗaya.", "Warsh: Naql a «كُفُوًا اَحَدٌ».")
            )
        ),
        MushafSurah(
            number = 113,
            nameArabic = "سُورَةُ الْفَلَقِ",
            nameLatin = "Al-Falaq",
            hausaTitle = "Suratul Falaq",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 5,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Ka ce: Ina neman tsari ga Ubangijin safiya."),
                MushafAyah(2, "مِن شَرِّ مَا خَلَقَ", "مِن شَرِّ مَا خَلَقَ", "Daga sharrin abin da Ya halitta."),
                MushafAyah(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "وَمِن شَرِّ غَاسِقٍ اِذَا وَقَبَ", "Da sharrin dare idan ya yi duhu.", "Warsh: Naql a «غَاسِقٍ اِذَا»."),
                MushafAyah(4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "Da sharrin masu tofi a cikin ƙulli."),
                MushafAyah(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "وَمِن شَرِّ حَاسِدٍ اِذَا حَسَدَ", "Da sharrin mai hassada idan ya yi hassada.", "Warsh: Naql a «حَاسِدٍ اِذَا».")
            )
        ),
        MushafSurah(
            number = 114,
            nameArabic = "سُورَةُ النَّاسِ",
            nameLatin = "An-Nas",
            hausaTitle = "Suratun Nas",
            revelationPlace = "Makkah",
            totalAyahsInSurah = 6,
            juzLabel = "Juz 30",
            ayahs = listOf(
                MushafAyah(1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Ka ce: Ina neman tsari ga Ubangijin mutane."),
                MushafAyah(2, "مَلِكِ النَّاسِ", "مَلِكِ النَّاسِ", "Sarkin mutane."),
                MushafAyah(3, "إِلَٰهِ النَّاسِ", "إِلَٰهِ النَّاسِ", "Abin bautawar mutane."),
                MushafAyah(4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "Daga sharrin mai wasiwasi mai laɓewa."),
                MushafAyah(5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Wanda yake sanya wasiwasi a cikin ƙirazan mutane."),
                MushafAyah(6, "مِنَ الْجِنَّةِ وَالنَّاسِ", "مِنَ الْجِنَّةِ وَالنَّاسِ", "Daga aljanu da mutane.")
            )
        )
    )
}
