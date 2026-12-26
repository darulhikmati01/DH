package com.example.data.model

enum class GuidanceCategory(
    val shortLabel: String,
    val hausaTitle: String,
    val englishSubtitle: String,
    val isWarning: Boolean
) {
    QURAN_VIRTUES(
        shortLabel = "Ayoyin Daraja (10)",
        hausaTitle = "Ayoyin Alƙur'ani 10 Masu Nuna Darajar Alƙur'ani, Karanta Shi da Aiki da Shi",
        englishSubtitle = "10 Qur'anic Verses on the Honour, Recitation & Practice of the Qur'an",
        isWarning = false
    ),
    QURAN_WARNINGS(
        shortLabel = "Ayoyin Uƙuba (10)",
        hausaTitle = "Ayoyin Alƙur'ani 10 Masu Nuna Uƙuba Ga Wanda Ya Bar Karanta Alƙur'ani da Aiki da Shi",
        englishSubtitle = "10 Qur'anic Verses Warning Against Abandoning Recitation & Action",
        isWarning = true
    ),
    HADITH_VIRTUES(
        shortLabel = "Hadisai Daraja (10)",
        hausaTitle = "Hadisai Ingantattu 10 Masu Nuna Darajar Alƙur'ani, Karanta Shi da Aiki da Shi",
        englishSubtitle = "10 Authentic Sahih Hadiths on Learning, Reciting & Living the Qur'an",
        isWarning = false
    ),
    HADITH_WARNINGS(
        shortLabel = "Hadisai Uƙuba (10)",
        hausaTitle = "Hadisai Ingantattu 10 Masu Nuna Uƙuba Ga Wanda Ya Bar Karanta Alƙur'ani da Aiki da Shi",
        englishSubtitle = "10 Authentic Sahih Hadiths Warning Against Neglecting & Forsaking the Qur'an",
        isWarning = true
    )
}

data class GuidanceEntry(
    val id: String,
    val number: Int,
    val category: GuidanceCategory,
    val sourceRef: String,
    val authenticityOrSurah: String,
    val arabicText: String,
    val hausaTranslation: String,
    val englishTranslation: String
)

