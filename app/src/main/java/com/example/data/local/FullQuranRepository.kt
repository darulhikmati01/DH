package com.example.data.local

import android.content.Context
import com.example.data.model.MushafRiwayah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class QuranSurahMeta(
    val number: Int,
    val nameArabic: String,
    val nameLatin: String,
    val translationEn: String,
    val revelationPlace: String,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int,
    val startHizb: Int
)

data class QuranJuzMeta(
    val number: Int,
    val startPage: Int,
    val startSurah: Int,
    val startAyah: Int,
    val startHizb: Int
)

data class QuranHizbMeta(
    val number: Int,
    val juz: Int,
    val startPage: Int,
    val startSurah: Int,
    val startAyah: Int
)

data class FullQuranIndex(
    val totalSurahs: Int,
    val totalAyahs: Int,
    val totalPages: Int,
    val totalJuz: Int,
    val totalHizb: Int,
    val surahs: List<QuranSurahMeta>,
    val juzs: List<QuranJuzMeta>,
    val hizbs: List<QuranHizbMeta>
) {
    fun surahByNumber(number: Int): QuranSurahMeta? =
        surahs.getOrNull(number - 1)?.takeIf { it.number == number }
            ?: surahs.firstOrNull { it.number == number }
}

data class FullQuranAyah(
    val surahNumber: Int,
    val ayahNumber: Int,
    val hafsArabic: String,
    val warshArabic: String,
    val hausaText: String,
    val englishText: String,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int
) {
    val hizb: Int get() = ((hizbQuarter - 1) / 4) + 1
    val isHizbStart: Boolean get() = hizbQuarter in 1..240 && ((hizbQuarter - 1) % 4 == 0)
    val isQuarterStart: Boolean get() = true
}

data class QuranSearchHit(
    val surahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val ayahNumber: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val previewText: String,
    val isArabicPreview: Boolean
)

class FullQuranCorpus(
    val index: FullQuranIndex,
    val ayahsBySurah: Map<Int, List<FullQuranAyah>>,
    val ayahsByPage: Map<Int, List<FullQuranAyah>>,
    val ayahsByJuz: Map<Int, List<FullQuranAyah>>,
    val ayahsByHizb: Map<Int, List<FullQuranAyah>>,
    val allAyahs: List<FullQuranAyah>
) {
    fun searchAyahs(
        query: String,
        riwayah: MushafRiwayah,
        maxResults: Int = 35
    ): List<QuranSearchHit> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        val normQuery = FullQuranRepository.normalizeForSearch(trimmed)
        if (normQuery.isEmpty()) return emptyList()
        val queryLooksArabic = trimmed.any { it in '\u0600'..'\u06FF' }

        val hits = ArrayList<QuranSearchHit>(maxResults)
        for (ayah in allAyahs) {
            if (hits.size >= maxResults) break
            val surahMeta = index.surahByNumber(ayah.surahNumber) ?: continue
            val matchedPreview: Pair<String, Boolean>? = when {
                queryLooksArabic -> {
                    val arText = if (riwayah == MushafRiwayah.HAFS) ayah.hafsArabic else ayah.warshArabic
                    if (FullQuranRepository.normalizeForSearch(arText).contains(normQuery)) {
                        arText to true
                    } else null
                }
                else -> {
                    when {
                        ayah.hausaText.contains(trimmed, ignoreCase = true) -> ayah.hausaText to false
                        ayah.englishText.contains(trimmed, ignoreCase = true) -> ayah.englishText to false
                        else -> null
                    }
                }
            }
            if (matchedPreview != null) {
                hits.add(
                    QuranSearchHit(
                        surahNumber = ayah.surahNumber,
                        surahNameLatin = surahMeta.nameLatin,
                        surahNameArabic = surahMeta.nameArabic,
                        ayahNumber = ayah.ayahNumber,
                        page = ayah.page,
                        juz = ayah.juz,
                        hizb = ayah.hizb,
                        previewText = matchedPreview.first,
                        isArabicPreview = matchedPreview.second
                    )
                )
            }
        }
        return hits
    }
}

data class MushafReadingPrefs(
    val lastPage: Int = 1,
    val lastSurah: Int = 1,
    val lastJuz: Int = 1,
    val lastHizb: Int = 1,
    val bookmarkedPages: Set<Int> = emptySet(),
    val bookmarkedSurahs: Set<Int> = setOf(1, 2)
)

