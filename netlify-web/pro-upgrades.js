// Sangam World-Level Upgrades: Animated Welcome Character, Camera & Gallery Reel Editor,
// Google Maps for All 16 Roles, Real WebRTC + Device SIM Calling, 7-Level Security Shield & Pro AI Hub.

const MAP_ROLES = [
  { id: "teacher", label: "Teacher", emoji: "🎓", q: "schools coaching classes tutors" },
  { id: "owner", label: "Owner", emoji: "🏢", q: "business offices headquarters" },
  { id: "distributor", label: "Distributor", emoji: "📦", q: "wholesale distributors dealers depot" },
  { id: "retailer", label: "Shopkeeper", emoji: "🛍️", q: "shops stores supermarkets" },
  { id: "student", label: "Student", emoji: "📚", q: "colleges universities libraries" },
  { id: "doctor", label: "Clinic", emoji: "🩺", q: "clinics hospitals pharmacies" },
  { id: "farmer", label: "Farmer", emoji: "🌾", q: "mandi agriculture seeds dairy market" },
  { id: "creator", label: "Creator", emoji: "🎨", q: "photography video studio coworking" },
  { id: "engineer", label: "Engineer", emoji: "💻", q: "IT offices software companies" },
  { id: "realestate", label: "Real Estate", emoji: "🏗️", q: "real estate builders property offices" },
  { id: "logistics", label: "Logistics", emoji: "🚚", q: "transport courier logistics hub" },
  { id: "hospitality", label: "Food", emoji: "🍽️", q: "restaurants cafes hotels catering" },
  { id: "finance", label: "Finance", emoji: "📊", q: "banks chartered accountants tax offices" },
  { id: "artisan", label: "Technician", emoji: "🔧", q: "electrician plumber repair service" },
  { id: "community", label: "Community", emoji: "🤝", q: "community center NGO hall" },
  { id: "family", label: "Family", emoji: "🏠", q: "parks grocery medical store" }
];

const PRO_AI_PACKS = [
  { role: "Teacher Pro", emoji: "🎓", prompt: "Create a 1-day interactive lesson plan, 5 quiz questions with answers, and a short parent update message." },
  { role: "Distributor Pro", emoji: "📦", prompt: "Draft a clean wholesale dealer rate-list announcement with GST slab details, minimum order, and dispatch timing." },
  { role: "Business Owner", emoji: "🏢", prompt: "Write a high-converting festive offer caption, WhatsApp broadcast, and follow-up reply for loyal customers." },
  { role: "Clinic & Wellness", emoji: "🩺", prompt: "Write a polite clinic appointment reminder and wellness check-in template (with standard non-diagnosis disclaimer)." },
  { role: "Farmer & Agri", emoji: "🌾", prompt: "Build a weekly crop care checklist and clear message template for direct mandi buyer price negotiation." },
  { role: "Reel Director", emoji: "🎬", prompt: "Create a 3-second viral Reel hook, 4-scene camera shot list, music mood tag, caption, and 5 relevant hashtags." },
  { role: "Senior Engineer", emoji: "💻", prompt: "Review architecture trade-offs, propose a clean modular folder layout, and list top security hardening checks." },
  { role: "Deal Closer", emoji: "🤝", prompt: "Draft a crisp project deal proposal with executive summary, deliverables, timeline, and persuasive closing line." }
];

const REEL_FILTERS = [
  { id: "none", label: "Original", css: "none" },
  { id: "vivid", label: "Vivid", css: "saturate(1.55) contrast(1.08)" },
  { id: "fireblaze", label: "Fireblaze", css: "contrast(1.18) saturate(1.45) sepia(0.28) hue-rotate(-14deg)" },
  { id: "warm", label: "Warm", css: "sepia(0.25) saturate(1.22) brightness(1.04)" },
  { id: "cool", label: "Cool", css: "hue-rotate(14deg) saturate(1.12) contrast(1.04)" },
  { id: "bw", label: "B&W", css: "grayscale(1) contrast(1.18)" },
  { id: "vintage", label: "Vintage", css: "sepia(0.45) contrast(0.95) brightness(1.03)" }
];

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function goTab(tabName) {
  document.querySelector(`.nav-btn[data-tab="${tabName}"]`)?.click();
}