object QuranHadithRepository {
    val allEntries: List<GuidanceEntry> = listOf(
        // 1. 10 Qur'an Verses on Virtue, Recitation & Practice
        GuidanceEntry(
            id = "qv_1",
            number = 1,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-Isra (17:9)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ وَيُبَشِّرُ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا كَبِيرًا",
            hausaTranslation = "Lalle ne wannan Alƙur'ani yana shiryarwa zuwa ga hanyar da take mafi daidaito, kuma yana yi wa muminai masu aikata ayyukan ƙwarai bushara cewa suna da lada mai girma.",
            englishTranslation = "Indeed, this Qur'an guides to that which is most upright and gives glad tidings to the believers who do righteous deeds that they will have a great reward."
        ),
        GuidanceEntry(
            id = "qv_2",
            number = 2,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Fatir (35:29)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "إِنَّ الَّذِينَ يَتْلُونَ كِتَابَ اللَّهِ وَأَقَامُوا الصَّلَاةَ وَأَنفَقُوا مِمَّا رَزَقْنَاهُمْ سِرًّا وَعَلَانِيَةً يَرْجُونَ تِجَارَةً لَّن تَبُورَ",
            hausaTranslation = "Lalle waɗanda suke karanta Littafin Allah, suka tsayar da sallah, suka ciyar a ɓoye da a bayyane, suna fatan cinikin da ba zai taɓa lalacewa ba.",
            englishTranslation = "Indeed, those who recite the Book of Allah, establish prayer, and spend from what We have provided them secretly and publicly expect a commerce that will never perish."
        ),
        GuidanceEntry(
            id = "qv_3",
            number = 3,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-Baqarah (2:2)",
            authenticityOrSurah = "Al-Qur'an • Madani",
            arabicText = "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
            hausaTranslation = "Wancan Littafi ne da babu shakka a cikinsa, shiriya ce ga masu tsoron Allah.",
            englishTranslation = "This is the Book about which there is no doubt, a guidance for those conscious of Allah."
        ),
        GuidanceEntry(
            id = "qv_4",
            number = 4,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-Baqarah (2:121)",
            authenticityOrSurah = "Al-Qur'an • Madani",
            arabicText = "الَّذِينَ آتَيْنَاهُمُ الْكِتَابَ يَتْلُونَهُ حَقَّ تِلَاوَتِهِ أُولَٰئِكَ يُؤْمِنُونَ بِهِ",
            hausaTranslation = "Waɗanda Muka ba su Littafi suna karanta shi haƙiƙanin karatunsa (da aiki da shi); waɗannan su ne masu imani da shi.",
            englishTranslation = "Those to whom We have given the Book recite it with its true recital; they are the ones who truly believe in it."
        ),
        GuidanceEntry(
            id = "qv_5",
            number = 5,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Yunus (10:57)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "يَا أَيُّهَا النَّاسُ قَدْ جَاءَتْكُم مَّوْعِظَةٌ مِّن رَّبِّكُمْ وَشِفَاءٌ لِّمَا فِي الصُّدُورِ وَهُدًى وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
            hausaTranslation = "Ya ku mutane! Haƙiƙa wa'azi ya zo muku daga Ubangijinku, da waraka ga cututtukan zukata, da shiriya da rahama ga muminai.",
            englishTranslation = "O mankind, there has come to you instruction from your Lord, healing for what is in the breasts, and guidance and mercy for the believers."
        ),
        GuidanceEntry(
            id = "qv_6",
            number = 6,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-Muzzammil (73:4)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "أَوْ زِدْ عَلَيْهِ وَرَتِّلِ الْقُرْآنَ تَرْتِيلًا",
            hausaTranslation = "Ko ka ƙara a kansa, kuma ka rera Alƙur'ani rerawa mai kyau (da Tajwidi da natsuwa).",
            englishTranslation = "Or add to it, and recite the Qur'an with measured, clear recitation (Tartil)."
        ),
        GuidanceEntry(
            id = "qv_7",
            number = 7,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Sad (38:29)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "كِتَابٌ أَنزَلْنَاهُ إِلَيْكَ مُبَارَكٌ لِّيَدَّبَّرُوا آيَاتِهِ وَلِيَتَذَكَّرَ أُولُو الْأَلْبَابِ",
            hausaTranslation = "Littafi ne mai albarka da Muka saukar zuwa gare ka domin su yi zurfin tunani a kan ayoyinsa, kuma ma'abota hankali su wa'aztu.",
            englishTranslation = "This is a blessed Book which We have revealed to you, that they might reflect upon its verses and that those of understanding would be reminded."
        ),
        GuidanceEntry(
            id = "qv_8",
            number = 8,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-An'am (6:155)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "وَهَٰذَا كِتَابٌ أَنزَلْنَاهُ مُبَارَكٌ فَاتَّبِعُوهُ وَاتَّقُوا لَعَلَّكُمْ تُرْحَمُونَ",
            hausaTranslation = "Kuma wannan Littafi ne mai albarka da Muka saukar; saboda haka ku bi shi (ku yi aiki da shi), kuma ku ji tsoron Allah domin a yi muku rahama.",
            englishTranslation = "And this is a Book which We have sent down, blessed; so follow it and fear Allah that you may receive mercy."
        ),
        GuidanceEntry(
            id = "qv_9",
            number = 9,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-A'raf (7:204)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "وَإِذَا قُرِئَ الْقُرْآنُ فَاسْتَمِعُوا لَهُ وَأَنصِتُوا لَعَلَّكُمْ تُرْحَمُونَ",
            hausaTranslation = "Kuma idan ana karanta Alƙur'ani, to ku saurare shi kuma ku yi shiru domin a yi muku rahama.",
            englishTranslation = "So when the Qur'an is recited, listen to it attentively and pay heed that you may receive mercy."
        ),
        GuidanceEntry(
            id = "qv_10",
            number = 10,
            category = GuidanceCategory.QURAN_VIRTUES,
            sourceRef = "Surah Al-Qamar (54:17)",
            authenticityOrSurah = "Al-Qur'an • Makki",
            arabicText = "وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِن مُّدَّكِرٍ",
            hausaTranslation = "Kuma lalle ne Mun sauƙaƙe Alƙur'ani domin tunawa da haddacewa; to shin akwai mai karɓar wa'azi?",
            englishTranslation = "And We have certainly made the Qur'an easy for remembrance, so is there any who will remember?"
        ),

        // 2. 10 Qur'an Verses Warning Against Turning Away / Abandoning Action & Recitation
        GuidanceEntry(
            id = "qw_1",
            number = 1,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Taha (20:124-126)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَمَنْ أَعْرَضَ عَن ذِكْرِي فَإِنَّ لَهُ مَعِيشَةً ضَنكًا وَنَحْشُرُهُ يَوْمَ الْقِيَامَةِ أَعْمَىٰ",
            hausaTranslation = "Wanda ya bijire wa ambatoNa (Alƙur'ani da bin sa), to lalle yana da rayuwa mai ƙunci, kuma za Mu tashe shi ranar Alƙiyama yana makaho.",
            englishTranslation = "And whoever turns away from My remembrance - indeed, he will have a depressed, straitened life, and We will gather him on the Day of Resurrection blind."
        ),
        GuidanceEntry(
            id = "qw_2",
            number = 2,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Furqan (25:30)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَقَالَ الرَّسُولُ يَا رَبِّ إِنَّ قَوْمِي اتَّخَذُوا هَٰذَا الْقُرْآنَ مَهْجُورًا",
            hausaTranslation = "Kuma Manzo zai ce: Ya Ubangijina! Lalle mutanena sun riƙi wannan Alƙur'ani abin ƙauracewa (sun bar karantunsa da aiki da shi).",
            englishTranslation = "And the Messenger will say: O my Lord, indeed my people have taken this Qur'an as a thing abandoned."
        ),
        GuidanceEntry(
            id = "qw_3",
            number = 3,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Az-Zukhruf (43:36)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَمَن يَعْشُ عَن ذِكْرِ الرَّحْمَٰنِ نُقَيِّضْ لَهُ شَيْطَانًا فَهُوَ لَهُ قَرِينٌ",
            hausaTranslation = "Kuma wanda ya kau da kai daga ambaton Mai rahama (Alƙur'ani), za Mu haɗa masa wani shaiɗan ya zama abokin tarayyarsa mai ɓatar da shi.",
            englishTranslation = "And whoever turns a blind eye to the remembrance of the Most Merciful - We appoint for him a devil, and he is to him a constant companion."
        ),
        GuidanceEntry(
            id = "qw_4",
            number = 4,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Jathiyah (45:7-8)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَيْلٌ لِّكُلِّ أَفَّاكٍ أَثِيمٍ ۝ يَسْمَعُ آيَاتِ اللَّهِ تُتْلَىٰ عَلَيْهِ ثُمَّ يُصِرُّ مُسْتَكْبِرًا كَأَن لَّمْ يَسْمَعْهَا ۖ فَبَشِّرْهُ بِعَذَابٍ أَلِيمٍ",
            hausaTranslation = "Bone ya tabbata ga mai zunubi da yake jin ana karanta ayoyin Allah amma ya nace yana girman kai kamar bai ji su ba; ka yi masa bushara da azaba mai raɗaɗi.",
            englishTranslation = "Woe to every sinful liar who hears the verses of Allah recited to him, then persists arrogantly as if he had not heard them; so give him tidings of a painful punishment."
        ),
        GuidanceEntry(
            id = "qw_5",
            number = 5,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Kahf (18:57)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَمَنْ أَظْلَمُ مِمَّن ذُكِّرَ بِآيَاتِ رَبِّهِ فَأَعْرَضَ عَنْهَا وَنَسِيَ مَا قَدَّمَتْ يَدَاهُ",
            hausaTranslation = "Wa ya fi zalunci fiye da wanda aka tunatar da shi ayoyin Ubangijinsa sai ya bijire musu, kuma ya manta laifukan da hannayensa suka gabatar?",
            englishTranslation = "And who is more unjust than one who is reminded of the verses of his Lord but turns away from them and forgets what his hands have put forth?"
        ),
        GuidanceEntry(
            id = "qw_6",
            number = 6,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah As-Sajdah (32:22)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَمَنْ أَظْلَمُ مِمَّن ذُكِّرَ بِآيَاتِ رَبِّهِ ثُمَّ أَعْرَضَ عَنْهَا ۚ إِنَّا مِنَ الْمُجْرِمِينَ مُنتَقِمُونَ",
            hausaTranslation = "Wa ya fi zalunci fiye da wanda aka wa'aztar da shi da ayoyin Ubangijinsa sannan ya bijire musu? Lalle Mu masu ɗaukar fansa ne a kan masu laifi.",
            englishTranslation = "And who is more unjust than one who is reminded of the verses of his Lord and then turns away from them? Indeed We, from the criminals, will take retribution."
        ),
        GuidanceEntry(
            id = "qw_7",
            number = 7,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Baqarah (2:85)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "أَفَتُؤْمِنُونَ بِبَعْضِ الْكِتَابِ وَتَكْفُرُونَ بِبَعْضٍ ۚ فَمَا جَزَاءُ مَن يَفْعَلُ ذَٰلِكَ مِنكُمْ إِلَّا خِزْيٌ فِي الْحَيَاةِ الدُّنْيَا ۖ وَيَوْمَ الْقِيَامَةِ يُرَدُّونَ إِلَىٰ أَشَدِّ الْعَذَابِ",
            hausaTranslation = "Shin kuna imani da sashen Littafi kuna ƙin aiki da sashe? Sakamakon mai yin haka shi ne wulaƙanci a duniya da mayar da su zuwa mafi tsananin azaba ranar Alƙiyama.",
            englishTranslation = "So do you believe in part of the Scripture and disbelieve in part? Then what is the recompense for those who do that among you except disgrace in worldly life, and on the Day of Resurrection they will be sent back to the severest of punishment."
        ),
        GuidanceEntry(
            id = "qw_8",
            number = 8,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Jumu'ah (62:5)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "مَثَلُ الَّذِينَ حُمِّلُوا التَّوْرَاةَ ثُمَّ لَمْ يَحْمِلُوهَا كَمَثَلِ الْحِمَارِ يَحْمِلُ أَسْفَارًا",
            hausaTranslation = "Misalin waɗanda aka ɗora wa ilimin Littafi sannan ba su yi aiki da shi ba, kamar misalin jaki ne da yake ɗauke da manyan littattafai ba ya amfana.",
            englishTranslation = "The example of those who were entrusted with the Scripture and then did not uphold it is like that of a donkey who carries volumes of books."
        ),
        GuidanceEntry(
            id = "qw_9",
            number = 9,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Al-Ma'idah (5:44)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "وَمَن لَّمْ يَحْكُم بِمَا أَنزَلَ اللَّهُ فَأُولَٰئِكَ هُمُ الْكَافِرُونَ",
            hausaTranslation = "Kuma duk wanda bai yi hukunci ko aiki da abin da Allah Ya saukar ba, to waɗannan sun shiga mummunan matsayi na kafirci da zalunci.",
            englishTranslation = "And whoever does not judge by what Allah has revealed - then it is those who are the disbelievers."
        ),
        GuidanceEntry(
            id = "qw_10",
            number = 10,
            category = GuidanceCategory.QURAN_WARNINGS,
            sourceRef = "Surah Muhammad (47:24)",
            authenticityOrSurah = "Al-Qur'an • Uƙuba & Gargaɗi",
            arabicText = "أَفَلَا يَتَدَبَّرُونَ الْقُرْآنَ أَمْ عَلَىٰ قُلُوبٍ أَقْفَالُهَا",
            hausaTranslation = "Shin ba za su yi zurfin tunani a kan Alƙur'ani ba, ko kuwa an kulle zukatansu da maƙullai ne?",
            englishTranslation = "Then do they not reflect upon the Qur'an, or are there locks upon their hearts?"
        ),

        // 3. 10 Authentic Sahih Hadiths on Virtue, Recitation & Action
        GuidanceEntry(
            id = "hv_1",
            number = 1,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih al-Bukhari (5027)",
            authenticityOrSurah = "Sahih • Uthman ibn Affan (RA)",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            hausaTranslation = "Mafi alheri a cikinku shi ne wanda ya koyi Alƙur'ani kuma ya koyar da shi.",
            englishTranslation = "The best among you are those who learn the Qur'an and teach it."
        ),
        GuidanceEntry(
            id = "hv_2",
            number = 2,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih al-Bukhari (4937) & Sahih Muslim (798)",
            authenticityOrSurah = "Muttafaqun Alayh • Aishah (RA)",
            arabicText = "الْمَاهِرُ بِالْقُرْآنِ مَعَ السَّفَرَةِ الْكِرَامِ الْبَرَرَةِ، وَالَّذِي يَقْرَأُ الْقُرْآنَ وَيَتَتَعْتَعُ فِيهِ وَهُوَ عَلَيْهِ شَاقٌّ لَهُ أَجْرَانِ",
            hausaTranslation = "Wanda ya ƙware a karatun Alƙur'ani yana tare da mala'iku masu girma da biyayya; wanda yake karanta shi da wahala yana da lada biyu.",
            englishTranslation = "The one who is proficient in the recitation of the Qur'an will be with the honorable and obedient scribes (angels), and he who recites it with difficulty will have two rewards."
        ),
        GuidanceEntry(
            id = "hv_3",
            number = 3,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih Muslim (804)",
            authenticityOrSurah = "Sahih • Abu Umamah (RA)",
            arabicText = "اقْرَءُوا الْقُرْآنَ فَإِنَّهُ يَأْتِي يَوْمَ الْقِيَامَةِ شَفِيعًا لِأَصْحَابِهِ",
            hausaTranslation = "Ku karanta Alƙur'ani, domin zai zo a ranar Alƙiyama yana mai ceto ga ma'abotansa.",
            englishTranslation = "Recite the Qur'an, for it will come as an intercessor for its companions on the Day of Resurrection."
        ),
        GuidanceEntry(
            id = "hv_4",
            number = 4,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih al-Bukhari (5427) & Sahih Muslim (797)",
            authenticityOrSurah = "Muttafaqun Alayh • Abu Musa al-Ash'ari (RA)",
            arabicText = "مَثَلُ الْمُؤْمِنِ الَّذِي يَقْرَأُ الْقُرْآنَ كَمَثَلِ الأُتْرُجَّةِ، رِيحُهَا طَيِّبٌ وَطَعْمُهَا طَيِّبٌ",
            hausaTranslation = "Misalin mumini mai karanta Alƙur'ani kamar 'ya'yan itacen Utrujjah ne; ƙamshinsa yana da daɗi, ɗanɗanonsa yana da daɗi.",
            englishTranslation = "The example of a believer who recites the Qur'an is that of a citron: its fragrance is pleasant and its taste is sweet."
        ),
        GuidanceEntry(
            id = "hv_5",
            number = 5,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih Muslim (817)",
            authenticityOrSurah = "Sahih • Umar ibn al-Khattab (RA)",
            arabicText = "إِنَّ اللَّهَ يَرْفَعُ بِهَذَا الْكِتَابِ أَقْوَامًا وَيَضَعُ بِهِ آخَرِينَ",
            hausaTranslation = "Lalle ne Allah Yana ɗaukaka wasu mutane da wannan Littafi (Alƙur'ani), kuma Yana ƙasƙantar da wasu ta dalilinsa.",
            englishTranslation = "Indeed, Allah raises some peoples by this Book and lowers others by it."
        ),
        GuidanceEntry(
            id = "hv_6",
            number = 6,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Jami' at-Tirmidhi (2910)",
            authenticityOrSurah = "Hasan Sahih • Ibn Mas'ud (RA)",
            arabicText = "مَنْ قَرَأَ حَرْفًا مِنْ كِتَابِ اللَّهِ فَلَهُ بِهِ حَسَنَةٌ، وَالْحَسَنَةُ بِعَشْرِ أَمْثَالِهَا",
            hausaTranslation = "Duk wanda ya karanta harafi ɗaya daga Littafin Allah yana da lada guda, kuma ana ninka lada guda sau goma.",
            englishTranslation = "Whoever recites a letter from the Book of Allah will receive one good deed, and one good deed is multiplied by ten."
        ),
        GuidanceEntry(
            id = "hv_7",
            number = 7,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sunan Abi Dawud (1464) & At-Tirmidhi (2914)",
            authenticityOrSurah = "Sahih • Abdullah ibn Amr (RA)",
            arabicText = "يُقَالُ لِصَاحِبِ الْقُرْآنِ: اقْرَأْ وَارْتَقِ وَرَتِّلْ كَمَا كُنْتَ تُرَتِّلُ فِي الدُّنْيَا، فَإِنَّ مَنْزِلَتَكَ عِنْدَ آخِرِ آيَةٍ تَقْرَؤُهَا",
            hausaTranslation = "Za a ce wa ma'abocin Alƙur'ani: Ka karanta, ka ɗaukaka, ka rera kamar yadda kake rerawa a duniya; domin matsayinka yana ƙarshen ayar da za ka karanta.",
            englishTranslation = "It will be said to the companion of the Qur'an: Recite, ascend, and recite slowly as you used to do in the world, for your station will be at the last verse you recite."
        ),
        GuidanceEntry(
            id = "hv_8",
            number = 8,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih Muslim (2699)",
            authenticityOrSurah = "Sahih • Abu Hurayrah (RA)",
            arabicText = "وَمَا اجْتَمَعَ قَوْمٌ فِي بَيْتٍ مِنْ بُيُوتِ اللَّهِ يَتْلُونَ كِتَابَ اللَّهِ وَيَتَدَارَسُونَهُ بَيْنَهُمْ إِلَّا نَزَلَتْ عَلَيْهِمُ السَّكِينَةُ، وَغَشِيَتْهُمُ الرَّحْمَةُ",
            hausaTranslation = "Babu wasu mutane da za su taru a ɗaki daga ɗakunan Allah suna karanta Littafin Allah da nazarinsa face natsuwa ta sauka a kansu kuma rahama ta lulluɓe su.",
            englishTranslation = "No people gather in a house of Allah reciting the Book of Allah and studying it together except that tranquility descends upon them and mercy covers them."
        ),
        GuidanceEntry(
            id = "hv_9",
            number = 9,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih Muslim (223)",
            authenticityOrSurah = "Sahih • Abu Malik al-Ash'ari (RA)",
            arabicText = "وَالْقُرْآنُ حُجَّةٌ لَكَ أَوْ عَلَيْكَ",
            hausaTranslation = "Kuma Alƙur'ani hujja ne a gare ka (idan ka karanta ka yi aiki da shi) ko hujja a kanka.",
            englishTranslation = "And the Qur'an is a proof either for you (if you act upon it) or against you."
        ),
        GuidanceEntry(
            id = "hv_10",
            number = 10,
            category = GuidanceCategory.HADITH_VIRTUES,
            sourceRef = "Sahih Muslim (805)",
            authenticityOrSurah = "Sahih • An-Nawwas ibn Sam'an (RA)",
            arabicText = "يُؤْتَى بِالْقُرْآنِ يَوْمَ الْقِيَامَةِ وَأَهْلِهِ الَّذِينَ كَانُوا يَعْمَلُونَ بِهِ تَقْدُمُهُ سُورَةُ الْبَقَرَةِ وَآلُ عِمْرَانَ",
            hausaTranslation = "Za a zo da Alƙur'ani ranar Alƙiyama tare da ma'abotansa waɗanda suka kasance suna aiki da shi, Suratul Baqarah da Ali Imran suna gaba suna kare su.",
            englishTranslation = "The Qur'an will be brought on the Day of Resurrection along with its people who used to act upon it, preceded by Surah Al-Baqarah and Aal-Imran."
        ),

        // 4. 10 Authentic Sahih Hadiths Warning Against Neglecting / Abandoning Recitation & Action
        GuidanceEntry(
            id = "hw_1",
            number = 1,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih Muslim (223)",
            authenticityOrSurah = "Sahih • Uƙuba & Gargaɗi",
            arabicText = "وَالْقُرْآنُ حُجَّةٌ لَكَ أَوْ عَلَيْكَ",
            hausaTranslation = "Alƙur'ani hujja ne a kanka idan ka karanta ka ƙi aiki da shi, ko ka bar karanta shi gaba ɗaya a ranar Alƙiyama.",
            englishTranslation = "The Qur'an is an evidence for you or against you—witnessing against the one who abandons acting upon it."
        ),
        GuidanceEntry(
            id = "hw_2",
            number = 2,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (7047)",
            authenticityOrSurah = "Sahih • Samurah ibn Jundub (RA)",
            arabicText = "أَمَّا الرَّجُلُ الَّذِي يُثْلَغُ رَأْسُهُ بِالْحَجَرِ فَإِنَّهُ يَأْخُذُ الْقُرْآنَ فَيَرْفُضُهُ وَيَنَامُ عَنِ الصَّلَاةِ الْمَكْتُوبَةِ",
            hausaTranslation = "Mutumin da aka gani ana fasa masa kai da dutse (a azabar kabari), shi ne wanda ya ɗauki Alƙur'ani sannan ya watsar da shi bai yi aiki da shi ba kuma ya yi barci ya bar sallar farilla.",
            englishTranslation = "As for the man whose head was crushed with a stone, he is one who learned the Qur'an and then rejected it (ceased acting on/reciting it) and slept past the obligatory prayers."
        ),
        GuidanceEntry(
            id = "hw_3",
            number = 3,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih Muslim (817)",
            authenticityOrSurah = "Sahih • Umar ibn al-Khattab (RA)",
            arabicText = "إِنَّ اللَّهَ يَرْفَعُ بِهَذَا الْكِتَابِ أَقْوَامًا وَيَضَعُ بِهِ آخَرِينَ",
            hausaTranslation = "Allah Yana ƙasƙantar da duk wanda ya watsar da aiki da Alƙur'ani ya bar karantunsa, komai matsayinsa a duniya.",
            englishTranslation = "Indeed, Allah humbles and lowers through this Book those who turn away from its guidance and abandon practicing it."
        ),
        GuidanceEntry(
            id = "hw_4",
            number = 4,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (5031) & Sahih Muslim (790)",
            authenticityOrSurah = "Muttafaqun Alayh • Ibn Umar (RA)",
            arabicText = "إِنَّمَا مَثَلُ صَاحِبِ الْقُرْآنِ كَمَثَلِ صَاحِبِ الْإِبِلِ الْمُعَقَّلَةِ، إِنْ عَاهَدَ عَلَيْهَا أَمْسَكَهَا، وَإِنْ أَطْلَقَهَا ذَهَبَتْ",
            hausaTranslation = "Misalin ma'abocin Alƙur'ani kamar mai raƙuma daure ne; idan ya ci gaba da bitar karatu zai riƙe su, idan ya saki bita sai su gudu su ɓace.",
            englishTranslation = "The example of the companion of the Qur'an is like that of the owner of tethered camels: if he tends to them carefully, he keeps them; if he lets them loose, they run away."
        ),
        GuidanceEntry(
            id = "hw_5",
            number = 5,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (5032)",
            authenticityOrSurah = "Sahih • Ibn Mas'ud (RA)",
            arabicText = "بِئْسَ مَا لِأَحَدِهِمْ أَنْ يَقُولَ نَسِيتُ آيَةَ كَيْتَ وَكَيْتَ، بَلْ نُسِّيَ، اسْتَذْكِرُوا الْقُرْآنَ فَإِنَّهُ أَشَدُّ تَفَصِّيًا مِنْ صُدُورِ الرِّجَالِ مِنَ النَّعَمِ",
            hausaTranslation = "Tir da ɗayanku ya ce na manta aya kaza; sai dai an mantar da shi ne saboda sakaci. Ku yawaita bitar Alƙur'ani domin yana saurin guduwa daga ƙiraza.",
            englishTranslation = "Evil is it for one of you to say 'I forgot such-and-such a verse'; rather he was caused to forget it (due to neglect). Keep revising the Qur'an regularly."
        ),
        GuidanceEntry(
            id = "hw_6",
            number = 6,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Jami' at-Tirmidhi (2913)",
            authenticityOrSurah = "Sahih • Ibn Abbas (RA)",
            arabicText = "إِنَّ الَّذِي لَيْسَ فِي جَوْفِهِ شَيْءٌ مِنَ الْقُرْآنِ كَالْبَيْتِ الْخَرِبِ",
            hausaTranslation = "Lalle wanda babu komai daga Alƙur'ani a cikin ƙirjinsa (zuciyarsa) yana kama da kango — gidan da ya lalace babu kowa.",
            englishTranslation = "Indeed, the one who has nothing of the Qur'an inside his heart is like a ruined, desolate house."
        ),
        GuidanceEntry(
            id = "hw_7",
            number = 7,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih Muslim (1905)",
            authenticityOrSurah = "Sahih • Abu Hurayrah (RA)",
            arabicText = "وَرَجُلٌ تَعَلَّمَ الْعِلْمَ وَعَلَّمَهُ وَقَرَأَ الْقُرْآنَ... قَالَ: تَعَلَّمْتَ الْعِلْمَ لِيُقَالَ عَالِمٌ، وَقَرَأْتَ الْقُرْآنَ لِيُقَالَ هُوَ قَارِئٌ... ثُمَّ أُمِرَ بِهِ فَسُحِبَ عَلَى وَجْهِهِ حَتَّى أُلْقِيَ فِي النَّارِ",
            hausaTranslation = "Wanda ya koyi ilimi ya karanta Alƙur'ani don neman suna da riya (ba don aiki da ikhlasi ba), za a ja shi a kan fuskarsa a jefa shi cikin wuta.",
            englishTranslation = "A man who learned knowledge and recited the Qur'an only to be called a reciter—without sincerity or true action—will be dragged on his face and cast into the Fire."
        ),
        GuidanceEntry(
            id = "hw_8",
            number = 8,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (5427) & Sahih Muslim (797)",
            authenticityOrSurah = "Muttafaqun Alayh • Abu Musa al-Ash'ari (RA)",
            arabicText = "وَمَثَلُ الْمُنَافِقِ الَّذِي يَقْرَأُ الْقُرْآنَ مَثَلُ الرَّيْحَانَةِ، رِيحُهَا طَيِّبٌ وَطَعْمُهَا مُرٌّ",
            hausaTranslation = "Misalin munafiki mai karanta Alƙur'ani amma ba ya aiki da shi kamar tsiron Raihanah ne: ƙamshinsa yana da daɗi, amma ɗanɗanonsa yana da ɗaci.",
            englishTranslation = "The example of a hypocrite who recites the Qur'an (without acting on it) is that of sweet basil: its fragrance is pleasant, yet its taste is bitter."
        ),
        GuidanceEntry(
            id = "hw_9",
            number = 9,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (3610) & Sahih Muslim (1066)",
            authenticityOrSurah = "Muttafaqun Alayh • Ali ibn Abi Talib (RA)",
            arabicText = "يَقْرَءُونَ الْقُرْآنَ لَا يُجَاوِزُ حَنَاجِرَهُمْ، يَمْرُقُونَ مِنَ الدِّينِ كَمَا يَمْرُقُ السَّهْمُ مِنَ الرَّمِيَّةِ",
            hausaTranslation = "Suna karanta Alƙur'ani amma ba ya wuce maƙogwaronsu (ba ya shiga zuciya don aiki da shi), suna ficewa daga addini kamar yadda kibiya ke ficewa.",
            englishTranslation = "They recite the Qur'an, yet it does not go beyond their throats (into understanding and action); they pass out of the religion just as an arrow passes through a target."
        ),
        GuidanceEntry(
            id = "hw_10",
            number = 10,
            category = GuidanceCategory.HADITH_WARNINGS,
            sourceRef = "Sahih al-Bukhari (5427) & Sahih Muslim (797)",
            authenticityOrSurah = "Muttafaqun Alayh • Abu Musa al-Ash'ari (RA)",
            arabicText = "وَمَثَلُ الْمُنَافِقِ الَّذِي لَا يَقْرَأُ الْقُرْآنَ كَمَثَلِ الْحَنْظَلَةِ، لَيْسَ لَهَا رِيحٌ وَطَعْمُهَا مُرٌّ",
            hausaTranslation = "Kuma misalin munafiki wanda ba ya karanta Alƙur'ani ko aiki da shi kamar 'ya'yan itacen Hanzalah ne: ba shi da ƙamshi, kuma ɗanɗanonsa yana da ɗaci.",
            englishTranslation = "And the example of a hypocrite who neither recites the Qur'an nor lives by it is like a colocynth: it has no fragrance and its taste is bitter."
        )
    )

    fun byCategory(category: GuidanceCategory): List<GuidanceEntry> =
        allEntries.filter { it.category == category }
}
