// DH 01 Hard Zero-Exposure Progressive Web App (@Darul Hikam 01)
// Pre-login: Renders ONLY the full-screen Login Gate (Email + School ID + Password + Language).
// Post-login: Dynamically imports and mounts workspace-ui.js, mushaf-data.js, and quiz-data.js
// ONLY AFTER Firebase Auth + PBKDF2 + Revoked Registry + 1st/2nd Device Lock + Photo Gate pass.
import { I18N } from "./i18n.js";
import {
  stopSpeaking,
  speakText,
  startVoiceRecognition,
  answerDhAssistant
} from "./tts-assistant.js";
import {
  BOOTSTRAP_ADMIN_EMAIL,
  OWNER_SCHOOL_ID,
  OWNER_USERNAME,
  DEFAULT_APK_URL,
  getOrCreateWebDeviceId,
  resolvePersistentWebDeviceId,
  normalizeSchoolId,
  generateRandomSchoolId,
  generateSecurePassword,
  verifySaltedOtp,
  emptyRevokedRegistry,
  mutateRevokedRegistry,
  checkIdentityRevoked,
  authenticateMemberOrOwner,
  subscribeLiveData,
  createCommunityPostDoc,
  updateCommunityPostLikes,
  updateCommunityPostCommentsCount,
  deleteCommunityPostDoc,
  createStudySubmissionDoc,
  gradeStudySubmissionDoc,
  createFeePaymentDoc,
  createDeviceChangeRequestDoc,
  updateDeviceChangeRequestStatusDoc,
  fetchDeviceChangeRequestDoc,
  watchDeviceChangeRequest,
  restoreDirectorDhD001,
  releaseSchoolIdForReassignment,
  publishPwaRemoteConfigDoc,
  publishAppReleaseDoc,
  ownerIssuePortalAccount,
  publishRevokedRegistryDoc,
  saveWorkspaceForwardsNote,
  WEB_BLOCKED_STUDENT_CREATE_ROLES,
  DEFAULT_SCREENSHOT_POLICY,
  parseScreenshotPolicy,
  isScreenshotAllowedForProfile,
  DELEGATED_PERMISSION_KEYS,
  ROLE_DEFAULT_PERMISSIONS,
  hasMatchingOneTimeVerification,
  clearPersistedEmailVerification,
  sendOneTimeVerificationEmail,
  reloadCurrentAuthUserVerified,
  syncEmailVerificationToLiveState,
  canAddOrManageTeachers,
  canCreateStudentsOnWeb,
  hasDelegatedPermission,
  canCollectFees,
  canReviewStudy,
  saveTeacherRecord,
  deleteTeacherRecord,
  setDirectoryUserActiveStatus,
  saveLiveStateCollectionRecord,
  deleteLiveStateCollectionRecord,
  saveSchoolConfigInLiveState,
  saveStudentCloudAndSnapshot,
  deleteStudentCloudRecord,
  isOwnerOrDirectorProfile,
  saveCertificateDoc,
  deleteCertificateDoc,
  promoteOrTransferStudentCloud,
  signOutSession
} from "./firebase-client.js";

const LOCAL_APP_VERSION_CODE = 34;
let DEVICE_ID = getOrCreateWebDeviceId();
const deviceIdReady = resolvePersistentWebDeviceId()
  .then((id) => {
    DEVICE_ID = id;
    const cur = document.getElementById("deviceCurrentId");
    if (cur) cur.textContent = DEVICE_ID;
    return id;
  })
  .catch(() => DEVICE_ID);

// Lazy-loaded ONLY after auth succeeds (zero pre-login prefetch/exposure)
let workspaceUiMod = null;
let mushafMod = null;
let quizMod = null;

const STORAGE_KEYS = {
  lang: "dh01_lang",
  prefs: "dh01_prefs",
  savedPosts: "dh01_saved_posts",
  likedPosts: "dh01_liked_posts",
  interestingPosts: "dh01_interesting_posts",
  hiddenPosts: "dh01_hidden_posts",
  comments: "dh01_comments_by_post",
  quizBest: "dh01_quiz_best",
  installDismissed: "dh01_install_dismissed",
  dismissedRelease: "dh01_dismissed_release_ver"
};

const STAFF_ROLES = new Set([
  "SUPER_ADMIN",
  "DIRECTOR",
  "ADMIN",
  "ACADEMIC_MANAGER",
  "TEACHER"
]);
const FINANCE_ROLES = new Set([
  "SUPER_ADMIN",
  "DIRECTOR",
  "ADMIN",
  "MANAGER",
  "ACCOUNTANT"
]);

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_) {
    return fallback;
  }
}
function writeJson(key, value) {
  try { localStorage.setItem(key, JSON.stringify(value)); } catch (_) {}
}
function readStr(key, fallback = "") {
  try { return localStorage.getItem(key) || fallback; } catch (_) { return fallback; }
}
function writeStr(key, val) {
  try { localStorage.setItem(key, String(val)); } catch (_) {}
}
function el(id) { return document.getElementById(id); }
function setText(id, val) { const n = el(id); if (n) n.textContent = String(val); }
function setPlaceholder(id, val) { const n = el(id); if (n) n.placeholder = String(val); }
function make(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  return node;
}

const defaultPrefs = {
  modernUi: true,
  masterEnabled: true,
  darkMode: false,
  quietHours: false,
  lowData: false,
  autoPlay: true,
  fontScale: 1
};

const state = {
  lang: ["ha", "ar", "en"].includes(readStr(STORAGE_KEYS.lang)) ? readStr(STORAGE_KEYS.lang) : "ha",
  prefs: { ...defaultPrefs, ...readJson(STORAGE_KEYS.prefs, {}) },
  workspaceMounted: false,
  profile: null,
  pendingProfile: null,
  pendingDeviceInfo: null,
  pendingOtpRequest: null,
  unsubOtpWatch: null,
  pendingPhotoDataUrl: "",
  revokedRegistry: emptyRevokedRegistry(),
  appRelease: {
    latestVersionCode: LOCAL_APP_VERSION_CODE,
    latestVersionName: "34.0",
    minSupportedVersionCode: 0,
    isMandatory: false,
    downloadUrl: DEFAULT_APK_URL,
    releaseNotes: ""
  },
  remoteConfig: {
    featureFlags: null,
    dailyReminder: null,
    announcements: null,
    quizItems: null,
    screenshotPolicy: { ...DEFAULT_SCREENSHOT_POLICY, allowRoles: [...DEFAULT_SCREENSHOT_POLICY.allowRoles] }
  },
  posts: [],
  submissions: [],
  payments: [],
  students: [],
  certificates: [],
  editingCertId: "",
  activeStudentAction: null,
  camStream: null,
  camFacing: "user",
  camCapturedDataUrl: "",
  camCallback: null,
  mediaPickerActive: false,
  workspaceSnapshot: null,
  directoryUsers: [],
  deviceRequests: [],
  savedPostIds: new Set(readJson(STORAGE_KEYS.savedPosts, [])),
  likedPostIds: new Set(readJson(STORAGE_KEYS.likedPosts, [])),
  interestingPostIds: new Set(readJson(STORAGE_KEYS.interestingPosts, [])),
  hiddenPostIds: new Set(readJson(STORAGE_KEYS.hiddenPosts, [])),
  lastHiddenId: null,
  commentsByPost: readJson(STORAGE_KEYS.comments, {}),
  activeTab: "home",
  activeClsTab: "subs",
  activeShTab: "students",
  activeOwTab: "overview",
  revFilter: "all",
  revLimit: 15,
  expandedPostActions: new Set(),
  activePostForComments: null,
  activePostForForward: null,
  mushafSurah: 1,
  mushafRiwayah: "hafs",
  mushafTajweed: true,
  mushafFontPx: 26,
  mushafAyahs: [],
  quizActive: false,
  quizIndex: 0,
  quizScore: 0,
  quizAnswered: false,
  quizBest: Number(readStr(STORAGE_KEYS.quizBest, "0")) || 0,
  assistantMessages: [],
  unsubLive: null,
  deferredInstallPrompt: null,
  toastTimer: null
};

function t() { return I18N[state.lang] || I18N.ha; }
function trRole(role) { return t().roles?.[role] || t().roles?.MEMBER || role; }
function trStatus(st) { return t().statuses?.[st] || st; }
function trPostType(pt) { return t().postTypes?.[pt] || pt; }
function trStudyCat(cat) { return t().studyCats?.[cat] || cat; }
function trFeeType(ft) { return t().feeTypes?.[ft] || ft; }
function trRevokeKind(k) { return t().revokeKinds?.[k] || k; }

function showToast(msg) {
  const node = el("toast");
  if (!node || !msg) return;
  node.textContent = String(msg);
  node.classList.remove("hidden");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => node.classList.add("hidden"), 3200);
}

function avatarKey(schoolId) { return `dh01_avatar_${normalizeSchoolId(schoolId || "USER")}`; }
function getSavedAvatar(schoolId) { return readStr(avatarKey(schoolId), ""); }
function saveAvatar(schoolId, dataUrl) { writeStr(avatarKey(schoolId), dataUrl); }

function applyThemeAndScale() {
  document.documentElement.setAttribute("data-theme", state.prefs.darkMode ? "dark" : "light");
  document.documentElement.setAttribute("data-ui", state.prefs.modernUi !== false ? "modern" : "classic");
  document.documentElement.style.setProperty("--dh-font-scale", String(state.prefs.fontScale || 1));
  const themeBtn = el("themeToggle");
  if (themeBtn) themeBtn.textContent = state.prefs.darkMode ? "☀" : "🌙";
  if (!state.workspaceMounted) return;
  const setChk = (id, val) => { const c = el(id); if (c) c.checked = Boolean(val); };
  setChk("toggleModernUi", state.prefs.modernUi !== false);
  setChk("toggleMaster", state.prefs.masterEnabled !== false);
  setChk("toggleDarkMode", state.prefs.darkMode);
  setChk("toggleQuietHours", state.prefs.quietHours);
  setChk("toggleLowData", state.prefs.lowData);
  setChk("toggleAutoPlay", state.prefs.autoPlay !== false);
  const slider = el("fontScaleSlider");
  if (slider) slider.value = String(state.prefs.fontScale || 1);
}

function applyPreLoginLanguage() {
  const d = t();
  document.documentElement.lang = state.lang;
  document.documentElement.dir = d.dir;
  const sel = el("langSelect");
  if (sel) sel.value = state.lang;

  setText("headerLogoutBtn", d.logoutBtn);
  setText("gateTitle", d.gateTitle);
  setText("gateSubtitle", d.gateSubtitle);
  setText("gateEmailLabel", d.gateEmailLabel);
  setText("gateIdLabel", d.gateIdLabel);
  setText("gatePwLabel", d.gatePwLabel);
  setText("loginSubmitBtn", d.loginBtn);
  setText("orText", d.orText);
  setText("googleVerifyLoginBtn", d.googleBtn);
  setText("gateHelp", d.gateHelp);

  setText("deviceLockTitle", d.deviceLockTitle);
  setText("deviceLockDesc", d.deviceLockDesc);
  setText("deviceCurrentLabel", d.deviceCurrentLabel);
  setText("deviceCurrentId", DEVICE_ID);
  setPlaceholder("deviceReasonInput", d.deviceReasonPlaceholder);
  setText("sendOtpReqBtn", d.sendOtpReqBtn);
  setPlaceholder("otpCodeInput", d.otpInputPlaceholder);
  setText("verifyOtpBtn", d.verifyOtpBtn);
  setText("cancelOtpBtn", d.logoutBtn);

  setText("photoGateTitle", d.photoGateTitle);
  setText("photoGateDesc", d.photoGateDesc);
  setText("photoPickBtn", d.photoChoosePhotos);
  setText("photoCamBtn", d.photoOpenCamera);
  setText("photoSaveBtn", d.photoSaveBtn);

  setText("photoChooserTitle", d.photoChooserTitle);
  setText("chooserPickPhotosBtn", d.photoChoosePhotos);
  setText("chooserOpenCameraBtn", d.photoOpenCamera);
  setText("inAppCamTitle", d.inAppCamTitle);
  setText("camFlipBtn", d.camFlipBtn);
  setText("camCaptureBtn", d.camCaptureBtn);
  setText("camRetakeBtn", d.camRetakeBtn);
  setText("camUsePhotoBtn", d.camUseBtn);

  setText("suspendedTitle", d.suspendedTitle);
  setText("suspendedDismissBtn", d.suspendedReturn);
  setText("captureShieldTitle", d.captureShieldTitle);
  setText("captureShieldBody", d.captureShieldBody);
  setText("captureShieldResumeBtn", d.captureShieldResume);
}

// ---------- ROLE-BASED ANTI-SCREENSHOT / ANTI-CAPTURE DETERRENTS ----------
// Note: Web browsers cannot physically block OS-level screenshots like Android FLAG_SECURE.
// SUPER_ADMIN (Owner) and DIRECTOR (when permitted by screenshotPolicy) bypass deterrents cleanly.
// All other roles (ADMIN, teachers, students, guests) receive best-effort blur, watermark & shortcut blocks.
function isOwnerCaptureAllowed() {
  if (!state.profile) return false;
  return isScreenshotAllowedForProfile(
    state.profile,
    state.remoteConfig.screenshotPolicy || DEFAULT_SCREENSHOT_POLICY
  );
}

function updateCaptureWatermark() {
  const wm = el("captureWatermark");
  if (!wm) return;
  if (isOwnerCaptureAllowed() || !state.profile) {
    wm.classList.add("hidden");
    wm.replaceChildren();
    return;
  }
  const ts = new Date().toISOString().slice(0, 16).replace("T", " ");
  const stamp = `DH 01 • ${state.profile.schoolIdNo || ""} • ${state.profile.role || ""} • ${state.profile.email || ""} • ${ts}`;
  const items = [];
  for (let i = 0; i < 18; i++) items.push(make("span", "", stamp));
  wm.replaceChildren(...items);
  wm.classList.remove("hidden");
}

function triggerCaptureShield(showToastMsg = true) {
  if (isOwnerCaptureAllowed()) return;
  document.body.classList.add("dh-capture-blurred");
  el("captureShieldOverlay")?.classList.remove("hidden");
  if (showToastMsg) showToast(t().captureToast);
}

function clearCaptureShield() {
  document.body.classList.remove("dh-capture-blurred");
  el("captureShieldOverlay")?.classList.add("hidden");
}

function updateCapturePolicyBadge() {
  const badge = el("capturePolicyBadge");
  if (!badge) return;
  if (!state.profile) {
    badge.classList.add("hidden");
    return;
  }
  const allowed = isOwnerCaptureAllowed();
  const d = t();
  badge.textContent = allowed ? d.captureBadgeAllowed : d.captureBadgeBlocked;
  badge.classList.toggle("allowed", allowed);
  badge.classList.toggle("blocked", !allowed);
  badge.classList.remove("hidden");
}

function applyCaptureProtection() {
  const allow = isOwnerCaptureAllowed();
  document.body.classList.toggle("dh-no-capture", !allow);
  if (allow) {
    clearCaptureShield();
  }
  updateCaptureWatermark();
  updateCapturePolicyBadge();
}

function bindCaptureProtectionEvents() {
  const isEditable = (target) => {
    const tag = String(target?.tagName || "").toUpperCase();
    return tag === "INPUT" || tag === "TEXTAREA" || tag === "SELECT" || Boolean(target?.isContentEditable);
  };
  document.addEventListener("contextmenu", (e) => {
    if (!isOwnerCaptureAllowed() && !isEditable(e.target)) {
      e.preventDefault();
      showToast(t().captureToast);
    }
  });
  document.addEventListener("dragstart", (e) => {
    if (!isOwnerCaptureAllowed()) e.preventDefault();
  });
  document.addEventListener("copy", (e) => {
    if (!isOwnerCaptureAllowed() && !isEditable(e.target)) {
      e.preventDefault();
      showToast(t().captureToast);
    }
  });
  document.addEventListener("cut", (e) => {
    if (!isOwnerCaptureAllowed() && !isEditable(e.target)) {
      e.preventDefault();
    }
  });
  window.addEventListener("keydown", (e) => {
    if (isOwnerCaptureAllowed()) return;
    const key = String(e.key || "").toLowerCase();
    const isPrintScreen = key === "printscreen" || e.keyCode === 44;
    const isPrint = (e.ctrlKey || e.metaKey) && key === "p";
    const isSnipCombo = (e.ctrlKey || e.metaKey) && e.shiftKey && ["s", "3", "4", "5"].includes(key);
    if (isPrintScreen || isPrint || isSnipCombo) {
      e.preventDefault();
      try { navigator.clipboard?.writeText?.("").catch(() => {}); } catch (_) {}
      triggerCaptureShield(true);
    }
  });
  window.addEventListener("keyup", (e) => {
    if (isOwnerCaptureAllowed()) return;
    if (String(e.key || "").toLowerCase() === "printscreen" || e.keyCode === 44) {
      try { navigator.clipboard?.writeText?.("").catch(() => {}); } catch (_) {}
      triggerCaptureShield(true);
    }
  });
  document.addEventListener("visibilitychange", () => {
    if (isOwnerCaptureAllowed() || state.mediaPickerActive) return;
    if (document.hidden && state.profile) triggerCaptureShield(false);
  });
  window.addEventListener("blur", () => {
    if (isOwnerCaptureAllowed() || state.mediaPickerActive) return;
    if (state.profile && state.workspaceMounted) triggerCaptureShield(false);
  });
  window.addEventListener("beforeprint", (e) => {
    if (!isOwnerCaptureAllowed() && !document.body.classList.contains("dh-printing-cert")) {
      e?.preventDefault?.();
      triggerCaptureShield(false);
      showToast(t().printBlockedMsg);
    }
  });
  el("captureShieldResumeBtn")?.addEventListener("click", clearCaptureShield);
}

function updateSelectLabels(id, mapObj) {
  const sel = el(id);
  if (!sel || !mapObj) return;
  Array.from(sel.options).forEach((opt) => {
    if (mapObj[opt.value]) opt.textContent = mapObj[opt.value];
  });
}

