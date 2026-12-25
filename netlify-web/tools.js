// Sangam Web Toolkit & Interactive Modules — exact parity with Android dharm.apk
// Covers: 7 Themes, 6 Textures, Party Burst, AI Prompt Templates, Photo Studio,
//         India GST/UPI, Smart Lens, +91 Dialer, Call History/CSV, CRM, Tasks, Deals,
//         EN/GU/HI Localization, SHA-256 App Lock PIN, and Full JSON Backup Export/Restore.

import {
  SAMPLE_CUSTOMERS,
  SAMPLE_CALLS,
  SAMPLE_CHANNELS,
  SAMPLE_STARRED,
  SAMPLE_TASKS,
  SAMPLE_DEALS,
  OUTREACH_TEMPLATES,
  AI_PROMPT_TEMPLATES
} from "./samples.js";

const $ = (s) => document.querySelector(s);
const esc = (s) => String(s || "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

const THEMES = [
  { id: "serene-ivory", label: "Serene Ivory & Teal (Default)", dot: "#1F6E78" },
  { id: "white-grey", label: "White & Grey", dot: "#30343B" },
  { id: "deep-dark", label: "Aurora Obsidian", dot: "#16ffb3" },
  { id: "obsidian-cyber", label: "Tokyo OLED", dot: "#00ffe0" },
  { id: "royal-velvet", label: "Velvet Gold", dot: "#f5b731" },
  { id: "aurora-ember", label: "Solar Flare", dot: "#ff6b4a" },
  { id: "emerald-matrix", label: "Emerald Matrix", dot: "#22ff88" },
  { id: "cosmic-neon", label: "Cosmic Ocean", dot: "#818cf8" },
  { id: "fireblaze", label: "Fireblaze 🔥", dot: "#ff5722" },
  { id: "light-day", label: "Frost Editorial", dot: "#059669" }
];

const I18N = {
  en: { appName: "Sangam", tabChats: "Chats", tabReels: "Reels", tabStudio: "Studio", tabUpdates: "Updates", tabCrm: "CRM", tabHub: "Hub" },
  gu: { appName: "સંગમ", tabChats: "ચેટ", tabReels: "રીલ્સ", tabStudio: "સ્ટુડિયો", tabUpdates: "અપડેટ્સ", tabCrm: "CRM", tabHub: "હબ" },
  hi: { appName: "संगम", tabChats: "चैट", tabReels: "रील्स", tabStudio: "स्टूडियो", tabUpdates: "अपडेट", tabCrm: "CRM", tabHub: "हब" }
};

function notify(msg) {
  const el = $("#toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => el.classList.add("hidden"), 2800);
}

function loadStore(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

// --- 1. Celebration Party Burst & Creative Fireblaze Embers ---
function triggerPartyBurst(customEmojis = null) {
  const layer = $("#burst-layer");
  if (!layer) return;
  const emojis = customEmojis || ["✨", "🚀", "🎉", "🔥", "💚", "💎", "⭐"];
  for (let i = 0; i < 22; i++) {
    const span = document.createElement("span");
    span.className = "burst-particle";
    span.textContent = emojis[i % emojis.length];
    span.style.left = `${8 + Math.random() * 84}%`;
    span.style.animationDelay = `${Math.random() * 0.25}s`;
    layer.appendChild(span);
    setTimeout(() => span.remove(), 1700);
  }
}
function syncFireblazeEmbers(themeId) {
  const layer = $("#fireblaze-layer");
  if (!layer) return;
  const active = themeId === "fireblaze";
  layer.classList.toggle("hidden", !active);
  if (active && !layer.childElementCount) {
    const colors = ["#ff5722", "#ffb300", "#ff2a6d", "#ff8a50"];
    for (let i = 0; i < 22; i++) {
      const dot = document.createElement("span");
      dot.className = "ember-dot";
      const size = 4 + (i % 5) * 1.4;
      dot.style.width = `${size}px`;
      dot.style.height = `${size}px`;
      dot.style.left = `${(i * 4.7 + (i % 3) * 2) % 98}%`;
      dot.style.background = colors[i % colors.length];
      dot.style.boxShadow = `0 0 ${size * 2}px ${colors[i % colors.length]}`;
      dot.style.animationDuration = `${4.5 + (i % 6) * 0.9}s`;
      dot.style.animationDelay = `${-(i * 0.45)}s`;
      layer.appendChild(dot);
    }
  }
}
function triggerFireblaze(activateTheme = false) {
  if (activateTheme) applyTheme("fireblaze");
  triggerPartyBurst(["🔥", "🌋", "⚡", "🧡", "✨", "💥"]);
  notify(activateTheme ? "Fireblaze theme & ember mode ignited 🔥" : "Fireblaze burst unleashed 🔥");
}
window.__dharmTriggerFireblaze = triggerFireblaze;

$("#party-burst-btn")?.addEventListener("click", () => { triggerPartyBurst(); notify("Sangam workspace energized!"); });
$("#mobile-party-btn")?.addEventListener("click", () => triggerPartyBurst());
$("#hub-fireblaze-btn")?.addEventListener("click", () => triggerFireblaze(true));

// --- 1b. Creative Fireblaze Studio Canvas Generator ---
const FB_STYLES = {
  volcanic: { c1: "#1a0502", c2: "#4d1206", accent: "#ff5722", glow: "#ffb300", badge: "VOLCANIC FIREBLAZE" },
  solar: { c1: "#1a0d02", c2: "#542a04", accent: "#ffb300", glow: "#ffe066", badge: "SOLAR GOLD SPARK" },
  phoenix: { c1: "#1a030f", c2: "#4c0a2b", accent: "#ff2a6d", glow: "#ff85a1", badge: "PHOENIX RISE" },
  inferno: { c1: "#14040a", c2: "#3b101e", accent: "#ff6b4a", glow: "#00f5a0", badge: "ELECTRIC EMBER" }
};
let activeFbStyle = "volcanic";

function renderFireblazeCard() {
  const canvas = $("#fb-canvas");
  if (!canvas) return;
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  const st = FB_STYLES[activeFbStyle] || FB_STYLES.volcanic;
  const w = canvas.width;
  const h = canvas.height;
  const grad = ctx.createLinearGradient(0, 0, w, h);
  grad.addColorStop(0, st.c1);
  grad.addColorStop(0.55, st.c2);
  grad.addColorStop(1, "#080201");
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, w, h);

  // Glowing ember orbs
  for (let i = 0; i < 18; i++) {
    const rx = ((i * 89 + 40) % (w - 40)) + 20;
    const ry = ((i * 53 + 25) % (h - 40)) + 20;
    const rad = 10 + (i % 4) * 14;
    const orb = ctx.createRadialGradient(rx, ry, 1, rx, ry, rad * 2);
    orb.addColorStop(0, i % 2 === 0 ? st.glow : st.accent);
    orb.addColorStop(1, "rgba(0,0,0,0)");
    ctx.globalAlpha = 0.25;
    ctx.fillStyle = orb;
    ctx.beginPath();
    ctx.arc(rx, ry, rad * 2, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.globalAlpha = 1;

  // Frame border
  ctx.strokeStyle = st.accent;
  ctx.lineWidth = 3;
  ctx.strokeRect(14, 14, w - 28, h - 28);

  // Badge
  ctx.fillStyle = st.glow;
  ctx.font = "700 16px 'JetBrains Mono', monospace";
  ctx.fillText(`🔥 ${st.badge} • SANGAM`, 42, 62);

  // Wrapped headline
  const raw = ($("#fb-quote-in")?.value || "Unstoppable Fireblaze Energy — Build, Ship & Shine!").trim();
  ctx.fillStyle = "#fff8f5";
  ctx.font = "700 32px 'Space Grotesk', sans-serif";
  const words = raw.split(/\s+/);
  const lines = [];
  let line = "";
  for (const word of words) {
    const test = line ? `${line} ${word}` : word;
    if (ctx.measureText(test).width > w - 88) {
      if (line) lines.push(line);
      line = word;
    } else {
      line = test;
    }
  }
  if (line) lines.push(line);
  lines.slice(0, 4).forEach((ln, idx) => {
    ctx.fillText(ln, 42, 120 + idx * 42);
  });
}

document.querySelectorAll("[data-fb-style]").forEach((btn) => {
  btn.addEventListener("click", () => {
    activeFbStyle = btn.dataset.fbStyle;
    document.querySelectorAll("[data-fb-style]").forEach((b) => b.classList.toggle("active", b === btn));
    renderFireblazeCard();
  });
});
$("#fb-quote-in")?.addEventListener("input", renderFireblazeCard);
$("#fb-theme-btn")?.addEventListener("click", () => triggerFireblaze(true));
$("#fb-ignite-btn")?.addEventListener("click", () => triggerFireblaze(false));
$("#fb-download-btn")?.addEventListener("click", () => {
  const c = $("#fb-canvas");
  if (!c) return;
  renderFireblazeCard();
  const a = document.createElement("a");
  a.href = c.toDataURL("image/png");
  a.download = `dharm-fireblaze-${Date.now()}.png`;
  a.click();
  notify("Fireblaze card downloaded!");
});
$("#fb-send-reels-btn")?.addEventListener("click", () => {
  const c = $("#fb-canvas");
  if (!c) return;
  renderFireblazeCard();
  const url = c.toDataURL("image/jpeg", 0.85);
  const txt = ($("#fb-quote-in")?.value || "Fireblaze Energy 🔥").trim();
  window.dispatchEvent(new CustomEvent("dharm:fireblaze-to-reels", { detail: { caption: `🔥 ${txt}`, imageUrl: url } }));
});
$("#fb-send-chat-btn")?.addEventListener("click", () => {
  const c = $("#fb-canvas");
  if (!c) return;
  renderFireblazeCard();
  const url = c.toDataURL("image/jpeg", 0.85);
  const txt = ($("#fb-quote-in")?.value || "Fireblaze Energy 🔥").trim();
  triggerFireblaze(false);
  window.dispatchEvent(new CustomEvent("dharm:fireblaze-to-chat", { detail: { text: `🔥 ${txt}`, imageUrl: url } }));
});
renderFireblazeCard();

// --- 2. 9 Themes (White & Grey Default) & 6 Textures ---
function applyTheme(id) {
  const prev = localStorage.getItem("dharm_theme");
  if (prev && prev !== id) localStorage.setItem("dharm_prev_theme", prev);
  document.documentElement.setAttribute("data-theme", id);
  localStorage.setItem("dharm_theme", id);
  document.querySelectorAll(".theme-chip").forEach((b) => b.classList.toggle("active", b.dataset.themeId === id));
  syncFireblazeEmbers(id);
}
window.__dharmApplyTheme = applyTheme;
window.__dharmThemes = THEMES;
const themeGrid = $("#theme-grid");
if (themeGrid) {
  themeGrid.innerHTML = THEMES.map((t) => `
    <button type="button" class="theme-chip" data-theme-id="${t.id}">
      <span class="theme-dot" style="background:${t.dot}"></span>
      <span>${t.label}</span>
    </button>
  `).join("");
  themeGrid.querySelectorAll(".theme-chip").forEach((btn) => {
    btn.addEventListener("click", () => { applyTheme(btn.dataset.themeId); notify(`Theme: ${btn.textContent.trim()}`); });
  });
}
applyTheme(localStorage.getItem("dharm_theme") || "serene-ivory");

const savedTexture = localStorage.getItem("dharm_texture") || "solid-minimal";
document.documentElement.setAttribute("data-texture", savedTexture);
if ($("#texture-select")) $("#texture-select").value = savedTexture;
window.__dharmApplyTexture = (tex) => {
  document.documentElement.setAttribute("data-texture", tex);
  localStorage.setItem("dharm_texture", tex);
  if ($("#texture-select")) $("#texture-select").value = tex;
};
$("#texture-select")?.addEventListener("change", (e) => {
  window.__dharmApplyTexture(e.target.value);
  notify("Wallpaper texture updated");
});

// --- 3. EN/GU/HI Localization ---
function applyLang(lang) {
  const dict = I18N[lang] || I18N.en;
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    if (dict[key]) el.textContent = dict[key];
  });
  localStorage.setItem("dharm_lang", lang);
}
const savedLang = localStorage.getItem("dharm_lang") || "en";
if ($("#lang-select")) $("#lang-select").value = savedLang;
applyLang(savedLang);
$("#lang-select")?.addEventListener("change", (e) => { applyLang(e.target.value); notify("Language updated"); });

// --- 4. Local photo preview on Reels composer ---
$("#post-local-photo")?.addEventListener("change", (e) => {
  const file = e.target.files?.[0];
  if (!file) return;
  $("#local-photo-preview").src = URL.createObjectURL(file);
  $("#local-photo-preview-wrap").classList.remove("hidden");
  notify("Photo attached locally for preview");
});

// --- 5. India +91 Calling & Contacts ---
// Compact client-side image resizer for reliable localStorage photo persistence
function readResizedPhoto(file, maxDim = 240) {
  return new Promise((resolve) => {
    if (!file) return resolve(null);
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height, 1));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const c = document.createElement("canvas");
        c.width = w; c.height = h;
        c.getContext("2d").drawImage(img, 0, 0, w, h);
        resolve(c.toDataURL("image/jpeg", 0.78));
      };
      img.onerror = () => resolve(null);
      img.src = reader.result;
    };
    reader.onerror = () => resolve(null);
    reader.readAsDataURL(file);
  });
}

