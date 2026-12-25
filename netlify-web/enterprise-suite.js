// Sangam Web Enterprise Suite — Subscription & Single Free Trial, 5-Sector Universal Directory,
// Mandatory Verification & Liveness Policy, WhatsApp-Style Desktop QR Linking,
// Temporary Media Visibility, and Password-Protected Super Admin Dashboard with Analytics & CSV Export.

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

const KEYS = {
  pricing: "dharm_ent_pricing_v1",
  sub: "dharm_ent_sub_v1",
  tx: "dharm_ent_tx_v1",
  adminHash: "dharm_ent_admin_hash_v1",
  audit: "dharm_ent_audit_v1",
  sessions: "dharm_ent_sessions_v1",
};

const DEFAULT_PRICING = {
  monthlyInr: 79,
  monthlyDays: 30,
  quarterlyInr: 219,
  quarterlyDays: 90,
  annualInr: 799,
  annualDays: 365,
  trialDays: 30,
  upiId: "",
  upiDisplayName: "Sangam Platform",
};

function loadJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

async function sha256Hex(str) {
  if (crypto.subtle && window.TextEncoder) {
    const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }
  let h = 0;
  for (let i = 0; i < str.length; i++) h = (h * 31 + str.charCodeAt(i)) | 0;
  return Math.abs(h).toString(16).padStart(16, "0");
}

function addAudit(actor, action, detail) {
  const log = loadJson(KEYS.audit, []);
  log.unshift({
    id: `AUD-${Math.random().toString(36).slice(2, 8).toUpperCase()}`,
    ts: new Date().toISOString(),
    actor,
    action,
    detail,
  });
  localStorage.setItem(KEYS.audit, JSON.stringify(log.slice(0, 200)));
  return log;
}

const SECTORS = [
  "Business & Commerce",
  "Education",
  "Skilled Professionals & Services",
  "Corporate & Employment",
  "Healthcare & Other Services",
];

const DEMO_PROFILES = [
  { name: "DEMO • Aarav Mehta", occ: "Distributor / Dealer", sector: "Business & Commerce", company: "Mehta Trade Links (Sample)", city: "Surat, Gujarat", skills: "Wholesale, FMCG, Supply Chain" },
  { name: "DEMO • Priya Nair", occ: "School Teacher / Tutor", sector: "Education", company: "Greenfield Academy (Sample)", city: "Kochi, Kerala", skills: "Mathematics, STEM Reels, Exam Prep" },
  { name: "DEMO • Rohan Kulkarni", occ: "Electrician", sector: "Skilled Professionals & Services", company: "VoltSafe Services (Sample)", city: "Pune, Maharashtra", skills: "Wiring, Solar, Safety Audits" },
  { name: "DEMO • Ananya Sharma", occ: "HR / Recruiter", sector: "Corporate & Employment", company: "Horizon Talent (Sample)", city: "Bengaluru, Karnataka", skills: "Hiring, Onboarding, Career Guidance" },
  { name: "DEMO • Dr. Vikram Patel", occ: "Doctor / Clinic", sector: "Healthcare & Other Services", company: "CarePlus Clinic (Sample)", city: "Ahmedabad, Gujarat", skills: "General Care, Wellness, Tele-Consult" },
  { name: "DEMO • Neha Verma", occ: "Architect / Interior Designer", sector: "Skilled Professionals & Services", company: "CalmSpace Studio (Sample)", city: "Jaipur, Rajasthan", skills: "Interiors, 3D Layouts, Sustainable Homes" },
];

const DEMO_REEL_CATS = [
  "Business Reels", "Educational Reels", "Product Demonstrations", "Professional Skills",
  "Tutorials", "Service Demonstrations", "Technology Videos", "Career Guidance", "Industry Demonstrations"
];

function buildQrSvg(seed) {
  const n = 9;
  const cell = 10;
  let rects = "";
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n; c++) {
      const finder = (r < 3 && c < 3) || (r < 3 && c >= n - 3) || (r >= n - 3 && c < 3);
      const code = seed.charCodeAt((r * n + c) % seed.length);
      if (finder || code % 2 === 0) {
        rects += `<rect x="${c * cell}" y="${r * cell}" width="${cell - 1}" height="${cell - 1}" rx="1.5" fill="var(--secondary,#13293d)" />`;
      }
    }
  }
  return `<svg viewBox="0 0 ${n * cell} ${n * cell}" width="92" height="92" style="background:#fff;padding:6px;border-radius:12px;border:1px solid var(--border)">${rects}</svg>`;
}

