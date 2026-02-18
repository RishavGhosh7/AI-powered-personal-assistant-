self.addEventListener('push', (e) => {
  let data = { title: 'Reminder', body: '' };
  if (e.data) {
    try {
      data = e.data.json();
    } catch (_) {
      data.body = e.data.text();
    }
  }
  self.registration.showNotification(data.title || 'Productivity Agent', {
    body: data.body,
    tag: data.taskId ? 'task-' + data.taskId : 'reminder',
    data: { taskId: data.taskId, url: data.url },
  });
});

self.addEventListener('notificationclick', (e) => {
  e.notification.close();
  const url = e.notification.data?.url || '/';
  e.waitUntil(clients.openWindow(url));
});
