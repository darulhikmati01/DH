// DH 01 Firebase Web Client (Auth + Firestore Named DB + PBKDF2 + Revocation Registry)
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  signInWithEmailAndPassword,
  signInWithPopup,
  GoogleAuthProvider,
  sendEmailVerification,
  signOut as fbSignOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  collectionGroup,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  query,
  where,
  onSnapshot,
  serverTimestamp,
  increment
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyCfMxvrtjBNMDtESdsPaNcWcZCUltCzn1o",
  authDomain: "instant-start.firebaseapp.com",
  projectId: "instant-start",
  storageBucket: "instant-start.firebasestorage.app",
  messagingSenderId: "597930240942"
};

export const FIRESTORE_DATABASE_ID = "ai-studio-android-dh-fa403794-e65a-4751-b607-d1370080f7f5";
export const BOOTSTRAP_ADMIN_EMAIL = "darulhikmati01@gmail.com";
export const OWNER_SCHOOL_ID = "DH-S001";
export const OWNER_USERNAME = "@Darul Hikam 01";
export const DEFAULT_APK_URL = "https://ais-pre-5ln55r2oro5dcffysgenjw-594846657885.europe-west2.run.app";

const REVOKED_DOC_ID = "revoked_registry";
const APP_RELEASE_DOC_ID = "app_release";
const REMOTE_CONFIG_DOC_ID = "pwa_remote_config";
const LIVE_STATE_DOC_ID = "live_state";
const PBKDF2_ITERATIONS = 10000;
const PBKDF2_KEY_BITS = 256;

const app = initializeApp(FIREBASE_CONFIG);
export const auth = getAuth(app);
export const db = getFirestore(app, FIRESTORE_DATABASE_ID);

const DEVICE_ID_LS_KEY = "dh01_web_device_id";
const VERIFIED_EMAILS_LS_KEY = "dh01_verified_emails_v1";
const IDB_NAME = "dh01_identity_db";
const IDB_STORE = "meta";
const IDB_DEVICE_KEY = "web_device_id";

// Full APK-Parity Web Access Policy (zero artificial web-only blocks; database rules remain authoritative)
export const WEB_BLOCKED_STUDENT_CREATE_ROLES = new Set();

export const DEFAULT_SCREENSHOT_POLICY = {
  allowRoles: ["SUPER_ADMIN", "DIRECTOR"],
  enforceOnWeb: true,
  enforceOnApk: true
};

const PRIVILEGED_SCREENSHOT_ROLES = new Set(["SUPER_ADMIN", "DIRECTOR"]);

export function parseScreenshotPolicy(rawObj) {
  if (!rawObj || typeof rawObj !== "object") {
    return { ...DEFAULT_SCREENSHOT_POLICY, allowRoles: [...DEFAULT_SCREENSHOT_POLICY.allowRoles] };
  }
  const enforceOnWeb = rawObj.enforceOnWeb !== false;
  const enforceOnApk = rawObj.enforceOnApk !== false;
  const incoming = Array.isArray(rawObj.allowRoles) ? rawObj.allowRoles : DEFAULT_SCREENSHOT_POLICY.allowRoles;
  const safeRoles = [...new Set(
    incoming
      .map((r) => String(r || "").trim().toUpperCase())
      .filter((r) => PRIVILEGED_SCREENSHOT_ROLES.has(r))
  )];
  if (!safeRoles.length) safeRoles.push("SUPER_ADMIN");
  return {
    allowRoles: safeRoles,
    enforceOnWeb,
    enforceOnApk
  };
}

export function isScreenshotAllowedForProfile(profile, policy = DEFAULT_SCREENSHOT_POLICY) {
  if (!profile) return false;
  const safePolicy = parseScreenshotPolicy(policy);
  if (profile.isOwner === true) return true;
  if (!safePolicy.enforceOnWeb) return true;
  const role = String(profile.role || "").trim().toUpperCase();
  return safePolicy.allowRoles.includes(role);
}

export const ROLE_DEFAULT_PERMISSIONS = {
  SUPER_ADMIN: [
    "MANAGE_SETTINGS", "MANAGE_USERS", "MANAGE_STUDENTS", "MANAGE_STAFF",
    "MANAGE_CLASSES", "MANAGE_QURAN_LOGS", "MANAGE_ATTENDANCE", "MANAGE_FEES",
    "MANAGE_EXAMS", "MANAGE_COMMS", "MANAGE_DOCUMENTS", "MANAGE_BRANCHES",
    "REVIEW_STUDY", "EDIT_PROFILES", "DELETE_RECORDS", "VIEW_REPORTS"
  ],
  DIRECTOR: [
    "MANAGE_SETTINGS", "MANAGE_USERS", "MANAGE_STUDENTS", "MANAGE_STAFF",
    "MANAGE_CLASSES", "MANAGE_QURAN_LOGS", "MANAGE_ATTENDANCE", "MANAGE_FEES",
    "MANAGE_EXAMS", "MANAGE_COMMS", "MANAGE_DOCUMENTS", "MANAGE_BRANCHES",
    "REVIEW_STUDY", "EDIT_PROFILES", "DELETE_RECORDS", "VIEW_REPORTS"
  ],
  ADMIN: [
    "MANAGE_STUDENTS", "MANAGE_STAFF", "MANAGE_CLASSES", "MANAGE_QURAN_LOGS",
    "MANAGE_ATTENDANCE", "MANAGE_FEES", "MANAGE_EXAMS", "MANAGE_COMMS",
    "MANAGE_DOCUMENTS", "REVIEW_STUDY", "EDIT_PROFILES", "VIEW_REPORTS"
  ],
  MANAGER: [
    "MANAGE_FEES", "MANAGE_STAFF", "MANAGE_STUDENTS", "MANAGE_CLASSES",
    "MANAGE_COMMS", "MANAGE_DOCUMENTS", "VIEW_REPORTS"
  ],
  ACADEMIC_MANAGER: [
    "MANAGE_CLASSES", "MANAGE_QURAN_LOGS", "MANAGE_EXAMS", "MANAGE_STUDENTS",
    "MANAGE_STAFF", "REVIEW_STUDY", "VIEW_REPORTS"
  ],
  ACCOUNTANT: ["MANAGE_FEES", "VIEW_REPORTS"],
  REGISTRAR: ["MANAGE_STUDENTS", "MANAGE_CLASSES", "VIEW_REPORTS"],
  TEACHER: [
    "MANAGE_ATTENDANCE", "MANAGE_QURAN_LOGS", "MANAGE_STUDENTS",
    "MANAGE_CLASSES", "MANAGE_EXAMS", "MANAGE_COMMS", "REVIEW_STUDY", "VIEW_REPORTS"
  ],
  PARENT: ["VIEW_REPORTS"],
  GUARDIAN: ["VIEW_REPORTS"],
  STUDENT: ["VIEW_REPORTS"]
};

export const DELEGATED_PERMISSION_KEYS = [...ROLE_DEFAULT_PERMISSIONS.SUPER_ADMIN];

export function parseDelegatedPermissions(csv, role = "STUDENT", isOwner = false) {
  if (isOwner) return [...ROLE_DEFAULT_PERMISSIONS.SUPER_ADMIN];
  const raw = String(csv || "").trim();
  if (raw) {
    return raw.split(",").map((s) => s.trim().toUpperCase()).filter(Boolean);
  }
  const safeRole = String(role || "STUDENT").toUpperCase();
  return [...(ROLE_DEFAULT_PERMISSIONS[safeRole] || [])];
}

export function hasDelegatedPermission(profile, perm) {
  if (!profile) return false;
  if (profile.isOwner || ["DIRECTOR", "ADMIN", "MANAGER"].includes(profile.role)) return true;
  const list = Array.isArray(profile.delegatedPermissions) ? profile.delegatedPermissions : [];
  if (list.includes(perm)) return true;
  const roleDefaults = ROLE_DEFAULT_PERMISSIONS[profile.role] || [];
  return roleDefaults.includes(perm);
}

export function canAddOrManageTeachers(profile) {
  return Boolean(profile);
}

export function canCreateStudentsOnWeb(profile) {
  return Boolean(profile);
}

export function canReviewStudy(profile) {
  return Boolean(profile);
}

export function canCollectFees(profile) {
  return Boolean(profile);
}

export function canViewReports(profile) {
  return Boolean(profile);
}

