package com.example.data.model

import com.example.ui.i18n.AppLanguage
import java.util.Calendar
import java.util.TimeZone

enum class QuranLearningStage(val key: String) {
    BEGINNER("BEGINNER"),
    INTERMEDIATE("INTERMEDIATE"),
    ADVANCED("ADVANCED"),
    OTHER("OTHER");

    fun label(language: AppLanguage): String = when (this) {
        BEGINNER -> when (language) {
            AppLanguage.HAUSA -> "Mai Fara (Beginner)"
            AppLanguage.ARABIC -> "مبتدئ"
            AppLanguage.ENGLISH -> "Beginner"
        }
        INTERMEDIATE -> when (language) {
            AppLanguage.HAUSA -> "Matsakaici (Intermediate)"
            AppLanguage.ARABIC -> "متوسط"
            AppLanguage.ENGLISH -> "Intermediate"
        }
        ADVANCED -> when (language) {
            AppLanguage.HAUSA -> "Babban Mataki (Advanced)"
            AppLanguage.ARABIC -> "متقدم"
            AppLanguage.ENGLISH -> "Advanced"
        }
        OTHER -> when (language) {
            AppLanguage.HAUSA -> "Wani Mataki (Other)"
            AppLanguage.ARABIC -> "أخرى"
            AppLanguage.ENGLISH -> "Other"
        }
    }

    val requiresStatus: Boolean
        get() = this != BEGINNER

    val requiresMonthlyTarget: Boolean
        get() = this == ADVANCED || this == OTHER

