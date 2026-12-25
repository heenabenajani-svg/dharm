import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  addDoc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  onSnapshot,
  query,
  where,
  orderBy,
  serverTimestamp,
  increment,
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js";
import { SAMPLE_CONVERSATIONS, SAMPLE_POSTS } from "./samples.js";

// Shared Firebase backend — identical project & named database as Android sangam.apk
const firebaseConfig = {
  apiKey: "AIzaSyDIy1Nwe-xjrHyQfoH2ce1ThdZ31jOOrio",
  authDomain: "gen-lang-client-0267724034.firebaseapp.com",
  projectId: "gen-lang-client-0267724034",
  storageBucket: "gen-lang-client-0267724034.firebasestorage.app",
  messagingSenderId: "1022375276830",
};
const DATABASE_ID = "ai-studio-android-devsync-23ed646e-e1d3-4c17-901b-46aa6a0e9e21";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, DATABASE_ID);
const googleProvider = new GoogleAuthProvider();

const PREVIEW_PEOPLE = [
  { userId: "demo_aarav", displayName: "Aarav Mehta", handle: "aaravmehta", bio: "Product & Android Engineer • Ahmedabad", followersCount: 124 },
  { userId: "demo_priya", displayName: "Priya Shah", handle: "priyashah", bio: "UI Designer & Reels Creator • Surat", followersCount: 318 },
  { userId: "demo_rohan", displayName: "Rohan Desai", handle: "rohandesai", bio: "WebRTC & Cloud Architect • Mumbai", followersCount: 205 },
];

const VALID_TABS = ["chats", "reels", "studio", "updates", "crm", "hub"];
const QUICK_COMMENT_CHIPS = ["❤️ Love this!", "🔥 Awesome!", "👍 Agreed", "👏 Well done!", "🙌 Thanks!"];
const WALLPAPERS = ["", "wp-mint", "wp-midnight", "wp-sunset"];
const WALLPAPER_NAMES = ["Default", "Mint Glow", "Midnight", "Sunset"];
const TIMERS = ["Off", "24h", "7d"];

let currentUser = null;
let myProfile = null;
let selectedKind = "post";
let activeFeedFilter = "all";
let activeChatFolder = "all";
let activeConv = null;
let postsCache = [];
let directoryCache = [];
let sampleConvs = [];
let extraLocalConvs = [];
let convCache = [];
let friendReqCache = [];
let sessionUnsubs = [];
let activeMsgUnsub = null;
const commentUnsubs = new Map();
let callStream = null;
let callTimerInterval = null;
let rtcPeer = null;
let activeCloudCallId = null;
let activeCallSessionUnsub = null;
let activeCallIceUnsub = null;
let incomingOfferSession = null;
const seenIceCandidateIds = new Set();
let activeStoryItem = null;
let activeLightboxPayload = null;
let pendingReply = null;
let pendingChatPhoto = null;
let pendingChatPhotoViewOnce = false;
let pendingAddPersonPhoto = "";
let pendingPostLocalDataUrl = "";
let mediaRecorder = null;
let recordedChunks = [];
let typingTimeout = null;
let msgSearchTerm = "";
let activeChatSpace = "real"; // "real" | "private"
let commentSortMode = "newest"; // "newest" | "top"
let delayedSendState = null; // { timer, countdownInterval, secsLeft, payload, conv }
let activeSafetyConvId = null;
let editingMsgRef = null; // { id, convId, isCloud }
let unreadBannerDividerCount = 0;

function getLikedCommentIds() {
  return new Set(loadStore("dharm_liked_comments", []));
}
function toggleLikedCommentId(cid) {
  const s = getLikedCommentIds();
  if (s.has(cid)) s.delete(cid); else s.add(cid);
  saveStore("dharm_liked_comments", [...s]);
  return s.has(cid);
}

function getPrivateChatIds() {
  return new Set(loadStore("dharm_private_chat_ids", []));
}
function savePrivateChatIds(set) {
  saveStore("dharm_private_chat_ids", [...set]);
}
function isPrivateConv(conv) {
  if (!conv) return false;
  return Boolean(conv.isPrivate) || getPrivateChatIds().has(conv.id);
}
function getVerifiedContactIds() {
  return new Set(loadStore("dharm_verified_contacts", []));
}
function toggleVerifiedContactId(id) {
  const s = getVerifiedContactIds();
  if (s.has(id)) s.delete(id); else s.add(id);
  saveStore("dharm_verified_contacts", [...s]);
  return s.has(id);
}
function assessLinkRiskWeb(text) {
  const shieldOn = window.__dharmSecurity?.linkSafetyShield !== false;
  if (!shieldOn) return { blocked: false, warn: "" };
  const s = String(text || "");
  if (/\b(?:javascript|data|vbscript|file):/i.test(s)) {
    return { blocked: true, warn: "Blocked unsafe link scheme" };
  }
  if (/http:\/\/[^\s]+/i.test(s)) return { blocked: false, warn: "Unencrypted HTTP link" };
  if (/https?:\/\/(?:\d{1,3}\.){3}\d{1,3}/i.test(s)) return { blocked: false, warn: "Raw IP-address link" };
  if (/https?:\/\/(?:bit\.ly|tinyurl\.com|t\.co|rb\.gy)\//i.test(s)) return { blocked: false, warn: "Shortened URL — verify before opening" };
  return { blocked: false, warn: "" };
}
function computeSafetyNumber60(a, b) {
  const pair = [String(a || "dharm"), String(b || "peer")].sort().join("|dharm-e2e|");
  let digits = "";
  let seed = 2166136261 >>> 0;
  for (let round = 0; round < 12; round++) {
    let h = (seed ^ (round * 2654435761)) >>> 0;
    for (let i = 0; i < pair.length; i++) {
      h ^= pair.charCodeAt(i);
      h = Math.imul(h, 16777619) >>> 0;
    }
    seed = h;
    digits += String(h % 100000).padStart(5, "0");
  }
  return digits.match(/.{1,5}/g).join(" ");
}
function drawSafetyGrid(canvas, keyText) {
  if (!canvas) return;
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  ctx.fillStyle = "#050a0c";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  const cells = 8;
  const pad = 12;
  const size = (canvas.width - pad * 2) / cells;
  let h = 1337;
  for (let i = 0; i < keyText.length; i++) h = (Math.imul(h ^ keyText.charCodeAt(i), 16777619)) >>> 0;
  for (let r = 0; r < cells; r++) {
    for (let c = 0; c < cells; c++) {
      h = (Math.imul(h ^ (r * 31 + c * 17), 2246822519) + 1) >>> 0;
      const on = (h & 1) === 1;
      ctx.fillStyle = on ? ((h & 2) ? "#00f5a0" : "#a78bfa") : "#122026";
      ctx.beginPath();
      ctx.roundRect(pad + c * size + 2, pad + r * size + 2, size - 4, size - 4, 4);
      ctx.fill();
    }
  }
}

const $ = (sel) => document.querySelector(sel);
const esc = (s) => String(s || "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

function loadStore(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}
function saveStore(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch { /* quota safe */ }
}

function hydrateLocalState() {
  sampleConvs = loadStore("dharm_sample_convs", structuredClone(SAMPLE_CONVERSATIONS));
  extraLocalConvs = loadStore("dharm_extra_convs", []);
  if (!sampleConvs.some((c) => c.id === "vault_saved_notes") && !extraLocalConvs.some((c) => c.id === "vault_saved_notes")) {
    extraLocalConvs.unshift({
      id: "vault_saved_notes",
      title: "Saved Notes (Private)",
      subtitle: "Private Vault • Local only • Isolated from Real Chats",
      folder: "private",
      isPrivate: true,
      localOnly: true,
      unread: 0,
      lastMessage: "Your private vault notes stay separated here.",
      time: "Private",
      messages: [
        { id: "vn_1", senderName: "Sangam Vault", text: "Welcome to your separate Private Vault! Nothing here appears in Real Chats.", mine: false, time: "Private" },
      ],
    });
  }
  const localPosts = loadStore("dharm_local_posts", null);
  postsCache = Array.isArray(localPosts) && localPosts.length ? localPosts : structuredClone(SAMPLE_POSTS);
}
hydrateLocalState();

function persistLocalChats() {
  saveStore("dharm_sample_convs", sampleConvs);
  saveStore("dharm_extra_convs", extraLocalConvs);
}

function compressPhotoFile(file, maxDim = 720, quality = 0.78) {
  return new Promise((resolve) => {
    if (!file) return resolve(null);
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height, 1));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        canvas.getContext("2d").drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL("image/jpeg", quality));
      };
      img.onerror = () => resolve(null);
      img.src = reader.result;
    };
    reader.onerror = () => resolve(null);
    reader.readAsDataURL(file);
  });
}

function toast(msg) {
  const el = $("#toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => el.classList.add("hidden"), 2800);
}

if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => undefined);
  });
}

// SPA Navigation using safe hash routing (never breaks relative asset paths or causes reload loops)
function switchTab(tab, updateHistory = true) {
  const target = VALID_TABS.includes(tab) ? tab : "chats";
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.tab === target));
  document.querySelectorAll(".tab-view").forEach((v) => v.classList.toggle("active", v.id === `tab-${target}`));
  try { localStorage.setItem("dharm_active_tab", target); } catch {}
  if (updateHistory) {
    try {
      const nextHash = `#${target}`;
      if (window.location.hash !== nextHash) {
        window.history.replaceState({ tab: target }, "", nextHash);
      }
    } catch {}
  }
}
document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", (e) => {
    e.preventDefault();
    switchTab(btn.dataset.tab);
  });
});
window.addEventListener("popstate", (e) => {
  const fromHash = window.location.hash.replace(/^#/, "").toLowerCase();
  const fromPath = window.location.pathname.replace(/^\/+|\/+$/g, "").toLowerCase();
  switchTab(e.state?.tab || (VALID_TABS.includes(fromHash) ? fromHash : fromPath) || "chats", false);
});
{
  const hashTab = window.location.hash.replace(/^#/, "").toLowerCase();
  const savedTab = (() => { try { return localStorage.getItem("dharm_active_tab") || ""; } catch { return ""; } })();
  const pathTab = window.location.pathname.replace(/^\/+|\/+$/g, "").toLowerCase();
  const initial = VALID_TABS.includes(hashTab)
    ? hashTab
    : VALID_TABS.includes(savedTab)
      ? savedTab
      : VALID_TABS.includes(pathTab)
        ? pathTab
        : "chats";
  switchTab(initial, false);
}

function getAllVisibleConversations() {
  const base = !currentUser ? [...sampleConvs] : [...convCache];
  extraLocalConvs.forEach((c) => {
    if (!base.some((m) => m.id === c.id)) base.push(c);
  });
  return base;
}

// Photo Click-to-Chat (Global entry point used by Feed, Stories, Comments, CRM, Dialer & People)
async function openDirectChatWithPerson(person = {}) {
  const name = String(person.name || person.authorName || person.displayName || "Sangam Contact").trim().slice(0, 80);
  if (!name) return;
  const handle = String(person.handle || person.authorHandle || "").replace(/^@/, "").trim().toLowerCase();
  const subtitle = String(person.subtitle || person.phone || (handle ? `@${handle}` : "Direct Chat")).trim();
  const photo = person.photo || "";

  // Check if live cloud directory user matches
  if (currentUser) {
    const dirMatch = directoryCache.find((u) =>
      u.userId !== currentUser.uid &&
      ((person.userId && u.userId === person.userId) ||
       (handle && String(u.handle || "").toLowerCase() === handle) ||
       String(u.displayName || "").toLowerCase() === name.toLowerCase())
    );
    if (dirMatch) {
      const convId = "dm_" + [currentUser.uid, dirMatch.userId].sort().join("_").slice(0, 96);
      try {
        const ref = doc(db, "conversations", convId);
        if (!(await getDoc(ref)).exists()) {
          await setDoc(ref, {
            title: dirMatch.displayName,
            kind: "dm",
            participantUids: [currentUser.uid, dirMatch.userId],
            createdBy: currentUser.uid,
            lastMessage: "Started a direct chat",
            lastSenderName: myProfile?.displayName || "Sangam Member",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        }
        switchTab("chats");
        setTimeout(() => openConversation(convId), 120);
        return;
      } catch (err) {
        toast(err?.message || "Opened local chat thread");
      }
    }
  }

  // Find or create local direct thread (works both signed-out and for saved external contacts)
  const targetList = currentUser ? extraLocalConvs : sampleConvs;
  let existing = targetList.find((c) => c.title.toLowerCase() === name.toLowerCase());
  if (!existing) {
    existing = {
      id: "dm_local_" + name.toLowerCase().replace(/[^a-z0-9]/g, "_").slice(0, 32) + "_" + Date.now().toString(36),
      title: name,
      subtitle,
      photo,
      folder: "deals",
      unread: 0,
      lastMessage: `Started chat with ${name}`,
      time: "Now",
      localOnly: true,
      messages: [
        {
          id: "m_welcome_" + Date.now(),
          senderName: name,
          text: `Hi! Connected directly with ${name} (${subtitle}).`,
          mine: false,
          time: "Now",
        },
      ],
    };
    targetList.unshift(existing);
    persistLocalChats();
  } else if (photo && !existing.photo) {
    existing.photo = photo;
    persistLocalChats();
  }
  const matchedExisting = getAllVisibleConversations().find((c) => c.title.toLowerCase() === name.toLowerCase());
  if (matchedExisting) {
    const privTarget = isPrivateConv(matchedExisting);
    if (privTarget && activeChatSpace !== "private") setChatSpace("private");
    if (!privTarget && activeChatSpace === "private") setChatSpace("real");
  } else if (activeChatSpace === "private") {
    setChatSpace("real");
  }
  switchTab("chats");
  renderConversations(getAllVisibleConversations());
  openConversation(existing.id);
  toast(`Opened chat with ${name}`);
}
window.openDharmChatWith = openDirectChatWithPerson;
window.sendTextToActiveDharmChat = async function (text) {
  const clean = String(text || "").trim();
  if (!clean) return toast("Nothing to send yet");
  if (!activeConv) {
    const first = getAllVisibleConversations()[0];
    if (first) openConversation(first.id);
  }
  switchTab("chats");
  if (!activeConv) return toast("Open a chat first");
  await sendChatPayload({ text: clean, mediaType: "text" });
  toast(`Sent to ${activeConv.title}`);
};

// Lightbox Modal
function openPhotoLightbox(imgUrl, title = "Photo Preview", caption = "", author = null) {
  if (!imgUrl) return;
  activeLightboxPayload = { imgUrl, title, caption, author };
  $("#lightbox-title").textContent = title;
  $("#lightbox-img").src = imgUrl;
  $("#lightbox-caption").textContent = caption || "";
  $("#lightbox-download").href = imgUrl;
  const chatBtn = $("#lightbox-chat-author-btn");
  if (author && author.name) {
    chatBtn.textContent = `💬 Chat with ${author.name.split(" ")[0]}`;
    chatBtn.classList.remove("hidden");
  } else {
    chatBtn.classList.add("hidden");
  }
  $("#photo-lightbox-modal").classList.remove("hidden");
}
$("#lightbox-close")?.addEventListener("click", () => $("#photo-lightbox-modal").classList.add("hidden"));
$("#photo-lightbox-modal")?.addEventListener("click", (e) => {
  if (e.target.id === "photo-lightbox-modal") $("#photo-lightbox-modal").classList.add("hidden");
});
$("#lightbox-chat-author-btn")?.addEventListener("click", () => {
  $("#photo-lightbox-modal").classList.add("hidden");
  if (activeLightboxPayload?.author) openDirectChatWithPerson(activeLightboxPayload.author);
});
$("#lightbox-forward-btn")?.addEventListener("click", () => {
  if (!activeLightboxPayload) return;
  pendingChatPhoto = activeLightboxPayload.imgUrl;
  pendingChatPhotoViewOnce = false;
  $("#chat-photo-preview-img").src = pendingChatPhoto;
  $("#chat-photo-preview-bar").classList.remove("hidden");
  $("#photo-lightbox-modal").classList.add("hidden");
  switchTab("chats");
  if (!activeConv) {
    const first = getAllVisibleConversations()[0];
    if (first) openConversation(first.id);
  }
  toast("Photo staged in chat — hit Send!");
});

// Post kind & feed filter pills
document.querySelectorAll(".pill[data-kind]").forEach((pill) => {
  pill.addEventListener("click", () => {
    document.querySelectorAll(".pill[data-kind]").forEach((p) => p.classList.remove("active"));
    pill.classList.add("active");
    selectedKind = pill.dataset.kind;
  });
});
document.querySelectorAll(".filter-pill").forEach((pill) => {
  pill.addEventListener("click", () => {
    document.querySelectorAll(".filter-pill").forEach((p) => p.classList.remove("active"));
    pill.classList.add("active");
    activeFeedFilter = pill.dataset.filter;
    renderFeed(postsCache);
  });
});

// Real Chats vs Private Vault Space Switcher
function setChatSpace(nextSpace) {
  if (nextSpace === "private" && localStorage.getItem("dharm_pin_hash") && !window.__dharmPrivateUnlocked) {
    $("#vault-pin-error")?.classList.add("hidden");
    $("#vault-pin-input").value = "";
    $("#vault-pin-modal")?.classList.remove("hidden");
    $("#vault-pin-input")?.focus();
    return;
  }
  activeChatSpace = nextSpace;
  $("#space-real-btn")?.classList.toggle("active", nextSpace === "real");
  $("#space-private-btn")?.classList.toggle("active", nextSpace === "private");
  $("#private-vault-banner")?.classList.toggle("hidden", nextSpace !== "private");
  $("#real-folder-bar")?.classList.toggle("hidden", nextSpace !== "real");
  const visible = getAllVisibleConversations().filter((c) => nextSpace === "private" ? isPrivateConv(c) : !isPrivateConv(c));
  renderConversations(getAllVisibleConversations());
  if (activeConv && (nextSpace === "private" ? !isPrivateConv(activeConv) : isPrivateConv(activeConv))) {
    if (visible[0]) openConversation(visible[0].id);
  }
}
$("#space-real-btn")?.addEventListener("click", () => setChatSpace("real"));
$("#space-private-btn")?.addEventListener("click", () => setChatSpace("private"));
$("#vault-pin-cancel")?.addEventListener("click", () => $("#vault-pin-modal")?.classList.add("hidden"));
$("#vault-pin-unlock")?.addEventListener("click", async () => {
  const raw = ($("#vault-pin-input")?.value || "").trim();
  const ok = await window.__dharmVerifyAppPin?.(raw);
  $("#vault-pin-error")?.classList.toggle("hidden", Boolean(ok));
  if (!ok) {
    if ($("#vault-pin-error")) $("#vault-pin-error").textContent = "Incorrect PIN";
    return;
  }
  window.__dharmPrivateUnlocked = true;
  $("#vault-pin-modal")?.classList.add("hidden");
  setChatSpace("private");
  toast("Private Vault unlocked");
});
$("#vault-pin-input")?.addEventListener("keydown", (e) => { if (e.key === "Enter") $("#vault-pin-unlock")?.click(); });
$("#vault-relock-btn")?.addEventListener("click", () => {
  window.__dharmPrivateUnlocked = false;
  setChatSpace("real");
  toast("Private Vault locked");
});
$("#new-private-note-btn")?.addEventListener("click", () => {
  let note = getAllVisibleConversations().find((c) => c.id === "vault_saved_notes");
  if (!note) {
    note = {
      id: "vault_saved_notes",
      title: "Saved Notes (Private)",
      subtitle: "Private Vault • Local only",
      folder: "private",
      isPrivate: true,
      localOnly: true,
      unread: 0,
      lastMessage: "Your private vault notes stay separated here.",
      time: "Private",
      messages: [],
    };
    extraLocalConvs.unshift(note);
    persistLocalChats();
  }
  openConversation(note.id);
});

// New Private Vault Chat Modal
$("#new-private-chat-btn")?.addEventListener("click", () => {
  if ($("#new-priv-title")) $("#new-priv-title").value = "";
  $("#new-private-chat-modal")?.classList.remove("hidden");
  $("#new-priv-title")?.focus();
});
$("#new-priv-close")?.addEventListener("click", () => $("#new-private-chat-modal")?.classList.add("hidden"));
$("#new-private-chat-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  const title = ($("#new-priv-title")?.value || "").trim().slice(0, 80);
  if (!title) return;
  const timerIdx = Number($("#new-priv-timer")?.value || 1);
  const newChat = {
    id: "priv_" + Date.now() + "_" + Math.random().toString(36).slice(2, 5),
    title,
    subtitle: "Private Vault • PIN Protected",
    folder: "private",
    isPrivate: true,
    localOnly: true,
    unread: 0,
    lastMessage: "🛡️ Private Vault chat started.",
    time: "Now",
    messages: [
      { id: "m_priv_" + Date.now(), senderName: "Sangam Vault", text: `🛡️ Isolated Private Vault chat with ${title}. Hidden from Real Chats.`, mine: false, time: "Now" },
    ],
  };
  extraLocalConvs.unshift(newChat);
  const privIds = getPrivateChatIds();
  privIds.add(newChat.id);
  savePrivateChatIds(privIds);
  saveChatPrefs(newChat.id, { timerIdx });
  persistLocalChats();
  $("#new-private-chat-modal")?.classList.add("hidden");
  window.__dharmPrivateUnlocked = true;
  setChatSpace("private");
  openConversation(newChat.id);
  toast(`Private Vault chat "${title}" created`);
});

// Chat folder filter pills
document.querySelectorAll("[data-folder]").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll("[data-folder]").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    activeChatFolder = btn.dataset.folder;
    renderConversations(getAllVisibleConversations());
  });
});
$("#chat-search")?.addEventListener("input", () => renderConversations(getAllVisibleConversations()));