// --- 5. Universal Global & India (+91) Dialer + Photo Contacts ---
function normalizeIndiaPhone(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  let core = digits;
  if (core.length === 12 && core.startsWith("91")) core = core.slice(2);
  if (core.length === 11 && core.startsWith("0")) core = core.slice(1);
  const valid = /^[6-9]\d{9}$/.test(core);
  return { valid, e164: valid ? `+91${core}` : "", pretty: valid ? `+91 ${core.slice(0, 5)} ${core.slice(5)}` : "" };
}
function normalizeDialPhone(raw, code) {
  if (code === "+91") return normalizeIndiaPhone(raw);
  const digits = String(raw || "").replace(/\D/g, "");
  const valid = digits.length >= 7 && digits.length <= 14;
  return { valid, e164: valid ? `${code}${digits}` : "", pretty: valid ? `${code} ${digits}` : "" };
}

let pendingDialPhoto = null;
$("#in-photo-in")?.addEventListener("change", async (e) => {
  const dataUrl = await readResizedPhoto(e.target.files?.[0]);
  if (dataUrl) {
    pendingDialPhoto = dataUrl;
    const prev = $("#in-photo-preview");
    if (prev) { prev.src = dataUrl; prev.classList.remove("hidden"); }
    notify("Contact photo ready!");
  }
});

function updateDialStatus() {
  const code = $("#dial-code-sel")?.value || "+91";
  const raw = $("#in-phone")?.value || "";
  const el = $("#in-phone-status");
  if (!el) return;
  if (!raw.trim()) { el.textContent = `Ready • ${code}`; return; }
  const res = normalizeDialPhone(raw, code);
  el.textContent = res.valid
    ? `Ready to call: ${res.pretty}`
    : code === "+91" ? "Enter a 10-digit Indian number starting with 6–9" : `Enter 7–14 digits for ${code}`;
}

function renderIndiaContacts() {
  const q = ($("#in-contact-search")?.value || "").trim().toLowerCase();
  const list = loadStore("dharm_in_contacts", []).filter((c) => !q || `${c.name} ${c.pretty} ${c.phone}`.toLowerCase().includes(q));
  const box = $("#saved-india-contacts");
  if (!box) return;
  box.innerHTML = list.map((c, idx) => `
    <div class="dial-contact-card">
      <button type="button" class="clickable-person" data-chat-contact="${idx}" title="Tap photo or name to chat">
        ${c.photo ? `<img class="mini-avatar" src="${esc(c.photo)}" alt="${esc(c.name)}" />` : `<span class="mini-avatar fallback">${esc((c.name || "?").slice(0, 1).toUpperCase())}</span>`}
        <div class="dial-contact-meta">
          <strong>${esc(c.name)}</strong>
          <span>${esc(c.pretty || c.phone || c.info || "Direct Chat")}</span>
        </div>
      </button>
      <button type="button" class="primary-btn sm" data-chat-contact="${idx}">💬</button>
      ${c.phone ? `<a class="ghost-btn sm" href="tel:${esc(c.phone)}">📞</a>` : ""}
      <button type="button" class="ghost-btn sm" data-del-contact="${idx}" title="Delete">✕</button>
    </div>
  `).join("") || `<div class="post-handle">No saved contacts yet — add a person above or tap + Add Anyone!</div>`;
  box.querySelectorAll("[data-chat-contact]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const c = list[Number(btn.dataset.chatContact)];
      if (c && window.openDharmChatWith) {
        window.openDharmChatWith({ name: c.name, subtitle: c.pretty || c.phone || c.info || "Saved Contact", phone: c.phone || "", photo: c.photo || "" });
      }
    });
  });
  box.querySelectorAll("[data-del-contact]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = list[Number(btn.dataset.delContact)];
      if (!target) return;
      const next = loadStore("dharm_in_contacts", []).filter((c) => !(c.name === target.name && c.phone === target.phone));
      localStorage.setItem("dharm_in_contacts", JSON.stringify(next));
      renderIndiaContacts();
      notify("Contact removed");
    });
  });
}
renderIndiaContacts();
window.addEventListener("dharm:contacts-sync", renderIndiaContacts);

$("#in-phone")?.addEventListener("input", updateDialStatus);
$("#dial-code-sel")?.addEventListener("change", updateDialStatus);
$("#in-contact-search")?.addEventListener("input", renderIndiaContacts);

document.querySelectorAll("[data-kp]").forEach((btn) => {
  btn.addEventListener("click", () => {
    const inp = $("#in-phone");
    if (!inp) return;
    const k = btn.dataset.kp;
    if (k === "CLR") inp.value = "";
    else if (k === "DEL") inp.value = inp.value.slice(0, -1);
    else if (inp.value.replace(/\D/g, "").length < 14) inp.value += k;
    updateDialStatus();
  });
});

$("#in-paste-btn")?.addEventListener("click", async () => {
  try {
    const txt = (await navigator.clipboard.readText()).trim();
    if ($("#in-phone")) $("#in-phone").value = txt;
    updateDialStatus();
    notify("Pasted number!");
  } catch { notify("Clipboard permission denied — paste directly in box"); }
});

$("#in-copy-btn")?.addEventListener("click", async () => {
  const code = $("#dial-code-sel")?.value || "+91";
  const res = normalizeDialPhone($("#in-phone")?.value || "", code);
  if (!res.valid) return notify("Enter a valid phone number first");
  await navigator.clipboard.writeText(res.e164).catch(() => undefined);
  notify(`Copied ${res.pretty}`);
});

$("#in-dial-btn")?.addEventListener("click", () => {
  const code = $("#dial-code-sel")?.value || "+91";
  const res = normalizeDialPhone($("#in-phone")?.value, code);
  if (!res.valid) return notify(`Enter a valid ${code} phone number`);
  const name = ($("#in-name")?.value || "Contact").trim();
  callLogs.unshift({ id: "call_" + Date.now(), name, phone: res.pretty, type: "audio", status: "outgoing", duration: "Dialed", time: new Date().toLocaleTimeString() });
  localStorage.setItem("dharm_call_logs", JSON.stringify(callLogs.slice(0, 100)));
  renderCalls();
  window.location.href = `tel:${res.e164}`;
});

$("#in-chat-btn")?.addEventListener("click", () => {
  const code = $("#dial-code-sel")?.value || "+91";
  const rawPhone = ($("#in-phone")?.value || "").trim();
  const name = ($("#in-name")?.value || "").trim();
  const res = normalizeDialPhone(rawPhone, code);
  const label = name || (res.valid ? res.pretty : rawPhone);
  if (!label) return notify("Enter a contact name or phone number first");
  if (window.openDharmChatWith) {
    window.openDharmChatWith({
      name: label,
      subtitle: res.valid ? res.pretty : rawPhone || "Direct Chat",
      phone: res.valid ? res.e164 : rawPhone,
      photo: pendingDialPhoto || ""
    });
  }
});

$("#in-save-btn")?.addEventListener("click", () => {
  const code = $("#dial-code-sel")?.value || "+91";
  const res = normalizeDialPhone($("#in-phone")?.value, code);
  if (!res.valid) return notify(`Enter a valid ${code} phone number`);
  const name = ($("#in-name")?.value || "Contact").trim().slice(0, 50);
  const list = loadStore("dharm_in_contacts", []).filter((c) => c.phone !== res.e164);
  list.unshift({ name, phone: res.e164, pretty: res.pretty, photo: pendingDialPhoto || "" });
  localStorage.setItem("dharm_in_contacts", JSON.stringify(list.slice(0, 50)));
  pendingDialPhoto = null;
  $("#in-photo-preview")?.classList.add("hidden");
  renderIndiaContacts();
  notify(`Saved ${name} (${res.pretty})`);
});

