const CACHE = 'system-shell-v89';
const ASSETS = [
    './',
    './index.html',
    './app.js',
    './style.css',
    './alert-art-3.1.png',
    './manifest.webmanifest',
    './icons/icon-192.png',
    './icons/icon-512.png',
    './icons/icon-maskable-512.png',
    './icons/apple-touch-icon.png',
];

self.addEventListener('install', (event) => {
    event.waitUntil(
        caches
            .open(CACHE)
            .then((cache) => cache.addAll(ASSETS))
            .then(() => self.skipWaiting())
    );
});

self.addEventListener('activate', (event) => {
    event.waitUntil(
        caches
            .keys()
            .then((keys) => Promise.all(keys.filter((key) => key !== CACHE).map((key) => caches.delete(key))))
            .then(() => self.clients.claim())
    );
});

self.addEventListener('fetch', (event) => {
    const request = event.request;
    if (request.method !== 'GET') return;
    const url = new URL(request.url);
    if (url.origin !== self.location.origin) return;
    event.respondWith(
        caches.match(request, { ignoreSearch: true }).then((hit) => {
            if (hit) return hit;
            return fetch(request)
                .then((response) => {
                    const copy = response.clone();
                    caches.open(CACHE).then((cache) => cache.put(request, copy));
                    return response;
                })
                .catch(() => caches.match('./index.html'));
        })
    );
});

self.addEventListener('notificationclick', (event) => {
    const data = (event.notification && event.notification.data) || {};
    const message = { type: 'system-quest-open', questId: data.questId || null };
    event.notification.close();
    event.waitUntil(
        self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((list) => {
            const open = list.filter((client) => 'focus' in client)[0];
            if (open) {
                open.postMessage(message);
                return open.focus();
            }
            return self.clients.openWindow('./#quests');
        })
    );
});
