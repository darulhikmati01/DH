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
    quizItems: null
  },
  posts: [],
  submissions: [],
  payments: [],
  students: [],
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

  setText("brandSub", d.brandSub);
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
  setText("photoPickBtn", d.photoPickBtn);
  setText("photoSaveBtn", d.photoSaveBtn);

  setText("suspendedTitle", d.suspendedTitle);
  setText("suspendedDismissBtn", d.suspendedReturn);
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
  setText("openBrowserBtn", d.openBrowserBtn);
  setText("openAssistantBtn", d.openAssistantBtn);
  setText("tabHome", d.tabHome);
  setText("tabCommunity", d.tabCommunity);
  setText("tabMushaf", d.tabMushaf);
  setText("tabClasses", d.tabClasses);
  setText("tabQuiz", d.tabQuiz);
  setText("tabFees", d.tabFees);
  setText("tabSettings", d.tabSettings);

  setText("dailyReminderTitle", d.dailyReminderTitle);
  setText("dailyReminderBody", d.dailyReminderBody);
  setText("speakReminderBtn", `🔊 ${d.speakBtn}`);
  setText("kpiPostsLabel", d.kpiPosts);
  setText("kpiSubsLabel", d.kpiSubs);
  setText("kpiFeesLabel", d.kpiFees);
  setText("kpiSavedLabel", d.kpiSaved);
  setText("homeQuickHeading", d.homeQuick);
  setText("hqMushaf", d.tabMushaf);
  setText("hqMushafSub", d.homeQuickMushafSub);
  setText("hqClasses", d.tabClasses);
  setText("hqClassesSub", d.homeQuickClassesSub);
  setText("hqQuiz", d.tabQuiz);
  setText("hqQuizSub", d.homeQuickQuizSub);
  setText("hqFees", d.tabFees);
  setText("hqFeesSub", d.homeQuickFeesSub);
  setText("homeUpdatesTitle", d.homeUpdates);

  setText("composerTitle", d.composerTitle);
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

  setText("studySubmitHeading", d.studyHeading);
  updateSelectLabels("studyCategorySelect", d.studyCats);
  setPlaceholder("studyClassInput", d.studyClassPlaceholder);
  setPlaceholder("studyTopicInput", d.studyTopicPlaceholder);
  setPlaceholder("studyNotesInput", d.studyNotesPlaceholder);
  setText("submitStudyBtn", d.studySubmit);
  setText("studyListHeading", d.studyList);
  setText("syncedLessonsHeading", d.syncedLessons);

  setText("quizHeading", d.quizHeading);
  setText("quizBestPill", `${d.quizBest}: ${state.quizBest}`);

  setText("feeAddHeading", d.feeAddHeading);
  setPlaceholder("feeStudentCode", d.feeStudentCodePh);
  setPlaceholder("feeStudentName", d.feeStudentNamePh);
  setPlaceholder("feeAmountInput", d.feeAmountPh);
  setPlaceholder("feePeriodInput", d.feePeriodPh);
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

  setText("ownerHeading", d.ownerHeading);
  setText("ownerRoleBadge", trRole("SUPER_ADMIN"));
  setText("ownerWarning", d.ownerWarning);
  setText("restoreDirectorBtn", d.restoreDirectorBtn);
  setText("ownerIssueHeading", d.ownerIssueHeading);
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
  setPlaceholder("releaseSchoolIdInput", d.ownerSchoolIdPh);
  setPlaceholder("releaseOldEmailInput", d.releaseOldEmailPh);
  setText("ownerReleaseIdBtn", d.ownerReleaseBtn);
  setText("ownerRevokeHeading", d.ownerRevokeHeading);
  setPlaceholder("revokeEmailInput", d.revokeEmailPh);
  setPlaceholder("revokeIdInput", d.revokeIdPh);
  setPlaceholder("revokeDeviceInput", d.revokeDevicePh);
  setText("ownerBlockBtn", d.blockBtn);
  setText("ownerUnblockBtn", d.unblockBtn);
  setText("ownerReleaseHeadingApp", d.ownerReleaseHeadingApp);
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
  setPlaceholder("rfReminderInput", d.remoteReminderPh);
  setPlaceholder("rfAnnouncementInput", d.remoteAnnouncementPh);
  setText("saveRemoteConfigBtn", d.remoteSaveBtn);
  setText("clearRemoteAnnBtn", d.remoteClearAnnBtn);
  setText("remoteQuizHeading", d.remoteQuizHeading);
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

  // Hard zero-exposure chrome: hide subtitle, theme toggle, logout, and footer before auth
  const authed = screenName === "workspace";
  el("brandSub")?.classList.toggle("hidden", !authed);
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
  state.workspaceSnapshot = null;
  state.directoryUsers = [];
  state.deviceRequests = [];
  state.mushafAyahs = [];
  state.assistantMessages = [];
  state.workspaceMounted = false;
  const root = el("appMountRoot");
  if (root) root.replaceChildren();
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
    default: return d.errAuthInvalid;
  }
}