// --- 6. Sangam AI Role-Aware Template Studio (For Everyone) ---
function getWorldContext() {
  const p = loadStore("dharm_world_profile", null);
  if (!p) return { role: "Member", area: "Your Area" };
  const area = (p.city || p.state || p.country || "Your Area").trim();
  const role = p.primaryRoleId === "custom" && p.customRoleTitle ? p.customRoleTitle : (p.primaryRoleId || "Member");
  return { role, area };
}
const UNIVERSAL_AI_DRAFTS = {
  proposal: (n, a) => `Proposal for ${n} (${a})\n\n• Scope: Complete Sangam digital rollout & customer onboarding\n• Timeline: 2 weeks (Setup → Testing → Launch)\n• Support: Priority calls, updates & team training\n\nReply 'APPROVED' to lock our start date!`,
  teacher: (n, a) => `Class Notice — ${n} (${a})\n\nHello Parents & Students! Today's lesson notes and practice questions are ready. Please complete revision before tomorrow morning. Reply here anytime for doubts.\n\nParent-Teacher updates stay organized inside Sangam.`,
  distributor: (n, a) => `Fresh Stock & Wholesale Rates — ${n} (${a})\n\nNew inventory arrived at our ${a} depot!\n• Slab discounts live for bulk orders\n• Same-day dispatch confirmation with tracking\n\nReply with SKU + quantity to book today's slot.`,
  offer: (n, a) => `Special Offer at ${n} (${a})!\n\nLimited-time savings for our local customers today! Flat 15% off on featured combos. Reply with your list for fast counter pickup or doorstep delivery.`,
  farmer: (n, a) => `Fresh Harvest Update — ${n} (${a})\n\nDirect from farm to buyer! Grade-A seasonal produce ready for pickup or bulk loading. Message today's required quantity for best mandi rate & photos.`,
  gst: (n, a) => `GST & Payment Reminder — ${n} (${a})\n\nPlease find your itemized invoice summary attached (CGST + SGST included). Let us know if you need a revised PDF or UPI payment link.`,
  family: (n, a) => `Warm Check-In — ${n} (${a})\n\nHey everyone! Hope your week is going wonderfully. Thinking of a relaxed get-together or quick group call soon—reply with your free time!`,
  code: (n) => `// Starter snippet for ${n}\nfun greetUser(name: String, area: String): String {\n    return "Welcome $name from $area to Sangam!"\n}`,
  status: (n, a) => `Big milestones ahead with ${n} in ${a}! ✨ Connecting communities, businesses & creators seamlessly on Sangam.\n#Sangam #${a.replace(/\s+/g, "")} #Growth #Community`
};
function solveSuperWorkPromptLocally(rawPrompt, area, role) {
  const clean = String(rawPrompt || "").trim() || "Your Community";
  const lower = clean.toLowerCase();
  const amountMatch = clean.replace(/,/g, "").match(/(?:₹|rs\.?|inr|\$)?\s*(\d+(?:\.\d+)?)/i);
  const gstMatch = clean.match(/(\d+(?:\.\d+)?)\s*%\s*gst/i) || clean.match(/gst\s*(\d+(?:\.\d+)?)/i);
  if (/gst|bill|invoice|tax|payment|upi/.test(lower) && amountMatch) {
    const base = Number(amountMatch[1]) || 10000;
    const rate = gstMatch ? Number(gstMatch[1]) : 18;
    const gstAmt = (base * rate) / 100;
    const total = base + gstAmt;
    return `GST & Invoice Summary (${area})\n• Base Amount: ₹${base.toFixed(2)}\n• GST (${rate}%): ₹${gstAmt.toFixed(2)} (CGST ₹${(gstAmt / 2).toFixed(2)} + SGST ₹${(gstAmt / 2).toFixed(2)})\n• Grand Total: ₹${total.toFixed(2)}\n\nReady-to-send message:\nHello! Here is the summary for ${clean}: Taxable ₹${base.toFixed(2)} + ${rate}% GST (₹${gstAmt.toFixed(2)}) = Total ₹${total.toFixed(2)}. Please confirm UPI payment when ready. 🙏`;
  }
  if (/teach|class|student|homework|lesson|quiz|exam|parent/.test(lower)) return UNIVERSAL_AI_DRAFTS.teacher(clean, area);
  if (/stock|wholesale|dealer|distributor|dispatch|sku|order/.test(lower)) return UNIVERSAL_AI_DRAFTS.distributor(clean, area);
  if (/offer|sale|discount|shop|customer|combo|festival/.test(lower)) return UNIVERSAL_AI_DRAFTS.offer(clean, area);
  if (/farm|crop|mandi|harvest|seed|dairy|soil/.test(lower)) return UNIVERSAL_AI_DRAFTS.farmer(clean, area);
  if (/family|home|dinner|weekend|trip|party/.test(lower)) return UNIVERSAL_AI_DRAFTS.family(clean, area);
  if (/code|kotlin|javascript|bug|api|html|sql/.test(lower)) return UNIVERSAL_AI_DRAFTS.code(clean, area);
  if (/reel|caption|hashtag|video|post|status/.test(lower)) return UNIVERSAL_AI_DRAFTS.status(clean, area);
  return `Sangam Super AI (${role} • ${area})\n\nTask understood: ${clean}\n\n• Clear Draft: "Hi team, sharing an update on ${clean}. Everything is organized for ${area} — reply with any quick adjustments so we can finalize today!"\n• Next Step: Review tone, tap Read Aloud, or Send directly to Chat or Reels.`;
}