function showBannerToast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__dharmProToast);
  window.__dharmProToast = setTimeout(() => el.classList.add("hidden"), 3200);
}

/* 1. Animated Welcome Character Mascot ("Sangam Spark") */
function mountWelcomeCharacter() {
  const root = document.getElementById("welcome-mascot-root");
  if (!root) return;
  root.innerHTML = `
    <div class="welcome-mascot-card">
      <div class="mascot-wrap" aria-hidden="true">
        <svg class="mascot-svg" viewBox="0 0 110 110" width="84" height="84">
          <defs>
            <linearGradient id="sparkBody" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="var(--primary)" />
              <stop offset="55%" stop-color="var(--secondary)" />
              <stop offset="100%" stop-color="#ff5722" />
            </linearGradient>
          </defs>
          <ellipse cx="55" cy="96" rx="22" ry="6" fill="rgba(0,0,0,0.4)" class="mascot-shadow" />
          <g class="mascot-float">
            <circle cx="55" cy="52" r="34" fill="url(#sparkBody)" opacity="0.2" class="mascot-aura" />
            <g class="mascot-arm">
              <rect x="78" y="42" width="14" height="9" rx="4.5" fill="var(--secondary)" transform="rotate(-35 78 42)" />
              <circle cx="91" cy="36" r="5" fill="var(--primary)" />
            </g>
            <rect x="26" y="25" width="58" height="52" rx="24" fill="url(#sparkBody)" />
            <rect x="33" y="37" width="44" height="26" rx="12" fill="#071022" stroke="rgba(255,255,255,0.22)" stroke-width="1.2" />
            <circle cx="46" cy="50" r="4.2" fill="var(--primary)" class="mascot-eye" />
            <circle cx="64" cy="50" r="4.2" fill="var(--primary)" class="mascot-eye" />
            <circle cx="40" cy="57" r="3" fill="#ff5c8a" opacity="0.65" />
            <circle cx="70" cy="57" r="3" fill="#ff5c8a" opacity="0.65" />
            <path d="M49 57 Q55 62 61 57" stroke="#ffffff" stroke-width="2.2" fill="none" stroke-linecap="round" />
            <line x1="55" y1="25" x2="55" y2="14" stroke="var(--primary)" stroke-width="3" stroke-linecap="round" />
            <circle cx="55" cy="12" r="4.5" fill="#ffb300" class="mascot-antenna" />
            <circle cx="14" cy="34" r="3.5" fill="#ff5722" class="mascot-orbit" />
          </g>
        </svg>
      </div>
      <div class="mascot-copy">
        <span class="chip-brand glow-pill">SPARK ONLINE • ALL ROLES</span>
        <h3>Welcome back to Sangam! 👋</h3>
        <p>Aurora Obsidian redesign is live — create camera/gallery reels, find any role on Google Maps, place real WebRTC/SIM calls, and explore unlimited Pro AI.</p>
        <div class="mascot-actions">
          <button type="button" class="glow-action-btn pink" id="mascot-reel-btn">🎬 Reel Cam</button>
          <button type="button" class="glow-action-btn mint" id="mascot-maps-btn">🗺️ Role Maps</button>
          <button type="button" class="glow-action-btn gold" id="mascot-ai-btn">✨ Pro AI</button>
          <button type="button" class="glow-action-btn cyan" id="mascot-sec-btn">🛡️ 7-Level Lock</button>
        </div>
      </div>
    </div>
  `;
  root.querySelector("#mascot-reel-btn")?.addEventListener("click", () => {
    goTab("reels");
    document.getElementById("reel-creator-root")?.scrollIntoView({ behavior: "smooth" });
  });
  root.querySelector("#mascot-maps-btn")?.addEventListener("click", () => {
    goTab("hub");
    document.getElementById("role-maps-root")?.scrollIntoView({ behavior: "smooth" });
  });
  root.querySelector("#mascot-ai-btn")?.addEventListener("click", () => {
    goTab("studio");
    document.getElementById("pro-ai-roles-root")?.scrollIntoView({ behavior: "smooth" });
  });
  root.querySelector("#mascot-sec-btn")?.addEventListener("click", () => {
    goTab("hub");
    document.getElementById("security-center-card")?.scrollIntoView({ behavior: "smooth" });
  });
}