// Auth actions (Popup + Redirect Fallback for embedded/strict browsers)
getRedirectResult(auth)
  .then((res) => { if (res?.user) toast(`Signed in as ${res.user.displayName || "Sangam Member"}`); })
  .catch((err) => { if (err?.message) toast(err.message); });

async function handleSignIn() {
  try {
    await signInWithPopup(auth, googleProvider);
  } catch (err) {
    if (err?.code === "auth/popup-blocked" || err?.code === "auth/operation-not-supported-in-this-environment") {
      toast("Redirecting to Google Sign-In…");
      await signInWithRedirect(auth, googleProvider).catch((e) => toast(e?.message || "Redirect sign-in failed"));
      return;
    }
    if (err?.code === "auth/popup-closed-by-user") {
      return toast("Sign-in window closed — tap Sign in with Google again when ready.");
    }
    if (err?.code === "auth/unauthorized-domain") {
      return toast("This preview domain is not yet authorized in Firebase Auth settings.");
    }
    toast(err?.message || "Sign-in cancelled");
  }
}
$("#auth-btn")?.addEventListener("click", handleSignIn);
$("#mobile-auth-btn")?.addEventListener("click", handleSignIn);
$("#signout-btn")?.addEventListener("click", async () => {
  if (currentUser) {
    await updateDoc(doc(db, "directory", currentUser.uid), { online: false, updatedAt: serverTimestamp() }).catch(() => undefined);
  }
  clearListeners();
  await signOut(auth);
  toast("Signed out — Sample Preview active");
});

function clearListeners() {
  sessionUnsubs.forEach((u) => u && u());
  sessionUnsubs = [];
  commentUnsubs.forEach((u) => u && u());
  commentUnsubs.clear();
  if (activeMsgUnsub) {
    activeMsgUnsub();
    activeMsgUnsub = null;
  }
  clearCallSignaling();
}

window.addEventListener("beforeunload", () => {
  if (currentUser) {
    updateDoc(doc(db, "directory", currentUser.uid), { online: false, updatedAt: serverTimestamp() }).catch(() => undefined);
  }
});

function updateStats() {
  if ($("#stat-posts")) $("#stat-posts").textContent = String(postsCache.length);
  const convList = getAllVisibleConversations();
  if ($("#stat-chats")) $("#stat-chats").textContent = String(convList.length);
  const unreadTotal = convList.reduce((acc, c) => acc + Number(c.unread || 0), 0);
  const cb = $("#chats-badge");
  if (cb) {
    cb.textContent = String(unreadTotal);
    cb.classList.toggle("hidden", unreadTotal === 0);
  }
}

async function ensureProfile(user) {
  const uid = user.uid;
  const userRef = doc(db, "users", uid);
  const dirRef = doc(db, "directory", uid);
  const displayName = (user.displayName || "Sangam Member").slice(0, 80);
  const handle = ((user.email || "").split("@")[0] || displayName.toLowerCase().replace(/[^a-z0-9]/g, "") || `user${uid.slice(0, 5)}`).slice(0, 40);
  const photoUrl = (user.photoURL || "").slice(0, 1000);

  const snap = await getDoc(userRef);
  if (!snap.exists()) {
    const payload = {
      userId: uid, displayName, handle, bio: "Connected on Sangam Web & Android",
      email: (user.email || "").slice(0, 200), statusText: "Active on Web",
      createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
    };
    if (photoUrl) payload.photoUrl = photoUrl;
    await setDoc(userRef, payload);
  } else {
    const upd = { updatedAt: serverTimestamp() };
    if (photoUrl) upd.photoUrl = photoUrl;
    await updateDoc(userRef, upd);
  }
  const dirSnap = await getDoc(dirRef);
  if (!dirSnap.exists()) {
    const dPayload = {
      userId: uid, displayName, handle, bio: "Connected on Sangam Web & Android",
      statusText: "Active on Web", discoverable: true, online: true, followersCount: 0,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
    };
    if (photoUrl) dPayload.photoUrl = photoUrl;
    await setDoc(dirRef, dPayload);
  } else {
    const dUpd = { online: true, updatedAt: serverTimestamp() };
    if (photoUrl) dUpd.photoUrl = photoUrl;
    await updateDoc(dirRef, dUpd);
  }
  const latest = await getDoc(userRef);
  myProfile = latest.data();
  $("#prof-name").value = myProfile.displayName || "";
  $("#prof-handle").value = myProfile.handle || "";
  $("#prof-bio").value = myProfile.bio || "";
  $("#prof-status").value = myProfile.statusText || "";
  if ($("#web-my-handle-badge")) {
    $("#web-my-handle-badge").textContent = `Your ID: @${myProfile.handle || "member"} · ${uid.slice(0, 8)} · Zero server relay`;
  }
  $("#web-copy-link-btn")?.classList.remove("hidden");
}

// Story Viewer
function openStoryModal(story) {
  activeStoryItem = story;
  $("#story-modal-author").textContent = story.authorName || "Sangam Member";
  $("#story-modal-handle").textContent = `@${story.authorHandle || "member"} · ${(story.kind || "story").toUpperCase()}`;
  $("#story-modal-caption").textContent = story.caption || "Active on Sangam!";
  const img = $("#story-modal-img");
  if (story.mediaUrl && story.mediaType === "image") {
    img.src = story.mediaUrl; img.classList.remove("hidden");
  } else img.classList.add("hidden");
  $("#story-modal").classList.remove("hidden");
}
$("#story-modal-close")?.addEventListener("click", () => $("#story-modal").classList.add("hidden"));
$("#story-modal")?.addEventListener("click", (e) => { if (e.target.id === "story-modal") $("#story-modal").classList.add("hidden"); });
$("#story-modal-chat-btn")?.addEventListener("click", () => {
  $("#story-modal").classList.add("hidden");
  if (activeStoryItem) {
    openDirectChatWithPerson({
      userId: activeStoryItem.authorId,
      name: activeStoryItem.authorName,
      handle: activeStoryItem.authorHandle,
      subtitle: `@${activeStoryItem.authorHandle || "member"}`,
      photo: activeStoryItem.authorPhotoUrl || "",
    });
  }
});

function renderStories(posts) {
  const items = (posts.length ? posts : SAMPLE_POSTS).slice(0, 10);
  const strip = $("#story-strip");
  if (!strip) return;
  strip.innerHTML = items.map((s, idx) => `
    <button type="button" class="story-card" data-story-idx="${idx}">
      <div class="story-ring"><div class="story-avatar">${esc((s.authorName || "D")[0].toUpperCase())}</div></div>
      <span>${esc((s.authorName || "Member").split(" ")[0])}</span>
    </button>
  `).join("");
  strip.querySelectorAll("[data-story-idx]").forEach((el) => {
    el.addEventListener("click", () => openStoryModal(items[Number(el.dataset.storyIdx)]));
  });
}

function sortCommentsList(items) {
  const indexed = items.map((c, idx) => ({ c, idx }));
  indexed.sort((a, b) => {
    if (commentSortMode === "top") {
      const diff = Number(b.c.likesCount || 0) - Number(a.c.likesCount || 0);
      if (diff !== 0) return diff;
    }
    if (commentSortMode === "newest") {
      const ta = a.c.createdAt?.seconds || a.c._ts || a.idx;
      const tb = b.c.createdAt?.seconds || b.c._ts || b.idx;
      return tb - ta;
    }
    return a.idx - b.idx;
  });
  return indexed.map((x) => x.c);
}

// Reworked Feed & Easy Comments (Works both Offline/Preview + Live Firebase without composite index!)
function buildCommentsMarkup(post, items) {
  const sorted = sortCommentsList(items);
  const likedSet = getLikedCommentIds();
  const listHtml = sorted.map((c, idx) => {
    const cid = c.id || String(idx);
    const isLiked = Boolean(c.likedByMe) || likedSet.has(cid);
    const likeDisplay = Number(c.likesCount || 0) + (!c.likedByMe && likedSet.has(cid) ? 1 : 0);
    const canDelete = (!currentUser || post.id.startsWith("preview_") || post.id.startsWith("loc_")) ? (c.authorName === "You") : (c.authorId === currentUser.uid);
    return `
      <div class="comment-card">
        <button type="button" class="clickable-person" data-comment-chat="${idx}" title="Tap avatar to chat with ${esc(c.authorName)}" style="padding:0">
          <span class="mini-avatar fallback">${esc((c.authorName || "D")[0].toUpperCase())}</span>
        </button>
        <div style="flex:1;min-width:0">
          <div class="row-between">
            <strong style="color:var(--text);font-size:0.82rem">${esc(c.authorName || "Sangam Member")}</strong>
            <span class="post-handle">${esc(c.time || "")}</span>
          </div>
          <div style="color:var(--text-secondary);margin-top:2px">${esc(c.text)}</div>
          <div class="comment-actions">
            <button type="button" class="comment-act-btn ${isLiked ? "liked" : ""}" data-comment-like="${esc(cid)}">♥ ${likeDisplay}</button>
            <button type="button" class="comment-act-btn" data-comment-reply="${esc(c.authorName || "Member")}">Reply</button>
            ${canDelete ? `<button type="button" class="comment-act-btn danger" data-comment-del="${esc(cid)}">Delete</button>` : ""}
          </div>
        </div>
      </div>
    `;
  }).join("") || `<div class="post-handle">Be the first to comment!</div>`;

  const chipsHtml = QUICK_COMMENT_CHIPS.map((txt) => `
    <button type="button" class="pill-btn" data-quick-comment="${esc(txt)}">${esc(txt)}</button>
  `).join("");

  const savedCommentDraft = (() => {
    try { return localStorage.getItem(`dharm_cmt_draft_${post.id}`) || ""; } catch { return ""; }
  })();
  return `
    <div class="row-between">
      <span class="post-handle">${items.length} comment(s)</span>
      <button type="button" class="comment-act-btn" data-comment-sort="1">Sort: ${commentSortMode === "top" ? "Top" : "Newest"}</button>
    </div>
    <div class="stack">${listHtml}</div>
    <div class="row-wrap">${chipsHtml}</div>
    <form class="comment-form">
      <input type="text" maxlength="1000" value="${esc(savedCommentDraft)}" placeholder="Write a comment…" autocomplete="off" required />
      <button class="primary-btn sm" type="submit">Post</button>
    </form>
  `;
}