function applyWorkspaceLanguage() {
  if (!state.workspaceMounted) return;
  const d = t();
  setText("installTitle", d.installTitle);
  setText("installDesc", d.installDesc);
  setText("installBtn", d.installBtn);
  setText("downloadApkBtn", d.downloadApk);
  setText("dismissInstallBtn", d.dismissBtn);
  setText("releaseBannerBtn", d.updateNowBtn);
  setText("releaseBannerDismissBtn", d.dismissBtn);

  setText("liveSyncPill", d.liveLabel);
  const bBtn = el("openBrowserBtn");
  if (bBtn) { bBtn.title = d.openBrowserBtn; bBtn.setAttribute("aria-label", d.openBrowserBtn); }
  const aBtn = el("openAssistantBtn");
  if (aBtn) { aBtn.title = d.openAssistantBtn; aBtn.setAttribute("aria-label", d.openAssistantBtn); }
  const tBtn = el("toggleDrawerBtn");
  if (tBtn) tBtn.setAttribute("aria-label", d.toggleDrawerAria);
  const cBtn = el("closeDrawerBtn");
  if (cBtn) cBtn.setAttribute("aria-label", d.closeDrawerLbl);
  setPlaceholder("listPaneSearch", d.paneFilterPh);
  setText("storyLiveLbl", d.storyLiveLbl);
  setText("storyMushafLbl", d.storyMushafLbl);
  setText("storyHifzLbl", d.storyHifzLbl);
  setText("storyQuizLbl", d.storyQuizLbl);
  setText("storyFeesLbl", d.storyFeesLbl);
  setText("quickAssistantTopBtn", d.openAssistantBtn);
  setText("tabHomeLbl", d.tabHome);
  setText("tabCommunityLbl", d.tabCommunity);
  setText("tabMushafLbl", d.tabMushaf);
  setText("tabClassesLbl", d.tabClasses);
  setText("tabSchoolHubLbl", d.tabSchoolHub);
  setText("tabCertificatesLbl", d.tabCertificates);
  setText("tabQuizLbl", d.tabQuiz);
  setText("tabFeesLbl", d.tabFees);
  setText("tabSettingsLbl", d.tabSettings);

  // Create Certificate Studio labels (SUPER_ADMIN & DIRECTOR only)
  setText("certHeading", d.certHeading);
  setText("certOnlyNote", d.certOnlyNote);
  setText("certRestrictedNotice", d.certOnlyNote);
  setText("lblCertStudentName", d.certStudentNameLbl);
  setText("lblCertStudentCode", d.certStudentCodeLbl);
  setText("lblCertTitle", d.certTitleLbl);
  setText("lblCertCourse", d.certCourseLbl);
  setText("lblCertGrade", d.certGradeLbl);
  setText("lblCertBranch", d.certBranchLbl);
  setText("lblCertDate", d.certDateLbl);
  setText("lblCertHijri", d.certHijriLbl);
  setText("lblCertAchievement", d.certAchievementLbl);
  setText("lblCertSignLeft", d.certSignLeftLbl);
  setText("lblCertSignRight", d.certSignRightLbl);
  setText("certSaveBtn", state.editingCertId ? d.certUpdateBtn : d.certSaveBtn);
  setText("certCancelEditBtn", d.stCancelBtn);
  setText("certPreviewTitle", d.certPreviewTitle);
  setText("certPreviewPrintBtn", d.certPrintBtn);
  setText("certListHeading", d.certListHeading);
  setText("certPrevCourseLbl", d.certCourseLbl);
  setText("certPrevGradeLbl", d.certGradeLbl);
  setText("certPrevBranchLbl", d.certBranchLbl);
  setText("certPrevDateLbl", d.certDateLbl);
  setText("certPrevSignLeftRole", d.certSignLeftLbl);
  setText("certPrevSignRightRole", d.certSignRightLbl);
  setText("stActionConfirmBtn", d.stSaveActionBtn);
  setText("stActionCancelBtn", d.stCancelBtn);
  setPlaceholder("stActionReasonInput", d.stActionReasonPh);

  setText("dailyReminderTitle", d.dailyReminderTitle);
  setText("dailyReminderBody", d.dailyReminderBody);
  setText("speakReminderBtn", `🔊 ${d.speakBtn}`);
  setText("kpiPostsLabel", d.kpiPosts);
  setText("kpiSubsLabel", d.kpiSubs);
  setText("kpiFeesLabel", d.kpiFees);
  setText("kpiSavedLabel", d.kpiSaved);
  setText("kpiStudentsLabel", d.studentsCountLbl);
  setText("kpiTeachersLabel", d.teachersCountLbl);
  setText("homeQuickHeading", d.homeQuick);
  setText("hqMushaf", d.tabMushaf);
  setText("hqMushafSub", d.homeQuickMushafSub);
  setText("hqClasses", d.tabClasses);
  setText("hqClassesSub", d.homeQuickClassesSub);
  setText("hqSchool", d.tabSchoolHub);
  setText("hqSchoolSub", d.shStudents);
  setText("hqQuiz", d.tabQuiz);
  setText("hqQuizSub", d.homeQuickQuizSub);
  setText("hqFees", d.tabFees);
  setText("hqFeesSub", d.homeQuickFeesSub);
  setText("homeUpdatesTitle", d.homeUpdates);

  setText("composerTitle", d.composerTitle);
  setText("lblPostType", d.lblPostType);
  setText("lblPostClass", d.lblClassDept);
  setText("lblPostTitle", d.lblTitle);
  setText("lblPostCaption", d.lblCaption);
  updateSelectLabels("postTypeSelect", d.postTypes);
  setPlaceholder("postClassTag", d.postClassPlaceholder);
  setPlaceholder("postTitleInput", d.postTitlePlaceholder);
  setPlaceholder("postCaptionInput", d.postCaptionPlaceholder);
  setText("publishPostBtn", d.publishPost);
  setText("communityFeedHeading", d.communityFeed);
  setText("undoHideBtn", d.undoHide);

  setText("mushafHeading", d.mushafHeading);
  setText("mushafMetaLine", d.mushafMeta);
  setText("mushafListenBtn", `🔊 ${d.speakBtn}`);
  setText("riwayahHafsBtn", d.riwayahHafs);
  setText("riwayahWarshBtn", d.riwayahWarsh);
  setText("tajweedToggleBtn", state.mushafTajweed ? d.tajweedOn : d.tajweedPlain);
  setText("tajweedLegendBtn", d.legendBtn);
  setPlaceholder("surahSearchInput", d.mushafSearchPlaceholder);

  // Classes sub-tabs & labels
  setText("clsTabSubs", d.clsSubmissions);
  setText("clsTabTeachers", d.clsTeachers);
  setText("clsTabSchedule", d.clsTimetable);
  setText("clsTabLogs", d.clsQuranLogs);
  setText("clsTabExams", d.clsExams);
  setText("studySubmitHeading", d.studyHeading);
  setText("lblStudyCat", d.lblStudyCat);
  setText("lblStudyClass", d.lblClassDept);
  setText("lblStudyTopic", d.lblTopic);
  setText("lblStudyNotes", d.lblNotes);
  updateSelectLabels("studyCategorySelect", d.studyCats);
  setPlaceholder("studyClassInput", d.studyClassPlaceholder);
  setPlaceholder("studyTopicInput", d.studyTopicPlaceholder);
  setPlaceholder("studyNotesInput", d.studyNotesPlaceholder);
  setText("submitStudyBtn", d.studySubmit);
  setText("studyListHeading", d.studyList);
  setText("syncedLessonsHeading", d.syncedLessons);
  setText("studentPolicyNotice", d.studentWebBlockedNote);
  setText("shStudentPolicyNotice", d.studentWebBlockedNote);
  setText("teacherManageHeading", d.teacherManageHeading);
  setText("teacherDirectoryHeading", d.clsTeachers);
  setText("lblTeacherName", d.lblFullName);
  setText("lblTeacherPhone", d.lblPhone);
  setText("lblTeacherEmail", d.lblEmail);
  setText("lblTeacherQual", d.lblQual);
  setText("lblTeacherClasses", d.lblClasses);
  setPlaceholder("teacherNameInput", d.teacherNamePh);
  setPlaceholder("teacherPhoneInput", d.teacherPhonePh);
  setPlaceholder("teacherEmailInput", d.teacherEmailPh);
  setPlaceholder("teacherQualInput", d.teacherQualPh);
  setPlaceholder("teacherClassesInput", d.teacherClassesPh);
  setText("teacherAddBtn", d.teacherAddBtn);
  setText("classAddHeading", d.addClassBtn);
  setText("lblNewClassName", d.lblTitle);
  setText("lblNewClassLevel", d.lblLevel);
  setText("lblNewClassTeacher", d.clsTeachers);
  setText("lblNewClassCap", d.lblScore);
  setText("classAddBtn", d.addClassBtn);
  setText("timetableHeading", d.clsTimetable);
  setText("hifzAddHeading", d.addLogBtn);
  setText("lblLogStudentCode", d.lblStudentCode);
  setText("lblLogStudentName", d.lblStudentName);
  setText("lblLogSurah", d.lblSurah);
  setText("lblLogAyahs", d.lblAyahRange);
  setText("lblLogQuality", d.lblQuality);
  setText("hifzAddBtn", d.addLogBtn);
  setText("quranLogsHeading", d.clsQuranLogs);
  setText("examAddHeading", d.addExamBtn);
  setText("lblExamTitle", d.lblTitle);
  setText("lblExamClass", d.lblClassDept);
  setText("lblExamDate", d.lblDate);
  setText("lblExamMax", d.lblScore);
  setText("examAddBtn", d.addExamBtn);
  setText("attendanceHeading", d.clsExams);
  setText("examsHeading", d.clsExams);

  // School Hub sub-tabs & labels
  setText("shTabStudents", d.shStudents);
  setText("shTabNotices", d.shAnnouncements);
  setText("shTabDocs", d.shDocs);
  setText("shTabInbox", d.shInbox);
  setText("shTabConfig", d.shConfig);
  setText("studentAddHeading", d.addStudentBtn);
  setText("lblStCode", d.lblStudentCode);
  setText("lblStName", d.lblStudentName);
  setText("lblStGender", d.lblGender);
  setText("lblStLevel", d.lblLevel);
  setText("lblStClass", d.lblClassDept);
  setText("lblStBranch", d.lblBranch);
  setText("lblStParent", d.lblParentName);
  setText("lblStPhone", d.lblParentPhone);
  setText("lblStArrears", d.lblArrears);
  setText("studentAddBtn", d.addStudentBtn);
  setText("studentsDirHeading", d.shStudents);
  setPlaceholder("studentSearchInput", d.searchPh);
  setText("annAddHeading", d.addAnnouncementBtn);
  setText("lblAnnTitle", d.lblTitle);
  setText("lblAnnCat", d.lblCategory);
  setText("lblAnnBody", d.lblBody);
  setText("annAddBtn", d.addAnnouncementBtn);
  setText("announcementsHeading", d.shAnnouncements);
  setText("calendarEventsHeading", d.shAnnouncements);
  setText("docAddHeading", d.addDocBtn);
  setText("lblDocTitle", d.lblTitle);
  setText("lblDocCat", d.lblCategory);
  setText("lblDocBody", d.lblBody);
  setText("docAddBtn", d.addDocBtn);
  setText("libraryDocsHeading", d.shDocs);
  setText("inboxHeading", d.shInbox);
  setText("schoolConfigHeading", d.shConfig);
  setText("lblCfgName", d.lblSchoolName);
  setText("lblCfgMotto", d.lblMotto);
  setText("lblCfgPhone", d.lblPhone);
  setText("lblCfgYear", d.lblAcademicYear);
  setText("lblCfgAddress", d.lblAddress);
  setText("lblCfgBank", d.lblBankName);
  setText("lblCfgAcct", d.lblBankAcct);
  setText("saveSchoolCfgBtn", d.saveConfigBtn);
  setText("branchesHeading", d.lblBranch);

  setText("emailVerifyBannerText", d.emailVerifyPending);
  setText("sendVerifyEmailBtn", d.emailVerifyBtn);

  setText("quizHeading", d.quizHeading);
  setText("quizBestPill", `${d.quizBest}: ${state.quizBest}`);

  setText("feeAddHeading", d.feeAddHeading);
  setText("lblFeeStCode", d.lblStudentCode);
  setText("lblFeeStName", d.lblStudentName);
  setText("lblFeeType", d.lblFeeType);
  setText("lblFeeAmt", d.lblAmount);
  setText("lblFeePeriod", d.lblPeriod);
  setPlaceholder("feeStudentCode", d.feeStudentCodePh);
  setPlaceholder("feeStudentName", d.feeStudentNamePh);
  setPlaceholder("feeAmountInput", d.feeAmountPh);
  setPlaceholder("feePeriodInput", d.feePeriodPh);
  setPlaceholder("feeSearchInput", d.searchPh);
  updateSelectLabels("feeTypeSelect", d.feeTypes);
  setText("feeAddBtn", d.feeAddBtn);
  setText("feesHeading", d.feesHeading);

  setText("profileHeading", d.profileHeading);
  setText("changePhotoBtn", d.changePhotoBtn);
  setText("settingsFullscreenBtn", d.fullscreenBtn);
  setText("settingsLogoutBtn", d.logoutBtn);
  setText("settingsTogglesHeading", d.settingsTogglesHeading);
  setText("modernUiLabel", d.modernUiLabel);
  setText("masterToggleLabel", d.masterToggleLabel);
  setText("darkModeLabel", d.darkModeLabel);
  setText("quietHoursLabel", d.quietHoursLabel);
  setText("lowDataLabel", d.lowDataLabel);
  setText("autoPlayLabel", d.autoPlayLabel);
  setText("fontScaleLabel", d.fontScaleLabel);
  setText("testTtsBtn", `🔊 ${d.testTtsBtn}`);
  setText("savedItemsHeading", d.savedHeading);

  // Owner Command sub-tabs & labels
  setText("ownerHeading", d.ownerHeading);
  setText("ownerRoleBadge", trRole("SUPER_ADMIN"));
  setText("owTabOverview", d.owTabOverview);
  setText("owTabUsers", d.owTabUsers);
  setText("owTabRevoked", d.owTabRevoked);
  setText("owTabDevices", d.owTabDevices);
  setText("owTabConfig", d.owTabConfig);
  setText("owTabReleases", d.owTabReleases);
  setText("owKpiUsersLbl", d.ownerUsersHeading);
  setText("owKpiRevokedLbl", d.revokedCountLbl);
  setText("owKpiDevLbl", d.pendingDevCountLbl);
  setText("owKpiStudentsLbl", d.studentsCountLbl);
  setText("ownerWarning", d.ownerWarning);
  setText("restoreDirectorBtn", d.restoreDirectorBtn);
  setText("exportBackupBtn", d.exportBackupBtn);

  setText("ownerIssueHeading", d.ownerIssueHeading);
  setText("ownerPermsNote", d.ownerPermsNote);
  setText("ownerPermsCheckHeading", d.ownerPermsCheckHeading);
  setText("lblOwName", d.lblFullName);
  setText("lblOwRole", d.lblRole);
  setText("lblOwEmail", d.lblEmail);
  setText("lblOwClass", d.lblClassDept);
  setText("lblOwId", d.lblSchoolId);
  setText("lblOwPw", d.lblPassword);
  setPlaceholder("ownerUserNameInput", d.ownerUserNamePh);
  setPlaceholder("ownerUserEmailInput", d.ownerUserEmailPh);
  setPlaceholder("ownerUserClassInput", d.ownerUserClassPh);
  setPlaceholder("ownerSchoolIdInput", d.ownerSchoolIdPh);
  setPlaceholder("ownerPasswordInput", d.ownerPasswordPh);
  updateSelectLabels("ownerUserRoleSelect", d.roles);
  setText("genSchoolIdBtn", d.genIdBtn);
  setText("genPasswordBtn", d.genPwBtn);
  setText("ownerIssueSubmitBtn", d.ownerIssueBtn);

  setText("ownerReleaseHeading", d.ownerReleaseHeading);
  setText("lblRelId", d.lblSchoolId);
  setText("lblRelOldEmail", d.lblOldEmail);
  setPlaceholder("releaseSchoolIdInput", d.ownerSchoolIdPh);
  setPlaceholder("releaseOldEmailInput", d.releaseOldEmailPh);
  setText("ownerReleaseIdBtn", d.ownerReleaseBtn);

  setText("ownerRevokeHeading", d.ownerRevokeHeading);
  setText("lblRevEmail", d.lblEmail);
  setText("lblRevId", d.lblSchoolId);
  setText("lblRevDevice", d.lblDeviceId);
  setPlaceholder("revokeEmailInput", d.revokeEmailPh);
  setPlaceholder("revokeIdInput", d.revokeIdPh);
  setPlaceholder("revokeDeviceInput", d.revokeDevicePh);
  setText("ownerBlockBtn", d.blockBtn);
  setText("ownerUnblockBtn", d.unblockBtn);

  setText("revFilterAll", d.revFilterAll);
  setText("revFilterEmails", d.revFilterEmails);
  setText("revFilterIds", d.revFilterIds);
  setText("revFilterDevices", d.revFilterDevices);
  setText("revFilterUsers", d.revFilterUsers);
  setPlaceholder("ownerDirSearchInput", d.searchPh);
  setPlaceholder("ownerRevSearchInput", d.searchPh);
  setText("ownerRevShowMoreBtn", d.showMoreBtn);

  setText("ownerReleaseHeadingApp", d.ownerReleaseHeadingApp);
  setText("lblRelVerCode", d.lblVerCode);
  setText("lblRelVerName", d.lblVerName);
  setText("lblRelMinCode", d.lblMinCode);
  setText("lblRelUrl", d.lblApkUrl);
  setPlaceholder("relVerCode", d.relVerCodePh);
  setPlaceholder("relVerName", d.relVerNamePh);
  setPlaceholder("relMinCode", d.relMinCodePh);
  setText("relMandatoryLbl", d.relMandatoryLbl);
  setText("publishReleaseBtn", d.publishReleaseBtn);
  setText("ownerUsersHeading", d.ownerUsersHeading);
  setText("ownerRevokedHeading", d.ownerRevokedHeading);
  setText("ownerDeviceReqHeading", d.ownerDeviceReqHeading);

  setText("ownerRemoteHeading", d.ownerRemoteHeading);
  setText("rfCommunityLbl", d.tabCommunity);
  setText("rfMushafLbl", d.tabMushaf);
  setText("rfClassesLbl", d.tabClasses);
  setText("rfQuizLbl", d.tabQuiz);
  setText("rfFeesLbl", d.tabFees);
  setText("rfBrowserLbl", d.openBrowserBtn);
  setText("rfAssistantLbl", d.openAssistantBtn);
  setText("spHeading", d.spHeading);
  setText("spEnforceWebLbl", d.spEnforceWeb);
  setText("spEnforceApkLbl", d.spEnforceApk);
  setText("spAllowDirectorLbl", d.spAllowDirector);
  setText("lblRfReminder", d.lblReminder);
  setText("lblRfAnn", d.lblAnnouncement);
  setPlaceholder("rfReminderInput", d.remoteReminderPh);
  setPlaceholder("rfAnnouncementInput", d.remoteAnnouncementPh);
  setText("saveRemoteConfigBtn", d.remoteSaveBtn);
  setText("clearRemoteAnnBtn", d.remoteClearAnnBtn);
  setText("remoteQuizHeading", d.remoteQuizHeading);
  setText("lblRqQuestion", d.lblQuestion);
  setText("lblRqAns", d.lblCorrectOpt);
  setText("lblRqExplain", d.lblExplain);
  setPlaceholder("rqQuestionInput", d.remoteQuizQPh);
  setPlaceholder("rqOpt1", `${d.remoteQuizOptPh} 1`);
  setPlaceholder("rqOpt2", `${d.remoteQuizOptPh} 2`);
  setPlaceholder("rqOpt3", `${d.remoteQuizOptPh} 3`);
  setPlaceholder("rqOpt4", `${d.remoteQuizOptPh} 4`);
  setPlaceholder("rqExplainInput", d.remoteQuizExpPh);
  setText("rqAddBtn", d.remoteQuizAddBtn);
  setText("remotePinnedTitle", d.remotePinnedTitle);
  applyRemoteConfig();

  setText("browserTitle", d.browserTitle);
  setText("openExternalChromeLink", d.openExternalChrome);
  setText("closeBrowserBtn", d.exitFullscreenBtn);
  setText("browserGoBtn", d.browserGoBtn);
  setText("bmQuranBtn", d.bmQuran);
  setText("bmHadithBtn", d.bmHadith);
  setText("assistantTitle", d.assistantTitle);
  setText("closeAssistantBtn", d.exitFullscreenBtn);
  setText("assistantSendBtn", d.assistantSend);
  setPlaceholder("assistantInput", d.assistantPlaceholder);
  setText("commentsTitle", d.commentsTitle);
  setText("sendCommentBtn", d.sendComment);
  setPlaceholder("commentInput", d.commentPlaceholder);
  setText("forwardTitle", d.forwardTitle);
  setPlaceholder("forwardSearchInput", d.forwardSearchPh);
  setText("iosTitle", d.iosTitle);
  setText("iosStep1", d.iosStep1);
  setText("iosStep2", d.iosStep2);
  setText("iosStep3", d.iosStep3);
  setText("closeIosBtn", d.close);

  if (state.profile) {
    const slotText = state.profile.deviceSlot === 2 ? d.deviceSlot2 : d.deviceSlot1;
    setText("sessionMeta", `${state.profile.schoolIdNo} • ${trRole(state.profile.role)} • ${slotText}`);
  }
  renderReleaseBanner();
  renderSurahSelect();
  renderTajweedLegend();
  if (state.profile) renderAllWorkspace();
  if (el("assistantModal") && !el("assistantModal").classList.contains("hidden")) {
    renderAssistantMessages();
  }
}

function applyLanguage() {
  applyPreLoginLanguage();
  applyWorkspaceLanguage();
}

function showGateScreen(screenName) {
  el("authGateScreen")?.classList.toggle("hidden", screenName !== "auth");
  el("deviceOtpScreen")?.classList.toggle("hidden", screenName !== "otp");
  el("photoGateScreen")?.classList.toggle("hidden", screenName !== "photo");
  el("appMountRoot")?.classList.toggle("hidden", screenName !== "workspace");

  // Hard zero-exposure chrome: hide theme toggle, logout, and footer before auth
  const authed = screenName === "workspace";
  el("themeToggle")?.classList.toggle("hidden", !authed);
  el("headerLogoutBtn")?.classList.toggle("hidden", !authed);
  el("appFooter")?.classList.toggle("hidden", !authed);
}

function clearOtpWatcher() {
  if (state.unsubOtpWatch) {
    state.unsubOtpWatch();
    state.unsubOtpWatch = null;
  }
}

function unmountWorkspace() {
  stopSpeaking();
  clearOtpWatcher();
  if (state.unsubLive) {
    state.unsubLive();
    state.unsubLive = null;
  }
  state.profile = null;
  state.pendingProfile = null;
  state.pendingDeviceInfo = null;
  state.pendingOtpRequest = null;
  state.posts = [];
  state.submissions = [];
  state.payments = [];
  state.students = [];
  state.certificates = [];
  state.editingCertId = "";
  state.activeStudentAction = null;
  stopInAppCameraStream();
  state.workspaceSnapshot = null;
  state.directoryUsers = [];
  state.deviceRequests = [];
  state.mushafAyahs = [];
  state.assistantMessages = [];
  state.expandedPostActions.clear();
  state.revLimit = 15;
  state.workspaceMounted = false;
  try { sessionStorage.removeItem("dh01_active_tab"); } catch (_) {}
  const root = el("appMountRoot");
  if (root) root.replaceChildren();
  applyCaptureProtection();
}