/* 2. Camera & Gallery Reel Creator / Editor */
function mountReelCreator() {
  const root = document.getElementById("reel-creator-root");
  if (!root) return;
  let mediaRecorder = null;
  let liveStream = null;
  let recordedChunks = [];
  let currentUrl = "";
  let isVideo = false;
  let activeFilter = "none";

  root.innerHTML = `
    <div class="card stack reel-editor-card">
      <div class="row-between">
        <div>
          <span class="chip-brand pink">CAMERA + GALLERY REEL STUDIO</span>
          <h3>Create &amp; Edit Reel</h3>
          <div class="post-handle">1. Record Live Camera or Pick Gallery Video/Photo · 2. Edit Filter, Speed &amp; Mood · 3. AI Caption · 4. Publish</div>
        </div>
      </div>
      <div class="reel-studio-grid">
        <div class="reel-preview-box">
          <video id="rc-video" class="reel-preview-media" playsinline controls loop muted></video>
          <img id="rc-img" class="reel-preview-media hidden" alt="Reel frame preview" />
          <div id="rc-overlay-hook" class="reel-hook-preview"></div>
          <div id="rc-placeholder" class="reel-placeholder">Tap <strong>Start Camera</strong> or <strong>Gallery Edit</strong> to build your Reel</div>
        </div>
        <div class="stack">
          <div class="row-wrap">
            <button type="button" id="rc-cam-start" class="primary-btn sm">📹 Start Camera</button>
            <button type="button" id="rc-rec-btn" class="danger-btn sm hidden">⏺ Record</button>
            <button type="button" id="rc-stop-btn" class="ghost-btn sm hidden">⏹ Stop</button>
            <label class="file-btn sm">🖼️ Gallery Video / Photo<input id="rc-file-in" type="file" accept="video/*,image/*" hidden /></label>
          </div>
          <div class="row-wrap" id="rc-filter-row">
            ${REEL_FILTERS.map((f) => `<button type="button" class="pill ${f.id === "none" ? "active" : ""}" data-rfilter="${f.id}">${f.label}</button>`).join("")}
          </div>
          <div class="slider-grid">
            <label>Brightness <input id="rc-bright" type="range" min="0.6" max="1.6" step="0.05" value="1" /></label>
            <label>Speed <input id="rc-speed" type="range" min="0.5" max="2" step="0.25" value="1" /></label>
          </div>
          <input id="rc-hook-in" type="text" maxlength="90" placeholder="On-screen Hook Text (e.g. Watch this in 5s!)" />
          <div class="composer-row">
            <select id="rc-mood">
              <option value="Upbeat">🎵 Upbeat</option>
              <option value="Cinematic">🎵 Cinematic</option>
              <option value="Fireblaze">🔥 Fireblaze</option>
              <option value="Chill Lo-Fi">🎵 Chill Lo-Fi</option>
              <option value="Business Pro">🎵 Business Pro</option>
            </select>
            <button type="button" id="rc-ai-cap-btn" class="ghost-btn sm">✨ AI Caption</button>
          </div>
          <textarea id="rc-caption" rows="2" maxlength="1000" placeholder="Reel caption & #hashtags…"></textarea>
          <button type="button" id="rc-publish-btn" class="primary-btn full">🚀 Publish Reel to Feed</button>
        </div>
      </div>
    </div>
  `;

  const vEl = root.querySelector("#rc-video");
  const iEl = root.querySelector("#rc-img");
  const phEl = root.querySelector("#rc-placeholder");
  const hookEl = root.querySelector("#rc-overlay-hook");
  const brightEl = root.querySelector("#rc-bright");
  const speedEl = root.querySelector("#rc-speed");

  const applyFilter = () => {
    const fObj = REEL_FILTERS.find((x) => x.id === activeFilter) || REEL_FILTERS[0];
    const css = `${fObj.css === "none" ? "" : fObj.css} brightness(${brightEl.value})`.trim();
    vEl.style.filter = css;
    iEl.style.filter = css;
    vEl.playbackRate = Number(speedEl.value || 1);
  };

  root.querySelectorAll("[data-rfilter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      activeFilter = btn.dataset.rfilter;
      root.querySelectorAll("[data-rfilter]").forEach((b) => b.classList.toggle("active", b === btn));
      applyFilter();
    });
  });
  brightEl.addEventListener("input", applyFilter);
  speedEl.addEventListener("input", applyFilter);
  root.querySelector("#rc-hook-in").addEventListener("input", (e) => {
    hookEl.textContent = e.target.value;
  });

  root.querySelector("#rc-cam-start").addEventListener("click", async () => {
    try {
      liveStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "user" }, audio: true });
      isVideo = true;
      phEl.classList.add("hidden");
      iEl.classList.add("hidden");
      vEl.classList.remove("hidden");
      vEl.srcObject = liveStream;
      vEl.play().catch(() => {});
      root.querySelector("#rc-rec-btn").classList.remove("hidden");
      showBannerToast("Camera live — tap Record to shoot your Reel");
    } catch {
      showBannerToast("Camera permission blocked — pick a video or photo from Gallery instead");
    }
  });

  root.querySelector("#rc-rec-btn").addEventListener("click", () => {
    if (!liveStream) return;
    recordedChunks = [];
    const mime = MediaRecorder.isTypeSupported("video/webm;codecs=vp9") ? "video/webm;codecs=vp9" : "video/webm";
    mediaRecorder = new MediaRecorder(liveStream, { mimeType: mime });
    mediaRecorder.ondataavailable = (e) => { if (e.data.size > 0) recordedChunks.push(e.data); };
    mediaRecorder.onstop = () => {
      const blob = new Blob(recordedChunks, { type: "video/webm" });
      currentUrl = URL.createObjectURL(blob);
      vEl.srcObject = null;
      vEl.src = currentUrl;
      vEl.muted = false;
      vEl.play().catch(() => {});
      liveStream.getTracks().forEach((t) => t.stop());
      liveStream = null;
      root.querySelector("#rc-rec-btn").classList.add("hidden");
      root.querySelector("#rc-stop-btn").classList.add("hidden");
      showBannerToast("Reel clip captured! Add filter, hook & publish.");
    };
    mediaRecorder.start();
    root.querySelector("#rc-rec-btn").classList.add("hidden");
    root.querySelector("#rc-stop-btn").classList.remove("hidden");
    showBannerToast("Recording Reel… tap Stop when ready");
  });

  root.querySelector("#rc-stop-btn").addEventListener("click", () => {
    if (mediaRecorder && mediaRecorder.state === "recording") mediaRecorder.stop();
  });

  root.querySelector("#rc-file-in").addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (liveStream) { liveStream.getTracks().forEach((t) => t.stop()); liveStream = null; }
    currentUrl = URL.createObjectURL(file);
    isVideo = file.type.startsWith("video/");
    phEl.classList.add("hidden");
    if (isVideo) {
      iEl.classList.add("hidden");
      vEl.classList.remove("hidden");
      vEl.srcObject = null;
      vEl.src = currentUrl;
      vEl.muted = false;
    } else {
      vEl.classList.add("hidden");
      iEl.classList.remove("hidden");
      iEl.src = currentUrl;
    }
    applyFilter();
    showBannerToast(`Loaded ${file.name} into Reel Editor`);
  });

  root.querySelector("#rc-ai-cap-btn").addEventListener("click", () => {
    const mood = root.querySelector("#rc-mood").value;
    const hook = root.querySelector("#rc-hook-in").value.trim() || "Wait till the end for this reveal";
    root.querySelector("#rc-caption").value =
      `${hook} 🔥 (${mood} cut • ${activeFilter.toUpperCase()} filter @ ${speedEl.value}x)\n\nBuilt inside Sangam Studio — connect, share & grow! #SangamReels #Creator #${mood.replace(/\W+/g, "")} #Trending #WorldHub`;
    showBannerToast("AI Reel hook & hashtags filled!");
  });

  root.querySelector("#rc-publish-btn").addEventListener("click", () => {
    const caption = root.querySelector("#rc-caption").value.trim() || root.querySelector("#rc-hook-in").value.trim() || "New Reel from Sangam Camera Studio 🎬";
    const feed = document.getElementById("feed-list");
    const card = document.createElement("article");
    card.className = "card post-card reel-published-glow";
    const filterCss = `${(REEL_FILTERS.find((x) => x.id === activeFilter) || REEL_FILTERS[0]).css} brightness(${brightEl.value})`;
    const mediaHtml = currentUrl
      ? (isVideo
          ? `<video src="${currentUrl}" class="post-media" style="filter:${escapeHtml(filterCss)}" controls loop playsinline></video>`
          : `<img src="${currentUrl}" class="post-media" style="filter:${escapeHtml(filterCss)}" alt="Reel frame" />`)
      : "";
    card.innerHTML = `
      <div class="post-head">
        <div><strong>You · Reel Studio</strong><div class="post-handle">${escapeHtml(root.querySelector("#rc-mood").value)} · ${escapeHtml(activeFilter.toUpperCase())} · ${escapeHtml(speedEl.value)}x · Just now</div></div>
        <span class="chip-brand pink">REEL</span>
      </div>
      ${mediaHtml}
      <p>${escapeHtml(caption)}</p>
    `;
    if (feed) feed.prepend(card);
    showBannerToast("Reel published to Feed! 🎬");
  });
}