    companion object {
        fun fromKey(key: String?): QuranLearningStage? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

enum class StudentQuickPreset(val key: String) {
    STANDARD_STUDENT("STANDARD_STUDENT"),
    VIEW_POST_ONLY("VIEW_POST_ONLY"),
    INTENSIVE_HIFZ("INTENSIVE_HIFZ");

    fun label(language: AppLanguage): String = when (this) {
        STANDARD_STUDENT -> when (language) {
            AppLanguage.HAUSA -> "Ɗalibi na Yau da Kullum"
            AppLanguage.ARABIC -> "طالب منتظم"
            AppLanguage.ENGLISH -> "Standard Student"
        }
        VIEW_POST_ONLY -> when (language) {
            AppLanguage.HAUSA -> "Kallo da Wallafa Kaɗai"
            AppLanguage.ARABIC -> "مشاهدة ونشر فقط"
            AppLanguage.ENGLISH -> "View and Post Only"
        }
        INTENSIVE_HIFZ -> when (language) {
            AppLanguage.HAUSA -> "Haddar Alƙur'ani mai Zurfi"
            AppLanguage.ARABIC -> "حفظ مكثف"
            AppLanguage.ENGLISH -> "Intensive Hifz Track"
        }
    }
}

enum class PrevQuranStatus(val key: String) {
    NOT_STARTED("NOT_STARTED"),
    SOME_CHAPTERS("SOME_CHAPTERS"),
    JUZ("JUZ"),
    FULL_QURAN("FULL_QURAN"),
    OTHERS("OTHERS");

    fun label(language: AppLanguage): String = when (this) {
        NOT_STARTED -> when (language) {
            AppLanguage.HAUSA -> "Bai fara ba"
            AppLanguage.ARABIC -> "لم يبدأ بعد"
            AppLanguage.ENGLISH -> "Not started"
        }
        SOME_CHAPTERS -> when (language) {
            AppLanguage.HAUSA -> "Wasu Surori"
            AppLanguage.ARABIC -> "بعض السور"
            AppLanguage.ENGLISH -> "Some chapters"
        }
        JUZ -> when (language) {
            AppLanguage.HAUSA -> "Juzu'i"
            AppLanguage.ARABIC -> "أجزاء"
            AppLanguage.ENGLISH -> "Juz"
        }
        FULL_QURAN -> when (language) {
            AppLanguage.HAUSA -> "Alƙur'ani duka"
            AppLanguage.ARABIC -> "القرآن كاملاً"
            AppLanguage.ENGLISH -> "Full Qur'an"
        }
        OTHERS -> when (language) {
            AppLanguage.HAUSA -> "Wasu"
            AppLanguage.ARABIC -> "أخرى"
            AppLanguage.ENGLISH -> "Others"
        }
    }
}

object StudentRelationshipOptions {
    val keys = listOf("FATHER", "MOTHER", "GUARDIAN", "UNCLE", "AUNT", "BROTHER", "SISTER", "OTHER")

    fun label(key: String, language: AppLanguage): String = when (key.uppercase()) {
        "FATHER" -> when (language) {
            AppLanguage.HAUSA -> "Mahaifi"
            AppLanguage.ARABIC -> "الأب"
            AppLanguage.ENGLISH -> "Father"
        }
        "MOTHER" -> when (language) {
            AppLanguage.HAUSA -> "Mahaifiya"
            AppLanguage.ARABIC -> "الأم"
            AppLanguage.ENGLISH -> "Mother"
        }
        "GUARDIAN" -> when (language) {
            AppLanguage.HAUSA -> "Mai Kula"
            AppLanguage.ARABIC -> "ولي الأمر"
            AppLanguage.ENGLISH -> "Guardian"
        }
        "UNCLE" -> when (language) {
            AppLanguage.HAUSA -> "Kawu ko Baffani"
            AppLanguage.ARABIC -> "العم أو الخال"
            AppLanguage.ENGLISH -> "Uncle"
        }
        "AUNT" -> when (language) {
            AppLanguage.HAUSA -> "Gwaggo ko Inna"
            AppLanguage.ARABIC -> "العمة أو الخالة"
            AppLanguage.ENGLISH -> "Aunt"
        }
        "BROTHER" -> when (language) {
            AppLanguage.HAUSA -> "Ɗan'uwa Namiji"
            AppLanguage.ARABIC -> "الأخ"
            AppLanguage.ENGLISH -> "Brother"
        }
        "SISTER" -> when (language) {
            AppLanguage.HAUSA -> "'Yar'uwa Mace"
            AppLanguage.ARABIC -> "الأخت"
            AppLanguage.ENGLISH -> "Sister"
        }
        else -> when (language) {
            AppLanguage.HAUSA -> "Wani"
            AppLanguage.ARABIC -> "أخرى"
            AppLanguage.ENGLISH -> "Other"
        }
    }
}

object StudentAgeCalculator {
    /** Calculates exact completed age in years from a YYYY-MM-DD date string. Returns 0 if invalid. */
    fun calculateAgeYears(dobIso: String, todayIso: String? = null): Int {
        val dobParts = dobIso.trim().split("-")
        if (dobParts.size != 3) return 0
        val birthY = dobParts[0].toIntOrNull() ?: return 0
        val birthM = dobParts[1].toIntOrNull() ?: return 0
        val birthD = dobParts[2].toIntOrNull() ?: return 0
        if (birthM !in 1..12 || birthD !in 1..31 || birthY < 1900) return 0

        val nowY: Int
        val nowM: Int
        val nowD: Int
        if (!todayIso.isNullOrBlank() && todayIso.split("-").size == 3) {
            val t = todayIso.split("-")
            nowY = t[0].toIntOrNull() ?: return 0
            nowM = t[1].toIntOrNull() ?: return 0
            nowD = t[2].toIntOrNull() ?: return 0
        } else {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Lagos"))
            nowY = cal.get(Calendar.YEAR)
            nowM = cal.get(Calendar.MONTH) + 1
            nowD = cal.get(Calendar.DAY_OF_MONTH)
        }
        var age = nowY - birthY
        if (nowM < birthM || (nowM == birthM && nowD < birthD)) {
            age--
        }
        return age.coerceAtLeast(0)
    }

    fun formatDateIso(year: Int, monthZeroBased: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, monthZeroBased + 1, day)
}

data class StudentFormValidationInput(
    val isOwner: Boolean,
    val manualStudentId: String,
    val manualPassword: String,
    val firstName: String,
    val surname: String,
    val dateOfBirth: String,
    val registrationDate: String,
    val address: String,
    val gender: String,
    val hasLevel: Boolean,
    val hasClass: Boolean,
    val hasMedicalCondition: Boolean?,
    val medicalConditionDetails: String,
    val needsMedicationAtSchool: Boolean?,
    val medicationDetails: String,
    val hasOtherMedicalIssues: Boolean?,
    val otherMedicalIssuesDetails: String,
    val guardianName: String,
    val guardianPhone: String,
    val guardianGender: String,
    val guardianRelationship: String,
    val guardianAddress: String,
    val quranStage: QuranLearningStage?,
    val canReadArabic: Boolean?,
    val quranStageStatus: String,
    val monthlyTargetJuz: String,
    val uniformRulesAgreed: Boolean,
    val uniformSignature: String,
    val uniformSignedDate: String,
    val declarationAgreed: Boolean,
    val declarationStudentFullName: String,
    val declarationParentFullName: String,
    val declarationSignature: String,
    val declarationSignedDate: String
)

object StudentFormValidator {
    fun validate(input: StudentFormValidationInput, language: AppLanguage): String? {
        fun msg(ha: String, ar: String, en: String) = when (language) {
            AppLanguage.HAUSA -> ha
            AppLanguage.ARABIC -> ar
            AppLanguage.ENGLISH -> en
        }

        if (input.isOwner) {
            if (input.manualStudentId.isBlank()) {
                return msg(
                    "Mai Makaranta dole ne ya shigar da Lambar ID ta ɗalibi da hannu.",
                    "يجب على المالك إدخال رقم الطالب التعريفي يدوياً.",
                    "The Owner must manually enter the Student ID."
                )
            }
            if (input.manualPassword.length < 6) {
                return msg(
                    "Mai Makaranta dole ne ya shigar da Kalmar Sirri (haruffa 6 ko fiye).",
                    "يجب على المالك إدخال كلمة مرور لا تقل عن ٦ أحرف.",
                    "The Owner must manually enter a Password (6+ characters)."
                )
            }
        }
        if (input.dateOfBirth.isBlank() || StudentAgeCalculator.calculateAgeYears(input.dateOfBirth) <= 0) {
            return msg(
                "Zaɓi ranar haihuwa daga kalanda.",
                "يرجى اختيار تاريخ الميلاد من التقويم.",
                "Please select Date of Birth from the calendar."
            )
        }
        if (!input.hasClass) {
            return msg("Zaɓi aji na ɗalibi.", "يرجى اختيار الفصل الدراسي.", "Please select a Class.")
        }
        if (input.registrationDate.isBlank()) {
            return msg("Zaɓi ranar rijista daga kalanda.", "يرجى اختيار تاريخ التسجيل.", "Please select Date of Registration.")
        }
        if (input.firstName.isBlank()) {
            return msg("Shigar da sunan farko na ɗalibi.", "يرجى إدخال الاسم الأول.", "First Name is required.")
        }
        if (input.surname.isBlank()) {
            return msg("Shigar da sunan uba ko na iyali (Surname).", "يرجى إدخال اسم العائلة.", "Surname is required.")
        }
        if (input.address.isBlank()) {
            return msg("Shigar da adireshin ɗalibi.", "يرجى إدخال عنوان السكن.", "Student Address is required.")
        }
        if (input.gender.isBlank()) {
            return msg("Zaɓi jinsin ɗalibi.", "يرجى تحديد جنس الطالب.", "Student Gender is required.")
        }
        if (!input.hasLevel) {
            return msg(
                "Zaɓi mataki ɗaya daga cikin matakai 7.",
                "يرجى اختيار مستوى واحد من المستويات السبعة.",
                "Please choose 1 out of the 7 official levels."
            )
        }
        // Medical info: All 3 Yes/No required; Yes requires details
        if (input.hasMedicalCondition == null) {
            return msg("Amsa tambayar lafiya ta 1 (Eh ko A'a).", "أجب على السؤال الطبي الأول (نعم أو لا).", "Answer Medical Question 1 (Yes or No).")
        }
        if (input.hasMedicalCondition && input.medicalConditionDetails.isBlank()) {
            return msg("Bayyana matsalar lafiyar ɗalibi.", "يرجى توضيح الحالة الطبية للطالب.", "Describe the student's medical condition.")
        }
        if (input.needsMedicationAtSchool == null) {
            return msg("Amsa tambayar lafiya ta 2 (Eh ko A'a).", "أجب على السؤال الطبي الثاني (نعم أو لا).", "Answer Medical Question 2 (Yes or No).")
        }
        if (input.needsMedicationAtSchool && input.medicationDetails.isBlank()) {
            return msg("Bayyana maganin da ɗalibi ke buƙata a makaranta.", "يرجى توضيح الدواء المطلوب في المدرسة.", "Specify the medication needed at school.")
        }
        if (input.hasOtherMedicalIssues == null) {
            return msg("Amsa tambayar lafiya ta 3 (Eh ko A'a).", "أجب على السؤال الطبي الثالث (نعم أو لا).", "Answer Medical Question 3 (Yes or No).")
        }
        if (input.hasOtherMedicalIssues && input.otherMedicalIssuesDetails.isBlank()) {
            return msg("Bayyana sauran bayanan lafiya da ya kamata makaranta ta sani.", "يرجى توضيح أي معلومات طبية أخرى.", "Describe other medical issues the school must know.")
        }
        // Contact info
        if (input.guardianName.isBlank()) {
            return msg("Shigar da sunan mahaifi ko mai kula.", "يرجى إدخال اسم ولي الأمر.", "Parent/Guardian Name is required.")
        }
        if (input.guardianPhone.isBlank()) {
            return msg("Shigar da lambar wayar mahaifi ko mai kula.", "يرجى إدخال رقم هاتف ولي الأمر.", "Parent/Guardian Phone Number is required.")
        }
        if (input.guardianGender.isBlank()) {
            return msg("Zaɓi jinsin mahaifi ko mai kula.", "يرجى تحديد جنس ولي الأمر.", "Parent/Guardian Gender is required.")
        }
        if (input.guardianRelationship.isBlank()) {
            return msg("Zaɓi alaƙar mai kula da ɗalibi.", "يرجى تحديد صلة القرابة.", "Relationship is required.")
        }
        if (input.guardianAddress.isBlank()) {
            return msg("Shigar da adireshin mahaifi ko mai kula.", "يرجى إدخال عنوان ولي الأمر.", "Parent/Guardian Address is required.")
        }
        // Quran learning stage
        val stage = input.quranStage ?: return msg(
            "Zaɓi matakin karatun Alƙur'ani 1 daga cikin 4.",
            "يرجى اختيار مرحلة تعلم القرآن (واحدة من ٤).",
            "Choose 1 out of the 4 Qur'an learning stages."
        )
        if (input.canReadArabic == null) {
            return msg(
                "Tabbatar ko ɗalibi yana iya karanta Larabci (Eh ko A'a).",
                "يرجى تحديد ما إذا كان الطالب يجيد قراءة العربية.",
                "Specify whether the student can read Arabic (Yes or No)."
            )
        }
        if (stage.requiresStatus && input.quranStageStatus.isBlank()) {
            return msg(
                "Shigar da matsayin karatu (sura ko juzu'i).",
                "يرجى إدخال المستوى الحالي (سورة أو جزء).",
                "Learning Status (chapter or juz) is required for this stage."
            )
        }
        if (stage.requiresMonthlyTarget && input.monthlyTargetJuz.isBlank()) {
            return msg(
                "Shigar da burin wata-wata (Monthly target).",
                "يرجى إدخال الهدف الشهري.",
                "Monthly target is required for Advanced and Other stages."
            )
        }
        // Declarations & Agreements
        if (!input.uniformRulesAgreed) {
            return msg(
                "Amince da dokokin sutura na makaranta.",
                "يجب الموافقة على لائحة الزي المدرسي.",
                "Please agree to the uniform rules."
            )
        }
        if (input.uniformSignature.isBlank() || input.uniformSignedDate.isBlank()) {
            return msg(
                "Cika sa hannu da ranar amincewa da dokokin sutura.",
                "يرجى إدخال التوقيع والتاريخ لإقرار الزي.",
                "Uniform declaration signature and date are required."
            )
        }
        if (!input.declarationAgreed) {
            return msg(
                "Amince da dukkan dokoki da ƙa'idojin makaranta.",
                "يجب الموافقة على جميع قوانين ولوائح المدرسة.",
                "Please agree to the school rules declaration."
            )
        }
        if (input.declarationStudentFullName.isBlank() ||
            input.declarationParentFullName.isBlank() ||
            input.declarationSignature.isBlank() ||
            input.declarationSignedDate.isBlank()
        ) {
            return msg(
                "Cika dukkan sunaye, sa hannu, da rana a ɓangaren yarjejeniya.",
                "يرجى إكمال جميع الأسماء والتوقيع والتاريخ في الإقرار النهائي.",
                "Complete all names, signature, and date in the final agreement."
            )
        }
        return null
    }
}

data class RulesSection(
    val title: String,
    val body: String
)

/**
 * Complete DH 01 Rules & Regulations adapted from PDF 2-5_974af21c.pdf (all 4 pages),
 * strictly localized into Hausa, Arabic, and English.
 */
object OfficialStudentRulesCatalog {
    fun rulesSections(language: AppLanguage): List<RulesSection> = when (language) {
        AppLanguage.HAUSA -> listOf(
            RulesSection(
                "Jadawalin Karatu na Mako",
                "• Lahadi & Asabar: Bayan Sallar Asuba zuwa 12:30 PM\n• Litinin, Talata & Laraba: Bayan Asuba zuwa 08:30 AM | Rana: 12:30 PM – 03:30 PM | Dare (Litinin, Laraba, Alhamis): Bayan Magriba zuwa 08:30 PM\n• Juma'a: Hutun mako\n• Idan ɗalibi ya yi sati ɗaya ba tare da sanarwa ko dalili mai ƙarfi ba, za a kore shi kuma sake rijista tana cin ₦20,000 ba tare da sauƙi ba."
            ),
            RulesSection(
                "Tsawon Lokacin Saukar Alƙur'ani",
                "• Zuwa kullum ba fashi: Shekara 1.\n• Rashin cika halarta da ake buƙata: Shekara 2.\n• Rashin cika yawan kwanakin makaranta: Shekara 4.\n• A gaskiya, lokacin sauka yana dogara ne da halayya, juriya, halarta, da ƙoƙarin ɗalibi ko da a wata ɗaya ne."
            ),
            RulesSection(
                "Dokokin Sutura da Abubuwan Karatu",
                "• Maza: Kayan mutunci (jallabiya ko wando mai kyau da hula).\n• Mata: Hijabi cikakke har ƙasa; ba a yarda da siket ko wando marar tarbiyya ba.\n• Abubuwan karatu: Alƙur'ani, allo, tabarma/shimfiɗa, da littattafan da ake buƙata (ana iya siya a makaranta ga 'yan Rawdah)."
            ),
            RulesSection(
                "Lafiya da Kula da Ɗalibi",
                "• Dole ne iyaye/masu kula su sanar da makaranta kowace irin matsalar lafiya a ranar farko ta rijista.\n• Idan ɗalibi ya yi rashin lafiya ya zauna a gida fiye da sati ɗaya, iyaye su sanar da makaranta tun daga farko."
            ),
            RulesSection(
                "Kuɗaɗe da Biya (Tsarin Hukuma 5)",
                "• Akwai lokacin biyan kuɗin wata; makaranta ba ta jiran tunatarwa domin albashin malamai ya dogara ne da shi.\n1. Kuɗin Shiga Makaranta: ₦5,000 (sau ɗaya)\n2. Kuɗin Wata-Wata: ₦1,000 (kowane wata)\n3. Kuɗin Walima / Sauka: ₦1,000 (sau biyu a shekara)\n4. Kuɗin Cika Shekara: ₦1,000 (sau ɗaya a shekara)\n5. Kuɗin Kammala Karatu (Khatmul): ₦50,000 (lokacin kammala karatu; bisa amincewar Mai Makaranta)"
            ),
            RulesSection(
                "Halarta da Kula da Lokaci",
                "• Ɗalibai su zo a daidai lokacin da aka tsara; babu 'African time'.\n• Ruwan sama mai sauƙi baya soke karatu; idan akwai haɗari mai girma makaranta za ta sanar da soke karatu ta hanyoyin hukuma."
            ),
            RulesSection(
                "Nauyin Iyaye da Hali Mai Kyau",
                "• Iyaye su gargaɗi 'ya'yansu su girmama malamai da shugabannin makaranta.\n• Kada iyaye su kira ɗalibi a lokacin karatu sai dai lalura mai gaggawa.\n• A yi magana da makaranta ta lambobin hukuma da WhatsApp."
            ),
            RulesSection(
                "Uzurin Rashin Lafiya da Dawowa",
                "• Idan ɗalibi ba shi da lafiya, iyaye su sanar da malami ta waya, saƙo, ko wasiƙa (ba a karɓar uzurin ɗalibi shi kaɗai).\n• Bayan doguwar jinya ko rashin lafiya mai tsanani, iyaye su dawo da ɗalibin da kansu."
            ),
            RulesSection(
                "Bita da Saukar Alƙur'ani (Khatmul)",
                "• Ana sa ran ɗalibi ya yi bita a gida kullum da ƙarin lokutan bita (Alhamis da Juma'a).\n• Saukar Alƙur'ani za ta iya ƙaruwa dangane da halarta da ƙoƙarin ɗalibi."
            ),
            RulesSection(
                "Ladabtarwa, Gudanarwa da Kiyaye Sirri",
                "• Makaranta za ta bi tsarin ladabtarwa na adalci: gargaɗi, gyara, dakatarwa ko kora bisa koyarwar Musulunci.\n• Dole a sanar da makaranta kafin tafiya, aure, suna ko makamantansu.\n• Iyaye su ajiye kwafin takardun rijista; kada ɗalibi ya kawo kayan haɗari ko abin da aka hana."
            ),
            RulesSection(
                "Tunatarwar Alƙur'ani (Suratul Anfal 8:25)",
                "وَاتَّقُوا فِتْنَةً لَّا تُصِيبَنَّ الَّذِينَ ظَلَمُوا مِنكُمْ خَاصَّةً ۖ وَاعْلَمُوا أَنَّ اللَّهَ شَدِيدُ الْعِقَابِ\n\nKuma ku ji tsoron fitina wadda ba za ta sami waɗanda suka yi zalunci daga gare ku ba kawai, kuma ku sani cewa lalle Allah Mai tsananin uƙuba ne."
            )
        )
        AppLanguage.ARABIC -> listOf(
            RulesSection(
                "الجدول الدراسي الأسبوعي",
                "• الأحد والسبت: بعد صلاة الفجر إلى ١٢:٣٠ ظهراً\n• الاثنين والثلاثاء والأربعاء: بعد الفجر إلى ٠٨:٣٠ صباحاً | الظهر: ١٢:٣٠ – ٠٣:٣٠ | المساء (الاثنين والأربعاء والخميس): بعد المغرب إلى ٠٨:٣٠ مساءً\n• الجمعة: إجازة أسبوعية\n• غياب الطالب أسبوعاً متواصلاً دون إخطار أو عذر مقبول يؤدي إلى الفصل مع رسوم إعادة تسجيل ٢٠,٠٠٠ نايرا."
            ),
            RulesSection(
                "المدة المتوقعة لختم القرآن",
                "• الحضور اليومي دون غياب: سنة واحدة.\n• عدم استيفاء الحضور المطلوب: سنتان.\n• نقص أيام الدراسة المطلوبة: أربع سنوات.\n• وتعتمد مدة الختم فعلياً على الاجتهاد والمواظبة والانضباط."
            ),
            RulesSection(
                "الزي المدرسي وأدوات التعلم",
                "• الطلاب الذكور: لباس محتشم (جلابية أو بنطال مناسب مع قلنسوة).\n• الطالبات: حجاب كامل وساتر إلى القدمين دون ملابس مخالفة.\n• الأدوات المطلوبة: المصحف، اللوح، سجادة أو مفرش، والكتب المقررة."
            ),
            RulesSection(
                "الصحة والسلامة",
                "• يجب على ولي الأمر إبلاغ المدرسة بأي حالة صحية للطالب في يوم التسجيل الأول.\n• عند استمرار غياب الطالب المرضي لأكثر من أسبوع يجب إبلاغ الإدارة منذ البداية."
            ),
            RulesSection(
                "الرسوم والسداد (الهيكل الرسمي ٥ بنود)",
                "• يجب سداد الرسوم الشهرية في وقتها دون انتظار تذكير.\n١. رسوم القبول والدخول: ٥,٠٠٠ نايرا (مرة واحدة)\n٢. الرسوم الشهرية: ١,٠٠٠ نايرا (كل شهر)\n٣. رسوم الوليمة / السوكا: ١,٠٠٠ نايرا (مرتان في السنة)\n٤. الرسوم السنوية (ختام العام): ١,٠٠٠ نايرا (مرة واحدة سنوياً)\n٥. رسوم التخرج والختمة: ٥٠,٠٠٠ نايرا (عند الإتمام؛ يخضع لاعتماد المالك)"
            ),
            RulesSection(
                "الحضور والالتزام بالوقت",
                "• يجب الحضور في الموعد المحدد تماماً.\n• المطر الخفيف لا يلغي الدروس، ولا تُعلّق الدراسة إلا في حالات الخطر الشديد بإعلان رسمي."
            ),
            RulesSection(
                "مسؤولية أولياء الأمور والسلوك",
                "• توجيه الأبناء باحترام المعلمين وإدارة المدرسة.\n• عدم الاتصال بالطالب أثناء الحصص إلا للضرورة القصوى.\n• التواصل يكون عبر القنوات الرسمية المعتمدة."
            ),
            RulesSection(
                "الأعذار المرضية والعودة",
                "• إبلاغ المعلم عبر الهاتف أو الرسالة أو خطاب رسمي من ولي الأمر.\n• لا يُقبل عذر الطالب وحده؛ وبعد الغياب الطويل يُشترط حضور ولي الأمر عند العودة."
            ),
            RulesSection(
                "المراجعة والختم",
                "• يُتوقع من الطالب المراجعة اليومية في المنزل وحضور جلسات المراجعة الإضافية (الخميس والجمعة)."
            ),
            RulesSection(
                "الانضباط والسجلات والمحظورات",
                "• تطبق الإجراءات التربوية بعدل: التنبيه، التقويم، الإيقاف أو الفصل وفق القيم الإسلامية.\n• يجب إبلاغ المدرسة قبل السفر أو المناسبات المهمة.\n• يُمنع إحضار الأدوات الخطرة أو الممنوعة."
            ),
            RulesSection(
                "تذكير قرآني (سورة الأنفال ٨:٢٥)",
                "وَاتَّقُوا فِتْنَةً لَّا تُصِيبَنَّ الَّذِينَ ظَلَمُوا مِنكُمْ خَاصَّةً ۖ وَاعْلَمُوا أَنَّ اللَّهَ شَدِيدُ الْعِقَابِ"
            )
        )
        AppLanguage.ENGLISH -> listOf(
            RulesSection(
                "Weekly Timetable",
                "• Sunday & Saturday: After Subh Prayer to 12:30 PM\n• Mon, Tue & Wed: After Subh to 08:30 AM | Noon: 12:30 PM – 03:30 PM | Night (Mon, Wed, Thu): After Maghrib to 08:30 PM\n• Friday: Weekly break\n• Absence for one full week without notification or strong reason results in expulsion; re-registration costs ₦20,000."
            ),
            RulesSection(
                "Qur'an Completion Timeline",
                "• Full daily attendance (no absences): 1 year.\n• Below required attendance: 2 years.\n• Missing required school days: 4 years.\n• Actual completion depends on the student's behavior, perseverance, attendance, and effort."
            ),
            RulesSection(
                "Uniform Dress & Learning Items",
                "• Male students: Modest traditional clothing (jalabiya or decent trousers and cap).\n• Female students: Full hijab to the feet; no indecent skirts or trousers.\n• Required items: Qur'an, slate (allo), spread materials, and assigned textbooks (available at school for Rawdah beginners)."
            ),
            RulesSection(
                "Health & Medical Reporting",
                "• Parents/guardians must inform the school of any medical condition affecting the student on the first day of registration.\n• If a student is sick at home for more than a week, inform the school from the beginning."
            ),
            RulesSection(
                "Fees & Payment (Official 5-Tier Schedule)",
                "• Monthly fees must be paid on time without waiting for reminders.\n1. Admission / Entry Fee: ₦5,000 (one-time entry)\n2. Monthly School Fee: ₦1,000 (every month)\n3. Walima / Sauka Fee: ₦1,000 (twice a year / 2×)\n4. Annual End-of-Year Fee: ₦1,000 (once every year)\n5. Graduation / Khatmul Fee: ₦50,000 (upon completion; subject to Owner approval)"
            ),
            RulesSection(
                "Attendance & Punctuality",
                "• Arrive at the exact announced time; there is no 'African time'.\n• Light rain does not cancel classes; only severe danger leads to official cancellation notices."
            ),
            RulesSection(
                "Parents' Responsibilities & Conduct",
                "• Teach children to respect all teachers and school authority.\n• Do not call a student during school hours except in an emergency.\n• Communicate through official school Phone/WhatsApp channels."
            ),
            RulesSection(
                "Sickness Excuses & Return",
                "• Parents must inform the teacher by phone, message, or letter (personal student excuses are not accepted).\n• After extended absence or serious illness, the parent/guardian must accompany the student back."
            ),
            RulesSection(
                "Study Revision & Graduation",
                "• Daily home revision and extra revision sessions (e.g., Thursdays and Fridays) are required.\n• Khatmul Qur'an timeline depends on attendance and commitment."
            ),
            RulesSection(
                "Discipline, Records & Miscellaneous",
                "• Fair Islamic disciplinary steps apply: warning, correction, suspension, or expulsion.\n• Notify the school before travel, marriage, naming ceremonies, or major events.\n• Keep a copy of registration records. Dangerous or banned items are prohibited."
            ),
            RulesSection(
                "Qur'an Reminder (Surah Al-Anfal 8:25)",
                "وَاتَّقُوا فِتْنَةً لَّا تُصِيبَنَّ الَّذِينَ ظَلَمُوا مِنكُمْ خَاصَّةً ۖ وَاعْلَمُوا أَنَّ اللَّهَ شَدِيدُ الْعِقَابِ\n\n\"And fear a trial which will not strike those who have wronged among you exclusively, and know that Allah is severe in penalty.\""
            )
        )
    }

    fun uniformDeclarationText(language: AppLanguage): String = when (language) {
        AppLanguage.HAUSA -> "Na karanta kuma na yarda da dokokin sutura na DARULHIKMATI01. Zan bi su; rashin bin su na iya jawo mataki daga makaranta."
        AppLanguage.ARABIC -> "قرأت وأوافق على قواعد الزي المدرسي لـ DARULHIKMATI01، وأتعهد بالالتزام بها، وعدم الالتزام قد يعرض لإجراءات المدرسة."
        AppLanguage.ENGLISH -> "I have read and agree to DARULHIKMATI01's uniform rules. I will comply; failure to comply may result in school action."
    }

    fun fullAgreementDeclarationText(language: AppLanguage): String = when (language) {
        AppLanguage.HAUSA -> "Na karanta kuma na fahimci dukkan dokokin da ke sama, kuma na amince da bin su."
        AppLanguage.ARABIC -> "لقد قرأت وفهمت جميع القواعد المذكورة أعلاه وأوافق على الالتزام بها."
        AppLanguage.ENGLISH -> "I have read and understand the above rules and agree to comply."
    }

    fun medicalNoteText(language: AppLanguage): String = when (language) {
        AppLanguage.HAUSA -> "LURA: Dole ne mahaifi ko mai kula ya sanar da makaranta duk wata matsalar lafiya da ta shafi ɗalibi a ranar farko ta rijista."
        AppLanguage.ARABIC -> "ملاحظة: يجب على ولي الأمر إبلاغ المدرسة بأي حالة صحية تؤثر على الطالب في يوم التسجيل الأول."
        AppLanguage.ENGLISH -> "NOTE: Dear parent/Guardian must inform the school of any health condition affecting the student on the first day of registration."
    }
}
