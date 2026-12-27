const CACHE_NAME = "dh01-pwa-v34-0";
// Only precache the minimal hard login wall at install time.
// Authenticated modules (workspace-ui.js, mushaf-data.js, quiz-data.js) are NEVER prefetched pre-login.
const APP_SHELL = [
  "./",
  "./index.html",
  "./styles.css",
  "./app.js",
  "./i18n.js",
  "./tts-assistant.js",
  "./firebase-client.js",
  "./manifest.json",
  "./icons/icon-192.svg",
  "./icons/icon-512.svg"
];

const NETWORK_FIRST_PATHS = [
  "/",
  "/index.html",
  "/app.js",
  "/workspace-ui.js",
  "/i18n.js",
  "/quiz-data.js",
  "/tts-assistant.js",
  "/firebase-client.js",
  "/mushaf-data.js",
  "/styles.css",
  "/manifest.json"
];

function isNetworkFirstRequest(request, url) {
  if (request.mode === "navigate") return true;
  return NETWORK_FIRST_PATHS.some((path) =>
    path === "/" ? url.pathname === "/" : url.pathname === path || url.pathname.endsWith(path)
  );
}

async function fetchAndCache(request, cacheKey) {
  const networkRequest = new Request(request, { cache: "no-store" });
  const response = await fetch(networkRequest);
  if (response && response.status === 200 && response.type === "basic") {
    const copy = response.clone();
    const cache = await caches.open(CACHE_NAME);
    await cache.put(cacheKey || request, copy);
  }
  return response;
}

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) =>
        Promise.all(
          APP_SHELL.map((asset) =>
            cache.add(new Request(asset, { cache: "reload" }))
          )
        )
      )
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((key) => key !== CACHE_NAME)
            .map((key) => caches.delete(key))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener("message", (event) => {
  if (event.data && event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  if (isNetworkFirstRequest(req, url)) {
    const fallbackKey = req.mode === "navigate" ? "./index.html" : req;
    event.respondWith(
      fetchAndCache(req, fallbackKey).catch(async () => {
        const cached = await caches.match(fallbackKey);
        if (cached) return cached;
        return caches.match("./index.html");
      })
    );
    return;
  }

  event.respondWith(
    caches.match(req).then((cached) => {
      if (cached) return cached;
      return fetch(req).then((response) => {
        if (!response || response.status !== 200 || response.type !== "basic") {
          return response;
        }
        const copy = response.clone();
        caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
        return response;
      });
    })
  );
});