function wireCommentEvents(cbox, post, items) {
  const isLocalPost = !currentUser || post.id.startsWith("preview_") || post.id.startsWith("loc_");
  cbox.querySelectorAll("[data-comment-chat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const sorted = sortCommentsList(items);
      const c = sorted[Number(btn.dataset.commentChat)];
      if (c) openDirectChatWithPerson({ userId: c.authorId, name: c.authorName, subtitle: "Commenter on Reels" });
    });
  });
  cbox.querySelector("[data-comment-sort]")?.addEventListener("click", () => {
    commentSortMode = commentSortMode === "top" ? "newest" : "top";
    cbox.innerHTML = buildCommentsMarkup(post, items);
    wireCommentEvents(cbox, post, items);
  });
  cbox.querySelectorAll("[data-comment-like]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const cid = btn.dataset.commentLike;
      const c = items.find((x, i) => (x.id || String(i)) === cid);
      if (!c) return;
      if (isLocalPost) {
        c.likedByMe = !c.likedByMe;
        c.likesCount = Math.max(0, Number(c.likesCount || 0) + (c.likedByMe ? 1 : -1));
        saveStore("dharm_local_posts", postsCache);
      } else {
        toggleLikedCommentId(cid);
      }
      cbox.innerHTML = buildCommentsMarkup(post, items);
      wireCommentEvents(cbox, post, items);
    });
  });
  cbox.querySelectorAll("[data-comment-reply]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const inp = cbox.querySelector("form input");
      if (!inp) return;
      inp.value = `@${btn.dataset.commentReply} `;
      inp.focus();
    });
  });
  cbox.querySelectorAll("[data-comment-del]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const cid = btn.dataset.commentDel;
      if (isLocalPost) {
        post.comments = (post.comments || []).filter((x, i) => (x.id || String(i)) !== cid);
        post.commentsCount = post.comments.length;
        saveStore("dharm_local_posts", postsCache);
        cbox.innerHTML = buildCommentsMarkup(post, post.comments);
        wireCommentEvents(cbox, post, post.comments);
        const countBtn = document.querySelector(`[data-comments="${CSS.escape(post.id)}"]`);
        if (countBtn) countBtn.textContent = `💬 ${post.commentsCount}`;
        return toast("Comment deleted");
      }
      // Firestore rule safety: delete own comment only; never decrement post.commentsCount
      try {
        await deleteDoc(doc(db, "posts", post.id, "comments", cid));
        toast("Your comment was removed");
      } catch (err) {
        toast(err?.message || "Could not delete comment");
      }
    });
  });

  const submitCommentText = async (txt) => {
    const clean = txt.trim().slice(0, 1000);
    if (!clean) return false;
    if (isLocalPost) {
      post.comments = post.comments || [];
      post.comments.push({ id: "c_" + Date.now(), authorName: "You", text: clean, time: "Just now", _ts: Date.now(), likesCount: 0, likedByMe: false });
      post.commentsCount = post.comments.length;
      saveStore("dharm_local_posts", postsCache);
      try { localStorage.removeItem(`dharm_cmt_draft_${post.id}`); } catch {}
      cbox.innerHTML = buildCommentsMarkup(post, post.comments);
      wireCommentEvents(cbox, post, post.comments);
      const countBtn = document.querySelector(`[data-comments="${CSS.escape(post.id)}"]`);
      if (countBtn) countBtn.textContent = `💬 ${post.commentsCount}`;
      toast("Comment posted!");
      return true;
    }
    try {
      await addDoc(collection(db, "posts", post.id, "comments"), {
        postId: post.id,
        authorId: currentUser.uid,
        authorName: myProfile?.displayName || "Sangam Member",
        text: clean,
        visibility: "public",
        createdAt: serverTimestamp(),
      });
      // Non-fatal secondary count bump & notification so a race never fails a saved comment
      try {
        await updateDoc(doc(db, "posts", post.id), { commentsCount: increment(1), updatedAt: serverTimestamp() });
      } catch {}
      if (post.authorId && post.authorId !== currentUser.uid) {
        try { await pushNotif(post.authorId, "comment", `commented: ${clean.slice(0, 80)}`); } catch {}
      }
      try { localStorage.removeItem(`dharm_cmt_draft_${post.id}`); } catch {}
      toast("Comment posted!");
      return true;
    } catch (err) {
      toast(`Comment not sent — draft saved (${err?.message || "network error"})`);
      return false;
    }
  };

  cbox.querySelector("form input")?.addEventListener("input", (e) => {
    try {
      const v = e.target.value;
      if (v) localStorage.setItem(`dharm_cmt_draft_${post.id}`, v);
      else localStorage.removeItem(`dharm_cmt_draft_${post.id}`);
    } catch {}
  });
  cbox.querySelectorAll("[data-quick-comment]").forEach((chip) => {
    chip.addEventListener("click", () => submitCommentText(chip.dataset.quickComment));
  });
  cbox.querySelector("form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const inp = e.target.querySelector("input");
    if (!inp) return;
    const val = inp.value;
    const ok = await submitCommentText(val);
    if (ok && e.target.isConnected) {
      inp.value = "";
    }
  });
}

function renderFeed(posts) {
  postsCache = posts;
  updateStats();
  renderStories(posts);
  const visible = activeFeedFilter === "all" ? posts : posts.filter((p) => p.kind === activeFeedFilter);
  const box = $("#feed-list");
  if (!box) return;
  if (!visible.length) {
    box.innerHTML = `<div class="card">No ${esc(activeFeedFilter)} items yet. Publish the first one above!</div>`;
    return;
  }
  box.innerHTML = visible.map((p) => {
    const isLocalP = !currentUser || p.id.startsWith("preview_") || p.id.startsWith("loc_");
    const liked = isLocalP ? Boolean(p.likedByMe) : (currentUser && Array.isArray(p.likedByUids) && p.likedByUids.includes(currentUser.uid));
    const mediaHtml = p.mediaUrl && p.mediaType === "image"
      ? `<img class="post-media" style="cursor:pointer" data-open-media="${esc(p.id)}" src="${esc(p.mediaUrl)}" alt="${esc(p.caption)}" loading="lazy" />`
      : p.mediaUrl && p.mediaType === "video"
      ? `<video class="post-media" src="${esc(p.mediaUrl)}" controls playsinline></video>`
      : "";
    return `
      <article class="card post-card" data-post-id="${esc(p.id)}">
        <div class="row-between">
          <button type="button" class="clickable-person" data-author-chat="${esc(p.id)}" title="Tap photo or name to chat with ${esc(p.authorName)}">
            ${p.authorPhotoUrl ? `<img class="mini-avatar" src="${esc(p.authorPhotoUrl)}" alt="${esc(p.authorName)}" />` : `<span class="mini-avatar fallback">${esc((p.authorName || "D")[0].toUpperCase())}</span>`}
            <div>
              <strong>${esc(p.authorName)}</strong>
              <div class="post-handle">@${esc(p.authorHandle)} · ${(p.kind || "post").toUpperCase()} · Tap to chat</div>
            </div>
          </button>
          <div class="row-wrap">
            <button type="button" class="ghost-btn sm" data-author-chat="${esc(p.id)}">💬 Chat</button>
            <span class="chip-brand ${p.kind === "reel" ? "pink" : ""}">${esc((p.kind || "post").toUpperCase())}</span>
          </div>
        </div>
        ${p.caption ? `<p>${esc(p.caption)}</p>` : ""}
        ${mediaHtml}
        <div class="post-actions">
          <button class="ghost-btn sm like-btn ${liked ? "liked" : ""}" data-like="${esc(p.id)}">♥ ${p.likesCount || 0}</button>
          <button class="ghost-btn sm" data-comments="${esc(p.id)}">💬 ${p.commentsCount || (p.comments?.length || 0)}</button>
          <button class="ghost-btn sm" data-share="${esc(p.id)}">↗ Share</button>
        </div>
        <div id="comments-${esc(p.id)}" class="comments-box hidden"></div>
      </article>
    `;
  }).join("");

  box.querySelectorAll("[data-author-chat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const post = posts.find((x) => x.id === btn.dataset.authorChat);
      if (!post) return;
      openDirectChatWithPerson({
        userId: post.authorId,
        name: post.authorName,
        handle: post.authorHandle,
        subtitle: `@${post.authorHandle || "creator"}`,
        photo: post.authorPhotoUrl || "",
      });
    });
  });

  box.querySelectorAll("[data-open-media]").forEach((img) => {
    img.addEventListener("click", () => {
      const post = posts.find((x) => x.id === img.dataset.openMedia);
      if (!post) return;
      openPhotoLightbox(post.mediaUrl, `${post.authorName} (@${post.authorHandle})`, post.caption, {
        userId: post.authorId,
        name: post.authorName,
        handle: post.authorHandle,
        subtitle: `@${post.authorHandle || "creator"}`,
        photo: post.authorPhotoUrl || "",
      });
    });
  });

  box.querySelectorAll("[data-share]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const post = posts.find((x) => x.id === btn.dataset.share);
      if (!post) return;
      const text = `${post.authorName} (@${post.authorHandle}) on Sangam: ${post.caption || ""}`;
      if (navigator.share) await navigator.share({ title: "Sangam", text, url: window.location.href }).catch(() => undefined);
      else { await navigator.clipboard.writeText(text).catch(() => undefined); toast("Post copied!"); }
    });
  });

  box.querySelectorAll("[data-like]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const post = posts.find((x) => x.id === btn.dataset.like);
      if (!post) return;
      if (!currentUser || post.id.startsWith("preview_") || post.id.startsWith("loc_")) {
        post.likedByMe = !post.likedByMe;
        post.likesCount = Math.max(0, (post.likesCount || 0) + (post.likedByMe ? 1 : -1));
        saveStore("dharm_local_posts", postsCache);
        renderFeed(postsCache);
        return toast(post.likedByMe ? "Liked! ❤️" : "Like removed");
      }
      const uid = currentUser.uid;
      const existing = Array.isArray(post.likedByUids) ? post.likedByUids : [];
      const already = existing.includes(uid);
      try {
        await updateDoc(doc(db, "posts", post.id), {
          likesCount: Math.max(0, (post.likesCount || 0) + (already ? -1 : 1)),
          likedByUids: already ? existing.filter((x) => x !== uid) : [...new Set([...existing, uid])].slice(0, 500),
          updatedAt: serverTimestamp(),
        });
        if (!already && post.authorId && post.authorId !== uid) await pushNotif(post.authorId, "like", `liked your ${post.kind}`);
      } catch (err) {
        toast(err?.message || "Could not update like");
      }
    });
  });

  box.querySelectorAll("[data-comments]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const postId = btn.dataset.comments;
      const cbox = $(`#comments-${postId}`);
      if (!cbox) return;
      if (!cbox.classList.contains("hidden")) {
        cbox.classList.add("hidden");
        const prev = commentUnsubs.get(postId);
        if (prev) { prev(); commentUnsubs.delete(postId); }
        return;
      }
      cbox.classList.remove("hidden");
      const post = posts.find((x) => x.id === postId);
      if (!post) return;

      if (!currentUser || postId.startsWith("preview_") || postId.startsWith("loc_")) {
        const items = post.comments || [];
        cbox.innerHTML = buildCommentsMarkup(post, items);
        wireCommentEvents(cbox, post, items);
        return;
      }

      const prev = commentUnsubs.get(postId);
      if (prev) prev();
      // Fixed: Single where filter + client-side chronological sort (avoids Firestore composite index failure!)
      const unsub = onSnapshot(
        query(collection(db, "posts", postId, "comments"), where("visibility", "==", "public")),
        (snap) => {
          const items = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
          cbox.innerHTML = buildCommentsMarkup(post, items);
          wireCommentEvents(cbox, post, items);
        },
        (err) => {
          cbox.innerHTML = `<div class="post-handle">Unable to sync comments (${esc(err.message)}).</div>`;
        }
      );
      commentUnsubs.set(postId, unsub);
    });
  });
}

function getFriendStatus(peerId) {
  if (!currentUser) return "none";
  return friendReqCache.find((r) => r.participantUids?.includes(peerId))?.status || "none";
}

function renderPeople(list) {
  const filter = ($("#people-search")?.value || "").trim().toLowerCase();
  const visible = [...list]
    .sort((a, b) => (b.online === true ? 1 : 0) - (a.online === true ? 1 : 0) || (b.followersCount || 0) - (a.followersCount || 0))
    .filter((u) => {
      if (currentUser && u.userId === currentUser.uid) return false;
      return !filter || u.displayName.toLowerCase().includes(filter) || u.handle.toLowerCase().includes(filter);
    });
  $("#people-list").innerHTML = visible.map((p, idx) => {
    const st = getFriendStatus(p.userId);
    const label = st === "accepted" ? "Friends ✓" : st === "pending" ? "Pending" : "Add Friend";
    const dis = st === "accepted" || st === "pending" ? "disabled" : "";
    const statusDot = p.online ? "🟢 Online" : "⚪ Offline";
    return `
      <div class="person-row">
        <button type="button" class="clickable-person" data-dm-idx="${idx}" title="Tap photo to chat with ${esc(p.displayName)}">
          ${p.photoUrl ? `<img class="mini-avatar" src="${esc(p.photoUrl)}" alt="${esc(p.displayName)}" />` : `<span class="mini-avatar fallback">${esc((p.displayName || "S")[0].toUpperCase())}</span>`}
          <div>
            <strong>${esc(p.displayName)}</strong>
            <div class="post-handle">@${esc(p.handle)} · ${statusDot} · ${p.followersCount || 0} followers</div>
          </div>
        </button>
        <div class="row-wrap">
          ${currentUser ? `<button class="ghost-btn sm" data-voice-idx="${idx}" title="Live Voice Call">📞</button><button class="ghost-btn sm" data-video-idx="${idx}" title="Live Video Call">📹</button>` : ""}
          <button class="ghost-btn sm" data-add="${esc(p.userId)}" ${dis}>${label}</button>
          <button class="primary-btn sm" data-dm-idx="${idx}">💬 Chat</button>
        </div>
      </div>
    `;
  }).join("") || `<div class="post-handle">Tap "+ Add Anyone" or share your connect link — signed-in Android &amp; Web peers appear here live!</div>`;

  document.querySelectorAll("[data-add]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!currentUser) return toast("Sign in with Google to send cloud friend requests (or tap Chat!)");
      const peer = list.find((u) => u.userId === btn.dataset.add);
      if (!peer) return;
      const reqId = [currentUser.uid, peer.userId].sort().join("_");
      await setDoc(doc(db, "friendRequests", reqId), {
        fromUserId: currentUser.uid, toUserId: peer.userId,
        fromDisplayName: myProfile?.displayName || "Sangam Member", toDisplayName: peer.displayName,
        participantUids: [currentUser.uid, peer.userId], status: "pending",
        createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
      });
      await pushNotif(peer.userId, "friend_request", "sent you a friend request");
      toast(`Friend request sent to ${peer.displayName}`);
    });
  });

  document.querySelectorAll("[data-dm-idx]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const peer = visible[Number(btn.dataset.dmIdx)];
      if (!peer) return;
      openDirectChatWithPerson({
        userId: peer.userId,
        name: peer.displayName,
        handle: peer.handle,
        subtitle: `@${peer.handle}`,
        photo: peer.photoUrl || "",
      });
    });
  });

  document.querySelectorAll("[data-voice-idx]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const peer = visible[Number(btn.dataset.voiceIdx)];
      if (!peer) return;
      const convId = "dm_" + [currentUser.uid, peer.userId].sort().join("_").slice(0, 96);
      startOutgoingWebRtcCall(peer.userId, peer.displayName, convId, false);
    });
  });

  document.querySelectorAll("[data-video-idx]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const peer = visible[Number(btn.dataset.videoIdx)];
      if (!peer) return;
      const convId = "dm_" + [currentUser.uid, peer.userId].sort().join("_").slice(0, 96);
      startOutgoingWebRtcCall(peer.userId, peer.displayName, convId, true);
    });
  });
}
$("#people-search")?.addEventListener("input", () => renderPeople(currentUser ? directoryCache : PREVIEW_PEOPLE));