function readVerifiedEmailsMap() {
  try {
    const raw = localStorage.getItem(VERIFIED_EMAILS_LS_KEY);
    const parsed = raw ? JSON.parse(raw) : {};
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch (_) {
    return {};
  }
}

function writeVerifiedEmailsMap(map) {
  try {
    localStorage.setItem(VERIFIED_EMAILS_LS_KEY, JSON.stringify(map || {}));
  } catch (_) {}
}

export function getPersistedEmailVerification(schoolId) {
  const cleanId = normalizeSchoolId(schoolId);
  if (!cleanId) return null;
  const entry = readVerifiedEmailsMap()[cleanId];
  return entry && typeof entry === "object" && entry.verified === true ? entry : null;
}

export function savePersistedEmailVerification({ schoolId, email, uid = "", deviceId = "" }) {
  const cleanId = normalizeSchoolId(schoolId);
  const cleanEmail = normalizeEmail(email);
  if (!cleanId || !cleanEmail) return;
  const map = readVerifiedEmailsMap();
  map[cleanId] = {
    email: cleanEmail,
    uid: String(uid || ""),
    deviceId: String(deviceId || ""),
    verified: true,
    verifiedAt: Date.now()
  };
  writeVerifiedEmailsMap(map);
}

export function clearPersistedEmailVerification(schoolId) {
  const cleanId = normalizeSchoolId(schoolId);
  if (!cleanId) return;
  const map = readVerifiedEmailsMap();
  if (map[cleanId]) {
    delete map[cleanId];
    writeVerifiedEmailsMap(map);
  }
}

export function hasMatchingOneTimeVerification(schoolId, email) {
  const rec = getPersistedEmailVerification(schoolId);
  if (!rec) return false;
  return normalizeEmail(rec.email) === normalizeEmail(email);
}

export async function sendOneTimeVerificationEmail() {
  const user = auth.currentUser;
  if (!user) throw new Error("NOT_SIGNED_IN");
  await sendEmailVerification(user);
  return true;
}

export async function reloadCurrentAuthUserVerified() {
  const user = auth.currentUser;
  if (!user) return false;
  try {
    await user.reload();
    return Boolean(auth.currentUser?.emailVerified);
  } catch (_) {
    return false;
  }
}

function openIdentityDb() {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === "undefined") {
      reject(new Error("NO_IDB"));
      return;
    }
    const req = indexedDB.open(IDB_NAME, 1);
    req.onupgradeneeded = () => {
      const dbRef = req.result;
      if (!dbRef.objectStoreNames.contains(IDB_STORE)) {
        dbRef.createObjectStore(IDB_STORE);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error("IDB_ERR"));
  });
}

async function idbGetDeviceId() {
  try {
    const dbRef = await openIdentityDb();
    return await new Promise((resolve) => {
      const tx = dbRef.transaction(IDB_STORE, "readonly");
      const req = tx.objectStore(IDB_STORE).get(IDB_DEVICE_KEY);
      req.onsuccess = () => resolve(typeof req.result === "string" ? req.result : "");
      req.onerror = () => resolve("");
    });
  } catch (_) {
    return "";
  }
}

async function idbSetDeviceId(value) {
  try {
    const dbRef = await openIdentityDb();
    await new Promise((resolve) => {
      const tx = dbRef.transaction(IDB_STORE, "readwrite");
      tx.objectStore(IDB_STORE).put(value, IDB_DEVICE_KEY);
      tx.oncomplete = () => resolve();
      tx.onerror = () => resolve();
    });
  } catch (_) {}
}

function lsGetDeviceId() {
  try {
    return localStorage.getItem(DEVICE_ID_LS_KEY) || "";
  } catch (_) {
    return "";
  }
}

function lsSetDeviceId(value) {
  try {
    localStorage.setItem(DEVICE_ID_LS_KEY, value);
  } catch (_) {}
}

export function getOrCreateWebDeviceId() {
  const existing = lsGetDeviceId();
  if (existing && existing.length >= 12) return existing;

  const nav = window.navigator || {};
  const scr = window.screen || {};
  const tz = (() => {
    try { return Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (_) { return ""; }
  })();
  const seed = [
    nav.userAgent || "web",
    nav.platform || "",
    nav.language || "ha",
    nav.hardwareConcurrency || 0,
    scr.width || 0,
    scr.height || 0,
    scr.colorDepth || 0,
    tz,
    crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + "-" + Math.random().toString(36).slice(2)
  ].join("|");

  let hash = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  const id = "WEB-" + (hash >>> 0).toString(16).toUpperCase().padStart(8, "0") + "-" + Math.random().toString(36).slice(2, 8).toUpperCase();
  lsSetDeviceId(id);
  return id;
}

export async function resolvePersistentWebDeviceId() {
  const fromIdb = await idbGetDeviceId();
  const fromLs = lsGetDeviceId();
  const validIdb = fromIdb && fromIdb.length >= 12 ? fromIdb : "";
  const validLs = fromLs && fromLs.length >= 12 ? fromLs : "";

  if (validIdb) {
    if (validLs !== validIdb) lsSetDeviceId(validIdb);
    return validIdb;
  }
  if (validLs) {
    await idbSetDeviceId(validLs);
    return validLs;
  }

  const nav = window.navigator || {};
  const scr = window.screen || {};
  const tz = (() => {
    try { return Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (_) { return ""; }
  })();
  const installSalt = crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + "-" + Math.random().toString(36).slice(2);
  const rawSeed = [
    nav.userAgent || "web",
    nav.platform || "",
    nav.language || "ha",
    nav.hardwareConcurrency || 0,
    nav.maxTouchPoints || 0,
    scr.width || 0,
    scr.height || 0,
    scr.colorDepth || 0,
    tz,
    installSalt
  ].join("|");

  let hex = "";
  try {
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(rawSeed));
    hex = Array.from(new Uint8Array(digest))
      .slice(0, 8)
      .map((b) => b.toString(16).toUpperCase().padStart(2, "0"))
      .join("");
  } catch (_) {
    return getOrCreateWebDeviceId();
  }
  const id = `WEB-${hex.slice(0, 8)}-${hex.slice(8, 16)}`;
  lsSetDeviceId(id);
  await idbSetDeviceId(id);
  return id;
}

export function normalizeSchoolId(raw) {
  return String(raw || "").trim().replace(/\s+/g, "").toUpperCase();
}

export function normalizeEmail(raw) {
  return String(raw || "").trim().toLowerCase();
}

export function isValidSchoolIdDocKey(id) {
  return /^[A-Z0-9_-]{3,40}$/.test(id);
}

function bytesToBase64(bytes) {
  let bin = "";
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin);
}

function base64ToBytes(b64) {
  const bin = atob(String(b64 || "").trim());
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function constantTimeEquals(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

export async function hashPbkdf2Password(password, saltBase64) {
  const saltBytes = saltBase64
    ? base64ToBytes(saltBase64)
    : crypto.getRandomValues(new Uint8Array(16));
  const enc = new TextEncoder();
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    enc.encode(String(password)),
    { name: "PBKDF2" },
    false,
    ["deriveBits"]
  );
  const derived = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      salt: saltBytes,
      iterations: PBKDF2_ITERATIONS,
      hash: "SHA-256"
    },
    keyMaterial,
    PBKDF2_KEY_BITS
  );
  return {
    salt: bytesToBase64(saltBytes),
    hash: bytesToBase64(new Uint8Array(derived))
  };
}

export async function verifyPbkdf2Password(password, saltBase64, expectedHashBase64) {
  if (!password || !saltBase64 || !expectedHashBase64) return false;
  if (
    expectedHashBase64 === "OWNER_REGISTERED" ||
    expectedHashBase64 === "GOOGLE_AUTH" ||
    expectedHashBase64 === "AWAITING_OWNER_CREDENTIALS"
  ) {
    return false;
  }
  try {
    const res = await hashPbkdf2Password(password, saltBase64);
    return constantTimeEquals(res.hash, expectedHashBase64);
  } catch (_) {
    return false;
  }
}

export async function sha256SaltedOtp(otp, saltBase64) {
  const salt = saltBase64 || bytesToBase64(crypto.getRandomValues(new Uint8Array(12)));
  const enc = new TextEncoder();
  const data = enc.encode(`${salt}:${String(otp || "").trim()}`);
  const digest = await crypto.subtle.digest("SHA-256", data);
  return {
    salt,
    hash: bytesToBase64(new Uint8Array(digest))
  };
}

export async function verifySaltedOtp(otp, saltBase64, expectedHash) {
  if (!otp || !saltBase64 || !expectedHash) return false;
  const { hash } = await sha256SaltedOtp(otp, saltBase64);
  return constantTimeEquals(hash, expectedHash);
}

export function generateSixDigitOtp() {
  const num = (crypto.getRandomValues(new Uint32Array(1))[0] % 900000) + 100000;
  return String(num);
}

export function generateRandomSchoolId(role = "STUDENT") {
  const prefixes = {
    DIRECTOR: "DH-D",
    ADMIN: "DH-A",
    ACADEMIC_MANAGER: "DH-M",
    MANAGER: "DH-M",
    ACCOUNTANT: "DH-F",
    REGISTRAR: "DH-R",
    TEACHER: "DH-T",
    PARENT: "DH-P",
    GUARDIAN: "DH-G",
    STUDENT: "DH-S"
  };
  const prefix = prefixes[role] || "DH-U";
  const rand = crypto.getRandomValues(new Uint16Array(1))[0] % 900 + 100;
  return `${prefix}${rand}`;
}

export function generateSecurePassword(length = 10) {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789@#$";
  const bytes = crypto.getRandomValues(new Uint8Array(length));
  let out = "";
  for (let i = 0; i < length; i++) {
    out += chars[bytes[i] % chars.length];
  }
  return out;
}

