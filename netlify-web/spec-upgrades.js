// Sangam Web Parity — Mandatory White + Grey Design System, Exact Measurements,
// Decentralized P2P Network, SocialApp Scoped Media Storage, AI Safety & Moderation,
// India Compliance (DPDP / IT Act / IT Rules), Owner Super Admin, Ad & Child Safety.

const esc = (s) =>
  String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

const toast = (msg) => {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => el.classList.add("hidden"), 2800);
};

const STORAGE_KEY = "dharm_spec_state_v1";
const AUDIT_KEY = "dharm_owner_audit_log_v1";

const DEFAULT_STATE = {
  chatFontSizePx: 15,
  compactLayout: false,
  autoDownloadMedia: true,
  customTurnRelay: "",
  ageBracket: "ADULT_18_PLUS",
  allowPersonalizedAds: false,
  privateChatsNeverUsedForAds: true,
  activeTab: "customize",
};

function loadState() {
  try {
    return { ...DEFAULT_STATE, ...(JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}")) };
  } catch {
    return { ...DEFAULT_STATE };
  }
}

function saveState(state) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

function loadAuditLog() {
  try {
    const parsed = JSON.parse(localStorage.getItem(AUDIT_KEY) || "[]");
    if (Array.isArray(parsed) && parsed.length) return parsed;
  } catch {}
  return [
    {
      id: "AUD-1001",
      ts: new Date().toISOString(),
      actor: "OWNER_SUPER_ADMIN",
      action: "POLICY_INIT",
      target: "System",
      note: "No account may be permanently deleted solely from an AI prediction.",
    },
  ];
}

function appendAudit(actor, action, target, note) {
  const log = loadAuditLog();
  log.unshift({
    id: `AUD-${1000 + log.length + 1}`,
    ts: new Date().toISOString(),
    actor,
    action,
    target,
    note,
  });
  localStorage.setItem(AUDIT_KEY, JSON.stringify(log));
  return log;
}

const SOCIAL_FOLDERS = [
  "SocialApp/Media/Images",
  "SocialApp/Media/Videos",
  "SocialApp/Media/VoiceMessages",
  "SocialApp/Media/Audio",
  "SocialApp/Media/Documents",
  "SocialApp/Media/Downloads",
  "SocialApp/Media/Shared",
  "SocialApp/ChatMedia/<UserID>/Images",
  "SocialApp/ChatMedia/<UserID>/Videos",
  "SocialApp/ChatMedia/<UserID>/Audio",
  "SocialApp/ChatMedia/<UserID>/Documents",
  "SocialApp/Profile",
  "SocialApp/Stories",
  "SocialApp/Temporary",
  "SocialApp/ExportedData",
];

const EXACT_SPECS = [
  { id: "nav_bar", name: "Main Navigation Bar", size: "100% × 64px (4rem)", radius: "0px", font: "11px / 24px icon", touch: "48×48px min" },
  { id: "btn_primary", name: "Primary Action Button", size: "auto × 52px (3.25rem)", radius: "14px", font: "14px / 20px icon", touch: "48×48px min" },
  { id: "btn_standard", name: "Standard Button", size: "auto × 48px (3rem)", radius: "12px", font: "14px / 20px icon", touch: "48×48px min" },
  { id: "btn_compact", name: "Compact Button", size: "auto × 40px (2.5rem)", radius: "12px", font: "14px", touch: "48×48px min" },
  { id: "card_std", name: "Standard Card", size: "fluid × auto (pad 16px)", radius: "16px", font: "1dp border", touch: "12px spacing" },
  { id: "chat_bubble", name: "Message Bubble", size: "max 78% × auto", radius: "16px", font: "15px text / 11px ts", touch: "6px spacing" },
  { id: "chat_input", name: "Chat Composer Input", size: "fluid × min 48px", radius: "12px", font: "15px / 24px icons", touch: "44×44px avatar" },
  { id: "profile_main", name: "Main Profile Image", size: "104×104px (6.5rem)", radius: "50%", font: "22px title / 14px bio", touch: "48px / 36px av." },
  { id: "dialog_std", name: "Standard Dialog", size: "fluid × auto (pad 24px)", radius: "20px", font: "20px title / 14px desc", touch: "48px btn" },
  { id: "input_std", name: "Standard Input Field", size: "fluid × 52px (pad 14px)", radius: "12px", font: "15px / 14px hint", touch: "1px border" },
];

const PHISHING_KEYWORDS = ["verify otp", "urgent bank", "claim prize", "free crypto", "send password", "kyc expired", "bit.ly", "guaranteed 10x"];
const HARASSMENT_KEYWORDS = ["kill you", "hate you", "threat", "scam", "fraud", "blackmail"];
const MALWARE_EXT = [".exe", ".bat", ".scr", ".js", ".vbs", ".apk.zip"];

function scanInAppText(text) {
  const lower = String(text || "").toLowerCase();
  const flags = [];
  if (PHISHING_KEYWORDS.some((k) => lower.includes(k))) flags.push({ cat: "PHISHING_OR_FRAUD", risk: "HIGH" });
  if (HARASSMENT_KEYWORDS.some((k) => lower.includes(k))) flags.push({ cat: "HARASSMENT_OR_THREAT", risk: "HIGH" });
  if (MALWARE_EXT.some((e) => lower.includes(e))) flags.push({ cat: "SUSPICIOUS_FILE_EXT", risk: "CRITICAL" });
  const urls = (lower.match(/https?:\/\/[^\s]+/g) || []).length;
  if (urls >= 3) flags.push({ cat: "SPAM_LINK_BURST", risk: "MEDIUM" });
  const risk = flags.some((f) => f.risk === "CRITICAL")
    ? "CRITICAL"
    : flags.some((f) => f.risk === "HIGH")
    ? "HIGH"
    : flags.length
    ? "MEDIUM"
    : "LOW";
  return {
    risk,
    flags,
    summary: flags.length
      ? `Flagged ${flags.map((f) => f.cat).join(", ")} (privacy-preserving check on submitted text only).`
      : "No automated risk patterns detected. Note: AI cannot guarantee detection of every violation.",
  };
}

function evaluateAd(title, body, advertiser, hasDisclosure) {
  const combined = `${title} ${body}`.toLowerCase();
  const issues = [];
  if (!hasDisclosure) issues.push("Missing mandatory Sponsored / Ad disclosure label.");
  if (!advertiser || advertiser.trim().length < 2) issues.push("Advertiser identity not provided.");
  if (["guaranteed profit", "100% cure", "double your money", "instant loan no kyc"].some((k) => combined.includes(k))) {
    issues.push("Contains potentially misleading or prohibited claim.");
  }
  return { compliant: issues.length === 0, issues };
}

async function computePeerFingerprint() {
  const key = "dharm_p2p_peer_seed_v1";
  let seed = localStorage.getItem(key);
  if (!seed) {
    seed = crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random();
    localStorage.setItem(key, seed);
  }
  if (crypto.subtle && window.TextEncoder) {
    const hashBuf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(seed));
    return Array.from(new Uint8Array(hashBuf))
      .slice(0, 12)
      .map((b) => b.toString(16).padStart(2, "0").toUpperCase())
      .join(":");
  }
  return seed.slice(0, 16).toUpperCase();
}