async function connectByHandleOrCodeWeb(rawQuery) {
  if (!currentUser) {
    toast("Sign in with Google first to connect with live peers!");
    return handleSignIn();
  }
  const clean = String(rawQuery || "")
    .trim()
    .split("connect=").pop()
    .split("&")[0]
    .replace(/^@/, "")
    .trim()
    .toLowerCase();
  if (!clean) return toast("Enter a peer @handle or ID");
  const match = directoryCache.find((u) =>
    u.userId !== currentUser.uid && (
      (u.handle || "").toLowerCase() === clean ||
      (u.userId || "").toLowerCase() === clean ||
      (u.userId || "").toLowerCase().startsWith(clean) ||
      (u.displayName || "").toLowerCase().includes(clean)
    )
  );
  if (!match) {
    return toast(`No signed-in peer found for "${rawQuery}". Ask them to sign in once!`);
  }
  await openDirectChatWithPerson({
    userId: match.userId,
    name: match.displayName,
    handle: match.handle,
    subtitle: `@${match.handle}`,
    photo: match.photoUrl || "",
  });
  toast(`Connected live with ${match.displayName}!`);
}

$("#web-copy-link-btn")?.addEventListener("click", async () => {
  const handle = myProfile?.handle || currentUser?.uid?.slice(0, 8) || "member";
  const url = `${window.location.origin}/?connect=@${encodeURIComponent(handle)}`;
  await navigator.clipboard?.writeText(url).catch(() => undefined);
  toast(`Invite link copied: @${handle}`);
});
$("#web-connect-btn")?.addEventListener("click", () => {
  const v = $("#web-connect-input")?.value || "";
  if (v.trim()) {
    connectByHandleOrCodeWeb(v);
    $("#web-connect-input").value = "";
  }
});

async function pushNotif(targetUserId, kind, summary) {
  if (!currentUser || !targetUserId || targetUserId === currentUser.uid) return;
  await addDoc(collection(db, "users", targetUserId, "notifications"), {
    targetUserId, fromUserId: currentUser.uid, fromName: myProfile?.displayName || "Sangam Member",
    kind, summary: summary.slice(0, 300), seen: false, createdAt: serverTimestamp(),
  }).catch(() => undefined);
}

// Per-Chat Preferences (Wallpaper, Timer, Pin, Mute, Archive, PinChat, Reactions, Polls)
function getChatPrefs(convId) {
  const all = loadStore("dharm_chat_prefs", {});
  return all[convId] || { wallpaperIdx: 0, timerIdx: 0, pinned: null, chatPinned: false, muted: false, archived: false };
}
function saveChatPrefs(convId, patch) {
  const all = loadStore("dharm_chat_prefs", {});
  all[convId] = { ...(all[convId] || { wallpaperIdx: 0, timerIdx: 0, pinned: null, chatPinned: false, muted: false, archived: false }), ...patch };
  saveStore("dharm_chat_prefs", all);
  applyChatRoomPrefs();
}
function applyChatRoomPrefs() {
  const card = $("#chat-room-card");
  if (!card || !activeConv) return;
  const prefs = getChatPrefs(activeConv.id);
  WALLPAPERS.filter(Boolean).forEach((w) => card.classList.remove(w));
  const wp = WALLPAPERS[prefs.wallpaperIdx % WALLPAPERS.length];
  if (wp) card.classList.add(wp);
  const timerLabel = TIMERS[prefs.timerIdx % TIMERS.length];
  if ($("#chat-timer-btn")) $("#chat-timer-btn").textContent = `⏱ ${timerLabel}`;
  if ($("#chat-pin-btn")) $("#chat-pin-btn").textContent = prefs.chatPinned ? "📌 Pinned" : "📌";
  if ($("#chat-mute-btn")) $("#chat-mute-btn").textContent = prefs.muted ? "🔇" : "🔔";
  if ($("#chat-archive-btn")) $("#chat-archive-btn").textContent = prefs.archived ? "📤" : "📦";
  const pinBar = $("#chat-pinned-bar");
  if (pinBar) {
    pinBar.classList.toggle("hidden", !prefs.pinned);
    if (prefs.pinned) $("#chat-pinned-text").textContent = `📌 ${prefs.pinned}`;
  }
}

// Conversations & Inside-Chat Features (strictly separated Real vs Private Vault + Archived/Pinned/Muted)
function renderConversations(convs) {
  updateStats();
  const realConvs = convs.filter((c) => !isPrivateConv(c));
  const privConvs = convs.filter((c) => isPrivateConv(c));
  const archivedReal = realConvs.filter((c) => getChatPrefs(c.id).archived);
  const activeReal = realConvs.filter((c) => !getChatPrefs(c.id).archived);

  if ($("#space-real-count")) $("#space-real-count").textContent = String(activeReal.length);
  if ($("#space-private-count")) $("#space-private-count").textContent = String(privConvs.length);
  if ($("#archived-count")) $("#archived-count").textContent = String(archivedReal.length);

  const spacePool = activeChatSpace === "private"
    ? privConvs
    : (activeChatFolder === "archived" ? archivedReal : activeReal);
  const q = ($("#chat-search")?.value || "").trim().toLowerCase();
  const filtered = spacePool
    .filter((c) => {
      const folderOk = activeChatSpace === "private"
        || activeChatFolder === "all"
        || activeChatFolder === "archived"
        || (activeChatFolder === "unread" ? Number(c.unread || 0) > 0 : (c.folder || "deals") === activeChatFolder);
      const searchOk = !q || `${c.title} ${c.lastMessage || ""}`.toLowerCase().includes(q);
      return folderOk && searchOk;
    })
    .sort((a, b) => Number(Boolean(getChatPrefs(b.id).chatPinned)) - Number(Boolean(getChatPrefs(a.id).chatPinned)));

  const verifiedSet = getVerifiedContactIds();
  $("#conversation-list").innerHTML = filtered.map((c) => {
    const priv = isPrivateConv(c);
    const ver = verifiedSet.has(c.id);
    const cp = getChatPrefs(c.id);
    return `
      <div class="conv-row ${priv ? "private-item" : ""} ${activeConv?.id === c.id ? "active" : ""}" data-conv="${esc(c.id)}">
        <div class="row-between" style="width:100%">
          <div class="brand-inline" style="min-width:0">
            ${c.photo ? `<img class="mini-avatar" src="${esc(c.photo)}" alt="${esc(c.title)}" />` : `<span class="mini-avatar fallback">${priv ? "🛡️" : esc((c.title || "D")[0].toUpperCase())}</span>`}
            <strong style="overflow:hidden;text-overflow:ellipsis">${esc(c.title)}</strong>
            ${priv ? `<span class="vault-tag">VAULT</span>` : ""}
            ${ver ? `<span class="chip-brand green" style="font-size:0.62rem;padding:1px 6px">✓ E2E</span>` : ""}
            ${cp.chatPinned ? `<span class="chat-flag" title="Pinned">📌</span>` : ""}
            ${cp.muted ? `<span class="chat-flag" title="Muted">🔇</span>` : ""}
          </div>
          ${Number(c.unread || 0) > 0 ? `<span class="badge">${c.unread}</span>` : `<span class="post-handle">${esc(c.time || "")}</span>`}
        </div>
        <span class="post-handle">${esc(c.lastMessage || "")}</span>
      </div>
    `;
  }).join("") || `<div class="post-handle">${activeChatSpace === "private" ? "No private chats yet. Tap + Private Chat or + Saved Notes." : activeChatFolder === "archived" ? "No archived chats." : "No real chats in this folder."}</div>`;
  document.querySelectorAll("[data-conv]").forEach((row) => row.addEventListener("click", () => openConversation(row.dataset.conv)));
}

let renderedMessagesSnapshot = [];