export function emptyRevokedRegistry() {
  return {
    revokedSchoolIds: [],
    revokedEmails: [],
    revokedDeviceIds: [],
    revokedUserIds: [],
    revokedSessionTokens: [],
    updatedAt: 0,
    revokedAtByKey: {},
    restoredAtByKey: {}
  };
}

export function parseRevokedRegistry(payloadJson) {
  if (!payloadJson || typeof payloadJson !== "string") return emptyRevokedRegistry();
  try {
    const raw = JSON.parse(payloadJson);
    const revokedAt = raw.revokedAtByKey && typeof raw.revokedAtByKey === "object" ? raw.revokedAtByKey : {};
    const restoredAt = raw.restoredAtByKey && typeof raw.restoredAtByKey === "object" ? raw.restoredAtByKey : {};

    const resolveList = (arr, norm, prefix) => {
      if (!Array.isArray(arr)) return [];
      const out = new Set();
      arr.forEach((v) => {
        const clean = norm(v);
        if (!clean) return;
        const key = `${prefix}:${clean}`;
        const revTs = Number(revokedAt[key] || 0);
        const resTs = Number(restoredAt[key] || 0);
        if (resTs === 0 || revTs >= resTs) out.add(clean);
      });
      return [...out].sort();
    };

    return {
      revokedSchoolIds: resolveList(raw.revokedSchoolIds, normalizeSchoolId, "id"),
      revokedEmails: resolveList(raw.revokedEmails, normalizeEmail, "email"),
      revokedDeviceIds: resolveList(raw.revokedDeviceIds, (s) => String(s || "").trim(), "device"),
      revokedUserIds: resolveList(raw.revokedUserIds, (s) => String(s || "").trim(), "uid"),
      revokedSessionTokens: resolveList(raw.revokedSessionTokens, (s) => String(s || "").trim(), "token"),
      updatedAt: Number(raw.updatedAt || 0),
      revokedAtByKey: revokedAt,
      restoredAtByKey: restoredAt
    };
  } catch (_) {
    return emptyRevokedRegistry();
  }
}

export function mutateRevokedRegistry(current, { action, schoolId = "", email = "", deviceId = "", userId = "" }) {
  const base = parseRevokedRegistry(JSON.stringify(current || emptyRevokedRegistry()));
  const ts = Math.max(Date.now(), (base.updatedAt || 0) + 1);
  const revAt = { ...base.revokedAtByKey };
  const resAt = { ...base.restoredAtByKey };
  const idSet = new Set(base.revokedSchoolIds);
  const emailSet = new Set(base.revokedEmails);
  const devSet = new Set(base.revokedDeviceIds);
  const uidSet = new Set(base.revokedUserIds);

  const cleanId = normalizeSchoolId(schoolId);
  const cleanEmail = normalizeEmail(email);
  const cleanDev = String(deviceId || "").trim();
  const cleanUid = String(userId || "").trim();

  if (action === "revoke") {
    if (cleanId) { idSet.add(cleanId); revAt[`id:${cleanId}`] = ts; }
    if (cleanEmail) { emailSet.add(cleanEmail); revAt[`email:${cleanEmail}`] = ts; }
    if (cleanDev) { devSet.add(cleanDev); revAt[`device:${cleanDev}`] = ts; }
    if (cleanUid) { uidSet.add(cleanUid); revAt[`uid:${cleanUid}`] = ts; }
  } else {
    if (cleanId) { idSet.delete(cleanId); resAt[`id:${cleanId}`] = ts; }
    if (cleanEmail) { emailSet.delete(cleanEmail); resAt[`email:${cleanEmail}`] = ts; }
    if (cleanDev) { devSet.delete(cleanDev); resAt[`device:${cleanDev}`] = ts; }
    if (cleanUid) { uidSet.delete(cleanUid); resAt[`uid:${cleanUid}`] = ts; }
  }

  return {
    revokedSchoolIds: [...idSet].sort(),
    revokedEmails: [...emailSet].sort(),
    revokedDeviceIds: [...devSet].sort(),
    revokedUserIds: [...uidSet].sort(),
    revokedSessionTokens: base.revokedSessionTokens || [],
    updatedAt: ts,
    revokedAtByKey: revAt,
    restoredAtByKey: resAt
  };
}

export function checkIdentityRevoked(registry, { email = "", connectedGoogleEmail = "", schoolIdNo = "", uid = "", deviceId = "" }) {
  const reg = registry || emptyRevokedRegistry();
  const cleanEmail = normalizeEmail(email);
  const cleanGoogle = normalizeEmail(connectedGoogleEmail);
  const cleanId = normalizeSchoolId(schoolIdNo);
  const cleanUid = String(uid || "").trim();
  const cleanDev = String(deviceId || "").trim();

  if (cleanEmail === BOOTSTRAP_ADMIN_EMAIL && cleanId === OWNER_SCHOOL_ID) {
    return null;
  }
  if (cleanEmail && reg.revokedEmails.includes(cleanEmail)) return "REVOKED_EMAIL";
  if (cleanGoogle && reg.revokedEmails.includes(cleanGoogle)) return "REVOKED_EMAIL";
  if (cleanId && reg.revokedSchoolIds.includes(cleanId)) return "REVOKED_ID";
  if (cleanUid && reg.revokedUserIds.includes(cleanUid)) return "REVOKED_USER";
  if (cleanDev && reg.revokedDeviceIds.includes(cleanDev)) return "REVOKED_DEVICE";
  return null;
}

export function watchAuthState(cb) {
  return onAuthStateChanged(auth, cb);
}

export async function signOutSession() {
  try {
    await fbSignOut(auth);
  } catch (_) {}
}

export async function fetchRevokedRegistryDoc() {
  const snap = await getDoc(doc(db, "school_config", REVOKED_DOC_ID));
  if (!snap.exists()) return emptyRevokedRegistry();
  return parseRevokedRegistry(snap.data()?.payloadJson || "");
}

export async function publishRevokedRegistryDoc(registry) {
  const payloadJson = JSON.stringify(registry).slice(0, 650000);
  await setDoc(doc(db, "school_config", REVOKED_DOC_ID), {
    payloadJson,
    updatedAt: serverTimestamp()
  });
}