function mapAuthErrorMessage(code) {
  const d = t();
  switch (code) {
    case "REVOKED_EMAIL": return d.suspendedEmail;
    case "REVOKED_ID": return d.suspendedId;
    case "REVOKED_DEVICE": return d.suspendedDevice;
    case "REVOKED_USER": return d.suspendedUser;
    case "INVALID_EMAIL": return d.errInvalidEmail;
    case "INVALID_SCHOOL_ID": return d.errInvalidId;
    case "MISSING_PASSWORD": return d.errMissingPw;
    case "WRONG_PASSWORD": return d.errWrongPw;
    case "ACCOUNT_NOT_FOUND": return d.errNotFound;
    case "EMAIL_MISMATCH": return d.errEmailMismatch;
    case "AUTH_INVALID": return d.errAuthInvalid;
    case "GOOGLE_REQUIRED": return d.errGoogleReq;
    case "ACCOUNT_INACTIVE": return d.errInactive;
    case "PORTAL_ACCESS_DENIED": return d.errPortalDenied;
    case "WEB_STUDENT_CREATION_BLOCKED": return d.studentWebBlockedErr;
    case "TEACHER_MANAGE_DENIED": return d.teacherAccessDenied;
    default: return d.errAuthInvalid;
  }
}

function showSuspendedAndKick(code) {
  const prevId = state.profile?.schoolIdNo || state.pendingProfile?.schoolIdNo || state.pendingDeviceInfo?.schoolIdNo || "";
  if (prevId) clearPersistedEmailVerification(prevId);
  unmountWorkspace();
  signOutSession();
  showGateScreen("auth");

  const d = t();
  let msg = d.suspendedUser;
  if (code === "REVOKED_EMAIL") msg = d.suspendedEmail;
  else if (code === "REVOKED_ID") msg = d.suspendedId;
  else if (code === "REVOKED_DEVICE") msg = d.suspendedDevice;
  setText("suspendedMessage", msg);
  el("suspendedOverlay")?.classList.remove("hidden");
}

function maybeShowInstallBanner() {
  if (!state.workspaceMounted) return;
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent || "");
  const isStandalone = window.matchMedia?.("(display-mode: standalone)").matches || navigator.standalone;
  const show = !isStandalone && !readStr(STORAGE_KEYS.installDismissed) && (Boolean(state.deferredInstallPrompt) || isIos);
  el("installBanner")?.classList.toggle("hidden", !show);
}

function renderReleaseBanner() {
  if (!state.workspaceMounted) return;
  const rel = state.appRelease;
  const banner = el("releaseBanner");
  if (!banner) return;
  const d = t();
  const dl = el("downloadApkBtn");
  if (dl && rel.downloadUrl) dl.href = rel.downloadUrl;
  const btn = el("releaseBannerBtn");
  if (btn && rel.downloadUrl) btn.href = rel.downloadUrl;

  const isRequired =
    Boolean(rel.isMandatory && rel.latestVersionCode > LOCAL_APP_VERSION_CODE) ||
    Number(rel.minSupportedVersionCode || 0) > LOCAL_APP_VERSION_CODE;
  const isAvailable = Number(rel.latestVersionCode || 0) > LOCAL_APP_VERSION_CODE;
  const dismissedVer = Number(readStr(STORAGE_KEYS.dismissedRelease, "0")) || 0;

  if (!isRequired && (!isAvailable || dismissedVer >= rel.latestVersionCode)) {
    banner.classList.add("hidden");
    return;
  }
  banner.classList.remove("hidden");
  banner.classList.toggle("required", isRequired);
  setText("releaseBannerTitle", isRequired ? d.updateRequiredTitle : d.updateAvailableTitle);
  setText("releaseBannerBody", `v${rel.latestVersionName || rel.latestVersionCode}${rel.releaseNotes ? " — " + rel.releaseNotes : ""}`);
  el("releaseBannerDismissBtn")?.classList.toggle("hidden", isRequired);
}

function initialsOf(name) {
  const parts = String(name || "DH").trim().split(/\s+/);
  return ((parts[0]?.[0] || "D") + (parts[1]?.[0] || "H")).toUpperCase();
}

function updateAvatarViews() {
  const p = state.profile;
  if (!p) return;
  const avatar = getSavedAvatar(p.schoolIdNo);
  const img = el("sessionAvatarImg");
  const circle = el("sessionAvatar");
  if (avatar && img && circle) {
    img.src = avatar;
    img.classList.remove("hidden");
    circle.classList.add("hidden");
  } else if (img && circle) {
    img.classList.add("hidden");
    circle.classList.remove("hidden");
    circle.textContent = initialsOf(p.fullName);
  }
}

async function mountAndEnterWorkspace(profile, registry) {
  clearOtpWatcher();
  if (!workspaceUiMod) workspaceUiMod = await import("./workspace-ui.js");
  if (!mushafMod) mushafMod = await import("./mushaf-data.js");
  if (!quizMod) quizMod = await import("./quiz-data.js");

  const root = el("appMountRoot");
  if (!root) return;
  root.replaceChildren(workspaceUiMod.buildAuthenticatedWorkspaceDom(state.appRelease.downloadUrl || DEFAULT_APK_URL));
  state.workspaceMounted = true;
  bindWorkspaceEvents();

  state.profile = profile;
  state.pendingProfile = null;
  state.pendingDeviceInfo = null;
  state.pendingOtpRequest = null;
  if (registry) state.revokedRegistry = registry;

  const isOwner = Boolean(profile.isOwner);
  const canCertAndManageStudents = isOwnerOrDirectorProfile(profile);
  // Restore active tab cleanly across soft reloads/picker resume
  try {
    const savedTab = sessionStorage.getItem("dh01_active_tab");
    if (savedTab && ["home", "community", "mushaf", "classes", "school", "certs", "quiz", "fees", "settings"].includes(savedTab)) {
      if (savedTab !== "certs" || canCertAndManageStudents) state.activeTab = savedTab;
    }
  } catch (_) {}
  // Owner Command Center stays scoped to SUPER_ADMIN (@Darul Hikam 01) for global revocation/registry control.
  el("ownerCommandCard")?.classList.toggle("hidden", !isOwner);
  el("tabCertificates")?.classList.toggle("hidden", !canCertAndManageStudents);
  el("certRestrictedNotice")?.classList.toggle("hidden", canCertAndManageStudents);
  el("certStudioWrap")?.classList.toggle("hidden", !canCertAndManageStudents);
  el("feeAddCard")?.classList.remove("hidden");
  el("teacherManageCard")?.classList.remove("hidden");
  el("studentPolicyNotice")?.classList.add("hidden");
  el("shStudentPolicyNotice")?.classList.add("hidden");
  el("studentAddCard")?.classList.remove("hidden");
  el("classAddCard")?.classList.remove("hidden");
  el("hifzAddCard")?.classList.remove("hidden");
  el("examAddCard")?.classList.remove("hidden");
  el("annAddCard")?.classList.remove("hidden");
  el("docAddCard")?.classList.remove("hidden");
  el("schoolConfigForm")?.classList.remove("hidden");
  el("emailVerifyBanner")?.classList.toggle("hidden", Boolean(profile.emailVerifiedOnce));
  setText("sessionName", profile.fullName);
  const cDate = el("certDateInput");
  if (cDate && !cDate.value) cDate.value = new Date().toISOString().slice(0, 10);
  updateAvatarViews();
  applyThemeAndScale();
  applyWorkspaceLanguage();
  if (isOwner) renderOwnerPermsCheckboxes();
  applyCaptureProtection();
  maybeShowInstallBanner();

  showGateScreen("workspace");
  switchTab(state.activeTab);
  switchClsTab(state.activeClsTab);
  switchShTab(state.activeShTab);
  if (isOwner) switchOwTab(state.activeOwTab);
  startLiveSubscriptions();
  if (profile.emailVerifiedOnce) {
    syncEmailVerificationToLiveState(profile).catch(() => {});
  }
  renderAllWorkspace();
  if (!state.mushafAyahs.length) loadAndRenderMushaf();
}

function proceedAfterAuth(profile, registry) {
  const existingAvatar = getSavedAvatar(profile.schoolIdNo);
  if (!existingAvatar) {
    state.pendingProfile = profile;
    if (registry) state.revokedRegistry = registry;
    state.pendingPhotoDataUrl = "";
    const ph = el("photoGatePlaceholder");
    const pv = el("photoGatePreview");
    if (ph) { ph.textContent = initialsOf(profile.fullName); ph.classList.remove("hidden"); }
    if (pv) pv.classList.add("hidden");
    el("photoGateErr")?.classList.add("hidden");
    showGateScreen("photo");
    return;
  }
  mountAndEnterWorkspace(profile, registry).catch(() => showToast(t().errGeneric));
}

async function handleLoginSubmit(method = "password") {
  const errBox = el("loginErrorBox");
  errBox?.classList.add("hidden");
  const email = el("loginEmail")?.value || "";
  const schoolId = el("loginSchoolId")?.value || "";
  const password = el("loginPassword")?.value || "";
  const btn = method === "google" ? el("googleVerifyLoginBtn") : el("loginSubmitBtn");
  if (btn) btn.disabled = true;

  try {
    await deviceIdReady;
    const { profile, registry } = await authenticateMemberOrOwner({
      email,
      schoolId,
      password,
      deviceId: DEVICE_ID,
      method
    });
    proceedAfterAuth(profile, registry);
  } catch (err) {
    const code = err?.code || err?.message || "AUTH_INVALID";
    if (code === "DEVICE_MISMATCH" && err.pendingDeviceInfo) {
      state.pendingDeviceInfo = err.pendingDeviceInfo;
      state.pendingOtpRequest = null;
      setText("deviceCurrentId", DEVICE_ID);
      el("deviceOtpStatus")?.classList.add("hidden");
      const otpIn = el("otpCodeInput");
      if (otpIn) otpIn.value = "";
      showGateScreen("otp");
      return;
    }
    if (errBox) {
      errBox.textContent = mapAuthErrorMessage(code);
      errBox.classList.remove("hidden");
    }
  } finally {
    if (btn) btn.disabled = false;
  }
}

function profileFromApprovedDevice(info) {
  const verifiedOnce = hasMatchingOneTimeVerification(info.schoolIdNo, info.email);
  return {
    uid: info.uid,
    email: info.email,
    schoolIdNo: info.schoolIdNo,
    fullName: info.fullName,
    role: info.role || "STUDENT",
    branchId: Number(info.branchId || 1),
    classOrDepartment: String(info.classOrDepartment || ""),
    linkedStudentCodesCsv: String(info.linkedStudentCodesCsv || ""),
    delegatedPermissionsCsv: String(info.delegatedPermissionsCsv || ""),
    delegatedPermissions: Array.isArray(info.delegatedPermissions) ? info.delegatedPermissions : [],
    activeStatus: true,
    ownerApproved: true,
    isOwner: false,
    isAdmin: Boolean(info.isAdmin),
    hasAdminGrant: Boolean(info.hasAdminGrant),
    emailVerified: verifiedOnce,
    emailVerifiedOnce: verifiedOnce,
    needsEmailVerification: !verifiedOnce,
    deviceId: DEVICE_ID,
    deviceSlot: 2
  };
}

function compressImageToDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("READ_ERR"));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("IMG_ERR"));
      img.onload = () => {
        const maxSide = 256;
        let w = img.width;
        let h = img.height;
        if (w > h && w > maxSide) { h = Math.round((h * maxSide) / w); w = maxSide; }
        else if (h >= w && h > maxSide) { w = Math.round((w * maxSide) / h); h = maxSide; }
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        canvas.getContext("2d").drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL("image/jpeg", 0.78));
      };
      img.src = String(reader.result || "");
    };
    reader.readAsDataURL(file);
  });
}

function startLiveSubscriptions() {
  if (state.unsubLive) {
    state.unsubLive();
    state.unsubLive = null;
  }
  if (!state.profile) return;

  state.unsubLive = subscribeLiveData(state.profile, {
    onRevokedRegistry(reg) {
      state.revokedRegistry = reg;
      if (!state.profile) return;
      const reason = checkIdentityRevoked(reg, {
        email: state.profile.email,
        connectedGoogleEmail: state.profile.email,
        schoolIdNo: state.profile.schoolIdNo,
        uid: state.profile.uid,
        deviceId: DEVICE_ID
      });
      if (reason) {
        showSuspendedAndKick(reason);
        return;
      }
      if (state.profile.isOwner) renderOwnerRevokedList();
    },
    onAppRelease(rel) {
      state.appRelease = { ...state.appRelease, ...rel };
      renderReleaseBanner();
    },
    onRemoteConfig(cfg) {
      state.remoteConfig = { ...state.remoteConfig, ...cfg };
      applyRemoteConfig();
      if (state.workspaceMounted && state.activeTab === "quiz") renderQuiz();
    },
    onMyUserDoc(docData) {
      if (state.profile && docData.activeStatus === false) {
        showSuspendedAndKick("REVOKED_USER");
      }
    },
    onPosts(list) {
      state.posts = list;
      renderKpis();
      renderHomeFeed();
      renderCommunityFeed();
      renderSavedItems();
    },
    onStudySubmissions(list) {
      state.submissions = list;
      renderKpis();
      renderStudySubmissions();
    },
    onPayments(list) {
      state.payments = list;
      renderKpis();
      renderFees();
    },
    onStudents(list) {
      state.students = list;
      renderKpis();
      renderStudentsDirectory();
    },
    onCertificates(list) {
      state.certificates = Array.isArray(list) ? list : [];
      if (state.workspaceMounted) {
        renderCertificatesList();
        if (state.activeTab === "certs") renderListPane();
      }
    },
    onWorkspaceSnapshot(snap) {
      state.workspaceSnapshot = snap;
      if (state.profile && snap?.emailVerifiedOnce === true &&
          String(snap.verifiedEmail || "").toLowerCase() === String(state.profile.email || "").toLowerCase()) {
        state.profile.emailVerifiedOnce = true;
        state.profile.needsEmailVerification = false;
        el("emailVerifyBanner")?.classList.add("hidden");
      }
      renderKpis();
      renderSyncedLessons();
      renderTeachersDirectory();
      renderTimetable();
      renderQuranLogs();
      renderAttendanceAndExams();
      renderStudentsDirectory();
      renderAnnouncementsAndEvents();
      renderLibraryDocs();
      renderInboxMessages();
      renderSchoolConfigAndBranches();
    },
    onDirectoryUsers(list) {
      state.directoryUsers = list;
      if (state.profile?.isOwner) {
        renderOwnerOverviewStats();
        renderOwnerDirectory();
      }
    },
    onDeviceRequests(list) {
      state.deviceRequests = list;
      if (state.profile?.isOwner) {
        renderOwnerOverviewStats();
        renderOwnerDeviceRequests();
      }
    }
  });
}

function applyRemoteConfig() {
  if (!state.workspaceMounted) return;
  const flags = state.remoteConfig.featureFlags || {};
  const toggleFlag = (id, key) => {
    const enabled = flags[key] !== false;
    el(id)?.classList.toggle("hidden", !enabled);
    const chkMap = {
      community: "rfCommunity",
      mushaf: "rfMushaf",
      classes: "rfClasses",
      quiz: "rfQuiz",
      fees: "rfFees",
      browser: "rfBrowser",
      assistant: "rfAssistant"
    };
    const chk = el(chkMap[key]);
    if (chk) chk.checked = enabled;
  };
  toggleFlag("tabCommunity", "community");
  toggleFlag("tabMushaf", "mushaf");
  toggleFlag("tabClasses", "classes");
  toggleFlag("tabQuiz", "quiz");
  toggleFlag("tabFees", "fees");
  toggleFlag("openBrowserBtn", "browser");
  toggleFlag("openAssistantBtn", "assistant");

  document.querySelectorAll("[data-open-tab]").forEach((tile) => {
    const key = tile.dataset.openTab;
    tile.classList.toggle("hidden", flags[key] === false);
  });
  if (state.activeTab !== "home" && flags[state.activeTab] === false) {
    switchTab("home");
  }

  const rem = state.remoteConfig.dailyReminder;
  const remText = rem && typeof rem === "object" ? (rem[state.lang] || rem.ha || "") : "";
  setText("dailyReminderBody", remText || t().dailyReminderBody);

  const annList = state.remoteConfig.announcements;
  const latest = Array.isArray(annList) && annList.length ? annList[0] : null;
  const annText = latest
    ? (typeof latest === "string" ? latest : (latest[state.lang] || latest.text || latest.ha || ""))
    : "";
  el("remotePinnedCard")?.classList.toggle("hidden", !annText);
  setText("remotePinnedBody", annText);

  const sp = parseScreenshotPolicy(state.remoteConfig.screenshotPolicy);
  state.remoteConfig.screenshotPolicy = sp;
  const spWeb = el("spEnforceWeb");
  const spApk = el("spEnforceApk");
  const spDir = el("spAllowDirector");
  if (spWeb) spWeb.checked = sp.enforceOnWeb !== false;
  if (spApk) spApk.checked = sp.enforceOnApk !== false;
  if (spDir) spDir.checked = sp.allowRoles.includes("DIRECTOR");
  applyCaptureProtection();
  if (state.profile) renderProfileDetails();
}

function setDrawerOpen(open) {
  const pane = el("wsListPane");
  const bd = el("listDrawerBackdrop");
  if (!pane || !bd) return;
  pane.classList.toggle("drawer-open", Boolean(open));
  bd.classList.toggle("hidden", !open);
}

function paneTitleForTab(tab) {
  const d = t();
  switch (tab) {
    case "community": return d.paneTitleCommunity;
    case "mushaf": return d.paneTitleMushaf;
    case "classes": return d.paneTitleClasses;
    case "school": return d.paneTitleSchool;
    case "certs": return d.paneTitleCerts;
    case "quiz": return d.paneTitleQuiz;
    case "fees": return d.paneTitleFees;
    case "settings": return d.paneTitleSettings;
    default: return d.paneTitleHome;
  }
}

function makePaneItem(glyph, title, subtitle, active, onClick) {
  const b = make("button", `pane-item${active ? " active" : ""}`);
  b.type = "button";
  const av = make("span", "pane-item-avatar", glyph);
  const copy = make("div", "pane-item-copy");
  copy.append(make("strong", "", title), make("small", "", subtitle || ""));
  b.append(av, copy);
  b.addEventListener("click", () => {
    onClick();
    if (window.innerWidth <= 1180) setDrawerOpen(false);
  });
  return b;
}