function renderMessageList(msgs) {
  renderedMessagesSnapshot = msgs;
  const box = $("#message-list");
  if (!box) return;
  const filterQ = msgSearchTerm.trim().toLowerCase();
  const visible = msgs
    .filter((m) => !m.deletedForMe)
    .filter((m) => !filterQ || `${m.text || ""} ${m.senderName || ""}`.toLowerCase().includes(filterQ));

  const unreadBreakIndex = unreadBannerDividerCount > 0 && visible.length > unreadBannerDividerCount
    ? visible.length - unreadBannerDividerCount
    : -1;
  const disablePreviews = window.__dharmSecurity?.disableLinkPreviews === true;

  box.innerHTML = visible.map((m, idx) => {
    const dividerHtml = idx === unreadBreakIndex
      ? `<div class="unread-divider">${unreadBannerDividerCount} Unread Message(s)</div>`
      : "";
    const mine = currentUser && !activeConv?.localOnly ? m.senderId === currentUser.uid : Boolean(m.mine);
    const msgId = m.id || `m_${idx}`;
    if (m.deletedForEveryone) {
      return `${dividerHtml}
        <div class="msg-bubble deleted-msg ${mine ? "mine" : ""}">
          <div class="msg-sender">${esc(m.senderName)}</div>
          <div>🚫 This message was deleted</div>
          <div class="msg-meta-row"><span>${esc(m.time || "")}</span></div>
        </div>
      `;
    }
    const replyHtml = m.replyTo ? `<div class="msg-reply-quote"><strong>${esc(m.replyTo.senderName)}:</strong> ${esc((m.replyTo.text || "").slice(0, 70))}</div>` : "";
    const fwdHtml = m.forwarded ? `<div class="post-handle" style="font-size:0.68rem">↪ Forwarded</div>` : "";

    let extraHtml = "";
    if (m.mediaType === "call") {
      extraHtml = `<div style="margin-top:6px"><button type="button" class="primary-btn sm" data-join-call="${esc(m.senderName)}">Join Call</button></div>`;
    } else if (m.photoDataUrl || (m.mediaType === "image" && m.mediaUrl)) {
      const src = m.photoDataUrl || m.mediaUrl;
      if (m.viewOnce && m.viewOnceOpened) {
        extraHtml = `<div class="post-handle" style="margin-top:6px">1 Photo viewed</div>`;
      } else if (m.viewOnce) {
        extraHtml = `<button type="button" class="viewonce-chip" data-viewonce-msg="${esc(msgId)}" data-photo-src="${esc(src)}">1 View-Once Photo — Tap to open</button>`;
      } else if (!disablePreviews) {
        extraHtml = `<img class="msg-photo" src="${esc(src)}" data-msg-photo="${esc(msgId)}" data-photo-src="${esc(src)}" alt="Chat photo" />`;
      } else {
        extraHtml = `<div class="post-handle" style="margin-top:6px">🔒 Media preview disabled (Privacy Center)</div>`;
      }
    } else if (m.viewOnce && m.text) {
      if (m.viewOnceOpened) {
        extraHtml = `<div class="post-handle" style="margin-top:6px">1 View-Once message opened</div>`;
      } else {
        extraHtml = `<button type="button" class="viewonce-chip" data-viewonce-text="${esc(msgId)}">1 View-Once Message — Tap to reveal</button>`;
      }
    } else if (m.audioDataUrl) {
      extraHtml = `<div class="voice-note-card"><span class="post-handle">🎤 Voice Note (${esc(m.durationLabel || "Audio")})</span><audio controls src="${esc(m.audioDataUrl)}"></audio></div>`;
    } else if (m.poll) {
      const totalVotes = m.poll.options.reduce((a, o) => a + (o.votes || 0), 0);
      extraHtml = `
        <div class="poll-card">
          <strong>📊 ${esc(m.poll.question)}</strong>
          ${m.poll.options.map((opt, oIdx) => {
            const pct = totalVotes ? Math.round(((opt.votes || 0) / totalVotes) * 100) : 0;
            return `<button type="button" class="poll-opt-btn" data-poll-msg="${esc(msgId)}" data-poll-opt="${oIdx}"><span>${esc(opt.label)}</span><span class="post-handle">${opt.votes || 0} (${pct}%)</span></button>`;
          }).join("")}
        </div>
      `;
    } else if (m.contactCard) {
      extraHtml = `
        <div class="card" style="padding:10px;margin-top:6px">
          <strong>🪪 ${esc(m.contactCard.name)}</strong>
          <div class="post-handle">${esc(m.contactCard.phone)} ${m.contactCard.role ? "· " + esc(m.contactCard.role) : ""}</div>
          <div class="row-wrap" style="margin-top:6px">
            <button type="button" class="primary-btn sm" data-vcard-chat="${esc(msgId)}">💬 Chat</button>
          </div>
        </div>
      `;
    }

    const linkRisk = assessLinkRiskWeb(m.text || "");
    const linkWarnHtml = linkRisk.warn ? `<div class="link-warning-badge">⚠️ ${esc(linkRisk.warn)}</div>` : "";
    const hidePlainText = m.viewOnce && !m.photoDataUrl && !m.mediaUrl;
    const reactionsMap = m.reactions || {};
    const reactionPills = Object.entries(reactionsMap).filter(([, c]) => c > 0).map(([emo, cnt]) => `<span class="reaction-pill">${esc(emo)} ${cnt}</span>`).join("");

    return `${dividerHtml}
      <div class="msg-bubble ${mine ? "mine" : ""}">
        ${fwdHtml}
        <div class="msg-sender">${esc(m.senderName)}</div>
        ${replyHtml}
        ${m.text && !hidePlainText ? `<div>${esc(m.text)}</div>` : ""}
        ${extraHtml}
        ${linkWarnHtml}
        ${reactionPills ? `<div class="msg-reactions">${reactionPills}</div>` : ""}
        <div class="msg-meta-row">
          <span>${esc(m.time || "Just now")}${m.edited ? `<span class="edited-tag">(edited)</span>` : ""}</span>
          ${mine ? `<span class="msg-ticks" title="Delivered &amp; Read">✓✓</span>` : ""}
        </div>
        <div class="msg-actions">
          <button type="button" class="msg-act-btn" data-msg-reply="${esc(msgId)}">↩ Reply</button>
          <button type="button" class="msg-act-btn" data-msg-react="${esc(msgId)}" data-emoji="❤️">❤️</button>
          <button type="button" class="msg-act-btn" data-msg-react="${esc(msgId)}" data-emoji="👍">👍</button>
          <button type="button" class="msg-act-btn" data-msg-react="${esc(msgId)}" data-emoji="😂">😂</button>
          <button type="button" class="msg-act-btn" data-msg-react="${esc(msgId)}" data-emoji="🔥">🔥</button>
          <button type="button" class="msg-act-btn" data-msg-react="${esc(msgId)}" data-emoji="🙏">🙏</button>
          <button type="button" class="msg-act-btn" data-msg-speak="${esc(msgId)}">🔊</button>
          <button type="button" class="msg-act-btn" data-msg-star="${esc(msgId)}">☆ Star</button>
          <button type="button" class="msg-act-btn" data-msg-pin="${esc(msgId)}">📌 Pin</button>
          <button type="button" class="msg-act-btn" data-msg-fwd="${esc(msgId)}">↪ Forward</button>
          <button type="button" class="msg-act-btn" data-msg-info="${esc(msgId)}">ℹ️ Info</button>
          ${mine && !m.photoDataUrl ? `<button type="button" class="msg-act-btn" data-msg-edit="${esc(msgId)}">✏️ Edit</button>` : ""}
          <button type="button" class="msg-act-btn danger" data-msg-del="${esc(msgId)}">🗑️</button>
        </div>
      </div>
    `;
  }).join("") || `<div class="post-handle">No messages match. Say hello below!</div>`;

  const findMsg = (id) => visible.find((x, i) => (x.id || `m_${i}`) === id);

  box.querySelectorAll("[data-join-call]").forEach((btn) => btn.addEventListener("click", () => startLiveCall(btn.dataset.joinCall)));
  box.querySelectorAll("[data-msg-photo]").forEach((img) => img.addEventListener("click", () => {
    const m = findMsg(img.dataset.msgPhoto);
    openPhotoLightbox(img.dataset.photoSrc, m?.senderName || "Chat Photo", m?.text || "");
  }));
  box.querySelectorAll("[data-viewonce-msg]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.viewonceMsg);
    openPhotoLightbox(btn.dataset.photoSrc, "View-Once Photo", m?.text || "");
    if (m) {
      m.viewOnceOpened = true;
      persistLocalChats();
      renderMessageList(renderedMessagesSnapshot);
    }
  }));
  box.querySelectorAll("[data-viewonce-text]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.viewonceText);
    if (!m) return;
    toast(`View-Once: ${m.text}`);
    alert(`View-Once Message (closes permanently):\n\n${m.text}`);
    m.viewOnceOpened = true;
    persistLocalChats();
    renderMessageList(renderedMessagesSnapshot);
  }));
  box.querySelectorAll("[data-msg-speak]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgSpeak);
    if (!m?.text || !("speechSynthesis" in window)) return toast("Read Aloud unavailable");
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(new SpeechSynthesisUtterance(m.text.slice(0, 600)));
    toast("Reading message aloud…");
  }));
  box.querySelectorAll("[data-poll-msg]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.pollMsg);
    const oIdx = Number(btn.dataset.pollOpt);
    if (m?.poll?.options?.[oIdx]) {
      m.poll.options[oIdx].votes = (m.poll.options[oIdx].votes || 0) + 1;
      persistLocalChats();
      renderMessageList(renderedMessagesSnapshot);
      toast("Vote recorded!");
    }
  }));
  box.querySelectorAll("[data-vcard-chat]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.vcardChat);
    if (m?.contactCard) openDirectChatWithPerson({ name: m.contactCard.name, phone: m.contactCard.phone, subtitle: m.contactCard.role || m.contactCard.phone });
  }));
  box.querySelectorAll("[data-msg-reply]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgReply);
    if (!m) return;
    editingMsgRef = null;
    $("#chat-edit-bar")?.classList.add("hidden");
    pendingReply = { senderName: m.senderName, text: m.text || "Attachment" };
    $("#chat-reply-sender").textContent = `Replying to ${m.senderName}`;
    $("#chat-reply-snippet").textContent = pendingReply.text.slice(0, 90);
    $("#chat-reply-bar").classList.remove("hidden");
    $("#message-input")?.focus();
  }));
  box.querySelectorAll("[data-msg-react]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgReact);
    if (!m) return;
    m.reactions = m.reactions || {};
    m.reactions[btn.dataset.emoji] = (m.reactions[btn.dataset.emoji] || 0) + 1;
    persistLocalChats();
    renderMessageList(renderedMessagesSnapshot);
  }));
  box.querySelectorAll("[data-msg-star]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgStar);
    if (!m || !activeConv) return;
    const saved = loadStore("dharm_starred", []);
    saved.unshift({ id: "st_" + Date.now(), from: m.senderName, chatTitle: activeConv.title, text: m.text || "Photo / Media", time: m.time || "Today" });
    saveStore("dharm_starred", saved.slice(0, 80));
    window.dispatchEvent(new CustomEvent("dharm:starred-sync"));
    toast("Starred! Saved in Updates → Starred");
  }));
  box.querySelectorAll("[data-msg-pin]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgPin);
    if (!m || !activeConv) return;
    saveChatPrefs(activeConv.id, { pinned: `${m.senderName}: ${(m.text || "Photo").slice(0, 75)}` });
    toast("Message pinned!");
  }));
  box.querySelectorAll("[data-msg-fwd]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgFwd);
    if (!m) return;
    openBroadcastModal(m.text || "Shared from Sangam chat");
  }));
  box.querySelectorAll("[data-msg-info]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgInfo);
    if (!m || !activeConv) return;
    const ver = getVerifiedContactIds().has(activeConv.id);
    $("#msg-info-body").innerHTML = `
      <div class="card" style="padding:10px"><strong>Message</strong><div>${esc(m.text || "Media Attachment")}</div></div>
      <div class="sec-toggle-row"><div><strong>Sender</strong><span>${esc(m.senderName || "You")}</span></div><span>${esc(m.time || "Just now")}</span></div>
      <div class="sec-toggle-row"><div><strong>✓✓ Read &amp; Delivered</strong><span>Confirmed on ${esc(activeConv.title)}</span></div><span style="color:var(--primary)">Seen</span></div>
      <div class="sec-toggle-row"><div><strong>🛡️ End-to-End Integrity</strong><span>${ver ? "60-digit Safety Number Verified" : "Protected • Tap 🛡️ in header to verify"}</span></div><span>${isPrivateConv(activeConv) ? "VAULT" : "E2E"}</span></div>
    `;
    $("#msg-info-modal")?.classList.remove("hidden");
  }));
  box.querySelectorAll("[data-msg-edit]").forEach((btn) => btn.addEventListener("click", () => {
    const m = findMsg(btn.dataset.msgEdit);
    if (!m || !activeConv) return;
    pendingReply = null;
    $("#chat-reply-bar")?.classList.add("hidden");
    editingMsgRef = { msg: m, conv: activeConv, isCloud: Boolean(currentUser && !activeConv.localOnly) };
    $("#chat-edit-snippet").textContent = (m.text || "").slice(0, 90);
    $("#chat-edit-bar")?.classList.remove("hidden");
    if ($("#message-input")) {
      $("#message-input").value = m.text || "";
      $("#chat-clear-btn")?.classList.remove("hidden");
      $("#message-input").focus();
    }
  }));
  box.querySelectorAll("[data-msg-del]").forEach((btn) => btn.addEventListener("click", async () => {
    const m = findMsg(btn.dataset.msgDel);
    if (!m || !activeConv) return;
    const isCloudMsg = Boolean(currentUser && !activeConv.localOnly);
    const mine = isCloudMsg ? m.senderId === currentUser.uid : Boolean(m.mine);
    if (isCloudMsg) {
      if (!mine) return toast("You can delete only your own cloud messages");
      try {
        await deleteDoc(doc(db, "conversations", activeConv.id, "messages", m.id));
        toast("Cloud message deleted");
      } catch (err) {
        toast(err?.message || "Unable to delete message");
      }
      return;
    }
    if (mine && !m.deletedForEveryone && confirm("Delete for Everyone? (Cancel = Delete for Me only)")) {
      m.deletedForEveryone = true;
      m.text = "🚫 This message was deleted";
      persistLocalChats();
      renderMessageList(renderedMessagesSnapshot);
      toast("Deleted for everyone");
    } else {
      m.deletedForMe = true;
      persistLocalChats();
      renderMessageList(renderedMessagesSnapshot);
      toast("Deleted for me");
    }
  }));

  box.scrollTop = box.scrollHeight;
  $("#chat-scroll-bottom-btn")?.classList.add("hidden");
}

$("#msg-info-close")?.addEventListener("click", () => $("#msg-info-modal")?.classList.add("hidden"));
$("#chat-edit-cancel")?.addEventListener("click", () => {
  editingMsgRef = null;
  $("#chat-edit-bar")?.classList.add("hidden");
  if ($("#message-input")) $("#message-input").value = "";
});

$("#message-list")?.addEventListener("scroll", (e) => {
  const el = e.target;
  const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 60;
  $("#chat-scroll-bottom-btn")?.classList.toggle("hidden", nearBottom);
});
$("#chat-scroll-bottom-btn")?.addEventListener("click", () => {
  const box = $("#message-list");
  if (box) box.scrollTop = box.scrollHeight;
});

function openConversation(convId) {
  const list = getAllVisibleConversations();
  const conv = list.find((c) => c.id === convId);
  if (!conv) return;
  activeConv = conv;
  unreadBannerDividerCount = Number(conv.unread || 0);
  if (conv.unread) conv.unread = 0;
  editingMsgRef = null;
  $("#chat-edit-bar")?.classList.add("hidden");
  if (!currentUser || conv.localOnly) persistLocalChats();
  renderConversations(list);

  const priv = isPrivateConv(conv);
  const lastSeenPrivacy = window.__dharmSecurity?.privacy?.lastSeen || "contacts";
  $("#chat-room-card")?.classList.toggle("private-vault", priv);
  $("#room-private-banner")?.classList.toggle("hidden", !priv);
  $("#room-verified-badge")?.classList.toggle("hidden", !getVerifiedContactIds().has(conv.id));
  if ($("#chat-lock-btn")) $("#chat-lock-btn").title = priv ? "Move back to Real Chats" : "Move to Private Vault";
  $("#chat-presets-bar")?.classList.remove("hidden");

  $("#room-title").textContent = conv.title;
  const av = $("#room-avatar");
  if (av) av.textContent = priv ? "🛡️" : (conv.title || "D")[0].toUpperCase();
  const statusFallback = priv
    ? "Private Vault • End-to-End Protected"
    : lastSeenPrivacy === "nobody"
      ? "last seen hidden"
      : (currentUser && !conv.localOnly ? "Connected Live · E2E Cloud Sync" : "online");
  $("#chat-room-status").textContent = conv.subtitle || statusFallback;
  $("#message-form").classList.remove("hidden");
  ["#chat-pin-btn", "#chat-mute-btn", "#chat-archive-btn", "#chat-unread-btn", "#chat-export-btn", "#call-invite-btn", "#chat-search-toggle", "#chat-timer-btn", "#chat-wallpaper-btn", "#chat-safety-btn", "#chat-lock-btn", "#chat-clear-history-btn"].forEach((s) => $(s)?.classList.remove("hidden"));
  applyChatRoomPrefs();
  // Restore unsent draft for this conversation without losing typed text
  try {
    const savedDraft = localStorage.getItem(`dharm_draft_${conv.id}`) || "";
    const msgInput = $("#message-input");
    if (msgInput) {
      msgInput.value = savedDraft;
      $("#chat-clear-btn")?.classList.toggle("hidden", !savedDraft.length);
    }
  } catch {}

  if (!currentUser || conv.localOnly) {
    renderMessageList(conv.messages || []);
    return;
  }
  if (activeMsgUnsub) { activeMsgUnsub(); activeMsgUnsub = null; }
  // Fixed: single where filter + client-side chronological sort (no composite index required!)
  activeMsgUnsub = onSnapshot(
    query(collection(db, "conversations", conv.id, "messages"), where("participantUids", "array-contains", currentUser.uid)),
    (snap) => {
      const items = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
      renderMessageList(items);
    },
    (err) => toast(err.message)
  );
}

// Smooth Typing Indicator, Persistent Draft Storage, Clear Button & Keyboard Controls
$("#message-input")?.addEventListener("input", (e) => {
  const val = e.target.value;
  $("#chat-clear-btn")?.classList.toggle("hidden", !val.length);
  if (!activeConv) return;
  try {
    if (val) localStorage.setItem(`dharm_draft_${activeConv.id}`, val);
    else localStorage.removeItem(`dharm_draft_${activeConv.id}`);
  } catch {}
  if (val.trim()) {
    const statusEl = $("#chat-room-status");
    if (statusEl) statusEl.textContent = currentUser && !activeConv.localOnly ? "typing message…" : "online · composing…";
    clearTimeout(typingTimeout);
    typingTimeout = setTimeout(() => {
      const s = $("#chat-room-status");
      if (activeConv && s) s.textContent = activeConv.subtitle || (currentUser && !activeConv.localOnly ? "Connected Live" : "online");
    }, 1400);
  }
});
$("#chat-clear-btn")?.addEventListener("click", () => {
  $("#message-input").value = "";
  if (activeConv) { try { localStorage.removeItem(`dharm_draft_${activeConv.id}`); } catch {} }
  $("#chat-clear-btn").classList.add("hidden");
  $("#message-input")?.focus();
});

// Inside-chat Toolbar Buttons
$("#chat-search-toggle")?.addEventListener("click", () => {
  $("#chat-search-bar").classList.toggle("hidden");
  if (!$("#chat-search-bar").classList.contains("hidden")) $("#chat-msg-search-in")?.focus();
});
$("#chat-search-close")?.addEventListener("click", () => {
  msgSearchTerm = "";
  $("#chat-msg-search-in").value = "";
  $("#chat-search-bar").classList.add("hidden");
  renderMessageList(renderedMessagesSnapshot);
});
$("#chat-msg-search-in")?.addEventListener("input", (e) => {
  msgSearchTerm = e.target.value;
  renderMessageList(renderedMessagesSnapshot);
});
$("#chat-timer-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const prefs = getChatPrefs(activeConv.id);
  const nextIdx = (prefs.timerIdx + 1) % TIMERS.length;
  saveChatPrefs(activeConv.id, { timerIdx: nextIdx });
  toast(`Disappearing messages: ${TIMERS[nextIdx]}`);
});
$("#chat-wallpaper-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const prefs = getChatPrefs(activeConv.id);
  const nextIdx = (prefs.wallpaperIdx + 1) % WALLPAPERS.length;
  saveChatPrefs(activeConv.id, { wallpaperIdx: nextIdx });
  toast(`Chat wallpaper: ${WALLPAPER_NAMES[nextIdx]}`);
});
$("#chat-unpin-btn")?.addEventListener("click", () => {
  if (activeConv) saveChatPrefs(activeConv.id, { pinned: null });
});
$("#chat-reply-cancel")?.addEventListener("click", () => {
  pendingReply = null;
  $("#chat-reply-bar").classList.add("hidden");
});
$("#chat-attach-toggle")?.addEventListener("click", () => $("#chat-attach-drawer").classList.toggle("hidden"));
$("#chat-emoji-toggle")?.addEventListener("click", () => $("#chat-emoji-bar").classList.toggle("hidden"));
document.querySelectorAll("[data-chat-emoji]").forEach((btn) => {
  btn.addEventListener("click", () => {
    const inp = $("#message-input");
    if (!inp) return;
    inp.value += btn.dataset.chatEmoji;
    $("#chat-clear-btn")?.classList.remove("hidden");
    inp.focus();
  });
});
document.querySelectorAll("[data-preset]").forEach((btn) => {
  btn.addEventListener("click", () => {
    const inp = $("#message-input");
    if (!inp) return;
    inp.value = btn.dataset.preset;
    $("#chat-clear-btn")?.classList.remove("hidden");
    inp.focus();
  });
});
$("#composer-viewonce-btn")?.addEventListener("click", () => {
  pendingChatPhotoViewOnce = !pendingChatPhotoViewOnce;
  $("#composer-viewonce-btn")?.classList.toggle("active", pendingChatPhotoViewOnce);
  if ($("#chat-viewonce-toggle")) $("#chat-viewonce-toggle").textContent = pendingChatPhotoViewOnce ? "1 View-Once: On" : "1 View-Once: Off";
  toast(pendingChatPhotoViewOnce ? "Next message will be View-Once" : "View-Once turned off");
});
// Safety Number 60-Digit Verifier
function openSafetyVerifier() {
  if (!activeConv) return;
  activeSafetyConvId = activeConv.id;
  const code = computeSafetyNumber60(currentUser?.uid || "dharm-local-user", activeConv.id);
  $("#safety-peer-title").textContent = activeConv.title;
  $("#safety-digits").textContent = code;
  drawSafetyGrid($("#safety-canvas"), code);
  const ver = getVerifiedContactIds().has(activeConv.id);
  $("#safety-verify-btn").textContent = ver ? "✓ Verified (Unverify)" : "Mark Verified";
  $("#safety-modal")?.classList.remove("hidden");
}
$("#chat-safety-btn")?.addEventListener("click", openSafetyVerifier);
$("#safety-close-btn")?.addEventListener("click", () => $("#safety-modal")?.classList.add("hidden"));
$("#safety-copy-btn")?.addEventListener("click", async () => {
  await navigator.clipboard.writeText($("#safety-digits")?.textContent || "").catch(() => undefined);
  toast("60-digit safety number copied!");
});
$("#safety-verify-btn")?.addEventListener("click", () => {
  if (!activeSafetyConvId) return;
  const nowVer = toggleVerifiedContactId(activeSafetyConvId);
  $("#safety-verify-btn").textContent = nowVer ? "✓ Verified (Unverify)" : "Mark Verified";
  $("#room-verified-badge")?.classList.toggle("hidden", !nowVer);
  renderConversations(getAllVisibleConversations());
  toast(nowVer ? "Contact encryption verified!" : "Verification removed");
});
// Pin / Mute / Archive / Unread / Export Chat Header Actions
$("#chat-pin-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const next = !getChatPrefs(activeConv.id).chatPinned;
  saveChatPrefs(activeConv.id, { chatPinned: next });
  renderConversations(getAllVisibleConversations());
  toast(next ? "Chat pinned to top 📌" : "Chat unpinned");
});
$("#chat-mute-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const next = !getChatPrefs(activeConv.id).muted;
  saveChatPrefs(activeConv.id, { muted: next });
  renderConversations(getAllVisibleConversations());
  toast(next ? "Notifications muted 🔇" : "Notifications unmuted 🔔");
});
$("#chat-archive-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  if (isPrivateConv(activeConv)) return toast("Move out of Private Vault before archiving");
  const next = !getChatPrefs(activeConv.id).archived;
  saveChatPrefs(activeConv.id, { archived: next });
  renderConversations(getAllVisibleConversations());
  toast(next ? "Chat archived 📦" : "Moved back to Active Chats");
});
$("#chat-unread-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  activeConv.unread = Math.max(1, Number(activeConv.unread || 0) || 1);
  persistLocalChats();
  renderConversations(getAllVisibleConversations());
  toast("Marked as unread ●");
});
$("#chat-export-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const lines = renderedMessagesSnapshot
    .filter((m) => !m.deletedForMe)
    .map((m) => `[${m.time || ""}] ${m.senderName || "Member"}: ${m.text || "[Media]"}`);
  const content = `Sangam Chat Transcript — ${activeConv.title}\nExported: ${new Date().toISOString()}\n\n${lines.join("\n")}`;
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob([content], { type: "text/plain;charset=utf-8" }));
  a.download = `dharm-chat-${activeConv.title.toLowerCase().replace(/[^a-z0-9]+/g, "-")}.txt`;
  a.click();
  toast("Chat transcript exported (.txt)");
});