function runWebAiDraft(modeOverride) {
  const mode = modeOverride || $("#ai-mode-sel")?.value || "auto";
  if ($("#ai-mode-sel")) $("#ai-mode-sel").value = mode;
  const { area, role } = getWorldContext();
  const topic = ($("#ai-name-in")?.value || "Your Community").trim();
  const out = mode === "auto"
    ? solveSuperWorkPromptLocally(topic, area, role)
    : (UNIVERSAL_AI_DRAFTS[mode] || UNIVERSAL_AI_DRAFTS.proposal)(topic, area);
  if ($("#ai-output")) $("#ai-output").textContent = out;
  notify(`Super AI ready for ${area}!`);
}
document.querySelectorAll("[data-aimode]").forEach((btn) => {
  btn.addEventListener("click", () => runWebAiDraft(btn.dataset.aimode));
});
$("#ai-gen-btn")?.addEventListener("click", () => runWebAiDraft());
$("#ai-copy-btn")?.addEventListener("click", async () => {
  await navigator.clipboard.writeText($("#ai-output")?.textContent || "").catch(() => undefined);
  notify("Draft copied!");
});
function speakTextClean(text, langTag, onDone) {
  const clean = String(text || "").replace(/[*_`#~]+/g, "").trim();
  if (!clean) {
    if (onDone) onDone();
    return notify("Nothing to read aloud");
  }
  if (!("speechSynthesis" in window)) {
    if (onDone) onDone();
    return notify("Read Aloud is not supported in this browser");
  }
  window.speechSynthesis.cancel();
  const utter = new SpeechSynthesisUtterance(clean.slice(0, 1200));
  if (langTag) utter.lang = langTag;
  utter.rate = 1.0;
  utter.onend = () => { if (onDone) onDone(); };
  utter.onerror = () => { if (onDone) onDone(); };
  window.speechSynthesis.speak(utter);
  notify("Reading aloud…");
}
$("#ai-speak-btn")?.addEventListener("click", () => speakTextClean($("#ai-output")?.textContent || ""));
$("#ai-share-btn")?.addEventListener("click", async () => {
  const text = $("#ai-output")?.textContent || "";
  if (navigator.share) {
    try { await navigator.share({ title: "Sangam AI Draft", text }); } catch {}
  } else {
    await navigator.clipboard.writeText(text).catch(() => undefined);
    notify("Copied draft for sharing!");
  }
});
$("#ai-to-feed-btn")?.addEventListener("click", () => {
  const text = $("#ai-output")?.textContent || "";
  if ($("#post-caption")) $("#post-caption").value = text;
  document.querySelector('[data-tab="reels"]')?.click();
  notify("Draft sent to Reels composer!");
});

// --- 6a. Live Voice Call with Sangam AI (Web Speech API) + In-Call AI Co-Pilot ---
const SpeechRecCtor = window.SpeechRecognition || window.webkitSpeechRecognition;
let liveAiAutoLoop = true;
let liveAiTtsOn = true;
let liveAiListening = false;
let liveAiRecognition = null;
let lastLiveAiReply = "Namaste! Speak or type anything below — I can draft bills, messages, lesson plans, mandi notes, reels, or tasks without any commands.";

function appendLiveAiLine(speaker, text) {
  const box = $("#live-ai-transcript");
  if (!box) return;
  box.textContent = `${box.textContent}\n\n${speaker}: ${text}`;
  box.scrollTop = box.scrollHeight;
}

function handleLiveAiPrompt(promptText, isCallCopilot) {
  const clean = String(promptText || "").trim();
  if (!clean) return;
  const { area, role } = getWorldContext();
  const reply = solveSuperWorkPromptLocally(clean, area, role);
  if (isCallCopilot) {
    if ($("#call-ai-out")) $("#call-ai-out").textContent = reply;
    return;
  }
  lastLiveAiReply = reply;
  appendLiveAiLine("You", clean);
  appendLiveAiLine("Sangam AI", reply);
  if (liveAiTtsOn) {
    if ($("#live-ai-status")) $("#live-ai-status").textContent = "Speaking reply aloud…";
    const lang = $("#live-ai-lang-sel")?.value || "en-IN";
    speakTextClean(reply, lang, () => {
      const modalOpen = !$("#live-ai-call-modal")?.classList.contains("hidden");
      if (modalOpen && liveAiAutoLoop && SpeechRecCtor) {
        startWebLiveAiListen();
      } else if ($("#live-ai-status")) {
        $("#live-ai-status").textContent = "Tap Mic Orb to speak again";
      }
    });
  }
}

function startWebLiveAiListen() {
  if (!SpeechRecCtor) {
    if ($("#live-ai-status")) $("#live-ai-status").textContent = "Voice recognition unavailable in this browser — type below!";
    return;
  }
  try { window.speechSynthesis?.cancel(); } catch {}
  try { liveAiRecognition?.abort(); } catch {}
  const rec = new SpeechRecCtor();
  liveAiRecognition = rec;
  rec.lang = $("#live-ai-lang-sel")?.value || "en-IN";
  rec.interimResults = true;
  rec.maxAlternatives = 1;
  liveAiListening = true;
  if ($("#live-ai-status")) $("#live-ai-status").textContent = "Listening live… speak naturally!";
  if ($("#live-ai-mic-orb")) $("#live-ai-mic-orb").textContent = "⏹️";

  rec.onresult = (ev) => {
    let transcript = "";
    let isFinal = false;
    for (let i = ev.resultIndex; i < ev.results.length; i++) {
      transcript += ev.results[i][0].transcript;
      if (ev.results[i].isFinal) isFinal = true;
    }
    if ($("#live-ai-partial")) $("#live-ai-partial").textContent = transcript ? `“${transcript}”` : "Listening…";
    if (isFinal && transcript.trim()) {
      liveAiListening = false;
      if ($("#live-ai-mic-orb")) $("#live-ai-mic-orb").textContent = "🎙️";
      handleLiveAiPrompt(transcript.trim(), false);
    }
  };
  rec.onerror = () => {
    liveAiListening = false;
    if ($("#live-ai-mic-orb")) $("#live-ai-mic-orb").textContent = "🎙️";
    if ($("#live-ai-status")) $("#live-ai-status").textContent = "Mic paused — tap Mic Orb or type below.";
  };
  rec.onend = () => {
    liveAiListening = false;
    if ($("#live-ai-mic-orb")) $("#live-ai-mic-orb").textContent = "🎙️";
  };
  rec.start();
}

function openLiveAiCallModal() {
  $("#live-ai-call-modal")?.classList.remove("hidden");
  startWebLiveAiListen();
}
function closeLiveAiCallModal() {
  try { liveAiRecognition?.abort(); } catch {}
  try { window.speechSynthesis?.cancel(); } catch {}
  liveAiListening = false;
  $("#live-ai-call-modal")?.classList.add("hidden");
}

$("#open-live-ai-call-btn")?.addEventListener("click", openLiveAiCallModal);
$("#studio-live-ai-call-btn")?.addEventListener("click", openLiveAiCallModal);
$("#live-ai-close-btn")?.addEventListener("click", closeLiveAiCallModal);
$("#live-ai-mic-orb")?.addEventListener("click", () => {
  if (liveAiListening) {
    try { liveAiRecognition?.stop(); } catch {}
    liveAiListening = false;
    $("#live-ai-mic-orb").textContent = "🎙️";
  } else {
    startWebLiveAiListen();
  }
});
$("#live-ai-autoloop-btn")?.addEventListener("click", () => {
  liveAiAutoLoop = !liveAiAutoLoop;
  $("#live-ai-autoloop-btn").textContent = `Auto-Listen: ${liveAiAutoLoop ? "ON" : "OFF"}`;
});
$("#live-ai-mute-tts-btn")?.addEventListener("click", () => {
  liveAiTtsOn = !liveAiTtsOn;
  if (!liveAiTtsOn) { try { window.speechSynthesis?.cancel(); } catch {} }
  $("#live-ai-mute-tts-btn").textContent = `Voice Reply: ${liveAiTtsOn ? "ON" : "OFF"}`;
});
$("#live-ai-text-send")?.addEventListener("click", () => {
  const inp = $("#live-ai-text-in");
  if (!inp || !inp.value.trim()) return;
  const q = inp.value.trim();
  inp.value = "";
  handleLiveAiPrompt(q, false);
});
$("#live-ai-text-in")?.addEventListener("keydown", (e) => {
  if (e.key === "Enter") {
    e.preventDefault();
    $("#live-ai-text-send")?.click();
  }
});

$("#live-ai-speak-btn")?.addEventListener("click", () => {
  const lang = $("#live-ai-lang-sel")?.value || "en-IN";
  speakTextClean(lastLiveAiReply, lang);
});
$("#live-ai-copy-btn")?.addEventListener("click", async () => {
  await navigator.clipboard.writeText(lastLiveAiReply).catch(() => undefined);
  notify("AI reply copied!");
});
$("#live-ai-send-chat-btn")?.addEventListener("click", async () => {
  closeLiveAiCallModal();
  if (window.sendTextToActiveDharmChat) {
    await window.sendTextToActiveDharmChat(lastLiveAiReply);
  }
});

$("#call-ai-copilot-btn")?.addEventListener("click", () => {
  $("#call-ai-copilot-box")?.classList.toggle("hidden");
});
$("#call-ai-ask-btn")?.addEventListener("click", () => {
  handleLiveAiPrompt($("#call-ai-in")?.value || "", true);
});
$("#call-ai-copy-btn")?.addEventListener("click", async () => {
  await navigator.clipboard.writeText($("#call-ai-out")?.textContent || "").catch(() => undefined);
  notify("Co-Pilot reply copied!");
});
$("#call-ai-send-btn")?.addEventListener("click", async () => {
  const reply = $("#call-ai-out")?.textContent || "";
  if (window.sendTextToActiveDharmChat) {
    await window.sendTextToActiveDharmChat(reply);
  }
});
$("#call-ai-mic-btn")?.addEventListener("click", () => {
  if (!SpeechRecCtor) return notify("Browser voice recognition unavailable — type below");
  const rec = new SpeechRecCtor();
  rec.lang = $("#live-ai-lang-sel")?.value || "en-IN";
  rec.onresult = (ev) => {
    const heard = ev.results?.[0]?.[0]?.transcript || "";
    if ($("#call-ai-in")) $("#call-ai-in").value = heard;
    handleLiveAiPrompt(heard, true);
  };
  rec.start();
  notify("Listening for call question…");
});

// --- 6b. Offline Tone Rewriter & Summary Assistant (zero external API keys) ---
function rewriteTextLocally(raw, mode) {
  const cleaned = String(raw || "").trim().replace(/\s+/g, " ");
  if (!cleaned) return "Paste or type some text above first.";
  const sentences = cleaned.split(/(?<=[.!?])\s+/).filter(Boolean);
  const cap = (s) => s ? s.charAt(0).toUpperCase() + s.slice(1) : s;
  switch (mode) {
    case "formal": {
      const body = sentences.map((s) => cap(s).replace(/\bgonna\b/gi, "going to").replace(/\bwanna\b/gi, "would like to").replace(/\bu\b/gi, "you").replace(/\bthx\b/gi, "thank you")).join(" ");
      return `Dear Sir / Madam,\n\n${body}${/[.!?]$/.test(body) ? "" : "."}\n\nBest regards,`;
    }
    case "friendly":
      return `Hey there! 😊 ${cap(cleaned)} Let me know what you think! 👍`;
    case "short":
      return (sentences[0] || cleaned).slice(0, 140) + (cleaned.length > 140 ? "…" : "");
    case "bullets":
      return (sentences.length > 1 ? sentences : cleaned.split(/[,;]+/)).map((s) => `• ${cap(s.trim())}`).filter((x) => x.length > 2).join("\n");
    case "summary": {
      const key = sentences.length <= 2 ? cleaned : `${sentences[0]} ${sentences[sentences.length - 1]}`;
      return `Key Summary (${cleaned.split(" ").length} words → ${key.split(" ").length} words):\n${cap(key)}`;
    }
    case "grammar":
      return sentences.map((s) => {
        const t = cap(s.trim());
        return /[.!?]$/.test(t) ? t : `${t}.`;
      }).join(" ");
    default:
      return cleaned;
  }
}
document.querySelectorAll("[data-tone]").forEach((btn) => {
  btn.addEventListener("click", () => {
    const out = rewriteTextLocally($("#tone-input")?.value || "", btn.dataset.tone);
    if ($("#tone-output")) $("#tone-output").textContent = out;
    notify(`Applied ${btn.dataset.tone} rewrite!`);
  });
});
$("#tone-copy-btn")?.addEventListener("click", async () => {
  await navigator.clipboard.writeText($("#tone-output")?.textContent || "").catch(() => undefined);
  notify("Rewritten text copied!");
});
$("#tone-speak-btn")?.addEventListener("click", () => speakTextClean($("#tone-output")?.textContent || ""));

// --- 7. Photo Filter & Rotate Studio ---
const canvas = $("#editor-canvas");
const ctx = canvas?.getContext("2d");
let editorImg = null;
let editorAngle = 0;

function drawEditor() {
  if (!canvas || !ctx || !editorImg) return;
  const swapped = editorAngle % 180 !== 0;
  const scale = Math.min(1, 900 / (swapped ? editorImg.height : editorImg.width));
  const w = Math.round((swapped ? editorImg.height : editorImg.width) * scale);
  const h = Math.round((swapped ? editorImg.width : editorImg.height) * scale);
  canvas.width = w;
  canvas.height = h;
  ctx.save();
  ctx.filter = `brightness(${$("#flt-brightness").value}%) contrast(${$("#flt-contrast").value}%) saturate(${$("#flt-saturate").value}%) sepia(${$("#flt-sepia").value}%)`;
  ctx.translate(w / 2, h / 2);
  ctx.rotate((editorAngle * Math.PI) / 180);
  ctx.drawImage(editorImg, -(swapped ? h : w) / 2, -(swapped ? w : h) / 2, swapped ? h : w, swapped ? w : h);
  ctx.restore();
}
const seedImg = new Image();
seedImg.onload = () => { editorImg = seedImg; drawEditor(); };
seedImg.src = "./assets/reels-showcase.jpg";

$("#editor-file")?.addEventListener("change", (e) => {
  const file = e.target.files?.[0];
  if (!file) return;
  const img = new Image();
  img.onload = () => { editorImg = img; editorAngle = 0; drawEditor(); notify("Photo loaded in studio"); };
  img.src = URL.createObjectURL(file);
});
["#flt-brightness", "#flt-contrast", "#flt-saturate", "#flt-sepia"].forEach((id) => $(id)?.addEventListener("input", drawEditor));
$("#editor-rotate-btn")?.addEventListener("click", () => { editorAngle = (editorAngle + 90) % 360; drawEditor(); });
$("#editor-reset-btn")?.addEventListener("click", () => {
  $("#flt-brightness").value = 100; $("#flt-contrast").value = 100; $("#flt-saturate").value = 100; $("#flt-sepia").value = 0;
  editorAngle = 0; drawEditor();
});
$("#editor-download-btn")?.addEventListener("click", () => {
  if (!canvas) return;
  const a = document.createElement("a");
  a.download = `dharm-edited-${Date.now()}.png`;
  a.href = canvas.toDataURL("image/png");
  a.click();
  notify("Edited photo downloaded!");
});
$("#editor-send-feed-btn")?.addEventListener("click", () => {
  if (!canvas) return;
  $("#local-photo-preview").src = canvas.toDataURL("image/png");
  $("#local-photo-preview-wrap").classList.remove("hidden");
  document.querySelector('[data-tab="reels"]')?.click();
  notify("Edited photo sent to Reels composer!");
});

// --- 8. India GST & UPI Quote Generator ---
function updateGst() {
  const name = ($("#gst-name")?.value || "Customer").trim();
  const vpa = ($("#gst-vpa")?.value || "merchant@upi").trim();
  const base = Math.max(0, Number($("#gst-amount")?.value || 0));
  const slab = Number($("#gst-slab")?.value || 18);
  const tax = +(base * slab / 100).toFixed(2);
  const half = +(tax / 2).toFixed(2);
  const total = +(base + tax).toFixed(2);
  const quote = `Sangam GST Quote — ${name}\nBase: ₹${base.toFixed(2)} | GST (${slab}%): ₹${tax.toFixed(2)}\nCGST: ₹${half.toFixed(2)} + SGST: ₹${half.toFixed(2)}\nGrand Total: ₹${total.toFixed(2)}`;
  const upiUri = `upi://pay?pa=${encodeURIComponent(vpa)}&pn=${encodeURIComponent(name)}&am=${total.toFixed(2)}&cu=INR&tn=${encodeURIComponent("Sangam GST Invoice")}`;
  if ($("#gst-summary")) $("#gst-summary").textContent = quote;
  if ($("#upi-pay-link")) $("#upi-pay-link").href = upiUri;
  return { quote, upiUri };
}
["#gst-name", "#gst-vpa", "#gst-amount", "#gst-slab"].forEach((id) => $(id)?.addEventListener("input", updateGst));
updateGst();
$("#gst-copy-btn")?.addEventListener("click", async () => { await navigator.clipboard.writeText(updateGst().quote).catch(() => undefined); notify("GST quote copied!"); });
$("#upi-copy-btn")?.addEventListener("click", async () => { await navigator.clipboard.writeText(updateGst().upiUri).catch(() => undefined); notify("UPI link copied!"); });

// --- 9. Smart Lens QR/UPI & +91 Extractor ---
$("#lens-parse-btn")?.addEventListener("click", () => {
  const txt = ($("#lens-input")?.value || "").trim();
  if (!txt) return notify("Paste text or a upi://pay link first");
  const out = [];
  const upiMatch = txt.match(/upi:\/\/pay\?[^\s]+/i);
  if (upiMatch) {
    try {
      const u = new URL(upiMatch[0]);
      out.push(`UPI: ${u.searchParams.get("pn") || u.searchParams.get("pa")} (${u.searchParams.get("pa")}) ${u.searchParams.get("am") ? "₹" + u.searchParams.get("am") : ""}`);
    } catch { /* ignore */ }
  }
  const phoneHits = [...txt.matchAll(/(?:^|[\s,:;(])((?:\+?91[\s-]?)?[6-9]\d{4}[\s-]?\d{5})(?:$|[\s,;.)])/g)]
    .map((m) => normalizeIndiaPhone(m[1])).filter((p) => p.valid).map((p) => p.pretty);
  if (phoneHits.length) out.push(`+91 Numbers: ${[...new Set(phoneHits)].join(", ")}`);
  $("#lens-output").textContent = out.length ? out.join("  •  ") : "No UPI QR link or valid +91 mobile number detected.";
});

let camStream = null;
$("#lens-cam-btn")?.addEventListener("click", async () => {
  const vid = $("#lens-video");
  if (camStream) {
    camStream.getTracks().forEach((t) => t.stop());
    camStream = null; vid.classList.add("hidden"); $("#lens-cam-btn").textContent = "Camera Preview"; return;
  }
  try {
    camStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
    vid.srcObject = camStream; vid.classList.remove("hidden"); $("#lens-cam-btn").textContent = "Stop Camera";
  } catch {
    notify("Camera permission denied or unavailable");
  }
});

// --- 10. Updates Tab: Call History, CSV Export, Channels, Starred ---
let callFilter = "all";
let callLogs = loadStore("dharm_call_logs", SAMPLE_CALLS);
let channels = loadStore("dharm_channels", SAMPLE_CHANNELS);

function renderCalls() {
  const rows = callLogs.filter((c) => callFilter === "all" || c.status === callFilter || c.type === callFilter);
  const box = $("#calls-list");
  if (!box) return;
  box.innerHTML = rows.map((c) => `
    <div class="call-row">
      <div>
        <strong>${esc(c.name)}</strong>
        <div class="post-handle">${esc(c.phone)} · ${esc(c.type.toUpperCase())} · ${esc(c.status)} (${esc(c.duration)}) · ${esc(c.time)}</div>
      </div>
      <a class="primary-btn sm" href="tel:${esc(c.phone.replace(/\s+/g, ""))}">Redial</a>
    </div>
  `).join("") || `<div class="post-handle">No matching calls.</div>`;
}
function renderChannels() {
  if (!$("#channels-list")) return;
  $("#channels-list").innerHTML = channels.map((c) => `
    <div class="person-row">
      <div class="photo-pick-row">
        ${c.photo ? `<img class="mini-avatar" src="${esc(c.photo)}" alt="${esc(c.name || c.title || "Channel")}" />` : `<span class="mini-avatar fallback">${esc((c.name || c.title || "#").slice(0, 1).toUpperCase())}</span>`}
        <div><strong>${esc(c.name || c.title || "#channel")}</strong><div class="post-handle">${esc(c.handle || "ROOM")}</div><div>${esc(c.desc || "")}</div></div>
      </div>
    </div>
  `).join("");
}
renderCalls();
renderChannels();
document.querySelectorAll("[data-cfilter]").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll("[data-cfilter]").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active"); callFilter = btn.dataset.cfilter; renderCalls();
  });
});
document.querySelectorAll("[data-utab]").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll("[data-utab]").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    ["calls", "channels", "starred"].forEach((t) => $(`#utab-${t}`)?.classList.toggle("hidden", t !== btn.dataset.utab));
  });
});
$("#export-calls-csv")?.addEventListener("click", () => {
  const csv = ["Name,Phone,Type,Status,Duration,Time", ...callLogs.map((c) => `"${c.name}","${c.phone}",${c.type},${c.status},${c.duration},"${c.time}"`)].join("\n");
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob([csv], { type: "text/csv" }));
  a.download = "dharm-call-logs.csv"; a.click(); notify("Call logs CSV exported!");
});
function renderStarred() {
  const box = $("#starred-list");
  if (!box) return;
  const saved = loadStore("dharm_starred", []);
  const combined = [...saved, ...SAMPLE_STARRED.filter((x) => !saved.some((s) => s.id === x.id))];
  box.innerHTML = combined.map((s) => `
    <div class="person-row">
      <div style="flex:1;min-width:180px">
        <strong>★ ${esc(s.from || "Member")}</strong> <span class="post-handle">${esc(s.chatTitle || s.time || "")}</span>
        <div>${esc(s.text)}</div>
      </div>
      <div class="row-wrap">
        <button type="button" class="ghost-btn sm" data-star-chat="${esc(s.from || "")}">💬 Chat</button>
        ${saved.some((x) => x.id === s.id) ? `<button type="button" class="ghost-btn sm" data-unstar="${esc(s.id)}">Remove</button>` : ""}
      </div>
    </div>
  `).join("") || `<div class="post-handle">Star any message inside a chat to keep it handy here.</div>`;
  box.querySelectorAll("[data-star-chat]").forEach((b) => b.addEventListener("click", () => {
    if (window.openDharmChatWith) window.openDharmChatWith({ name: b.dataset.starChat || "Contact", subtitle: "From Starred" });
  }));
  box.querySelectorAll("[data-unstar]").forEach((b) => b.addEventListener("click", () => {
    const next = loadStore("dharm_starred", []).filter((x) => x.id !== b.dataset.unstar);
    localStorage.setItem("dharm_starred", JSON.stringify(next));
    renderStarred();
    notify("Removed from Starred");
  }));
}
renderStarred();
window.addEventListener("dharm:starred-sync", renderStarred);

