self.addEventListener('install', () => {
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(self.clients.claim());
});

const DEFAULT_TITLE = 'Meds-Reminder';
const DEFAULT_BODY = 'Zeit für deine Medikamente.';

self.addEventListener('push', (event) => {
  let notificationTitle = DEFAULT_TITLE;
  let notificationOptions = {
    body: DEFAULT_BODY,
    data: { defaultTarget: '/' },
  };

  if (event.data) {
    try {
      const payload = event.data.json();
      if (payload?.title) {
        notificationTitle = payload.title;
      }
      if (payload?.options) {
        notificationOptions = { ...notificationOptions, ...payload.options };
        notificationOptions.data = {
          ...notificationOptions.data,
          ...(payload.options.data ?? {}),
        };
      }
    } catch (err) {
      console.warn('SW: konnte Push-Payload nicht parsen', err);
      const fallback = event.data.text();
      notificationOptions.body = fallback || DEFAULT_BODY;
    }
  }

  event.waitUntil(self.registration.showNotification(notificationTitle, notificationOptions));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const data = event.notification.data ?? {};
  const payload = {
    type: 'notification-context',
    payload: {
      message: data.message ?? null,
      context: data.context ?? null,
      defaultTarget: data.defaultTarget ?? '/',
    },
  };

  event.waitUntil(
    (async () => {
      const targetPath = data.defaultTarget || '/';
      const allClients = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
      for (const client of allClients) {
        const url = new URL(client.url);
        if (url.pathname === targetPath || url.pathname === '/' || url.origin === self.location.origin) {
          await client.focus();
          client.postMessage(payload);
          return;
        }
      }
      const newClient = await self.clients.openWindow(targetPath);
      newClient?.postMessage(payload);
    })(),
  );
});
