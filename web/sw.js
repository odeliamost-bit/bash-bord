// Nodig om Bash-bord als app op de laptop te kunnen installeren.
// Bewaart bewust niks: je gegevens komen altijd vers (en versleuteld) uit Supabase.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (ev) => ev.waitUntil(self.clients.claim()));
self.addEventListener('fetch', () => {});