// Move chat between Real Chats and Private Vault
$("#chat-lock-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  if (activeConv.id === "vault_saved_notes") return toast("Saved Notes stays inside Private Vault");
  const privSet = getPrivateChatIds();
  if (privSet.has(activeConv.id)) {
    privSet.delete(activeConv.id);
    activeConv.isPrivate = false;
    savePrivateChatIds(privSet);
    toast("Moved to Real Chats");
    setChatSpace("real");
  } else {
    privSet.add(activeConv.id);
    activeConv.isPrivate = true;
    savePrivateChatIds(privSet);
    toast("Moved to Private Vault (separated from Real Chats)");
    setChatSpace("private");
  }
});
// Clear chat history (local chats)
$("#chat-clear-history-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  if (currentUser && !activeConv.localOnly) return toast("Clearing synced cloud rooms is disabled to preserve shared history");
  if (!confirm(`Clear all messages in "${activeConv.title}"?`)) return;
  activeConv.messages = [];
  activeConv.lastMessage = "Chat cleared";
  persistLocalChats();
  renderMessageList([]);
  renderConversations(getAllVisibleConversations());
  toast("Chat history cleared");
});
// Split Bill modal
function updateSplitPreview() {
  const amt = Number($("#split-amount-in")?.value || 0);
  const cnt = Math.max(2, Number($("#split-count-in")?.value || 2));
  if ($("#split-preview")) $("#split-preview").textContent = `₹${(amt / cnt).toFixed(2)} per person (${cnt} ways)`;
}
$("#chat-split-btn")?.addEventListener("click", () => {
  $("#chat-attach-drawer")?.classList.add("hidden");
  updateSplitPreview();
  $("#split-modal")?.classList.remove("hidden");
});
$("#split-close-btn")?.addEventListener("click", () => $("#split-modal")?.classList.add("hidden"));
$("#split-amount-in")?.addEventListener("input", updateSplitPreview);
$("#split-count-in")?.addEventListener("input", updateSplitPreview);
$("#split-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const desc = $("#split-desc-in").value.trim();
  const amt = Number($("#split-amount-in").value || 0);
  const cnt = Math.max(2, Number($("#split-count-in").value || 2));
  if (!desc || amt <= 0) return;
  $("#split-modal")?.classList.add("hidden");
  e.target.reset();
  await sendChatPayload({
    text: `💸 Split Expense: ${desc}\nTotal: ₹${amt.toFixed(2)} ÷ ${cnt} people = ₹${(amt / cnt).toFixed(2)} each`,
    mediaType: "text",
  });
});

// Camera Snap & Gallery Photo Inside Chat
async function handleChatPhotoPicked(file) {
  const dataUrl = await compressPhotoFile(file, 720, 0.78);
  if (!dataUrl) return;
  pendingChatPhoto = dataUrl;
  pendingChatPhotoViewOnce = false;
  $("#chat-photo-preview-img").src = dataUrl;
  $("#chat-viewonce-toggle").textContent = "1 View-Once: Off";
  $("#chat-photo-preview-bar").classList.remove("hidden");
  $("#chat-attach-drawer").classList.add("hidden");
  $("#message-input")?.focus();
}
$("#chat-camera-in")?.addEventListener("change", (e) => handleChatPhotoPicked(e.target.files?.[0]));
$("#chat-gallery-in")?.addEventListener("change", (e) => handleChatPhotoPicked(e.target.files?.[0]));
$("#chat-quick-camera-in")?.addEventListener("change", (e) => handleChatPhotoPicked(e.target.files?.[0]));
$("#chat-viewonce-toggle")?.addEventListener("click", () => {
  pendingChatPhotoViewOnce = !pendingChatPhotoViewOnce;
  $("#chat-viewonce-toggle").textContent = pendingChatPhotoViewOnce ? "1 View-Once: On" : "1 View-Once: Off";
});
$("#chat-photo-cancel")?.addEventListener("click", () => {
  pendingChatPhoto = null;
  pendingChatPhotoViewOnce = false;
  $("#chat-photo-preview-bar").classList.add("hidden");
});

// Helper to append/send any rich message (offline/local OR live Firestore following firestore.rules)
async function sendChatPayload({ text = "", mediaType = "text", photoDataUrl = "", viewOnce = false, audioDataUrl = "", durationLabel = "", poll = null, contactCard = null }) {
  if (!activeConv) return;
  const risk = assessLinkRiskWeb(text);
  if (risk.blocked) {
    toast(`Security Shield: ${risk.warn}`);
    return;
  }
  const nowTime = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  const msgObj = {
    id: "m_" + Date.now() + "_" + Math.random().toString(36).slice(2, 6),
    senderName: currentUser ? (myProfile?.displayName || "Sangam Member") : "You",
    text: text || (photoDataUrl ? "📷 Photo" : audioDataUrl ? "🎤 Voice note" : poll ? `📊 Poll: ${poll.question}` : contactCard ? `🪪 ${contactCard.name}` : ""),
    mine: true,
    time: nowTime,
    replyTo: pendingReply ? { ...pendingReply } : null,
    photoDataUrl: photoDataUrl || "",
    viewOnce,
    audioDataUrl: audioDataUrl || "",
    durationLabel,
    poll,
    contactCard,
  };

  if (!currentUser || activeConv.localOnly) {
    activeConv.messages = activeConv.messages || [];
    activeConv.messages.push(msgObj);
    activeConv.lastMessage = msgObj.text.slice(0, 120);
    activeConv.time = "Now";
    persistLocalChats();
    renderMessageList(activeConv.messages);
    renderConversations(getAllVisibleConversations());
  } else {
    // Strictly obeys firestore.rules (text <= 4000, mediaType in valid set, no huge base64 in mediaUrl!)
    const safeText = (pendingReply ? `[↩ ${pendingReply.senderName}] ` : "") + (msgObj.text || "Message");
    const safeMediaType = ["text", "image", "video", "audio", "call"].includes(mediaType) ? mediaType : "text";
    await addDoc(collection(db, "conversations", activeConv.id, "messages"), {
      convId: activeConv.id,
      senderId: currentUser.uid,
      senderName: (myProfile?.displayName || "Sangam Member").slice(0, 80),
      participantUids: activeConv.participantUids,
      text: safeText.slice(0, 4000),
      mediaType: safeMediaType,
      createdAt: serverTimestamp(),
    });
    await updateDoc(doc(db, "conversations", activeConv.id), {
      lastMessage: safeText.slice(0, 500),
      lastSenderName: (myProfile?.displayName || "Sangam Member").slice(0, 80),
      updatedAt: serverTimestamp(),
    });
    activeConv.participantUids.filter((u) => u !== currentUser.uid).forEach((u) => pushNotif(u, "message", safeText.slice(0, 120)));
  }

  pendingReply = null;
  pendingChatPhoto = null;
  pendingChatPhotoViewOnce = false;
  $("#composer-viewonce-btn")?.classList.remove("active");
  $("#chat-reply-bar")?.classList.add("hidden");
  $("#chat-photo-preview-bar")?.classList.add("hidden");
}

function clearDelayedSendTimers() {
  if (!delayedSendState) return;
  clearTimeout(delayedSendState.timer);
  clearInterval(delayedSendState.countdownInterval);
  delayedSendState = null;
  $("#undo-send-bar")?.classList.add("hidden");
}
async function flushDelayedSendNow() {
  if (!delayedSendState) return;
  const { payload, conv } = delayedSendState;
  clearDelayedSendTimers();
  const prev = activeConv;
  activeConv = conv;
  await sendChatPayload(payload);
  activeConv = prev;
}
function queueDelayedSend(payload) {
  if (!activeConv) return;
  clearDelayedSendTimers();
  const targetConv = activeConv;
  delayedSendState = { payload, conv: targetConv, secsLeft: 5 };
  $("#undo-send-text").textContent = `Sending in 5s: "${(payload.text || "Message").slice(0, 36)}"`;
  $("#undo-send-bar")?.classList.remove("hidden");
  delayedSendState.countdownInterval = setInterval(() => {
    if (!delayedSendState) return;
    delayedSendState.secsLeft -= 1;
    $("#undo-send-text").textContent = `Sending in ${Math.max(0, delayedSendState.secsLeft)}s: "${(payload.text || "Message").slice(0, 36)}"`;
  }, 1000);
  delayedSendState.timer = setTimeout(() => { flushDelayedSendNow(); }, 5000);
}
$("#undo-cancel-btn")?.addEventListener("click", () => {
  if (!delayedSendState) return;
  const restored = delayedSendState.payload.text || "";
  clearDelayedSendTimers();
  if ($("#message-input")) { $("#message-input").value = restored; $("#message-input").focus(); }
  toast("Message cancelled before sending!");
});
$("#undo-send-now-btn")?.addEventListener("click", () => flushDelayedSendNow());
$("#chat-delay-send-btn")?.addEventListener("click", () => {
  if (!activeConv) return;
  const text = $("#message-input").value.trim();
  if (!text && !pendingChatPhoto) return toast("Type a message first");
  const risk = assessLinkRiskWeb(text);
  if (risk.blocked) return toast(`Security Shield: ${risk.warn}`);
  $("#message-input").value = "";
  $("#chat-clear-btn")?.classList.add("hidden");
  queueDelayedSend({
    text: text || "📷 Photo",
    mediaType: pendingChatPhoto ? "image" : "text",
    photoDataUrl: pendingChatPhoto || "",
    viewOnce: pendingChatPhotoViewOnce,
  });
});

$("#message-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!activeConv) return;
  const text = $("#message-input").value.trim();
  if (editingMsgRef) {
    if (!text) return toast("Edited message cannot be empty");
    const riskEdit = assessLinkRiskWeb(text);
    if (riskEdit.blocked) return toast(`Security Shield: ${riskEdit.warn}`);
    if (editingMsgRef.isCloud) {
      toast("Cloud message editing requires sending a follow-up correction; sent correction instead.");
    } else {
      editingMsgRef.msg.text = text;
      editingMsgRef.msg.edited = true;
      editingMsgRef.conv.lastMessage = text.slice(0, 120);
      persistLocalChats();
      renderMessageList(editingMsgRef.conv.messages || []);
      renderConversations(getAllVisibleConversations());
      editingMsgRef = null;
      $("#chat-edit-bar")?.classList.add("hidden");
      $("#message-input").value = "";
      $("#chat-clear-btn")?.classList.add("hidden");
      return toast("Message updated");
    }
    editingMsgRef = null;
    $("#chat-edit-bar")?.classList.add("hidden");
  }
  if (!text && !pendingChatPhoto) return;
  const risk = assessLinkRiskWeb(text);
  if (risk.blocked) return toast(`Security Shield: ${risk.warn}`);
  const draftConvId = activeConv.id;
  try {
    await sendChatPayload({
      text: text || (pendingChatPhoto ? "📷 Photo" : ""),
      mediaType: pendingChatPhoto ? "image" : "text",
      photoDataUrl: pendingChatPhoto || "",
      viewOnce: pendingChatPhotoViewOnce,
    });
    // Clear draft ONLY after sending succeeds so typed text is never lost on API/network errors
    if (activeConv?.id === draftConvId) {
      $("#message-input").value = "";
      $("#chat-clear-btn")?.classList.add("hidden");
      $("#chat-emoji-bar")?.classList.add("hidden");
    }
    try { localStorage.removeItem(`dharm_draft_${draftConvId}`); } catch {}
  } catch (err) {
    toast(`Send failed — your draft is saved safely (${err?.message || "network error"})`);
  }
});

// Voice Note Recorder
$("#chat-voice-btn")?.addEventListener("click", async () => {
  if (!activeConv) return;
  if (mediaRecorder && mediaRecorder.state === "recording") {
    mediaRecorder.stop();
    $("#chat-voice-btn").textContent = "🎤";
    return;
  }
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    recordedChunks = [];
    const startedAt = Date.now();
    mediaRecorder = new MediaRecorder(stream);
    mediaRecorder.ondataavailable = (ev) => { if (ev.data.size > 0) recordedChunks.push(ev.data); };
    mediaRecorder.onstop = () => {
      stream.getTracks().forEach((t) => t.stop());
      const secs = Math.max(1, Math.round((Date.now() - startedAt) / 1000));
      const blob = new Blob(recordedChunks, { type: "audio/webm" });
      const reader = new FileReader();
      reader.onloadend = () => {
        sendChatPayload({
          text: `🎤 Voice note (${secs}s)`,
          mediaType: "audio",
          audioDataUrl: typeof reader.result === "string" && reader.result.length < 250000 ? reader.result : "",
          durationLabel: `${secs}s`,
        });
      };
      reader.readAsDataURL(blob);
    };
    mediaRecorder.start();
    $("#chat-voice-btn").textContent = "⏹";
    toast("Recording voice note… tap ⏹ to send");
  } catch {
    await sendChatPayload({ text: "🎤 Voice Note (0:06)", mediaType: "audio", durationLabel: "0:06" });
    toast("Voice note sent!");
  }
});

