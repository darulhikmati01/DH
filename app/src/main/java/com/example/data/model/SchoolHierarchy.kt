package com.example.data.model

import com.example.ui.i18n.AppLanguage
import java.util.Calendar
import java.util.TimeZone

/**
 * Official DARUL HIKAM01 academic year and 2-section, 7-level curriculum hierarchy.
 * Section 1: Rawdah (روضة) -> 1. أطفال الحكمة, 2. حروف الحكمة, 3. روضة الحكمة
 * Section 2: Darul Hikam (دار الحكم) -> 1. مفتاح الحكمة, 2. باب الحكمة, 3. بيت الحكمة, 4. دار الحكمة
 */
object OfficialSchoolHierarchy {
    const val OFFICIAL_ACADEMIC_YEAR = "1444/06/06H=2022/11/06M"

    const val EXACT_WELCOME_ARABIC_OPENING =
        "بسم الله الرحمن الرحيم الحمد لله رب العالمين اللهم صل وسلم وبارك على محمد وعلى آله كما صليت وباركت على إبراهيم إنك حميد مجيد. اللهم يا مقلب القلوب ثبت قلوبنا على دينك."

    data class LevelSpec(
        val orderIndex: Int,
        val sectionKey: String,
        val nameEn: String,
        val nameHa: String,
        val nameAr: String,
        val milestoneValue: Int,
        val milestoneUnit: String,
        val isUnitConfirmed: Boolean,
        val targetLabelEn: String,
        val targetLabelHa: String,
        val targetLabelAr: String,
        val descriptionEn: String,
        val objectivesEn: String
    )