function renderListPane(filterOverride) {
  const host = el("listPaneBody");
  if (!host || !state.workspaceMounted) return;
  const d = t();
  const titleText = paneTitleForTab(state.activeTab);
  setText("listPaneTitle", titleText);
  setText("mainSectionTitle", titleText);
  const q = String(filterOverride !== undefined ? filterOverride : (el("listPaneSearch")?.value || "")).trim().toLowerCase();
  const items = [];
  const pushIfMatch = (glyph, title, subtitle, active, onClick) => {
    if (!q || `${title} ${subtitle}`.toLowerCase().includes(q)) {
      items.push(makePaneItem(glyph, title, subtitle, active, onClick));
    }
  };

  if (state.activeTab === "mushaf" && mushafMod) {
    mushafMod.SURAH_INDEX.slice(0, 114).forEach(([num, ar, tr, , , ayahs]) => {
      const label = state.lang === "ar" ? `${num}. ${ar}` : `${num}. ${tr} — ${ar}`;
      pushIfMatch(String(num), label, `${ayahs} ${d.ayahsWord}`, num === state.mushafSurah, () => {
        state.mushafSurah = num;
        const sel = el("surahSelect");
        if (sel) sel.value = String(num);
        loadAndRenderMushaf();
        renderListPane();
      });
    });
  } else if (state.activeTab === "classes") {
    [
      ["subs", "▤", d.clsSubmissions, `${state.submissions.length}`],
      ["teachers", "✦", d.clsTeachers, `${(state.workspaceSnapshot?.teachers || []).length}`],
      ["schedule", "◷", d.clsTimetable, `${(state.workspaceSnapshot?.classes || []).length}`],
      ["logs", "﷽", d.clsQuranLogs, `${(state.workspaceSnapshot?.hifzRecords || []).length}`],
      ["exams", "✓", d.clsExams, `${(state.workspaceSnapshot?.exams || []).length}`]
    ].forEach(([key, g, lbl, sub]) => {
      pushIfMatch(g, lbl, sub, state.activeClsTab === key, () => {
        switchClsTab(key);
        renderListPane();
      });
    });
  } else if (state.activeTab === "school") {
    [
      ["students", "◉", d.shStudents, `${getMergedStudents().length}`],
      ["notices", "◈", d.shAnnouncements, `${(state.workspaceSnapshot?.announcements || []).length}`],
      ["docs", "▤", d.shDocs, `${(state.workspaceSnapshot?.schoolDocuments || []).length}`],
      ["inbox", "✉", d.shInbox, `${(state.workspaceSnapshot?.messages || []).length}`],
      ["config", "⚙", d.shConfig, "DH 01"]
    ].forEach(([key, g, lbl, sub]) => {
      pushIfMatch(g, lbl, sub, state.activeShTab === key, () => {
        switchShTab(key);
        renderListPane();
      });
    });
  } else if (state.activeTab === "settings" && state.profile?.isOwner) {
    [
      ["overview", "⌂", d.owTabOverview, ""],
      ["users", "◉", d.owTabUsers, `${state.directoryUsers.length}`],
      ["revoked", "⊘", d.owTabRevoked, `${countRevokedEntries(state.revokedRegistry)}`],
      ["devices", "⊞", d.owTabDevices, `${state.deviceRequests.filter((r) => r.status === "PENDING").length}`],
      ["config", "⚙", d.owTabConfig, "Live"],
      ["releases", "↑", d.owTabReleases, "APK"]
    ].forEach(([key, g, lbl, sub]) => {
      pushIfMatch(g, lbl, sub, state.activeOwTab === key, () => {
        switchOwTab(key);
        el("ownerCommandCard")?.scrollIntoView({ behavior: "smooth", block: "start" });
        renderListPane();
      });
    });
  } else if (state.activeTab === "fees") {
    state.payments.slice(0, 25).forEach((pay) => {
      pushIfMatch("₦", `${pay.studentName || pay.studentCode}`, `₦${Number(pay.amountNgn || 0).toLocaleString()} • ${trFeeType(pay.feeType)}`, false, () => {
        printReceiptWindow(pay);
      });
    });
  } else if (state.activeTab === "community") {
    state.posts.filter((p) => !state.hiddenPostIds.has(p.id)).slice(0, 20).forEach((p) => {
      pushIfMatch(initialsOf(p.authorName), p.title || p.authorName, `${p.authorName || ""} • ${trPostType(p.postType)}`, false, () => {
        openCommentsModal(p);
      });
    });
  } else if (state.activeTab === "certs" && isOwnerOrDirectorProfile(state.profile)) {
    state.certificates.slice(0, 30).forEach((c) => {
      pushIfMatch("❖", c.studentName || c.certificateNumber, `${c.title || ""} • ${c.grade || ""}`, c.id === state.editingCertId, () => {
        loadCertificateIntoForm(c);
      });
    });
  } else {
    const navList = [
      ["home", "⌂", d.tabHome, d.homeUpdates],
      ["community", "◈", d.tabCommunity, `${state.posts.length}`],
      ["mushaf", "﷽", d.tabMushaf, "114"],
      ["classes", "▤", d.tabClasses, `${state.submissions.length}`],
      ["school", "▦", d.tabSchoolHub, `${getMergedStudents().length}`]
    ];
    if (isOwnerOrDirectorProfile(state.profile)) {
      navList.push(["certs", "❖", d.tabCertificates, `${state.certificates.length}`]);
    }
    navList.push(
      ["quiz", "✦", d.tabQuiz, `${d.quizBest}: ${state.quizBest}`],
      ["fees", "₦", d.tabFees, `${state.payments.length}`],
      ["settings", "⚙", d.tabSettings, trRole(state.profile?.role || "MEMBER")]
    );
    navList.forEach(([tabKey, g, lbl, sub]) => {
      pushIfMatch(g, lbl, sub, state.activeTab === tabKey, () => switchTab(tabKey));
    });
  }

  host.replaceChildren(...(items.length ? items : [make("p", "muted", d.noResultsFound)]));
}

function switchTab(tab) {
  if (tab === "certs" && !isOwnerOrDirectorProfile(state.profile)) {
    showToast(t().certOnlyNote);
    return;
  }
  state.activeTab = tab;
  try { sessionStorage.setItem("dh01_active_tab", tab); } catch (_) {}
  document.querySelectorAll(".tab-btn").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
  document.querySelectorAll(".tab-panel").forEach((p) => p.classList.toggle("hidden", p.id !== `panel-${tab}`));
  if (tab === "mushaf" && !state.mushafAyahs.length) loadAndRenderMushaf();
  if (tab === "quiz") renderQuiz();
  if (tab === "certs") { updateCertificateLivePreview(); renderCertificatesList(); }
  renderListPane();
}

function switchClsTab(tab) {
  state.activeClsTab = tab;
  document.querySelectorAll("[data-cls-tab]").forEach((b) => b.classList.toggle("active", b.dataset.clsTab === tab));
  ["subs", "teachers", "schedule", "logs", "exams"].forEach((k) => {
    el(`cls-pane-${k}`)?.classList.toggle("hidden", k !== tab);
  });
}

function switchShTab(tab) {
  state.activeShTab = tab;
  document.querySelectorAll("[data-sh-tab]").forEach((b) => b.classList.toggle("active", b.dataset.shTab === tab));
  ["students", "notices", "docs", "inbox", "config"].forEach((k) => {
    el(`sh-pane-${k}`)?.classList.toggle("hidden", k !== tab);
  });
}

function switchOwTab(tab) {
  state.activeOwTab = tab;
  document.querySelectorAll("[data-ow-tab]").forEach((b) => b.classList.toggle("active", b.dataset.owTab === tab));
  ["overview", "users", "revoked", "devices", "config", "releases"].forEach((k) => {
    el(`ow-pane-${k}`)?.classList.toggle("hidden", k !== tab);
  });
}

function renderAllWorkspace() {
  if (!state.workspaceMounted) return;
  renderKpis();
  renderHomeFeed();
  renderCommunityFeed();
  renderStudySubmissions();
  renderTeachersDirectory();
  renderSyncedLessons();
  renderTimetable();
  renderQuranLogs();
  renderAttendanceAndExams();
  renderStudentsDirectory();
  if (isOwnerOrDirectorProfile(state.profile)) {
    updateCertificateLivePreview();
    renderCertificatesList();
  }
  renderAnnouncementsAndEvents();
  renderLibraryDocs();
  renderInboxMessages();
  renderSchoolConfigAndBranches();
  renderQuiz();
  renderFees();
  renderProfileDetails();
  renderSavedItems();
  if (state.profile?.isOwner) {
    renderOwnerOverviewStats();
    renderOwnerDirectory();
    renderOwnerRevokedList();
    renderOwnerDeviceRequests();
  }
  renderListPane();
}

function getMergedStudents() {
  const byCode = new Map();
  const snapStudents = Array.isArray(state.workspaceSnapshot?.students) ? state.workspaceSnapshot.students : [];
  snapStudents.forEach((s) => {
    const key = String(s.studentCode || s.id || "").toUpperCase();
    if (key) byCode.set(key, s);
  });
  state.students.forEach((s) => {
    const key = String(s.studentCode || s.id || "").toUpperCase();
    if (key) byCode.set(key, { ...(byCode.get(key) || {}), ...s });
  });
  return [...byCode.values()];
}

function countRevokedEntries(reg) {
  if (!reg) return 0;
  return (
    (reg.revokedEmails?.length || 0) +
    (reg.revokedSchoolIds?.length || 0) +
    (reg.revokedDeviceIds?.length || 0) +
    (reg.revokedUserIds?.length || 0)
  );
}

function renderOwnerOverviewStats() {
  if (!state.profile?.isOwner) return;
  setText("owKpiUsersVal", String(state.directoryUsers.length));
  setText("owKpiRevokedVal", String(countRevokedEntries(state.revokedRegistry)));
  const pendingDev = state.deviceRequests.filter((r) => r.status === "PENDING").length;
  setText("owKpiDevVal", String(pendingDev));
  setText("owKpiStudentsVal", String(getMergedStudents().length));
}

function renderKpis() {
  const visiblePosts = state.posts.filter((p) => !state.hiddenPostIds.has(p.id));
  const totalFees = state.payments.reduce((acc, p) => acc + Number(p.amountNgn || 0), 0);
  const teachersCount = Array.isArray(state.workspaceSnapshot?.teachers) ? state.workspaceSnapshot.teachers.length : 0;
  setText("kpiPostsCount", String(visiblePosts.length));
  setText("kpiSubsCount", String(state.submissions.length));
  setText("kpiFeesTotal", `₦${totalFees.toLocaleString()}`);
  setText("kpiSavedCount", String(state.savedPostIds.size));
  setText("kpiStudentsCount", String(getMergedStudents().length));
  setText("kpiTeachersCount", String(teachersCount));
  if (state.profile?.isOwner) renderOwnerOverviewStats();
}

function shareUrlForPost(post) {
  return `${window.location.origin}${window.location.pathname}?post=${encodeURIComponent(post.id || "")}`;
}

function buildPostCard(post) {
  const d = t();
  const card = make("article", "feed-item");
  const meta = make("div", "feed-meta");
  meta.append(
    make("strong", "", `${post.authorName || OWNER_USERNAME} • ${trRole(post.authorRole || "MEMBER")}`),
    make("span", "feed-badge", `${trPostType(post.postType || "POST")} • ${post.classTag || d.postClassPlaceholder}`)
  );

  const actions = make("div", "feed-actions");
  const liked = state.likedPostIds.has(post.id);
  const likeBtn = make("button", `action-chip${liked ? " active" : ""}`, `❤ ${d.like} (${Number(post.likesCount || 0)})`);
  likeBtn.type = "button";
  likeBtn.addEventListener("click", async () => {
    const nextLiked = !state.likedPostIds.has(post.id);
    if (nextLiked) state.likedPostIds.add(post.id);
    else state.likedPostIds.delete(post.id);
    writeJson(STORAGE_KEYS.likedPosts, [...state.likedPostIds]);
    renderCommunityFeed();
    renderHomeFeed();
    try { await updateCommunityPostLikes(post.id, nextLiked ? 1 : -1); } catch (_) {}
  });

  const interesting = state.interestingPostIds.has(post.id);
  const intBtn = make("button", `action-chip${interesting ? " active" : ""}`, `★ ${d.interesting}`);
  intBtn.type = "button";
  intBtn.addEventListener("click", () => {
    if (state.interestingPostIds.has(post.id)) state.interestingPostIds.delete(post.id);
    else state.interestingPostIds.add(post.id);
    writeJson(STORAGE_KEYS.interestingPosts, [...state.interestingPostIds]);
    renderCommunityFeed();
    renderHomeFeed();
  });

  const saved = state.savedPostIds.has(post.id);
  const saveBtn = make("button", `action-chip${saved ? " active" : ""}`, `🔖 ${saved ? d.saved : d.save}`);
  saveBtn.type = "button";
  saveBtn.addEventListener("click", () => {
    if (state.savedPostIds.has(post.id)) {
      state.savedPostIds.delete(post.id);
      showToast(d.removedSave);
    } else {
      state.savedPostIds.add(post.id);
      showToast(d.saved);
    }
    writeJson(STORAGE_KEYS.savedPosts, [...state.savedPostIds]);
    renderKpis();
    renderCommunityFeed();
    renderHomeFeed();
    renderSavedItems();
  });

  const commentBtn = make("button", "action-chip", `💬 ${d.comment} (${Number(post.commentsCount || 0)})`);
  commentBtn.type = "button";
  commentBtn.addEventListener("click", () => openCommentsModal(post));

  const copyBtn = make("button", "action-chip", `🔗 ${d.copyLink}`);
  copyBtn.type = "button";
  copyBtn.addEventListener("click", async () => {
    try { await navigator.clipboard.writeText(shareUrlForPost(post)); } catch (_) {}
    showToast(d.copied);
  });

  const fwdBtn = make("button", "action-chip", `↪ ${d.forward}`);
  fwdBtn.type = "button";
  fwdBtn.addEventListener("click", () => openForwardModal(post));

  const waBtn = make("button", "action-chip", `↗ ${d.shareWa}`);
  waBtn.type = "button";
  waBtn.addEventListener("click", () => {
    const apk = state.appRelease.downloadUrl || DEFAULT_APK_URL;
    const text = `DH 01 (${OWNER_USERNAME})\n${post.title}\n\n${post.caption}\n\n${shareUrlForPost(post)}\n${d.downloadApk}: ${apk}`;
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank", "noopener");
  });

  const hideBtn = make("button", "action-chip", d.hide);
  hideBtn.type = "button";
  hideBtn.addEventListener("click", () => {
    state.hiddenPostIds.add(post.id);
    state.lastHiddenId = post.id;
    writeJson(STORAGE_KEYS.hiddenPosts, [...state.hiddenPostIds]);
    el("undoHideBtn")?.classList.remove("hidden");
    showToast(d.hiddenMsg);
    renderKpis();
    renderCommunityFeed();
    renderHomeFeed();
  });

  const expanded = state.expandedPostActions.has(post.id);
  const moreBtn = make("button", `action-chip${expanded ? " active" : ""}`, expanded ? `${d.lessActionsBtn} ▴` : `${d.moreActionsBtn} ▾`);
  moreBtn.type = "button";
  moreBtn.addEventListener("click", () => {
    if (state.expandedPostActions.has(post.id)) state.expandedPostActions.delete(post.id);
    else state.expandedPostActions.add(post.id);
    renderCommunityFeed();
    renderHomeFeed();
  });

  actions.append(likeBtn, saveBtn, commentBtn, moreBtn);

  const extraRow = make("div", `feed-actions feed-actions-extra${expanded ? "" : " hidden"}`);
  extraRow.append(intBtn, copyBtn, fwdBtn, waBtn, hideBtn);

  if (state.profile && (post.authorId === state.profile.uid || state.profile.isOwner || state.profile.isAdmin)) {
    const delBtn = make("button", "action-chip danger", d.deleteBtn);
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      try {
        await deleteCommunityPostDoc(post.id);
        showToast(d.deletedMsg);
      } catch (_) {
        showToast(d.errGeneric);
      }
    });
    extraRow.append(delBtn);
  }

  card.append(meta, make("h3", "", post.title || ""), make("p", "", post.caption || ""), actions, extraRow);
  return card;
}

function renderHomeFeed() {
  const host = el("homeFeedList");
  if (!host) return;
  const visible = state.posts.filter((p) => !state.hiddenPostIds.has(p.id)).slice(0, 5);
  host.replaceChildren(...(visible.length ? visible.map(buildPostCard) : [make("p", "muted", t().emptyPosts)]));
}

function renderCommunityFeed() {
  const host = el("communityFeedList");
  if (!host) return;
  const visible = state.posts.filter((p) => !state.hiddenPostIds.has(p.id));
  el("undoHideBtn")?.classList.toggle("hidden", !state.lastHiddenId);
  host.replaceChildren(...(visible.length ? visible.map(buildPostCard) : [make("p", "muted", t().emptyPosts)]));
}

function openCommentsModal(post) {
  state.activePostForComments = post;
  renderCommentsList();
  el("commentsModal")?.classList.remove("hidden");
}

function renderCommentsList() {
  const host = el("commentsList");
  const post = state.activePostForComments;
  if (!host || !post) return;
  const list = state.commentsByPost[post.id] || [];
  if (!list.length) {
    host.replaceChildren(make("p", "muted", t().emptyPosts));
    return;
  }
  host.replaceChildren(
    ...list.map((c) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(make("strong", "", c.author), make("span", "", c.time));
      row.append(meta, make("p", "", c.text));
      return row;
    })
  );
}

function openForwardModal(post) {
  state.activePostForForward = post;
  const s = el("forwardSearchInput");
  if (s) s.value = "";
  renderForwardRecipients("");
  el("forwardModal")?.classList.remove("hidden");
}

function renderForwardRecipients(queryText) {
  const host = el("forwardRecipientsList");
  if (!host) return;
  const q = String(queryText || "").trim().toLowerCase();
  const candidates = [];
  const seen = new Set();

  const addCandidate = (id, name, role, email, schoolId, uid) => {
    if (!id || seen.has(id)) return;
    if (checkIdentityRevoked(state.revokedRegistry, { email, schoolIdNo: schoolId, uid })) return;
    seen.add(id);
    candidates.push({ id, name, role, schoolId });
  };

  addCandidate(OWNER_SCHOOL_ID, OWNER_USERNAME, "SUPER_ADMIN", BOOTSTRAP_ADMIN_EMAIL, OWNER_SCHOOL_ID, "");
  state.directoryUsers.forEach((u) => {
    if (u.activeStatus === false || u.ownerApproved === false) return;
    addCandidate(u.schoolIdNo || u.id, u.fullName || u.email, u.role || "MEMBER", u.email || "", u.schoolIdNo || "", u.id);
  });
  state.students.forEach((s) => {
    if (s.activeStatus === false) return;
    addCandidate(s.studentCode || s.id, s.fullName || s.studentCode, "STUDENT", "", s.studentCode || "", "");
  });

  const filtered = candidates.filter((c) => !q || `${c.name} ${trRole(c.role)} ${c.schoolId}`.toLowerCase().includes(q));
  if (!filtered.length) {
    host.replaceChildren(make("p", "muted", t().forwardEmpty));
    return;
  }
  host.replaceChildren(
    ...filtered.map((rec) => {
      const b = make("button", "recipient-row");
      b.type = "button";
      b.append(make("strong", "", rec.name), make("small", "muted", `${rec.schoolId} • ${trRole(rec.role)}`));
      b.addEventListener("click", async () => {
        if (!state.activePostForForward || !state.profile) return;
        try {
          await saveWorkspaceForwardsNote(state.profile, {
            recipientId: rec.id,
            recipientName: rec.name,
            subject: state.activePostForForward.title || "DH 01",
            body: `${state.activePostForForward.caption || ""}\n\n${shareUrlForPost(state.activePostForForward)}`
          });
        } catch (_) {}
        el("forwardModal")?.classList.add("hidden");
        showToast(t().forwardedMsg);
      });
      return b;
    })
  );
}

// ---------- MUSHAF ----------
function renderSurahSelect(filterText = "") {
  const sel = el("surahSelect");
  if (!sel || !mushafMod) return;
  const q = String(filterText || "").trim().toLowerCase();
  const rows = mushafMod.SURAH_INDEX.filter(([num, ar, tr, en]) =>
    !q || `${num} ${ar} ${tr} ${en}`.toLowerCase().includes(q)
  );
  sel.replaceChildren(
    ...rows.map(([num, ar, tr, , , ayahs, page]) => {
      const label = state.lang === "ar"
        ? `${num}. ${ar} (${ayahs} • ${t().pageWord} ${page})`
        : `${num}. ${tr} — ${ar} (${ayahs} • ${t().pageWord} ${page})`;
      const opt = make("option", "", label);
      opt.value = String(num);
      if (num === state.mushafSurah) opt.selected = true;
      return opt;
    })
  );
}

function renderTajweedLegend() {
  const box = el("tajweedLegendBox");
  if (!box || !mushafMod) return;
  box.replaceChildren(
    ...mushafMod.TAJWEED_RULES.map((r) => {
      const label = state.lang === "ar" ? r.labelAr : state.lang === "en" ? r.labelEn : r.labelHa;
      const pill = make("span", "legend-pill", `${label} (${r.example})`);
      pill.style.borderColor = r.color;
      pill.style.color = r.color;
      return pill;
    })
  );
}

async function loadAndRenderMushaf() {
  const viewer = el("mushafViewer");
  if (!viewer || !mushafMod) return;
  viewer.replaceChildren(make("p", "muted", t().loadingSurah));
  try {
    state.mushafAyahs = await mushafMod.loadSurahAyahs(state.mushafSurah, state.mushafRiwayah);
    renderMushafAyahs();
  } catch (_) {
    viewer.replaceChildren(make("p", "muted", t().surahError));
  }
}

function renderMushafAyahs() {
  const viewer = el("mushafViewer");
  if (!viewer || !mushafMod) return;
  const d = t();
  const entry = mushafMod.SURAH_INDEX.find((r) => r[0] === state.mushafSurah) || mushafMod.SURAH_INDEX[0];
  const [num, arName, trName, , place, count, page, juz, hizb] = entry;
  const placeText = place === "Madinah" ? d.placeMadinah : d.placeMakkah;
  const riwText = state.mushafRiwayah === "warsh" ? d.riwayahWarsh : d.riwayahHafs;

  const head = make("div", "mushaf-surah-head");
  head.append(
    make("h2", "", state.lang === "ar" ? `${num}. ${arName}` : `${num}. ${trName} — ${arName}`),
    make("small", "muted", `${placeText} • ${count} ${d.ayahsWord} • ${d.pageWord} ${page}/${mushafMod.MUSHAF_META.totalPages} • ${d.juzWord} ${juz} • ${d.hizbWord} ${hizb} • ${riwText}`)
  );

  const nodes = [head];
  state.mushafAyahs.forEach((ayah) => {
    const block = make("div", "ayah-block");
    const arLine = make("div", "ayah-ar");
    arLine.style.fontSize = `${state.mushafFontPx}px`;
    if (state.mushafTajweed) {
      mushafMod.segmentArabicTajweed(ayah.arabic).forEach((seg) => {
        const sp = make("span", "", seg.text);
        const col = mushafMod.getTajweedColor(seg.rule);
        if (col) sp.style.color = col;
        arLine.append(sp);
      });
    } else {
      arLine.textContent = ayah.arabic;
    }
    arLine.append(" ", make("span", "ayah-num", String(ayah.number)));
    block.append(arLine);
    if (state.lang === "ha" && ayah.hausa) block.append(make("p", "ayah-tr", ayah.hausa));
    else if (state.lang === "en" && ayah.english) block.append(make("p", "ayah-tr", ayah.english));
    nodes.push(block);
  });
  viewer.replaceChildren(...nodes);
}

