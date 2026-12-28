// Post-Auth Workspace DOM Builder (ZERO innerHTML — dynamically mounted ONLY after auth + device + photo pass)
// Modern responsive Islamic-tech SaaS layout: persistent desktop sidebar, mobile pill nav, labeled forms,
// animated CSS switches, clean sub-tabs for Classes, School Hub, and Owner Command.

function n(tag, className, attrs = {}, text = null) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  Object.entries(attrs).forEach(([k, v]) => {
    if (v !== undefined && v !== null) node.setAttribute(k, String(v));
  });
  if (text !== null && text !== undefined) node.textContent = String(text);
  return node;
}

function btn(id, className, text, type = "button", extraAttrs = {}) {
  return n("button", className, { id, type, ...extraAttrs }, text);
}

function input(id, className, attrs = {}) {
  return n("input", className, { id, ...attrs });
}

function selectEl(id, className, options = []) {
  const s = n("select", className, { id });
  options.forEach(([value, label]) => {
    s.append(n("option", "", { value }, label));
  });
  return s;
}

function fieldGroup(labelId, control, extraClass = "") {
  const wrap = n("div", `field-group${extraClass ? " " + extraClass : ""}`);
  const targetId = control.id || "";
  const lbl = n("label", "field-label", { id: labelId, ...(targetId ? { for: targetId } : {}) });
  wrap.append(lbl, control);
  return wrap;
}

function sectionCard(id, className = "tab-panel") {
  return n("section", className, { id });
}

function divCard(id, className = "card") {
  return n("div", className, { id });
}

// Modern animated pill switch (replaces ugly default browser blue checkboxes)
function toggleRow(spanId, inputId, checked = false) {
  const lbl = n("label", "switch-row");
  const title = n("span", "switch-title", { id: spanId });
  const trackWrap = n("span", "switch-control");
  const chk = input(inputId, "switch-input", {
    type: "checkbox",
    ...(checked ? { checked: "checked" } : {})
  });
  const slider = n("span", "switch-track", { "aria-hidden": "true" });
  trackWrap.append(chk, slider);
  lbl.append(title, trackWrap);
  return lbl;
}

function subTabBar(barId, groupAttr, tabs) {
  const bar = n("div", "subtab-bar", { id: barId, role: "tablist" });
  tabs.forEach(([id, key, active]) => {
    bar.append(
      btn(
        id,
        `subtab-btn${active ? " active" : ""}`,
        "",
        "button",
        { role: "tab", [groupAttr]: key }
      )
    );
  });
  return bar;
}

function navItem(id, tab, iconGlyph, active) {
  const b = n("button", `tab-btn${active ? " active" : ""}`, {
    id,
    type: "button",
    role: "tab",
    "data-tab": tab
  });
  b.append(
    n("span", "nav-icon", { "aria-hidden": "true" }, iconGlyph),
    n("span", "nav-label", { id: `${id}Lbl` })
  );
  return b;
}

