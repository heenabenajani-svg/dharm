(() => {
  const CITIES = [
    ["Ahmedabad", 23.0225, 72.5714],
    ["Surat", 21.1702, 72.8311],
    ["Mumbai", 19.0760, 72.8777],
    ["Delhi", 28.6139, 77.2090],
    ["Bengaluru", 12.9716, 77.5946],
    ["Jaipur", 26.9124, 75.7873],
    ["Pune", 18.5204, 73.8567],
    ["Hyderabad", 17.3850, 78.4867],
    ["Chennai", 13.0827, 80.2707],
    ["Kolkata", 22.5726, 88.3639]
  ];

  let activeTab = "all";
  let mapsQueryDraft = "Surat Textile Market";
  let pinDraft = "380001";
  let countryDraft = "India";
  let selectedCity = 0;
  let lastHtml = "";

  const APIS = [
    ["Google Maps API (Embed + Places Search)", "Embed Ready • Configure MAPS_API_KEY in AI Studio Secrets for Android Places/Geocoding", true],
    ["Firebase AI Logic (Gemini)", "Active • App Check (no API key needed)", true],
    ["Cloud Firestore & Live Sync", "Active • gen-lang-client-0267724034", true],
    ["Firebase Auth + Google Sign-In", "Active • Synchronized across Android & Web", true],
    ["WebRTC Audio/Video Calls", "Active • P2P calling engine", true],
    ["India Post Pincode API", "Live • Zero-key public REST API", true],
    ["Frankfurter INR FX API", "Live • Zero-key real-time currency rates", true],
    ["Open-Meteo Weather API", "Live • Zero-key city weather", true],
    ["REST Countries Lookup API", "Live • Zero-key dial codes & capitals", true],
    ["SMS OTP / Payment Webhook / TURN", "Requires backend proxy (never exposed in client)", false]
  ];

  function weatherLabel(code) {
    if (code === 0) return "Clear Sky";
    if (code >= 1 && code <= 3) return "Partly Cloudy";
    if (code === 45 || code === 48) return "Fog / Mist";
    if ((code >= 51 && code <= 65) || (code >= 80 && code <= 82)) return "Rain / Showers";
    if (code >= 71 && code <= 75) return "Snow";
    if (code >= 95) return "Thunderstorm";
    return "Variable Conditions";
  }

  function render() {
    const root = document.getElementById("live-api-hub-root");
    if (!root) return;

    const tabs = [
      ["all", "All APIs"],
      ["maps", "Google Maps"],
      ["pin", "India PIN"],
      ["fx", "INR Rates"],
      ["weather", "Weather"],
      ["country", "Country"]
    ];

    let body = "";
    if (activeTab === "all") {
      body = `<div class="stack" style="gap:6px">${APIS.map(([name, detail, ready]) => `
        <div style="display:flex;align-items:center;gap:10px;padding:10px 12px;border-radius:12px;background:var(--elevated,#F3F6F5);border:1px solid var(--border,#DCE3E2)">
          <span style="font-weight:700;color:${ready ? "var(--primary,#1F6E78)" : "#B45309"}">${ready ? "●" : "○"}</span>
          <div>
            <div style="font-weight:600;font-size:13px;color:var(--text,#13293D)">${name}</div>
            <div style="font-size:11px;color:var(--muted,#5E6C73)">${detail}</div>
          </div>
        </div>`).join("")}</div>`;
    } else if (activeTab === "maps") {
      body = `
        <input id="api-maps-in" type="text" value="${mapsQueryDraft.replace(/"/g, "&quot;")}" placeholder="Place, business or landmark (e.g., Surat Textile Market)"
          style="width:100%;min-height:46px;border-radius:12px;padding:0 12px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5)" />
        <button id="api-maps-btn" type="button" class="primary-btn full" style="min-height:46px;border-radius:14px">Search Places &amp; Open Google Maps</button>
        <div id="api-out" style="font-size:13px;color:var(--text,#13293D)">${lastHtml}</div>`;
    } else if (activeTab === "pin") {
      body = `
        <input id="api-pin-in" type="text" inputmode="numeric" maxlength="6" value="${pinDraft}" placeholder="6-digit Indian PIN (e.g., 380001)"
          style="width:100%;min-height:46px;border-radius:12px;padding:0 12px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5)" />
        <button id="api-pin-btn" type="button" class="primary-btn full" style="min-height:46px;border-radius:14px">Lookup PIN Code</button>
        <div id="api-out" style="font-size:13px;color:var(--text,#13293D)">${lastHtml}</div>`;
    } else if (activeTab === "fx") {
      body = `
        <button id="api-fx-btn" type="button" class="primary-btn full" style="min-height:46px;border-radius:14px">Fetch Live INR Exchange Rates</button>
        <div id="api-out" style="font-size:13px;color:var(--text,#13293D)">${lastHtml}</div>`;
    } else if (activeTab === "weather") {
      body = `
        <select id="api-city-sel" style="width:100%;min-height:46px;border-radius:12px;padding:0 12px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5)">
          ${CITIES.map(([c], i) => `<option value="${i}" ${i === selectedCity ? "selected" : ""}>${c}</option>`).join("")}
        </select>
        <button id="api-weather-btn" type="button" class="primary-btn full" style="min-height:46px;border-radius:14px">Get Live Weather</button>
        <div id="api-out" style="font-size:13px;color:var(--text,#13293D)">${lastHtml}</div>`;
    } else {
      body = `
        <input id="api-country-in" type="text" value="${countryDraft.replace(/"/g, "&quot;")}" placeholder="Country name (e.g., India, UAE)"
          style="width:100%;min-height:46px;border-radius:12px;padding:0 12px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5)" />
        <button id="api-country-btn" type="button" class="primary-btn full" style="min-height:46px;border-radius:14px">Lookup Country</button>
        <div id="api-out" style="font-size:13px;color:var(--text,#13293D)">${lastHtml}</div>`;
    }

    root.innerHTML = `
      <div class="card spec-suite-card stack" style="gap:12px">
        <div>
          <h3 style="margin:0;color:var(--text,#13293D)">Live API &amp; Connection Center</h3>
          <p class="post-handle" style="margin:2px 0 0">Google Maps, Firebase, AI, WebRTC &amp; live REST APIs synced with Sangam APK</p>
        </div>
        <div style="display:flex;gap:6px;overflow-x:auto;padding-bottom:2px">
          ${tabs.map(([id, label]) => `
            <button type="button" data-api-tab="${id}" class="${activeTab === id ? "primary-btn" : "ghost-btn"} sm" style="white-space:nowrap">${label}</button>
          `).join("")}
        </div>
        ${body}
      </div>`;

    root.querySelectorAll("[data-api-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        activeTab = btn.getAttribute("data-api-tab");
        lastHtml = "";
        render();
      });
    });

    const out = root.querySelector("#api-out");
    const mIn = root.querySelector("#api-maps-in");
    if (mIn) mIn.addEventListener("input", (e) => { mapsQueryDraft = e.target.value; });
    const mBtn = root.querySelector("#api-maps-btn");
    if (mBtn) mBtn.addEventListener("click", async () => {
      const q = (mapsQueryDraft || "").trim();
      if (q.length < 2) { lastHtml = "Enter at least 2 letters to search."; out.innerHTML = lastHtml; return; }
      out.textContent = "Searching map locations…";
      const enc = encodeURIComponent(q);
      try {
        const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&limit=5&q=${enc}`);
        const arr = await res.json();
        const itemsHtml = arr.map((p) => {
          const gUrl = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${p.lat},${p.lon}`)}`;
          return `<div style="padding:8px 10px;border-radius:10px;background:var(--elevated,#F3F6F5);margin-bottom:6px">
            <strong>${p.display_name.split(",")[0]}</strong><br/>
            <span style="font-size:11px;color:var(--muted,#5E6C73)">${p.display_name}</span><br/>
            <a target="_blank" rel="noopener noreferrer" href="${gUrl}" style="font-size:12px;color:var(--primary,#1F6E78);font-weight:600">Navigate in Google Maps ↗</a>
          </div>`;
        }).join("") || "No matching locations found.";
        lastHtml = itemsHtml + `<iframe title="Google Maps preview" style="width:100%;height:200px;border:1px solid var(--border,#DCE3E2);border-radius:12px;margin-top:6px" loading="lazy" src="https://maps.google.com/maps?q=${enc}&z=13&output=embed"></iframe>`;
      } catch (err) {
        lastHtml = `<span style="color:#B42318">${err.message || "Map lookup failed"}</span>`;
      }
      out.innerHTML = lastHtml;
    });

    const pinIn = root.querySelector("#api-pin-in");
    if (pinIn) pinIn.addEventListener("input", (e) => { pinDraft = e.target.value.replace(/\D/g, "").slice(0, 6); e.target.value = pinDraft; });
    const pinBtn = root.querySelector("#api-pin-btn");
    if (pinBtn) pinBtn.addEventListener("click", async () => {
      if (pinDraft.length !== 6) { lastHtml = "Enter a valid 6-digit Indian PIN code."; out.innerHTML = lastHtml; return; }
      out.textContent = "Fetching India Post data…";
      try {
        const res = await fetch(`https://api.postalpincode.in/pincode/${pinDraft}`);
        const data = await res.json();
        const rootObj = data[0];
        if (!rootObj || rootObj.Status !== "Success") throw new Error(rootObj?.Message || "Not found");
        const po = rootObj.PostOffice[0];
        lastHtml = `<div style="padding:10px;border-radius:12px;background:var(--elevated,#F3F6F5)"><strong>${po.Name} (${pinDraft})</strong><br/>District: ${po.District} • State: ${po.State}<br/>Delivery: ${po.DeliveryStatus} • Offices: ${rootObj.PostOffice.length}</div>`;
      } catch (err) {
        lastHtml = `<span style="color:#B42318">${err.message || "Lookup failed"}</span>`;
      }
      out.innerHTML = lastHtml;
    });

    const fxBtn = root.querySelector("#api-fx-btn");
    if (fxBtn) fxBtn.addEventListener("click", async () => {
      out.textContent = "Fetching live INR rates…";
      try {
        const res = await fetch("https://api.frankfurter.app/latest?from=INR&to=USD,EUR,GBP,SGD,JPY,AUD");
        const data = await res.json();
        lastHtml = `<div style="padding:10px;border-radius:12px;background:var(--elevated,#F3F6F5)"><strong>1 INR Rates (${data.date})</strong><br/>` +
          Object.entries(data.rates).map(([k, v]) => `${k}: <strong>${Number(v).toFixed(4)}</strong> (₹${(1 / v).toFixed(2)} each)`).join("<br/>") + `</div>`;
      } catch (err) {
        lastHtml = `<span style="color:#B42318">${err.message || "Rate fetch failed"}</span>`;
      }
      out.innerHTML = lastHtml;
    });

    const citySel = root.querySelector("#api-city-sel");
    if (citySel) citySel.addEventListener("change", (e) => { selectedCity = Number(e.target.value) || 0; });
    const wBtn = root.querySelector("#api-weather-btn");
    if (wBtn) wBtn.addEventListener("click", async () => {
      const [name, lat, lon] = CITIES[selectedCity];
      out.textContent = `Fetching weather for ${name}…`;
      try {
        const res = await fetch(`https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current_weather=true`);
        const data = await res.json();
        const cw = data.current_weather;
        lastHtml = `<div style="padding:10px;border-radius:12px;background:var(--elevated,#F3F6F5)"><strong>${name} — ${cw.temperature}°C</strong><br/>${weatherLabel(cw.weathercode)} • Wind ${cw.windspeed} km/h</div>`;
      } catch (err) {
        lastHtml = `<span style="color:#B42318">${err.message || "Weather fetch failed"}</span>`;
      }
      out.innerHTML = lastHtml;
    });

    const cIn = root.querySelector("#api-country-in");
    if (cIn) cIn.addEventListener("input", (e) => { countryDraft = e.target.value; });
    const cBtn = root.querySelector("#api-country-btn");
    if (cBtn) cBtn.addEventListener("click", async () => {
      out.textContent = "Searching country…";
      try {
        const res = await fetch(`https://restcountries.com/v3.1/name/${encodeURIComponent(countryDraft.trim())}?fields=name,capital,currencies,idd,region`);
        if (!res.ok) throw new Error("Country not found");
        const arr = await res.json();
        const c = arr[0];
        const dial = (c.idd?.root || "") + ((c.idd?.suffixes && c.idd.suffixes[0]) || "");
        const currCode = c.currencies ? Object.keys(c.currencies)[0] : "—";
        lastHtml = `<div style="padding:10px;border-radius:12px;background:var(--elevated,#F3F6F5)"><strong>${c.name?.common} (${dial || "—"})</strong><br/>Capital: ${(c.capital && c.capital[0]) || "—"} • Region: ${c.region || "—"}<br/>Currency: ${currCode}</div>`;
      } catch (err) {
        lastHtml = `<span style="color:#B42318">${err.message || "Lookup failed"}</span>`;
      }
      out.innerHTML = lastHtml;
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", render);
  } else {
    render();
  }
})();