// ---------- CLASSES / STUDY SUBMISSIONS ----------
function renderStudySubmissions() {
  const host = el("studySubmissionsList");
  if (!host) return;
  const d = t();
  if (!state.submissions.length) {
    host.replaceChildren(make("p", "muted", d.emptyStudy));
    return;
  }
  const canGrade = state.profile && (STAFF_ROLES.has(state.profile.role) || canReviewStudy(state.profile));

  host.replaceChildren(
    ...state.submissions.map((sub) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${sub.studentName || sub.studentCode} • ${sub.className}`),
        make("span", "feed-badge", `${trStudyCat(sub.studyCategory)} • ${trStatus(sub.status)} (${Number(sub.gradeScore || 0)}%)`)
      );
      row.append(meta, make("h3", "", sub.surahOrTopic || ""));
      if (sub.studentNotes) row.append(make("p", "", sub.studentNotes));
      if (sub.teacherFeedback) row.append(make("div", "alert-box", `${sub.reviewedBy || trRole("TEACHER")}: ${sub.teacherFeedback}`));

      if (canGrade) {
        const gForm = make("div", "form-row");
        const statusSel = make("select", "field");
        ["VERIFIED", "EXCELLENT", "NEEDS_IMPROVEMENT", "SUBMITTED"].forEach((st) => {
          const opt = make("option", "", trStatus(st));
          opt.value = st;
          if (sub.status === st) opt.selected = true;
          statusSel.append(opt);
        });
        const scoreIn = make("input", "field");
        scoreIn.type = "number";
        scoreIn.min = "0";
        scoreIn.max = "100";
        scoreIn.value = String(sub.gradeScore || 85);
        const fbIn = make("input", "field");
        fbIn.type = "text";
        fbIn.value = sub.teacherFeedback || "";
        fbIn.placeholder = d.feedbackPlaceholder;
        const gBtn = make("button", "btn btn-primary btn-sm", d.gradeBtn);
        gBtn.type = "button";
        gBtn.addEventListener("click", async () => {
          try {
            await gradeStudySubmissionDoc(sub.id, {
              status: statusSel.value,
              gradeScore: scoreIn.value,
              teacherFeedback: fbIn.value,
              reviewedBy: state.profile.fullName
            });
            showToast(d.saved);
          } catch (_) {
            showToast(d.errGeneric);
          }
        });
        gForm.append(statusSel, scoreIn, fbIn, gBtn);
        row.append(gForm);
      }
      return row;
    })
  );
}

function renderTeachersDirectory() {
  const host = el("teacherDirectoryList");
  const card = el("teacherManageCard");
  if (card) card.classList.toggle("hidden", !canAddOrManageTeachers(state.profile));
  if (!host) return;
  const d = t();
  const list = Array.isArray(state.workspaceSnapshot?.teachers) ? state.workspaceSnapshot.teachers : [];
  if (!list.length) {
    host.replaceChildren(make("p", "muted", d.teacherEmpty));
    return;
  }
  host.replaceChildren(
    ...list.map((tr) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", tr.fullName || trRole("TEACHER")),
        make("span", "feed-badge", tr.assignedClassesSummary || trRole("TEACHER"))
      );
      row.append(
        meta,
        make("small", "muted", [tr.email, tr.phone, tr.qualifications].filter(Boolean).join(" • "))
      );
      if (state.profile?.isOwner) {
        const actions = make("div", "feed-actions");
        const delBtn = make("button", "action-chip danger", d.deleteBtn);
        delBtn.type = "button";
        delBtn.addEventListener("click", async () => {
          try {
            await deleteTeacherRecord(state.profile, tr.id);
            showToast(d.teacherDeletedOk);
          } catch (_) {
            showToast(d.errGeneric);
          }
        });
        actions.append(delBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

function renderSyncedLessons() {
  const host = el("syncedLessonsList");
  if (!host) return;
  const d = t();
  const classes = Array.isArray(state.workspaceSnapshot?.classes) ? state.workspaceSnapshot.classes : [];
  if (!classes.length) {
    host.replaceChildren(make("p", "muted", d.emptyLessons));
    return;
  }
  host.replaceChildren(
    ...classes.map((item) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", item.name || item.className || d.syncedLessons),
        make("span", "feed-badge", item.levelName || item.learningLevelName || `${item.capacity || 30}`)
      );
      row.append(meta, make("small", "muted", [item.teacherName, item.description].filter(Boolean).join(" • ")));
      if (state.profile?.isOwner) {
        const actions = make("div", "feed-actions");
        const delBtn = make("button", "action-chip danger", d.deleteBtn);
        delBtn.type = "button";
        delBtn.addEventListener("click", async () => {
          try {
            await deleteLiveStateCollectionRecord(state.profile, "classes", item.id || item.name);
            showToast(d.recordDeletedOk);
          } catch (_) { showToast(d.errGeneric); }
        });
        actions.append(delBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

function renderTimetable() {
  const host = el("timetableList");
  if (!host) return;
  const d = t();
  const slots = Array.isArray(state.workspaceSnapshot?.timetableSlots) ? state.workspaceSnapshot.timetableSlots : [];
  if (!slots.length) {
    host.replaceChildren(make("p", "muted", d.emptyTimetable));
    return;
  }
  host.replaceChildren(
    ...slots.map((s) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${s.subjectName || s.title || d.clsTimetable} • ${s.className || ""}`),
        make("span", "feed-badge", `${s.dayOfWeek || ""} ${s.startTime || ""}-${s.endTime || ""}`.trim())
      );
      row.append(meta, make("small", "muted", s.teacherName || ""));
      return row;
    })
  );
}