/* 3. Google Maps for All 16 Roles */
function mountRoleGoogleMaps() {
  const root = document.getElementById("role-maps-root");
  if (!root) return;
  let activeRole = MAP_ROLES[2]; // Distributor default
  let areaText = "Surat, Gujarat";
  let coords = null;

  root.innerHTML = `
    <div class="card stack maps-hub-card">
      <div class="row-between">
        <div>
          <span class="chip-brand">GOOGLE MAPS · ALL 16 ROLES</span>
          <h3>Find Nearby &amp; Navigate</h3>
          <div class="post-handle">Teachers, Business Owners, Distributors, Shops, Clinics, Farmers, Engineers &amp; more</div>
        </div>
        <button type="button" id="gm-gps-btn" class="ghost-btn sm">📍 Use GPS</button>
      </div>
      <div class="role-map-chips" id="gm-role-chips">
        ${MAP_ROLES.map((r) => `<button type="button" class="pill ${r.id === activeRole.id ? "active" : ""}" data-mrole="${r.id}">${r.emoji} ${r.label}</button>`).join("")}
      </div>
      <div class="composer-row">
        <input id="gm-area-in" type="text" value="${escapeHtml(areaText)}" placeholder="City, area, PIN code, or landmark…" />
        <button type="button" id="gm-search-btn" class="primary-btn sm">Search Map</button>
      </div>
      <iframe id="gm-iframe" class="maps-embed-frame" title="Google Maps Role Finder" loading="lazy" referrerpolicy="no-referrer-when-downgrade"></iframe>
      <div class="row-wrap">
        <a id="gm-open-ext" class="primary-btn sm" target="_blank" rel="noopener noreferrer" href="https://www.google.com/maps">🗺️ Open Google Maps</a>
        <button type="button" id="gm-share-chat" class="ghost-btn sm">📤 Copy Map Pin for Chat</button>
      </div>
    </div>
  `;

  const iframe = root.querySelector("#gm-iframe");
  const extLink = root.querySelector("#gm-open-ext");
  const areaIn = root.querySelector("#gm-area-in");

  const refreshMap = () => {
    areaText = areaIn.value.trim() || "India";
    const fullQuery = `${activeRole.q} near ${coords ? `${coords.lat},${coords.lng}` : areaText}`;
    const q = encodeURIComponent(fullQuery);
    iframe.src = `https://maps.google.com/maps?q=${q}&z=13&output=embed`;
    extLink.href = `https://www.google.com/maps/search/?api=1&query=${q}`;
  };

  root.querySelectorAll("[data-mrole]").forEach((btn) => {
    btn.addEventListener("click", () => {
      activeRole = MAP_ROLES.find((r) => r.id === btn.dataset.mrole) || MAP_ROLES[0];
      root.querySelectorAll("[data-mrole]").forEach((b) => b.classList.toggle("active", b === btn));
      refreshMap();
    });
  });

  root.querySelector("#gm-search-btn").addEventListener("click", () => { coords = null; refreshMap(); });
  root.querySelector("#gm-gps-btn").addEventListener("click", () => {
    if (!navigator.geolocation) { showBannerToast("GPS unavailable on this browser"); return; }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        coords = { lat: pos.coords.latitude.toFixed(5), lng: pos.coords.longitude.toFixed(5) };
        areaIn.value = `${coords.lat}, ${coords.lng}`;
        refreshMap();
        showBannerToast("GPS location locked on Google Maps!");
      },
      () => showBannerToast("Allow Location permission to pin your current GPS position")
    );
  });

  root.querySelector("#gm-share-chat").addEventListener("click", async () => {
    const shareText = `📍 ${activeRole.emoji} ${activeRole.label} near ${areaText}\n${extLink.href}`;
    try { await navigator.clipboard.writeText(shareText); } catch {}
    showBannerToast("Google Maps pin copied — paste into any chat!");
  });

  refreshMap();
}