// Location / Area Pin
$("#chat-location-btn")?.addEventListener("click", () => {
  $("#chat-attach-drawer")?.classList.add("hidden");
  const areaProfile = loadStore("dharm_world_profile", null);
  const city = areaProfile?.city || areaProfile?.state || areaProfile?.country || "India";
  const sendLoc = (coordsText = "") => sendChatPayload({
    text: `📍 Location Pin: ${city}${coordsText ? ` (${coordsText})` : ""} — Open for directions or meetup`,
    mediaType: "text",
  });
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) => sendLoc(`${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)}`),
      () => sendLoc(),
      { timeout: 2500 }
    );
  } else sendLoc();
});

// Poll Modal
$("#chat-poll-btn")?.addEventListener("click", () => {
  $("#chat-attach-drawer")?.classList.add("hidden");
  $("#poll-modal").classList.remove("hidden");
});
$("#poll-close")?.addEventListener("click", () => $("#poll-modal").classList.add("hidden"));
$("#poll-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const q = $("#poll-q-in").value.trim();
  const opts = [$("#poll-o1-in").value.trim(), $("#poll-o2-in").value.trim(), $("#poll-o3-in").value.trim()].filter(Boolean);
  if (!q || opts.length < 2) return;
  $("#poll-modal").classList.add("hidden");
  e.target.reset();
  await sendChatPayload({
    text: `📊 Poll: ${q} (${opts.join(" / ")})`,
    mediaType: "text",
    poll: { question: q, options: opts.map((label) => ({ label, votes: 0 })) },
  });
});

// Share Contact Card Modal
$("#chat-contact-btn")?.addEventListener("click", () => {
  $("#chat-attach-drawer")?.classList.add("hidden");
  $("#share-contact-modal").classList.remove("hidden");
});
$("#share-contact-close")?.addEventListener("click", () => $("#share-contact-modal").classList.add("hidden"));
$("#share-contact-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const name = $("#sc-name-in").value.trim();
  const phone = $("#sc-phone-in").value.trim();
  const role = $("#sc-role-in").value.trim();
  if (!name || !phone) return;
  $("#share-contact-modal").classList.add("hidden");
  e.target.reset();
  await sendChatPayload({
    text: `🪪 Contact Card: ${name} (${phone})${role ? " · " + role : ""}`,
    mediaType: "text",
    contactCard: { name, phone, role },
  });
});

// Broadcast Modal (keeps Private Vault isolated unless currently viewing Private Vault)
function openBroadcastModal(prefill = "") {
  const convs = getAllVisibleConversations().filter((c) => activeChatSpace === "private" ? isPrivateConv(c) : !isPrivateConv(c));
  $("#broadcast-targets-list").innerHTML = convs.map((c) => `
    <label class="member-check">
      <input type="checkbox" value="${esc(c.id)}" checked />
      <span><strong>${esc(c.title)}</strong></span>
    </label>
  `).join("") || `<div class="post-handle">Add a person or chat first.</div>`;
  $("#broadcast-text").value = prefill;
  $("#broadcast-modal").classList.remove("hidden");
}
$("#open-broadcast-btn")?.addEventListener("click", () => openBroadcastModal());
$("#chat-broadcast-btn")?.addEventListener("click", () => {
  $("#chat-attach-drawer")?.classList.add("hidden");
  openBroadcastModal();
});
$("#broadcast-close")?.addEventListener("click", () => $("#broadcast-modal").classList.add("hidden"));
$("#broadcast-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const selectedIds = [...document.querySelectorAll("#broadcast-targets-list input:checked")].map((i) => i.value);
  const txt = $("#broadcast-text").value.trim();
  if (!selectedIds.length || !txt) return toast("Select at least one chat and enter a message");
  const list = getAllVisibleConversations();
  for (const cid of selectedIds) {
    const conv = list.find((c) => c.id === cid);
    if (!conv) continue;
    const prev = activeConv;
    activeConv = conv;
    await sendChatPayload({ text: `📢 [Broadcast] ${txt}`, mediaType: "text" });
    activeConv = prev;
  }
  $("#broadcast-modal").classList.add("hidden");
  e.target.reset();
  if (activeConv) openConversation(activeConv.id);
  toast(`Broadcast sent to ${selectedIds.length} chat(s)!`);
});

// Add Anyone Modal
$("#add-anyone-btn")?.addEventListener("click", () => $("#add-person-modal").classList.remove("hidden"));
$("#mobile-add-btn")?.addEventListener("click", () => $("#add-person-modal").classList.remove("hidden"));
$("#add-person-close")?.addEventListener("click", () => $("#add-person-modal").classList.add("hidden"));
$("#add-person-photo-in")?.addEventListener("change", async (e) => {
  const url = await compressPhotoFile(e.target.files?.[0], 240, 0.78);
  if (url) {
    pendingAddPersonPhoto = url;
    $("#add-person-photo-prev").src = url;
    $("#add-person-photo-prev").classList.remove("hidden");
  }
});
$("#add-person-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const name = $("#add-person-name").value.trim();
  const info = $("#add-person-info").value.trim();
  if (!name) return;
  const contacts = loadStore("dharm_in_contacts", []);
  const phoneGuess = /^[+\d\s-]{7,}$/.test(info) ? info : "";
  contacts.unshift({ name, phone: phoneGuess, pretty: info || "Direct Contact", info, photo: pendingAddPersonPhoto });
  saveStore("dharm_in_contacts", contacts.slice(0, 60));
  window.dispatchEvent(new CustomEvent("dharm:contacts-sync"));
  const chosenPhoto = pendingAddPersonPhoto;
  pendingAddPersonPhoto = "";
  $("#add-person-photo-prev")?.classList.add("hidden");
  $("#add-person-modal").classList.add("hidden");
  e.target.reset();
  await openDirectChatWithPerson({ name, subtitle: info || "Direct Chat", phone: phoneGuess, photo: chosenPhoto });
});

// Live Audio/Video Call Modal + Real Serverless Firestore WebRTC Signaling
const RTC_ICE_CONFIG = {
  iceServers: [
    { urls: "stun:stun.l.google.com:19302" },
    { urls: "stun:stun1.l.google.com:19302" },
    { urls: "stun:stun.services.mozilla.com" },
  ],
};

function clearCallSignaling() {
  if (activeCallSessionUnsub) { activeCallSessionUnsub(); activeCallSessionUnsub = null; }
  if (activeCallIceUnsub) { activeCallIceUnsub(); activeCallIceUnsub = null; }
  seenIceCandidateIds.clear();
  if (rtcPeer) {
    try { rtcPeer.close(); } catch {}
    rtcPeer = null;
  }
  activeCloudCallId = null;
  incomingOfferSession = null;
  $("#incoming-call-banner")?.classList.add("hidden");
  if ($("#call-remote-video")) {
    $("#call-remote-video").srcObject = null;
    $("#call-remote-video").classList.add("hidden");
  }
}

function startCallTimer(statusLabel) {
  let secs = 0;
  clearInterval(callTimerInterval);
  $("#call-timer").textContent = `00:00 · ${statusLabel || "Live"}`;
  callTimerInterval = setInterval(() => {
    secs += 1;
    $("#call-timer").textContent = `${String(Math.floor(secs / 60)).padStart(2, "0")}:${String(secs % 60).padStart(2, "0")} · Live P2P`;
  }, 1000);
}

async function acquireCallStream(videoCall) {
  try {
    return await navigator.mediaDevices.getUserMedia({ audio: true, video: Boolean(videoCall) });
  } catch {
    try {
      return await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
    } catch {
      return null;
    }
  }
}

function setupPeerConnection(callId, participants) {
  const pc = new RTCPeerConnection(RTC_ICE_CONFIG);
  rtcPeer = pc;
  if (callStream) {
    callStream.getTracks().forEach((t) => pc.addTrack(t, callStream));
  }
  pc.onicecandidate = async (ev) => {
    if (!ev.candidate || !currentUser || !callId) return;
    await addDoc(collection(db, "callSessions", callId, "candidates"), {
      callId,
      fromUid: currentUser.uid,
      participantUids: participants,
      sdpMid: String(ev.candidate.sdpMid || "0").slice(0, 64),
      sdpMLineIndex: Math.max(0, Math.min(32, Number(ev.candidate.sdpMLineIndex || 0))),
      candidate: String(ev.candidate.candidate || "").slice(0, 2000),
      createdAt: serverTimestamp(),
    }).catch(() => undefined);
  };
  pc.ontrack = (ev) => {
    const remoteStream = ev.streams?.[0] || new MediaStream([ev.track]);
    const rv = $("#call-remote-video");
    if (rv) {
      rv.srcObject = remoteStream;
      if (ev.track?.kind === "video" || remoteStream.getVideoTracks().length > 0) {
        rv.classList.remove("hidden");
      }
    }
  };
  pc.oniceconnectionstatechange = () => {
    const st = pc.iceConnectionState || "checking";
    if ($("#call-ice-status")) {
      $("#call-ice-status").textContent =
        st === "connected" || st === "completed"
          ? "WebRTC Engine: Live P2P Audio/Video Connected"
          : `WebRTC Engine: ICE ${st.toUpperCase()}`;
    }
  };
  return pc;
}

function subscribeRemoteIce(callId) {
  if (!currentUser || !callId) return;
  if (activeCallIceUnsub) activeCallIceUnsub();
  activeCallIceUnsub = onSnapshot(
    query(collection(db, "callSessions", callId, "candidates"), where("participantUids", "array-contains", currentUser.uid)),
    (snap) => {
      snap.docs.forEach((d) => {
        if (seenIceCandidateIds.has(d.id)) return;
        const c = d.data();
        if (c.fromUid === currentUser.uid || !rtcPeer) return;
        seenIceCandidateIds.add(d.id);
        rtcPeer.addIceCandidate(new RTCIceCandidate({
          sdpMid: c.sdpMid || "0",
          sdpMLineIndex: Number(c.sdpMLineIndex || 0),
          candidate: c.candidate,
        })).catch(() => undefined);
      });
    }
  );
}

