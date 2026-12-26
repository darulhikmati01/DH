package com.example.ui.sound

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "IslamicSoundManager"

enum class VoiceGender { FEMALE, MALE }

data class DhVoiceProfile(
    val index: Int,
    val gender: VoiceGender,
    val nameEn: String,
    val nameHa: String,
    val nameAr: String,
    val pitch: Float,
    val speechRate: Float
) {
    fun localizedName(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.HAUSA -> nameHa
        AppLanguage.ENGLISH -> nameEn
    }
}

object DhVoiceCatalog {
    val profiles: List<DhVoiceProfile> = listOf(
        // 5 Female Voices
        DhVoiceProfile(0, VoiceGender.FEMALE, "Female 1 • Amina", "Mace 1 • Amina", "صوت أنثى ١ • أمينة", 1.18f, 0.94f),
        DhVoiceProfile(1, VoiceGender.FEMALE, "Female 2 • Fatimah", "Mace 2 • Fatimah", "صوت أنثى ٢ • فاطمة", 1.10f, 0.90f),
        DhVoiceProfile(2, VoiceGender.FEMALE, "Female 3 • Khadijah", "Mace 3 • Khadijah", "صوت أنثى ٣ • خديجة", 1.24f, 0.98f),
        DhVoiceProfile(3, VoiceGender.FEMALE, "Female 4 • Zainab", "Mace 4 • Zainab", "صوت أنثى ٤ • زينب", 1.06f, 0.96f),
        DhVoiceProfile(4, VoiceGender.FEMALE, "Female 5 • Hafsah", "Mace 5 • Hafsah", "صوت أنثى ٥ • حفصة", 1.14f, 0.88f),
        // 5 Male Voices
        DhVoiceProfile(5, VoiceGender.MALE, "Male 1 • Ibrahim", "Namiji 1 • Ibrahim", "صوت ذكر ١ • إبراهيم", 0.84f, 0.92f),
        DhVoiceProfile(6, VoiceGender.MALE, "Male 2 • Yusuf", "Namiji 2 • Yusuf", "صوت ذكر ٢ • يوسف", 0.78f, 0.88f),
        DhVoiceProfile(7, VoiceGender.MALE, "Male 3 • Bilal", "Namiji 3 • Bilal", "صوت ذكر ٣ • بلال", 0.90f, 0.96f),
        DhVoiceProfile(8, VoiceGender.MALE, "Male 4 • Uthman", "Namiji 4 • Uthman", "صوت ذكر ٤ • عثمان", 0.82f, 0.85f),
        DhVoiceProfile(9, VoiceGender.MALE, "Male 5 • Salman", "Namiji 5 • Salman", "صوت ذكر ٥ • سلمان", 0.94f, 0.94f)
    )

    fun byIndex(index: Int): DhVoiceProfile =
        profiles.getOrElse(index.coerceIn(0, profiles.lastIndex)) { profiles.first() }
}