object FullQuranRepository {
    private const val PREFS_NAME = "dh01_mushaf_reader_prefs"
    private const val KEY_LAST_PAGE = "last_page"
    private const val KEY_LAST_SURAH = "last_surah"
    private const val KEY_LAST_JUZ = "last_juz"
    private const val KEY_LAST_HIZB = "last_hizb"
    private const val KEY_BOOKMARKED_PAGES = "bookmarked_pages"
    private const val KEY_BOOKMARKED_SURAHS = "bookmarked_surahs"

    private val loadMutex = Mutex()

    @Volatile
    private var cachedIndex: FullQuranIndex? = null

    @Volatile
    private var cachedCorpus: FullQuranCorpus? = null

    suspend fun getIndex(context: Context): FullQuranIndex {
        cachedIndex?.let { return it }
        return withContext(Dispatchers.IO) {
            loadMutex.withLock {
                cachedIndex?.let { return@withLock it }
                val raw = context.applicationContext.assets.open("quran/quran_index.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseIndexJson(raw).also { cachedIndex = it }
            }
        }
    }

    suspend fun getCorpus(context: Context): FullQuranCorpus {
        cachedCorpus?.let { return it }
        return withContext(Dispatchers.IO) {
            loadMutex.withLock {
                cachedCorpus?.let { return@withLock it }
                val appContext = context.applicationContext
                val index = cachedIndex ?: run {
                    val rawIdx = appContext.assets.open("quran/quran_index.json")
                        .bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseIndexJson(rawIdx).also { cachedIndex = it }
                }

                val hafsRaw = appContext.assets.open("quran/quran_hafs.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val warshRaw = appContext.assets.open("quran/quran_warsh.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val haRaw = appContext.assets.open("quran/quran_ha.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val enRaw = appContext.assets.open("quran/quran_en.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }

                val hafsArr = JSONArray(hafsRaw)
                val warshArr = JSONArray(warshRaw)
                val haArr = JSONArray(haRaw)
                val enArr = JSONArray(enRaw)

                val bySurah = HashMap<Int, List<FullQuranAyah>>(114)
                val byPage = HashMap<Int, MutableList<FullQuranAyah>>(604)
                val byJuz = HashMap<Int, MutableList<FullQuranAyah>>(30)
                val byHizb = HashMap<Int, MutableList<FullQuranAyah>>(60)
                val all = ArrayList<FullQuranAyah>(6236)

                for (sIdx in 0 until hafsArr.length()) {
                    val sObj = hafsArr.getJSONObject(sIdx)
                    val surahNum = sObj.getInt("n")
                    val aArr = sObj.getJSONArray("a")
                    val wSurah = warshArr.getJSONArray(sIdx)
                    val haSurah = haArr.getJSONArray(sIdx)
                    val enSurah = enArr.getJSONArray(sIdx)

                    val listForSurah = ArrayList<FullQuranAyah>(aArr.length())
                    for (aIdx in 0 until aArr.length()) {
                        val tuple = aArr.getJSONArray(aIdx)
                        val ayahNum = tuple.getInt(0)
                        val hafsText = tuple.getString(1)
                        val page = tuple.getInt(2)
                        val juz = tuple.getInt(3)
                        val hizbQuarter = tuple.getInt(4)
                        val warshText = wSurah.optString(aIdx, hafsText)
                        val haText = haSurah.optString(aIdx, "")
                        val enText = enSurah.optString(aIdx, "")

                        val ayah = FullQuranAyah(
                            surahNumber = surahNum,
                            ayahNumber = ayahNum,
                            hafsArabic = hafsText,
                            warshArabic = warshText,
                            hausaText = haText,
                            englishText = enText,
                            page = page,
                            juz = juz,
                            hizbQuarter = hizbQuarter
                        )
                        listForSurah.add(ayah)
                        all.add(ayah)
                        byPage.getOrPut(page) { ArrayList(16) }.add(ayah)
                        byJuz.getOrPut(juz) { ArrayList(220) }.add(ayah)
                        byHizb.getOrPut(ayah.hizb) { ArrayList(110) }.add(ayah)
                    }
                    bySurah[surahNum] = listForSurah
                }

                FullQuranCorpus(
                    index = index,
                    ayahsBySurah = bySurah,
                    ayahsByPage = byPage,
                    ayahsByJuz = byJuz,
                    ayahsByHizb = byHizb,
                    allAyahs = all
                ).also { cachedCorpus = it }
            }
        }
    }

    internal fun parseIndexJson(raw: String): FullQuranIndex {
        val root = JSONObject(raw)
        val surahsJson = root.getJSONArray("surahs")
        val surahs = List(surahsJson.length()) { i ->
            val arr = surahsJson.getJSONArray(i)
            QuranSurahMeta(
                number = arr.getInt(0),
                nameArabic = arr.getString(1),
                nameLatin = arr.getString(2),
                translationEn = arr.getString(3),
                revelationPlace = arr.getString(4),
                ayahCount = arr.getInt(5),
                startPage = arr.getInt(6),
                startJuz = arr.getInt(7),
                startHizb = arr.getInt(8)
            )
        }
        val juzJson = root.getJSONArray("juzs")
        val juzs = List(juzJson.length()) { i ->
            val arr = juzJson.getJSONArray(i)
            QuranJuzMeta(
                number = arr.getInt(0),
                startPage = arr.getInt(1),
                startSurah = arr.getInt(2),
                startAyah = arr.getInt(3),
                startHizb = arr.getInt(4)
            )
        }
        val hizbJson = root.getJSONArray("hizbs")
        val hizbs = List(hizbJson.length()) { i ->
            val arr = hizbJson.getJSONArray(i)
            QuranHizbMeta(
                number = arr.getInt(0),
                juz = arr.getInt(1),
                startPage = arr.getInt(2),
                startSurah = arr.getInt(3),
                startAyah = arr.getInt(4)
            )
        }
        return FullQuranIndex(
            totalSurahs = root.getInt("totalSurahs"),
            totalAyahs = root.getInt("totalAyahs"),
            totalPages = root.getInt("totalPages"),
            totalJuz = root.getInt("totalJuz"),
            totalHizb = root.getInt("totalHizb"),
            surahs = surahs,
            juzs = juzs,
            hizbs = hizbs
        )
    }

    /**
     * Strips Arabic harakaat, maddah, tatweel, and normalizes alif variants so learners can
     * search Arabic Surahs and Ayahs easily without typing exact diacritics.
     */
    fun normalizeForSearch(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            val code = c.code
            val isDiacritic = (code in 0x064B..0x065F) ||
                code == 0x0670 ||
                (code in 0x06D6..0x06ED) ||
                c == '\u0640' ||
                c == '\uFEFF'
            if (isDiacritic) continue
            val mapped = when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ى' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                '-', '\'', '’', '`' -> ' '
                else -> c.lowercaseChar()
            }
            sb.append(mapped)
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun loadReadingPrefs(context: Context): MushafReadingPrefs {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val bPages = prefs.getStringSet(KEY_BOOKMARKED_PAGES, emptySet())
            .orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        val bSurahs = prefs.getStringSet(KEY_BOOKMARKED_SURAHS, setOf("1", "2"))
            .orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        return MushafReadingPrefs(
            lastPage = prefs.getInt(KEY_LAST_PAGE, 1).coerceIn(1, 604),
            lastSurah = prefs.getInt(KEY_LAST_SURAH, 1).coerceIn(1, 114),
            lastJuz = prefs.getInt(KEY_LAST_JUZ, 1).coerceIn(1, 30),
            lastHizb = prefs.getInt(KEY_LAST_HIZB, 1).coerceIn(1, 60),
            bookmarkedPages = bPages,
            bookmarkedSurahs = bSurahs
        )
    }

    fun saveReadingPrefs(context: Context, prefsData: MushafReadingPrefs) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_LAST_PAGE, prefsData.lastPage.coerceIn(1, 604))
            .putInt(KEY_LAST_SURAH, prefsData.lastSurah.coerceIn(1, 114))
            .putInt(KEY_LAST_JUZ, prefsData.lastJuz.coerceIn(1, 30))
            .putInt(KEY_LAST_HIZB, prefsData.lastHizb.coerceIn(1, 60))
            .putStringSet(KEY_BOOKMARKED_PAGES, prefsData.bookmarkedPages.map { it.toString() }.toSet())
            .putStringSet(KEY_BOOKMARKED_SURAHS, prefsData.bookmarkedSurahs.map { it.toString() }.toSet())
            .apply()
    }
}
