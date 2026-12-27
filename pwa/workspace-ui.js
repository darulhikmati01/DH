// Post-Auth Workspace DOM Builder (ZERO innerHTML — dynamically mounted ONLY after auth + device + photo pass)
// Ensures literal zero exposure of Ajujuwa, Mushaf, Al'umma, Fees, Install Banner, APK link, or Owner Command before login.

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

function sectionCard(id, className = "card") {
  return n("section", className, { id });
}

function divCard(id, className = "card") {
  return n("div", className, { id });
}

function toggleRow(spanId, inputId, checked = false) {
  const lbl = n("label", "toggle-row");
  lbl.append(
    n("span", "", { id: spanId }),
    input(inputId, "", { type: "checkbox", ...(checked ? { checked: "checked" } : {}) })
  );
  return lbl;
}

export function buildAuthenticatedWorkspaceDom(defaultApkUrl) {
  const frag = document.createDocumentFragment();

  // Install Banner (post-login ONLY!)
  const installBanner = n("section", "install-banner hidden", { id: "installBanner", role: "region" });
  const installCopy = n("div", "install-copy");
  installCopy.append(n("strong", "", { id: "installTitle" }), n("span", "", { id: "installDesc" }));
  const installActions = n("div", "top-actions");
  installActions.append(
    btn("installBtn", "btn btn-primary btn-sm", ""),
    n("a", "btn btn-gold btn-sm", { id: "downloadApkBtn", href: defaultApkUrl, target: "_blank", rel: "noopener" }),
    btn("dismissInstallBtn", "btn btn-outline btn-sm", "")
  );
  installBanner.append(installCopy, installActions);
  frag.append(installBanner);

  // Release Update Banner (post-login ONLY!)
  const releaseBanner = n("section", "update-banner hidden", { id: "releaseBanner", role: "status" });
  const releaseCopy = n("div", "install-copy");
  releaseCopy.append(n("strong", "", { id: "releaseBannerTitle" }), n("span", "", { id: "releaseBannerBody" }));
  const releaseActions = n("div", "top-actions");
  releaseActions.append(
    n("a", "btn btn-gold btn-sm", { id: "releaseBannerBtn", href: defaultApkUrl, target: "_blank", rel: "noopener" }),
    btn("releaseBannerDismissBtn", "btn btn-outline btn-sm", "")
  );
  releaseBanner.append(releaseCopy, releaseActions);
  frag.append(releaseBanner);

  // Workspace Wrapper
  const ws = n("div", "", { id: "appWorkspace" });

  // Session Bar
  const sessionBar = n("section", "session-bar");
  const sessionIdentity = n("div", "session-identity");
  sessionIdentity.append(
    n("img", "avatar-img hidden", { id: "sessionAvatarImg", alt: "" }),
    n("div", "avatar-circle", { id: "sessionAvatar" }, "DH")
  );
  const sessionText = n("div", "session-text");
  sessionText.append(n("strong", "", { id: "sessionName" }), n("small", "", { id: "sessionMeta" }));
  sessionIdentity.append(sessionText);
  const sessionActions = n("div", "session-actions");
  sessionActions.append(
    n("span", "live-pill", { id: "liveSyncPill" }),
    btn("openBrowserBtn", "btn btn-outline btn-sm", ""),
    btn("openAssistantBtn", "btn btn-gold btn-sm", ""),
    btn("workspaceFullscreenBtn", "btn btn-outline btn-sm", "⛶", "button", { "aria-label": "Fullscreen" })
  );
  sessionBar.append(sessionIdentity, sessionActions);
  ws.append(sessionBar);

  // Tabs
  const tabBar = n("nav", "tab-bar", { role: "tablist" });
  [
    ["tabHome", "home", true],
    ["tabCommunity", "community", false],
    ["tabMushaf", "mushaf", false],
    ["tabClasses", "classes", false],
    ["tabQuiz", "quiz", false],
    ["tabFees", "fees", false],
    ["tabSettings", "settings", false]
  ].forEach(([id, tab, active]) => {
    tabBar.append(btn(id, `tab-btn${active ? " active" : ""}`, "", "button", { role: "tab", "data-tab": tab }));
  });
  ws.append(tabBar);

  // HOME PANEL
  const pHome = sectionCard("panel-home", "tab-panel");
  const remCard = divCard("", "card reminder-card");
  const remHead = n("div", "section-head");
  remHead.append(n("h2", "", { id: "dailyReminderTitle" }), btn("speakReminderBtn", "action-chip", ""));
  remCard.append(remHead, n("p", "", { id: "dailyReminderBody" }));
  const kpiGrid = n("div", "kpi-grid");
  [
    ["kpiPostsLabel", "kpiPostsCount"],
    ["kpiSubsLabel", "kpiSubsCount"],
    ["kpiFeesLabel", "kpiFeesTotal"],
    ["kpiSavedLabel", "kpiSavedCount"]
  ].forEach(([lblId, valId]) => {
    const k = n("div", "kpi-card");
    k.append(n("small", "", { id: lblId }), n("strong", "", { id: valId }, "0"));
    kpiGrid.append(k);
  });
  const quickCard = n("div", "card");
  quickCard.append(n("h2", "", { id: "homeQuickHeading" }));
  const quickGrid = n("div", "quick-grid");
  [
    ["mushaf", "hqMushaf", "hqMushafSub"],
    ["classes", "hqClasses", "hqClassesSub"],
    ["quiz", "hqQuiz", "hqQuizSub"],
    ["fees", "hqFees", "hqFeesSub"]
  ].forEach(([tab, tId, sId]) => {
    const tile = n("button", "quick-tile", { type: "button", "data-open-tab": tab });
    tile.append(n("strong", "", { id: tId }), n("small", "", { id: sId }));
    quickGrid.append(tile);
  });
  quickCard.append(quickGrid);
  const homeFeedCard = n("div", "card");
  homeFeedCard.append(n("h2", "", { id: "homeUpdatesTitle" }), n("div", "", { id: "homeFeedList" }));
  const pinnedCard = divCard("remotePinnedCard", "card reminder-card hidden");
  pinnedCard.append(n("h2", "", { id: "remotePinnedTitle" }), n("p", "", { id: "remotePinnedBody" }));
  pHome.append(pinnedCard, remCard, kpiGrid, quickCard, homeFeedCard);
  ws.append(pHome);

  // COMMUNITY PANEL
  const pCom = sectionCard("panel-community", "tab-panel hidden");
  const compCard = n("div", "card");
  compCard.append(n("h2", "", { id: "composerTitle" }));
  const compForm = n("form", "stack-form", { id: "postComposerForm" });
  const compRow = n("div", "form-row");
  compRow.append(
    selectEl("postTypeSelect", "field", [
      ["POST", "POST"],
      ["EVENT_HIGHLIGHT", "EVENT_HIGHLIGHT"],
      ["REEL", "REEL"],
      ["LIVE_CLASS", "LIVE_CLASS"]
    ]),
    input("postClassTag", "field", { type: "text", maxlength: "80" })
  );
  compForm.append(
    compRow,
    input("postTitleInput", "field", { type: "text", maxlength: "160", required: "required" }),
    n("textarea", "field textarea", { id: "postCaptionInput", maxlength: "1500", required: "required" }),
    btn("publishPostBtn", "btn btn-primary", "", "submit")
  );
  compCard.append(compForm);
  const feedCard = n("div", "card");
  const feedHead = n("div", "section-head");
  feedHead.append(n("h2", "", { id: "communityFeedHeading" }), btn("undoHideBtn", "btn btn-outline btn-sm hidden", ""));
  feedCard.append(feedHead, n("div", "", { id: "communityFeedList" }));
  pCom.append(compCard, feedCard);
  ws.append(pCom);

  // MUSHAF PANEL
  const pMushaf = sectionCard("panel-mushaf", "tab-panel hidden");
  const mCard = n("div", "card");
  const mHead = n("div", "section-head");
  const mTitleBox = n("div");
  mTitleBox.append(n("h2", "", { id: "mushafHeading" }), n("small", "muted", { id: "mushafMetaLine" }));
  const mHeadActs = n("div", "session-actions");
  mHeadActs.append(
    btn("mushafListenBtn", "action-chip", ""),
    btn("mushafStopBtn", "action-chip", "■"),
    btn("mushafFullscreenBtn", "btn btn-outline btn-sm", "⛶")
  );
  mHead.append(mTitleBox, mHeadActs);
  const mControls = n("div", "mushaf-controls");
  mControls.append(
    btn("riwayahHafsBtn", "action-chip active", ""),
    btn("riwayahWarshBtn", "action-chip", ""),
    btn("tajweedToggleBtn", "action-chip active", ""),
    btn("tajweedLegendBtn", "action-chip", ""),
    btn("mushafFontDown", "action-chip", "A-"),
    btn("mushafFontUp", "action-chip", "A+")
  );
  const mSearchRow = n("div", "form-row");
  mSearchRow.append(
    input("surahSearchInput", "field", { type: "search" }),
    selectEl("surahSelect", "field", [])
  );
  mCard.append(mHead, mControls, n("div", "tajweed-legend hidden", { id: "tajweedLegendBox" }), mSearchRow, n("div", "mushaf-viewer", { id: "mushafViewer" }));
  pMushaf.append(mCard);
  ws.append(pMushaf);

  // CLASSES PANEL
  const pCls = sectionCard("panel-classes", "tab-panel hidden");
  const sSubCard = n("div", "card");
  sSubCard.append(n("h2", "", { id: "studySubmitHeading" }));
  const sForm = n("form", "stack-form", { id: "studySubmitForm" });
  const sRow = n("div", "form-row");
  sRow.append(
    selectEl("studyCategorySelect", "field", [
      ["HIFZ", "HIFZ"],
      ["QURAN_READING", "QURAN_READING"],
      ["MURAJAAH", "MURAJAAH"],
      ["ASSIGNMENT", "ASSIGNMENT"]
    ]),
    input("studyClassInput", "field", { type: "text", maxlength: "80", required: "required" })
  );
  sForm.append(
    sRow,
    input("studyTopicInput", "field", { type: "text", maxlength: "160", required: "required" }),
    n("textarea", "field textarea", { id: "studyNotesInput", maxlength: "1500" }),
    btn("submitStudyBtn", "btn btn-primary", "", "submit")
  );
  sSubCard.append(sForm);
  const sListCard = n("div", "card");
  sListCard.append(n("h2", "", { id: "studyListHeading" }), n("div", "", { id: "studySubmissionsList" }));
  const lCard = n("div", "card");
  lCard.append(n("h2", "", { id: "syncedLessonsHeading" }), n("div", "", { id: "syncedLessonsList" }));
  pCls.append(sSubCard, sListCard, lCard);
  ws.append(pCls);

  // QUIZ PANEL
  const pQuiz = sectionCard("panel-quiz", "tab-panel hidden");
  const qCard = n("div", "card");
  const qHead = n("div", "section-head");
  qHead.append(n("h2", "", { id: "quizHeading" }), n("span", "gold-pill", { id: "quizBestPill" }));
  qCard.append(qHead, n("div", "stack-form", { id: "quizArea" }));
  pQuiz.append(qCard);
  ws.append(pQuiz);

  // FEES PANEL
  const pFees = sectionCard("panel-fees", "tab-panel hidden");
  const fAddCard = divCard("feeAddCard", "card hidden");
  fAddCard.append(n("h2", "", { id: "feeAddHeading" }));
  const fForm = n("form", "stack-form", { id: "feeAddForm" });
  const fRow1 = n("div", "form-row");
  fRow1.append(
    input("feeStudentCode", "field uppercase", { type: "text", required: "required" }),
    input("feeStudentName", "field", { type: "text", required: "required" })
  );
  const fRow2 = n("div", "form-row");
  fRow2.append(
    selectEl("feeTypeSelect", "field", [
      ["MONTHLY", "MONTHLY"],
      ["ADMISSION", "ADMISSION"],
      ["WALIMA_SAUKA", "WALIMA_SAUKA"],
      ["ANNUAL", "ANNUAL"],
      ["KHATMUL", "KHATMUL"],
      ["ARREARS", "ARREARS"]
    ]),
    input("feeAmountInput", "field", { type: "number", min: "0", required: "required" })
  );
  fForm.append(fRow1, fRow2, input("feePeriodInput", "field", { type: "text", required: "required" }), btn("feeAddBtn", "btn btn-primary", "", "submit"));
  fAddCard.append(fForm);
  const fListCard = n("div", "card");
  const fHead = n("div", "section-head");
  fHead.append(n("h2", "", { id: "feesHeading" }), n("strong", "gold-pill", { id: "feesTotalPill" }, "₦0"));
  fListCard.append(fHead, n("div", "", { id: "feesList" }));
  pFees.append(fAddCard, fListCard);
  ws.append(pFees);

  // SETTINGS & OWNER COMMAND PANEL
  const pSet = sectionCard("panel-settings", "tab-panel hidden");
  const profCard = n("div", "card");
  const profActs = n("div", "hero-actions");
  profActs.append(
    btn("changePhotoBtn", "btn btn-outline", ""),
    btn("settingsFullscreenBtn", "btn btn-primary", ""),
    btn("settingsLogoutBtn", "btn btn-danger", "")
  );
  profCard.append(n("h2", "", { id: "profileHeading" }), n("div", "profile-grid", { id: "profileDetails" }), profActs);

  const togCard = n("div", "card");
  const togList = n("div", "toggle-list");
  const fontRow = n("label", "toggle-row");
  fontRow.append(n("span", "", { id: "fontScaleLabel" }), input("fontScaleSlider", "", { type: "range", min: "0.85", max: "1.25", step: "0.05", value: "1" }));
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
  savedCard.append(n("h2", "", { id: "savedItemsHeading" }), n("div", "", { id: "savedItemsList" }));

  // Owner Command (@Darul Hikam 01 ONLY)
  const ownerCard = divCard("ownerCommandCard", "card owner-card hidden");
  const oHead = n("div", "section-head");
  oHead.append(n("h2", "", { id: "ownerHeading" }), n("span", "gold-pill", { id: "ownerRoleBadge" }));
  const oIssueForm = n("form", "stack-form", { id: "ownerIssueForm" });
  const oR1 = n("div", "form-row");
  oR1.append(
    input("ownerUserNameInput", "field", { type: "text", required: "required" }),
    selectEl("ownerUserRoleSelect", "field", [
      ["DIRECTOR", "DIRECTOR"],
      ["ADMIN", "ADMIN"],
      ["ACADEMIC_MANAGER", "ACADEMIC_MANAGER"],
      ["ACCOUNTANT", "ACCOUNTANT"],
      ["REGISTRAR", "REGISTRAR"],
      ["TEACHER", "TEACHER"],
      ["PARENT", "PARENT"],
      ["GUARDIAN", "GUARDIAN"],
      ["STUDENT", "STUDENT"]
    ])
  );
  const oR2 = n("div", "form-row");
  oR2.append(input("ownerUserEmailInput", "field", { type: "email", required: "required" }), input("ownerUserClassInput", "field", { type: "text" }));
  const oR3 = n("div", "form-row");
  oR3.append(input("ownerSchoolIdInput", "field uppercase", { type: "text", required: "required" }), btn("genSchoolIdBtn", "btn btn-outline btn-sm", ""));
  const oR4 = n("div", "form-row");
  oR4.append(input("ownerPasswordInput", "field", { type: "text", required: "required", minlength: "6" }), btn("genPasswordBtn", "btn btn-outline btn-sm", ""));
  oIssueForm.append(oR1, oR2, oR3, oR4, btn("ownerIssueSubmitBtn", "btn btn-gold", "", "submit"));

  const oRelRow = n("div", "form-row");
  oRelRow.append(
    input("releaseSchoolIdInput", "field uppercase", { type: "text" }),
    input("releaseOldEmailInput", "field", { type: "email" }),
    btn("ownerReleaseIdBtn", "btn btn-outline btn-sm", "")
  );

  const oRevForm = n("form", "stack-form", { id: "ownerRevokeForm" });
  const oRevRow = n("div", "form-row");
  oRevRow.append(
    input("revokeEmailInput", "field", { type: "email" }),
    input("revokeIdInput", "field uppercase", { type: "text" }),
    input("revokeDeviceInput", "field", { type: "text" })
  );
  const oRevActs = n("div", "hero-actions");
  oRevActs.append(btn("ownerBlockBtn", "btn btn-danger", ""), btn("ownerUnblockBtn", "btn btn-primary", ""));
  oRevForm.append(oRevRow, oRevActs);

  const oAppRelForm = n("form", "stack-form", { id: "ownerReleaseForm" });
  const oAppRelRow = n("div", "form-row");
  oAppRelRow.append(
    input("relVerCode", "field", { type: "number", min: "1", value: "34", required: "required" }),
    input("relVerName", "field", { type: "text", value: "34.0", required: "required" }),
    input("relMinCode", "field", { type: "number", min: "0", value: "0" })
  );
  oAppRelForm.append(
    oAppRelRow,
    input("relUrlInput", "field", { type: "url", placeholder: "https://" }),
    toggleRow("relMandatoryLbl", "relMandatory", false),
    btn("publishReleaseBtn", "btn btn-primary btn-sm", "", "submit")
  );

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
  const oRemoteActs = n("div", "hero-actions");
  oRemoteActs.append(
    btn("saveRemoteConfigBtn", "btn btn-gold btn-sm", "", "submit"),
    btn("clearRemoteAnnBtn", "btn btn-outline btn-sm", "")
  );
  oRemoteForm.append(
    oFlagsGrid,
    input("rfReminderInput", "field", { type: "text", maxlength: "300" }),
    input("rfAnnouncementInput", "field", { type: "text", maxlength: "400" }),
    oRemoteActs
  );

  const oRemoteQuizForm = n("form", "stack-form", { id: "ownerRemoteQuizForm" });
  const oQOpts1 = n("div", "form-row");
  oQOpts1.append(
    input("rqOpt1", "field", { type: "text", required: "required" }),
    input("rqOpt2", "field", { type: "text", required: "required" })
  );
  const oQOpts2 = n("div", "form-row");
  oQOpts2.append(
    input("rqOpt3", "field", { type: "text", required: "required" }),
    input("rqOpt4", "field", { type: "text", required: "required" })
  );
  const oQAnsRow = n("div", "form-row");
  oQAnsRow.append(
    selectEl("rqAnswerIdx", "field", [["0", "1"], ["1", "2"], ["2", "3"], ["3", "4"]]),
    input("rqExplainInput", "field", { type: "text", maxlength: "300" })
  );
  oRemoteQuizForm.append(
    n("h3", "", { id: "remoteQuizHeading" }),
    input("rqQuestionInput", "field", { type: "text", required: "required", maxlength: "300" }),
    oQOpts1,
    oQOpts2,
    oQAnsRow,
    btn("rqAddBtn", "btn btn-primary btn-sm", "", "submit")
  );

  ownerCard.append(
    oHead,
    n("p", "muted", { id: "ownerWarning" }),
    btn("restoreDirectorBtn", "btn btn-gold", ""),
    n("hr", "divider"),
    n("h3", "", { id: "ownerRemoteHeading" }),
    oRemoteForm,
    oRemoteQuizForm,
    n("hr", "divider"),
    n("h3", "", { id: "ownerIssueHeading" }),
    oIssueForm,
    n("div", "alert-box hidden", { id: "ownerIssuedResult" }),
    n("hr", "divider"),
    n("h3", "", { id: "ownerReleaseHeading" }),
    oRelRow,
    n("hr", "divider"),
    n("h3", "", { id: "ownerRevokeHeading" }),
    oRevForm,
    n("hr", "divider"),
    n("h3", "", { id: "ownerReleaseHeadingApp" }),
    oAppRelForm,
    n("hr", "divider"),
    n("h3", "", { id: "ownerUsersHeading" }),
    n("div", "", { id: "ownerDirectoryList" }),
    n("hr", "divider"),
    n("h3", "", { id: "ownerRevokedHeading" }),
    n("div", "", { id: "ownerRevokedList" }),
    n("hr", "divider"),
    n("h3", "", { id: "ownerDeviceReqHeading" }),
    n("div", "", { id: "ownerDeviceReqList" })
  );

  pSet.append(profCard, togCard, savedCard, ownerCard);
  ws.append(pSet);
  frag.append(ws);

  // Fullscreen Browser Modal
  const bModal = n("div", "fullscreen-modal hidden", { id: "browserModal", role: "dialog", "aria-modal": "true" });
  const bTop = n("div", "modal-topbar");
  const bActs = n("div", "session-actions");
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

  // Fullscreen DH Assistant Modal
  const aModal = n("div", "fullscreen-modal hidden", { id: "assistantModal", role: "dialog", "aria-modal": "true" });
  const aTop = n("div", "modal-topbar");
  aTop.append(n("strong", "", { id: "assistantTitle" }), btn("closeAssistantBtn", "btn btn-outline-light btn-sm", ""));
  const aForm = n("form", "chat-input-bar", { id: "assistantForm" });
  aForm.append(btn("assistantVoiceBtn", "icon-btn-dark", "🎤"), input("assistantInput", "field", { type: "text" }), btn("assistantSendBtn", "btn btn-gold btn-sm", "", "submit"));
  aModal.append(aTop, n("div", "chat-messages", { id: "assistantMessages" }), aForm);
  frag.append(aModal);

  // Comments Modal
  const cModal = n("div", "modal-backdrop hidden", { id: "commentsModal", role: "dialog", "aria-modal": "true" });
  const cCard = n("div", "modal-card");
  const cHead = n("div", "section-head");
  cHead.append(n("h2", "", { id: "commentsTitle" }), btn("closeCommentsBtn", "icon-btn-dark", "✕"));
  const cForm = n("form", "form-row", { id: "commentForm" });
  cForm.append(input("commentInput", "field", { type: "text", required: "required", maxlength: "400" }), btn("sendCommentBtn", "btn btn-primary btn-sm", "", "submit"));
  cCard.append(cHead, n("div", "scroll-list", { id: "commentsList" }), cForm);
  cModal.append(cCard);
  frag.append(cModal);

  // Forward Modal
  const fwModal = n("div", "modal-backdrop hidden", { id: "forwardModal", role: "dialog", "aria-modal": "true" });
  const fwCard = n("div", "modal-card");
  const fwHead = n("div", "section-head");
  fwHead.append(n("h2", "", { id: "forwardTitle" }), btn("closeForwardBtn", "icon-btn-dark", "✕"));
  fwCard.append(fwHead, input("forwardSearchInput", "field", { type: "search" }), n("div", "scroll-list", { id: "forwardRecipientsList" }));
  fwModal.append(fwCard);
  frag.append(fwModal);

  // iOS Safari Modal (post-login ONLY!)
  const iosModal = n("div", "modal-backdrop hidden", { id: "iosModal", role: "dialog", "aria-modal": "true" });
  const iosCard = n("div", "modal-card");
  const ol = n("ol");
  ol.append(n("li", "", { id: "iosStep1" }), n("li", "", { id: "iosStep2" }), n("li", "", { id: "iosStep3" }));
  iosCard.append(n("h2", "", { id: "iosTitle" }), ol, btn("closeIosBtn", "btn btn-primary", ""));
  iosModal.append(iosCard);
  frag.append(iosModal);

  return frag;
}