// --- 11. Unified CRM Directory & Outreach Templates ---
let pendingCustPhoto = null;
$("#cust-photo-in")?.addEventListener("change", async (e) => {
  const dataUrl = await readResizedPhoto(e.target.files?.[0]);
  if (dataUrl) {
    pendingCustPhoto = dataUrl;
    const prev = $("#cust-photo-preview");
    if (prev) { prev.src = dataUrl; prev.classList.remove("hidden"); }
  }
});

let customers = loadStore("dharm_crm", SAMPLE_CUSTOMERS);
function renderCrm() {
  const q = ($("#crm-search")?.value || "").trim().toLowerCase();
  const visible = customers.filter((c) => !q || `${c.name} ${c.city} ${c.phone} ${c.handle}`.toLowerCase().includes(q));
  const box = $("#crm-list");
  if (!box) return;
  box.innerHTML = visible.map((c, idx) => `
    <div class="person-row">
      <button type="button" class="clickable-person" data-crm-chat="${idx}" title="Tap photo to chat with ${esc(c.name)}">
        ${c.photo ? `<img class="mini-avatar" src="${esc(c.photo)}" alt="${esc(c.name)}" />` : `<span class="mini-avatar fallback">${esc((c.name || "?").slice(0, 1).toUpperCase())}</span>`}
        <div>
          <strong>${esc(c.name)}</strong> <span class="chip-brand">${esc(c.channel)} · ${esc(c.stage)}</span>
          <div class="post-handle">${esc(c.city)} · ${esc(c.phone)} · ₹${Number(c.valueInr || 0).toLocaleString("en-IN")}</div>
        </div>
      </button>
      <div class="row-wrap">
        <button type="button" class="primary-btn sm" data-crm-chat="${idx}">💬 Chat</button>
        <a class="ghost-btn sm" href="tel:${esc(String(c.phone || "").replace(/\s+/g, ""))}">📞 Call</a>
      </div>
    </div>
  `).join("") || `<div class="post-handle">No customers match your search.</div>`;
  box.querySelectorAll("[data-crm-chat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const c = visible[Number(btn.dataset.crmChat)];
      if (c && window.openDharmChatWith) {
        window.openDharmChatWith({ name: c.name, subtitle: `${c.city} · ${c.phone}`, phone: c.phone, handle: c.handle, photo: c.photo || "" });
      }
    });
  });
}
renderCrm();
$("#crm-search")?.addEventListener("input", renderCrm);
$("#add-customer-btn")?.addEventListener("click", () => $("#customer-modal")?.classList.remove("hidden"));
$("#customer-modal-close")?.addEventListener("click", () => $("#customer-modal")?.classList.add("hidden"));
$("#customer-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  customers.unshift({
    id: "cust_" + Date.now(),
    name: $("#cust-name-in").value.trim(),
    city: $("#cust-city-in").value.trim() || "India",
    phone: $("#cust-phone-in").value.trim() || "+91 98000 00000",
    handle: $("#cust-handle-in").value.trim() || "@client",
    channel: "CL",
    stage: "Lead",
    valueInr: Number($("#cust-val-in").value || 0),
    photo: pendingCustPhoto || ""
  });
  pendingCustPhoto = null;
  $("#cust-photo-preview")?.classList.add("hidden");
  localStorage.setItem("dharm_crm", JSON.stringify(customers));
  $("#customer-modal").classList.add("hidden"); e.target.reset(); renderCrm(); notify("Customer added with photo!");
});
if ($("#templates-list")) {
  $("#templates-list").innerHTML = OUTREACH_TEMPLATES.map((t, i) => `
    <div class="card stack" style="padding:12px">
      <strong>${esc(t.title)}</strong>
      <div class="post-handle">${esc(t.body)}</div>
      <button type="button" class="ghost-btn sm" data-tpl="${i}">Copy Template</button>
    </div>
  `).join("");
  document.querySelectorAll("[data-tpl]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      await navigator.clipboard.writeText(OUTREACH_TEMPLATES[Number(btn.dataset.tpl)].body).catch(() => undefined);
      notify("Outreach template copied!");
    });
  });
}