    val officialLevels: List<LevelSpec> = listOf(
        LevelSpec(
            orderIndex = 1,
            sectionKey = "RAWDAH",
            nameEn = "Atfalul Hikmah",
            nameHa = "Atfalul Hikmah",
            nameAr = "أطفال الحكمة",
            milestoneValue = 14,
            milestoneUnit = "Foundation Sounds",
            isUnitConfirmed = true,
            targetLabelEn = "Early Learners",
            targetLabelHa = "Ƙananan Ɗalibai",
            targetLabelAr = "المستوى التمهيدي",
            descriptionEn = "Rawdah Stage 1: Early childhood Qur'anic familiarity, short surahs, Islamic manners, and daily supplications.",
            objectivesEn = "Nurture love for the Qur'an, memorize selected short surahs, and practice basic Islamic etiquette."
        ),
        LevelSpec(
            orderIndex = 2,
            sectionKey = "RAWDAH",
            nameEn = "Huruful Hikmah",
            nameHa = "Huruful Hikmah",
            nameAr = "حروف الحكمة",
            milestoneValue = 28,
            milestoneUnit = "Arabic Letters",
            isUnitConfirmed = true,
            targetLabelEn = "Arabic Letters",
            targetLabelHa = "Haruffan Larabci",
            targetLabelAr = "الحروف الهجائية",
            descriptionEn = "Rawdah Stage 2: Learning all 28 Arabic letters, recognition, Makharij pronunciation, and joining.",
            objectivesEn = "Master all 28 Arabic letters, Harakaat, Tanween, Sukoon, and Shaddah for reading readiness."
        ),
        LevelSpec(
            orderIndex = 3,
            sectionKey = "RAWDAH",
            nameEn = "Rawdatul Hikmah",
            nameHa = "Rawdatul Hikmah",
            nameAr = "روضة الحكمة",
            milestoneValue = 2,
            milestoneUnit = "Juz",
            isUnitConfirmed = true,
            targetLabelEn = "Up to Juz 2",
            targetLabelHa = "Har Zuwa Juzu'i 2",
            targetLabelAr = "حتى الجزء ٢",
            descriptionEn = "Rawdah Stage 3: Guided Qur'anic reading fluency and foundational memorization up to Juz 2.",
            objectivesEn = "Build smooth recitation, apply basic Madd & Ghunnah rules, and complete Juz 1–2."
        ),
        LevelSpec(
            orderIndex = 4,
            sectionKey = "DARUL_HIKAM",
            nameEn = "Miftahul Hikmah",
            nameHa = "Miftahul Hikmah",
            nameAr = "مفتاح الحكمة",
            milestoneValue = 10,
            milestoneUnit = "Juz",
            isUnitConfirmed = true,
            targetLabelEn = "Up to Juz 10",
            targetLabelHa = "Har Zuwa Juzu'i 10",
            targetLabelAr = "حتى الجزء ١٠",
            descriptionEn = "Darul Hikam Stage 1: Tajweed precision and structured memorization up to Juz 10.",
            objectivesEn = "Apply Noon/Meem Sakinah rules consistently with disciplined Muraja'ah up to Juz 10."
        ),
        LevelSpec(
            orderIndex = 5,
            sectionKey = "DARUL_HIKAM",
            nameEn = "Babul Hikmah",
            nameHa = "Babul Hikmah",
            nameAr = "باب الحكمة",
            milestoneValue = 20,
            milestoneUnit = "Juz",
            isUnitConfirmed = true,
            targetLabelEn = "Up to Juz 20",
            targetLabelHa = "Har Zuwa Juzu'i 20",
            targetLabelAr = "حتى الجزء ٢٠",
            descriptionEn = "Darul Hikam Stage 2: Intermediate Qur'anic mastery and structured revision up to Juz 20.",
            objectivesEn = "Sustain fluent recitation across 20 Ajzaa with verified revision logs."
        ),
        LevelSpec(
            orderIndex = 6,
            sectionKey = "DARUL_HIKAM",
            nameEn = "Baitul Hikmah",
            nameHa = "Baitul Hikmah",
            nameAr = "بيت الحكمة",
            milestoneValue = 40,
            milestoneUnit = "Hizb",
            isUnitConfirmed = false,
            targetLabelEn = "Milestone: 40",
            targetLabelHa = "Mataki: 40",
            targetLabelAr = "المرحلة: ٤٠",
            descriptionEn = "Darul Hikam Stage 3: Advanced Qur'an study milestone 40 (unit configurable by Owner).",
            objectivesEn = "Deepen retention, Tajweed accuracy, and independent revision cycles."
        ),
        LevelSpec(
            orderIndex = 7,
            sectionKey = "DARUL_HIKAM",
            nameEn = "Darul Hikmah",
            nameHa = "Darul Hikmah",
            nameAr = "دار الحكمة",
            milestoneValue = 60,
            milestoneUnit = "Hizb",
            isUnitConfirmed = false,
            targetLabelEn = "Milestone: 60",
            targetLabelHa = "Mataki: 60",
            targetLabelAr = "المرحلة: ٦٠",
            descriptionEn = "Darul Hikam Stage 4: Complete 60 milestone mastery and Khatmul Qur'an graduation readiness.",
            objectivesEn = "Complete full recitation verification and qualify for official Khatmul Qur'an certification."
        )
    )

    fun sectionDisplayName(sectionKey: String, language: AppLanguage): String = when (sectionKey.uppercase()) {
        "RAWDAH" -> when (language) {
            AppLanguage.ARABIC -> "روضة"
            AppLanguage.HAUSA -> "Sashin Rawdah"
            AppLanguage.ENGLISH -> "Rawdah Section"
        }
        else -> when (language) {
            AppLanguage.ARABIC -> "دار الحكم"
            AppLanguage.HAUSA -> "Sashin Darul Hikam"
            AppLanguage.ENGLISH -> "Darul Hikam Section"
        }
    }

    fun localizedLevelName(orderIndex: Int, fallbackName: String, language: AppLanguage): String {
        val spec = officialLevels.firstOrNull { it.orderIndex == orderIndex } ?: return fallbackName
        return when (language) {
            AppLanguage.ARABIC -> spec.nameAr
            AppLanguage.HAUSA -> spec.nameHa
            AppLanguage.ENGLISH -> spec.nameEn
        }
    }