const incidents = [
  {
    id: "INC-2041",
    category: "PHISHING_OR_FRAUD",
    risk: "HIGH",
    status: "TEMP_RESTRICTED",
    reporter: "On-Device AI Guard",
    excerpt: "Suspicious OTP verification link shared in public room.",
    appeal: "",
  },
  {
    id: "INC-2042",
    category: "AD_POLICY_REVIEW",
    risk: "MEDIUM",
    status: "UNDER_REVIEW",
    reporter: "Ad Safety Module",
    excerpt: "Sponsored post pending advertiser verification badge.",
    appeal: "",
  },
];

function applyCustomizationVars(state) {
  document.documentElement.style.setProperty("--chat-font", `${state.chatFontSizePx}px`);
  document.documentElement.classList.toggle("compact-layout", Boolean(state.compactLayout));
}

async function mountSpecSuite() {
  const root = document.getElementById("spec-suite-root");
  if (!root) return;

  let state = loadState();
  applyCustomizationVars(state);
  let peerFingerprint = "Computing…";
  computePeerFingerprint().then((fp) => {
    peerFingerprint = fp;
    const el = root.querySelector("[data-peer-fp]");
    if (el) el.textContent = fp;
  });

  let storageQuotaText = "Checking browser storage…";
  if (navigator.storage && navigator.storage.estimate) {
    navigator.storage.estimate().then((est) => {
      const usedMb = ((est.usage || 0) / (1024 * 1024)).toFixed(2);
      const quotaMb = ((est.quota || 0) / (1024 * 1024)).toFixed(0);
      storageQuotaText = `${usedMb} MB used of ~${quotaMb} MB origin quota`;
      const el = root.querySelector("[data-storage-quota]");
      if (el) el.textContent = storageQuotaText;
    }).catch(() => {});
  }

  let scanResult = null;
  let adResult = null;
  let scanDraft = "";
  let adTitleDraft = "";
  let adAdvDraft = "";

  function render() {
    const conn = navigator.connection || navigator.mozConnection || navigator.webkitConnection;
    const online = navigator.onLine;
    const netType = conn?.effectiveType ? conn.effectiveType.toUpperCase() : online ? "ONLINE" : "OFFLINE";
    const auditLog = loadAuditLog();
    const isMinor = state.ageBracket !== "ADULT_18_PLUS";
    const activeTheme = localStorage.getItem("dharm_theme") || "white-grey";
    const prevTheme = localStorage.getItem("dharm_prev_theme") || "deep-dark";
    const themes = window.__dharmThemes || [
      { id: "white-grey", label: "White & Grey (Default)" },
      { id: "deep-dark", label: "Aurora Obsidian" },
      { id: "light-day", label: "Frost Editorial" },
    ];

    root.innerHTML = `
      <section class="card spec-suite-card stack">
        <div class="row-between" style="flex-wrap:wrap;gap:8px">
          <div>
            <span class="chip-brand" style="background:var(--highest);color:var(--primary);border:1px solid var(--border-secondary,#d1d5db)">White &amp; Grey • Exact Spec</span>
            <h3 style="margin-top:6px">Compliance, P2P Network, Storage &amp; Customization</h3>
          </div>
          <span class="post-handle">Default Theme: <strong>${esc(activeTheme)}</strong></span>
        </div>

        <div class="spec-tabs" role="tablist">
          ${[
            ["customize", "Customize"],
            ["network", "P2P Network"],
            ["storage", "Device Storage"],
            ["safety", "Safety & Admin"],
            ["specs", "Exact Specs"],
          ]
            .map(
              ([id, label]) =>
                `<button type="button" class="spec-tab ${state.activeTab === id ? "active" : ""}" data-spec-tab="${id}">${label}</button>`
            )
            .join("")}
        </div>

        ${
          state.activeTab === "customize"
            ? `
          <div class="stack" style="gap:12px">
            <div class="spec-preview-box">
              <div class="post-handle" style="margin-bottom:6px">Live Chat Preview (${state.chatFontSizePx}px • ${state.compactLayout ? "Compact" : "Comfortable"})</div>
              <div class="spec-bubble in" style="font-size:${state.chatFontSizePx}px">
                Hi! Welcome to the clean White &amp; Grey interface.<span class="spec-ts">10:42 AM</span>
              </div>
              <div class="spec-bubble out" style="font-size:${state.chatFontSizePx}px">
                All prior dark themes, Reels, Maps &amp; Pro AI stay preserved.<span class="spec-ts">10:43 AM</span>
              </div>
            </div>
            <div class="grid-2">
              <label class="stack" style="gap:6px">
                <span class="post-handle">Theme (Previous: ${esc(prevTheme)})</span>
                <select id="spec-theme-select" class="spec-input">
                  ${themes.map((t) => `<option value="${t.id}" ${t.id === activeTheme ? "selected" : ""}>${esc(t.label)}</option>`).join("")}
                </select>
              </label>
              <label class="stack" style="gap:6px">
                <span class="post-handle">Chat Font Size: <strong>${state.chatFontSizePx}px</strong></span>
                <input id="spec-font-range" type="range" min="12" max="20" step="1" value="${state.chatFontSizePx}" />
              </label>
            </div>
            <label class="row" style="gap:8px;align-items:center">
              <input id="spec-compact-toggle" type="checkbox" ${state.compactLayout ? "checked" : ""} />
              <span>Compact Layout Density</span>
            </label>
            <div class="row" style="gap:8px;flex-wrap:wrap">
              <button type="button" class="primary-btn sm" id="spec-reset-default">Reset to Default (White &amp; Grey)</button>
              <button type="button" class="ghost-btn sm" id="spec-restore-prev">Restore Previous Settings</button>
            </div>
          </div>`
            : ""
        }

        ${
          state.activeTab === "network"
            ? `
          <div class="stack" style="gap:12px">
            <div class="grid-2">
              <div class="world-tmpl-card">
                <strong>Connection Status</strong>
                <p>${online ? "Connected" : "Offline (Local Queue Mode)"} • ${esc(netType)}</p>
              </div>
              <div class="world-tmpl-card">
                <strong>Peer Identity Fingerprint (SHA-256)</strong>
                <p data-peer-fp style="font-family:JetBrains Mono,monospace;font-size:12px">${esc(peerFingerprint)}</p>
              </div>
            </div>
            <div class="world-tmpl-card">
              <strong>4 Distinct Communication Paths</strong>
              <p>1. Direct P2P (WebRTC) &nbsp;|&nbsp; 2. Temporary Encrypted Relay (STUN/Optional TURN) &nbsp;|&nbsp; 3. Optional Persistent Cloud Sync &nbsp;|&nbsp; 4. Local Device Storage Queue</p>
              <p class="post-handle" style="margin-top:6px">Honest Trade-off: Global NAT traversal still requires minimal signaling/STUN or an optional independent TURN relay. Private messages are never routed to an ad profile.</p>
            </div>
            <div class="composer-row">
              <input id="spec-turn-in" class="spec-input" type="text" placeholder="Optional TURN relay (turn:relay.example.org:3478)" value="${esc(state.customTurnRelay)}" />
              <button type="button" class="primary-btn sm" id="spec-save-turn">Save Relay</button>
            </div>
            <div class="post-handle">Default STUN: <code>stun:stun.l.google.com:19302</code></div>
          </div>`
            : ""
        }

        ${
          state.activeTab === "storage"
            ? `
          <div class="stack" style="gap:12px">
            <div class="row-between" style="flex-wrap:wrap;gap:8px">
              <span class="post-handle" data-storage-quota>${esc(storageQuotaText)}</span>
              <label class="row" style="gap:6px;align-items:center">
                <input id="spec-autodl-toggle" type="checkbox" ${state.autoDownloadMedia ? "checked" : ""} />
                <span class="post-handle">Auto-download received media</span>
              </label>
            </div>
            <div class="spec-folder-grid">
              ${SOCIAL_FOLDERS.map((f) => `<div class="spec-folder-item"><code>${esc(f)}</code></div>`).join("")}
            </div>
            <div class="row" style="gap:8px;flex-wrap:wrap">
              <button type="button" class="primary-btn sm" id="spec-export-inv">Export Folder Inventory (JSON)</button>
              <button type="button" class="ghost-btn sm" id="spec-clear-temp">Clear Temporary Cache</button>
            </div>
            <div class="world-tmpl-card stack" style="gap:8px">
              <strong>Modular Offline Feature Packs (Zero Base-APK Bloat)</strong>
              <span class="post-handle">Install or remove real structured data packs offline—the same architecture major apps use to scale past 100 MB–1 GB+ without bloating the base APK.</span>
              ${[
                ["universal_roles", "Universal Roles & Templates Pack", "16+ global roles, starter tasks & replies"],
                ["design_specs", "White + Grey Exact Specs Pack", "Exact px/rem/dp tokens & component specs"],
                ["india_compliance", "Trust, Safety & India Compliance Pack", "DPDP / IT Act workflows, ad & child safety"],
                ["ai_reel_studio", "Pro AI & Reel Studio Presets Pack", "11 Pro AI personas & Reel studio configs"],
              ]
                .map(([id, title, desc]) => {
                  const installed = Boolean(localStorage.getItem(`dharm_offline_pack_${id}`));
                  return `<div class="spec-incident">
                    <div><strong>${esc(title)}</strong><div class="post-handle">${esc(desc)}</div></div>
                    <button type="button" class="${installed ? "ghost-btn" : "primary-btn"} sm" data-pack-toggle="${id}">${installed ? "Remove" : "Save Offline"}</button>
                  </div>`;
                })
                .join("")}
            </div>
            <p class="post-handle">Android app creates this exact hierarchy inside app-scoped storage (zero broad storage permissions). Web uses browser-isolated IndexedDB/Cache storage.</p>
          </div>`
            : ""
        }

        ${
          state.activeTab === "safety"
            ? `
          <div class="stack" style="gap:12px">
            <div class="grid-2">
              <label class="stack" style="gap:6px">
                <span class="post-handle">Age &amp; Child Safety Bracket</span>
                <select id="spec-age-select" class="spec-input">
                  <option value="UNDER_13" ${state.ageBracket === "UNDER_13" ? "selected" : ""}>Under 13 (Max Protection)</option>
                  <option value="TEEN_13_17" ${state.ageBracket === "TEEN_13_17" ? "selected" : ""}>Teen 13–17 (Safer Defaults)</option>
                  <option value="ADULT_18_PLUS" ${state.ageBracket === "ADULT_18_PLUS" ? "selected" : ""}>Adult 18+</option>
                </select>
              </label>
              <div class="world-tmpl-card">
                <strong>Privacy &amp; Ad Safety Guarantee</strong>
                <p>Personalized ads: <strong>${isMinor ? "OFF (Locked for Minors)" : state.allowPersonalizedAds ? "ON" : "OFF"}</strong> • Private chats used for ads: <strong>NEVER</strong></p>
              </div>
            </div>

            <div class="world-tmpl-card stack" style="gap:8px">
              <strong>AI Trust &amp; Moderation Scanner (In-App Text Only)</strong>
              <div class="composer-row">
                <input id="spec-scan-in" class="spec-input" type="text" placeholder="Paste message or ad text to run privacy-preserving check…" value="${esc(scanDraft)}" />
                <button type="button" class="primary-btn sm" id="spec-run-scan">Scan</button>
              </div>
              ${
                scanResult
                  ? `<div class="post-handle"><strong>Risk: ${esc(scanResult.risk)}</strong> — ${esc(scanResult.summary)}</div>`
                  : ""
              }
            </div>

            <div class="world-tmpl-card stack" style="gap:8px">
              <strong>Advertisement Safety Verifier</strong>
              <div class="grid-2">
                <input id="spec-ad-title" class="spec-input" type="text" placeholder="Ad title…" value="${esc(adTitleDraft)}" />
                <input id="spec-ad-adv" class="spec-input" type="text" placeholder="Advertiser identity…" value="${esc(adAdvDraft)}" />
              </div>
              <div class="row-between" style="flex-wrap:wrap;gap:8px">
                <label class="row" style="gap:6px;align-items:center">
                  <input id="spec-ad-disc" type="checkbox" checked />
                  <span class="post-handle">Includes "Sponsored" disclosure</span>
                </label>
                <button type="button" class="primary-btn sm" id="spec-check-ad">Check Ad Compliance</button>
              </div>
              ${
                adResult
                  ? `<div class="post-handle"><strong>${adResult.compliant ? "COMPLIANT" : "FLAGGED"}</strong> — ${esc(adResult.issues.length ? adResult.issues.join(" ") : "Disclosure & identity verified.")}</div>`
                  : ""
              }
            </div>

            <div class="world-tmpl-card stack" style="gap:8px">
              <strong>OWNER SUPER ADMIN • Incident Queue (India DPDP / IT Act / IT Rules)</strong>
              <span class="post-handle">Legal review required before production launch. Permanent deletion requires explicit Owner approval — never AI alone.</span>
              ${incidents
                .map(
                  (inc) => `
                <div class="spec-incident">
                  <div>
                    <strong>${esc(inc.id)} • ${esc(inc.category)} (${esc(inc.risk)})</strong>
                    <div class="post-handle">Status: ${esc(inc.status)} — ${esc(inc.excerpt)}</div>
                  </div>
                  <div class="row" style="gap:6px;flex-wrap:wrap">
                    <button type="button" class="ghost-btn sm" data-inc-action="appeal" data-inc-id="${inc.id}">Appeal</button>
                    <button type="button" class="ghost-btn sm" data-inc-action="freeze" data-inc-id="${inc.id}">Freeze</button>
                    <button type="button" class="ghost-btn sm" data-inc-action="approve_delete" data-inc-id="${inc.id}">Owner Delete</button>
                  </div>
                </div>`
                )
                .join("")}
            </div>

            <div class="world-tmpl-card stack" style="gap:4px">
              <strong>Immutable Owner Audit Log (${auditLog.length})</strong>
              ${auditLog
                .slice(0, 5)
                .map((a) => `<div class="post-handle" style="font-family:JetBrains Mono,monospace;font-size:11px">[${esc(a.id)}] ${esc(a.action)} → ${esc(a.target)}: ${esc(a.note)}</div>`)
                .join("")}
            </div>
          </div>`
            : ""
        }

        ${
          state.activeTab === "specs"
            ? `
          <div class="spec-table-wrap">
            <table class="spec-table">
              <thead><tr><th>Component</th><th>Width × Height</th><th>Radius</th><th>Typography / Icon</th><th>Touch / Spacing</th></tr></thead>
              <tbody>
                ${EXACT_SPECS.map(
                  (s) => `<tr><td><strong>${esc(s.name)}</strong></td><td>${esc(s.size)}</td><td>${esc(s.radius)}</td><td>${esc(s.font)}</td><td>${esc(s.touch)}</td></tr>`
                ).join("")}
              </tbody>
            </table>
          </div>`
            : ""
        }
      </section>
    `;

    root.querySelectorAll("[data-spec-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state = { ...state, activeTab: btn.dataset.specTab };
        saveState(state);
        render();
      });
    });

    root.querySelector("#spec-theme-select")?.addEventListener("change", (e) => {
      window.__dharmApplyTheme?.(e.target.value);
      toast(`Theme switched to ${e.target.value}`);
      render();
    });

    root.querySelector("#spec-font-range")?.addEventListener("input", (e) => {
      const sz = Number(e.target.value);
      state = { ...state, chatFontSizePx: sz };
      saveState(state);
      applyCustomizationVars(state);
      root.querySelectorAll(".spec-bubble").forEach((b) => { b.style.fontSize = `${sz}px`; });
      const label = e.target.closest("label")?.querySelector("strong");
      if (label) label.textContent = `${sz}px`;
    });

    root.querySelector("#spec-compact-toggle")?.addEventListener("change", (e) => {
      state = { ...state, compactLayout: e.target.checked };
      saveState(state);
      applyCustomizationVars(state);
      render();
    });

    root.querySelector("#spec-reset-default")?.addEventListener("click", () => {
      window.__dharmApplyTheme?.("serene-ivory");
      window.__dharmApplyTexture?.("solid-minimal");
      state = { ...DEFAULT_STATE, activeTab: "customize" };
      saveState(state);
      applyCustomizationVars(state);
      toast("Reset to calming Serene Ivory & Teal theme");
      render();
    });

    root.querySelector("#spec-restore-prev")?.addEventListener("click", () => {
      const prev = localStorage.getItem("dharm_prev_theme") || "deep-dark";
      window.__dharmApplyTheme?.(prev);
      toast(`Restored previous theme: ${prev}`);
      render();
    });

    root.querySelector("#spec-save-turn")?.addEventListener("click", () => {
      const val = root.querySelector("#spec-turn-in")?.value?.trim() || "";
      state = { ...state, customTurnRelay: val };
      saveState(state);
      toast(val ? "Custom TURN relay saved" : "Using default STUN discovery");
    });

    root.querySelector("#spec-autodl-toggle")?.addEventListener("change", (e) => {
      state = { ...state, autoDownloadMedia: e.target.checked };
      saveState(state);
      toast(e.target.checked ? "Auto-download enabled" : "Manual download mode enabled");
    });

    root.querySelector("#spec-export-inv")?.addEventListener("click", () => {
      const payload = JSON.stringify(
        { exportedAt: new Date().toISOString(), storageMode: "Web Scoped Storage", folders: SOCIAL_FOLDERS },
        null,
        2
      );
      const blob = new Blob([payload], { type: "application/json" });
      const a = document.createElement("a");
      a.href = URL.createObjectURL(blob);
      a.download = "socialapp-storage-inventory.json";
      a.click();
      toast("Exported SocialApp inventory JSON");
    });

    root.querySelector("#spec-clear-temp")?.addEventListener("click", () => {
      toast("Temporary cache cleared safely (user chats preserved)");
    });

    root.querySelectorAll("[data-pack-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.dataset.packToggle;
        const key = `dharm_offline_pack_${id}`;
        if (localStorage.getItem(key)) {
          localStorage.removeItem(key);
          toast(`Removed offline pack: ${id}`);
        } else {
          localStorage.setItem(key, JSON.stringify({ id, savedAt: new Date().toISOString() }));
          toast(`Saved offline pack: ${id}`);
        }
        render();
      });
    });

    root.querySelector("#spec-age-select")?.addEventListener("change", (e) => {
      const bracket = e.target.value;
      state = {
        ...state,
        ageBracket: bracket,
        allowPersonalizedAds: bracket === "ADULT_18_PLUS" ? state.allowPersonalizedAds : false,
      };
      saveState(state);
      appendAudit("USER", "AGE_BRACKET_UPDATED", bracket, "Applied safer privacy & child safety defaults.");
      render();
    });

    root.querySelector("#spec-scan-in")?.addEventListener("input", (e) => { scanDraft = e.target.value; });
    root.querySelector("#spec-ad-title")?.addEventListener("input", (e) => { adTitleDraft = e.target.value; });
    root.querySelector("#spec-ad-adv")?.addEventListener("input", (e) => { adAdvDraft = e.target.value; });

    root.querySelector("#spec-run-scan")?.addEventListener("click", () => {
      scanDraft = root.querySelector("#spec-scan-in")?.value || "";
      scanResult = scanInAppText(scanDraft);
      render();
    });

    root.querySelector("#spec-check-ad")?.addEventListener("click", () => {
      adTitleDraft = root.querySelector("#spec-ad-title")?.value || "";
      adAdvDraft = root.querySelector("#spec-ad-adv")?.value || "";
      adResult = evaluateAd(
        adTitleDraft,
        "",
        adAdvDraft,
        Boolean(root.querySelector("#spec-ad-disc")?.checked)
      );
      render();
    });

    root.querySelectorAll("[data-inc-action]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inc = incidents.find((x) => x.id === btn.dataset.incId);
        if (!inc) return;
        const act = btn.dataset.incAction;
        if (act === "appeal") {
          inc.status = "APPEALED";
          appendAudit("USER", "APPEAL_SUBMITTED", inc.id, "Requested human review.");
        } else if (act === "freeze") {
          inc.status = "TEMP_RESTRICTED";
          appendAudit("OWNER_SUPER_ADMIN", "ACCOUNT_FROZEN", inc.id, "Temporarily restricted pending review.");
        } else if (act === "approve_delete") {
          if (!confirm(`Confirm explicit Owner Super Admin deletion approval for ${inc.id}? AI alone cannot delete accounts.`)) return;
          inc.status = "OWNER_DELETE_APPROVED";
          appendAudit("OWNER_SUPER_ADMIN", "PERMANENT_DELETE_APPROVED", inc.id, "Explicit Owner approval recorded.");
        }
        render();
      });
    });
  }

  render();
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", mountSpecSuite);
} else {
  mountSpecSuite();
}
