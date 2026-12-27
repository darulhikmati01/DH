// Arabic-Capable TTS Manager + DH 01 Local Study & School Assistant (Pure ha / ar / en)

export function stopSpeaking() {
  try {
    if ("speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
  } catch (_) {}
}

export function isArabicText(text) {
  return /[\u0600-\u06FF]/.test(String(text || ""));
}

export function speakText(text, lang = "ha", prefs = {}) {
  if (!text) return false;
  if (prefs.masterEnabled === false || prefs.quietHours === true) return false;
  if (!("speechSynthesis" in window)) return false;

  try {
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(String(text).trim());
    const voices = window.speechSynthesis.getVoices() || [];
    const preferArabic = lang === "ar" || isArabicText(text);

    let chosen = null;
    if (preferArabic) {
      utter.lang = "ar-SA";
      chosen =
        voices.find((v) => v.lang && v.lang.toLowerCase() === "ar-sa") ||
        voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("ar-")) ||
        voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("ar"));
    } else if (lang === "en") {
      utter.lang = "en-US";
      chosen = voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("en"));
    } else {
      utter.lang = "ha-NG";
      chosen =
        voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("ha")) ||
        voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("en-ng")) ||
        voices.find((v) => v.lang && v.lang.toLowerCase().startsWith("en"));
    }

    if (chosen) utter.voice = chosen;
    utter.rate = preferArabic ? 0.88 : 0.96;
    window.speechSynthesis.speak(utter);
    return true;
  } catch (_) {
    return false;
  }
}

export function startVoiceRecognition(lang, onResult, onError) {
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SR) {
    onError?.("UNSUPPORTED");
    return null;
  }
  try {
    const rec = new SR();
    rec.lang = lang === "ar" ? "ar-SA" : lang === "en" ? "en-US" : "ha-NG";
    rec.interimResults = false;
    rec.maxAlternatives = 1;
    rec.onresult = (e) => {
      const transcript = e.results?.[0]?.[0]?.transcript || "";
      if (transcript) onResult?.(transcript);
    };
    rec.onerror = (e) => onError?.(e.error || "ERROR");
    rec.start();
    return rec;
  } catch (err) {
    onError?.(err.message || "ERROR");
    return null;
  }
}

export function answerDhAssistant(question, lang = "ha") {
  const q = String(question || "").toLowerCase();

  const topics = {
    tajweed: ["tajw", "ghunna", "gunna", "qalqal", "iklab", "iqlab", "ikhfa", "idgham", "madd", "تجويد", "قلقلة", "غنة", "إدغام", "إخفاء", "إقلاب", "مد"],
    hifz: ["hifz", "hadda", "muraj", "memor", "surah", "حفظ", "مراجعة", "سورة", "تسميع"],
    fees: ["fee", "pay", "receipt", "rasit", "kuɗi", "kudi", "رسوم", "إيصال", "دفع"],
    otp: ["otp", "device", "waya", "phone", "password", "sirri", "جهاز", "رمز", "كلمة"],
    mushaf: ["mushaf", "hafs", "warsh", "quran", "مصحف", "حفص", "ورش", "قرآن"],
    owner: ["owner", "director", "dh-d001", "dh-s001", "admin", "مالك", "مدير"]
  };

  const hit = (key) => topics[key].some((w) => q.includes(w));

  if (lang === "ar") {
    if (hit("tajweed")) return "أحكام التجويد الأساسية الستة داخل مصحف DH 01 هي: الغنة، الإدغام، الإخفاء، الإقلاب، القلقلة، والمد والهمزة. يمكنك تفعيل التلوين من تبويب المصحف ومشاهدة دليل الألوان.";
    if (hit("hifz")) return "لإتقان الحفظ والمراجعة: قسّم الورد اليومي إلى محفوظ جديد ومراجعة قريبة ومراجعة بعيدة، ثم أرسل تسميعك من تبويب الفصول ليراجعه معلمك.";
    if (hit("fees")) return "يمكنك متابعة مدفوعاتك وإيصالاتك في تبويب الرسوم ومشاركتها أو طباعتها مباشرة من DH 01.";
    if (hit("otp")) return "عند تغيير الجهاز يطلب منك النظام رمز OTP من 6 أرقام يوافق عليه المالك @Darul Hikam 01 لحماية حسابك.";
    if (hit("mushaf")) return "يضم مصحف DH 01 جميع السور الـ114 والصفحات الـ604 بروايتي حفص وورش مع التلوين التجويدي وإمكانية الاستماع.";
    if (hit("owner")) return "الإدارة العليا محصورة بالمالك @Darul Hikam 01 وله صلاحية تسجيل المستخدمين واستعادة DH-D001 وحظر أو تفعيل الأجهزة.";
    return "يمكنني مساعدتك في التجويد والحفظ والمصحف والفصول والرسوم وإعدادات الحساب. اكتب سؤالك بالتفصيل.";
  }

  if (lang === "en") {
    if (hit("tajweed")) return "DH 01 highlights six core Tajweed rules in the Mushaf: Ghunnah, Idgham, Ikhfa, Iqlab, Qalqalah, and Madd/Hamzah. Open the Mushaf tab and toggle Colored Tajweed and the legend.";
    if (hit("hifz")) return "For strong Hifz and Muraja'ah, balance new memorization with daily revision and submit your progress in the Classes tab for teacher feedback.";
    if (hit("fees")) return "View school fee records, totals, and shareable or printable receipts anytime under the Fees tab.";
    if (hit("otp")) return "If you sign in on a new device, request a 6-digit OTP inside the verification gate so @Darul Hikam 01 can approve it securely.";
    if (hit("mushaf")) return "The DH 01 Mushaf covers all 114 surahs and 604 pages in both Hafs and Warsh with colored Tajweed and Arabic voice playback.";
    if (hit("owner")) return "Owner controls belong strictly to @Darul Hikam 01, including issuing IDs/passwords, restoring DH-D001, and blocking/unblocking users or devices.";
    return "I can guide you on Tajweed, Hifz, Mushaf reading, Classrooms, School Fees, and account security. Ask a specific question anytime.";
  }

  if (hit("tajweed")) return "Hukuncin Tajwidi guda 6 da ke cikin Mushaf ɗin DH 01 sune: Gunna, Idgami, Ikfa, Iklabi, Ƙalƙala, da Madda/Hamza. Buɗe sashin Mushaf ka kunna Alamar Launuka.";
  if (hit("hifz")) return "Domin Hadda da Mura'aja'ah mai ƙarfi, raba karatun yau zuwa sabon hadda da bita, sannan ka tura aikinka ta sashin Ajujuwa domin malami ya duba.";
  if (hit("fees")) return "Za ka iya duba biyan kuɗin makaranta, jimla, da rasitai masu rabawa ko bugawa a sashin Kuɗi.";
  if (hit("otp")) return "Idan ka canja waya, DH 01 zai buƙaci lambar OTP ta lamba 6 wadda @Darul Hikam 01 zai amince da ita domin tsaron asusunka.";
  if (hit("mushaf")) return "Mushaf ɗin DH 01 yana da dukkan surori 114 da shafuffuka 604 a cikin Hafs da Warsh tare da Tajwidi mai launi da sautin Larabci.";
  if (hit("owner")) return "Cibiyar Umarni ta @Darul Hikam 01 ce kaɗai: tana bada ID da kalmar sirri, mayar da DH-D001, da kulle/buɗe masu amfani da na'urori.";
  return "Zan iya taimaka maka game da Tajwidi, Hadda, Mushaf, Ajujuwa, Kuɗin Makaranta, da tsaron asusu. Rubuta tambayarka.";
}