    fun localizedTargetLabel(orderIndex: Int, fallback: String, language: AppLanguage): String {
        val spec = officialLevels.firstOrNull { it.orderIndex == orderIndex } ?: return fallback
        return when (language) {
            AppLanguage.ARABIC -> spec.targetLabelAr
            AppLanguage.HAUSA -> spec.targetLabelHa
            AppLanguage.ENGLISH -> spec.targetLabelEn
        }
    }

    fun sectionForOrderIndex(orderIndex: Int): String =
        if (orderIndex in 1..3) "RAWDAH" else "DARUL_HIKAM"
}

enum class DailySeason {
    RAINY,
    HOT_DRY,
    HARMATTAN_COOL,
    CLEAR_MORNING,
    CLEAR_EVENING
}

data class DailyPropheticDua(
    val season: DailySeason,
    val badgeEn: String,
    val badgeHa: String,
    val badgeAr: String,
    val arabicDua: String,
    val translationEn: String,
    val translationHa: String,
    val translationAr: String
)

object DailyWelcomeHelper {
    fun currentSeasonForLagos(monthZeroBased: Int? = null, hour24: Int? = null): DailySeason {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Lagos"))
        val month = monthZeroBased ?: cal.get(Calendar.MONTH) // 0=Jan..11=Dec
        val hour = hour24 ?: cal.get(Calendar.HOUR_OF_DAY)
        return when (month) {
            // Harmattan cool/windy season in Northern Nigeria (Nov-Feb)
            Calendar.NOVEMBER, Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> DailySeason.HARMATTAN_COOL
            // Hot dry season (Mar-Apr)
            Calendar.MARCH, Calendar.APRIL -> DailySeason.HOT_DRY
            // Rainy season (May-Oct)
            Calendar.MAY, Calendar.JUNE, Calendar.JULY, Calendar.AUGUST, Calendar.SEPTEMBER, Calendar.OCTOBER -> {
                if (hour in 12..19) DailySeason.RAINY else if (hour in 5..11) DailySeason.CLEAR_MORNING else DailySeason.CLEAR_EVENING
            }
            else -> if (hour < 12) DailySeason.CLEAR_MORNING else DailySeason.CLEAR_EVENING
        }
    }