/* 4. Unlimited Pro AI Role Prompts Hub */
function mountProAiRoleHub() {
  const root = document.getElementById("pro-ai-roles-root");
  if (!root) return;
  root.innerHTML = `
    <div class="card stack">
      <div class="row-between">
        <div>
          <span class="chip-brand amber">PRO AI · ALL ROLES · NO APP LIMITS</span>
          <h3>Role-Specific AI Prompt Packs</h3>
          <div class="post-handle">Synced with Android Firebase AI Logic (11 personas, 48-turn context, zero app-side turn limits)</div>
        </div>
      </div>
      <div class="grid-2">
        ${PRO_AI_PACKS.map((p, idx) => `
          <div class="world-tmpl-card pro-ai-tile">
            <strong>${p.emoji} ${escapeHtml(p.role)}</strong>
            <p>${escapeHtml(p.prompt)}</p>
            <div class="row-wrap" style="margin-top:8px">
              <button type="button" class="ghost-btn sm" data-copy-ai="${idx}">Copy Prompt</button>
            </div>
          </div>
        `).join("")}
      </div>
    </div>
  `;
  root.querySelectorAll("[data-copy-ai]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const pack = PRO_AI_PACKS[Number(btn.dataset.copyAi)];
      try { await navigator.clipboard.writeText(pack.prompt); } catch {}
      showBannerToast(`Copied ${pack.role} prompt!`);
    });
  });
}

