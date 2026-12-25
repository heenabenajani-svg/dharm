(() => {
  const KEY_VERIFIED = "dharm_otp_verified_v1";
  const KEY_CONTACT = "dharm_otp_contact_masked_v1";
  const KEY_VERIFIED_AT = "dharm_otp_verified_at_v1";

  let contactDraft = "";
  let otpDraft = "";
  let issuedOtp = "";
  let issuedAt = 0;
  let resendReadyAt = 0;
  let failedAttempts = 0;
  let lockoutUntil = 0;
  let statusText = "";
  let isError = false;
  let timerHandle = null;

  function safeGet(k) {
    try { return localStorage.getItem(k); } catch (_) { return null; }
  }
  function safeSet(k, v) {
    try { localStorage.setItem(k, v); } catch (_) {}
  }

  function isValidContact(raw) {
    const clean = (raw || "").trim();
    const emailOk = clean.includes("@") && clean.includes(".") && clean.length >= 6;
    const digits = clean.replace(/\D/g, "");
    const phoneOk = digits.length >= 10 && digits.length <= 13;
    return emailOk || phoneOk;
  }

  function maskContact(raw) {
    const clean = (raw || "").trim();
    if (clean.includes("@")) {
      const [u, d] = clean.split("@");
      return `${(u || "").slice(0, 2)}***@${d || ""}`;
    }
    const digits = clean.replace(/\D/g, "");
    return digits.length >= 4 ? `••••••${digits.slice(-4)}` : "Verified Contact";
  }

  function generateSixDigitOtp() {
    const arr = new Uint32Array(1);
    crypto.getRandomValues(arr);
    return String(100000 + (arr[0] % 900000));
  }

  function createOverlay() {
    let el = document.getElementById("otp-gate-overlay");
    if (!el) {
      el = document.createElement("div");
      el.id = "otp-gate-overlay";
      el.className = "pin-overlay";
      el.setAttribute("role", "dialog");
      el.setAttribute("aria-modal", "true");
      el.setAttribute("aria-label", "Mandatory OTP Verification");
      el.style.zIndex = "9999";
      el.style.background = "var(--bg, #FBF9F4)";
      document.body.appendChild(el);
    }
    return el;
  }

  function updateCountdownDom() {
    const el = document.getElementById("otp-gate-overlay");
    if (!el || !issuedOtp) return;
    const now = Date.now();
    const expSec = Math.max(0, Math.floor((issuedAt + 300000 - now) / 1000));
    const resendSec = Math.max(0, Math.floor((resendReadyAt - now) / 1000));
    const lockSec = Math.max(0, Math.floor((lockoutUntil - now) / 1000));
    const expEl = document.getElementById("otp-gate-expiry");
    const codeEl = document.getElementById("otp-gate-challenge-code");
    const resendBtn = document.getElementById("otp-gate-resend-btn");
    const verifyBtn = document.getElementById("otp-gate-verify-btn");
    const lockEl = document.getElementById("otp-gate-lockout");

    if (codeEl) codeEl.textContent = expSec === 0 ? "EXPIRED" : `${issuedOtp.slice(0, 3)} ${issuedOtp.slice(3)}`;
    if (expEl) expEl.textContent = expSec === 0
      ? "Code expired — tap Resend OTP."
      : `Expires in ${Math.floor(expSec / 60)}:${String(expSec % 60).padStart(2, "0")} • Type manually below`;
    if (resendBtn) {
      resendBtn.disabled = lockSec > 0 || resendSec > 0;
      resendBtn.textContent = resendSec > 0 ? `Resend (${resendSec}s)` : "Resend OTP";
    }
    if (verifyBtn) {
      verifyBtn.disabled = lockSec > 0 || expSec === 0 || otpDraft.length !== 6;
    }
    if (lockEl) {
      lockEl.style.display = lockSec > 0 ? "block" : "none";
      lockEl.textContent = lockSec > 0 ? `Locked out for ${lockSec}s after 5 wrong attempts.` : "";
    }
  }

  function render() {
    if (safeGet(KEY_VERIFIED) === "true") {
      const existing = document.getElementById("otp-gate-overlay");
      if (existing) existing.remove();
      if (timerHandle) { clearInterval(timerHandle); timerHandle = null; }
      return;
    }

    const el = createOverlay();
    const now = Date.now();
    const expSec = issuedOtp ? Math.max(0, Math.floor((issuedAt + 300000 - now) / 1000)) : 0;
    const lockSec = Math.max(0, Math.floor((lockoutUntil - now) / 1000));
    const resendSec = Math.max(0, Math.floor((resendReadyAt - now) / 1000));

    el.innerHTML = `
      <div class="card pin-card" style="max-width:420px;width:92%;text-align:center;gap:12px;border-radius:22px;padding:24px;background:var(--surface,#fff);border:1px solid var(--border,#DCE3E2);box-shadow:0 12px 32px rgba(19,41,61,0.08)">
        <div class="chip-brand" style="margin:0 auto">MANDATORY OTP VERIFICATION</div>
        <h2 style="margin:0;color:var(--text,#13293D)">Welcome to Sangam</h2>
        <p class="post-handle" style="margin:0;line-height:1.45">
          Every user must verify a 6-digit OTP before entering Sangam. Zero skip or admin bypass is permitted.
        </p>

        <input id="otp-gate-contact" type="text" value="${contactDraft.replace(/"/g, "&quot;")}"
          placeholder="+91 9876543210 or you@email.com"
          ${issuedOtp || lockSec > 0 ? "disabled" : ""}
          style="width:100%;min-height:48px;border-radius:14px;padding:0 14px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5);color:var(--text,#13293D)" />

        ${!issuedOtp ? `
          <button id="otp-gate-send-btn" type="button" class="primary-btn full" style="min-height:48px;border-radius:16px">
            Send 6-Digit OTP
          </button>
        ` : `
          <div style="width:100%;padding:12px;border-radius:14px;background:var(--elevated,#F3F6F5);border:1px solid var(--border,#DCE3E2)">
            <div style="font-size:11px;color:var(--muted,#5E6C73);margin-bottom:4px">Session Challenge OTP (No SMS Gateway Attached)</div>
            <div id="otp-gate-challenge-code" style="font-size:22px;font-weight:700;letter-spacing:3px;font-family:monospace;color:var(--primary,#1F6E78)">
              ${expSec === 0 ? "EXPIRED" : `${issuedOtp.slice(0, 3)} ${issuedOtp.slice(3)}`}
            </div>
            <div id="otp-gate-expiry" style="font-size:11px;color:var(--muted,#5E6C73);margin-top:4px">
              Expires in ${Math.floor(expSec / 60)}:${String(expSec % 60).padStart(2, "0")} • Type manually below
            </div>
          </div>

          <input id="otp-gate-code" type="text" inputmode="numeric" maxlength="6" autocomplete="one-time-code"
            value="${otpDraft}" placeholder="Enter 6-digit OTP"
            ${lockSec > 0 || expSec === 0 ? "disabled" : ""}
            style="width:100%;min-height:48px;border-radius:14px;padding:0 14px;text-align:center;letter-spacing:4px;font-size:18px;border:1px solid var(--border,#DCE3E2);background:var(--input-bg,#F3F6F5);color:var(--text,#13293D)" />

          <button id="otp-gate-verify-btn" type="button" class="primary-btn full"
            ${lockSec > 0 || expSec === 0 || otpDraft.length !== 6 ? "disabled" : ""}
            style="min-height:48px;border-radius:16px">
            Verify &amp; Enter Sangam
          </button>

          <div style="display:flex;justify-content:space-between;width:100%;gap:8px">
            <button id="otp-gate-change-btn" type="button" class="ghost-btn sm" ${lockSec > 0 ? "disabled" : ""}>Change Contact</button>
            <button id="otp-gate-resend-btn" type="button" class="ghost-btn sm" ${lockSec > 0 || resendSec > 0 ? "disabled" : ""}>
              ${resendSec > 0 ? `Resend (${resendSec}s)` : "Resend OTP"}
            </button>
          </div>
        `}

        <div id="otp-gate-lockout" class="lockout-banner" style="display:${lockSec > 0 ? "block" : "none"};width:100%"></div>
        ${statusText ? `<div style="font-size:12px;color:${isError ? "#B42318" : "var(--secondary,#1F6E78)"}">${statusText}</div>` : ""}
        <div style="font-size:11px;color:var(--muted,#5E6C73);line-height:1.4">
          Production rollout connects Firebase Phone Auth / MSG91 / Twilio SMS &amp; Email OTP delivery.
        </div>
      </div>
    `;

    const contactInput = document.getElementById("otp-gate-contact");
    if (contactInput) {
      contactInput.addEventListener("input", (e) => {
        contactDraft = e.target.value;
      });
    }

    const sendBtn = document.getElementById("otp-gate-send-btn");
    if (sendBtn) {
      sendBtn.addEventListener("click", () => {
        if (!isValidContact(contactDraft)) {
          isError = true;
          statusText = "Enter a valid 10-digit mobile number (+91) or email address.";
          render();
          return;
        }
        issuedOtp = generateSixDigitOtp();
        issuedAt = Date.now();
        resendReadyAt = issuedAt + 30000;
        otpDraft = "";
        isError = false;
        statusText = `6-digit OTP issued for ${maskContact(contactDraft)}. Valid for 5 minutes.`;
        render();
      });
    }

    const codeInput = document.getElementById("otp-gate-code");
    if (codeInput) {
      codeInput.addEventListener("input", (e) => {
        otpDraft = e.target.value.replace(/\D/g, "").slice(0, 6);
        e.target.value = otpDraft;
        updateCountdownDom();
      });
    }

    const verifyBtn = document.getElementById("otp-gate-verify-btn");
    if (verifyBtn) {
      verifyBtn.addEventListener("click", () => {
        const currentNow = Date.now();
        if (currentNow < lockoutUntil) return;
        if (currentNow >= issuedAt + 300000) {
          isError = true;
          statusText = "OTP expired. Please resend a new code.";
          render();
          return;
        }
        if (otpDraft === issuedOtp) {
          failedAttempts = 0;
          safeSet(KEY_VERIFIED, "true");
          safeSet(KEY_CONTACT, maskContact(contactDraft));
          safeSet(KEY_VERIFIED_AT, String(currentNow));
          render();
        } else {
          failedAttempts += 1;
          if (failedAttempts >= 5) {
            lockoutUntil = currentNow + 60000;
            failedAttempts = 0;
            isError = true;
            statusText = "Too many wrong OTP attempts. Locked for 60 seconds.";
          } else {
            isError = true;
            statusText = `Incorrect OTP. ${5 - failedAttempts} attempts remaining.`;
          }
          render();
        }
      });
    }

    const changeBtn = document.getElementById("otp-gate-change-btn");
    if (changeBtn) {
      changeBtn.addEventListener("click", () => {
        issuedOtp = "";
        otpDraft = "";
        statusText = "";
        isError = false;
        render();
      });
    }

    const resendBtn = document.getElementById("otp-gate-resend-btn");
    if (resendBtn) {
      resendBtn.addEventListener("click", () => {
        issuedOtp = generateSixDigitOtp();
        issuedAt = Date.now();
        resendReadyAt = issuedAt + 30000;
        otpDraft = "";
        isError = false;
        statusText = "New 6-digit OTP issued. Valid for 5 minutes.";
        render();
      });
    }

    if (!timerHandle) {
      timerHandle = setInterval(updateCountdownDom, 1000);
    }
    updateCountdownDom();
  }

  window.__sangamLockOtp = () => {
    try { localStorage.removeItem(KEY_VERIFIED); } catch (_) {}
    issuedOtp = "";
    otpDraft = "";
    statusText = "";
    isError = false;
    render();
  };

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", render);
  } else {
    render();
  }
})();