// --- 12. Hub Sprint Tasks, Deals & Animated KPIs ---
let tasks = loadStore("dharm_tasks", SAMPLE_TASKS);
let deals = loadStore("dharm_deals", SAMPLE_DEALS);
const TASK_ORDER = ["TODO", "IN PROGRESS", "DONE"];
const DEAL_ORDER = ["LEAD", "PROPOSAL", "NEGOTIATION", "WON"];

function updateKpis() {
  const totalInr = deals.reduce((acc, d) => acc + Number(d.amountInr || 0), 0);
  const openTasks = tasks.filter((t) => t.status !== "DONE").length;
  if ($("#kpi-pipeline")) $("#kpi-pipeline").textContent = `₹${totalInr.toLocaleString("en-IN")}`;
  if ($("#kpi-tasks")) $("#kpi-tasks").textContent = String(openTasks);
}
function renderTasks() {
  updateKpis();
  if (!$("#tasks-list")) return;
  $("#tasks-list").innerHTML = tasks.map((t) => `
    <div class="task-row" data-task-id="${esc(t.id)}">
      <div><strong>${esc(t.title)}</strong><div class="post-handle">${esc(t.id)} · ${esc(t.tag)}</div></div>
      <span class="chip-brand ${t.status === "DONE" ? "green" : t.status === "IN PROGRESS" ? "amber" : ""}">${esc(t.status)}</span>
    </div>
  `).join("");
  document.querySelectorAll("[data-task-id]").forEach((row) => {
    row.addEventListener("click", () => {
      const t = tasks.find((x) => x.id === row.dataset.taskId);
      if (!t) return;
      t.status = TASK_ORDER[(TASK_ORDER.indexOf(t.status) + 1) % TASK_ORDER.length];
      localStorage.setItem("dharm_tasks", JSON.stringify(tasks));
      renderTasks();
      if (t.status === "DONE") triggerPartyBurst();
    });
  });
}
function renderDeals() {
  updateKpis();
  if (!$("#deals-list")) return;
  $("#deals-list").innerHTML = deals.map((d) => `
    <div class="deal-row" data-deal-id="${esc(d.id)}">
      <div><strong>${esc(d.title)}</strong><div class="post-handle">${esc(d.client)} · ₹${Number(d.amountInr || 0).toLocaleString("en-IN")}</div></div>
      <span class="chip-brand ${d.stage === "WON" ? "green" : "blue"}">${esc(d.stage)}</span>
    </div>
  `).join("");
  document.querySelectorAll("[data-deal-id]").forEach((row) => {
    row.addEventListener("click", () => {
      const d = deals.find((x) => x.id === row.dataset.dealId);
      if (!d) return;
      d.stage = DEAL_ORDER[(DEAL_ORDER.indexOf(d.stage) + 1) % DEAL_ORDER.length];
      localStorage.setItem("dharm_deals", JSON.stringify(deals));
      renderDeals();
      if (d.stage === "WON") triggerPartyBurst();
    });
  });
}
renderTasks();
renderDeals();
$("#task-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  tasks.unshift({ id: "T-" + Math.floor(200 + Math.random() * 799), title: $("#task-title-in").value.trim(), tag: "OPS", status: "TODO" });
  localStorage.setItem("dharm_tasks", JSON.stringify(tasks));
  e.target.reset(); renderTasks(); notify("Task added!");
});
$("#deal-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  deals.unshift({ id: "D-" + Math.floor(300 + Math.random() * 699), client: "New Client", title: $("#deal-title-in").value.trim(), amountInr: Number($("#deal-amt-in").value || 0), stage: "LEAD" });
  localStorage.setItem("dharm_deals", JSON.stringify(deals));
  e.target.reset(); renderDeals(); notify("Deal added!");
});

// --- 13. Salted SHA-256 App Lock PIN, Brute-Force Lockout & 2-Step Verification ---
function safeCompare(a, b) {
  const s1 = String(a || "");
  const s2 = String(b || "");
  if (s1.length !== s2.length) return false;
  let diff = 0;
  for (let i = 0; i < s1.length; i++) diff |= s1.charCodeAt(i) ^ s2.charCodeAt(i);
  return diff === 0;
}
function randomHex(bytes = 12) {
  const arr = new Uint8Array(bytes);
  crypto.getRandomValues(arr);
  return [...arr].map((b) => b.toString(16).padStart(2, "0")).join("");
}
async function sha256Hex(str) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}
async function hashPin(pin) {
  const salt = randomHex(12);
  const digest = await sha256Hex(`${salt}:dharm:${pin}`);
  return `sha256$${salt}$${digest}`;
}
async function verifyPinSecret(raw, stored) {
  if (!stored || !raw) return false;
  if (stored.startsWith("sha256$")) {
    const parts = stored.split("$");
    if (parts.length !== 3) return false;
    const digest = await sha256Hex(`${parts[1]}:dharm:${raw}`);
    return safeCompare(digest, parts[2]);
  }
  const legacyDigest = await sha256Hex(`dharm:${raw}`);
  return safeCompare(legacyDigest, stored);
}
window.__dharmVerifyAppPin = async (raw) => {
  const stored = localStorage.getItem("dharm_pin_hash");
  if (!stored) return true;
  return await verifyPinSecret(raw, stored);
};

const SEC_KEY = "dharm_security_settings";
const DEFAULT_SEC = {
  twoStepEnabled: false,
  twoStepPinHash: "",
  twoStepEmail: "",
  autoLockSec: 300,
  defaultDisappear: "Off",
  securityNotifications: true,
  silenceUnknownCallers: false,
  protectCallIp: true,
  disableLinkPreviews: false,
  linkSafetyShield: true,
  lastSeen: "contacts",
  profilePhoto: "contacts",
  about: "contacts",
  status: "contacts",
  groups: "contacts",
  failedAttempts: 0,
  lockoutUntil: 0,
};
let secState = { ...DEFAULT_SEC, ...loadStore(SEC_KEY, {}) };
function saveSecState() {
  localStorage.setItem(SEC_KEY, JSON.stringify(secState));
  window.__dharmSecurity = secState;
  renderSecurityCenter();
}
window.__dharmSecurity = secState;