function renderQuranLogs() {
  const host = el("quranLogsList");
  if (!host) return;
  const d = t();
  const hifz = Array.isArray(state.workspaceSnapshot?.hifzRecords) ? state.workspaceSnapshot.hifzRecords : [];
  const reading = Array.isArray(state.workspaceSnapshot?.readingLogs) ? state.workspaceSnapshot.readingLogs : [];
  const murajaah = Array.isArray(state.workspaceSnapshot?.murajaahLogs) ? state.workspaceSnapshot.murajaahLogs : [];
  const merged = [
    ...hifz.map((r) => ({ ...r, _kind: "HIFZ" })),
    ...reading.map((r) => ({ ...r, _kind: "QURAN_READING" })),
    ...murajaah.map((r) => ({ ...r, _kind: "MURAJAAH" }))
  ];
  if (!merged.length) {
    host.replaceChildren(make("p", "muted", d.emptyLogs));
    return;
  }
  host.replaceChildren(
    ...merged.slice(0, 60).map((r) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${r.studentName || r.studentCode || ""} (${r.studentCode || ""})`),
        make("span", "feed-badge", trStudyCat(r._kind))
      );
      row.append(
        meta,
        make("small", "muted", [r.surahName || r.surah, r.ayahRange || r.pages, r.quality || r.grade, r.dateLabel].filter(Boolean).join(" • "))
      );
      if (state.profile?.isOwner && r.id) {
        const col = r._kind === "QURAN_READING" ? "readingLogs" : (r._kind === "MURAJAAH" ? "murajaahLogs" : "hifzRecords");
        const actions = make("div", "feed-actions");
        const delBtn = make("button", "action-chip danger", d.deleteBtn);
        delBtn.type = "button";
        delBtn.addEventListener("click", async () => {
          try {
            await deleteLiveStateCollectionRecord(state.profile, col, r.id);
            showToast(d.recordDeletedOk);
          } catch (_) { showToast(d.errGeneric); }
        });
        actions.append(delBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

function renderAttendanceAndExams() {
  const attHost = el("attendanceList");
  const exHost = el("examsList");
  const d = t();
  if (attHost) {
    const att = Array.isArray(state.workspaceSnapshot?.attendance) ? state.workspaceSnapshot.attendance : [];
    if (!att.length) {
      attHost.replaceChildren(make("p", "muted", d.emptyExams));
    } else {
      attHost.replaceChildren(
        ...att.slice(0, 40).map((a) => {
          const row = make("div", "feed-item");
          const meta = make("div", "feed-meta");
          meta.append(
            make("strong", "", `${a.studentName || a.studentCode || ""}`),
            make("span", "feed-badge", a.status || "PRESENT")
          );
          row.append(meta, make("small", "muted", [a.className, a.dateLabel].filter(Boolean).join(" • ")));
          return row;
        })
      );
    }
  }
  if (exHost) {
    const exams = Array.isArray(state.workspaceSnapshot?.exams) ? state.workspaceSnapshot.exams : [];
    if (!exams.length) {
      exHost.replaceChildren(make("p", "muted", d.emptyExams));
    } else {
      exHost.replaceChildren(
        ...exams.map((ex) => {
          const row = make("div", "feed-item");
          const meta = make("div", "feed-meta");
          meta.append(
            make("strong", "", ex.title || ex.examName || d.clsExams),
            make("span", "feed-badge", `${ex.maxScore || 100}`)
          );
          row.append(meta, make("small", "muted", [ex.className, ex.examDate].filter(Boolean).join(" • ")));
          if (state.profile?.isOwner && ex.id) {
            const actions = make("div", "feed-actions");
            const delBtn = make("button", "action-chip danger", d.deleteBtn);
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
              try {
                await deleteLiveStateCollectionRecord(state.profile, "exams", ex.id);
                showToast(d.recordDeletedOk);
              } catch (_) { showToast(d.errGeneric); }
            });
            actions.append(delBtn);
            row.append(actions);
          }
          return row;
        })
      );
    }
  }
}

function renderStudentsDirectory(filterOverride) {
  const host = el("studentsDirList");
  if (!host) return;
  const d = t();
  const q = String(filterOverride !== undefined ? filterOverride : (el("studentSearchInput")?.value || "")).trim().toLowerCase();
  const all = getMergedStudents();
  setText("studentsCountPill", String(all.length));
  const filtered = all.filter((s) =>
    !q || `${s.fullName || ""} ${s.studentCode || ""} ${s.className || ""} ${s.parentName || ""}`.toLowerCase().includes(q)
  );
  if (!filtered.length) {
    host.replaceChildren(make("p", "muted", all.length ? d.noResultsFound : d.emptyStudents));
    return;
  }
  host.replaceChildren(
    ...filtered.map((s) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${s.fullName || s.studentCode} (${s.studentCode || ""})`),
        make("span", "feed-badge status-active", s.learningLevelName || s.status || d.activeState)
      );
      row.append(
        meta,
        make("small", "muted", [s.className, s.branchName, s.parentName, s.parentPhone, Number(s.arrearsBalanceNgn || 0) > 0 ? `₦${Number(s.arrearsBalanceNgn).toLocaleString()}` : ""].filter(Boolean).join(" • "))
      );
      if (isOwnerOrDirectorProfile(state.profile)) {
        const actions = make("div", "feed-actions");
        const promoteBtn = make("button", "action-chip", d.stPromoteBtn);
        promoteBtn.type = "button";
        promoteBtn.addEventListener("click", () => openStudentActionModal(s, "PROMOTE"));
        const transferBtn = make("button", "action-chip", d.stTransferBtn);
        transferBtn.type = "button";
        transferBtn.addEventListener("click", () => openStudentActionModal(s, "TRANSFER"));
        const delBtn = make("button", "action-chip danger", d.stRemoveBtn);
        delBtn.type = "button";
        delBtn.addEventListener("click", async () => {
          if (!window.confirm(d.stConfirmRemove)) return;
          try {
            await deleteStudentCloudRecord(state.profile, s.id || s.studentCode, s._ownerUid || s.userId || state.profile.uid);
            showToast(d.studentDeletedOk);
          } catch (_) { showToast(d.errGeneric); }
        });
        actions.append(promoteBtn, transferBtn, delBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

// ---------- CREATE CERTIFICATE STUDIO & CROSS-CREATOR STUDENT ACTIONS (OWNER & DIRECTOR ONLY) ----------
function readCertFormData() {
  return {
    certificateNumber: state.editingCertId || `DH-CERT-${String(Date.now()).slice(-6)}`,
    studentName: el("certStudentNameInput")?.value.trim() || "",
    studentCode: (el("certStudentCodeInput")?.value.trim() || "").toUpperCase(),
    title: el("certTitleInput")?.value.trim() || "Certificate of Excellence",
    courseName: el("certCourseInput")?.value.trim() || "Tahfiz & Islamic Studies",
    grade: el("certGradeInput")?.value.trim() || "Mumtaz",
    branchName: el("certBranchInput")?.value.trim() || "Main Branch",
    completionDate: el("certDateInput")?.value || new Date().toISOString().slice(0, 10),
    hijriDate: el("certHijriInput")?.value.trim() || "",
    achievement: el("certAchievementInput")?.value.trim() || "For exemplary dedication, character, and mastery in Quranic and Islamic Studies.",
    signedByLeft: el("certSignLeftInput")?.value.trim() || "Director",
    signedByRight: el("certSignRightInput")?.value.trim() || OWNER_USERNAME
  };
}

function updateCertificateLivePreview() {
  if (!el("certLivePreview")) return;
  const c = readCertFormData();
  setText("certPrevNumber", c.certificateNumber);
  setText("certPrevTitle", c.title || "Certificate of Excellence");
  setText("certPrevStudent", c.studentName || "Student Name");
  setText("certPrevCode", c.studentCode || "DH-ST-001");
  setText("certPrevBody", c.achievement);
  setText("certPrevCourse", c.courseName || "—");
  setText("certPrevGrade", c.grade || "—");
  setText("certPrevBranch", c.branchName || "—");
  setText("certPrevDate", c.completionDate || "—");
  setText("certPrevHijri", c.hijriDate || "");
  setText("certPrevSignLeft", c.signedByLeft || "Director");
  setText("certPrevSignRight", c.signedByRight || OWNER_USERNAME);
}

function loadCertificateIntoForm(cert) {
  state.editingCertId = cert.id || "";
  const setVal = (id, v) => { const node = el(id); if (node) node.value = v || ""; };
  setVal("certStudentNameInput", cert.studentName);
  setVal("certStudentCodeInput", cert.studentCode);
  setVal("certTitleInput", cert.title);
  setVal("certCourseInput", cert.courseName);
  setVal("certGradeInput", cert.grade);
  setVal("certBranchInput", cert.branchName);
  setVal("certDateInput", cert.completionDate);
  setVal("certHijriInput", cert.hijriDate);
  setVal("certAchievementInput", cert.achievement);
  setVal("certSignLeftInput", cert.signedByLeft);
  setVal("certSignRightInput", cert.signedByRight);
  setText("certSaveBtn", t().certUpdateBtn);
  el("certCancelEditBtn")?.classList.remove("hidden");
  updateCertificateLivePreview();
  el("certStudioForm")?.scrollIntoView({ behavior: "smooth", block: "start" });
}

function resetCertificateForm() {
  state.editingCertId = "";
  const form = el("certStudioForm");
  form?.reset();
  const cDate = el("certDateInput");
  if (cDate) cDate.value = new Date().toISOString().slice(0, 10);
  setText("certSaveBtn", t().certSaveBtn);
  el("certCancelEditBtn")?.classList.add("hidden");
  updateCertificateLivePreview();
}

function printCertificateFrame() {
  if (!isOwnerOrDirectorProfile(state.profile)) {
    showToast(t().certOnlyNote);
    return;
  }
  const source = el("certLivePreview");
  if (!source) return;
  let mount = el("certPrintMount");
  if (!mount) {
    mount = document.createElement("div");
    mount.id = "certPrintMount";
    mount.className = "hidden";
    document.body.append(mount);
  }
  mount.replaceChildren(source.cloneNode(true));
  document.body.classList.add("dh-printing-cert");
  const cleanup = () => {
    document.body.classList.remove("dh-printing-cert");
    mount.replaceChildren();
    window.removeEventListener("afterprint", cleanup);
  };
  window.addEventListener("afterprint", cleanup);
  setTimeout(() => {
    try { window.print(); } finally { setTimeout(cleanup, 800); }
  }, 60);
}

function renderCertificatesList() {
  const host = el("certificatesList");
  if (!host) return;
  const d = t();
  if (!isOwnerOrDirectorProfile(state.profile)) {
    host.replaceChildren(make("p", "muted", d.certOnlyNote));
    return;
  }
  if (!state.certificates.length) {
    host.replaceChildren(make("p", "muted", d.certEmpty));
    return;
  }
  host.replaceChildren(
    ...state.certificates.map((cert) => {
      const card = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${cert.studentName || "—"} (${cert.studentCode || ""})`),
        make("span", "feed-badge", cert.certificateNumber || cert.id || "DH-CERT")
      );
      card.append(
        meta,
        make("p", "", cert.title || "Certificate of Excellence"),
        make("small", "muted", [cert.courseName, cert.grade, cert.branchName, cert.completionDate].filter(Boolean).join(" • "))
      );
      const acts = make("div", "feed-actions");
      const editBtn = make("button", "action-chip", d.certEditBtn);
      editBtn.type = "button";
      editBtn.addEventListener("click", () => loadCertificateIntoForm(cert));
      const printBtn = make("button", "action-chip", d.certPrintBtn);
      printBtn.type = "button";
      printBtn.addEventListener("click", () => {
        loadCertificateIntoForm(cert);
        printCertificateFrame();
      });
      const delBtn = make("button", "action-chip danger", d.deleteBtn);
      delBtn.type = "button";
      delBtn.addEventListener("click", async () => {
        try {
          await deleteCertificateDoc(state.profile, cert.id, cert.studentCode);
          if (state.editingCertId === cert.id) resetCertificateForm();
          showToast(d.certDeletedOk);
        } catch (_) { showToast(d.errGeneric); }
      });
      acts.append(editBtn, printBtn, delBtn);
      card.append(acts);
      return card;
    })
  );
}

function openStudentActionModal(student, mode) {
  if (!isOwnerOrDirectorProfile(state.profile)) return;
  const d = t();
  state.activeStudentAction = { student, mode };
  setText("stActionTitle", mode === "TRANSFER" ? d.stTransferBtn : d.stPromoteBtn);
  setText("stActionTarget", `${student.fullName || student.studentCode} (${student.studentCode || ""})`);
  const valIn = el("stActionValueInput");
  if (valIn) {
    valIn.placeholder = mode === "TRANSFER" ? d.stTargetBranchPh : d.stTargetLevelPh;
    valIn.value = mode === "TRANSFER" ? (student.branchName || "") : (student.learningLevelName || "");
  }
  const rIn = el("stActionReasonInput");
  if (rIn) rIn.value = "";
  el("studentActionModal")?.classList.remove("hidden");
}

function closeStudentActionModal() {
  state.activeStudentAction = null;
  el("studentActionModal")?.classList.add("hidden");
}

// ---------- IN-APP PHOTO SOURCE CHOOSER & LIVE CAMERA (getUserMedia, NO OS EXIT) ----------
function applyPendingPhotoPreview(dataUrl) {
  state.pendingPhotoDataUrl = dataUrl;
  const pv = el("photoGatePreview");
  const ph = el("photoGatePlaceholder");
  if (pv) { pv.src = dataUrl; pv.classList.remove("hidden"); }
  if (ph) ph.classList.add("hidden");
  el("photoGateErr")?.classList.add("hidden");
}

function openPhotoSourceChooser(onPicked) {
  state.camCallback = onPicked;
  el("photoSourceModal")?.classList.remove("hidden");
}

function closePhotoSourceChooser() {
  el("photoSourceModal")?.classList.add("hidden");
}

function stopInAppCameraStream() {
  if (state.camStream) {
    state.camStream.getTracks().forEach((tr) => { try { tr.stop(); } catch (_) {} });
    state.camStream = null;
  }
  const vid = el("inAppCamVideo");
  if (vid) vid.srcObject = null;
}

async function startInAppCameraStream() {
  stopInAppCameraStream();
  const errBox = el("inAppCamErr");
  const vid = el("inAppCamVideo");
  const pv = el("inAppCamPreview");
  errBox?.classList.add("hidden");
  pv?.classList.add("hidden");
  vid?.classList.remove("hidden");
  vid?.classList.toggle("cam-mirror", state.camFacing === "user");
  el("camCaptureBtn")?.classList.remove("hidden");
  el("camRetakeBtn")?.classList.add("hidden");
  el("camUsePhotoBtn")?.classList.add("hidden");
  state.camCapturedDataUrl = "";

  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    if (errBox) { errBox.textContent = t().camErrUnsupported; errBox.classList.remove("hidden"); }
    return;
  }
  try {
    const stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: { ideal: state.camFacing }, width: { ideal: 1280 }, height: { ideal: 960 } },
      audio: false
    });
    state.camStream = stream;
    if (vid) {
      vid.srcObject = stream;
      await vid.play().catch(() => {});
    }
  } catch (_) {
    if (errBox) { errBox.textContent = t().camErrDenied; errBox.classList.remove("hidden"); }
  }
}

function openInAppCamera(onCaptured) {
  state.camCallback = onCaptured;
  state.mediaPickerActive = true;
  el("inAppCameraModal")?.classList.remove("hidden");
  startInAppCameraStream();
}

function closeInAppCamera() {
  stopInAppCameraStream();
  state.mediaPickerActive = false;
  state.camCapturedDataUrl = "";
  el("inAppCameraModal")?.classList.add("hidden");
}

function renderAnnouncementsAndEvents() {
  const annHost = el("announcementsList");
  const evHost = el("calendarEventsList");
  const d = t();
  if (annHost) {
    const list = Array.isArray(state.workspaceSnapshot?.announcements) ? state.workspaceSnapshot.announcements : [];
    if (!list.length) {
      annHost.replaceChildren(make("p", "muted", d.emptyAnnouncements));
    } else {
      annHost.replaceChildren(
        ...list.map((a) => {
          const row = make("div", "feed-item");
          const meta = make("div", "feed-meta");
          meta.append(
            make("strong", "", a.title || d.shAnnouncements),
            make("span", "feed-badge", a.category || d.activeState)
          );
          row.append(meta, make("p", "", a.body || a.message || ""));
          if (state.profile?.isOwner && a.id) {
            const actions = make("div", "feed-actions");
            const delBtn = make("button", "action-chip danger", d.deleteBtn);
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
              try {
                await deleteLiveStateCollectionRecord(state.profile, "announcements", a.id);
                showToast(d.recordDeletedOk);
              } catch (_) { showToast(d.errGeneric); }
            });
            actions.append(delBtn);
            row.append(actions);
          }
          return row;
        })
      );
    }
  }
  if (evHost) {
    const events = Array.isArray(state.workspaceSnapshot?.calendarEvents) ? state.workspaceSnapshot.calendarEvents : [];
    if (!events.length) {
      evHost.replaceChildren(make("p", "muted", d.emptyAnnouncements));
    } else {
      evHost.replaceChildren(
        ...events.map((ev) => {
          const row = make("div", "feed-item");
          const meta = make("div", "feed-meta");
          meta.append(make("strong", "", ev.title || ""), make("span", "feed-badge", ev.dateLabel || ev.eventDate || ""));
          row.append(meta, make("small", "muted", ev.description || ev.location || ""));
          return row;
        })
      );
    }
  }
}

function renderLibraryDocs() {
  const host = el("libraryDocsList");
  if (!host) return;
  const d = t();
  const docs = Array.isArray(state.workspaceSnapshot?.schoolDocuments) ? state.workspaceSnapshot.schoolDocuments : [];
  if (!docs.length) {
    host.replaceChildren(make("p", "muted", d.emptyDocs));
    return;
  }
  host.replaceChildren(
    ...docs.map((docItem) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", docItem.title || d.shDocs),
        make("span", "feed-badge", docItem.category || d.shDocs)
      );
      row.append(meta, make("p", "", docItem.content || docItem.body || docItem.summary || ""));
      if (state.profile?.isOwner && docItem.id) {
        const actions = make("div", "feed-actions");
        const delBtn = make("button", "action-chip danger", d.deleteBtn);
        delBtn.type = "button";
        delBtn.addEventListener("click", async () => {
          try {
            await deleteLiveStateCollectionRecord(state.profile, "schoolDocuments", docItem.id);
            showToast(d.recordDeletedOk);
          } catch (_) { showToast(d.errGeneric); }
        });
        actions.append(delBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

function renderInboxMessages() {
  const host = el("inboxMessagesList");
  if (!host) return;
  const d = t();
  const msgs = Array.isArray(state.workspaceSnapshot?.messages) ? state.workspaceSnapshot.messages : [];
  if (!msgs.length) {
    host.replaceChildren(make("p", "muted", d.emptyInbox));
    return;
  }
  host.replaceChildren(
    ...msgs.slice(0, 50).map((m) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", m.subject || m.senderName || d.shInbox),
        make("span", "feed-badge", m.timestampLabel || trRole(m.senderRole || "MEMBER"))
      );
      row.append(
        meta,
        make("small", "muted", `${m.senderName || ""} → ${m.recipientName || ""}`),
        make("p", "", m.body || "")
      );
      return row;
    })
  );
}

function renderSchoolConfigAndBranches() {
  const sumHost = el("schoolConfigSummary");
  const brHost = el("branchesList");
  const d = t();
  const cfg = state.workspaceSnapshot?.schoolConfig && typeof state.workspaceSnapshot.schoolConfig === "object"
    ? state.workspaceSnapshot.schoolConfig
    : {};
  if (sumHost) {
    const pairs = [
      [d.lblSchoolName, cfg.schoolName || "DARUL HIKAM01"],
      [d.lblMotto, cfg.motto || "Knowledge Is Light"],
      [d.lblPhone, cfg.phone || d.noneLabel],
      [d.lblAcademicYear, cfg.academicYear || d.noneLabel],
      [d.lblAddress, cfg.address || d.noneLabel],
      [d.lblBankName, cfg.bankName || d.noneLabel],
      [d.lblBankAcct, cfg.bankAccountNumber || d.noneLabel]
    ];
    sumHost.replaceChildren(
      ...pairs.map(([k, v]) => {
        const card = make("div", "profile-item");
        card.append(make("small", "", k), make("strong", "", v));
        return card;
      })
    );
  }
  if (state.profile?.isOwner) {
    const fill = (id, val) => { const node = el(id); if (node && !node.value && val) node.value = String(val); };
    fill("cfgNameInput", cfg.schoolName);
    fill("cfgMottoInput", cfg.motto);
    fill("cfgPhoneInput", cfg.phone);
    fill("cfgYearInput", cfg.academicYear);
    fill("cfgAddressInput", cfg.address);
    fill("cfgBankInput", cfg.bankName);
    fill("cfgAcctInput", cfg.bankAccountNumber);
  }
  if (brHost) {
    const branches = Array.isArray(state.workspaceSnapshot?.branches) ? state.workspaceSnapshot.branches : [];
    if (!branches.length) {
      brHost.replaceChildren(make("p", "muted", d.emptyBranches));
    } else {
      brHost.replaceChildren(
        ...branches.map((br) => {
          const row = make("div", "feed-item");
          const meta = make("div", "feed-meta");
          meta.append(make("strong", "", br.name || br.branchName || ""), make("span", "feed-badge", br.code || ""));
          row.append(meta, make("small", "muted", [br.address, br.phone].filter(Boolean).join(" • ")));
          return row;
        })
      );
    }
  }
}

function renderOwnerPermsCheckboxes() {
  const host = el("ownerPermsCheckboxes");
  if (!host) return;
  const roleVal = el("ownerUserRoleSelect")?.value || "DIRECTOR";
  const defaults = new Set(ROLE_DEFAULT_PERMISSIONS[roleVal] || []);
  const isBlockedStudentRole = WEB_BLOCKED_STUDENT_CREATE_ROLES.has(roleVal);
  host.replaceChildren(
    ...DELEGATED_PERMISSION_KEYS.map((perm) => {
      const lbl = make("label", "perm-chip");
      const chk = make("input", "");
      chk.type = "checkbox";
      chk.value = perm;
      const disabled = isBlockedStudentRole && perm === "MANAGE_STUDENTS";
      chk.disabled = disabled;
      chk.checked = !disabled && defaults.has(perm);
      lbl.append(chk, make("span", "", perm.replace(/_/g, " ")));
      return lbl;
    })
  );
}

// ---------- QUIZ ----------
function renderQuiz() {
  const host = el("quizArea");
  if (!host || !quizMod) return;
  const d = t();
  const remoteList = state.remoteConfig.quizItems?.[state.lang];
  const list = Array.isArray(remoteList) && remoteList.length
    ? remoteList
    : (quizMod.QUIZ_QUESTIONS[state.lang] || quizMod.QUIZ_QUESTIONS.ha);
  setText("quizBestPill", `${d.quizBest}: ${state.quizBest}`);

  if (!state.quizActive) {
    const startBtn = make("button", "btn btn-gold", d.quizStart);
    startBtn.type = "button";
    startBtn.addEventListener("click", () => {
      state.quizActive = true;
      state.quizIndex = 0;
      state.quizScore = 0;
      state.quizAnswered = false;
      renderQuiz();
    });
    host.replaceChildren(make("p", "muted", `${d.quizHeading} (${list.length})`), startBtn);
    return;
  }

  if (state.quizIndex >= list.length) {
    if (state.quizScore > state.quizBest) {
      state.quizBest = state.quizScore;
      writeStr(STORAGE_KEYS.quizBest, String(state.quizBest));
      setText("quizBestPill", `${d.quizBest}: ${state.quizBest}`);
    }
    const retryBtn = make("button", "btn btn-primary", d.quizRestart);
    retryBtn.type = "button";
    retryBtn.addEventListener("click", () => {
      state.quizIndex = 0;
      state.quizScore = 0;
      state.quizAnswered = false;
      renderQuiz();
    });
    host.replaceChildren(make("div", "alert-box", `${d.quizDoneTitle} ${d.quizScore}: ${state.quizScore}/${list.length}`), retryBtn);
    return;
  }

  const q = list[state.quizIndex];
  const pct = Math.round(((state.quizIndex + 1) / list.length) * 100);
  const track = make("div", "quiz-progress-track");
  const fill = make("div", "quiz-progress-fill");
  fill.style.width = `${pct}%`;
  track.append(fill);
  const progress = make("small", "muted", `${state.quizIndex + 1} / ${list.length} • ${d.quizScore}: ${state.quizScore}`);
  const optionsBox = make("div", "stack-form");
  const feedback = make("div", "alert-box hidden");

  q.options.forEach((optText, idx) => {
    const optBtn = make("button", "quiz-option", optText);
    optBtn.type = "button";
    optBtn.addEventListener("click", () => {
      if (state.quizAnswered) return;
      state.quizAnswered = true;
      if (idx === q.answer) {
        state.quizScore += 1;
        optBtn.classList.add("correct");
      } else {
        optBtn.classList.add("wrong");
        const correctBtn = optionsBox.children[q.answer];
        if (correctBtn) correctBtn.classList.add("correct");
      }
      feedback.textContent = q.explain;
      feedback.classList.remove("hidden");
      const nextBtn = make("button", "btn btn-gold", d.quizNext);
      nextBtn.type = "button";
      nextBtn.addEventListener("click", () => {
        state.quizIndex += 1;
        state.quizAnswered = false;
        renderQuiz();
      });
      host.append(nextBtn);
    });
    optionsBox.append(optBtn);
  });

  host.replaceChildren(track, progress, make("h3", "", q.q), optionsBox, feedback);
}

// ---------- FEES & LOCALIZED RECEIPTS ----------
function printReceiptWindow(pay) {
  const d = t();
  const win = window.open("", "_blank", "width=520,height=640");
  if (!win) { window.print(); return; }
  const docu = win.document;
  docu.documentElement.lang = state.lang;
  docu.documentElement.dir = d.dir;
  docu.body.style.fontFamily = "Arial, sans-serif";
  docu.body.style.padding = "24px";
  const box = docu.createElement("div");
  box.style.border = "2px solid #123D2B";
  box.style.padding = "20px";
  box.style.borderRadius = "12px";
  const addLine = (tag, text) => { const n = docu.createElement(tag); n.textContent = text; box.append(n); };
  addLine("h1", "DH 01");
  addLine("p", OWNER_USERNAME);
  addLine("hr", "");
  addLine("h2", `${d.receiptLabel}: ${pay.receiptNumber || pay.id}`);
  addLine("p", `${d.studentLabel}: ${pay.studentName} (${pay.studentCode})`);
  addLine("p", `${d.typeLabel}: ${trFeeType(pay.feeType)} • ${pay.feePeriodKey}`);
  addLine("p", `${d.amountLabel}: ₦${Number(pay.amountNgn || 0).toLocaleString()}`);
  addLine("p", `${d.dateLabel}: ${pay.paymentDateLabel || ""}`);
  addLine("p", `${d.officerLabel}: ${pay.receivingOfficer || OWNER_USERNAME}`);
  docu.body.append(box);
  win.focus();
  win.print();
}

function renderFees(filterOverride) {
  const host = el("feesList");
  if (!host) return;
  const d = t();
  const total = state.payments.reduce((acc, p) => acc + Number(p.amountNgn || 0), 0);
  setText("feesTotalPill", `₦${total.toLocaleString()}`);
  const q = String(filterOverride !== undefined ? filterOverride : (el("feeSearchInput")?.value || "")).trim().toLowerCase();
  const visible = state.payments.filter((pay) =>
    !q || `${pay.studentName || ""} ${pay.studentCode || ""} ${pay.receiptNumber || ""} ${trFeeType(pay.feeType)} ${pay.feePeriodKey || ""}`.toLowerCase().includes(q)
  );
  if (!visible.length) {
    host.replaceChildren(make("p", "muted", state.payments.length ? d.noResultsFound : d.emptyFees));
    return;
  }
  host.replaceChildren(
    ...visible.map((pay) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${pay.studentName} (${pay.studentCode})`),
        make("span", "feed-badge", `₦${Number(pay.amountNgn || 0).toLocaleString()}`)
      );
      row.append(
        meta,
        make("small", "muted", `${trFeeType(pay.feeType)} • ${pay.feePeriodKey} • ${pay.receiptNumber || pay.id} • ${pay.paymentDateLabel || ""}`)
      );
      const actions = make("div", "feed-actions");
      const shareBtn = make("button", "action-chip", d.shareReceipt);
      shareBtn.type = "button";
      shareBtn.addEventListener("click", () => {
        const msg = `DH 01 ${d.receiptLabel}\n#${pay.receiptNumber || pay.id}\n${pay.studentName} (${pay.studentCode})\n${trFeeType(pay.feeType)}: ₦${Number(pay.amountNgn || 0).toLocaleString()}\n${pay.paymentDateLabel || ""}`;
        window.open(`https://wa.me/?text=${encodeURIComponent(msg)}`, "_blank", "noopener");
      });
      const printBtn = make("button", "action-chip", d.printReceipt);
      printBtn.type = "button";
      printBtn.addEventListener("click", () => printReceiptWindow(pay));
      actions.append(shareBtn, printBtn);
      row.append(actions);
      return row;
    })
  );
}

// ---------- SETTINGS & SAVED ----------
function renderProfileDetails() {
  const host = el("profileDetails");
  const p = state.profile;
  if (!host || !p) return;
  const d = t();
  const slotText = p.deviceSlot === 2 ? d.deviceSlot2 : d.deviceSlot1;
  const verifyText = p.emailVerifiedOnce ? d.emailVerifiedOnceBadge : d.emailVerifyPending;
  const permsText = p.isOwner
    ? trRole("SUPER_ADMIN")
    : (Array.isArray(p.delegatedPermissions) && p.delegatedPermissions.length
        ? p.delegatedPermissions.join(", ")
        : d.noneLabel);
  const items = [
    [d.profileNameLbl, p.fullName],
    [d.profileIdLbl, p.schoolIdNo],
    [d.profileEmailLbl, p.email],
    [d.profileRoleLbl, trRole(p.role)],
    [d.verifyStatusLbl, verifyText],
    [d.screenshotPolicyLbl, p.isOwner ? d.screenshotAllowedOwner : d.screenshotBlockedAll],
    [d.delegatedPermsLbl, permsText],
    [d.profileDeviceLbl, `${slotText} • ${DEVICE_ID}`]
  ];
  host.replaceChildren(
    ...items.map(([k, v]) => {
      const card = make("div", "profile-item");
      card.append(make("small", "", k), make("strong", "", v));
      return card;
    })
  );
}

function renderSavedItems() {
  const host = el("savedItemsList");
  if (!host) return;
  const saved = state.posts.filter((p) => state.savedPostIds.has(p.id));
  if (!saved.length) {
    host.replaceChildren(make("p", "muted", t().emptySaved));
    return;
  }
  host.replaceChildren(
    ...saved.map((p) => {
      const row = make("div", "feed-item");
      row.append(make("strong", "", p.title || ""), make("p", "muted", p.caption || ""));
      return row;
    })
  );
}

// ---------- OWNER COMMAND ----------
function renderOwnerDirectory(filterOverride) {
  const host = el("ownerDirectoryList");
  if (!host) return;
  const d = t();
  const q = String(filterOverride !== undefined ? filterOverride : (el("ownerDirSearchInput")?.value || "")).trim().toLowerCase();
  const filtered = state.directoryUsers.filter((u) =>
    !q || `${u.fullName || ""} ${u.email || ""} ${u.schoolIdNo || ""} ${trRole(u.role || "MEMBER")}`.toLowerCase().includes(q)
  );
  setText("ownerDirCountPill", `${filtered.length}/${state.directoryUsers.length}`);
  if (!filtered.length) {
    host.replaceChildren(make("p", "muted", state.directoryUsers.length ? d.noResultsFound : d.emptyPosts));
    return;
  }
  host.replaceChildren(
    ...filtered.map((u) => {
      const isRevoked = Boolean(
        checkIdentityRevoked(state.revokedRegistry, {
          email: u.email,
          schoolIdNo: u.schoolIdNo,
          uid: u.id
        })
      );
      // Fix Screenshot 3 inconsistency: unified status check across badge AND action button
      const isBlocked = isRevoked || u.activeStatus === false;
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${u.fullName || u.email} (${u.schoolIdNo || d.noneLabel})`),
        make(
          "span",
          `feed-badge ${isBlocked ? "status-blocked" : "status-active"}`,
          `${trRole(u.role || "MEMBER")} • ${isBlocked ? d.blockedState : d.activeState}`
        )
      );
      row.append(meta, make("small", "muted", u.email || u.id));
      const actions = make("div", "feed-actions");
      const toggleBtn = make("button", `action-chip${isBlocked ? " active" : " danger"}`, isBlocked ? d.unblockBtn : d.blockBtn);
      toggleBtn.type = "button";
      toggleBtn.addEventListener("click", async () => {
        try {
          const next = mutateRevokedRegistry(state.revokedRegistry, {
            action: isBlocked ? "unrevoke" : "revoke",
            email: u.email || "",
            schoolId: u.schoolIdNo || "",
            userId: u.id
          });
          await publishRevokedRegistryDoc(next);
          await setDirectoryUserActiveStatus(u.id, isBlocked);
          u.activeStatus = isBlocked;
          state.revokedRegistry = next;
          renderOwnerOverviewStats();
          renderOwnerDirectory();
          renderOwnerRevokedList();
          showToast(isBlocked ? d.unblockedOk : d.blockedOk);
        } catch (_) {
          showToast(d.errGeneric);
        }
      });
      actions.append(toggleBtn);
      row.append(actions);
      return row;
    })
  );
}

function renderOwnerRevokedList() {
  const host = el("ownerRevokedList");
  if (!host) return;
  const d = t();
  const reg = state.revokedRegistry;
  const allRows = [];
  reg.revokedEmails.forEach((v) => allRows.push(["email", v]));
  reg.revokedSchoolIds.forEach((v) => allRows.push(["schoolId", v]));
  reg.revokedDeviceIds.forEach((v) => allRows.push(["deviceId", v]));
  reg.revokedUserIds.forEach((v) => allRows.push(["userId", v]));

  const q = String(el("ownerRevSearchInput")?.value || "").trim().toLowerCase();
  const filtered = allRows.filter(([kind, val]) => {
    if (state.revFilter !== "all" && kind !== state.revFilter) return false;
    if (q && !`${trRevokeKind(kind)} ${val}`.toLowerCase().includes(q)) return false;
    return true;
  });
  setText("ownerRevCountPill", String(filtered.length));

  const showMoreBtn = el("ownerRevShowMoreBtn");
  if (showMoreBtn) {
    const hasMore = filtered.length > state.revLimit;
    showMoreBtn.classList.toggle("hidden", !hasMore);
    if (hasMore) showMoreBtn.textContent = `${d.showMoreBtn} (${filtered.length - state.revLimit})`;
  }

  if (!filtered.length) {
    host.replaceChildren(make("p", "muted", allRows.length ? d.noResultsFound : d.noneLabel));
    return;
  }
  const visible = filtered.slice(0, state.revLimit);
  host.replaceChildren(
    ...visible.map(([kind, val]) => {
      const item = make("div", "recipient-row");
      const labelWrap = make("div", "rev-entry-label");
      labelWrap.append(make("span", "feed-badge status-blocked", trRevokeKind(kind)), make("strong", "", val));
      const unBtn = make("button", "btn btn-primary btn-sm", d.unblockBtn);
      unBtn.type = "button";
      unBtn.addEventListener("click", async () => {
        try {
          const next = mutateRevokedRegistry(state.revokedRegistry, { action: "unrevoke", [kind]: val });
          await publishRevokedRegistryDoc(next);
          if (kind === "userId") await setDirectoryUserActiveStatus(val, true);
          state.revokedRegistry = next;
          renderOwnerOverviewStats();
          renderOwnerRevokedList();
          renderOwnerDirectory();
          showToast(d.unblockedOk);
        } catch (_) {
          showToast(d.errGeneric);
        }
      });
      item.append(labelWrap, unBtn);
      return item;
    })
  );
}

function renderOwnerDeviceRequests() {
  const host = el("ownerDeviceReqList");
  if (!host) return;
  const d = t();
  if (!state.deviceRequests.length) {
    host.replaceChildren(make("p", "muted", d.noneLabel));
    return;
  }
  host.replaceChildren(
    ...state.deviceRequests.map((req) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${req.userFullName || req.userEmail} (${req.userSchoolId})`),
        make("span", "feed-badge", trStatus(req.status || "PENDING"))
      );
      row.append(meta, make("small", "muted", `${req.userEmail} • ${req.newDeviceId} • ${req.reason || ""}`));
      if (req.status === "PENDING") {
        const actions = make("div", "feed-actions");
        const appBtn = make("button", "action-chip active", d.approveOtpBtn);
        appBtn.type = "button";
        appBtn.addEventListener("click", async () => {
          try {
            await updateDeviceChangeRequestStatusDoc(req.id, { status: "APPROVED", resolvedBy: state.profile.fullName });
            showToast(d.otpVerifiedMsg);
          } catch (_) {
            showToast(d.errGeneric);
          }
        });
        const rejBtn = make("button", "action-chip danger", d.rejectBtn);
        rejBtn.type = "button";
        rejBtn.addEventListener("click", async () => {
          try {
            await updateDeviceChangeRequestStatusDoc(req.id, { status: "REJECTED", resolvedBy: state.profile.fullName });
          } catch (_) {
            showToast(d.errGeneric);
          }
        });
        actions.append(appBtn, rejBtn);
        row.append(actions);
      }
      return row;
    })
  );
}