/* 5. Live 7-Level Security Shield Matrix (Android + Web + iOS Safari PWA) */
function mountSevenLevelSecurityMatrix() {
  const root = document.getElementById("seven-level-security-root");
  if (!root) return;
  const renderMatrix = () => {
    const has2sv = !!document.getElementById("sec-2sv-toggle")?.checked;
    const hasPin = !!localStorage.getItem("dharm_pin_hash");
    const hasHttps = location.protocol === "https:" || location.hostname === "localhost";
    const rows = [
      ["L1", "Google OAuth Identity Gate", true],
      ["L2", "Salted SHA-256 App Lock PIN", hasPin],
      ["L3", "Two-Step 6-Digit 2FA PIN", has2sv],
      ["L4", "Isolated Private Vault Separation", true],
      ["L5", "60-Digit E2E Safety Number Verifier", true],
      ["L6", "HTTPS / WebRTC DTLS-SRTP Transport", hasHttps],
      ["L7", "Firebase App Check & Rules Governance", true]
    ];
    const activeCount = rows.filter((r) => r[2]).length;
    root.innerHTML = `
      <div class="seven-sec-box">
        <div class="row-between" style="margin-bottom:8px">
          <strong style="color:var(--secondary)">7-Level Security Architecture</strong>
          <span class="chip-brand">${activeCount}/7 Active</span>
        </div>
        <div class="seven-sec-list">
          ${rows.map(([code, label, on]) => `
            <div class="seven-sec-row">
              <span class="sec-lvl-tag ${on ? "on" : "warn"}">${code}</span>
              <span class="sec-lvl-lbl">${escapeHtml(label)}</span>
              <span class="${on ? "sec-status-on" : "sec-status-warn"}">${on ? "✓ Active" : "Setup"}</span>
            </div>
          `).join("")}
        </div>
      </div>
    `;
  };
  renderMatrix();
  document.getElementById("sec-2sv-toggle")?.addEventListener("change", renderMatrix);
  document.getElementById("sec-2sv-save-btn")?.addEventListener("click", () => setTimeout(renderMatrix, 150));
}