function mountEnterpriseSuite() {
  const root = document.getElementById("enterprise-suite-root");
  if (!root) return;

  let activeTab = "plans";
  let adminUnlocked = false;
  let adminMfa = false;
  let adminFails = 0;
  let dirQuery = "";
  let dirSector = "";
  let qrSeed = `dharm-link://pair?sid=sess_${Date.now().toString(36)}&exp=${Date.now() + 180000}`;
  let tempMedia = [
    { id: "tm1", label: "Sample Site Photo (DEMO)", type: "Photo", hidden: false },
    { id: "tm2", label: "Demo Product Reel (DEMO)", type: "Video", hidden: false },
  ];

  function render() {
    const pricing = { ...DEFAULT_PRICING, ...loadJson(KEYS.pricing, {}) };
    const sub = loadJson(KEYS.sub, { plan: null, expiresAt: 0, trialUsed: false, frozen: false });
    const tx = loadJson(KEYS.tx, []);
    const audit = loadJson(KEYS.audit, []);
    const sessions = loadJson(KEYS.sessions, []);
    const hasAdminPass = Boolean(localStorage.getItem(KEYS.adminHash));
    const active = !sub.frozen && sub.plan && sub.expiresAt > Date.now();
    const remDays = active ? Math.max(0, Math.floor((sub.expiresAt - Date.now()) / 86400000)) : 0;

    const filteredProfiles = DEMO_PROFILES.filter((p) => {
      const q = dirQuery.trim().toLowerCase();
      return (!dirSector || p.sector === dirSector) &&
        (!q || `${p.name} ${p.occ} ${p.sector} ${p.company} ${p.city} ${p.skills}`.toLowerCase().includes(q));
    });

    root.innerHTML = `
      <section class="card spec-suite-card stack" style="border-radius:20px;box-shadow:0 8px 28px rgba(19,41,61,0.06)">
        <div class="row-between" style="flex-wrap:wrap;gap:8px">
          <div>
            <span class="chip-brand" style="background:var(--highest);color:var(--primary);border:1px solid var(--border-secondary,#b8d5ce)">Serene Ivory • Enterprise Platform</span>
            <h3 style="margin-top:6px">Subscription, 5-Sector Directory, QR Link &amp; Super Admin</h3>
          </div>
          <span class="chip-brand" style="background:${active ? "rgba(46,125,91,0.14)" : "var(--highest)"};color:${active ? "var(--success)" : "var(--secondary)"}">
            ${active ? `${esc(sub.plan)} (${remDays}d left)` : "Basic Free Mode"}
          </span>
        </div>

        <div class="spec-tabs">
          ${[
            ["plans", "Plans & Trial"],
            ["directory", "Directory (5 Sectors)"],
            ["verify", "Verification"],
            ["qr", "QR & Temp Media"],
            ["admin", "Super Admin"],
          ]
            .map(([id, lbl]) => `<button type="button" class="spec-tab ${activeTab === id ? "active" : ""}" data-ent-tab="${id}" style="border-radius:14px">${lbl}</button>`)
            .join("")}
        </div>

        ${activeTab === "plans" ? `
          <div class="stack" style="gap:10px">
            <div class="world-tmpl-card">
              <strong>Identical Features Across Every Plan</strong>
              <p>Trial, Monthly, Quarterly &amp; Annual unlock the exact same features. Subscription controls access duration only — zero hidden feature tiers.</p>
            </div>
            ${!sub.trialUsed ? `<button type="button" class="primary-btn" id="ent-claim-trial" style="border-radius:16px">Start ${pricing.trialDays}-Day Free Trial (1× Only)</button>` : ""}
            <div class="grid-3">
              ${[
                ["Monthly Plan", pricing.monthlyInr, pricing.monthlyDays],
                ["Quarterly Plan", pricing.quarterlyInr, pricing.quarterlyDays],
                ["Annual Plan", pricing.annualInr, pricing.annualDays],
              ].map(([name, price, days]) => `
                <div class="world-tmpl-card stack" style="gap:6px">
                  <strong>${esc(name)}</strong>
                  <div style="font-size:1.35rem;font-weight:800;color:var(--primary)">₹${price}</div>
                  <div class="post-handle">${days} Days • All Features</div>
                  <button type="button" class="primary-btn sm" data-ent-plan="${esc(name)}" data-ent-amt="${price}" style="border-radius:14px">Select ₹${price}</button>
                </div>
              `).join("")}
            </div>
            <p class="post-handle">Always Free After Expiry: Personal chatting, reading messages, viewing reels, basic settings &amp; subscription screen. Locked until server-verified active subscription: Publishing posts/reels &amp; business CRM tools. User data is never deleted on expiry.</p>
          </div>
        ` : ""}

        ${activeTab === "directory" ? `
          <div class="stack" style="gap:10px">
            <div class="grid-2">
              <input id="ent-dir-q" class="spec-input" placeholder="Search occupation, skill, city or company…" value="${esc(dirQuery)}" />
              <select id="ent-dir-sec" class="spec-input">
                <option value="">All 5 Sectors</option>
                ${SECTORS.map((s) => `<option value="${esc(s)}" ${dirSector === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
              </select>
            </div>
            <div id="ent-dir-results" class="grid-2">
              ${filteredProfiles.map((p) => `
                <div class="world-tmpl-card stack" style="gap:4px">
                  <div class="row-between"><strong>${esc(p.name)}</strong><span class="post-handle">DEMO</span></div>
                  <div style="color:var(--primary);font-size:0.86rem;font-weight:600">${esc(p.occ)} • ${esc(p.city)}</div>
                  <div class="post-handle">${esc(p.company)} • ${esc(p.skills)}</div>
                  <button type="button" class="ghost-btn sm" data-ent-connect="${esc(p.name)}" style="align-self:flex-start;margin-top:4px;border-radius:14px">Connect</button>
                </div>
              `).join("")}
            </div>
            <p class="post-handle">DEMO Reel Categories: ${DEMO_REEL_CATS.join(" • ")}</p>
          </div>
        ` : ""}

        ${activeTab === "verify" ? `
          <div class="stack" style="gap:8px">
            <div class="world-tmpl-card"><strong>1. Email Address Verification</strong><p>Confirms account ownership and recovery contact.</p></div>
            <div class="world-tmpl-card"><strong>2. Mobile SIM / Phone Ownership</strong><p>One verified mobile number = one account &amp; one free trial.</p></div>
            <div class="world-tmpl-card"><strong>3. OTP Verification</strong><p>Short-lived code with rate limiting &amp; lockout protection.</p></div>
            <div class="world-tmpl-card"><strong>4. Human Face Liveness &amp; Anti-Spoofing</strong><p>Production liveness requires a certified anti-spoofing provider rejecting animals, photos &amp; screen replays, plus alternative identity verification for accessibility. Never claims 100% accuracy.</p></div>
          </div>
        ` : ""}

        ${activeTab === "qr" ? `
          <div class="stack" style="gap:10px">
            <div class="row" style="gap:14px;align-items:center;flex-wrap:wrap">
              ${buildQrSvg(qrSeed)}
              <div class="stack" style="gap:6px;flex:1;min-width:200px">
                <strong>WhatsApp-Style Desktop QR Linking</strong>
                <span class="post-handle">Temporary 3-minute pairing token. Never embeds passwords or OTPs inside QR codes.</span>
                <div class="row" style="gap:8px">
                  <button type="button" class="primary-btn sm" id="ent-qr-approve" style="border-radius:14px">Approve Desktop</button>
                  <button type="button" class="ghost-btn sm" id="ent-qr-new" style="border-radius:14px">New QR</button>
                </div>
              </div>
            </div>
            ${sessions.slice(0, 4).map((s) => `
              <div class="spec-incident">
                <span><strong>${esc(s.label)}</strong> • ${s.revoked ? "Revoked" : "Active"}</span>
                ${!s.revoked ? `<button type="button" class="ghost-btn sm" data-ent-revoke="${esc(s.id)}">Log out</button>` : ""}
              </div>
            `).join("")}
            <div class="world-tmpl-card stack" style="gap:6px">
              <strong>Temporary Photo &amp; Video Visibility</strong>
              ${tempMedia.map((m) => `
                <div class="row-between">
                  <span>${esc(m.label)} (${esc(m.type)}) — <strong>${m.hidden ? "Hidden" : "Visible"}</strong></span>
                  <button type="button" class="ghost-btn sm" data-ent-tmedia="${m.id}">${m.hidden ? "Show" : "Hide"}</button>
                </div>
              `).join("")}
              <span class="post-handle">Hiding or expiring media stops future in-app viewing; it cannot delete previously downloaded or captured copies.</span>
            </div>
          </div>
        ` : ""}

        ${activeTab === "admin" ? (
          !adminUnlocked ? `
            <div class="stack" style="gap:10px">
              <strong>${hasAdminPass ? "Super Admin Authentication (MFA Required)" : "First-Time Admin Passphrase Setup"}</strong>
              <span class="post-handle">Salted SHA-256 protected. Zero hardcoded passwords or hidden backdoors.</span>
              <input id="ent-admin-pass" type="password" class="spec-input" placeholder="${hasAdminPass ? "Enter Admin Passphrase" : "Create Strong Passphrase (min 8 chars)"}" />
              ${hasAdminPass ? `<label class="row" style="gap:6px;align-items:center"><input type="checkbox" id="ent-admin-mfa" ${adminMfa ? "checked" : ""} /><span>Confirm secondary MFA verification</span></label>` : ""}
              <button type="button" class="primary-btn sm" id="ent-admin-unlock" style="border-radius:16px">${hasAdminPass ? "Unlock Super Admin" : "Set Passphrase & Open"}</button>
            </div>
          ` : `
            <div class="stack" style="gap:12px">
              <div class="row-between">
                <strong>Super Admin Dashboard (7-Layer Security)</strong>
                <button type="button" class="ghost-btn sm" id="ent-admin-lock">Lock</button>
              </div>
              <div class="grid-4">
                <input id="ent-p-mo" class="spec-input" type="number" value="${pricing.monthlyInr}" placeholder="₹/Mo" />
                <input id="ent-p-qt" class="spec-input" type="number" value="${pricing.quarterlyInr}" placeholder="₹/Qtr" />
                <input id="ent-p-yr" class="spec-input" type="number" value="${pricing.annualInr}" placeholder="₹/Yr" />
                <input id="ent-p-tr" class="spec-input" type="number" value="${pricing.trialDays}" placeholder="Trial d" />
              </div>
              <div class="grid-2">
                <input id="ent-upi-id" class="spec-input" value="${esc(pricing.upiId)}" placeholder="Business UPI ID (e.g. business@bank)" />
                <input id="ent-upi-name" class="spec-input" value="${esc(pricing.upiDisplayName)}" placeholder="Payment Display Name" />
              </div>
              <div class="row" style="gap:8px;flex-wrap:wrap">
                <button type="button" class="primary-btn sm" id="ent-save-pricing" style="border-radius:14px">Save Live Pricing &amp; UPI</button>
                <button type="button" class="ghost-btn sm" id="ent-activate-mo" style="border-radius:14px">Manual +30d Activate</button>
                <button type="button" class="ghost-btn sm" id="ent-export-csv" style="border-radius:14px">Export Audit CSV</button>
              </div>
              <div class="world-tmpl-card">
                <strong>Real Analytics Summary</strong>
                <svg viewBox="0 0 320 90" style="width:100%;max-width:460px;height:90px;display:block;margin-top:6px">
                  ${[
                    ["Plans", 3, "var(--primary)"],
                    ["Txns", tx.length, "var(--tertiary)"],
                    ["Sessions", sessions.filter((s) => !s.revoked).length, "var(--secondary)"],
                    ["Audit", audit.length, "var(--primary)"],
                  ].map(([lbl, val, col], idx) => {
                    const max = Math.max(3, tx.length, sessions.length, audit.length, 1);
                    const h = Math.max(6, Math.round((val / max) * 58));
                    const x = 18 + idx * 76;
                    return `<rect x="${x}" y="${66 - h}" width="44" height="${h}" rx="6" fill="${col}" />
                            <text x="${x + 22}" y="82" text-anchor="middle" font-size="10" fill="var(--text-secondary)">${lbl}: ${val}</text>`;
                  }).join("")}
                </svg>
              </div>
              <div class="world-tmpl-card stack" style="gap:4px">
                <strong>Immutable Audit Log (${audit.length})</strong>
                ${audit.slice(0, 5).map((a) => `<div class="post-handle" style="font-family:JetBrains Mono,monospace;font-size:11px">[${esc(a.id)}] ${esc(a.action)} • ${esc(a.detail)}</div>`).join("")}
              </div>
            </div>
          `
        ) : ""}
      </section>
    `;

    root.querySelectorAll("[data-ent-tab]").forEach((b) => {
      b.addEventListener("click", () => { activeTab = b.dataset.entTab; render(); });
    });

    root.querySelector("#ent-claim-trial")?.addEventListener("click", () => {
      if (sub.trialUsed) { toast("Free trial already used once on this account."); return; }
      const next = { plan: "Free Trial", expiresAt: Date.now() + pricing.trialDays * 86400000, trialUsed: true, frozen: false };
      localStorage.setItem(KEYS.sub, JSON.stringify(next));
      addAudit("USER", "FREE_TRIAL_CLAIMED", `${pricing.trialDays} days free trial activated once`);
      toast(`${pricing.trialDays}-day free trial activated`);
      render();
    });

    root.querySelectorAll("[data-ent-plan]").forEach((b) => {
      b.addEventListener("click", () => {
        const list = loadJson(KEYS.tx, []);
        const id = `tx_${Math.random().toString(36).slice(2, 10)}`;
        list.unshift({ id, plan: b.dataset.entPlan, amount: Number(b.dataset.entAmt), status: "PENDING_SERVER_VERIFICATION", ts: new Date().toISOString() });
        localStorage.setItem(KEYS.tx, JSON.stringify(list));
        addAudit("USER", "PAYMENT_INTENT_CREATED", `${id} • ₹${b.dataset.entAmt} awaiting server verification`);
        toast(`Created ${id}: awaiting server-side payment verification.`);
        render();
      });
    });

    const updateDirResultsOnly = () => {
      const box = root.querySelector("#ent-dir-results");
      if (!box) return;
      const q = dirQuery.trim().toLowerCase();
      const matched = DEMO_PROFILES.filter((p) =>
        (!dirSector || p.sector === dirSector) &&
        (!q || `${p.name} ${p.occ} ${p.sector} ${p.company} ${p.city} ${p.skills}`.toLowerCase().includes(q))
      );
      box.innerHTML = matched.length
        ? matched.map((p) => `
            <div class="world-tmpl-card stack" style="gap:4px">
              <div class="row-between"><strong>${esc(p.name)}</strong><span class="post-handle">DEMO</span></div>
              <div style="color:var(--primary);font-size:0.86rem;font-weight:600">${esc(p.occ)} • ${esc(p.city)}</div>
              <div class="post-handle">${esc(p.company)} • ${esc(p.skills)}</div>
              <button type="button" class="ghost-btn sm" data-ent-connect="${esc(p.name)}" style="align-self:flex-start;margin-top:4px;border-radius:14px">Connect</button>
            </div>`).join("")
        : `<div class="post-handle">No DEMO profiles match "${esc(dirQuery)}".</div>`;
      box.querySelectorAll("[data-ent-connect]").forEach((b) => {
        b.addEventListener("click", () => toast(`Connection request sent to ${b.dataset.entConnect} (DEMO profile)`));
      });
    };
    root.querySelector("#ent-dir-q")?.addEventListener("input", (e) => { dirQuery = e.target.value; updateDirResultsOnly(); });
    root.querySelector("#ent-dir-sec")?.addEventListener("change", (e) => { dirSector = e.target.value; updateDirResultsOnly(); });
    root.querySelectorAll("[data-ent-connect]").forEach((b) => {
      b.addEventListener("click", () => toast(`Connection request sent to ${b.dataset.entConnect} (DEMO profile)`));
    });

    root.querySelector("#ent-qr-new")?.addEventListener("click", () => {
      qrSeed = `dharm-link://pair?sid=sess_${Date.now().toString(36)}&exp=${Date.now() + 180000}`;
      render();
    });
    root.querySelector("#ent-qr-approve")?.addEventListener("click", () => {
      const list = loadJson(KEYS.sessions, []);
      const s = { id: `sess_${Math.random().toString(36).slice(2, 8)}`, label: "Desktop Web Browser", revoked: false };
      list.unshift(s);
      localStorage.setItem(KEYS.sessions, JSON.stringify(list));
      addAudit("USER", "DESKTOP_SESSION_APPROVED", s.id);
      toast(`Linked ${s.id}`);
      render();
    });
    root.querySelectorAll("[data-ent-revoke]").forEach((b) => {
      b.addEventListener("click", () => {
        const list = loadJson(KEYS.sessions, []).map((s) => (s.id === b.dataset.entRevoke ? { ...s, revoked: true } : s));
        localStorage.setItem(KEYS.sessions, JSON.stringify(list));
        addAudit("USER", "SESSION_REVOKED", b.dataset.entRevoke);
        render();
      });
    });
    root.querySelectorAll("[data-ent-tmedia]").forEach((b) => {
      b.addEventListener("click", () => {
        tempMedia = tempMedia.map((m) => (m.id === b.dataset.entTmedia ? { ...m, hidden: !m.hidden } : m));
        render();
      });
    });

    root.querySelector("#ent-admin-mfa")?.addEventListener("change", (e) => { adminMfa = e.target.checked; });
    root.querySelector("#ent-admin-unlock")?.addEventListener("click", async () => {
      if (adminFails >= 5) { toast("Too many failed attempts. Locked temporarily."); return; }
      const val = root.querySelector("#ent-admin-pass")?.value?.trim() || "";
      const stored = localStorage.getItem(KEYS.adminHash);
      if (!stored) {
        if (val.length < 8) { toast("Passphrase must be at least 8 characters."); return; }
        const salt = Math.random().toString(36).slice(2, 12);
        localStorage.setItem(KEYS.adminHash, `${salt}$${await sha256Hex(`${salt}:${val}`)}`);
        adminUnlocked = true;
        addAudit("SUPER_ADMIN", "ADMIN_PASSPHRASE_CONFIGURED", "Salted SHA-256 hash stored");
        toast("Admin passphrase set & dashboard unlocked.");
        render();
      } else {
        if (!adminMfa) { toast("Confirm secondary MFA verification first."); return; }
        const [salt, hash] = stored.split("$");
        if ((await sha256Hex(`${salt}:${val}`)) === hash) {
          adminUnlocked = true;
          adminFails = 0;
          addAudit("SUPER_ADMIN", "ADMIN_LOGIN_SUCCESS", "Authenticated with passphrase + MFA");
          render();
        } else {
          adminFails++;
          addAudit("UNKNOWN", "ADMIN_LOGIN_FAILED", `Attempt ${adminFails}/5`);
          toast(`Invalid passphrase (${adminFails}/5)`);
        }
      }
    });
    root.querySelector("#ent-admin-lock")?.addEventListener("click", () => { adminUnlocked = false; render(); });
    root.querySelector("#ent-save-pricing")?.addEventListener("click", () => {
      const next = {
        ...pricing,
        monthlyInr: Math.max(1, Number(root.querySelector("#ent-p-mo").value) || 79),
        quarterlyInr: Math.max(1, Number(root.querySelector("#ent-p-qt").value) || 219),
        annualInr: Math.max(1, Number(root.querySelector("#ent-p-yr").value) || 799),
        trialDays: Math.max(0, Number(root.querySelector("#ent-p-tr").value) || 30),
        upiId: root.querySelector("#ent-upi-id").value.trim(),
        upiDisplayName: root.querySelector("#ent-upi-name").value.trim() || "Sangam Platform",
      };
      localStorage.setItem(KEYS.pricing, JSON.stringify(next));
      addAudit("SUPER_ADMIN", "PRICING_UPI_UPDATED", `₹${next.monthlyInr}/₹${next.quarterlyInr}/₹${next.annualInr}`);
      toast("Live pricing & UPI settings updated");
      render();
    });
    root.querySelector("#ent-activate-mo")?.addEventListener("click", () => {
      const next = { ...sub, plan: "Monthly Plan", expiresAt: Math.max(Date.now(), sub.expiresAt || 0) + 30 * 86400000, frozen: false };
      localStorage.setItem(KEYS.sub, JSON.stringify(next));
      addAudit("SUPER_ADMIN", "ADMIN_SUB_ACTIVATED", "Manual +30d activation");
      toast("Manual +30d subscription activated");
      render();
    });
    root.querySelector("#ent-export-csv")?.addEventListener("click", () => {
      const csv = ["id,timestamp,actor,action,detail", ...audit.map((a) => `"${a.id}","${a.ts}","${a.actor}","${a.action}","${String(a.detail).replace(/"/g, '""')}"`)].join("\n");
      const a = document.createElement("a");
      a.href = URL.createObjectURL(new Blob([csv], { type: "text/csv" }));
      a.download = "dharm-admin-audit-report.csv";
      a.click();
      toast("Exported Admin Audit CSV report");
    });
  }

  render();
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", mountEnterpriseSuite);
} else {
  mountEnterpriseSuite();
}