const SESS_KEY = "dharm_linked_sessions";
const DEFAULT_SESSIONS = [
  { id: "dev_this", name: "This Browser Session", detail: (navigator.platform || "Web") + " • Active now", current: true },
  { id: "dev_android", name: "Sangam Android App", detail: "Companion mobile • Verified E2E", current: false },
];
let linkedSessions = loadStore(SESS_KEY, DEFAULT_SESSIONS);
function saveSessions() {
  localStorage.setItem(SESS_KEY, JSON.stringify(linkedSessions));
  renderSessionsList();
}
function renderSessionsList() {
  const box = $("#sec-sessions-list");
  if (!box) return;
  box.innerHTML = linkedSessions.map((s) => `
    <div class="session-row">
      <div>
        <strong>${s.current ? "💻 " : "📱 "}${s.name.replace(/</g, "&lt;")}</strong>
        <div class="post-handle">${s.detail.replace(/</g, "&lt;")}</div>
      </div>
      ${s.current ? `<span class="chip-brand green">Current</span>` : `<button type="button" class="ghost-btn sm" data-revoke-session="${s.id.replace(/"/g, "")}">Log Out</button>`}
    </div>
  `).join("") || `<div class="post-handle">Only this device is signed in.</div>`;
  box.querySelectorAll("[data-revoke-session]").forEach((btn) => {
    btn.addEventListener("click", () => {
      linkedSessions = linkedSessions.filter((x) => x.id !== btn.dataset.revokeSession || x.current);
      saveSessions();
      notify("Device session revoked!");
    });
  });
}
$("#sec-logout-others-btn")?.addEventListener("click", () => {
  linkedSessions = linkedSessions.filter((x) => x.current);
  saveSessions();
  notify("Logged out all other linked devices");
});

function computeProtectionScore() {
  let score = 20;
  if (localStorage.getItem("dharm_pin_hash")) score += 20;
  if (secState.twoStepEnabled && secState.twoStepPinHash) score += 20;
  if (secState.securityNotifications) score += 10;
  if (secState.protectCallIp) score += 10;
  if (secState.linkSafetyShield) score += 10;
  if (secState.silenceUnknownCallers || secState.disableLinkPreviews) score += 10;
  return Math.min(100, score);
}
function renderSecurityCenter() {
  const score = computeProtectionScore();
  const tier = score >= 85 ? "Fortress" : score >= 60 ? "Strong" : "Standard";
  if ($("#sec-score-badge")) $("#sec-score-badge").textContent = `Protection: ${score}%`;
  if ($("#sec-score-label")) $("#sec-score-label").textContent = `Security Score: ${score} / 100`;
  if ($("#sec-score-tier")) $("#sec-score-tier").textContent = tier;
  if ($("#sec-score-fill")) $("#sec-score-fill").style.width = `${score}%`;

  const bindCheck = (id, val) => { const el = $(id); if (el) el.checked = Boolean(val); };
  bindCheck("#sec-2sv-toggle", secState.twoStepEnabled);
  bindCheck("#sec-notif-toggle", secState.securityNotifications);
  bindCheck("#sec-silence-toggle", secState.silenceUnknownCallers);
  bindCheck("#sec-protectip-toggle", secState.protectCallIp);
  bindCheck("#sec-nopreview-toggle", secState.disableLinkPreviews);
  bindCheck("#sec-linkshield-toggle", secState.linkSafetyShield);
  if ($("#sec-autolock")) $("#sec-autolock").value = String(secState.autoLockSec);
  if ($("#sec-disappear-default")) $("#sec-disappear-default").value = secState.defaultDisappear;
  if ($("#sec-2sv-email") && !$("#sec-2sv-email").matches(":focus")) $("#sec-2sv-email").value = secState.twoStepEmail || "";
  if ($("#priv-lastseen")) $("#priv-lastseen").value = secState.lastSeen;
  if ($("#priv-photo")) $("#priv-photo").value = secState.profilePhoto;
  if ($("#priv-about")) $("#priv-about").value = secState.about;
  if ($("#priv-status")) $("#priv-status").value = secState.status;
  if ($("#priv-groups")) $("#priv-groups").value = secState.groups;
  renderSessionsList();
}
renderSecurityCenter();

[["#sec-notif-toggle", "securityNotifications"], ["#sec-silence-toggle", "silenceUnknownCallers"], ["#sec-protectip-toggle", "protectCallIp"], ["#sec-nopreview-toggle", "disableLinkPreviews"], ["#sec-linkshield-toggle", "linkSafetyShield"]].forEach(([sel, key]) => {
  $(sel)?.addEventListener("change", (e) => {
    secState[key] = e.target.checked;
    saveSecState();
    notify("Security setting saved");
  });
});
$("#sec-autolock")?.addEventListener("change", (e) => { secState.autoLockSec = Number(e.target.value); saveSecState(); notify("Auto-lock timeout updated"); });
$("#sec-disappear-default")?.addEventListener("change", (e) => { secState.defaultDisappear = e.target.value; saveSecState(); notify(`Default timer: ${e.target.value}`); });
[["#priv-lastseen", "lastSeen"], ["#priv-photo", "profilePhoto"], ["#priv-about", "about"], ["#priv-status", "status"], ["#priv-groups", "groups"]].forEach(([sel, key]) => {
  $(sel)?.addEventListener("change", (e) => { secState[key] = e.target.value; saveSecState(); notify("Privacy audience updated"); });
});
$("#sec-2sv-toggle")?.addEventListener("change", (e) => {
  if (e.target.checked && !secState.twoStepPinHash) {
    e.target.checked = false;
    $("#sec-2sv-pin")?.focus();
    return notify("Enter and save a 6-digit 2-Step PIN first");
  }
  secState.twoStepEnabled = e.target.checked;
  saveSecState();
  notify(secState.twoStepEnabled ? "Two-Step Verification enabled" : "Two-Step Verification paused");
});
$("#sec-2sv-save-btn")?.addEventListener("click", async () => {
  const pin = ($("#sec-2sv-pin")?.value || "").trim();
  const email = ($("#sec-2sv-email")?.value || "").trim().slice(0, 120);
  if (pin && !/^\d{6}$/.test(pin)) return notify("2-Step PIN must be exactly 6 digits");
  if (!pin && !secState.twoStepPinHash) return notify("Enter a 6-digit PIN to enable Two-Step Verification");
  if (pin) secState.twoStepPinHash = await hashPin(pin);
  secState.twoStepEmail = email;
  secState.twoStepEnabled = true;
  if ($("#sec-2sv-pin")) $("#sec-2sv-pin").value = "";
  saveSecState();
  notify("Two-Step Verification saved securely!");
});

// Lockout Banner & App Lock Overlay Logic
let lockoutTimer = null;
function updateLockoutUi() {
  const rem = Math.ceil((secState.lockoutUntil - Date.now()) / 1000);
  const banner = $("#pin-lockout-banner");
  const lockedOut = rem > 0;
  if (banner) {
    banner.classList.toggle("hidden", !lockedOut);
    if (lockedOut) banner.textContent = `Too many failed attempts. Try again in ${rem}s.`;
  }
  ["#pin-unlock-btn", "#pin-step2-btn"].forEach((s) => { const b = $(s); if (b) b.disabled = lockedOut; });
  if (lockedOut) {
    clearTimeout(lockoutTimer);
    lockoutTimer = setTimeout(updateLockoutUi, 1000);
  }
}
function registerPinFailure(msg) {
  secState.failedAttempts = (secState.failedAttempts || 0) + 1;
  if (secState.failedAttempts >= 5) {
    secState.lockoutUntil = Date.now() + 30000;
    secState.failedAttempts = 0;
    notify("Locked for 30s after 5 failed attempts");
  } else {
    notify(`${msg} (${5 - secState.failedAttempts} attempts left)`);
  }
  saveSecState();
  updateLockoutUi();
}
function resetPinLockout() {
  secState.failedAttempts = 0;
  secState.lockoutUntil = 0;
  saveSecState();
  updateLockoutUi();
}
function showAppLockOverlay() {
  if (!localStorage.getItem("dharm_pin_hash")) return;
  $("#pin-step1-box")?.classList.remove("hidden");
  $("#pin-step2-box")?.classList.add("hidden");
  $("#pin-overlay")?.classList.remove("hidden");
  updateLockoutUi();
}
if (localStorage.getItem("dharm_pin_hash")) showAppLockOverlay();

// Auto-lock after configured background duration
let hiddenAtMs = 0;
document.addEventListener("visibilitychange", () => {
  if (document.hidden) {
    hiddenAtMs = Date.now();
  } else if (hiddenAtMs && localStorage.getItem("dharm_pin_hash")) {
    const awaySec = (Date.now() - hiddenAtMs) / 1000;
    hiddenAtMs = 0;
    if (awaySec >= secState.autoLockSec) {
      window.__dharmPrivateUnlocked = false;
      showAppLockOverlay();
    }
  }
});

$("#pin-unlock-btn")?.addEventListener("click", async () => {
  if (Date.now() < secState.lockoutUntil) return updateLockoutUi();
  const entered = ($("#pin-unlock-input")?.value || "").trim();
  const ok = await verifyPinSecret(entered, localStorage.getItem("dharm_pin_hash"));
  if (!ok) return registerPinFailure("Incorrect PIN");
  $("#pin-unlock-input").value = "";
  if (secState.twoStepEnabled && secState.twoStepPinHash) {
    $("#pin-step1-box")?.classList.add("hidden");
    $("#pin-step2-box")?.classList.remove("hidden");
    $("#pin-step2-input")?.focus();
    notify("Step 1 verified — enter your 6-digit 2-Step PIN");
    return;
  }
  resetPinLockout();
  $("#pin-overlay").classList.add("hidden");
  notify("Unlocked securely");
});
$("#pin-step2-btn")?.addEventListener("click", async () => {
  if (Date.now() < secState.lockoutUntil) return updateLockoutUi();
  const entered = ($("#pin-step2-input")?.value || "").trim();
  const ok = await verifyPinSecret(entered, secState.twoStepPinHash);
  if (!ok) return registerPinFailure("Incorrect 2-Step PIN");
  resetPinLockout();
  $("#pin-step2-input").value = "";
  $("#pin-overlay").classList.add("hidden");
  notify("Two-Step Verification passed!");
});
$("#pin-unlock-input")?.addEventListener("keydown", (e) => { if (e.key === "Enter") $("#pin-unlock-btn")?.click(); });
$("#pin-step2-input")?.addEventListener("keydown", (e) => { if (e.key === "Enter") $("#pin-step2-btn")?.click(); });
$("#pin-set-btn")?.addEventListener("click", async () => {
  const pin = ($("#pin-set-input").value || "").trim();
  if (!/^\d{4,6}$/.test(pin)) return notify("Enter a 4–6 digit PIN");
  localStorage.setItem("dharm_pin_hash", await hashPin(pin));
  $("#pin-set-input").value = "";
  renderSecurityCenter();
  notify("App Lock PIN enabled (salted SHA-256)");
});
$("#pin-clear-btn")?.addEventListener("click", () => {
  localStorage.removeItem("dharm_pin_hash");
  renderSecurityCenter();
  notify("App Lock PIN removed");
});

// --- 13a. Browser Permissions Center ---
const PERM_DEFS = [
  { id: "camera", label: "Camera", desc: "Photo snaps, video calls & QR preview", queryName: "camera", request: () => navigator.mediaDevices.getUserMedia({ video: true }).then((s) => s.getTracks().forEach((t) => t.stop())) },
  { id: "microphone", label: "Microphone", desc: "Voice notes & live audio calls", queryName: "microphone", request: () => navigator.mediaDevices.getUserMedia({ audio: true }).then((s) => s.getTracks().forEach((t) => t.stop())) },
  { id: "notifications", label: "Notifications", desc: "Message alerts & security code notices", customState: () => ("Notification" in window ? Notification.permission : "unsupported"), request: () => ("Notification" in window ? Notification.requestPermission() : Promise.resolve()) },
  { id: "clipboard-read", label: "Clipboard", desc: "1-tap phone number paste in Dialer", queryName: "clipboard-read", request: () => navigator.clipboard?.readText?.().catch(() => undefined) },
];
async function renderPermissionsCenter() {
  const box = $("#permissions-list");
  if (!box) return;
  const rows = await Promise.all(PERM_DEFS.map(async (p) => {
    let state = "prompt";
    if (p.customState) {
      state = p.customState();
    } else if (navigator.permissions?.query && p.queryName) {
      try {
        const res = await navigator.permissions.query({ name: p.queryName });
        state = res.state;
      } catch {
        state = "prompt";
      }
    }
    const cls = state === "granted" ? "granted" : state === "denied" ? "denied" : "prompt";
    const lbl = state === "granted" ? "Allowed" : state === "denied" ? "Blocked" : state === "unsupported" ? "N/A" : "Ask";
    return `
      <div class="perm-row">
        <div>
          <strong>${p.label}</strong>
          <div class="post-handle">${p.desc}</div>
        </div>
        <div class="row-wrap">
          <span class="perm-badge ${cls}">${lbl}</span>
          ${state === "granted" || state === "unsupported" ? "" : `<button type="button" class="primary-btn sm" data-req-perm="${p.id}">Allow</button>`}
        </div>
      </div>
    `;
  }));
  box.innerHTML = rows.join("");
  box.querySelectorAll("[data-req-perm]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const def = PERM_DEFS.find((x) => x.id === btn.dataset.reqPerm);
      if (!def) return;
      try {
        await def.request();
        notify(`${def.label} permission updated`);
      } catch {
        notify(`${def.label} permission was blocked or unavailable`);
      }
      renderPermissionsCenter();
    });
  });
}
renderPermissionsCenter();
$("#perm-refresh-btn")?.addEventListener("click", () => { renderPermissionsCenter(); notify("Permissions refreshed"); });

// --- 13b. SANGAM ADMIN CONTROL CENTER (mirrors Android StoriesAndSettings.kt) ---
const DEFAULT_ADMIN_PIN_KEY = "dharm_admin_pin_hash";
async function getAdminPinHash() {
  const existing = localStorage.getItem(DEFAULT_ADMIN_PIN_KEY);
  if (existing) return existing;
  return await sha256Hex("dharm:1234");
}
function setAdminUnlocked(unlocked) {
  $("#admin-card")?.classList.toggle("unlocked", unlocked);
  $("#admin-locked-view")?.classList.toggle("hidden", unlocked);
  $("#admin-unlocked-view")?.classList.toggle("hidden", !unlocked);
  $("#admin-lock-btn")?.classList.toggle("hidden", !unlocked);
  const st = $("#admin-status-label");
  if (st) {
    st.textContent = unlocked ? "STATUS: UNLOCKED" : "STATUS: LOCKED";
    st.classList.toggle("admin-unlocked", unlocked);
    st.classList.toggle("admin-locked", !unlocked);
  }
}
$("#admin-unlock-btn")?.addEventListener("click", async () => {
  const entered = ($("#admin-pin-input")?.value || "").trim();
  const ok = await verifyPinSecret(entered, await getAdminPinHash());
  $("#admin-pin-error")?.classList.toggle("hidden", ok);
  if (ok) {
    $("#admin-pin-input").value = "";
    setAdminUnlocked(true);
    notify("SANGAM ADMIN CONTROL CENTER unlocked");
  }
});
$("#admin-pin-input")?.addEventListener("keydown", (e) => { if (e.key === "Enter") $("#admin-unlock-btn")?.click(); });
$("#admin-lock-btn")?.addEventListener("click", () => { setAdminUnlocked(false); notify("Admin Center locked"); });
// Global Escape key handler to close any open modal cleanly
document.addEventListener("keydown", (e) => {
  if (e.key !== "Escape") return;
  ["#story-modal", "#group-modal", "#customer-modal", "#photo-lightbox-modal", "#add-person-modal", "#broadcast-modal", "#poll-modal", "#share-contact-modal", "#safety-modal", "#split-modal", "#vault-pin-modal"].forEach((sel) => $(sel)?.classList.add("hidden"));
});

// Persist Admin Audit Log & Channels
function pushAdminAudit(msg) {
  const logs = loadStore("dharm_admin_audit", []);
  logs.unshift(`[${new Date().toLocaleTimeString()}] ${msg}`);
  const trimmed = logs.slice(0, 12);
  localStorage.setItem("dharm_admin_audit", JSON.stringify(trimmed));
  if ($("#admin-audit-log")) $("#admin-audit-log").textContent = trimmed.join("\n");
}
const savedAudit = loadStore("dharm_admin_audit", []);
if (savedAudit.length && $("#admin-audit-log")) $("#admin-audit-log").textContent = savedAudit.join("\n");

let pendingChPhoto = null;
$("#admin-ch-photo-in")?.addEventListener("change", async (e) => {
  const dataUrl = await readResizedPhoto(e.target.files?.[0]);
  if (dataUrl) {
    pendingChPhoto = dataUrl;
    const prev = $("#admin-ch-photo-preview");
    if (prev) { prev.src = dataUrl; prev.classList.remove("hidden"); }
  }
});
let savedProfPhoto = loadStore("dharm_profile_photo", "");
if (savedProfPhoto && $("#prof-photo-preview")) {
  $("#prof-photo-preview").src = savedProfPhoto;
  $("#prof-photo-preview").classList.remove("hidden");
}
$("#prof-photo-in")?.addEventListener("change", async (e) => {
  const dataUrl = await readResizedPhoto(e.target.files?.[0], 320);
  if (dataUrl) {
    savedProfPhoto = dataUrl;
    localStorage.setItem("dharm_profile_photo", JSON.stringify(dataUrl));
    const prev = $("#prof-photo-preview");
    if (prev) { prev.src = dataUrl; prev.classList.remove("hidden"); }
    notify("Profile photo updated!");
  }
});
$("#admin-channel-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  const name = $("#admin-ch-name").value.trim().replace(/^#?/, "#");
  const topic = $("#admin-ch-topic").value.trim() || "Tech & Operations";
  channels.unshift({ id: "ch_" + Date.now(), name, handle: "ADMIN · Channel", desc: topic, photo: pendingChPhoto || "" });
  pendingChPhoto = null;
  $("#admin-ch-photo-preview")?.classList.add("hidden");
  localStorage.setItem("dharm_channels", JSON.stringify(channels));
  renderChannels();
  pushAdminAudit(`Created channel ${name} (${topic})`);
  e.target.reset();
  notify(`Channel ${name} created & saved!`);
});
$("#admin-member-form")?.addEventListener("submit", (e) => {
  e.preventDefault();
  const name = $("#admin-mem-name").value.trim();
  const role = $("#admin-mem-role").value;
  customers.unshift({ id: "mem_" + Date.now(), name, city: role, phone: "+91 98000 00000", handle: "@" + name.toLowerCase().replace(/[^a-z0-9]/g, ""), channel: "CL", stage: "Team", valueInr: 0 });
  localStorage.setItem("dharm_crm", JSON.stringify(customers));
  renderCrm();
  pushAdminAudit(`Added team member ${name} (${role})`);
  e.target.reset();
  notify(`Added ${name} (${role})`);
});
$("#admin-newpin-form")?.addEventListener("submit", async (e) => {
  e.preventDefault();
  const pin = ($("#admin-newpin-input").value || "").trim();
  if (pin.length < 4) return notify("Admin PIN must be at least 4 characters");
  localStorage.setItem(DEFAULT_ADMIN_PIN_KEY, await hashPin(pin));
  pushAdminAudit("Updated Admin PIN");
  e.target.reset();
  notify("Admin PIN updated!");
});

// --- 14. Full JSON Backup Export / Restore ---
$("#backup-export-btn")?.addEventListener("click", () => {
  const payload = {
    app: "Sangam",
    designVersion: "2.0.0",
    exportedAt: new Date().toISOString(),
    theme: localStorage.getItem("dharm_theme") || "deep-dark",
    texture: localStorage.getItem("dharm_texture") || "fine-grain",
    language: localStorage.getItem("dharm_lang") || "en",
    indiaContacts: loadStore("dharm_in_contacts", []),
    crmCustomers: customers,
    channels,
    callLogs,
    tasks,
    deals,
    adminAudit: loadStore("dharm_admin_audit", []),
    worldProfile: loadStore("dharm_world_profile", null)
  };
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" }));
  a.download = `dharm-backup-${Date.now()}.json`;
  a.click(); notify("Full JSON backup downloaded!");
});
$("#backup-import-file")?.addEventListener("change", async (e) => {
  const file = e.target.files?.[0];
  if (!file) return;
  try {
    const data = JSON.parse(await file.text());
    if (data.theme) applyTheme(data.theme);
    if (data.texture) { document.documentElement.setAttribute("data-texture", data.texture); localStorage.setItem("dharm_texture", data.texture); if ($("#texture-select")) $("#texture-select").value = data.texture; }
    if (data.language) { applyLang(data.language); if ($("#lang-select")) $("#lang-select").value = data.language; }
    if (Array.isArray(data.indiaContacts)) { localStorage.setItem("dharm_in_contacts", JSON.stringify(data.indiaContacts)); renderIndiaContacts(); }
    if (Array.isArray(data.crmCustomers)) { customers = data.crmCustomers; localStorage.setItem("dharm_crm", JSON.stringify(customers)); renderCrm(); }
    if (Array.isArray(data.channels)) { channels = data.channels; localStorage.setItem("dharm_channels", JSON.stringify(channels)); renderChannels(); }
    if (Array.isArray(data.callLogs)) { callLogs = data.callLogs; localStorage.setItem("dharm_call_logs", JSON.stringify(callLogs)); renderCalls(); }
    if (Array.isArray(data.tasks)) { tasks = data.tasks; localStorage.setItem("dharm_tasks", JSON.stringify(tasks)); renderTasks(); }
    if (Array.isArray(data.deals)) { deals = data.deals; localStorage.setItem("dharm_deals", JSON.stringify(deals)); renderDeals(); }
    if (Array.isArray(data.adminAudit)) { localStorage.setItem("dharm_admin_audit", JSON.stringify(data.adminAudit)); if ($("#admin-audit-log")) $("#admin-audit-log").textContent = data.adminAudit.join("\n"); }
    if (data.worldProfile && typeof data.worldProfile === "object") { localStorage.setItem("dharm_world_profile", JSON.stringify(data.worldProfile)); }
    notify("Backup restored!");
  } catch {
    notify("Invalid JSON backup file");
  }
});

// Live sync listener for Universal World Hub actions (adds tasks, deals & area rooms instantly)
window.addEventListener("dharm:data-sync", () => {
  tasks = loadStore("dharm_tasks", SAMPLE_TASKS);
  deals = loadStore("dharm_deals", SAMPLE_DEALS);
  channels = loadStore("dharm_channels", []);
  renderTasks();
  renderDeals();
  if (typeof renderChannels === "function") renderChannels();
});
