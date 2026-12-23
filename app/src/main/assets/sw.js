const PWA_VERSION = 'cibus-edulia-pwa-v1.6.0';
const API_CACHE = 'cibus-edulia-api-v1';

const APP_SHELL_URLS = [
  './',
  './index.html',
  './manifest.json',
  './privacy.html',
  './icon-192.png',
  './icon-512.png',
  './icon-maskable-512.png',
  './apple-touch-icon.png',
  './404.html'
];

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(PWA_VERSION);
    await Promise.allSettled(
      APP_SHELL_URLS.map(async (url) => {
        try {
          const req = new Request(url, { cache: 'reload' });
          const res = await fetch(req);
          if (res && res.ok) {
            await cache.put(url, res.clone());
          }
        } catch (_) {
          // Ignore optional/non-existent fallback files (e.g. 404.html on LAN server)
        }
      })
    );
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(
      keys
        .filter((k) => k !== PWA_VERSION && k !== API_CACHE)
        .map((k) => caches.delete(k))
    );
    await self.clients.claim();
  })());
});

self.addEventListener('message', (event) => {
  if (!event.data) return;
  if (event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  } else if (event.data.type === 'REFRESH_PWA_CACHE') {
    event.waitUntil((async () => {
      const cache = await caches.open(PWA_VERSION);
      await Promise.allSettled(
        APP_SHELL_URLS.map(async (url) => {
          try {
            const res = await fetch(new Request(url, { cache: 'reload' }));
            if (res && res.ok) await cache.put(url, res);
          } catch (_) {}
        })
      );
    })());
  }
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);

  // Never intercept cross-origin requests
  if (url.origin !== self.location.origin) {
    return;
  }

  // API endpoints (Kitchen LAN sync): Network-First with offline cache fallback
  if (url.pathname.includes('/api/')) {
    event.respondWith((async () => {
      const apiCache = await caches.open(API_CACHE);
      try {
        const netRes = await fetch(req);
        if (netRes && netRes.ok && !url.pathname.endsWith('/api/ping')) {
          apiCache.put(req, netRes.clone()).catch(() => {});
        }
        return netRes;
      } catch (_) {
        const cached = await apiCache.match(req);
        if (cached) return cached;
        return new Response(
          JSON.stringify({ ok: false, offline: true }),
          { status: 503, headers: { 'Content-Type': 'application/json; charset=utf-8' } }
        );
      }
    })());
    return;
  }

  // Static PWA icons & manifest: Cache-First + background refresh
  if (
    url.pathname.endsWith('.png') ||
    url.pathname.endsWith('manifest.json')
  ) {
    event.respondWith((async () => {
      const cache = await caches.open(PWA_VERSION);
      const cached = await cache.match(req);
      const networkFetch = fetch(req)
        .then((res) => {
          if (res && res.ok) cache.put(req, res.clone()).catch(() => {});
          return res;
        })
        .catch(() => null);
      return cached || (await networkFetch) || Response.error();
    })());
    return;
  }

  // Document navigation & HTML App Shell: Network-First with guaranteed offline fallback
  event.respondWith((async () => {
    const cache = await caches.open(PWA_VERSION);
    try {
      const netRes = await fetch(req);
      if (netRes && netRes.ok) {
        cache.put(req, netRes.clone()).catch(() => {});
        if (req.mode === 'navigate') {
          cache.put('./index.html', netRes.clone()).catch(() => {});
        }
      }
      return netRes;
    } catch (_) {
      const exactMatch = await cache.match(req, { ignoreSearch: true });
      if (exactMatch) return exactMatch;
      const shellMatch = (await cache.match('./index.html')) || (await cache.match('./'));
      if (shellMatch) return shellMatch;
      return new Response(
        '<!DOCTYPE html><html lang="it"><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><body style="background:#070B09;color:#F4F7F5;font-family:sans-serif;text-align:center;padding:32px"><h2>Cibus Edulia — Modalità Offline</h2><p>Riapri la app almeno una volta online per completare la cache.</p></body></html>',
        { status: 200, headers: { 'Content-Type': 'text/html; charset=utf-8' } }
      );
    }
  })());
});