// ---------- BROWSER & ASSISTANT ----------
function safeHttpUrl(raw) {
  let clean = String(raw || "").trim();
  if (!clean) return "https://quran.com";
  if (!/^https?:\/\//i.test(clean)) clean = "https://" + clean;
  try {
    const parsed = new URL(clean);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return "https://quran.com";
    return parsed.href;
  } catch (_) {
    return "https://quran.com";
  }
}

function navigateBrowser(url) {
  const safe = safeHttpUrl(url);
  const input = el("browserUrlInput");
  const frame = el("browserIframe");
  const ext = el("openExternalChromeLink");
  if (input) input.value = safe;
  if (frame) frame.src = safe;
  if (ext) ext.href = safe;
}

function renderAssistantMessages() {
  const host = el("assistantMessages");
  if (!host) return;
  if (!state.assistantMessages.length) {
    state.assistantMessages.push({ from: "bot", text: t().assistantWelcome });
  }
  host.replaceChildren(
    ...state.assistantMessages.map((m) => {
      const bubble = make("div", `chat-bubble ${m.from}`);
      bubble.append(make("span", "", m.text));
      if (m.from === "bot") {
        const spk = make("button", "action-chip", `🔊 ${t().speakBtn}`);
        spk.type = "button";
        spk.addEventListener("click", () => speakText(m.text, state.lang, state.prefs));
        bubble.append(spk);
      }
      return bubble;
    })
  );
  host.scrollTop = host.scrollHeight;
}

// ---------- PRE-LOGIN / GLOBAL EVENT BINDINGS ----------
function bindPreLoginEvents() {
  el("headerLogoBtn")?.addEventListener("click", () => {
    if (state.workspaceMounted && state.profile) switchTab("home");
    else window.scrollTo({ top: 0, behavior: "smooth" });
  });
  el("langSelect")?.addEventListener("change", (e) => {
    state.lang = e.target.value;
    writeStr(STORAGE_KEYS.lang, state.lang);
    applyLanguage();
  });
  el("themeToggle")?.addEventListener("click", () => {
    state.prefs.darkMode = !state.prefs.darkMode;
    writeJson(STORAGE_KEYS.prefs, state.prefs);
    applyThemeAndScale();
  });

  // Capture install prompt quietly; only display banner AFTER login inside mounted workspace
  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    maybeShowInstallBanner();
  });

  el("toggleLoginPwBtn")?.addEventListener("click", () => {
    const pw = el("loginPassword");
    if (pw) pw.type = pw.type === "password" ? "text" : "password";
  });
  const refreshPreLoginVerifiedPill = () => {
    const pill = el("emailVerifiedOncePill");
    if (!pill) return;
    const eVal = el("loginEmail")?.value || "";
    const idVal = el("loginSchoolId")?.value || "";
    const ok = Boolean(eVal.includes("@") && idVal.trim().length >= 3 && hasMatchingOneTimeVerification(idVal, eVal));
    pill.textContent = ok ? `✓ ${t().emailVerifiedOnceBadge}` : "";
    pill.classList.toggle("hidden", !ok);
  };
  el("loginEmail")?.addEventListener("input", refreshPreLoginVerifiedPill);
  el("loginSchoolId")?.addEventListener("input", refreshPreLoginVerifiedPill);
  el("loginForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    handleLoginSubmit("password");
  });
  el("googleVerifyLoginBtn")?.addEventListener("click", () => handleLoginSubmit("google"));

  // Photo Gate — In-App Camera + Gallery Chooser (NEVER launches external OS camera directly!)
  el("photoPickBtn")?.addEventListener("click", () => {
    state.mediaPickerActive = true;
    const inp = el("photoGateInput");
    if (inp) { inp.value = ""; inp.click(); }
    setTimeout(() => { state.mediaPickerActive = false; }, 1200);
  });
  el("photoCamBtn")?.addEventListener("click", () => openInAppCamera(applyPendingPhotoPreview));

  // Shared Photo Source Chooser & Live Camera Modal bindings
  el("closePhotoChooserBtn")?.addEventListener("click", closePhotoSourceChooser);
  el("chooserPickPhotosBtn")?.addEventListener("click", () => {
    closePhotoSourceChooser();
    state.mediaPickerActive = true;
    const inp = el("photoGateInput");
    if (inp) { inp.value = ""; inp.click(); }
    setTimeout(() => { state.mediaPickerActive = false; }, 1200);
  });
  el("chooserOpenCameraBtn")?.addEventListener("click", () => {
    closePhotoSourceChooser();
    openInAppCamera(state.camCallback || applyPendingPhotoPreview);
  });
  el("camCloseBtn")?.addEventListener("click", closeInAppCamera);
  el("camFlipBtn")?.addEventListener("click", () => {
    state.camFacing = state.camFacing === "user" ? "environment" : "user";
    startInAppCameraStream();
  });
  el("camCaptureBtn")?.addEventListener("click", () => {
    const vid = el("inAppCamVideo");
    const canvas = el("inAppCamCanvas");
    const pv = el("inAppCamPreview");
    if (!vid || !canvas || !vid.videoWidth) return;
    const maxDim = 900;
    const ratio = Math.min(1, maxDim / Math.max(vid.videoWidth, vid.videoHeight));
    canvas.width = Math.round(vid.videoWidth * ratio);
    canvas.height = Math.round(vid.videoHeight * ratio);
    const ctx = canvas.getContext("2d");
    if (state.camFacing === "user") {
      ctx.translate(canvas.width, 0);
      ctx.scale(-1, 1);
    }
    ctx.drawImage(vid, 0, 0, canvas.width, canvas.height);
    const dataUrl = canvas.toDataURL("image/jpeg", 0.82);
    state.camCapturedDataUrl = dataUrl;
    if (pv) { pv.src = dataUrl; pv.classList.remove("hidden"); }
    vid.classList.add("hidden");
    el("camCaptureBtn")?.classList.add("hidden");
    el("camRetakeBtn")?.classList.remove("hidden");
    el("camUsePhotoBtn")?.classList.remove("hidden");
  });
  el("camRetakeBtn")?.addEventListener("click", () => {
    state.camCapturedDataUrl = "";
    el("inAppCamPreview")?.classList.add("hidden");
    el("inAppCamVideo")?.classList.remove("hidden");
    el("camCaptureBtn")?.classList.remove("hidden");
    el("camRetakeBtn")?.classList.add("hidden");
    el("camUsePhotoBtn")?.classList.add("hidden");
  });
  el("camUsePhotoBtn")?.addEventListener("click", () => {
    if (!state.camCapturedDataUrl) return;
    const cb = state.camCallback || applyPendingPhotoPreview;
    const dataUrl = state.camCapturedDataUrl;
    closeInAppCamera();
    cb(dataUrl);
  });

  el("photoGateInput")?.addEventListener("change", async (e) => {
    state.mediaPickerActive = false;
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageToDataUrl(file);
      if (state.camCallback && state.camCallback !== applyPendingPhotoPreview) {
        const cb = state.camCallback;
        state.camCallback = null;
        cb(dataUrl);
      } else {
        applyPendingPhotoPreview(dataUrl);
      }
    } catch (_) {
      showToast(t().photoRequiredErr);
    }
  });
  el("photoSaveBtn")?.addEventListener("click", () => {
    const target = state.pendingProfile || state.profile;
    if (!state.pendingPhotoDataUrl) {
      const err = el("photoGateErr");
      if (err) { err.textContent = t().photoRequiredErr; err.classList.remove("hidden"); }
      return;
    }
    if (target) {
      saveAvatar(target.schoolIdNo, state.pendingPhotoDataUrl);
      if (state.pendingProfile) mountAndEnterWorkspace(state.pendingProfile, state.revokedRegistry).catch(() => showToast(t().errGeneric));
      else { updateAvatarViews(); showGateScreen("workspace"); }
    }
  });

  // Device 2 / OTP Gate
  el("sendOtpReqBtn")?.addEventListener("click", async () => {
    const info = state.pendingDeviceInfo;
    if (!info) return;
    const statusBox = el("deviceOtpStatus");
    try {
      await deviceIdReady;
      const { reqId } = await createDeviceChangeRequestDoc({
        ...info,
        newDeviceId: DEVICE_ID,
        reason: el("deviceReasonInput")?.value || t().deviceReasonPlaceholder
      });
      state.pendingOtpRequest = { reqId, createdAt: Date.now() };
      if (statusBox) {
        statusBox.textContent = `${t().otpSentMsg} (${reqId}) — ${t().otpWaitingMsg}`;
        statusBox.classList.remove("hidden", "error");
      }
      clearOtpWatcher();
      state.unsubOtpWatch = watchDeviceChangeRequest(reqId, (docData) => {
        if (!state.pendingDeviceInfo) return;
        if (docData.status === "APPROVED" || docData.status === "VERIFIED") {
          const rev = checkIdentityRevoked(state.revokedRegistry, {
            email: info.email,
            schoolIdNo: info.schoolIdNo,
            uid: info.uid,
            deviceId: DEVICE_ID
          });
          if (rev) { showSuspendedAndKick(rev); return; }
          clearOtpWatcher();
          showToast(t().otpVerifiedMsg);
          proceedAfterAuth(profileFromApprovedDevice(info), state.revokedRegistry);
        } else if (docData.status === "REJECTED") {
          clearOtpWatcher();
          if (statusBox) {
            statusBox.textContent = t().otpRejectedMsg;
            statusBox.classList.remove("hidden");
            statusBox.classList.add("error");
          }
        }
      });
    } catch (_) {
      if (statusBox) {
        statusBox.textContent = t().errGeneric;
        statusBox.classList.remove("hidden");
        statusBox.classList.add("error");
      }
    }
  });
  el("verifyOtpBtn")?.addEventListener("click", async () => {
    const info = state.pendingDeviceInfo;
    const reqState = state.pendingOtpRequest;
    const statusBox = el("deviceOtpStatus");
    if (!info || !reqState) {
      if (statusBox) {
        statusBox.textContent = t().otpInvalidMsg;
        statusBox.classList.remove("hidden");
        statusBox.classList.add("error");
      }
      return;
    }
    try {
      const remote = await fetchDeviceChangeRequestDoc(reqState.reqId);
      const code = String(el("otpCodeInput")?.value || "").trim();
      const otpValid = remote && remote.otpSalt && remote.otpHash && Number(remote.otpExpiresAt || 0) > Date.now()
        ? await verifySaltedOtp(code, remote.otpSalt, remote.otpHash)
        : false;
      const ownerApproved = remote && (remote.status === "APPROVED" || remote.status === "VERIFIED");
      if (!otpValid && !ownerApproved) {
        if (statusBox) {
          statusBox.textContent = t().otpInvalidMsg;
          statusBox.classList.remove("hidden");
          statusBox.classList.add("error");
        }
        return;
      }
      const rev = checkIdentityRevoked(state.revokedRegistry, {
        email: info.email,
        schoolIdNo: info.schoolIdNo,
        uid: info.uid,
        deviceId: DEVICE_ID
      });
      if (rev) { showSuspendedAndKick(rev); return; }
      clearOtpWatcher();
      showToast(t().otpVerifiedMsg);
      proceedAfterAuth(profileFromApprovedDevice(info), state.revokedRegistry);
    } catch (_) {
      if (statusBox) {
        statusBox.textContent = t().otpInvalidMsg;
        statusBox.classList.remove("hidden");
        statusBox.classList.add("error");
      }
    }
  });
  el("cancelOtpBtn")?.addEventListener("click", async () => {
    unmountWorkspace();
    await signOutSession();
    showGateScreen("auth");
  });

  const doLogout = async () => {
    unmountWorkspace();
    await signOutSession();
    showGateScreen("auth");
  };
  el("headerLogoutBtn")?.addEventListener("click", doLogout);
  el("suspendedDismissBtn")?.addEventListener("click", () => {
    el("suspendedOverlay")?.classList.add("hidden");
    showGateScreen("auth");
  });
}