function showSuspendedAndKick(code) {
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

  el("ownerCommandCard")?.classList.toggle("hidden", !profile.isOwner);
  el("feeAddCard")?.classList.toggle("hidden", !FINANCE_ROLES.has(profile.role));
  setText("sessionName", profile.fullName);
  updateAvatarViews();
  applyThemeAndScale();
  applyWorkspaceLanguage();
  maybeShowInstallBanner();

  showGateScreen("workspace");
  switchTab(state.activeTab);
  startLiveSubscriptions();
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
  return {
    uid: info.uid,
    email: info.email,
    schoolIdNo: info.schoolIdNo,
    fullName: info.fullName,
    role: info.role || "STUDENT",
    branchId: Number(info.branchId || 1),
    classOrDepartment: String(info.classOrDepartment || ""),
    linkedStudentCodesCsv: String(info.linkedStudentCodesCsv || ""),
    activeStatus: true,
    ownerApproved: true,
    isOwner: false,
    isAdmin: Boolean(info.isAdmin),
    emailVerified: true,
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
    onStudents(list) { state.students = list; },
    onWorkspaceSnapshot(snap) { state.workspaceSnapshot = snap; renderSyncedLessons(); },
    onDirectoryUsers(list) {
      state.directoryUsers = list;
      if (state.profile?.isOwner) renderOwnerDirectory();
    },
    onDeviceRequests(list) {
      state.deviceRequests = list;
      if (state.profile?.isOwner) renderOwnerDeviceRequests();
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
}

function switchTab(tab) {
  state.activeTab = tab;
  document.querySelectorAll(".tab-btn").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
  document.querySelectorAll(".tab-panel").forEach((p) => p.classList.toggle("hidden", p.id !== `panel-${tab}`));
  if (tab === "mushaf" && !state.mushafAyahs.length) loadAndRenderMushaf();
  if (tab === "quiz") renderQuiz();
}

function renderAllWorkspace() {
  if (!state.workspaceMounted) return;
  renderKpis();
  renderHomeFeed();
  renderCommunityFeed();
  renderStudySubmissions();
  renderSyncedLessons();
  renderQuiz();
  renderFees();
  renderProfileDetails();
  renderSavedItems();
  if (state.profile?.isOwner) {
    renderOwnerDirectory();
    renderOwnerRevokedList();
    renderOwnerDeviceRequests();
  }
}

function renderKpis() {
  const visiblePosts = state.posts.filter((p) => !state.hiddenPostIds.has(p.id));
  const totalFees = state.payments.reduce((acc, p) => acc + Number(p.amountNgn || 0), 0);
  setText("kpiPostsCount", String(visiblePosts.length));
  setText("kpiSubsCount", String(state.submissions.length));
  setText("kpiFeesTotal", `₦${totalFees.toLocaleString()}`);
  setText("kpiSavedCount", String(state.savedPostIds.size));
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

  actions.append(likeBtn, intBtn, saveBtn, commentBtn, copyBtn, fwdBtn, waBtn, hideBtn);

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
    actions.append(delBtn);
  }

  card.append(meta, make("h3", "", post.title || ""), make("p", "", post.caption || ""), actions);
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
  const canGrade = state.profile && STAFF_ROLES.has(state.profile.role);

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

function renderSyncedLessons() {
  const host = el("syncedLessonsList");
  if (!host) return;
  const lessons = state.workspaceSnapshot?.classes || state.workspaceSnapshot?.announcements || [];
  if (!Array.isArray(lessons) || !lessons.length) {
    host.replaceChildren(make("p", "muted", t().emptyLessons));
    return;
  }
  host.replaceChildren(
    ...lessons.slice(0, 12).map((item) => {
      const row = make("div", "feed-item");
      row.append(
        make("strong", "", item.name || item.title || t().syncedLessons),
        make("p", "muted", item.description || item.body || item.teacherName || "")
      );
      return row;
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

  host.replaceChildren(progress, make("h3", "", q.q), optionsBox, feedback);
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

function renderFees() {
  const host = el("feesList");
  if (!host) return;
  const d = t();
  const total = state.payments.reduce((acc, p) => acc + Number(p.amountNgn || 0), 0);
  setText("feesTotalPill", `₦${total.toLocaleString()}`);
  if (!state.payments.length) {
    host.replaceChildren(make("p", "muted", d.emptyFees));
    return;
  }
  host.replaceChildren(
    ...state.payments.map((pay) => {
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
  const items = [
    [d.profileNameLbl, p.fullName],
    [d.profileIdLbl, p.schoolIdNo],
    [d.profileEmailLbl, p.email],
    [d.profileRoleLbl, trRole(p.role)],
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
function renderOwnerDirectory() {
  const host = el("ownerDirectoryList");
  if (!host) return;
  const d = t();
  if (!state.directoryUsers.length) {
    host.replaceChildren(make("p", "muted", d.emptyPosts));
    return;
  }
  host.replaceChildren(
    ...state.directoryUsers.map((u) => {
      const row = make("div", "feed-item");
      const meta = make("div", "feed-meta");
      meta.append(
        make("strong", "", `${u.fullName || u.email} (${u.schoolIdNo || d.noneLabel})`),
        make("span", "feed-badge", `${trRole(u.role || "MEMBER")} • ${u.activeStatus === false ? d.blockedState : d.activeState}`)
      );
      row.append(meta, make("small", "muted", u.email || u.id));
      const actions = make("div", "feed-actions");
      const isRevoked = Boolean(
        checkIdentityRevoked(state.revokedRegistry, {
          email: u.email,
          schoolIdNo: u.schoolIdNo,
          uid: u.id
        })
      );
      const toggleBtn = make("button", `action-chip${isRevoked ? "" : " danger"}`, isRevoked ? d.unblockBtn : d.blockBtn);
      toggleBtn.type = "button";
      toggleBtn.addEventListener("click", async () => {
        try {
          const next = mutateRevokedRegistry(state.revokedRegistry, {
            action: isRevoked ? "unrevoke" : "revoke",
            email: u.email || "",
            schoolId: u.schoolIdNo || "",
            userId: u.id
          });
          await publishRevokedRegistryDoc(next);
          state.revokedRegistry = next;
          renderOwnerDirectory();
          renderOwnerRevokedList();
          showToast(isRevoked ? d.unblockedOk : d.blockedOk);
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
  const rows = [];
  reg.revokedEmails.forEach((v) => rows.push(["email", v]));
  reg.revokedSchoolIds.forEach((v) => rows.push(["schoolId", v]));
  reg.revokedDeviceIds.forEach((v) => rows.push(["deviceId", v]));
  reg.revokedUserIds.forEach((v) => rows.push(["userId", v]));

  if (!rows.length) {
    host.replaceChildren(make("p", "muted", d.noneLabel));
    return;
  }
  host.replaceChildren(
    ...rows.map(([kind, val]) => {
      const item = make("div", "recipient-row");
      item.append(make("span", "", `${trRevokeKind(kind)}: ${val}`));
      const unBtn = make("button", "btn btn-primary btn-sm", d.unblockBtn);
      unBtn.type = "button";
      unBtn.addEventListener("click", async () => {
        try {
          const next = mutateRevokedRegistry(state.revokedRegistry, { action: "unrevoke", [kind]: val });
          await publishRevokedRegistryDoc(next);
          state.revokedRegistry = next;
          renderOwnerRevokedList();
          renderOwnerDirectory();
          showToast(d.unblockedOk);
        } catch (_) {
          showToast(d.errGeneric);
        }
      });
      item.append(unBtn);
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
  el("loginForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    handleLoginSubmit("password");
  });
  el("googleVerifyLoginBtn")?.addEventListener("click", () => handleLoginSubmit("google"));

  // Photo Gate
  el("photoGateInput")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageToDataUrl(file);
      state.pendingPhotoDataUrl = dataUrl;
      const pv = el("photoGatePreview");
      const ph = el("photoGatePlaceholder");
      if (pv) { pv.src = dataUrl; pv.classList.remove("hidden"); }
      if (ph) ph.classList.add("hidden");
      el("photoGateErr")?.classList.add("hidden");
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

  el("feeAddForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile || !FINANCE_ROLES.has(state.profile.role)) return;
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
    state.pendingProfile = null;
    state.pendingPhotoDataUrl = getSavedAvatar(state.profile.schoolIdNo);
    const pv = el("photoGatePreview");
    const ph = el("photoGatePlaceholder");
    if (state.pendingPhotoDataUrl && pv && ph) {
      pv.src = state.pendingPhotoDataUrl;
      pv.classList.remove("hidden");
      ph.classList.add("hidden");
    }
    showGateScreen("photo");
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
  el("ownerIssueForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.profile?.isOwner) return;
    const outBox = el("ownerIssuedResult");
    try {
      const issuedId = await ownerIssuePortalAccount({
        schoolIdNo: el("ownerSchoolIdInput")?.value || "",
        fullName: el("ownerUserNameInput")?.value || "",
        email: el("ownerUserEmailInput")?.value || "",
        role: el("ownerUserRoleSelect")?.value || "STUDENT",
        classOrDepartment: el("ownerUserClassInput")?.value || "",
        password: el("ownerPasswordInput")?.value || ""
      });
      if (outBox) {
        outBox.textContent = `${t().issuedOk}${issuedId}`;
        outBox.classList.remove("hidden", "error");
      }
      e.target.reset();
    } catch (_) {
      if (outBox) {
        outBox.textContent = t().errGeneric;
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
showGateScreen("auth");
registerServiceWorker();