    fun seasonalDua(season: DailySeason): DailyPropheticDua = when (season) {
        DailySeason.RAINY -> DailyPropheticDua(
            season = season,
            badgeEn = "Rainy Season Prophetic Du'a",
            badgeHa = "Addu'ar Damina ta Annabi",
            badgeAr = "دعاء المطر النبوي",
            arabicDua = "اللَّهُمَّ صَيِّبًا نَافِعًا، وَمُطِرْنَا بِفَضْلِ اللَّهِ وَرَحْمَتِهِ.",
            translationEn = "O Allah, send beneficial rain, and we have been given rain by the grace and mercy of Allah.",
            translationHa = "Ya Allah, Ka saukar da ruwan sama mai amfani. An saukar mana da ruwa da falalar Allah da rahamarSa.",
            translationAr = "اللهم اجعله مطراً نافعاً مباركاً، وزدنا من فضلك ورحمتك."
        )
        DailySeason.HOT_DRY -> DailyPropheticDua(
            season = season,
            badgeEn = "Hot Season Prophetic Du'a",
            badgeHa = "Addu'ar Lokacin Zafi ta Annabi",
            badgeAr = "دعاء شدة الحر النبوي",
            arabicDua = "لَا إِلَٰهَ إِلَّا اللَّهُ، مَا أَشَدَّ حَرَّ هَٰذَا الْيَوْمِ، اللَّهُمَّ أَجِرْنِي مِنْ حَرِّ جَهَنَّمَ.",
            translationEn = "None has the right to be worshipped but Allah. How intense is the heat of this day! O Allah, protect me from the heat of Hellfire.",
            translationHa = "Babu abin bautawa da gaskiya sai Allah. Lalle zafin wannan yini yana da tsanani! Ya Allah, Ka tsare ni daga zafin wutar Jahannama.",
            translationAr = "الاستعاذة بالله من حر جهنم عند اشتداد الحر كما ورد في السنة."
        )
        DailySeason.HARMATTAN_COOL -> DailyPropheticDua(
            season = season,
            badgeEn = "Harmattan & Wind Prophetic Du'a",
            badgeHa = "Addu'ar Hunturu da Iska ta Annabi",
            badgeAr = "دعاء الريح والبرد النبوي",
            arabicDua = "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا، وَخَيْرَ مَا فِيهَا، وَخَيْرَ مَا أُرْسِلَتْ بِهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا، وَشَرِّ مَا فِيهَا، وَشَرِّ مَا أُرْسِلَتْ بِهِ.",
            translationEn = "O Allah, I ask You for its goodness, the good within it, and the good it was sent with; and I seek refuge in You from its harm.",
            translationHa = "Ya Allah, ina roƙon Ka alherinta da alherin abin da ke cikinta da alherin abin da aka aiko ta da shi, kuma ina neman tsarin Ka daga sharrinta.",
            translationAr = "سؤال الله خير الريح وما أرسلت به والاستعاذة به من شرها."
        )
        DailySeason.CLEAR_MORNING -> DailyPropheticDua(
            season = season,
            badgeEn = "Morning Prophetic Du'a",
            badgeHa = "Addu'ar Safiya ta Annabi",
            badgeAr = "دعاء الصباح النبوي",
            arabicDua = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا.",
            translationEn = "O Allah, I ask You for beneficial knowledge, pure provision, and deeds that are accepted.",
            translationHa = "Ya Allah, ina roƙon Ka ilimi mai amfani, da arziki mai tsarki, da aiki karɓaɓɓe.",
            translationAr = "سؤال الله العلم النافع والرزق الطيب والعمل المتقبل في كل صباح."
        )
        DailySeason.CLEAR_EVENING -> DailyPropheticDua(
            season = season,
            badgeEn = "Evening Prophetic Du'a",
            badgeHa = "Addu'ar Yamma ta Annabi",
            badgeAr = "دعاء المساء النبوي",
            arabicDua = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            translationEn = "O Allah, by Your leave we have reached the evening and morning; by Your leave we live and die, and unto You is the return.",
            translationHa = "Ya Allah, da ikon Ka muka wayi yamma kuma da ikon Ka muka wayi gari, da Kai muke rayuwa da mutuwa, kuma gare Ka makoma take.",
            translationAr = "ذكر المساء المأثور في التوكل على الله وحسن المآب."
        )
    }