export function buildAuthenticatedWorkspaceDom(defaultApkUrl) {
  const frag = document.createDocumentFragment();
  const ws = n("div", "ws-layout", { id: "appWorkspace" });

  // ---------- PANE 1: SLIM LEFT ICON RAIL (Desktop) / BOTTOM BAR (Mobile) ----------
  const rail = n("aside", "ws-rail", { id: "wsSidebar", "aria-label": "Navigation" });

  const sideUser = n("div", "rail-user", { id: "railUserBtn", title: "DH 01" });
  sideUser.append(
    n("img", "avatar-img hidden", { id: "sessionAvatarImg", alt: "" }),
    n("div", "avatar-circle", { id: "sessionAvatar" }, "DH")
  );

  const tabBar = n("nav", "tab-bar", { role: "tablist" });
  [
    ["tabHome", "home", "⌂", true],
    ["tabCommunity", "community", "◈", false],
    ["tabMushaf", "mushaf", "﷽", false],
    ["tabClasses", "classes", "▤", false],
    ["tabSchoolHub", "school", "▦", false],
    ["tabCertificates", "certs", "❖", false],
    ["tabQuiz", "quiz", "✦", false],
    ["tabFees", "fees", "₦", false],
    ["tabSettings", "settings", "⚙", false]
  ].forEach(([id, tab, glyph, active]) => {
    const node = navItem(id, tab, glyph, active);
    if (tab === "certs") node.classList.add("hidden");
    tabBar.append(node);
  });

  const railTools = n("div", "rail-tools");
  railTools.append(
    n("button", "rail-icon-btn", { id: "openBrowserBtn", type: "button", title: "Browser" }, "🌐"),
    n("button", "rail-icon-btn gold", { id: "openAssistantBtn", type: "button", title: "DH Assistant" }, "✦"),
    n("button", "rail-icon-btn", { id: "workspaceFullscreenBtn", type: "button", title: "Fullscreen", "aria-label": "Fullscreen" }, "⛶")
  );

  rail.append(sideUser, tabBar, railTools);

  // ---------- PANE 2: TELEGRAM / WHATSAPP WEB SECONDARY LIST / DRAWER ----------
  const drawerBackdrop = n("div", "drawer-backdrop hidden", { id: "listDrawerBackdrop" });
  const listPane = n("aside", "ws-list-pane", { id: "wsListPane", "aria-label": "Directory" });
  const listHead = n("div", "list-pane-head");
  const listTitleWrap = n("div", "list-pane-title-wrap");
  listTitleWrap.append(
    n("h2", "list-pane-title", { id: "listPaneTitle" }, ""),
    btn("closeDrawerBtn", "icon-btn-flat mobile-only", "✕", "button", { "aria-label": "Close" })
  );
  const listMeta = n("div", "list-pane-meta");
  listMeta.append(
    n("strong", "", { id: "sessionName" }),
    n("small", "muted", { id: "sessionMeta" })
  );
  listHead.append(listTitleWrap, listMeta, input("listPaneSearch", "field field-pill", { type: "search" }));
  const listBody = n("div", "list-pane-body", { id: "listPaneBody" });
  listPane.append(listHead, listBody);

  // ---------- PANE 3: WIDE FACEBOOK / INSTAGRAM WEB MAIN WORKSPACE ----------
  const mainCol = n("div", "ws-main", { id: "wsMain" });

  // Sticky frosted workspace top bar
  const mainBar = n("div", "ws-main-bar", { id: "wsMainBar" });
  const mainBarLeft = n("div", "main-bar-left");
  mainBarLeft.append(
    btn("toggleDrawerBtn", "icon-btn-flat drawer-toggle-btn", "☰", "button", { "aria-label": "Menu" }),
    n("h1", "main-section-title", { id: "mainSectionTitle" }, "")
  );
  const mainBarRight = n("div", "main-bar-right");
  mainBarRight.append(
    n("span", "capture-status-pill hidden", { id: "capturePolicyBadge" }),
    n("span", "live-pill", { id: "liveSyncPill" }),
    btn("quickAssistantTopBtn", "btn btn-gold btn-sm", "DH AI")
  );
  mainBar.append(mainBarLeft, mainBarRight);
  mainCol.append(mainBar);

  // Compact Install Banner (post-login ONLY!)
  const installBanner = n("section", "install-banner hidden", { id: "installBanner", role: "region" });
  const installCopy = n("div", "install-copy");
  installCopy.append(n("strong", "", { id: "installTitle" }), n("span", "", { id: "installDesc" }));
  const installActions = n("div", "inline-actions");
  installActions.append(
    btn("installBtn", "btn btn-primary btn-sm", ""),
    n("a", "btn btn-gold btn-sm", { id: "downloadApkBtn", href: defaultApkUrl, target: "_blank", rel: "noopener" }),
    btn("dismissInstallBtn", "btn btn-outline btn-sm", "")
  );
  installBanner.append(installCopy, installActions);
  mainCol.append(installBanner);

  // Release Update Banner (post-login ONLY!)
  const releaseBanner = n("section", "update-banner hidden", { id: "releaseBanner", role: "status" });
  const releaseCopy = n("div", "install-copy");
  releaseCopy.append(n("strong", "", { id: "releaseBannerTitle" }), n("span", "", { id: "releaseBannerBody" }));
  const releaseActions = n("div", "inline-actions");
  releaseActions.append(
    n("a", "btn btn-gold btn-sm", { id: "releaseBannerBtn", href: defaultApkUrl, target: "_blank", rel: "noopener" }),
    btn("releaseBannerDismissBtn", "btn btn-outline btn-sm", "")
  );
  releaseBanner.append(releaseCopy, releaseActions);
  mainCol.append(releaseBanner);

  // One-Time Email Verification Notice (shown ONLY when unverified or email changed)
  const evBanner = divCard("emailVerifyBanner", "update-banner hidden");
  const evCopy = n("div", "install-copy");
  evCopy.append(n("strong", "", { id: "emailVerifyBannerText" }));
  evBanner.append(evCopy, btn("sendVerifyEmailBtn", "btn btn-gold btn-sm", ""));
  mainCol.append(evBanner);

  // ==========================================================
  // 1. HOME PANEL
  // ==========================================================
  const pHome = sectionCard("panel-home");

  // Instagram-style Story / Highlights Strip (Home quick launch)
  const storiesStrip = n("div", "stories-strip", { id: "storiesStrip" });
  [
    ["community", "storyLiveLbl", "◈", "ring-emerald"],
    ["mushaf", "storyMushafLbl", "﷽", "ring-gold"],
    ["classes", "storyHifzLbl", "▤", "ring-emerald"],
    ["quiz", "storyQuizLbl", "✦", "ring-gold"],
    ["fees", "storyFeesLbl", "₦", "ring-emerald"]
  ].forEach(([tab, lblId, glyph, ringCls]) => {
    const item = n("button", "story-item", { type: "button", "data-open-tab": tab });
    const ring = n("span", `story-ring ${ringCls}`, { "aria-hidden": "true" });
    ring.append(n("span", "story-inner", {}, glyph));
    item.append(ring, n("small", "story-lbl", { id: lblId }));
    storiesStrip.append(item);
  });

  const pinnedCard = divCard("remotePinnedCard", "card hero-reminder hidden");
  pinnedCard.append(n("h2", "", { id: "remotePinnedTitle" }), n("p", "", { id: "remotePinnedBody" }));

  const remCard = divCard("", "card hero-reminder");
  const remHead = n("div", "section-head");
  remHead.append(n("h2", "", { id: "dailyReminderTitle" }), btn("speakReminderBtn", "action-chip", ""));
  remCard.append(remHead, n("p", "reminder-copy", { id: "dailyReminderBody" }));

  const kpiGrid = n("div", "kpi-grid");
  [
    ["kpiPostsLabel", "kpiPostsCount", "◈"],
    ["kpiSubsLabel", "kpiSubsCount", "▤"],
    ["kpiFeesLabel", "kpiFeesTotal", "₦"],
    ["kpiSavedLabel", "kpiSavedCount", "★"],
    ["kpiStudentsLabel", "kpiStudentsCount", "◉"],
    ["kpiTeachersLabel", "kpiTeachersCount", "✦"]
  ].forEach(([lblId, valId, glyph]) => {
    const k = n("div", "kpi-card");
    const top = n("div", "kpi-top");
    top.append(n("small", "", { id: lblId }), n("span", "kpi-icon", { "aria-hidden": "true" }, glyph));
    k.append(top, n("strong", "", { id: valId }, "0"));
    kpiGrid.append(k);
  });

  const quickCard = n("div", "card");
  quickCard.append(n("h2", "", { id: "homeQuickHeading" }));
  const quickGrid = n("div", "quick-grid");
  [
    ["mushaf", "hqMushaf", "hqMushafSub", "﷽"],
    ["classes", "hqClasses", "hqClassesSub", "▤"],
    ["school", "hqSchool", "hqSchoolSub", "▦"],
    ["quiz", "hqQuiz", "hqQuizSub", "✦"],
    ["fees", "hqFees", "hqFeesSub", "₦"]
  ].forEach(([tab, tId, sId, glyph]) => {
    const tile = n("button", "quick-tile", { type: "button", "data-open-tab": tab });
    tile.append(
      n("span", "tile-glyph", { "aria-hidden": "true" }, glyph),
      n("strong", "", { id: tId }),
      n("small", "", { id: sId })
    );
    quickGrid.append(tile);
  });
  quickCard.append(quickGrid);

  const homeFeedCard = n("div", "card");
  homeFeedCard.append(n("h2", "", { id: "homeUpdatesTitle" }), n("div", "feed-stack", { id: "homeFeedList" }));

  pHome.append(storiesStrip, pinnedCard, remCard, kpiGrid, quickCard, homeFeedCard);
  mainCol.append(pHome);

  // ==========================================================
  // 2. COMMUNITY PANEL
  // ==========================================================
  const pCom = sectionCard("panel-community", "tab-panel hidden");
  const compCard = n("div", "card");
  compCard.append(n("h2", "", { id: "composerTitle" }));
  const compForm = n("form", "stack-form", { id: "postComposerForm" });
  const compRow = n("div", "form-grid-2");
  compRow.append(
    fieldGroup("lblPostType", selectEl("postTypeSelect", "field", [
      ["POST", "POST"],
      ["EVENT_HIGHLIGHT", "EVENT_HIGHLIGHT"],
      ["REEL", "REEL"],
      ["LIVE_CLASS", "LIVE_CLASS"]
    ])),
    fieldGroup("lblPostClass", input("postClassTag", "field", { type: "text", maxlength: "80" }))
  );
  compForm.append(
    compRow,
    fieldGroup("lblPostTitle", input("postTitleInput", "field", { type: "text", maxlength: "160", required: "required" })),
    fieldGroup("lblPostCaption", n("textarea", "field textarea", { id: "postCaptionInput", maxlength: "1500", required: "required" })),
    btn("publishPostBtn", "btn btn-primary", "", "submit")
  );
  compCard.append(compForm);

  const feedCard = n("div", "card");
  const feedHead = n("div", "section-head");
  feedHead.append(n("h2", "", { id: "communityFeedHeading" }), btn("undoHideBtn", "btn btn-outline btn-sm hidden", ""));
  feedCard.append(feedHead, n("div", "feed-stack", { id: "communityFeedList" }));
  pCom.append(compCard, feedCard);
  mainCol.append(pCom);

  // ==========================================================
  // 3. MUSHAF PANEL
  // ==========================================================
  const pMushaf = sectionCard("panel-mushaf", "tab-panel hidden");
  const mCard = n("div", "card");
  const mHead = n("div", "section-head");
  const mTitleBox = n("div");
  mTitleBox.append(n("h2", "", { id: "mushafHeading" }), n("small", "muted", { id: "mushafMetaLine" }));
  const mHeadActs = n("div", "inline-actions");
  mHeadActs.append(
    btn("mushafListenBtn", "action-chip", ""),
    btn("mushafStopBtn", "action-chip", "■"),
    btn("mushafFullscreenBtn", "btn btn-outline btn-sm", "⛶")
  );
  mHead.append(mTitleBox, mHeadActs);

  const mControls = n("div", "chip-bar");
  mControls.append(
    btn("riwayahHafsBtn", "action-chip active", ""),
    btn("riwayahWarshBtn", "action-chip", ""),
    btn("tajweedToggleBtn", "action-chip active", ""),
    btn("tajweedLegendBtn", "action-chip", ""),
    btn("mushafFontDown", "action-chip", "A-"),
    btn("mushafFontUp", "action-chip", "A+")
  );
  const mSearchRow = n("div", "form-grid-2");
  mSearchRow.append(
    input("surahSearchInput", "field", { type: "search" }),
    selectEl("surahSelect", "field", [])
  );
  mCard.append(
    mHead,
    mControls,
    n("div", "tajweed-legend hidden", { id: "tajweedLegendBox" }),
    mSearchRow,
    n("div", "mushaf-viewer", { id: "mushafViewer" })
  );
  pMushaf.append(mCard);
  mainCol.append(pMushaf);

  // ==========================================================
  // 4. CLASSES PANEL (Sub-tabs: Submissions | Teachers | Timetable | Hifz Logs | Attendance & Exams)
  // ==========================================================
  const pCls = sectionCard("panel-classes", "tab-panel hidden");
  const spNotice = divCard("studentPolicyNotice", "alert-box hidden");
  spNotice.setAttribute("role", "note");

  const clsSubBar = subTabBar("clsSubTabBar", "data-cls-tab", [
    ["clsTabSubs", "subs", true],
    ["clsTabTeachers", "teachers", false],
    ["clsTabSchedule", "schedule", false],
    ["clsTabLogs", "logs", false],
    ["clsTabExams", "exams", false]
  ]);

  // 4a. Submissions
  const clsPaneSubs = n("div", "subtab-pane", { id: "cls-pane-subs" });
  const sSubCard = n("div", "card");
  sSubCard.append(n("h2", "", { id: "studySubmitHeading" }));
  const sForm = n("form", "stack-form", { id: "studySubmitForm" });
  const sRow = n("div", "form-grid-2");
  sRow.append(
    fieldGroup("lblStudyCat", selectEl("studyCategorySelect", "field", [
      ["HIFZ", "HIFZ"],
      ["QURAN_READING", "QURAN_READING"],
      ["MURAJAAH", "MURAJAAH"],
      ["ASSIGNMENT", "ASSIGNMENT"]
    ])),
    fieldGroup("lblStudyClass", input("studyClassInput", "field", { type: "text", maxlength: "80", required: "required" }))
  );
  sForm.append(
    sRow,
    fieldGroup("lblStudyTopic", input("studyTopicInput", "field", { type: "text", maxlength: "160", required: "required" })),
    fieldGroup("lblStudyNotes", n("textarea", "field textarea", { id: "studyNotesInput", maxlength: "1500" })),
    btn("submitStudyBtn", "btn btn-primary", "", "submit")
  );
  sSubCard.append(sForm);
  const sListCard = n("div", "card");
  sListCard.append(n("h2", "", { id: "studyListHeading" }), n("div", "feed-stack", { id: "studySubmissionsList" }));
  clsPaneSubs.append(sSubCard, sListCard);

  // 4b. Teachers (Asatidhah)
  const clsPaneTeachers = n("div", "subtab-pane hidden", { id: "cls-pane-teachers" });
  const tCard = divCard("teacherManageCard", "card");
  tCard.append(n("h2", "", { id: "teacherManageHeading" }));
  const tForm = n("form", "stack-form", { id: "teacherAddForm" });
  const tR1 = n("div", "form-grid-2");
  tR1.append(
    fieldGroup("lblTeacherName", input("teacherNameInput", "field", { type: "text", maxlength: "120", required: "required" })),
    fieldGroup("lblTeacherPhone", input("teacherPhoneInput", "field", { type: "tel", maxlength: "30" }))
  );
  const tR2 = n("div", "form-grid-2");
  tR2.append(
    fieldGroup("lblTeacherEmail", input("teacherEmailInput", "field", { type: "email", maxlength: "150" })),
    fieldGroup("lblTeacherQual", input("teacherQualInput", "field", { type: "text", maxlength: "160" }))
  );
  tForm.append(
    tR1,
    tR2,
    fieldGroup("lblTeacherClasses", input("teacherClassesInput", "field", { type: "text", maxlength: "160" })),
    btn("teacherAddBtn", "btn btn-primary", "", "submit")
  );
  tCard.append(tForm);
  const tListCard = n("div", "card");
  tListCard.append(n("h2", "", { id: "teacherDirectoryHeading" }), n("div", "feed-stack", { id: "teacherDirectoryList" }));
  clsPaneTeachers.append(tCard, tListCard);

  // 4c. Classes & Timetable
  const clsPaneSched = n("div", "subtab-pane hidden", { id: "cls-pane-schedule" });
  const classAddCard = divCard("classAddCard", "card hidden");
  classAddCard.append(n("h2", "", { id: "classAddHeading" }));
  const classForm = n("form", "stack-form", { id: "classAddForm" });
  const cRow = n("div", "form-grid-2");
  cRow.append(
    fieldGroup("lblNewClassName", input("newClassNameInput", "field", { type: "text", maxlength: "100", required: "required" })),
    fieldGroup("lblNewClassLevel", input("newClassLevelInput", "field", { type: "text", maxlength: "80" }))
  );
  const cRow2 = n("div", "form-grid-2");
  cRow2.append(
    fieldGroup("lblNewClassTeacher", input("newClassTeacherInput", "field", { type: "text", maxlength: "120" })),
    fieldGroup("lblNewClassCap", input("newClassCapInput", "field", { type: "number", min: "1", value: "30" }))
  );
  classForm.append(cRow, cRow2, btn("classAddBtn", "btn btn-primary", "", "submit"));
  classAddCard.append(classForm);

  const lCard = n("div", "card");
  lCard.append(n("h2", "", { id: "syncedLessonsHeading" }), n("div", "feed-stack", { id: "syncedLessonsList" }));
  const ttCard = n("div", "card");
  ttCard.append(n("h2", "", { id: "timetableHeading" }), n("div", "feed-stack", { id: "timetableList" }));
  clsPaneSched.append(classAddCard, lCard, ttCard);

  // 4d. Hifz, Reading & Muraja'ah Logs
  const clsPaneLogs = n("div", "subtab-pane hidden", { id: "cls-pane-logs" });
  const logAddCard = divCard("hifzAddCard", "card hidden");
  logAddCard.append(n("h2", "", { id: "hifzAddHeading" }));
  const logForm = n("form", "stack-form", { id: "hifzAddForm" });
  const lR1 = n("div", "form-grid-2");
  lR1.append(
    fieldGroup("lblLogStudentCode", input("logStudentCodeInput", "field uppercase", { type: "text", maxlength: "32", required: "required" })),
    fieldGroup("lblLogStudentName", input("logStudentNameInput", "field", { type: "text", maxlength: "120", required: "required" }))
  );
  const lR2 = n("div", "form-grid-3");
  lR2.append(
    fieldGroup("lblLogSurah", input("logSurahInput", "field", { type: "text", maxlength: "100", required: "required" })),
    fieldGroup("lblLogAyahs", input("logAyahsInput", "field", { type: "text", maxlength: "60" })),
    fieldGroup("lblLogQuality", input("logQualityInput", "field", { type: "text", maxlength: "60" }))
  );
  logForm.append(lR1, lR2, btn("hifzAddBtn", "btn btn-primary", "", "submit"));
  logAddCard.append(logForm);

  const logsListCard = n("div", "card");
  logsListCard.append(n("h2", "", { id: "quranLogsHeading" }), n("div", "feed-stack", { id: "quranLogsList" }));
  clsPaneLogs.append(logAddCard, logsListCard);

  // 4e. Attendance & Exams
  const clsPaneExams = n("div", "subtab-pane hidden", { id: "cls-pane-exams" });
  const examAddCard = divCard("examAddCard", "card hidden");
  examAddCard.append(n("h2", "", { id: "examAddHeading" }));
  const examForm = n("form", "stack-form", { id: "examAddForm" });
  const eR1 = n("div", "form-grid-2");
  eR1.append(
    fieldGroup("lblExamTitle", input("examTitleInput", "field", { type: "text", maxlength: "120", required: "required" })),
    fieldGroup("lblExamClass", input("examClassInput", "field", { type: "text", maxlength: "80" }))
  );
  const eR2 = n("div", "form-grid-2");
  eR2.append(
    fieldGroup("lblExamDate", input("examDateInput", "field", { type: "date" })),
    fieldGroup("lblExamMax", input("examMaxInput", "field", { type: "number", min: "1", value: "100" }))
  );
  examForm.append(eR1, eR2, btn("examAddBtn", "btn btn-primary", "", "submit"));
  examAddCard.append(examForm);

  const attCard = n("div", "card");
  attCard.append(n("h2", "", { id: "attendanceHeading" }), n("div", "feed-stack", { id: "attendanceList" }));
  const exCard = n("div", "card");
  exCard.append(n("h2", "", { id: "examsHeading" }), n("div", "feed-stack", { id: "examsList" }));
  clsPaneExams.append(examAddCard, attCard, exCard);

  pCls.append(spNotice, clsSubBar, clsPaneSubs, clsPaneTeachers, clsPaneSched, clsPaneLogs, clsPaneExams);
  mainCol.append(pCls);

  // ==========================================================
  // 5. SCHOOL HUB PANEL (Full APK-Parity Modules!)
  // ==========================================================
  const pSchool = sectionCard("panel-school", "tab-panel hidden");
  const shSubBar = subTabBar("shSubTabBar", "data-sh-tab", [
    ["shTabStudents", "students", true],
    ["shTabNotices", "notices", false],
    ["shTabDocs", "docs", false],
    ["shTabInbox", "inbox", false],
    ["shTabConfig", "config", false]
  ]);

  // 5a. Students Directory (Owner ONLY may create over web; DIRECTOR/TEACHER/ADMIN strictly blocked)
  const shPaneStudents = n("div", "subtab-pane", { id: "sh-pane-students" });
  const shStudentPolicy = divCard("shStudentPolicyNotice", "alert-box hidden");
  const stAddCard = divCard("studentAddCard", "card hidden");
  stAddCard.append(n("h2", "", { id: "studentAddHeading" }));
  const stForm = n("form", "stack-form", { id: "studentAddForm" });
  const stR1 = n("div", "form-grid-3");
  stR1.append(
    fieldGroup("lblStCode", input("stCodeInput", "field uppercase", { type: "text", maxlength: "32", required: "required" })),
    fieldGroup("lblStName", input("stNameInput", "field", { type: "text", maxlength: "120", required: "required" })),
    fieldGroup("lblStGender", selectEl("stGenderSelect", "field", [["Male", "Male"], ["Female", "Female"]]))
  );
  const stR2 = n("div", "form-grid-3");
  stR2.append(
    fieldGroup("lblStLevel", input("stLevelInput", "field", { type: "text", maxlength: "80", required: "required" })),
    fieldGroup("lblStClass", input("stClassInput", "field", { type: "text", maxlength: "80" })),
    fieldGroup("lblStBranch", input("stBranchInput", "field", { type: "text", maxlength: "120", value: "Main Branch" }))
  );
  const stR3 = n("div", "form-grid-3");
  stR3.append(
    fieldGroup("lblStParent", input("stParentInput", "field", { type: "text", maxlength: "120" })),
    fieldGroup("lblStPhone", input("stPhoneInput", "field", { type: "tel", maxlength: "30" })),
    fieldGroup("lblStArrears", input("stArrearsInput", "field", { type: "number", min: "0", value: "0" }))
  );
  stForm.append(stR1, stR2, stR3, btn("studentAddBtn", "btn btn-gold", "", "submit"));
  stAddCard.append(stForm);

  const stListCard = n("div", "card");
  const stHead = n("div", "section-head");
  stHead.append(n("h2", "", { id: "studentsDirHeading" }), n("span", "gold-pill", { id: "studentsCountPill" }, "0"));
  stListCard.append(stHead, input("studentSearchInput", "field", { type: "search" }), n("div", "feed-stack", { id: "studentsDirList" }));
  shPaneStudents.append(shStudentPolicy, stAddCard, stListCard);

  // 5b. Announcements & Calendar Events
  const shPaneNotices = n("div", "subtab-pane hidden", { id: "sh-pane-notices" });
  const annAddCard = divCard("annAddCard", "card hidden");
  annAddCard.append(n("h2", "", { id: "annAddHeading" }));
  const annForm = n("form", "stack-form", { id: "annAddForm" });
  const aR1 = n("div", "form-grid-2");
  aR1.append(
    fieldGroup("lblAnnTitle", input("annTitleInput", "field", { type: "text", maxlength: "160", required: "required" })),
    fieldGroup("lblAnnCat", input("annCatInput", "field", { type: "text", maxlength: "60" }))
  );
  annForm.append(aR1, fieldGroup("lblAnnBody", n("textarea", "field textarea", { id: "annBodyInput", maxlength: "1500", required: "required" })), btn("annAddBtn", "btn btn-primary", "", "submit"));
  annAddCard.append(annForm);
  const annListCard = n("div", "card");
  annListCard.append(n("h2", "", { id: "announcementsHeading" }), n("div", "feed-stack", { id: "announcementsList" }));
  const evListCard = n("div", "card");
  evListCard.append(n("h2", "", { id: "calendarEventsHeading" }), n("div", "feed-stack", { id: "calendarEventsList" }));
  shPaneNotices.append(annAddCard, annListCard, evListCard);

  // 5c. School Library Documents
  const shPaneDocs = n("div", "subtab-pane hidden", { id: "sh-pane-docs" });
  const docAddCard = divCard("docAddCard", "card hidden");
  docAddCard.append(n("h2", "", { id: "docAddHeading" }));
  const docForm = n("form", "stack-form", { id: "docAddForm" });
  const dR1 = n("div", "form-grid-2");
  dR1.append(
    fieldGroup("lblDocTitle", input("docTitleInput", "field", { type: "text", maxlength: "160", required: "required" })),
    fieldGroup("lblDocCat", input("docCatInput", "field", { type: "text", maxlength: "80" }))
  );
  docForm.append(dR1, fieldGroup("lblDocBody", n("textarea", "field textarea", { id: "docBodyInput", maxlength: "3000", required: "required" })), btn("docAddBtn", "btn btn-primary", "", "submit"));
  docAddCard.append(docForm);
  const docListCard = n("div", "card");
  docListCard.append(n("h2", "", { id: "libraryDocsHeading" }), n("div", "feed-stack", { id: "libraryDocsList" }));
  shPaneDocs.append(docAddCard, docListCard);

  // 5d. Inbox / Forwarded Messages
  const shPaneInbox = n("div", "subtab-pane hidden", { id: "sh-pane-inbox" });
  const inboxCard = n("div", "card");
  inboxCard.append(n("h2", "", { id: "inboxHeading" }), n("div", "feed-stack", { id: "inboxMessagesList" }));
  shPaneInbox.append(inboxCard);

  // 5e. School Profile, Branches & Config
  const shPaneConfig = n("div", "subtab-pane hidden", { id: "sh-pane-config" });
  const cfgCard = divCard("schoolConfigCard", "card");
  cfgCard.append(n("h2", "", { id: "schoolConfigHeading" }));
  const cfgView = n("div", "profile-grid", { id: "schoolConfigSummary" });
  const cfgForm = n("form", "stack-form hidden", { id: "schoolConfigForm" });
  const cfgR1 = n("div", "form-grid-2");
  cfgR1.append(
    fieldGroup("lblCfgName", input("cfgNameInput", "field", { type: "text", maxlength: "160" })),
    fieldGroup("lblCfgMotto", input("cfgMottoInput", "field", { type: "text", maxlength: "200" }))
  );
  const cfgR2 = n("div", "form-grid-2");
  cfgR2.append(
    fieldGroup("lblCfgPhone", input("cfgPhoneInput", "field", { type: "tel", maxlength: "40" })),
    fieldGroup("lblCfgYear", input("cfgYearInput", "field", { type: "text", maxlength: "40" }))
  );
  const cfgR3 = n("div", "form-grid-2");
  cfgR3.append(
    fieldGroup("lblCfgBank", input("cfgBankInput", "field", { type: "text", maxlength: "100" })),
    fieldGroup("lblCfgAcct", input("cfgAcctInput", "field", { type: "text", maxlength: "40" }))
  );
  cfgForm.append(
    cfgR1,
    cfgR2,
    fieldGroup("lblCfgAddress", input("cfgAddressInput", "field", { type: "text", maxlength: "240" })),
    cfgR3,
    btn("saveSchoolCfgBtn", "btn btn-gold", "", "submit")
  );
  cfgCard.append(cfgView, cfgForm);

  const brCard = n("div", "card");
  brCard.append(n("h2", "", { id: "branchesHeading" }), n("div", "feed-stack", { id: "branchesList" }));
  shPaneConfig.append(cfgCard, brCard);

  pSchool.append(shSubBar, shPaneStudents, shPaneNotices, shPaneDocs, shPaneInbox, shPaneConfig);
  mainCol.append(pSchool);

  // ==========================================================
  // 5b. CREATE CERTIFICATE STUDIO (SUPER_ADMIN & DIRECTOR ONLY)
  // ==========================================================
  const pCerts = sectionCard("panel-certs", "tab-panel hidden");
  const certRestrict = divCard("certRestrictedNotice", "alert-box error hidden");
  certRestrict.setAttribute("role", "alert");

  const certStudioWrap = n("div", "cert-studio-grid", { id: "certStudioWrap" });

  // Left Column: Certificate Form
  const certFormCard = n("div", "card");
  certFormCard.append(n("h2", "", { id: "certHeading" }), n("p", "muted", { id: "certOnlyNote" }));
  const certForm = n("form", "stack-form", { id: "certStudioForm" });
  const certRow1 = n("div", "form-grid-2");
  certRow1.append(
    fieldGroup("lblCertStudentName", input("certStudentNameInput", "field", { type: "text", maxlength: "120", required: "required" })),
    fieldGroup("lblCertStudentCode", input("certStudentCodeInput", "field uppercase", { type: "text", maxlength: "40", required: "required" }))
  );
  const certRow2 = n("div", "form-grid-2");
  certRow2.append(
    fieldGroup("lblCertTitle", input("certTitleInput", "field", { type: "text", maxlength: "160", required: "required", value: "Certificate of Excellence" })),
    fieldGroup("lblCertCourse", input("certCourseInput", "field", { type: "text", maxlength: "160", value: "Tahfiz & Islamic Studies" }))
  );
  const certRow3 = n("div", "form-grid-2");
  certRow3.append(
    fieldGroup("lblCertGrade", input("certGradeInput", "field", { type: "text", maxlength: "80", value: "Mumtaz (Excellent)" })),
    fieldGroup("lblCertBranch", input("certBranchInput", "field", { type: "text", maxlength: "120", value: "Main Branch" }))
  );
  const certRow4 = n("div", "form-grid-2");
  certRow4.append(
    fieldGroup("lblCertDate", input("certDateInput", "field", { type: "date" })),
    fieldGroup("lblCertHijri", input("certHijriInput", "field", { type: "text", maxlength: "60", placeholder: "1448 AH" }))
  );
  const certRow5 = n("div", "form-grid-2");
  certRow5.append(
    fieldGroup("lblCertSignLeft", input("certSignLeftInput", "field", { type: "text", maxlength: "120", value: "Director" })),
    fieldGroup("lblCertSignRight", input("certSignRightInput", "field", { type: "text", maxlength: "120", value: "@Darul Hikam 01" }))
  );
  const certFormActs = n("div", "inline-actions");
  certFormActs.append(
    btn("certSaveBtn", "btn btn-gold", "", "submit"),
    btn("certCancelEditBtn", "btn btn-outline hidden", "")
  );
  certForm.append(
    certRow1,
    certRow2,
    certRow3,
    certRow4,
    fieldGroup("lblCertAchievement", n("textarea", "field textarea", { id: "certAchievementInput", maxlength: "1200", required: "required" })),
    certRow5,
    certFormActs
  );
  certFormCard.append(certForm);

  // Right Column: Live Ornamental Preview (DH 01 Emerald / Gold / Cream / White + watermark)
  const certPreviewCard = n("div", "card");
  const certPrevHead = n("div", "section-head");
  certPrevHead.append(
    n("h2", "", { id: "certPreviewTitle" }),
    btn("certPreviewPrintBtn", "btn btn-primary btn-sm", "")
  );
  const certFrame = n("div", "cert-frame", { id: "certLivePreview" });
  certFrame.append(n("img", "cert-watermark", { src: "./icons/logo.png", alt: "", "aria-hidden": "true" }));
  const certContent = n("div", "cert-content");
  const certCrestRow = n("div", "cert-crest-row");
  const certOrgBlock = n("div", "cert-org-block");
  certOrgBlock.append(n("strong", "", {}, "DARUL HIKAM 01"), n("small", "", {}, "Knowledge Is Light • @Darul Hikam 01"));
  certCrestRow.append(
    n("img", "cert-crest-logo", { src: "./icons/logo.png", alt: "Darul Hikam 01" }),
    certOrgBlock,
    n("span", "cert-no-pill", { id: "certPrevNumber" }, "DH-CERT-001")
  );
  const certMetaCols = n("div", "cert-meta-cols");
  [
    ["certPrevCourseLbl", "certPrevCourse", "Tahfiz"],
    ["certPrevGradeLbl", "certPrevGrade", "Mumtaz"],
    ["certPrevBranchLbl", "certPrevBranch", "Main Branch"],
    ["certPrevDateLbl", "certPrevDate", "2026-12-28"]
  ].forEach(([lId, vId, fallback]) => {
    const cell = n("div", "cert-meta-cell");
    cell.append(n("small", "", { id: lId }), n("strong", "", { id: vId }, fallback));
    certMetaCols.append(cell);
  });
  const certSigs = n("div", "cert-sigs");
  const sigLeft = n("div", "cert-sig-block");
  sigLeft.append(n("div", "cert-sig-line"), n("strong", "", { id: "certPrevSignLeft" }, "Director"), n("small", "", { id: "certPrevSignLeftRole" }));
  const sigRight = n("div", "cert-sig-block");
  sigRight.append(n("div", "cert-sig-line"), n("strong", "", { id: "certPrevSignRight" }, "@Darul Hikam 01"), n("small", "", { id: "certPrevSignRightRole" }));
  certSigs.append(sigLeft, n("div", "cert-seal-badge", {}, "DH 01"), sigRight);

  certContent.append(
    certCrestRow,
    n("h3", "cert-heading", { id: "certPrevTitle" }, "Certificate of Excellence"),
    n("div", "cert-recipient-name", { id: "certPrevStudent" }, "Student Name"),
    n("small", "muted", { id: "certPrevCode" }, "DH-ST-001"),
    n("p", "cert-body-copy", { id: "certPrevBody" }, "For exemplary dedication, character, and mastery in Quranic and Islamic Studies."),
    certMetaCols,
    n("small", "muted", { id: "certPrevHijri" }, ""),
    certSigs
  );
  certFrame.append(certContent);
  certPreviewCard.append(certPrevHead, certFrame);

  certStudioWrap.append(certFormCard, certPreviewCard);

  const certListCard = n("div", "card");
  certListCard.append(n("h2", "", { id: "certListHeading" }), n("div", "feed-stack", { id: "certificatesList" }));

  pCerts.append(certRestrict, certStudioWrap, certListCard);
  mainCol.append(pCerts);

  // ==========================================================
  // 6. QUIZ PANEL
  // ==========================================================
  const pQuiz = sectionCard("panel-quiz", "tab-panel hidden");
  const qCard = n("div", "card quiz-card");
  const qHead = n("div", "section-head");
  qHead.append(n("h2", "", { id: "quizHeading" }), n("span", "gold-pill", { id: "quizBestPill" }));
  qCard.append(qHead, n("div", "stack-form", { id: "quizArea" }));
  pQuiz.append(qCard);
  mainCol.append(pQuiz);

  // ==========================================================
  // 7. FEES PANEL
  // ==========================================================
  const pFees = sectionCard("panel-fees", "tab-panel hidden");
  const fAddCard = divCard("feeAddCard", "card hidden");
  fAddCard.append(n("h2", "", { id: "feeAddHeading" }));
  const fForm = n("form", "stack-form", { id: "feeAddForm" });
  const fRow1 = n("div", "form-grid-2");
  fRow1.append(
    fieldGroup("lblFeeStCode", input("feeStudentCode", "field uppercase", { type: "text", required: "required" })),
    fieldGroup("lblFeeStName", input("feeStudentName", "field", { type: "text", required: "required" }))
  );
  const fRow2 = n("div", "form-grid-3");
  fRow2.append(
    fieldGroup("lblFeeType", selectEl("feeTypeSelect", "field", [
      ["MONTHLY", "MONTHLY"],
      ["ADMISSION", "ADMISSION"],
      ["WALIMA_SAUKA", "WALIMA_SAUKA"],
      ["ANNUAL", "ANNUAL"],
      ["KHATMUL", "KHATMUL"],
      ["ARREARS", "ARREARS"]
    ])),
    fieldGroup("lblFeeAmt", input("feeAmountInput", "field", { type: "number", min: "0", required: "required" })),
    fieldGroup("lblFeePeriod", input("feePeriodInput", "field", { type: "text", required: "required" }))
  );
  fForm.append(fRow1, fRow2, btn("feeAddBtn", "btn btn-primary", "", "submit"));
  fAddCard.append(fForm);

  const fListCard = n("div", "card");
  const fHead = n("div", "section-head");
  fHead.append(n("h2", "", { id: "feesHeading" }), n("strong", "gold-pill", { id: "feesTotalPill" }, "₦0"));
  fListCard.append(fHead, input("feeSearchInput", "field", { type: "search" }), n("div", "feed-stack", { id: "feesList" }));
  pFees.append(fAddCard, fListCard);
  mainCol.append(pFees);

  // ==========================================================
  // 8. SETTINGS & ORGANIZED OWNER COMMAND CENTER
  // ==========================================================
  const pSet = sectionCard("panel-settings", "tab-panel hidden");

  const profCard = n("div", "card");
  const profActs = n("div", "inline-actions");
  profActs.append(
    btn("changePhotoBtn", "btn btn-outline", ""),
    btn("settingsFullscreenBtn", "btn btn-primary", ""),
    btn("settingsLogoutBtn", "btn btn-danger", "")
  );
  profCard.append(n("h2", "", { id: "profileHeading" }), n("div", "profile-grid", { id: "profileDetails" }), profActs);

  const togCard = n("div", "card");
  const togList = n("div", "toggle-list");
  const fontRow = n("label", "switch-row");
  fontRow.append(
    n("span", "switch-title", { id: "fontScaleLabel" }),
    input("fontScaleSlider", "range-slider", { type: "range", min: "0.85", max: "1.25", step: "0.05", value: "1" })
  );
  togList.append(
    toggleRow("modernUiLabel", "toggleModernUi", true),
    toggleRow("masterToggleLabel", "toggleMaster", true),
    toggleRow("darkModeLabel", "toggleDarkMode", false),
    toggleRow("quietHoursLabel", "toggleQuietHours", false),
    toggleRow("lowDataLabel", "toggleLowData", false),
    toggleRow("autoPlayLabel", "toggleAutoPlay", true),
    fontRow
  );
  togCard.append(n("h2", "", { id: "settingsTogglesHeading" }), togList, btn("testTtsBtn", "btn btn-outline btn-sm", ""));

  const savedCard = n("div", "card");
  savedCard.append(n("h2", "", { id: "savedItemsHeading" }), n("div", "feed-stack", { id: "savedItemsList" }));

  // Owner Command (@Darul Hikam 01 ONLY — Clean Segmented Sub-Tabs!)
  const ownerCard = divCard("ownerCommandCard", "card owner-card hidden");
  const oHead = n("div", "section-head");
  oHead.append(n("h2", "", { id: "ownerHeading" }), n("span", "gold-pill", { id: "ownerRoleBadge" }));

  const owSubBar = subTabBar("ownerSubTabBar", "data-ow-tab", [
    ["owTabOverview", "overview", true],
    ["owTabUsers", "users", false],
    ["owTabRevoked", "revoked", false],
    ["owTabDevices", "devices", false],
    ["owTabConfig", "config", false],
    ["owTabReleases", "releases", false]
  ]);

  // 8a. Owner Overview
  const owOverview = n("div", "subtab-pane", { id: "ow-pane-overview" });
  const owStats = n("div", "kpi-grid");
  [
    ["owKpiUsersLbl", "owKpiUsersVal"],
    ["owKpiRevokedLbl", "owKpiRevokedVal"],
    ["owKpiDevLbl", "owKpiDevVal"],
    ["owKpiStudentsLbl", "owKpiStudentsVal"]
  ].forEach(([lId, vId]) => {
    const k = n("div", "kpi-card");
    k.append(n("small", "", { id: lId }), n("strong", "", { id: vId }, "0"));
    owStats.append(k);
  });
  const owQuickActs = n("div", "inline-actions");
  owQuickActs.append(
    btn("restoreDirectorBtn", "btn btn-gold", ""),
    btn("exportBackupBtn", "btn btn-outline", "")
  );
  owOverview.append(n("p", "muted", { id: "ownerWarning" }), owStats, owQuickActs);

  // 8b. Owner Users & Account Issuance
  const owUsers = n("div", "subtab-pane hidden", { id: "ow-pane-users" });
  const oIssueBox = n("div", "sub-card");
  oIssueBox.append(n("h3", "", { id: "ownerIssueHeading" }), n("p", "muted", { id: "ownerPermsNote" }));
  const oIssueForm = n("form", "stack-form", { id: "ownerIssueForm" });
  const oR1 = n("div", "form-grid-2");
  oR1.append(
    fieldGroup("lblOwName", input("ownerUserNameInput", "field", { type: "text", required: "required" })),
    fieldGroup("lblOwRole", selectEl("ownerUserRoleSelect", "field", [
      ["DIRECTOR", "DIRECTOR"],
      ["MANAGER", "MANAGER"],
      ["ADMIN", "ADMIN"],
      ["ACADEMIC_MANAGER", "ACADEMIC_MANAGER"],
      ["ACCOUNTANT", "ACCOUNTANT"],
      ["REGISTRAR", "REGISTRAR"],
      ["TEACHER", "TEACHER"],
      ["PARENT", "PARENT"],
      ["GUARDIAN", "GUARDIAN"],
      ["STUDENT", "STUDENT"]
    ]))
  );
  const oR2 = n("div", "form-grid-2");
  oR2.append(
    fieldGroup("lblOwEmail", input("ownerUserEmailInput", "field", { type: "email", required: "required" })),
    fieldGroup("lblOwClass", input("ownerUserClassInput", "field", { type: "text" }))
  );
  const oR3 = n("div", "input-with-btn");
  oR3.append(
    fieldGroup("lblOwId", input("ownerSchoolIdInput", "field uppercase", { type: "text", required: "required" })),
    btn("genSchoolIdBtn", "btn btn-outline btn-sm", "")
  );
  const oR4 = n("div", "input-with-btn");
  oR4.append(
    fieldGroup("lblOwPw", input("ownerPasswordInput", "field", { type: "text", required: "required", minlength: "6" })),
    btn("genPasswordBtn", "btn btn-outline btn-sm", "")
  );
  const oPermsWrap = n("div", "perms-section");
  oPermsWrap.append(
    n("small", "field-label", { id: "ownerPermsCheckHeading" }),
    n("div", "perms-grid", { id: "ownerPermsCheckboxes" })
  );
  oIssueForm.append(
    oR1, oR2, oR3, oR4, oPermsWrap,
    btn("ownerIssueSubmitBtn", "btn btn-gold", "", "submit")
  );
  oIssueBox.append(oIssueForm, n("div", "alert-box hidden", { id: "ownerIssuedResult" }));

  const oRelBox = n("div", "sub-card");
  oRelBox.append(n("h3", "", { id: "ownerReleaseHeading" }));
  const oRelGrid = n("div", "form-grid-2");
  oRelGrid.append(
    fieldGroup("lblRelId", input("releaseSchoolIdInput", "field uppercase", { type: "text" })),
    fieldGroup("lblRelOldEmail", input("releaseOldEmailInput", "field", { type: "email" }))
  );
  oRelBox.append(oRelGrid, btn("ownerReleaseIdBtn", "btn btn-outline btn-sm", ""));

  const oDirBox = n("div", "sub-card");
  const oDirHead = n("div", "section-head");
  oDirHead.append(n("h3", "", { id: "ownerUsersHeading" }), n("span", "gold-pill", { id: "ownerDirCountPill" }, "0"));
  oDirBox.append(oDirHead, input("ownerDirSearchInput", "field", { type: "search" }), n("div", "feed-stack", { id: "ownerDirectoryList" }));
  owUsers.append(oDirBox, oIssueBox, oRelBox);

  // 8c. Owner Revoked Registry (Searchable + Grouped Filter Pills + Pagination!)
  const owRevoked = n("div", "subtab-pane hidden", { id: "ow-pane-revoked" });
  const oRevBox = n("div", "sub-card");
  oRevBox.append(n("h3", "", { id: "ownerRevokeHeading" }));
  const oRevForm = n("form", "stack-form", { id: "ownerRevokeForm" });
  const oRevRow = n("div", "form-grid-3");
  oRevRow.append(
    fieldGroup("lblRevEmail", input("revokeEmailInput", "field", { type: "email" })),
    fieldGroup("lblRevId", input("revokeIdInput", "field uppercase", { type: "text" })),
    fieldGroup("lblRevDevice", input("revokeDeviceInput", "field", { type: "text" }))
  );
  const oRevActs = n("div", "inline-actions");
  oRevActs.append(btn("ownerBlockBtn", "btn btn-danger", ""), btn("ownerUnblockBtn", "btn btn-primary", ""));
  oRevForm.append(oRevRow, oRevActs);
  oRevBox.append(oRevForm);

  const oRevListBox = n("div", "sub-card");
  const oRevHead = n("div", "section-head");
  oRevHead.append(n("h3", "", { id: "ownerRevokedHeading" }), n("span", "gold-pill", { id: "ownerRevCountPill" }, "0"));
  const revFilterBar = n("div", "chip-bar", { id: "revFilterBar" });
  [
    ["revFilterAll", "all", true],
    ["revFilterEmails", "email", false],
    ["revFilterIds", "schoolId", false],
    ["revFilterDevices", "deviceId", false],
    ["revFilterUsers", "userId", false]
  ].forEach(([id, kind, active]) => {
    revFilterBar.append(btn(id, `action-chip${active ? " active" : ""}`, "", "button", { "data-rev-filter": kind }));
  });
  oRevListBox.append(
    oRevHead,
    revFilterBar,
    input("ownerRevSearchInput", "field", { type: "search" }),
    n("div", "feed-stack", { id: "ownerRevokedList" }),
    btn("ownerRevShowMoreBtn", "btn btn-outline btn-sm hidden", "")
  );
  owRevoked.append(oRevBox, oRevListBox);

  // 8d. Owner Device Requests
  const owDevices = n("div", "subtab-pane hidden", { id: "ow-pane-devices" });
  const oDevBox = n("div", "sub-card");
  oDevBox.append(n("h3", "", { id: "ownerDeviceReqHeading" }), n("div", "feed-stack", { id: "ownerDeviceReqList" }));
  owDevices.append(oDevBox);

  // 8e. Owner Live Remote Config & Quiz Publisher
  const owConfig = n("div", "subtab-pane hidden", { id: "ow-pane-config" });
  const oCfgBox = n("div", "sub-card");
  oCfgBox.append(n("h3", "", { id: "ownerRemoteHeading" }));
  const oRemoteForm = n("form", "stack-form", { id: "ownerRemoteForm" });
  const oFlagsGrid = n("div", "toggle-list");
  oFlagsGrid.append(
    toggleRow("rfCommunityLbl", "rfCommunity", true),
    toggleRow("rfMushafLbl", "rfMushaf", true),
    toggleRow("rfClassesLbl", "rfClasses", true),
    toggleRow("rfQuizLbl", "rfQuiz", true),
    toggleRow("rfFeesLbl", "rfFees", true),
    toggleRow("rfBrowserLbl", "rfBrowser", true),
    toggleRow("rfAssistantLbl", "rfAssistant", true)
  );
  const oRemoteActs = n("div", "inline-actions");
  oRemoteActs.append(
    btn("saveRemoteConfigBtn", "btn btn-gold", "", "submit"),
    btn("clearRemoteAnnBtn", "btn btn-outline", "")
  );
  const spWrap = n("div", "sub-card");
  spWrap.append(
    n("h4", "", { id: "spHeading" }),
    toggleRow("spEnforceWebLbl", "spEnforceWeb", true),
    toggleRow("spEnforceApkLbl", "spEnforceApk", true),
    toggleRow("spAllowDirectorLbl", "spAllowDirector", true)
  );
  oRemoteForm.append(
    oFlagsGrid,
    spWrap,
    fieldGroup("lblRfReminder", input("rfReminderInput", "field", { type: "text", maxlength: "300" })),
    fieldGroup("lblRfAnn", input("rfAnnouncementInput", "field", { type: "text", maxlength: "400" })),
    oRemoteActs
  );
  oCfgBox.append(oRemoteForm);

  const oQuizBox = n("div", "sub-card");
  const oRemoteQuizForm = n("form", "stack-form", { id: "ownerRemoteQuizForm" });
  const oQOpts1 = n("div", "form-grid-2");
  oQOpts1.append(
    input("rqOpt1", "field", { type: "text", required: "required" }),
    input("rqOpt2", "field", { type: "text", required: "required" })
  );
  const oQOpts2 = n("div", "form-grid-2");
  oQOpts2.append(
    input("rqOpt3", "field", { type: "text", required: "required" }),
    input("rqOpt4", "field", { type: "text", required: "required" })
  );
  const oQAnsRow = n("div", "form-grid-2");
  oQAnsRow.append(
    fieldGroup("lblRqAns", selectEl("rqAnswerIdx", "field", [["0", "1"], ["1", "2"], ["2", "3"], ["3", "4"]])),
    fieldGroup("lblRqExplain", input("rqExplainInput", "field", { type: "text", maxlength: "300" }))
  );
  oRemoteQuizForm.append(
    n("h3", "", { id: "remoteQuizHeading" }),
    fieldGroup("lblRqQuestion", input("rqQuestionInput", "field", { type: "text", required: "required", maxlength: "300" })),
    oQOpts1,
    oQOpts2,
    oQAnsRow,
    btn("rqAddBtn", "btn btn-primary", "", "submit")
  );
  oQuizBox.append(oRemoteQuizForm);
  owConfig.append(oCfgBox, oQuizBox);

  // 8f. Owner Releases Banner Publisher (EVERY input cleanly labeled!)
  const owReleases = n("div", "subtab-pane hidden", { id: "ow-pane-releases" });
  const oAppRelBox = n("div", "sub-card");
  oAppRelBox.append(n("h3", "", { id: "ownerReleaseHeadingApp" }));
  const oAppRelForm = n("form", "stack-form", { id: "ownerReleaseForm" });
  const oAppRelRow = n("div", "form-grid-3");
  oAppRelRow.append(
    fieldGroup("lblRelVerCode", input("relVerCode", "field", { type: "number", min: "1", value: "34", required: "required" })),
    fieldGroup("lblRelVerName", input("relVerName", "field", { type: "text", value: "34.0", required: "required" })),
    fieldGroup("lblRelMinCode", input("relMinCode", "field", { type: "number", min: "0", value: "0" }))
  );
  oAppRelForm.append(
    oAppRelRow,
    fieldGroup("lblRelUrl", input("relUrlInput", "field", { type: "url", placeholder: "https://" })),
    toggleRow("relMandatoryLbl", "relMandatory", false),
    btn("publishReleaseBtn", "btn btn-gold", "", "submit")
  );
  oAppRelBox.append(oAppRelForm);
  owReleases.append(oAppRelBox);

  ownerCard.append(oHead, owSubBar, owOverview, owUsers, owRevoked, owDevices, owConfig, owReleases);
  pSet.append(profCard, togCard, savedCard, ownerCard);
  mainCol.append(pSet);

  ws.append(rail, drawerBackdrop, listPane, mainCol);
  frag.append(ws);

  // ---------- MODALS ----------
  const bModal = n("div", "fullscreen-modal hidden", { id: "browserModal", role: "dialog", "aria-modal": "true" });
  const bTop = n("div", "modal-topbar");
  const bActs = n("div", "inline-actions");
  bActs.append(
    n("a", "btn btn-gold btn-sm", { id: "openExternalChromeLink", href: "https://quran.com", target: "_blank", rel: "noopener" }),
    btn("closeBrowserBtn", "btn btn-outline-light btn-sm", "")
  );
  bTop.append(n("strong", "", { id: "browserTitle" }), bActs);
  const bTool = n("div", "browser-toolbar");
  bTool.append(
    input("browserUrlInput", "field", { type: "url", value: "https://quran.com" }),
    btn("browserGoBtn", "btn btn-primary btn-sm", ""),
    n("button", "action-chip", { id: "bmQuranBtn", type: "button", "data-bm": "https://quran.com" }),
    n("button", "action-chip", { id: "bmHadithBtn", type: "button", "data-bm": "https://sunnah.com" })
  );
  bModal.append(bTop, bTool, n("iframe", "browser-frame", { id: "browserIframe", sandbox: "allow-scripts allow-same-origin allow-forms allow-popups", title: "DH 01" }));
  frag.append(bModal);

  const aModal = n("div", "fullscreen-modal hidden", { id: "assistantModal", role: "dialog", "aria-modal": "true" });
  const aTop = n("div", "modal-topbar");
  aTop.append(n("strong", "", { id: "assistantTitle" }), btn("closeAssistantBtn", "btn btn-outline-light btn-sm", ""));
  const aForm = n("form", "chat-input-bar", { id: "assistantForm" });
  aForm.append(btn("assistantVoiceBtn", "icon-btn-dark", "🎤"), input("assistantInput", "field", { type: "text" }), btn("assistantSendBtn", "btn btn-gold btn-sm", "", "submit"));
  aModal.append(aTop, n("div", "chat-messages", { id: "assistantMessages" }), aForm);
  frag.append(aModal);

  const cModal = n("div", "modal-backdrop hidden", { id: "commentsModal", role: "dialog", "aria-modal": "true" });
  const cCard = n("div", "modal-card");
  const cHead = n("div", "section-head");
  cHead.append(n("h2", "", { id: "commentsTitle" }), btn("closeCommentsBtn", "icon-btn-dark", "✕"));
  const cForm = n("form", "inline-actions", { id: "commentForm" });
  cForm.append(input("commentInput", "field", { type: "text", required: "required", maxlength: "400" }), btn("sendCommentBtn", "btn btn-primary btn-sm", "", "submit"));
  cCard.append(cHead, n("div", "scroll-list", { id: "commentsList" }), cForm);
  cModal.append(cCard);
  frag.append(cModal);

  const fwModal = n("div", "modal-backdrop hidden", { id: "forwardModal", role: "dialog", "aria-modal": "true" });
  const fwCard = n("div", "modal-card");
  const fwHead = n("div", "section-head");
  fwHead.append(n("h2", "", { id: "forwardTitle" }), btn("closeForwardBtn", "icon-btn-dark", "✕"));
  fwCard.append(fwHead, input("forwardSearchInput", "field", { type: "search" }), n("div", "scroll-list", { id: "forwardRecipientsList" }));
  fwModal.append(fwCard);
  frag.append(fwModal);

  const iosModal = n("div", "modal-backdrop hidden", { id: "iosModal", role: "dialog", "aria-modal": "true" });
  const iosCard = n("div", "modal-card");
  const ol = n("ol");
  ol.append(n("li", "", { id: "iosStep1" }), n("li", "", { id: "iosStep2" }), n("li", "", { id: "iosStep3" }));
  iosCard.append(n("h2", "", { id: "iosTitle" }), ol, btn("closeIosBtn", "btn btn-primary", ""));
  iosModal.append(iosCard);
  frag.append(iosModal);

  const stActModal = n("div", "modal-backdrop hidden", { id: "studentActionModal", role: "dialog", "aria-modal": "true" });
  const stActCard = n("div", "modal-card");
  const stActHead = n("div", "section-head");
  stActHead.append(n("h2", "", { id: "stActionTitle" }), btn("closeStActionBtn", "icon-btn-dark", "✕"));
  const stActForm = n("form", "stack-form", { id: "stActionForm" });
  const stActBtns = n("div", "inline-actions");
  stActBtns.append(
    btn("stActionConfirmBtn", "btn btn-gold", "", "submit"),
    btn("stActionCancelBtn", "btn btn-outline", "")
  );
  stActForm.append(
    n("p", "muted", { id: "stActionTarget" }),
    input("stActionValueInput", "field", { type: "text", maxlength: "120" }),
    input("stActionReasonInput", "field", { type: "text", maxlength: "300" }),
    stActBtns
  );
  stActCard.append(stActHead, stActForm);
  stActModal.append(stActCard);
  frag.append(stActModal);

  return frag;
}
