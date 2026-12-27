// DH 01 Firebase Web Client (Auth + Firestore Named DB + PBKDF2 + Revocation Registry)
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  signInWithEmailAndPassword,
  signInWithPopup,
  GoogleAuthProvider,
  signOut as fbSignOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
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
const IDB_NAME = "dh01_identity_db";
const IDB_STORE = "meta";
const IDB_DEVICE_KEY = "web_device_id";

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
    const profile = {
      uid: fbUser.uid,
      email: cleanEmail,
      schoolIdNo: OWNER_SCHOOL_ID,
      fullName: userDoc?.fullName || OWNER_USERNAME,
      role: "SUPER_ADMIN",
      branchId: Number(userDoc?.branchId || 1),
      activeStatus: userDoc?.activeStatus !== false,
      ownerApproved: true,
      isOwner: true,
      isAdmin: true,
      emailVerified: isVerifiedOwner,
      deviceId
    };
    if (!profile.activeStatus) {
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
        isAdmin: isAdminRole,
        oldDeviceId: boundDev,
        newDeviceId: deviceId
      };
      throw err;
    }
  }

  return {
    profile: {
      uid: fbUser.uid,
      email: cleanEmail,
      schoolIdNo: normalizeSchoolId(portal.schoolIdNo || cleanId),
      fullName: String(portal.fullName || cleanEmail),
      role,
      branchId: Number(portal.branchId || 1),
      classOrDepartment: String(portal.classOrDepartment || ""),
      linkedStudentCodesCsv: String(portal.linkedStudentCodesCsv || ""),
      activeStatus: true,
      ownerApproved: true,
      isOwner: false,
      isAdmin: isAdminRole,
      emailVerified: Boolean(fbUser.emailVerified),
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

  // 7. Live Students listener
  unsubs.push(
    onSnapshot(
      collection(db, "users", uid, "students"),
      (snap) => {
        const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        handlers.onStudents?.(list);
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

  // 9. Owner/Admin-only live directory & device-change requests
  if (profile.isOwner || profile.isAdmin) {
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

export async function ownerIssuePortalAccount({ schoolIdNo, fullName, email, phone = "", role = "STUDENT", classOrDepartment = "", password }) {
  const docId = normalizeSchoolId(schoolIdNo);
  if (!isValidSchoolIdDocKey(docId)) {
    throw new Error("School ID must be 3–40 letters, digits, '-' or '_'.");
  }
  const safeRole = role === "SUPER_ADMIN" ? "ADMIN" : role;
  const { salt, hash } = await hashPbkdf2Password(password);
  const cleanEmail = normalizeEmail(email);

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
    delegatedPermissionsCsv: "",
    canViewReports: safeRole === "ADMIN" || safeRole === "DIRECTOR" || safeRole === "ACCOUNTANT",
    canEditRecords: safeRole === "ADMIN" || safeRole === "DIRECTOR" || safeRole === "REGISTRAR" || safeRole === "TEACHER",
    canApproveRecords: safeRole === "ADMIN" || safeRole === "DIRECTOR",
    canDeleteRecords: false,
    activeStatus: true,
    ownerApproved: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  return docId;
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

export { addDoc, collection, doc, serverTimestamp };