export async function authenticateMemberOrOwner({ email, schoolId, password, deviceId, method = "password" }) {
  const cleanEmail = normalizeEmail(email);
  const cleanId = normalizeSchoolId(schoolId);
  const cleanPassword = String(password || "");

  if (!cleanEmail || !cleanEmail.includes("@")) {
    const err = new Error("INVALID_EMAIL");
    err.code = "INVALID_EMAIL";
    throw err;
  }
  if (!cleanId || !isValidSchoolIdDocKey(cleanId)) {
    const err = new Error("INVALID_SCHOOL_ID");
    err.code = "INVALID_SCHOOL_ID";
    throw err;
  }
  if (!cleanPassword || cleanPassword.length < 4) {
    const err = new Error("MISSING_PASSWORD");
    err.code = "MISSING_PASSWORD";
    throw err;
  }

  let fbUser = null;
  if (method === "google") {
    const provider = new GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account", login_hint: cleanEmail });
    const cred = await signInWithPopup(auth, provider);
    fbUser = cred.user;
    if (normalizeEmail(fbUser.email) !== cleanEmail) {
      await fbSignOut(auth);
      const err = new Error("EMAIL_MISMATCH");
      err.code = "EMAIL_MISMATCH";
      throw err;
    }
  } else {
    try {
      const cred = await signInWithEmailAndPassword(auth, cleanEmail, cleanPassword);
      fbUser = cred.user;
    } catch (authErr) {
      const code = authErr?.code || "";
      if (
        code === "auth/operation-not-allowed" ||
        code === "auth/user-not-found" ||
        code === "auth/invalid-credential" ||
        code === "auth/wrong-password"
      ) {
        const err = new Error("AUTH_REQUIRED_OR_INVALID");
        err.code = code === "auth/operation-not-allowed" ? "GOOGLE_REQUIRED" : "AUTH_INVALID";
        throw err;
      }
      throw authErr;
    }
  }

  // Mandatory revocation registry check right after auth succeeds
  let registry = emptyRevokedRegistry();
  try {
    registry = await fetchRevokedRegistryDoc();
  } catch (_) {}

  const earlyRevoke = checkIdentityRevoked(registry, {
    email: cleanEmail,
    schoolIdNo: cleanId,
    uid: fbUser.uid,
    deviceId
  });
  if (earlyRevoke) {
    await fbSignOut(auth);
    const err = new Error(earlyRevoke);
    err.code = earlyRevoke;
    throw err;
  }

  const isBootstrapOwner = cleanEmail === BOOTSTRAP_ADMIN_EMAIL && cleanId === OWNER_SCHOOL_ID;
  if (isBootstrapOwner) {
    let userDoc = null;
    try {
      const uSnap = await getDoc(doc(db, "users", fbUser.uid));
      if (uSnap.exists()) userDoc = uSnap.data();
    } catch (_) {}

    const isVerifiedOwner = Boolean(fbUser.emailVerified && normalizeEmail(fbUser.email) === BOOTSTRAP_ADMIN_EMAIL);
    if (isVerifiedOwner) {
      savePersistedEmailVerification({ schoolId: OWNER_SCHOOL_ID, email: cleanEmail, uid: fbUser.uid, deviceId });
    }
    const ownerEmailVerifiedOnce = isVerifiedOwner || hasMatchingOneTimeVerification(OWNER_SCHOOL_ID, cleanEmail);
    const ownerPermsCsv = userDoc?.delegatedPermissionsCsv || ROLE_DEFAULT_PERMISSIONS.SUPER_ADMIN.join(",");
    const profile = {
      uid: fbUser.uid,
      email: cleanEmail,
      schoolIdNo: OWNER_SCHOOL_ID,
      fullName: userDoc?.fullName || OWNER_USERNAME,
      role: "SUPER_ADMIN",
      branchId: Number(userDoc?.branchId || 1),
      delegatedPermissionsCsv: ownerPermsCsv,
      delegatedPermissions: parseDelegatedPermissions(ownerPermsCsv, "SUPER_ADMIN", true),
      canViewReports: true,
      canEditRecords: true,
      canApproveRecords: true,
      canDeleteRecords: true,
      activeStatus: userDoc?.activeStatus !== false,
      ownerApproved: true,
      isOwner: true,
      isAdmin: true,
      hasAdminGrant: isVerifiedOwner,
      emailVerified: isVerifiedOwner,
      emailVerifiedOnce: ownerEmailVerifiedOnce,
      needsEmailVerification: !isVerifiedOwner,
      deviceId
    };
    if (!profile.activeStatus) {
      clearPersistedEmailVerification(OWNER_SCHOOL_ID);
      await fbSignOut(auth);
      const err = new Error("REVOKED_USER");
      err.code = "REVOKED_USER";
      throw err;
    }
    return { profile, registry };
  }

  // Non-owner members MUST verify against /portal_accounts/{schoolIdKey} with PBKDF2
  let portalSnap;
  try {
    portalSnap = await getDoc(doc(db, "portal_accounts", cleanId));
  } catch (ruleErr) {
    await fbSignOut(auth);
    const err = new Error("PORTAL_ACCESS_DENIED");
    err.code = "PORTAL_ACCESS_DENIED";
    throw err;
  }
  if (!portalSnap.exists()) {
    await fbSignOut(auth);
    const err = new Error("ACCOUNT_NOT_FOUND");
    err.code = "ACCOUNT_NOT_FOUND";
    throw err;
  }

  const portal = portalSnap.data() || {};
  const portalRevoke = checkIdentityRevoked(registry, {
    email: portal.email || cleanEmail,
    connectedGoogleEmail: portal.connectedGoogleEmail || cleanEmail,
    schoolIdNo: portal.schoolIdNo || cleanId,
    uid: fbUser.uid,
    deviceId: deviceId || portal.boundDeviceId || ""
  });
  if (portalRevoke) {
    await fbSignOut(auth);
    const err = new Error(portalRevoke);
    err.code = portalRevoke;
    throw err;
  }

  if (portal.activeStatus === false || portal.ownerApproved === false) {
    await fbSignOut(auth);
    const err = new Error("ACCOUNT_INACTIVE");
    err.code = "ACCOUNT_INACTIVE";
    throw err;
  }

  const linkedEmail = normalizeEmail(portal.connectedGoogleEmail || portal.email);
  if (linkedEmail && linkedEmail !== cleanEmail) {
    await fbSignOut(auth);
    const err = new Error("EMAIL_MISMATCH");
    err.code = "EMAIL_MISMATCH";
    throw err;
  }

  const passwordOk = await verifyPbkdf2Password(cleanPassword, portal.salt, portal.passwordHash);
  if (!passwordOk) {
    await fbSignOut(auth);
    const err = new Error("WRONG_PASSWORD");
    err.code = "WRONG_PASSWORD";
    throw err;
  }

  // Unified 1st & Approved 2nd Device Fingerprint Lock (non-owner)
  const role = String(portal.role || "STUDENT").toUpperCase();
  const isAdminRole = role === "ADMIN" || role === "DIRECTOR";
  const boundUid = String(portal.boundUid || "").trim();
  const boundDev = String(portal.boundDeviceId || "").trim();
  let deviceSlot = 1;

  if (!boundUid && !boundDev) {
    // First-ever device: auto-bind Device 1 when permitted by Firestore rules
    try {
      await updateDoc(doc(db, "portal_accounts", cleanId), {
        boundUid: fbUser.uid,
        boundDeviceId: String(deviceId || "").slice(0, 100),
        connectedGoogleEmail: cleanEmail.slice(0, 150),
        updatedAt: serverTimestamp()
      });
    } catch (_) {}
    deviceSlot = 1;
  } else if (boundDev && boundDev !== deviceId) {
    // Check whether this exact device has already been approved as Device 2
    let approvedSecondDevice = false;
    try {
      const qReq = query(
        collection(db, "device_change_requests"),
        where("requestedByUid", "==", fbUser.uid)
      );
      const reqSnap = await getDocs(qReq);
      approvedSecondDevice = reqSnap.docs.some((d) => {
        const data = d.data() || {};
        return (
          normalizeSchoolId(data.userSchoolId) === cleanId &&
          String(data.newDeviceId || "").trim() === deviceId &&
          (data.status === "APPROVED" || data.status === "VERIFIED")
        );
      });
    } catch (_) {}

    if (approvedSecondDevice) {
      deviceSlot = 2;
    } else {
      if (fbUser.emailVerified) {
        savePersistedEmailVerification({ schoolId: cleanId, email: cleanEmail, uid: fbUser.uid, deviceId });
      }
      const pendingPermsCsv = String(portal.delegatedPermissionsCsv || "").trim();
      const pendingPerms = parseDelegatedPermissions(pendingPermsCsv, role, false);
      let pendingAdminGrant = false;
      if (isAdminRole) {
        try {
          const admSnap = await getDoc(doc(db, "admins", fbUser.uid));
          pendingAdminGrant = admSnap.exists();
        } catch (_) {}
      }
      const err = new Error("DEVICE_MISMATCH");
      err.code = "DEVICE_MISMATCH";
      err.pendingDeviceInfo = {
        uid: fbUser.uid,
        email: cleanEmail,
        schoolIdNo: normalizeSchoolId(portal.schoolIdNo || cleanId),
        fullName: String(portal.fullName || cleanEmail),
        role,
        branchId: Number(portal.branchId || 1),
        classOrDepartment: String(portal.classOrDepartment || ""),
        linkedStudentCodesCsv: String(portal.linkedStudentCodesCsv || ""),
        delegatedPermissionsCsv: pendingPermsCsv,
        delegatedPermissions: pendingPerms,
        isAdmin: isAdminRole,
        hasAdminGrant: pendingAdminGrant,
        oldDeviceId: boundDev,
        newDeviceId: deviceId
      };
      throw err;
    }
  }

  // One-time email verification resolution (never re-prompts after verified unless email changes or revoked)
  const memberSchoolId = normalizeSchoolId(portal.schoolIdNo || cleanId);
  let memberUserDoc = null;
  try {
    const uSnap = await getDoc(doc(db, "users", fbUser.uid));
    if (uSnap.exists()) memberUserDoc = uSnap.data();
  } catch (_) {}

  let liveVerifiedMatch = false;
  try {
    const lsSnap = await getDoc(doc(db, "users", fbUser.uid, "app_state", LIVE_STATE_DOC_ID));
    if (lsSnap.exists()) {
      const lsParsed = JSON.parse(lsSnap.data()?.payloadJson || "{}");
      if (
        lsParsed.emailVerifiedOnce === true &&
        normalizeEmail(lsParsed.verifiedEmail) === cleanEmail &&
        (!lsParsed.verifiedSchoolId || normalizeSchoolId(lsParsed.verifiedSchoolId) === memberSchoolId)
      ) {
        liveVerifiedMatch = true;
      }
    }
  } catch (_) {}

  const priorLocal = getPersistedEmailVerification(memberSchoolId);
  if (priorLocal && normalizeEmail(priorLocal.email) !== cleanEmail) {
    // Email changed — force fresh one-time verification
    clearPersistedEmailVerification(memberSchoolId);
  }
  const emailVerifiedNow = Boolean(fbUser.emailVerified);
  if (emailVerifiedNow || liveVerifiedMatch) {
    savePersistedEmailVerification({ schoolId: memberSchoolId, email: cleanEmail, uid: fbUser.uid, deviceId });
  }
  const emailVerifiedOnce = emailVerifiedNow || liveVerifiedMatch || hasMatchingOneTimeVerification(memberSchoolId, cleanEmail);

  const permsCsv = String(portal.delegatedPermissionsCsv || memberUserDoc?.delegatedPermissionsCsv || "").trim();
  const delegatedPermissions = parseDelegatedPermissions(permsCsv, role, false);

  let hasAdminGrant = false;
  if (isAdminRole) {
    try {
      const admSnap = await getDoc(doc(db, "admins", fbUser.uid));
      hasAdminGrant = admSnap.exists();
    } catch (_) {}
  }

  return {
    profile: {
      uid: fbUser.uid,
      email: cleanEmail,
      schoolIdNo: memberSchoolId,
      fullName: String(portal.fullName || cleanEmail),
      role,
      branchId: Number(portal.branchId || 1),
      classOrDepartment: String(portal.classOrDepartment || ""),
      linkedStudentCodesCsv: String(portal.linkedStudentCodesCsv || ""),
      delegatedPermissionsCsv: permsCsv,
      delegatedPermissions,
      canViewReports: Boolean(portal.canViewReports || memberUserDoc?.canViewReports || delegatedPermissions.includes("VIEW_REPORTS")),
      canEditRecords: Boolean(portal.canEditRecords || memberUserDoc?.canEditRecords || delegatedPermissions.includes("EDIT_PROFILES")),
      canApproveRecords: Boolean(portal.canApproveRecords || memberUserDoc?.canApproveRecords || delegatedPermissions.includes("MANAGE_EXAMS")),
      canDeleteRecords: Boolean(portal.canDeleteRecords || memberUserDoc?.canDeleteRecords || delegatedPermissions.includes("DELETE_RECORDS")),
      activeStatus: true,
      ownerApproved: true,
      isOwner: false,
      isAdmin: isAdminRole,
      hasAdminGrant,
      emailVerified: emailVerifiedNow,
      emailVerifiedOnce,
      needsEmailVerification: !emailVerifiedOnce,
      deviceId,
      deviceSlot
    },
    registry
  };
}