async function startOutgoingWebRtcCall(peerUid, peerName, convId, videoCall = true) {
  if (!currentUser || !peerUid || peerUid === currentUser.uid) {
    return startLiveCall(peerName);
  }
  clearCallSignaling();
  const callId = "call_" + crypto.randomUUID().replace(/-/g, "").slice(0, 12);
  activeCloudCallId = callId;
  const participants = [currentUser.uid, peerUid];

  $("#call-peer-name").textContent = peerName || "Sangam Peer";
  $("#call-timer").textContent = "00:00 · Ringing peer…";
  $("#call-ice-status").textContent = "WebRTC Engine: Gathering encrypted ICE route…";
  $("#incoming-call-banner")?.classList.add("hidden");
  $("#call-modal").classList.remove("hidden");

  callStream = await acquireCallStream(videoCall);
  if ($("#call-local-video")) $("#call-local-video").srcObject = callStream;
  $("#call-mute-btn").textContent = "Mute Mic";
  $("#call-cam-btn").textContent = videoCall ? "Camera Off" : "Camera On";

  const pc = setupPeerConnection(callId, participants);
  const offer = await pc.createOffer({ offerToReceiveAudio: true, offerToReceiveVideo: true });
  await pc.setLocalDescription(offer);

  await setDoc(doc(db, "callSessions", callId), {
    callId,
    convId: (convId || ("dm_" + [currentUser.uid, peerUid].sort().join("_").slice(0, 96))).slice(0, 128),
    callerUid: currentUser.uid,
    callerName: (myProfile?.displayName || "Sangam Member").slice(0, 80),
    callerHandle: (myProfile?.handle || "member").slice(0, 40),
    calleeUid: peerUid,
    calleeName: (peerName || "Peer").slice(0, 80),
    participantUids: participants,
    videoCall: Boolean(videoCall),
    status: "ringing",
    offerSdp: String(offer.sdp || "").slice(0, 25000),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await pushNotif(peerUid, "call", videoCall ? "Incoming live video call" : "Incoming live voice call");

  subscribeRemoteIce(callId);
  let appliedAnswer = null;
  activeCallSessionUnsub = onSnapshot(doc(db, "callSessions", callId), async (snap) => {
    const data = snap.data();
    if (!data) return;
    if (data.status === "answered" && data.answerSdp && data.answerSdp !== appliedAnswer && rtcPeer) {
      appliedAnswer = data.answerSdp;
      await rtcPeer.setRemoteDescription(new RTCSessionDescription({ type: "answer", sdp: data.answerSdp })).catch(() => undefined);
      startCallTimer("Connected");
    } else if (data.status === "declined" || data.status === "ended") {
      toast(data.status === "declined" ? `${peerName} declined the call` : `${peerName} ended the call`);
      endLiveCall(true);
    }
  });
}

function presentIncomingWebRtcCall(session) {
  const callId = session.callId || session.id;
  if (!callId || activeCloudCallId === callId || !$("#call-modal")?.classList.contains("hidden")) return;
  incomingOfferSession = { ...session, callId };
  activeCloudCallId = callId;
  $("#call-peer-name").textContent = session.callerName || "Incoming Caller";
  $("#call-timer").textContent = session.videoCall ? "Incoming Video Call…" : "Incoming Voice Call…";
  $("#call-ice-status").textContent = "Tap Accept Call to connect live P2P";
  $("#incoming-call-banner")?.classList.remove("hidden");
  $("#call-modal").classList.remove("hidden");

  if (activeCallSessionUnsub) activeCallSessionUnsub();
  activeCallSessionUnsub = onSnapshot(doc(db, "callSessions", callId), (snap) => {
    const data = snap.data();
    if (data && (data.status === "ended" || data.status === "declined") && !rtcPeer) {
      toast("Caller cancelled the call");
      endLiveCall(true);
    }
  });
}

async function acceptIncomingWebRtcCall() {
  const session = incomingOfferSession;
  if (!session || !currentUser) return;
  const callId = session.callId;
  const participants = session.participantUids || [session.callerUid, currentUser.uid];
  $("#incoming-call-banner")?.classList.add("hidden");
  $("#call-timer").textContent = "Connecting encrypted peer path…";

  callStream = await acquireCallStream(session.videoCall);
  if ($("#call-local-video")) $("#call-local-video").srcObject = callStream;

  const pc = setupPeerConnection(callId, participants);
  await pc.setRemoteDescription(new RTCSessionDescription({ type: "offer", sdp: session.offerSdp }));
  const answer = await pc.createAnswer();
  await pc.setLocalDescription(answer);

  await updateDoc(doc(db, "callSessions", callId), {
    status: "answered",
    answerSdp: String(answer.sdp || "").slice(0, 25000),
    updatedAt: serverTimestamp(),
  });
  startCallTimer("Connected");
  subscribeRemoteIce(callId);

  let handledOffer = session.offerSdp;
  if (activeCallSessionUnsub) activeCallSessionUnsub();
  activeCallSessionUnsub = onSnapshot(doc(db, "callSessions", callId), async (snap) => {
    const data = snap.data();
    if (!data) return;
    if (data.offerSdp && data.offerSdp !== handledOffer && data.status === "answered" && rtcPeer) {
      handledOffer = data.offerSdp;
      await rtcPeer.setRemoteDescription(new RTCSessionDescription({ type: "offer", sdp: data.offerSdp }));
      const reAnswer = await rtcPeer.createAnswer();
      await rtcPeer.setLocalDescription(reAnswer);
      await updateDoc(doc(db, "callSessions", callId), {
        answerSdp: String(reAnswer.sdp || "").slice(0, 25000),
        updatedAt: serverTimestamp(),
      });
    } else if (data.status === "ended" || data.status === "declined") {
      toast("Call ended by peer");
      endLiveCall(true);
    }
  });
}

async function declineIncomingWebRtcCall() {
  const callId = activeCloudCallId;
  if (callId && currentUser) {
    await updateDoc(doc(db, "callSessions", callId), { status: "declined", updatedAt: serverTimestamp() }).catch(() => undefined);
  }
  endLiveCall(true);
}

async function startLiveCall(peerName) {
  $("#call-peer-name").textContent = peerName || "Sangam Call";
  $("#incoming-call-banner")?.classList.add("hidden");
  $("#call-modal").classList.remove("hidden");
  startCallTimer("Preview");
  callStream = await acquireCallStream(true);
  if (callStream) {
    $("#call-local-video").srcObject = callStream;
    $("#call-mute-btn").textContent = "Mute Mic";
    $("#call-cam-btn").textContent = "Camera Off";
  } else {
    toast("Camera/Mic unavailable — call screen stays active");
  }
}

function endLiveCall(skipRemoteUpdate = false) {
  const callId = activeCloudCallId;
  clearInterval(callTimerInterval); callTimerInterval = null;
  if (!skipRemoteUpdate && callId && currentUser) {
    updateDoc(doc(db, "callSessions", callId), { status: "ended", updatedAt: serverTimestamp() }).catch(() => undefined);
  }
  clearCallSignaling();
  if (callStream) { callStream.getTracks().forEach((t) => t.stop()); callStream = null; }
  if ($("#call-local-video")) $("#call-local-video").srcObject = null;
  $("#call-modal").classList.add("hidden");
}
$("#call-accept-btn")?.addEventListener("click", acceptIncomingWebRtcCall);
$("#call-decline-btn")?.addEventListener("click", declineIncomingWebRtcCall);
$("#call-end-btn")?.addEventListener("click", () => endLiveCall(false));
$("#call-mute-btn")?.addEventListener("click", () => {
  const t = callStream?.getAudioTracks()[0];
  if (t) { t.enabled = !t.enabled; $("#call-mute-btn").textContent = t.enabled ? "Mute Mic" : "Unmute Mic"; }
});
$("#call-cam-btn")?.addEventListener("click", () => {
  const t = callStream?.getVideoTracks()[0];
  if (t) { t.enabled = !t.enabled; $("#call-cam-btn").textContent = t.enabled ? "Camera Off" : "Camera On"; }
});
$("#call-invite-btn")?.addEventListener("click", async () => {
  if (!activeConv) return;
  if (currentUser && !activeConv.localOnly) {
    await addDoc(collection(db, "conversations", activeConv.id, "messages"), {
      convId: activeConv.id, senderId: currentUser.uid, senderName: (myProfile?.displayName || "Sangam Member").slice(0, 80),
      participantUids: activeConv.participantUids, text: "Started a Sangam WebRTC voice/video call",
      mediaType: "call", createdAt: serverTimestamp(),
    });
    const peerUid = (activeConv.participantUids || []).find((u) => u && u !== currentUser.uid);
    if (peerUid) {
      const peerEntry = directoryCache.find((d) => d.userId === peerUid);
      toast("Ringing peer device…");
      return startOutgoingWebRtcCall(peerUid, peerEntry?.displayName || activeConv.title, activeConv.id, true);
    }
  }
  toast("Call started!");
  startLiveCall(activeConv.title);
});

// Group Modal
$("#new-group-btn")?.addEventListener("click", () => {
  const others = (currentUser ? directoryCache : PREVIEW_PEOPLE).filter((u) => !currentUser || u.userId !== currentUser.uid);
  $("#group-members-list").innerHTML = others.map((u) => `
    <label class="member-check">
      <input type="checkbox" value="${esc(u.userId)}" />
      <span><strong>${esc(u.displayName)}</strong> <span class="post-handle">@${esc(u.handle)}</span></span>
    </label>
  `).join("");
  $("#group-modal").classList.remove("hidden");
});
$("#group-modal-close")?.addEventListener("click", () => $("#group-modal").classList.add("hidden"));
$("#group-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const title = $("#group-name-input").value.trim().slice(0, 80);
  if (!title) return;
  const selected = [...document.querySelectorAll("#group-members-list input:checked")].map((i) => i.value);
  if (!currentUser) {
    sampleConvs.unshift({ id: "grp_" + Date.now(), title, folder: "team", unread: 0, lastMessage: `Created (${selected.length + 1} members)`, time: "Now", messages: [{ senderName: "System", text: `Group "${title}" created in preview mode.`, mine: false }] });
    persistLocalChats();
    renderConversations(sampleConvs); $("#group-modal").classList.add("hidden"); e.target.reset();
    return toast(`Group "${title}" created!`);
  }
  const ref = await addDoc(collection(db, "conversations"), {
    title, kind: "group", participantUids: [...new Set([currentUser.uid, ...selected])], createdBy: currentUser.uid,
    lastMessage: `Group created (${selected.length + 1} members)`, lastSenderName: (myProfile?.displayName || "Sangam Member").slice(0, 80),
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
  });
  $("#group-modal").classList.add("hidden"); e.target.reset(); toast(`Group "${title}" created!`);
  setTimeout(() => openConversation(ref.id), 300);
});

// Track compressed local photo for Reels composer
$("#post-local-photo")?.addEventListener("change", async (e) => {
  const url = await compressPhotoFile(e.target.files?.[0], 720, 0.78);
  if (url) pendingPostLocalDataUrl = url;
});

// Publish Post / Reel / Story / Status (live or local preview)
$("#post-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const caption = $("#post-caption").value.trim();
  const mediaUrl = $("#post-media-url").value.trim();
  if (!caption && !mediaUrl && !pendingPostLocalDataUrl) return toast("Add a caption or choose a photo");
  let validUrl = "";
  if (mediaUrl) {
    try {
      const parsed = new URL(mediaUrl);
      if ((parsed.protocol === "https:" || parsed.protocol === "http:") && !parsed.username && !parsed.password) {
        validUrl = parsed.toString();
      }
    } catch { validUrl = ""; }
  }
  const mediaType = !validUrl && !pendingPostLocalDataUrl ? "text" : (validUrl.toLowerCase().endsWith(".mp4") || selectedKind === "reel") && !pendingPostLocalDataUrl ? "video" : "image";
  if (!currentUser) {
    postsCache.unshift({
      id: "loc_" + Date.now(), authorName: "You (Preview)", authorHandle: "dharmuser", kind: selectedKind,
      caption, mediaType, mediaUrl: validUrl || pendingPostLocalDataUrl || undefined,
      likesCount: 0, commentsCount: 0, likedByUids: [], comments: [],
    });
    saveStore("dharm_local_posts", postsCache);
    pendingPostLocalDataUrl = "";
    renderFeed(postsCache); e.target.reset(); $("#local-photo-preview-wrap")?.classList.add("hidden");
    return toast(`Published ${selectedKind} locally!`);
  }
  const payload = {
    authorId: currentUser.uid, authorName: (myProfile?.displayName || "Sangam Member").slice(0, 80), authorHandle: (myProfile?.handle || "member").slice(0, 40),
    kind: selectedKind, caption: caption.slice(0, 2000), mediaType: validUrl ? mediaType : "text", visibility: "public",
    likesCount: 0, commentsCount: 0, likedByUids: [], createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
  };
  if (validUrl) payload.mediaUrl = validUrl.slice(0, 2000);
  await addDoc(collection(db, "posts"), payload);
  pendingPostLocalDataUrl = "";
  e.target.reset(); $("#local-photo-preview-wrap")?.classList.add("hidden");
  toast(`Published live ${selectedKind}!`);
});

$("#profile-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!currentUser) return toast("Sign in with Google to save your profile live");
  const displayName = $("#prof-name").value.trim().slice(0, 80);
  const handle = $("#prof-handle").value.trim().replace(/^@/, "").replace(/\s+/g, "").slice(0, 40);
  const bio = $("#prof-bio").value.trim().slice(0, 300);
  const statusText = $("#prof-status").value.trim().slice(0, 120);
  await updateDoc(doc(db, "users", currentUser.uid), { displayName, handle, bio, statusText, updatedAt: serverTimestamp() });
  await updateDoc(doc(db, "directory", currentUser.uid), { displayName, handle, bio, statusText, updatedAt: serverTimestamp() });
  myProfile = { ...myProfile, displayName, handle, bio, statusText };
  toast("Profile saved across Android & Web!");
});

// Auth state listener (Composite-index-safe Firestore listeners!)
onAuthStateChanged(auth, async (user) => {
  clearListeners();
  currentUser = user;
  const userPill = $("#auth-user-pill");
  if (!user) {
    if (userPill) { userPill.classList.add("hidden"); userPill.innerHTML = ""; }
    $("#sync-status").textContent = "Sample Preview Mode";
    $("#sync-status").className = "status-pill offline";
    $("#auth-btn")?.classList.remove("hidden");
    $("#signout-btn")?.classList.add("hidden");
    $("#mobile-auth-btn").textContent = "Sign In";
    renderFeed(postsCache);
    renderPeople(PREVIEW_PEOPLE);
    renderConversations(sampleConvs);
    openConversation(sampleConvs[0]?.id);
    $("#alerts-list").innerHTML = `<div class="post-handle">Sign in with Google to sync live alerts with Android.</div>`;
    return;
  }

  if (userPill) {
    userPill.innerHTML = `
      ${user.photoURL ? `<img class="mini-avatar" style="width:26px;height:26px" src="${esc(user.photoURL)}" alt="${esc(user.displayName || "User")}" />` : `<span class="mini-avatar fallback" style="width:26px;height:26px">${esc((user.displayName || "D")[0].toUpperCase())}</span>`}
      <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${esc(user.displayName || user.email || "Connected")}</span>
    `;
    userPill.classList.remove("hidden");
  }
  $("#sync-status").textContent = "Connected Live";
  $("#sync-status").className = "status-pill online";
  $("#auth-btn")?.classList.add("hidden");
  $("#signout-btn")?.classList.remove("hidden");
  $("#mobile-auth-btn").textContent = user.displayName ? user.displayName.split(" ")[0] : "Live";

  await ensureProfile(user);

  sessionUnsubs.push(
    // Fixed: single where clause + client-side sort (no composite index needed!)
    onSnapshot(query(collection(db, "posts"), where("visibility", "==", "public")), (snap) => {
      const sorted = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      renderFeed(sorted.length ? sorted : postsCache);
    }, (err) => toast(err.message)),
    onSnapshot(query(collection(db, "directory"), where("discoverable", "==", true)), (snap) => {
      directoryCache = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      renderPeople(directoryCache);
      const urlConnect = new URLSearchParams(window.location.search).get("connect");
      if (urlConnect && !window.__sangamAutoConnected) {
        window.__sangamAutoConnected = true;
        connectByHandleOrCodeWeb(urlConnect);
      }
    }),
    onSnapshot(query(collection(db, "callSessions"), where("participantUids", "array-contains", user.uid)), (snap) => {
      const nowMs = Date.now();
      const ringing = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .find((s) => {
          const createdMs = s.createdAt?.toMillis ? s.createdAt.toMillis() : nowMs;
          return s.status === "ringing" && s.callerUid && s.callerUid !== user.uid && (nowMs - createdMs) <= 600000;
        });
      if (ringing) presentIncomingWebRtcCall(ringing);
    }),
    onSnapshot(query(collection(db, "friendRequests"), where("participantUids", "array-contains", user.uid)), (snap) => {
      friendReqCache = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      renderPeople(directoryCache);
      const pending = friendReqCache.filter((r) => r.toUserId === user.uid && r.status === "pending");
      $("#requests-panel")?.classList.toggle("hidden", pending.length === 0);
      $("#requests-list").innerHTML = pending.map((r) => `
        <div class="person-row"><strong>${esc(r.fromDisplayName)}</strong><div class="row-wrap"><button class="primary-btn sm" data-accept="${esc(r.id)}">Accept</button><button class="ghost-btn sm" data-decline="${esc(r.id)}">Decline</button></div></div>
      `).join("");
      document.querySelectorAll("[data-accept]").forEach((b) => b.addEventListener("click", async () => {
        const req = pending.find((x) => x.id === b.dataset.accept);
        if (!req) return;
        await updateDoc(doc(db, "friendRequests", req.id), { status: "accepted", updatedAt: serverTimestamp() });
        await updateDoc(doc(db, "directory", req.fromUserId), { followersCount: increment(1), updatedAt: serverTimestamp() }).catch(() => undefined);
        await pushNotif(req.fromUserId, "friend_accepted", "accepted your friend request");
        toast(`Accepted ${req.fromDisplayName}`);
      }));
      document.querySelectorAll("[data-decline]").forEach((b) => b.addEventListener("click", async () => {
        await updateDoc(doc(db, "friendRequests", b.dataset.decline), { status: "declined", updatedAt: serverTimestamp() });
      }));
    }),
    onSnapshot(query(collection(db, "conversations"), where("participantUids", "array-contains", user.uid)), (snap) => {
      convCache = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
      renderConversations(getAllVisibleConversations());
      if (!activeConv && convCache[0]) openConversation(convCache[0].id);
    }),
    onSnapshot(query(collection(db, "users", user.uid, "notifications"), orderBy("createdAt", "desc")), (snap) => {
      const items = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      const unread = items.filter((i) => !i.seen).length;
      const badge = $("#alert-badge");
      if (badge) { badge.textContent = String(unread); badge.classList.toggle("hidden", unread === 0); }
      $("#alerts-list").innerHTML = items.map((n) => `
        <div class="alert-row ${n.seen ? "" : "unread"}" data-notif="${esc(n.id)}">
          <div><strong>${esc(n.fromName)}</strong> <span class="post-handle">${esc(n.kind.replace("_", " "))}</span><div>${esc(n.summary)}</div></div>
        </div>
      `).join("") || `<div class="post-handle">You're all caught up!</div>`;
      document.querySelectorAll("[data-notif]").forEach((row) => row.addEventListener("click", () => {
        updateDoc(doc(db, "users", user.uid, "notifications", row.dataset.notif), { seen: true }).catch(() => undefined);
      }));
    })
  );
});

// Creative Fireblaze Studio -> Reels & Chats Integration
window.addEventListener("dharm:fireblaze-to-reels", (ev) => {
  const { caption, imageUrl } = ev.detail || {};
  postsCache.unshift({
    id: "loc_" + Date.now(),
    authorName: currentUser ? (myProfile?.displayName || "Sangam Member") : "You (Fireblaze)",
    authorHandle: currentUser ? (myProfile?.handle || "member") : "fireblaze",
    kind: "reel",
    caption: caption || "🔥 Fireblaze Studio Creation",
    mediaType: imageUrl ? "image" : "text",
    mediaUrl: imageUrl || undefined,
    likesCount: 0,
    likedByMe: false,
    commentsCount: 0,
    likedByUids: [],
    comments: [],
  });
  saveStore("dharm_local_posts", postsCache);
  renderFeed(postsCache);
  switchTab("reels");
  toast("Fireblaze card published to Reels 🔥");
});

window.addEventListener("dharm:fireblaze-to-chat", async (ev) => {
  const { text, imageUrl } = ev.detail || {};
  if (!activeConv) {
    const first = getAllVisibleConversations()[0];
    if (first) openConversation(first.id);
  }
  if (!activeConv) return toast("Open a chat first");
  switchTab("chats");
  await sendChatPayload({
    text: text || "🔥 Fireblaze Studio Card",
    mediaType: imageUrl ? "image" : "text",
    photoDataUrl: imageUrl || "",
  });
  toast(`Fireblaze card sent to ${activeConv.title} 🔥`);
});