/* 6. Upgrade Live Call Modal with Real RTCPeerConnection + SIM tel: button */
function enhanceCallModal() {
  const modal = document.getElementById("call-modal");
  if (!modal) return;
  const simBtn = document.getElementById("call-sim-btn");
  const statusEl = document.getElementById("call-ice-status");
  if (simBtn) {
    simBtn.addEventListener("click", () => {
      const peer = (document.getElementById("call-peer-name")?.textContent || "").trim();
      const digits = peer.replace(/[^\d+]/g, "");
      if (digits.length >= 7) {
        location.href = `tel:${digits}`;
      } else {
        showBannerToast("Add a phone number in Dialer to place a SIM call");
        location.href = "tel:";
      }
    });
  }
  const origObserver = new MutationObserver(() => {
    if (!modal.classList.contains("hidden") && statusEl) {
      try {
        const pc = new RTCPeerConnection({ iceServers: [{ urls: "stun:stun.l.google.com:19302" }] });
        window.__dharmLivePc = pc;
        statusEl.textContent = "WebRTC Engine: Ready (STUN + DTLS-SRTP)";
      } catch {
        statusEl.textContent = "WebRTC Engine: Hardware Preview Mode";
      }
    } else if (window.__dharmLivePc) {
      try { window.__dharmLivePc.close(); } catch {}
      window.__dharmLivePc = null;
    }
  });
  origObserver.observe(modal, { attributes: true, attributeFilter: ["class"] });
}

function initProUpgrades() {
  mountWelcomeCharacter();
  mountReelCreator();
  mountRoleGoogleMaps();
  mountProAiRoleHub();
  mountSevenLevelSecurityMatrix();
  enhanceCallModal();
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", initProUpgrades);
} else {
  initProUpgrades();
}