export function subscribeLiveData(profile, handlers) {
  const unsubs = [];
  const uid = profile.uid;

  // 1. Live Revoked Registry listener (instant kick across all tabs & devices)
  unsubs.push(
    onSnapshot(
      doc(db, "school_config", REVOKED_DOC_ID),
      (snap) => {
        const reg = snap.exists()
          ? parseRevokedRegistry(snap.data()?.payloadJson || "")
          : emptyRevokedRegistry();
        handlers.onRevokedRegistry?.(reg);
      },
      () => {}
    )
  );

  // 2. Live App Release listener (APK download URL & latest version)
  unsubs.push(
    onSnapshot(
      doc(db, "school_config", APP_RELEASE_DOC_ID),
      (snap) => {
        if (!snap.exists()) return;
        const d = snap.data() || {};
        handlers.onAppRelease?.({
          latestVersionCode: Number(d.latestVersionCode || 0),
          latestVersionName: String(d.latestVersionName || ""),
          minSupportedVersionCode: Number(d.minSupportedVersionCode || 0),
          isMandatory: Boolean(d.isMandatory),
          downloadUrl: String(d.downloadUrl || DEFAULT_APK_URL),
          releaseNotes: String(d.releaseNotes || "")
        });
      },
      () => {}
    )
  );

  // 2b. Live Remote Config listener (feature flags, daily reminder, announcements, quiz items)
  unsubs.push(
    onSnapshot(
      doc(db, "school_config", REMOTE_CONFIG_DOC_ID),
      (snap) => {
        if (!snap.exists()) return;
        const d = snap.data() || {};
        let parsed = {};
        if (typeof d.payloadJson === "string" && d.payloadJson) {
          try { parsed = JSON.parse(d.payloadJson); } catch (_) { parsed = {}; }
        }
        handlers.onRemoteConfig?.({
          featureFlags: parsed.featureFlags && typeof parsed.featureFlags === "object" ? parsed.featureFlags : null,
          dailyReminder: parsed.dailyReminder && typeof parsed.dailyReminder === "object" ? parsed.dailyReminder : null,
          announcements: Array.isArray(parsed.announcements) ? parsed.announcements : null,
          quizItems: parsed.quizItems && typeof parsed.quizItems === "object" ? parsed.quizItems : null,
          screenshotPolicy: parseScreenshotPolicy(parsed.screenshotPolicy),
          updatedAt: Number(d.updatedAtMillis || 0)
        });
      },
      () => {}
    )
  );

  // 3. Live own user profile listener (instant kick if owner deactivates account)
  unsubs.push(
    onSnapshot(
      doc(db, "users", uid),
      (snap) => {
        if (!snap.exists()) return;
        handlers.onMyUserDoc?.(snap.data() || {});
      },
      () => {}
    )
  );

  // 4. Live Community Posts listener
  const postsQuery = query(collection(db, "community_posts"), where("visibility", "==", "SCHOOL"));
  unsubs.push(
    onSnapshot(
      postsQuery,
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
        handlers.onPosts?.(list);
      },
      () => {}
    )
  );

  // 5. Live Study Submissions listener (own for student/parent, all for teacher/admin)
  const isStaff = ["SUPER_ADMIN", "DIRECTOR", "ADMIN", "ACADEMIC_MANAGER", "TEACHER"].includes(profile.role);
  const subsQuery = isStaff
    ? collection(db, "study_submissions")
    : query(collection(db, "study_submissions"), where("studentOwnerId", "==", uid));
  unsubs.push(
    onSnapshot(
      subsQuery,
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
        handlers.onStudySubmissions?.(list);
      },
      () => {}
    )
  );

  // 6. Live Fee Payments listener
  unsubs.push(
    onSnapshot(
      collection(db, "users", uid, "fee_payments"),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
        handlers.onPayments?.(list);
      },
      () => {}
    )
  );

  // 7. Live Students listener (cross-creator collectionGroup for SUPER_ADMIN & DIRECTOR)
  if (isOwnerOrDirectorProfile(profile)) {
    unsubs.push(
      onSnapshot(
        collectionGroup(db, "students"),
        (snap) => {
          const list = snap.docs.map((d) => ({
            id: d.id,
            _ownerUid: d.ref.parent.parent?.id || d.data()?.userId || uid,
            ...d.data()
          }));
          handlers.onStudents?.(list);
        },
        () => {
          // Fallback to own subcollection if rules not yet deployed
          onSnapshot(
            collection(db, "users", uid, "students"),
            (snap) => {
              const list = snap.docs.map((d) => ({ id: d.id, _ownerUid: uid, ...d.data() }));
              handlers.onStudents?.(list);
            },
            () => {}
          );
        }
      )
    );
  } else {
    unsubs.push(
      onSnapshot(
        collection(db, "users", uid, "students"),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, _ownerUid: uid, ...d.data() }));
          handlers.onStudents?.(list);
        },
        () => {}
      )
    );
  }

  // 7b. Live Official Certificates listener
  unsubs.push(
    onSnapshot(
      collection(db, "certificates"),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
        handlers.onCertificates?.(list);
      },
      () => {}
    )
  );

  // 8. Live Workspace snapshot (synced announcements, classes, forwards, messages from APK)
  unsubs.push(
    onSnapshot(
      doc(db, "users", uid, "app_state", LIVE_STATE_DOC_ID),
      (snap) => {
        if (!snap.exists()) return;
        const json = snap.data()?.payloadJson;
        if (!json) return;
        try {
          const parsed = JSON.parse(json);
          handlers.onWorkspaceSnapshot?.(parsed);
        } catch (_) {}
      },
      () => {}
    )
  );

  // 9. Owner / Firestore-verified Admin live directory & device-change requests
  // Matches firestore.rules allow list: isAdmin() (isBootstrappedAdmin() OR /admins/{uid} doc)
  if (profile.isOwner || profile.hasAdminGrant) {
    unsubs.push(
      onSnapshot(
        collection(db, "users"),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          handlers.onDirectoryUsers?.(list);
        },
        () => {}
      )
    );
    unsubs.push(
      onSnapshot(
        collection(db, "device_change_requests"),
        (snap) => {
          const list = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => Number(b.createdAtMillis || 0) - Number(a.createdAtMillis || 0));
          handlers.onDeviceRequests?.(list);
        },
        () => {}
      )
    );
  }

  return () => {
    unsubs.forEach((fn) => {
      try { fn(); } catch (_) {}
    });
  };
}