// ---------- POST-LOGIN WORKSPACE EVENT BINDINGS ----------
function bindWorkspaceEvents() {
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent || "");
  el("installBtn")?.addEventListener("click", async () => {
    if (state.deferredInstallPrompt) {
      state.deferredInstallPrompt.prompt();
      await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      el("installBanner")?.classList.add("hidden");
    } else if (isIos) {
      el("iosModal")?.classList.remove("hidden");
    }
  });
  el("dismissInstallBtn")?.addEventListener("click", () => {
    writeStr(STORAGE_KEYS.installDismissed, "1");
    el("installBanner")?.classList.add("hidden");
  });
  el("closeIosBtn")?.addEventListener("click", () => el("iosModal")?.classList.add("hidden"));
  el("releaseBannerDismissBtn")?.addEventListener("click", () => {
    writeStr(STORAGE_KEYS.dismissedRelease, String(state.appRelease.latestVersionCode));
    el("releaseBanner")?.classList.add("hidden");
  });

  document.querySelectorAll(".tab-btn").forEach((b) => b.addEventListener("click", () => switchTab(b.dataset.tab)));
  document.querySelectorAll("[data-open-tab]").forEach((tile) => tile.addEventListener("click", () => switchTab(tile.dataset.openTab)));
  document.querySelectorAll("[data-cls-tab]").forEach((b) => b.addEventListener("click", () => switchClsTab(b.dataset.clsTab)));
  document.querySelectorAll("[data-sh-tab]").forEach((b) => b.addEventListener("click", () => switchShTab(b.dataset.shTab)));
  document.querySelectorAll("[data-ow-tab]").forEach((b) => b.addEventListener("click", () => switchOwTab(b.dataset.owTab)));
  document.querySelectorAll("[data-rev-filter]").forEach((b) => b.addEventListener("click", () => {
    state.revFilter = b.dataset.revFilter || "all";
    state.revLimit = 15;
    document.querySelectorAll("[data-rev-filter]").forEach((x) => x.classList.toggle("active", x.dataset.revFilter === state.revFilter));
    renderOwnerRevokedList();
  }));
  el("ownerDirSearchInput")?.addEventListener("input", (e) => renderOwnerDirectory(e.target.value));
  el("ownerRevSearchInput")?.addEventListener("input", () => {
    state.revLimit = 15;
    renderOwnerRevokedList();
  });
  el("ownerRevShowMoreBtn")?.addEventListener("click", () => {
    state.revLimit += 25;
    renderOwnerRevokedList();
  });
  el("studentSearchInput")?.addEventListener("input", (e) => renderStudentsDirectory(e.target.value));
  el("feeSearchInput")?.addEventListener("input", (e) => renderFees(e.target.value));
  el("ownerUserRoleSelect")?.addEventListener("change", () => renderOwnerPermsCheckboxes());

  const toggleFullscreen = (target) => {
    if (!document.fullscreenElement) (target || document.documentElement).requestFullscreen?.().catch(() => {});
    else document.exitFullscreen?.().catch(() => {});
  };
  el("workspaceFullscreenBtn")?.addEventListener("click", () => toggleFullscreen(document.documentElement));
  el("settingsFullscreenBtn")?.addEventListener("click", () => toggleFullscreen(document.documentElement));
  el("mushafFullscreenBtn")?.addEventListener("click", () => toggleFullscreen(el("mushafViewer")));

  el("speakReminderBtn")?.addEventListener("click", () => speakText(t().dailyReminderBody, state.lang, state.prefs));

  el("postComposerForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    const b = el("publishPostBtn");
    if (b) b.disabled = true;
    try {
      await createCommunityPostDoc(state.profile, {
        postType: el("postTypeSelect")?.value || "POST",
        classTag: el("postClassTag")?.value || t().postClassPlaceholder,
        title: el("postTitleInput")?.value || "",
        caption: el("postCaptionInput")?.value || ""
      });
      e.target.reset();
      showToast(t().postPublished);
    } catch (_) {
      showToast(t().errGeneric);
    } finally {
      if (b) b.disabled = false;
    }
  });
  el("undoHideBtn")?.addEventListener("click", () => {
    if (!state.lastHiddenId) return;
    state.hiddenPostIds.delete(state.lastHiddenId);
    state.lastHiddenId = null;
    writeJson(STORAGE_KEYS.hiddenPosts, [...state.hiddenPostIds]);
    renderKpis();
    renderCommunityFeed();
    renderHomeFeed();
  });

  el("surahSearchInput")?.addEventListener("input", (e) => renderSurahSelect(e.target.value));
  el("surahSelect")?.addEventListener("change", (e) => {
    state.mushafSurah = Number(e.target.value) || 1;
    loadAndRenderMushaf();
  });
  el("riwayahHafsBtn")?.addEventListener("click", () => {
    state.mushafRiwayah = "hafs";
    el("riwayahHafsBtn")?.classList.add("active");
    el("riwayahWarshBtn")?.classList.remove("active");
    loadAndRenderMushaf();
  });
  el("riwayahWarshBtn")?.addEventListener("click", () => {
    state.mushafRiwayah = "warsh";
    el("riwayahWarshBtn")?.classList.add("active");
    el("riwayahHafsBtn")?.classList.remove("active");
    loadAndRenderMushaf();
  });
  el("tajweedToggleBtn")?.addEventListener("click", () => {
    state.mushafTajweed = !state.mushafTajweed;
    el("tajweedToggleBtn")?.classList.toggle("active", state.mushafTajweed);
    setText("tajweedToggleBtn", state.mushafTajweed ? t().tajweedOn : t().tajweedPlain);
    renderMushafAyahs();
  });
  el("tajweedLegendBtn")?.addEventListener("click", () => el("tajweedLegendBox")?.classList.toggle("hidden"));
  el("mushafFontDown")?.addEventListener("click", () => { state.mushafFontPx = Math.max(18, state.mushafFontPx - 2); renderMushafAyahs(); });
  el("mushafFontUp")?.addEventListener("click", () => { state.mushafFontPx = Math.min(44, state.mushafFontPx + 2); renderMushafAyahs(); });
  el("mushafListenBtn")?.addEventListener("click", () => {
    const joined = state.mushafAyahs.slice(0, 12).map((a) => a.arabic).join(" ");
    if (joined) speakText(joined, "ar", state.prefs);
  });
  el("mushafStopBtn")?.addEventListener("click", stopSpeaking);

  el("studySubmitForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await createStudySubmissionDoc(state.profile, {
        studentCode: state.profile.schoolIdNo,
        className: el("studyClassInput")?.value || t().postClassPlaceholder,
        studyCategory: el("studyCategorySelect")?.value || "HIFZ",
        surahOrTopic: el("studyTopicInput")?.value || "",
        studentNotes: el("studyNotesInput")?.value || ""
      });
      e.target.reset();
      showToast(t().studySaved);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  el("sendVerifyEmailBtn")?.addEventListener("click", async () => {
    if (!state.profile) return;
    try {
      const alreadyVerified = await reloadCurrentAuthUserVerified();
      if (alreadyVerified) {
        state.profile.emailVerified = true;
        state.profile.emailVerifiedOnce = true;
        state.profile.needsEmailVerification = false;
        await syncEmailVerificationToLiveState(state.profile);
        el("emailVerifyBanner")?.classList.add("hidden");
        renderProfileDetails();
        showToast(t().emailVerifiedOnceBadge);
        return;
      }
      await sendOneTimeVerificationEmail();
      showToast(t().emailVerifySent);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  el("teacherAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile || !canAddOrManageTeachers(state.profile)) {
      showToast(t().teacherAccessDenied);
      return;
    }
    try {
      await saveTeacherRecord(state.profile, {
        fullName: el("teacherNameInput")?.value || "",
        phone: el("teacherPhoneInput")?.value || "",
        email: el("teacherEmailInput")?.value || "",
        qualifications: el("teacherQualInput")?.value || "",
        assignedClassesSummary: el("teacherClassesInput")?.value || ""
      });
      e.target.reset();
      showToast(t().teacherSavedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  el("classAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await saveLiveStateCollectionRecord(state.profile, "classes", {
        name: el("newClassNameInput")?.value || "",
        levelName: el("newClassLevelInput")?.value || "",
        teacherName: el("newClassTeacherInput")?.value || "",
        capacity: Math.max(1, Number(el("newClassCapInput")?.value || 30))
      });
      e.target.reset();
      showToast(t().recordSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("hifzAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await saveLiveStateCollectionRecord(state.profile, "hifzRecords", {
        studentCode: normalizeSchoolId(el("logStudentCodeInput")?.value || ""),
        studentName: el("logStudentNameInput")?.value || "",
        surahName: el("logSurahInput")?.value || "",
        ayahRange: el("logAyahsInput")?.value || "",
        quality: el("logQualityInput")?.value || "",
        dateLabel: new Date().toLocaleDateString()
      });
      e.target.reset();
      showToast(t().recordSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("examAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await saveLiveStateCollectionRecord(state.profile, "exams", {
        title: el("examTitleInput")?.value || "",
        className: el("examClassInput")?.value || "",
        examDate: el("examDateInput")?.value || "",
        maxScore: Math.max(1, Number(el("examMaxInput")?.value || 100))
      });
      e.target.reset();
      showToast(t().recordSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("studentAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile || !canCreateStudentsOnWeb(state.profile)) {
      showToast(t().studentWebBlockedErr);
      return;
    }
    try {
      await saveStudentCloudAndSnapshot(state.profile, {
        studentCode: el("stCodeInput")?.value || "",
        fullName: el("stNameInput")?.value || "",
        gender: el("stGenderSelect")?.value || "Male",
        learningLevelName: el("stLevelInput")?.value || "Hifz",
        className: el("stClassInput")?.value || "",
        branchName: el("stBranchInput")?.value || "Main Branch",
        parentName: el("stParentInput")?.value || "",
        parentPhone: el("stPhoneInput")?.value || "",
        arrearsBalanceNgn: el("stArrearsInput")?.value || 0
      });
      e.target.reset();
      showToast(t().studentSavedOk);
    } catch (err) {
      showToast(err?.code === "WEB_STUDENT_CREATION_BLOCKED" ? t().studentWebBlockedErr : t().errGeneric);
    }
  });

  el("annAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await saveLiveStateCollectionRecord(state.profile, "announcements", {
        title: el("annTitleInput")?.value || "",
        category: el("annCatInput")?.value || "Notice",
        body: el("annBodyInput")?.value || "",
        dateLabel: new Date().toLocaleDateString()
      });
      e.target.reset();
      showToast(t().recordSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("docAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile) return;
    try {
      await saveLiveStateCollectionRecord(state.profile, "schoolDocuments", {
        title: el("docTitleInput")?.value || "",
        category: el("docCatInput")?.value || "Library",
        content: el("docBodyInput")?.value || "",
        dateLabel: new Date().toLocaleDateString()
      });
      e.target.reset();
      showToast(t().recordSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("schoolConfigForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner) return;
    try {
      await saveSchoolConfigInLiveState(state.profile, {
        schoolName: el("cfgNameInput")?.value || "",
        motto: el("cfgMottoInput")?.value || "",
        phone: el("cfgPhoneInput")?.value || "",
        academicYear: el("cfgYearInput")?.value || "",
        address: el("cfgAddressInput")?.value || "",
        bankName: el("cfgBankInput")?.value || "",
        bankAccountNumber: el("cfgAcctInput")?.value || ""
      });
      showToast(t().configSavedOk);
    } catch (_) { showToast(t().errGeneric); }
  });

  el("feeAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile || !(FINANCE_ROLES.has(state.profile.role) || canCollectFees(state.profile))) return;
    try {
      const rcp = await createFeePaymentDoc(state.profile, {
        studentCode: el("feeStudentCode")?.value || "",
        studentName: el("feeStudentName")?.value || "",
        feeType: el("feeTypeSelect")?.value || "MONTHLY",
        feePeriodKey: el("feePeriodInput")?.value || t().feePeriodPh,
        amountNgn: el("feeAmountInput")?.value || 0
      });
      e.target.reset();
      showToast(`${t().saved} (${rcp})`);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  el("changePhotoBtn")?.addEventListener("click", () => {
    if (!state.profile) return;
    openPhotoSourceChooser((dataUrl) => {
      saveAvatar(state.profile.schoolIdNo, dataUrl);
      updateAvatarViews();
      showToast(t().saved);
    });
  });

  // Create Certificate Studio bindings (SUPER_ADMIN & DIRECTOR only)
  [
    "certStudentNameInput", "certStudentCodeInput", "certTitleInput",
    "certCourseInput", "certGradeInput", "certBranchInput",
    "certDateInput", "certHijriInput", "certAchievementInput",
    "certSignLeftInput", "certSignRightInput"
  ].forEach((id) => {
    el(id)?.addEventListener("input", updateCertificateLivePreview);
  });
  el("certCancelEditBtn")?.addEventListener("click", resetCertificateForm);
  el("certPreviewPrintBtn")?.addEventListener("click", printCertificateFrame);
  el("certStudioForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!isOwnerOrDirectorProfile(state.profile)) {
      showToast(t().certOnlyNote);
      return;
    }
    try {
      const certData = readCertFormData();
      await saveCertificateDoc(state.profile, certData, state.editingCertId);
      resetCertificateForm();
      showToast(t().certSavedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  // Cross-creator Student Action Modal bindings (SUPER_ADMIN & DIRECTOR only)
  el("closeStActionBtn")?.addEventListener("click", closeStudentActionModal);
  el("stActionCancelBtn")?.addEventListener("click", closeStudentActionModal);
  el("stActionForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.activeStudentAction || !isOwnerOrDirectorProfile(state.profile)) return;
    const { student, mode } = state.activeStudentAction;
    const targetVal = el("stActionValueInput")?.value.trim() || "";
    const reason = el("stActionReasonInput")?.value.trim() || "";
    if (!targetVal) return;
    try {
      await promoteOrTransferStudentCloud(state.profile, student, mode, targetVal, reason);
      closeStudentActionModal();
      showToast(mode === "TRANSFER" ? t().stTransferredOk : t().stPromotedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  el("settingsLogoutBtn")?.addEventListener("click", async () => {
    unmountWorkspace();
    await signOutSession();
    showGateScreen("auth");
  });

  const savePrefs = () => { writeJson(STORAGE_KEYS.prefs, state.prefs); applyThemeAndScale(); };
  el("toggleModernUi")?.addEventListener("change", (e) => { state.prefs.modernUi = e.target.checked; savePrefs(); });
  el("toggleMaster")?.addEventListener("change", (e) => { state.prefs.masterEnabled = e.target.checked; savePrefs(); });
  el("toggleDarkMode")?.addEventListener("change", (e) => { state.prefs.darkMode = e.target.checked; savePrefs(); });
  el("toggleQuietHours")?.addEventListener("change", (e) => { state.prefs.quietHours = e.target.checked; savePrefs(); });
  el("toggleLowData")?.addEventListener("change", (e) => { state.prefs.lowData = e.target.checked; savePrefs(); });
  el("toggleAutoPlay")?.addEventListener("change", (e) => { state.prefs.autoPlay = e.target.checked; savePrefs(); });
  el("fontScaleSlider")?.addEventListener("input", (e) => { state.prefs.fontScale = Number(e.target.value) || 1; savePrefs(); });
  el("testTtsBtn")?.addEventListener("click", () => speakText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "ar", state.prefs));

  // Owner Command
  el("restoreDirectorBtn")?.addEventListener("click", async () => {
    if (!state.profile?.isOwner) return;
    try {
      state.revokedRegistry = await restoreDirectorDhD001(state.revokedRegistry);
      renderOwnerRevokedList();
      renderOwnerDirectory();
      showToast(t().directorRestoredMsg);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  el("genSchoolIdBtn")?.addEventListener("click", () => {
    const idIn = el("ownerSchoolIdInput");
    if (idIn) idIn.value = generateRandomSchoolId(el("ownerUserRoleSelect")?.value || "STUDENT");
  });
  el("genPasswordBtn")?.addEventListener("click", () => {
    const pwIn = el("ownerPasswordInput");
    if (pwIn) pwIn.value = generateSecurePassword(10);
  });
  el("exportBackupBtn")?.addEventListener("click", () => {
    if (!state.profile?.isOwner) return;
    const payload = {
      app: "DH 01",
      owner: OWNER_USERNAME,
      exportedAt: new Date().toISOString(),
      workspaceSnapshot: state.workspaceSnapshot || {},
      students: state.students,
      payments: state.payments,
      posts: state.posts,
      studySubmissions: state.submissions,
      directoryUsers: state.directoryUsers,
      revokedRegistry: state.revokedRegistry,
      deviceRequests: state.deviceRequests,
      remoteConfig: state.remoteConfig,
      appRelease: state.appRelease
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `dh01-backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast(t().backupExportedOk);
  });
  el("ownerIssueForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner) {
      showToast(t().studentWebBlockedErr);
      return;
    }
    const outBox = el("ownerIssuedResult");
    try {
      const targetRole = el("ownerUserRoleSelect")?.value || "STUDENT";
      const checkedPerms = Array.from(document.querySelectorAll("#ownerPermsCheckboxes input[type='checkbox']:checked"))
        .filter((chk) => !chk.disabled)
        .map((chk) => chk.value);
      const issuedId = await ownerIssuePortalAccount({
        schoolIdNo: el("ownerSchoolIdInput")?.value || "",
        fullName: el("ownerUserNameInput")?.value || "",
        email: el("ownerUserEmailInput")?.value || "",
        role: targetRole,
        classOrDepartment: el("ownerUserClassInput")?.value || "",
        password: el("ownerPasswordInput")?.value || "",
        delegatedPermissions: checkedPerms,
        actorProfile: state.profile
      });
      if (outBox) {
        outBox.textContent = `${t().issuedOk}${issuedId}`;
        outBox.classList.remove("hidden", "error");
      }
      e.target.reset();
      renderOwnerPermsCheckboxes();
    } catch (err) {
      if (outBox) {
        outBox.textContent = err?.code === "WEB_STUDENT_CREATION_BLOCKED"
          ? t().studentWebBlockedErr
          : t().errGeneric;
        outBox.classList.remove("hidden");
        outBox.classList.add("error");
      }
    }
  });
  el("ownerReleaseIdBtn")?.addEventListener("click", async () => {
    if (!state.profile?.isOwner) return;
    const sid = el("releaseSchoolIdInput")?.value || "";
    if (!sid.trim()) return;
    try {
      state.revokedRegistry = await releaseSchoolIdForReassignment(state.revokedRegistry, {
        schoolId: sid,
        email: el("releaseOldEmailInput")?.value || ""
      });
      renderOwnerRevokedList();
      showToast(t().releasedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  const doOwnerRevoke = async (action) => {
    if (!state.profile?.isOwner) return;
    try {
      state.revokedRegistry = mutateRevokedRegistry(state.revokedRegistry, {
        action,
        email: el("revokeEmailInput")?.value || "",
        schoolId: el("revokeIdInput")?.value || "",
        deviceId: el("revokeDeviceInput")?.value || ""
      });
      await publishRevokedRegistryDoc(state.revokedRegistry);
      renderOwnerRevokedList();
      renderOwnerDirectory();
      showToast(action === "revoke" ? t().blockedOk : t().unblockedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  };
  el("ownerBlockBtn")?.addEventListener("click", () => doOwnerRevoke("revoke"));
  el("ownerUnblockBtn")?.addEventListener("click", () => doOwnerRevoke("unrevoke"));
  el("ownerReleaseForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner) return;
    try {
      await publishAppReleaseDoc({
        latestVersionCode: el("relVerCode")?.value || LOCAL_APP_VERSION_CODE,
        latestVersionName: el("relVerName")?.value || "34.0",
        minSupportedVersionCode: el("relMinCode")?.value || 0,
        downloadUrl: el("relUrlInput")?.value || DEFAULT_APK_URL,
        isMandatory: Boolean(el("relMandatory")?.checked),
        publishedBy: state.profile.fullName
      });
      showToast(t().releasePublishedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  el("clearRemoteAnnBtn")?.addEventListener("click", async () => {
    if (!state.profile?.isOwner) return;
    try {
      const nextCfg = { ...state.remoteConfig, announcements: [] };
      await publishPwaRemoteConfigDoc(nextCfg, state.profile.fullName);
      state.remoteConfig = nextCfg;
      applyRemoteConfig();
      showToast(t().remoteSavedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  el("ownerRemoteQuizForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner || !quizMod) return;
    try {
      const qObj = {
        q: String(el("rqQuestionInput")?.value || "").trim(),
        options: [
          String(el("rqOpt1")?.value || "").trim(),
          String(el("rqOpt2")?.value || "").trim(),
          String(el("rqOpt3")?.value || "").trim(),
          String(el("rqOpt4")?.value || "").trim()
        ],
        answer: Math.max(0, Math.min(3, Number(el("rqAnswerIdx")?.value || 0))),
        explain: String(el("rqExplainInput")?.value || "").trim()
      };
      const existing = state.remoteConfig.quizItems && typeof state.remoteConfig.quizItems === "object"
        ? { ...state.remoteConfig.quizItems }
        : {};
      const baseLangList = Array.isArray(existing[state.lang]) && existing[state.lang].length
        ? [...existing[state.lang]]
        : [...(quizMod.QUIZ_QUESTIONS[state.lang] || [])];
      baseLangList.unshift(qObj);
      existing[state.lang] = baseLangList;
      const nextCfg = { ...state.remoteConfig, quizItems: existing };
      await publishPwaRemoteConfigDoc(nextCfg, state.profile.fullName);
      state.remoteConfig = nextCfg;
      e.target.reset();
      if (state.activeTab === "quiz") renderQuiz();
      showToast(t().remoteQuizAddedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });
  el("ownerRemoteForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner) return;
    try {
      const remVal = String(el("rfReminderInput")?.value || "").trim();
      const annVal = String(el("rfAnnouncementInput")?.value || "").trim();
      const nextRem = { ...(state.remoteConfig.dailyReminder || {}) };
      if (remVal) nextRem[state.lang] = remVal;
      const nextAnn = annVal
        ? [{ [state.lang]: annVal, text: annVal, at: Date.now() }]
        : (state.remoteConfig.announcements || []);
      const allowRoles = ["SUPER_ADMIN"];
      if (el("spAllowDirector")?.checked) allowRoles.push("DIRECTOR");
      const nextCfg = {
        featureFlags: {
          community: Boolean(el("rfCommunity")?.checked),
          mushaf: Boolean(el("rfMushaf")?.checked),
          classes: Boolean(el("rfClasses")?.checked),
          quiz: Boolean(el("rfQuiz")?.checked),
          fees: Boolean(el("rfFees")?.checked),
          browser: Boolean(el("rfBrowser")?.checked),
          assistant: Boolean(el("rfAssistant")?.checked)
        },
        screenshotPolicy: {
          allowRoles,
          enforceOnWeb: el("spEnforceWeb")?.checked !== false,
          enforceOnApk: el("spEnforceApk")?.checked !== false
        },
        dailyReminder: Object.keys(nextRem).length ? nextRem : null,
        announcements: nextAnn,
        quizItems: state.remoteConfig.quizItems || null
      };
      await publishPwaRemoteConfigDoc(nextCfg, state.profile.fullName);
      state.remoteConfig = nextCfg;
      applyRemoteConfig();
      showToast(t().remoteSavedOk);
    } catch (_) {
      showToast(t().errGeneric);
    }
  });

  // Modals
  el("closeCommentsBtn")?.addEventListener("click", () => el("commentsModal")?.classList.add("hidden"));
  el("commentForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const post = state.activePostForComments;
    const text = String(el("commentInput")?.value || "").trim();
    if (!post || !text || !state.profile) return;
    const list = state.commentsByPost[post.id] || [];
    list.push({ author: state.profile.fullName, text, time: new Date().toLocaleTimeString() });
    state.commentsByPost[post.id] = list;
    writeJson(STORAGE_KEYS.comments, state.commentsByPost);
    el("commentInput").value = "";
    renderCommentsList();
    try { await updateCommunityPostCommentsCount(post.id, 1); } catch (_) {}
  });
  el("closeForwardBtn")?.addEventListener("click", () => el("forwardModal")?.classList.add("hidden"));
  el("forwardSearchInput")?.addEventListener("input", (e) => renderForwardRecipients(e.target.value));

  el("openBrowserBtn")?.addEventListener("click", () => {
    el("browserModal")?.classList.remove("hidden");
    navigateBrowser(el("browserUrlInput")?.value || "https://quran.com");
  });
  el("closeBrowserBtn")?.addEventListener("click", () => el("browserModal")?.classList.add("hidden"));
  el("browserGoBtn")?.addEventListener("click", () => navigateBrowser(el("browserUrlInput")?.value));
  document.querySelectorAll("[data-bm]").forEach((chip) => chip.addEventListener("click", () => navigateBrowser(chip.dataset.bm)));

  el("toggleDrawerBtn")?.addEventListener("click", () => {
    const open = !el("wsListPane")?.classList.contains("drawer-open");
    setDrawerOpen(open);
  });
  el("closeDrawerBtn")?.addEventListener("click", () => setDrawerOpen(false));
  el("listDrawerBackdrop")?.addEventListener("click", () => setDrawerOpen(false));
  el("listPaneSearch")?.addEventListener("input", (e) => renderListPane(e.target.value));
  el("quickAssistantTopBtn")?.addEventListener("click", () => {
    renderAssistantMessages();
    el("assistantModal")?.classList.remove("hidden");
  });
  el("openAssistantBtn")?.addEventListener("click", () => {
    renderAssistantMessages();
    el("assistantModal")?.classList.remove("hidden");
  });
  el("closeAssistantBtn")?.addEventListener("click", () => {
    stopSpeaking();
    el("assistantModal")?.classList.add("hidden");
  });
  el("assistantForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const input = el("assistantInput");
    const q = String(input?.value || "").trim();
    if (!q) return;
    state.assistantMessages.push({ from: "user", text: q });
    state.assistantMessages.push({ from: "bot", text: answerDhAssistant(q, state.lang) });
    if (input) input.value = "";
    renderAssistantMessages();
  });
  el("assistantVoiceBtn")?.addEventListener("click", () => {
    startVoiceRecognition(
      state.lang,
      (transcript) => { const input = el("assistantInput"); if (input) input.value = transcript; },
      () => showToast(t().voiceUnavailable)
    );
  });
}

// ---------- SERVICE WORKER AUTO-UPDATE ----------
function registerServiceWorker() {
  if (!("serviceWorker" in navigator)) return;
  let refreshing = false;
  navigator.serviceWorker.addEventListener("controllerchange", () => {
    if (refreshing) return;
    refreshing = true;
    showToast(t().updateReady);
    window.location.reload();
  });
  window.addEventListener("load", () => {
    navigator.serviceWorker
      .register("./service-worker.js", { updateViaCache: "none" })
      .then((reg) => {
        reg.update().catch(() => {});
        reg.addEventListener("updatefound", () => {
          const nw = reg.installing;
          if (!nw) return;
          nw.addEventListener("statechange", () => {
            if (nw.state === "installed" && navigator.serviceWorker.controller) {
              nw.postMessage({ type: "SKIP_WAITING" });
            }
          });
        });
      })
      .catch(() => {});
  });
}

// ---------- BOOT (ZERO-EXPOSURE LOGIN WALL) ----------
applyThemeAndScale();
applyPreLoginLanguage();
bindPreLoginEvents();
bindCaptureProtectionEvents();
applyCaptureProtection();
showGateScreen("auth");
registerServiceWorker();
