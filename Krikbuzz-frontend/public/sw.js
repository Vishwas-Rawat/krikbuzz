// Krikbuzz service worker (bonus: offline scorecard).
// NETWORK FIRST: always try the network, so fans get the newest version of the app.
// The cache is used only when there is no internet. So an old version can't get stuck.
// Only the app's own files (page, JS, CSS, icons) are cached. API calls and the WebSocket
// are never touched here; the last score is kept by the app itself (utils/offline.js).

const CACHE = 'krikbuzz-shell-v2'; // change the name to throw away old caches

// Save the start page AND the JS/CSS files it uses. Their names change on every build
// (index-AbC123.js), so we read them from the page instead of writing them here.
async function saveAppFiles() {
  const cache = await caches.open(CACHE);
  await Promise.all(['/manifest.webmanifest', '/ball.svg', '/icon-192.png'].map((url) => cache.add(url).catch(() => {})));
  const res = await fetch('/', { cache: 'no-store' });
  if (!res.ok) return;
  await cache.put('/', res.clone());
  const html = await res.text();
  const files = [...new Set([...html.matchAll(/\/assets\/[^"']+\.(?:js|css)/g)].map((m) => m[0]))];
  await Promise.all(files.map((url) => cache.add(url).catch(() => {})));
}

self.addEventListener('install', (event) => {
  self.skipWaiting(); // the new version takes over at once
  event.waitUntil(saveAppFiles().catch(() => {}));
});

self.addEventListener('activate', (event) => {
  // Delete caches of older versions, then control open pages right away
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  // Other sites (our API on Render, Google Fonts) and our own /api and /ws: straight to the network
  if (url.origin !== self.location.origin || url.pathname.startsWith('/api') || url.pathname.startsWith('/ws')) return;

  event.respondWith(
    fetch(req)
      .then((res) => {
        if (res.ok) {
          const copy = res.clone();
          caches.open(CACHE).then((cache) => cache.put(req, copy));
        }
        return res;
      })
      .catch(async () => {
        // No internet: use the saved copy. Any page address falls back to the app's start page.
        const hit = await caches.match(req);
        if (hit) return hit;
        if (req.mode === 'navigate') return (await caches.match('/')) || Response.error();
        return Response.error();
      })
  );
});
