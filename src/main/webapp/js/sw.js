/**
 * 서비스 워커: 화면을 닫아도 오는 푸시를 표시하고, 알림을 누르면 화면을 연다. /sw.js로 받는다 (PushCtr)
 * 로그인한 사람마다 내용이 다르므로 화면이나 자료를 저장(캐시)하지 않는다.
 */
self.addEventListener("install", function() { self.skipWaiting(); });
self.addEventListener("activate", function(event) { event.waitUntil(self.clients.claim()); });

self.addEventListener("push", function(event) {
	let data = {};
	try {
		data = event.data.json();
	} catch (e) {}
	event.waitUntil(self.registration.showNotification(data.title || "새 알림", {body: data.body || "", tag: data.tag || "gw", renotify: true, data: {url: data.url || "index"}, icon: "images/app192.png"}));
});

self.addEventListener("notificationclick", function(event) {
	event.notification.close();
	const url = event.notification.data && event.notification.data.url || "index";
	event.waitUntil(self.clients.matchAll({type: "window"}).then(function(list) {
		// 별창과 메신저 창(iframe)은 frameType이 nested
		const client = list.find(function(c) { return c.frameType === "top-level" && !/\/(memberLogin|loginOtp)/.test(c.url); });
		if (!client) return self.clients.openWindow(url);
		return client.focus().then(function() { client.postMessage({url: url}); });
	}));
});
