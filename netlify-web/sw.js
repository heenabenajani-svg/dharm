const CACHE_NAME = "sangam-web-v26";
const STATIC_ASSETS = [
  "/",
  "/index.html",
  "/404.html",
  "/design-tokens.json",
  "/styles.css",
  "/samples.js",
  "/tools.js",
  "/world-hub.js",
  "/pro-upgrades.js",
  "/spec-upgrades.js",
  "/enterprise-suite.js",
  "/live-api-hub.js",
  "/otp-gate.js",
  "/app.js",
  "/manifest.json",
  "/privacy-policy.html",
  "/fonts/space_grotesk.ttf",
  "/fonts/plus_jakarta_sans.ttf",
  "/fonts/jetbrains_mono.ttf",
  "/assets/dharm-icon.jpg",
  "/assets/dharm-banner.jpg",
  "/assets/reels-showcase.jpg",
  "/assets/scanner-hero.jpg"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(STATIC_ASSETS)).catch(() => undefined)
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  if (event.request.method !== "GET") return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin) return;

  if (event.request.mode === "navigate") {
    event.respondWith(
      fetch(event.request).catch(() => caches.match("/index.html"))
    );
    return;
  }

  event.respondWith(
    caches.match(event.request).then((cached) =>
      cached ||
      fetch(event.request).then((res) => {
        if (res && res.status === 200) {
          const clone = res.clone();
          caches.open(CACHE_NAME).then((c) => c.put(event.request, clone)).catch(() => undefined);
        }
        return res;
      })
    )
  );
});