enum class IslamicSoundCue(
    val arabicPhrase: String,
    val phoneticPhrase: String,
    val displayTitle: String,
    val toneType: Int,
    val toneDurationMs: Int
) {
    MESSAGE_SENT(
        arabicPhrase = "مَا شَاءَ اللَّهُ",
        phoneticPhrase = "Masha Allah",
        displayTitle = "Masha Allah",
        toneType = ToneGenerator.TONE_PROP_ACK,
        toneDurationMs = 140
    ),
    MESSAGE_RECEIVED(
        arabicPhrase = "الْحَمْدُ لِلَّهِ",
        phoneticPhrase = "Alhamdulillah",
        displayTitle = "Alhamdulillah",
        toneType = ToneGenerator.TONE_PROP_BEEP2,
        toneDurationMs = 160
    ),
    NOTIFICATION(
        arabicPhrase = "اللَّهُ أَكْبَرُ",
        phoneticPhrase = "Allahu Akbar",
        displayTitle = "Allahu Akbar",
        toneType = ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
        toneDurationMs = 180
    ),
    SUCCESS_ACTION(
        arabicPhrase = "سُبْحَانَ اللَّهِ",
        phoneticPhrase = "SubhanAllah",
        displayTitle = "SubhanAllah",
        toneType = ToneGenerator.TONE_PROP_BEEP,
        toneDurationMs = 120
    ),
    STUDY_VERIFIED(
        arabicPhrase = "لَا إِلَٰهَ إِلَّا اللَّهُ",
        phoneticPhrase = "La ilaha illallah",
        displayTitle = "La ilaha illallah",
        toneType = ToneGenerator.TONE_SUP_CONFIRM,
        toneDurationMs = 170
    ),
    PAYMENT_RECEIPT(
        arabicPhrase = "بَارَكَ اللَّهُ فِيكُمْ",
        phoneticPhrase = "Barakallahu feekum",
        displayTitle = "Barakallahu feekum",
        toneType = ToneGenerator.TONE_PROP_ACK,
        toneDurationMs = 150
    ),
    LOGIN_WELCOME(
        arabicPhrase = "بِسْمِ اللَّهِ، السَّلَامُ عَلَيْكُمْ",
        phoneticPhrase = "Bismillah, Assalamu Alaikum",
        displayTitle = "Bismillah • Assalamu Alaikum",
        toneType = ToneGenerator.TONE_PROP_BEEP2,
        toneDurationMs = 150
    ),
    WARNING_ALERT(
        arabicPhrase = "أَسْتَغْفِرُ اللَّهَ",
        phoneticPhrase = "Astaghfirullah",
        displayTitle = "Astaghfirullah",
        toneType = ToneGenerator.TONE_PROP_NACK,
        toneDurationMs = 150
    )
}

/**
 * Offline, zero-permission Islamic Audio & 10-Voice Interactive TTS Guide Engine.
 * Supports 5 Female + 5 Male selectable voice profiles and speaks UI guidance,
 * field hints, feedbacks, and the personalized welcome + Prophetic Du'a in
 * the user's selected language (Hausa, Arabic, or English).
 */
class IslamicSoundManager private constructor(context: Context) : TextToSpeech.OnInitListener {

    private data class PendingSpeech(
        val text: String,
        val language: AppLanguage,
        val voiceIndex: Int,
        val forceSpeak: Boolean,
        val queueAdd: Boolean
    )

    private data class PendingWelcome(
        val arabicOpening: String,
        val welcomeLine: String,
        val arabicDua: String,
        val duaTranslation: String,
        val language: AppLanguage,
        val voiceIndex: Int
    )

    private val appContext = context.applicationContext
    private val initialized = AtomicBoolean(false)
    private val initializing = AtomicBoolean(false)
    private val arabicSupported = AtomicBoolean(false)
    private val _arabicVoiceAvailable = MutableStateFlow(false)
    val arabicVoiceAvailable: StateFlow<Boolean> = _arabicVoiceAvailable.asStateFlow()
    private val _ttsStatusMessage = MutableStateFlow<String?>(null)
    val ttsStatusMessage: StateFlow<String?> = _ttsStatusMessage.asStateFlow()
    private val queueLock = Any()
    private var pendingSpeech: PendingSpeech? = null
    private var pendingWelcome: PendingWelcome? = null
    @Volatile
    private var enabled: Boolean = true
    @Volatile
    private var quietHoursSuppressed: Boolean = false
    @Volatile
    private var selectedVoiceIndex: Int = 0
    @Volatile
    private var customRateMultiplier: Float = 1.0f
    @Volatile
    private var customPitchMultiplier: Float = 1.0f
    @Volatile
    private var tts: TextToSpeech? = null

    init {
        initTtsEngine()
    }

    private fun initTtsEngine() {
        if (!initializing.compareAndSet(false, true)) return
        runCatching {
            tts = TextToSpeech(appContext, this)
        }.onFailure {
            initializing.set(false)
            Log.w(TAG, "TextToSpeech engine could not initialize; falling back to tone cues", it)
        }
    }