    fun personalizedWelcomeMessage(
        user: UserAccountEntity?,
        isRegistered: Boolean,
        language: AppLanguage
    ): String {
        if (!isRegistered || user == null) {
            return when (language) {
                AppLanguage.ARABIC -> "مرحباً بكم في بوابة دار الحكم ٠١ الرسمية."
                AppLanguage.HAUSA -> "Maraba da zuwa babbar kafar makarantar DARUL HIKAM01."
                AppLanguage.ENGLISH -> "Welcome to the official DARUL HIKAM01 portal."
            }
        }
        val role = enumValues<UserRole>().firstOrNull { it.name == user.role } ?: UserRole.STUDENT
        val isFemale = user.gender.equals("Female", ignoreCase = true) ||
            user.gender.equals("Mace", ignoreCase = true) ||
            user.gender.contains("أنثى")
        val title = when (role) {
            UserRole.SUPER_ADMIN -> when (language) {
                AppLanguage.ARABIC -> "المالك"
                AppLanguage.HAUSA -> "Shugaba Mai Makaranta"
                AppLanguage.ENGLISH -> "School Owner"
            }
            UserRole.DIRECTOR -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المديرة" else "المدير"
                AppLanguage.HAUSA -> if (isFemale) "Daraktar Makaranta" else "Darakta"
                AppLanguage.ENGLISH -> "Director"
            }
            UserRole.ADMIN -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المسؤولة الإدارية" else "المسؤول الإداري"
                AppLanguage.HAUSA -> "Mai Gudanarwa"
                AppLanguage.ENGLISH -> "Administrator"
            }
            UserRole.MANAGER -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "مديرة العمليات" else "مدير العمليات"
                AppLanguage.HAUSA -> "Manaja"
                AppLanguage.ENGLISH -> "Manager"
            }
            UserRole.ACADEMIC_MANAGER -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المديرة الأكاديمية" else "المدير الأكاديمي"
                AppLanguage.HAUSA -> "Manajan Karatu"
                AppLanguage.ENGLISH -> "Academic Manager"
            }
            UserRole.ACCOUNTANT -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المحاسبة" else "المحاسب"
                AppLanguage.HAUSA -> "Ma'ajin Kuɗi"
                AppLanguage.ENGLISH -> "Accountant"
            }
            UserRole.REGISTRAR -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المسجلة" else "المسجل"
                AppLanguage.HAUSA -> "Jami'in Rijista"
                AppLanguage.ENGLISH -> "Registrar"
            }
            UserRole.TEACHER -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "المعلمة" else "المعلم"
                AppLanguage.HAUSA -> if (isFemale) "Malama" else "Malam"
                AppLanguage.ENGLISH -> "Teacher"
            }
            UserRole.PARENT -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "والدة الطالب" else "ولي الأمر"
                AppLanguage.HAUSA -> if (isFemale) "Mahaifiya" else "Mahaifi"
                AppLanguage.ENGLISH -> if (isFemale) "Mother" else "Father"
            }
            UserRole.GUARDIAN -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "ولية أمر الطالب" else "ولي الطالب"
                AppLanguage.HAUSA -> "Mai Kula da Ɗalibi"
                AppLanguage.ENGLISH -> "Guardian"
            }
            UserRole.STUDENT -> when (language) {
                AppLanguage.ARABIC -> if (isFemale) "الطالبة" else "الطالب"
                AppLanguage.HAUSA -> if (isFemale) "Ɗaliba" else "Ɗalibi"
                AppLanguage.ENGLISH -> "Student"
            }
        }
        return when (language) {
            AppLanguage.ARABIC -> if (isFemale) {
                "أهلاً وسهلاً بكِ يا $title ${user.fullName}."
            } else {
                "أهلاً وسهلاً بك يا $title ${user.fullName}."
            }
            AppLanguage.HAUSA -> if (isFemale) {
                "Barka da zuwa, Hajiya $title ${user.fullName}. Allah ya sa an wuni lafiya."
            } else {
                "Barka da zuwa, $title ${user.fullName}. Allah ya ƙara lafiya da albarka."
            }
            AppLanguage.ENGLISH -> "Welcome back, $title ${user.fullName}. May Allah bless your day with beneficial knowledge."
        }
    }

    fun locationWeatherNotice(hasLocationPermission: Boolean, language: AppLanguage): String =
        if (hasLocationPermission) {
            when (language) {
                AppLanguage.ARABIC -> "مخصص حسب الموقع والوقت الحالي"
                AppLanguage.HAUSA -> "An zaɓa bisa lokaci da yanayin wurin ku"
                AppLanguage.ENGLISH -> "Selected for your current region and season"
            }
        } else {
            when (language) {
                AppLanguage.ARABIC -> "وضع الموسم الافتراضي (يمكن تفعيل الموقع من الصلاحيات)"
                AppLanguage.HAUSA -> "Yanayin lokaci na yau da kullum (za a iya kunna wuri a izini)"
                AppLanguage.ENGLISH -> "Seasonal mode (enable Location in Permissions for regional matching)"
            }
        }
}