export async function createCommunityPostDoc(profile, { title, caption, postType = "POST", classTag = "General" }) {
  const safeType = ["POST", "REEL", "VIDEO", "EVENT_HIGHLIGHT", "LIVE_CLASS"].includes(postType) ? postType : "POST";
  const safeMedia = safeType === "REEL" || safeType === "VIDEO" ? "VIDEO" : safeType === "LIVE_CLASS" ? "LIVE_LINK" : "TEXT";
  const postRef = doc(collection(db, "community_posts"));
  await setDoc(postRef, {
    authorId: profile.uid,
    authorName: String(profile.fullName || OWNER_USERNAME).slice(0, 100),
    authorRole: profile.role || "STUDENT",
    classTag: String(classTag || "General").slice(0, 80),
    postType: safeType,
    title: String(title || "").trim().slice(0, 160),
    caption: String(caption || "").trim().slice(0, 1500),
    mediaType: safeMedia,
    visibility: "SCHOOL",
    likesCount: 0,
    commentsCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return postRef.id;
}

export async function updateCommunityPostLikes(postId, delta) {
  await updateDoc(doc(db, "community_posts", postId), {
    likesCount: increment(delta),
    updatedAt: serverTimestamp()
  });
}

export async function updateCommunityPostCommentsCount(postId, delta = 1) {
  await updateDoc(doc(db, "community_posts", postId), {
    commentsCount: increment(delta),
    updatedAt: serverTimestamp()
  });
}

export async function deleteCommunityPostDoc(postId) {
  await deleteDoc(doc(db, "community_posts", postId));
}

export async function createStudySubmissionDoc(profile, { studentCode, className, studyCategory, surahOrTopic, studentNotes }) {
  const validCat = ["QURAN_READING", "HIFZ", "MURAJAAH", "ASSIGNMENT"].includes(studyCategory) ? studyCategory : "HIFZ";
  const subRef = doc(collection(db, "study_submissions"));
  await setDoc(subRef, {
    studentOwnerId: profile.uid,
    studentCode: String(studentCode || profile.schoolIdNo || "DH-S001").toUpperCase().slice(0, 32),
    studentName: String(profile.fullName || "Student").slice(0, 120),
    className: String(className || "General").slice(0, 80),
    studyCategory: validCat,
    surahOrTopic: String(surahOrTopic || "").trim().slice(0, 160),
    studentNotes: String(studentNotes || "").trim().slice(0, 1500),
    status: "SUBMITTED",
    gradeScore: 0,
    teacherFeedback: "",
    reviewedBy: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return subRef.id;
}

export async function gradeStudySubmissionDoc(submissionId, { status, gradeScore, teacherFeedback, reviewedBy }) {
  const validStatus = ["SUBMITTED", "NEEDS_IMPROVEMENT", "VERIFIED", "EXCELLENT"].includes(status) ? status : "VERIFIED";
  await updateDoc(doc(db, "study_submissions", submissionId), {
    status: validStatus,
    gradeScore: Math.max(0, Math.min(100, Number(gradeScore) || 0)),
    teacherFeedback: String(teacherFeedback || "").trim().slice(0, 1500),
    reviewedBy: String(reviewedBy || OWNER_USERNAME).slice(0, 100),
    updatedAt: serverTimestamp()
  });
}

export async function createFeePaymentDoc(profile, { studentCode, studentName, feeType, feePeriodKey, amountNgn, academicYear, paymentDateLabel }) {
  const validType = ["ADMISSION", "MONTHLY", "WALIMA_SAUKA", "ANNUAL", "KHATMUL", "ARREARS"].includes(feeType) ? feeType : "MONTHLY";
  const receiptNumber = `RCP-${Date.now().toString(36).toUpperCase()}`;
  const payRef = doc(collection(db, "users", profile.uid, "fee_payments"));
  await setDoc(payRef, {
    userId: profile.uid,
    receiptNumber,
    studentCode: String(studentCode || "DH-S001").toUpperCase().slice(0, 32),
    studentName: String(studentName || "Student").trim().slice(0, 120),
    feeType: validType,
    feePeriodKey: String(feePeriodKey || "2026-Term1").trim().slice(0, 80),
    amountNgn: Math.max(0, Math.min(100000000, Math.round(Number(amountNgn) || 0))),
    academicYear: String(academicYear || "2026/2027").trim().slice(0, 60),
    paymentDateLabel: String(paymentDateLabel || new Date().toISOString().slice(0, 10)).slice(0, 40),
    receivingOfficer: String(profile.fullName || OWNER_USERNAME).slice(0, 120),
    correctedFlag: false,
    correctionSummary: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return receiptNumber;
}

export async function createDeviceChangeRequestDoc({ uid, schoolIdNo, email, fullName, oldDeviceId, newDeviceId, reason }) {
  const otp = generateSixDigitOtp();
  const { salt, hash } = await sha256SaltedOtp(otp);
  const now = Date.now();
  const reqId = `DCR-${now.toString(36).toUpperCase()}-${Math.random().toString(36).slice(2, 6).toUpperCase()}`;
  await setDoc(doc(db, "device_change_requests", reqId), {
    requestId: reqId,
    requestedByUid: String(uid || "pending"),
    userSchoolId: normalizeSchoolId(schoolIdNo).slice(0, 150),
    userEmail: normalizeEmail(email).slice(0, 150),
    userFullName: String(fullName || email).slice(0, 120),
    oldDeviceId: String(oldDeviceId || "").slice(0, 128),
    currentDeviceLabel: "Bound Device",
    newDeviceId: String(newDeviceId || "").slice(0, 128),
    newDeviceLabel: "Web / Chrome PWA",
    reason: String(reason || "Device change request").slice(0, 300),
    otpHash: hash,
    otpSalt: salt,
    otpExpiresAt: now + 10 * 60 * 1000,
    otpAttempts: 0,
    resendAvailableAt: now + 60 * 1000,
    status: "PENDING",
    createdAtMillis: now,
    resolvedAtMillis: 0,
    resolvedBy: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return { reqId, otp };
}

export async function updateDeviceChangeRequestStatusDoc(reqId, { status, resolvedBy, otpAttempts = 0 }) {
  const valid = ["APPROVED", "REJECTED", "VERIFIED", "EXPIRED"].includes(status) ? status : "APPROVED";
  await updateDoc(doc(db, "device_change_requests", reqId), {
    status: valid,
    resolvedBy: String(resolvedBy || OWNER_USERNAME).slice(0, 120),
    resolvedAtMillis: Date.now(),
    otpAttempts: Math.max(0, Math.min(10, Number(otpAttempts) || 0)),
    updatedAt: serverTimestamp()
  });
}

export async function fetchDeviceChangeRequestDoc(reqId) {
  const snap = await getDoc(doc(db, "device_change_requests", reqId));
  return snap.exists() ? { id: snap.id, ...snap.data() } : null;
}

export function watchDeviceChangeRequest(reqId, onUpdate) {
  if (!reqId) return () => {};
  return onSnapshot(
    doc(db, "device_change_requests", reqId),
    (snap) => {
      if (snap.exists()) onUpdate?.({ id: snap.id, ...snap.data() });
    },
    () => {}
  );
}

export async function restoreDirectorDhD001(currentRegistry) {
  const nextReg = mutateRevokedRegistry(currentRegistry, {
    action: "unrevoke",
    schoolId: "DH-D001"
  });
  await publishRevokedRegistryDoc(nextReg);
  try {
    const ref = doc(db, "portal_accounts", "DH-D001");
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, {
        activeStatus: true,
        ownerApproved: true,
        boundUid: "",
        boundDeviceId: "",
        updatedAt: serverTimestamp()
      });
    }
  } catch (_) {}
  return nextReg;
}

export async function releaseSchoolIdForReassignment(currentRegistry, { schoolId, email = "", userId = "", deviceId = "" }) {
  const cleanId = normalizeSchoolId(schoolId);
  let nextReg = mutateRevokedRegistry(currentRegistry, {
    action: "revoke",
    email,
    userId,
    deviceId
  });
  nextReg = mutateRevokedRegistry(nextReg, {
    action: "unrevoke",
    schoolId: cleanId
  });
  await publishRevokedRegistryDoc(nextReg);
  try {
    const ref = doc(db, "portal_accounts", cleanId);
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, {
        boundUid: "",
        boundDeviceId: "",
        connectedGoogleEmail: "",
        activeStatus: false,
        ownerApproved: false,
        updatedAt: serverTimestamp()
      });
    }
  } catch (_) {}
  return nextReg;
}

export async function publishPwaRemoteConfigDoc(configObj, publishedBy = OWNER_USERNAME) {
  const payloadJson = JSON.stringify(configObj || {}).slice(0, 650000);
  await setDoc(doc(db, "school_config", REMOTE_CONFIG_DOC_ID), {
    payloadJson,
    publishedBy: String(publishedBy || OWNER_USERNAME).slice(0, 100),
    updatedAtMillis: Date.now(),
    updatedAt: serverTimestamp()
  });
}

export async function publishAppReleaseDoc({ latestVersionCode, latestVersionName, minSupportedVersionCode = 0, downloadUrl, releaseNotes = "", isMandatory = false, publishedBy = OWNER_USERNAME }) {
  await setDoc(doc(db, "school_config", APP_RELEASE_DOC_ID), {
    latestVersionCode: Math.max(1, Number(latestVersionCode) || 1),
    latestVersionName: String(latestVersionName || `${latestVersionCode}.0`).slice(0, 40),
    minSupportedVersionCode: Math.max(0, Number(minSupportedVersionCode) || 0),
    downloadUrl: String(downloadUrl || DEFAULT_APK_URL).trim().slice(0, 500),
    releaseNotes: String(releaseNotes || "").trim().slice(0, 1000),
    isMandatory: Boolean(isMandatory),
    preUpdateSyncRequired: true,
    publishedBy: String(publishedBy || OWNER_USERNAME).slice(0, 100),
    publishedAt: Date.now(),
    updatedAt: serverTimestamp()
  });
}

export async function ownerIssuePortalAccount({ schoolIdNo, fullName, email, phone = "", role = "STUDENT", classOrDepartment = "", password, delegatedPermissions = null, actorProfile = null }) {
  const safeRole = role === "SUPER_ADMIN" ? "ADMIN" : String(role || "STUDENT").toUpperCase();
  if (!actorProfile) throw new Error("NOT_SIGNED_IN");
  const docId = normalizeSchoolId(schoolIdNo);
  if (!isValidSchoolIdDocKey(docId)) {
    throw new Error("School ID must be 3–40 letters, digits, '-' or '_'.");
  }
  const { salt, hash } = await hashPbkdf2Password(password);
  const cleanEmail = normalizeEmail(email);
  const defaultPerms = Array.isArray(delegatedPermissions)
    ? delegatedPermissions
    : (ROLE_DEFAULT_PERMISSIONS[safeRole] || []);
  const filteredPerms = [...new Set(defaultPerms)];
  const permsCsv = filteredPerms.join(",").slice(0, 600);

  await setDoc(doc(db, "portal_accounts", docId), {
    schoolIdNo: docId,
    optionalExternalId: docId,
    fullName: String(fullName || "").trim().slice(0, 100),
    email: cleanEmail.slice(0, 150),
    phone: String(phone || "").trim().slice(0, 30),
    role: safeRole,
    branchId: 1,
    linkedStudentCodesCsv: "",
    classOrDepartment: String(classOrDepartment || "").trim().slice(0, 120),
    passwordHash: hash,
    salt,
    boundUid: "",
    boundDeviceId: "",
    connectedGoogleEmail: cleanEmail.slice(0, 150),
    delegatedPermissionsCsv: permsCsv,
    canViewReports: filteredPerms.includes("VIEW_REPORTS"),
    canEditRecords: filteredPerms.includes("EDIT_PROFILES"),
    canApproveRecords: filteredPerms.includes("MANAGE_EXAMS"),
    canDeleteRecords: filteredPerms.includes("DELETE_RECORDS"),
    activeStatus: true,
    ownerApproved: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return docId;
}

export async function syncEmailVerificationToLiveState(profile) {
  if (!profile || !profile.uid || !profile.emailVerifiedOnce) return;
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  let parsed = {};
  if (snap.exists()) {
    try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
    if (
      parsed.emailVerifiedOnce === true &&
      normalizeEmail(parsed.verifiedEmail) === normalizeEmail(profile.email) &&
      normalizeSchoolId(parsed.verifiedSchoolId) === normalizeSchoolId(profile.schoolIdNo)
    ) {
      return;
    }
  }
  parsed.emailVerifiedOnce = true;
  parsed.verifiedEmail = normalizeEmail(profile.email);
  parsed.verifiedSchoolId = normalizeSchoolId(profile.schoolIdNo);
  parsed.verifiedAtMillis = Date.now();
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length > 680000) return;
  if (snap.exists()) {
    await updateDoc(ref, {
      payloadJson: nextJson,
      updatedAt: serverTimestamp()
    });
  } else {
    await setDoc(ref, {
      userId: profile.uid,
      payloadJson: nextJson,
      portalSessionActive: true,
      lastRoute: "home",
      version: 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
}

export async function saveTeacherRecord(profile, { fullName, phone = "", email = "", qualifications = "", assignedClassesSummary = "" }) {
  if (!canAddOrManageTeachers(profile)) {
    const err = new Error("TEACHER_MANAGE_DENIED");
    err.code = "TEACHER_MANAGE_DENIED";
    throw err;
  }
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  let parsed = {};
  if (snap.exists()) {
    try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
  }
  const teachers = Array.isArray(parsed.teachers) ? [...parsed.teachers] : [];
  const record = {
    id: Date.now(),
    fullName: String(fullName || "").trim().slice(0, 120),
    phone: String(phone || "").trim().slice(0, 30),
    email: normalizeEmail(email).slice(0, 150),
    qualifications: String(qualifications || "").trim().slice(0, 160),
    assignedClassesSummary: String(assignedClassesSummary || "").trim().slice(0, 160),
    employmentStatus: "ACTIVE",
    addedBy: String(profile.fullName || OWNER_USERNAME).slice(0, 100),
    addedByRole: profile.role || "SUPER_ADMIN",
    createdAtMillis: Date.now()
  };
  teachers.unshift(record);
  parsed.teachers = teachers.slice(0, 200);
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length > 680000) throw new Error("PAYLOAD_LIMIT");
  if (snap.exists()) {
    await updateDoc(ref, {
      payloadJson: nextJson,
      updatedAt: serverTimestamp()
    });
  } else {
    await setDoc(ref, {
      userId: profile.uid,
      payloadJson: nextJson,
      portalSessionActive: true,
      lastRoute: "classes",
      version: 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
  return record;
}

export async function deleteTeacherRecord(profile, teacherId) {
  if (!profile?.isOwner) {
    const err = new Error("OWNER_ONLY_DELETE_TEACHER");
    err.code = "OWNER_ONLY_DELETE_TEACHER";
    throw err;
  }
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  if (!snap.exists()) return;
  let parsed = {};
  try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
  const teachers = Array.isArray(parsed.teachers) ? parsed.teachers : [];
  parsed.teachers = teachers.filter((t) => Number(t.id) !== Number(teacherId));
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length <= 680000) {
    await updateDoc(ref, {
      payloadJson: nextJson,
      updatedAt: serverTimestamp()
    });
  }
}

export async function saveWorkspaceForwardsNote(profile, forwardRecord) {
  // Persists forwarded item into user's live_state JSON only if doc exists, keeping APK state intact
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  if (!snap.exists()) return;
  const data = snap.data() || {};
  let parsed = {};
  try { parsed = JSON.parse(data.payloadJson || "{}"); } catch (_) { parsed = {}; }
  const messages = Array.isArray(parsed.messages) ? parsed.messages : [];
  messages.unshift({
    id: Date.now(),
    senderName: profile.fullName,
    senderRole: profile.role,
    recipientName: forwardRecord.recipientName,
    recipientId: forwardRecord.recipientId,
    subject: forwardRecord.subject,
    body: forwardRecord.body,
    timestampLabel: new Date().toLocaleString(),
    createdAt: Date.now()
  });
  parsed.messages = messages.slice(0, 120);
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length <= 680000) {
    await updateDoc(ref, {
      payloadJson: nextJson,
      updatedAt: serverTimestamp()
    });
  }
}

export async function setDirectoryUserActiveStatus(targetUid, activeStatus) {
  const cleanUid = String(targetUid || "").trim();
  if (!cleanUid) return false;
  try {
    await updateDoc(doc(db, "users", cleanUid), {
      activeStatus: Boolean(activeStatus),
      updatedAt: serverTimestamp()
    });
    return true;
  } catch (_) {
    return false;
  }
}

const COLLECTION_PERM_MAP = {
  classes: "MANAGE_CLASSES",
  subjects: "MANAGE_CLASSES",
  timetableSlots: "MANAGE_CLASSES",
  announcements: "MANAGE_COMMS",
  calendarEvents: "MANAGE_COMMS",
  schoolDocuments: "MANAGE_DOCUMENTS",
  readingLogs: "MANAGE_QURAN_LOGS",
  hifzRecords: "MANAGE_QURAN_LOGS",
  murajaahLogs: "MANAGE_QURAN_LOGS",
  attendance: "MANAGE_ATTENDANCE",
  exams: "MANAGE_EXAMS",
  examResults: "MANAGE_EXAMS",
  branches: "MANAGE_BRANCHES",
  students: "MANAGE_STUDENTS"
};

export async function saveLiveStateCollectionRecord(profile, collectionKey, record, maxItems = 200) {
  if (!profile || !profile.uid) throw new Error("NOT_SIGNED_IN");
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  let parsed = {};
  if (snap.exists()) {
    try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
  }
  const list = Array.isArray(parsed[collectionKey]) ? [...parsed[collectionKey]] : [];
  const nextRecord = {
    id: record.id || Date.now(),
    ...record,
    createdAt: record.createdAt || Date.now()
  };
  list.unshift(nextRecord);
  parsed[collectionKey] = list.slice(0, maxItems);
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length > 680000) throw new Error("PAYLOAD_LIMIT");
  if (snap.exists()) {
    await updateDoc(ref, { payloadJson: nextJson, updatedAt: serverTimestamp() });
  } else {
    await setDoc(ref, {
      userId: profile.uid,
      payloadJson: nextJson,
      portalSessionActive: true,
      lastRoute: "classes",
      version: 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
  return nextRecord;
}

export async function deleteLiveStateCollectionRecord(profile, collectionKey, recordId) {
  if (!profile?.isOwner) {
    const err = new Error("OWNER_ONLY");
    err.code = "OWNER_ONLY";
    throw err;
  }
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  if (!snap.exists()) return;
  let parsed = {};
  try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
  const list = Array.isArray(parsed[collectionKey]) ? parsed[collectionKey] : [];
  parsed[collectionKey] = list.filter((item) => String(item.id || item.studentCode || item.name || item.title || "") !== String(recordId));
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length <= 680000) {
    await updateDoc(ref, { payloadJson: nextJson, updatedAt: serverTimestamp() });
  }
}

export async function saveSchoolConfigInLiveState(profile, configPatch) {
  if (!profile || !profile.uid) throw new Error("NOT_SIGNED_IN");
  const ref = doc(db, "users", profile.uid, "app_state", LIVE_STATE_DOC_ID);
  const snap = await getDoc(ref);
  let parsed = {};
  if (snap.exists()) {
    try { parsed = JSON.parse(snap.data()?.payloadJson || "{}"); } catch (_) { parsed = {}; }
  }
  const prev = parsed.schoolConfig && typeof parsed.schoolConfig === "object" ? parsed.schoolConfig : {};
  parsed.schoolConfig = { ...prev, ...configPatch };
  const nextJson = JSON.stringify(parsed);
  if (nextJson.length > 680000) throw new Error("PAYLOAD_LIMIT");
  if (snap.exists()) {
    await updateDoc(ref, { payloadJson: nextJson, updatedAt: serverTimestamp() });
  } else {
    await setDoc(ref, {
      userId: profile.uid,
      payloadJson: nextJson,
      portalSessionActive: true,
      lastRoute: "settings",
      version: 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
  return parsed.schoolConfig;
}

export async function saveStudentCloudAndSnapshot(profile, student) {
  if (!profile || !profile.uid) throw new Error("NOT_SIGNED_IN");
  const code = normalizeSchoolId(student.studentCode || generateRandomSchoolId("STUDENT"));
  if (!isValidSchoolIdDocKey(code)) {
    throw new Error("INVALID_SCHOOL_ID");
  }
  const status = ["ACTIVE", "GRADUATED", "TRANSFERRED", "WITHDRAWN", "SUSPENDED"].includes(student.status)
    ? student.status
    : "ACTIVE";
  const record = {
    userId: profile.uid,
    studentCode: code.slice(0, 32),
    fullName: String(student.fullName || "").trim().slice(0, 120),
    gender: String(student.gender || "Male").slice(0, 20),
    parentName: String(student.parentName || "").trim().slice(0, 120),
    parentPhone: String(student.parentPhone || "").trim().slice(0, 30),
    learningLevelName: String(student.learningLevelName || "Hifz").trim().slice(0, 80),
    className: String(student.className || "").trim().slice(0, 80),
    branchName: String(student.branchName || "Main Branch").trim().slice(0, 120),
    admissionDate: String(student.admissionDate || new Date().toISOString().slice(0, 10)).slice(0, 30),
    status,
    arrearsBalanceNgn: Math.max(0, Math.min(100000000, Math.round(Number(student.arrearsBalanceNgn) || 0))),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  await setDoc(doc(db, "users", profile.uid, "students", code), record);
  return { ...record, id: code };
}

export function isOwnerOrDirectorProfile(profile) {
  if (!profile) return false;
  if (profile.isOwner) return true;
  const role = String(profile.role || "").trim().toUpperCase();
  return role === "SUPER_ADMIN" || role === "DIRECTOR";
}

export async function writeAuditLogDoc(profile, { action, studentId = "", targetOwnerUid = "", details = "" }) {
  if (!profile?.uid || !isOwnerOrDirectorProfile(profile)) return null;
  const safeSuffix = String(studentId || "SYS").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 40);
  const logId = `AUD_${Date.now()}_${safeSuffix}`;
  const ref = doc(db, "audit_logs", logId);
  await setDoc(ref, {
    actorUid: profile.uid,
    actorRole: String(profile.role || (profile.isOwner ? "SUPER_ADMIN" : "DIRECTOR")).toUpperCase().slice(0, 40),
    action: String(action || "ACTION").slice(0, 120),
    studentId: String(studentId || "").slice(0, 120),
    targetOwnerUid: String(targetOwnerUid || "").slice(0, 128),
    details: String(details || "").slice(0, 600),
    createdAt: serverTimestamp()
  });
  return logId;
}

export async function saveCertificateDoc(profile, cert, existingId = "") {
  if (!isOwnerOrDirectorProfile(profile)) {
    const err = new Error("OWNER_OR_DIRECTOR_ONLY");
    err.code = "OWNER_OR_DIRECTOR_ONLY";
    throw err;
  }
  const rawNo = String(cert.certificateNumber || `DH-CERT-${String(Date.now()).slice(-6)}`).trim().toUpperCase();
  const safeId = (existingId || rawNo).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 60);
  const ref = doc(db, "certificates", safeId);
  const payload = {
    certificateNumber: rawNo.slice(0, 60),
    studentName: String(cert.studentName || "").trim().slice(0, 120),
    studentCode: String(cert.studentCode || "").trim().toUpperCase().slice(0, 40),
    title: String(cert.title || "Certificate of Excellence").trim().slice(0, 160),
    achievement: String(cert.achievement || "").trim().slice(0, 1200),
    courseName: String(cert.courseName || "").trim().slice(0, 160),
    grade: String(cert.grade || "").trim().slice(0, 80),
    branchName: String(cert.branchName || "Main Branch").trim().slice(0, 120),
    completionDate: String(cert.completionDate || new Date().toISOString().slice(0, 10)).trim().slice(0, 40),
    hijriDate: String(cert.hijriDate || "").trim().slice(0, 60),
    signedByLeft: String(cert.signedByLeft || "Director").trim().slice(0, 120),
    signedByRight: String(cert.signedByRight || "@Darul Hikam 01").trim().slice(0, 120),
    issuerUid: profile.uid,
    issuerRole: String(profile.role || (profile.isOwner ? "SUPER_ADMIN" : "DIRECTOR")).toUpperCase(),
    updatedAt: serverTimestamp()
  };
  if (existingId) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
  }
  await writeAuditLogDoc(profile, {
    action: existingId ? "UPDATE_CERTIFICATE" : "CREATE_CERTIFICATE",
    studentId: payload.studentCode,
    details: `${payload.certificateNumber}: ${payload.title}`
  }).catch(() => {});
  return { ...payload, id: safeId };
}

export async function deleteCertificateDoc(profile, certId, studentCode = "") {
  if (!isOwnerOrDirectorProfile(profile)) {
    const err = new Error("OWNER_OR_DIRECTOR_ONLY");
    err.code = "OWNER_OR_DIRECTOR_ONLY";
    throw err;
  }
  const cleanId = String(certId || "").trim();
  if (!cleanId) return;
  await deleteDoc(doc(db, "certificates", cleanId));
  await writeAuditLogDoc(profile, {
    action: "DELETE_CERTIFICATE",
    studentId: studentCode || cleanId,
    details: `Deleted certificate ${cleanId}`
  }).catch(() => {});
}

export async function promoteOrTransferStudentCloud(profile, student, mode, targetValue, notes = "") {
  if (!isOwnerOrDirectorProfile(profile)) {
    const err = new Error("OWNER_OR_DIRECTOR_ONLY");
    err.code = "OWNER_OR_DIRECTOR_ONLY";
    throw err;
  }
  const code = String(student.studentCode || student.id || "").trim();
  const ownerUid = String(student._ownerUid || student.userId || profile.uid).trim();
  const patch = mode === "TRANSFER"
    ? { branchName: String(targetValue || "Main Branch").trim().slice(0, 120), status: "TRANSFERRED", updatedAt: serverTimestamp() }
    : { learningLevelName: String(targetValue || "Hifz").trim().slice(0, 80), updatedAt: serverTimestamp() };

  // Update exact creator document path
  await updateDoc(doc(db, "users", ownerUid, "students", String(student.id || code)), patch);
  const fromVal = mode === "TRANSFER" ? (student.branchName || "") : (student.learningLevelName || "");
  await writeAuditLogDoc(profile, {
    action: mode === "TRANSFER" ? "TRANSFER_STUDENT" : "PROMOTE_STUDENT",
    studentId: code,
    targetOwnerUid: ownerUid,
    details: `${fromVal} -> ${targetValue}${notes ? " • " + notes : ""}`
  }).catch(() => {});
}

export async function deleteStudentCloudRecord(profile, docId, targetOwnerUid = "") {
  if (!isOwnerOrDirectorProfile(profile)) {
    const err = new Error("OWNER_OR_DIRECTOR_ONLY");
    err.code = "OWNER_OR_DIRECTOR_ONLY";
    throw err;
  }
  const cleanId = String(docId || "").trim();
  if (!cleanId) return;
  const ownerUid = String(targetOwnerUid || profile.uid).trim();
  await deleteDoc(doc(db, "users", ownerUid, "students", cleanId));
  await writeAuditLogDoc(profile, {
    action: "DELETE_STUDENT",
    studentId: cleanId,
    targetOwnerUid: ownerUid,
    details: `Cross-creator removal by ${profile.role || "SUPER_ADMIN"} (${profile.uid})`
  }).catch(() => {});
}

export { addDoc, collection, doc, serverTimestamp };