    override fun onInit(status: Int) {
        initializing.set(false)
        if (status != TextToSpeech.SUCCESS) {
            initialized.set(false)
            Log.w(TAG, "TextToSpeech onInit failed with status=$status")
            return
        }
        val engine = tts ?: return
        runCatching {
            // USAGE_MEDIA ensures speech is heard clearly even when notification/ring volume is low or vibrate
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val preferredArabicVoice = findBestInstalledArabicVoice(engine)
            val arResult = PREFERRED_ARABIC_LOCALES.any { loc ->
                runCatching { engine.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >=
                    TextToSpeech.LANG_AVAILABLE
            }
            val arReady = preferredArabicVoice != null || arResult
            arabicSupported.set(arReady)
            _arabicVoiceAvailable.value = arReady
            _ttsStatusMessage.value = if (arReady) {
                preferredArabicVoice?.locale?.toLanguageTag() ?: "ar"
            } else {
                "arabic_voice_missing"
            }
            applyVoiceProfile(engine, DhVoiceCatalog.byIndex(selectedVoiceIndex), AppLanguage.ENGLISH)
            initialized.set(true)
        }.onFailure {
            Log.w(TAG, "Error configuring TTS voice", it)
            initialized.set(false)
            _arabicVoiceAvailable.value = false
            _ttsStatusMessage.value = "tts_error"
        }

        if (initialized.get()) {
            val queuedWelcome: PendingWelcome?
            val queuedSpeech: PendingSpeech?
            synchronized(queueLock) {
                queuedWelcome = pendingWelcome
                queuedSpeech = pendingSpeech
                pendingWelcome = null
                pendingSpeech = null
            }
            if (queuedWelcome != null) {
                speakWelcomeAndDua(
                    arabicOpening = queuedWelcome.arabicOpening,
                    welcomeLine = queuedWelcome.welcomeLine,
                    arabicDua = queuedWelcome.arabicDua,
                    duaTranslation = queuedWelcome.duaTranslation,
                    language = queuedWelcome.language,
                    voiceIndex = queuedWelcome.voiceIndex
                )
            } else if (queuedSpeech != null) {
                speakText(
                    text = queuedSpeech.text,
                    language = queuedSpeech.language,
                    voiceIndex = queuedSpeech.voiceIndex,
                    forceSpeak = queuedSpeech.forceSpeak,
                    queueAdd = queuedSpeech.queueAdd
                )
            }
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            synchronized(queueLock) {
                pendingSpeech = null
                pendingWelcome = null
            }
            stopSpeaking()
        }
    }

    fun isEnabled(): Boolean = enabled

    fun setQuietHoursSuppressed(suppressed: Boolean) {
        quietHoursSuppressed = suppressed
        if (suppressed) {
            stopSpeaking()
        }
    }

    fun setSelectedVoiceIndex(index: Int) {
        selectedVoiceIndex = index.coerceIn(0, DhVoiceCatalog.profiles.lastIndex)
    }

    fun getSelectedVoiceIndex(): Int = selectedVoiceIndex

    fun setDhTtsTuning(speechRateMultiplier: Float, pitchMultiplier: Float) {
        customRateMultiplier = speechRateMultiplier.coerceIn(0.6f, 1.5f)
        customPitchMultiplier = pitchMultiplier.coerceIn(0.7f, 1.4f)
    }

    fun getSpeechRateMultiplier(): Float = customRateMultiplier

    fun getPitchMultiplier(): Float = customPitchMultiplier

    /**
     * Built-in DH 01 phonetic normalization so Hausa, Arabic, and English school
     * terms read naturally and consistently across every Android device.
     */
    internal fun normalizeForDhSpeech(text: String, language: AppLanguage): String {
        val cleaned = text.trim()
        return when (language) {
            AppLanguage.HAUSA -> cleaned
                .replace("DH 01", "D H zero one")
                .replace("ƙ", "k")
                .replace("Ƙ", "K")
                .replace("ɗ", "d")
                .replace("Ɗ", "D")
                .replace("ɓ", "b")
                .replace("Ɓ", "B")
                .replace("ƴ", "y")
                .replace("Ƴ", "Y")
                .replace("•", ", ")
            AppLanguage.ARABIC -> cleaned
                .replace("DH 01", "دار الحكم صفر واحد")
                .replace("•", "، ")
            AppLanguage.ENGLISH -> cleaned
                .replace("DH 01", "D H zero one")
                .replace("•", ", ")
        }
    }

    fun testDhSpeech(language: AppLanguage, voiceIndex: Int = selectedVoiceIndex) {
        val sample = when (language) {
            AppLanguage.HAUSA -> "Assalamu Alaikum! Wannan ita ce muryar DH 01 ta Hausa don jagorantar ku."
            AppLanguage.ARABIC -> "السلام عليكم! هذا هو صوت تطبيق دار الحكم صفر واحد باللغة العربية."
            AppLanguage.ENGLISH -> "Assalamu Alaikum! This is the DH 01 built-in English voice guide."
        }
        speakText(sample, language = language, voiceIndex = voiceIndex, forceSpeak = true)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    private fun candidateLocalesFor(language: AppLanguage): List<Locale> = when (language) {
        AppLanguage.ARABIC -> PREFERRED_ARABIC_LOCALES + listOf(
            Locale.US,
            Locale.getDefault()
        )
        AppLanguage.HAUSA -> listOf(
            Locale.Builder().setLanguage("ha").setRegion("NG").build(),
            Locale.Builder().setLanguage("ha").build(),
            Locale.Builder().setLanguage("en").setRegion("NG").build(),
            Locale.UK,
            Locale.US,
            Locale.getDefault()
        )
        AppLanguage.ENGLISH -> listOf(
            Locale.Builder().setLanguage("en").setRegion("NG").build(),
            Locale.US,
            Locale.UK,
            Locale.getDefault()
        )
    }

    private fun resolveAndSetLocale(engine: TextToSpeech, language: AppLanguage): Locale {
        for (loc in candidateLocalesFor(language)) {
            val availability = runCatching { engine.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                val res = runCatching { engine.setLanguage(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res >= TextToSpeech.LANG_AVAILABLE) {
                    return loc
                }
            }
        }
        // Final guaranteed fallback so speech never silently fails on limited TTS engines
        runCatching { engine.setLanguage(Locale.US) }
        return Locale.US
    }

    private fun pickMatchingVoice(engine: TextToSpeech, targetLocale: Locale, profile: DhVoiceProfile): Voice? {
        return runCatching {
            val voices = engine.voices?.filter {
                it.locale.language.equals(targetLocale.language, ignoreCase = true)
            }.orEmpty()
            if (voices.isEmpty()) return@runCatching null
            val genderHintTokens = if (profile.gender == VoiceGender.FEMALE) {
                listOf("female", "woman", "sfg", "tpc", "iol", "ana", "sara")
            } else {
                listOf("male", "man", "sfb", "tpd", "iom", "iob", "dan", "omar")
            }
            val matched = voices.filter { v ->
                val lower = v.name.lowercase(Locale.US)
                genderHintTokens.any { token -> lower.contains(token) }
            }
            val pool = if (matched.isNotEmpty()) matched else voices
            pool[profile.index % pool.size]
        }.getOrNull()
    }

    private fun findBestInstalledArabicVoice(engine: TextToSpeech): Voice? {
        return runCatching {
            val allArabic = engine.voices?.filter { v ->
                v.locale.language.equals("ar", ignoreCase = true)
            }.orEmpty()
            if (allArabic.isEmpty()) return@runCatching null
            val preferredRegions = listOf("SA", "EG", "AE", "JO", "MA", "")
            val sorted = allArabic.sortedWith(
                compareBy<Voice> { v ->
                    val idx = preferredRegions.indexOfFirst { it.equals(v.locale.country, ignoreCase = true) }
                    if (idx >= 0) idx else preferredRegions.size
                }.thenBy { v -> if (v.isNetworkConnectionRequired) 1 else 0 }
                    .thenByDescending { v -> v.quality }
            )
            sorted.firstOrNull()
        }.getOrNull()
    }

    private fun applyVoiceProfile(engine: TextToSpeech, profile: DhVoiceProfile, language: AppLanguage) {
        if (language == AppLanguage.ARABIC) {
            val arabicVoice = findBestInstalledArabicVoice(engine)
            if (arabicVoice != null) {
                runCatching {
                    engine.language = arabicVoice.locale
                    engine.voice = arabicVoice
                }
                arabicSupported.set(true)
                _arabicVoiceAvailable.value = true
                engine.setPitch((profile.pitch * customPitchMultiplier).coerceIn(0.6f, 1.7f))
                engine.setSpeechRate((profile.speechRate * customRateMultiplier).coerceIn(0.55f, 1.6f))
                return
            }
        }
        val targetLocale = resolveAndSetLocale(engine, language)
        val voice = pickMatchingVoice(engine, targetLocale, profile)
        if (voice != null) {
            runCatching { engine.voice = voice }
        }
        engine.setPitch((profile.pitch * customPitchMultiplier).coerceIn(0.6f, 1.7f))
        engine.setSpeechRate((profile.speechRate * customRateMultiplier).coerceIn(0.55f, 1.6f))
    }

    /**
     * Speaks guidance text, feedback, or greetings in the selected language using
     * one of the 10 selectable voice profiles (5 Female + 5 Male).
     * Automatically queues utterances if the TTS engine is still warming up.
     */
    fun speakText(
        text: String,
        language: AppLanguage,
        voiceIndex: Int = selectedVoiceIndex,
        forceSpeak: Boolean = false,
        queueAdd: Boolean = false
    ) {
        if (((!enabled || quietHoursSuppressed) && !forceSpeak) || text.isBlank()) return
        val engine = tts
        if (!initialized.get() || engine == null) {
            synchronized(queueLock) {
                pendingSpeech = PendingSpeech(text.trim(), language, voiceIndex, forceSpeak, queueAdd)
            }
            if (engine == null || !initializing.get()) {
                initTtsEngine()
            }
            return
        }
        val cleanText = normalizeForDhSpeech(text, language)
        val result = runCatching {
            val profile = DhVoiceCatalog.byIndex(voiceIndex)
            applyVoiceProfile(engine, profile, language)
            engine.speak(
                cleanText,
                if (queueAdd) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH,
                null,
                "dh_guide_${System.currentTimeMillis()}"
            )
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            // Retry once with default Locale.US & default voice so speech still plays
            runCatching {
                engine.setLanguage(Locale.US)
                engine.speak(
                    cleanText,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "dh_guide_retry_${System.currentTimeMillis()}"
                )
            }
        }
    }

    /**
     * Speaks the exact Arabic opening prayer followed by the personalized welcome
     * and daily Prophetic Du'a in the user's selected language.
     */
    fun speakWelcomeAndDua(
        arabicOpening: String,
        welcomeLine: String,
        arabicDua: String,
        duaTranslation: String,
        language: AppLanguage,
        voiceIndex: Int = selectedVoiceIndex
    ) {
        if (!enabled) return
        val engine = tts
        if (!initialized.get() || engine == null) {
            synchronized(queueLock) {
                pendingWelcome = PendingWelcome(arabicOpening, welcomeLine, arabicDua, duaTranslation, language, voiceIndex)
            }
            if (engine == null || !initializing.get()) {
                initTtsEngine()
            }
            return
        }
        runCatching {
            val profile = DhVoiceCatalog.byIndex(voiceIndex)
            // Part 1: Exact Arabic opening
            applyVoiceProfile(engine, profile, AppLanguage.ARABIC)
            engine.speak(
                arabicOpening,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "dh_welcome_open_${System.currentTimeMillis()}"
            )
            // Part 2: Personalized welcome in user's language
            applyVoiceProfile(engine, profile, language)
            engine.speak(
                welcomeLine,
                TextToSpeech.QUEUE_ADD,
                null,
                "dh_welcome_greet_${System.currentTimeMillis()}"
            )
            // Part 3: Arabic Prophetic Du'a
            if (arabicDua.isNotBlank()) {
                applyVoiceProfile(engine, profile, AppLanguage.ARABIC)
                engine.speak(
                    arabicDua,
                    TextToSpeech.QUEUE_ADD,
                    null,
                    "dh_welcome_dua_ar_${System.currentTimeMillis()}"
                )
            }
            // Part 4: Du'a translation in selected language (if not already Arabic)
            if (language != AppLanguage.ARABIC && duaTranslation.isNotBlank()) {
                applyVoiceProfile(engine, profile, language)
                engine.speak(
                    duaTranslation,
                    TextToSpeech.QUEUE_ADD,
                    null,
                    "dh_welcome_dua_tr_${System.currentTimeMillis()}"
                )
            }
        }
    }

    fun play(cue: IslamicSoundCue, forcePreview: Boolean = false) {
        if ((!enabled || quietHoursSuppressed) && !forcePreview) return
        val engine = tts
        if (initialized.get() && engine != null) {
            val spoken = if (arabicSupported.get()) cue.arabicPhrase else cue.phoneticPhrase
            val spokenResult = runCatching {
                val profile = DhVoiceCatalog.byIndex(selectedVoiceIndex)
                val targetLang = if (arabicSupported.get()) AppLanguage.ARABIC else AppLanguage.ENGLISH
                applyVoiceProfile(engine, profile, targetLang)
                engine.speak(
                    spoken,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "dh_islamic_${cue.name}_${System.currentTimeMillis()}"
                )
            }.getOrDefault(TextToSpeech.ERROR)
            if (spokenResult == TextToSpeech.SUCCESS) {
                return
            }
        }
        playFallbackChime(cue)
    }

    fun isTtsInitialized(): Boolean = initialized.get()

    fun isArabicSupported(): Boolean = arabicSupported.get()

    fun reinitializeTts() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        initialized.set(false)
        initializing.set(false)
        initTtsEngine()
    }

    private fun playFallbackChime(cue: IslamicSoundCue) {
        val mainHandler = Handler(Looper.getMainLooper())
        val stream = runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val notifVol = am?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 0
            if (notifVol > 0) AudioManager.STREAM_NOTIFICATION else AudioManager.STREAM_MUSIC
        }.getOrDefault(AudioManager.STREAM_MUSIC)

        val generator = runCatching { ToneGenerator(stream, 65) }
            .getOrElse {
                runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
            } ?: return

        runCatching {
            generator.startTone(cue.toneType, cue.toneDurationMs)
        }
        mainHandler.postDelayed({
            runCatching { generator.release() }
        }, cue.toneDurationMs.toLong() + 300L)
    }

    companion object {
        val PREFERRED_ARABIC_LOCALES: List<Locale> = listOf(
            Locale.Builder().setLanguage("ar").setRegion("SA").build(),
            Locale.Builder().setLanguage("ar").setRegion("EG").build(),
            Locale.Builder().setLanguage("ar").setRegion("AE").build(),
            Locale.Builder().setLanguage("ar").build()
        )

        /**
         * Opens Android's TTS voice settings screen (or install voice data intent if unavailable)
         * so users can download an Arabic/Hausa voice pack with one tap.
         */
        fun openAndroidTtsSettings(context: Context) {
            val candidates = listOf(
                Intent("com.android.settings.TTS_SETTINGS"),
                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
            for (intent in candidates) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val opened = runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (opened) return
            }
        }

        @Volatile
        private var INSTANCE: IslamicSoundManager? = null

        fun getInstance(context: Context): IslamicSoundManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: IslamicSoundManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
