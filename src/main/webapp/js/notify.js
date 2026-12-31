/**
 * 실시간 알림. 모든 화면(별창 제외)에서 서버에 연결해 새 알림과 메시지를 표시한다. navigation.jsp에서 불러온다.
 * 받은 내용은 "gw:push" 이벤트로 전달하므로 화면별로 필요한 처리를 추가할 수 있다. (messenger.js)
 * 서버가 함께 보내는 값(MessengerNotifier): quiet 숫자만 늘린다, hide 내용을 감춘다, sound 소리, mention 나를 부름, count 메뉴의 숫자에 포함
 * 자동으로 반복하는 확인은 로그인 시간을 늘리지 않도록 HTTP 대신 이 연결로 보낸다.
 * PC 알림(브라우저 알림)과 푸시는 https 또는 localhost에서만 사용할 수 있다.
 */
var gwPush = null;		// {userno, room: 보고 있는 대화방, send(data), isActive(), touch(), check(), dispatch(data)}

(function() {
	if (fn_isLayer()) return;
	const STATE_TIME = 40000, PONG_TIME = 10000, IDLE_TIME = 5 * 60000;
	const body = document.body, userno = body.dataset.userno, keepTime = Number(body.dataset.keep || 0) * 3600000;
	let ws = null, delay = 3000, retry = false, timer = null, pongTimer = null, expired = false, other = false;
	let lastInput = Date.now(), wasActive = true;
	const pcAlerts = {};
	let audio = null;

	gwPush = {
		userno: userno,
		room: null,
		send: function(data) {
			if (!ws || ws.readyState !== 1) return false;
			ws.send(JSON.stringify(data));
			return true;
		},
		isActive: isActive,
		touch: touch,
		check: function() { setTimeout(checkActive); },
		dispatch: dispatch
	};

	/* ---------- 연결 */
	function connect() {
		clearTimeout(timer);
		timer = null;
		let opened = false;
		const socket = ws = new WebSocket(new URL("messengerWs", location.href).href.replace(/^http/, "ws"));
		socket.onopen = function() {
			if (socket !== ws) return;
			opened = true;
			delay = 3000;
			setExpired(false);
			sendState();
			if (retry) gwPush.send({type: "badge"});
			dispatch({push: "open", retry: retry});
			retry = true;
		};
		socket.onmessage = function(e) { if (socket === ws) receive(JSON.parse(e.data)); };
		socket.onclose = function(e) { if (socket === ws) closed(e.code === 1008 || !opened); };
	}

	// check: 로그인이 끝나서 끊겼을 수 있다
	function closed(check) {
		clearTimeout(pongTimer);
		pongTimer = null;
		ws = null;
		dispatch({push: "close"});
		if (other) return;
		if (check) checkLogin();
		else reconnect();
	}

	function reconnect() {
		clearTimeout(timer);
		timer = setTimeout(connect, delay * (0.7 + Math.random() * 0.6));		// 서버를 다시 시작할 때 한꺼번에 몰리지 않도록
		delay = Math.min(delay * 2, 60000);
	}

	function checkLogin() {
		fetch("sessionCheck", {cache: "no-store", headers: {"X-Requested-With": "XMLHttpRequest"}}).then(function(response) {
			if (response.status === 401) setExpired(true);
			else if (!ws) reconnect();
		}, function() { if (!ws) reconnect(); });
	}

	function setExpired(value) {
		if (expired === value) return;
		expired = value;
		if (value) {
			showState(fn_t("로그인이 만료되어 알림이 멈췄습니다. 다시 로그인하고 돌아오면 이어집니다."), fn_t("다시 로그인"), "memberLogin");
			dispatch({push: "expired"});
		} else if (fn_el("#pushState")) fn_el("#pushState").remove();
	}

	function showState(text, linkText, url) {
		if (fn_el("#pushState")) fn_el("#pushState").remove();
		const bar = fn_new("<div id='pushState' class='d-print-none' role='alert'></div>"), link = fn_new("<a target='_blank' class='alert-link ms-2'></a>", linkText);
		if (url) link.href = url;
		else {
			link.href = "index";
			link.target = "_self";
			link.addEventListener("click", function(e) {
				e.preventDefault();
				location.href = "index";
			});
		}
		bar.append(text, link);
		document.body.append(bar);
	}

	// 화면의 상태를 보내고 응답이 없으면 끊긴 것으로 보고 다시 연결한다. (절전, 네트워크 변경)
	function sendState() {
		if (!gwPush.send({type: "state", idle: isIdle(), hidden: !isFocus(), pshash: isPush() ? localStorage.gwPush : ""}) || pongTimer) return;
		pongTimer = setTimeout(function() {
			const socket = ws;
			if (!socket) return;
			closed(false);
			socket.close();
		}, PONG_TIME);
	}

	/* ---------- 사용 중인지 */
	function isFocus() {
		return !document.hidden && document.hasFocus();
	}
	function isIdle() {
		return Date.now() - lastInput > IDLE_TIME;
	}
	function isActive() {
		return isFocus() && !isIdle() && !expired;
	}
	function touch() {
		if (isIdle()) wasActive = false;
		lastInput = Date.now();
		if (!wasActive) checkActive();
	}
	function checkActive() {
		const active = isActive();
		if (active === wasActive) return;
		wasActive = active;
		sendState();
		if (active) dispatch({push: "active"});		// 다시 보기 시작함
	}
	["pointerdown", "pointermove", "keydown", "wheel", "touchstart"].forEach(function(type) { document.addEventListener(type, touch, {passive: true}); });
	window.addEventListener("focus", function() {
		touch();
		if (expired) checkLogin();
		else if (!ws && timer) connect();
	});
	window.addEventListener("blur", function() { setTimeout(checkActive); });		// 별창(iframe)으로 옮긴 것이면 hasFocus()는 그대로 true
	document.addEventListener("visibilitychange", checkActive);
	window.addEventListener("online", function() { if (!ws && timer) connect(); });
	setInterval(function() {
		wasActive = isActive();
		sendState();
	}, STATE_TIME);
	// 관리자가 정한 시간까지는 화면을 켜 두면 로그인을 유지한다
	if (keepTime) setInterval(function() {
		if (!expired && Date.now() - lastInput < keepTime) checkLogin();
	}, 10 * 60000);

	/* ---------- 받은 내용 */
	function dispatch(data) {
		document.dispatchEvent(new CustomEvent("gw:push", {detail: data}));
	}

	function addCount(name) {
		fn_els("[data-badge=" + name + "]").forEach(function(el) { setCount(el, (parseInt(el.textContent, 10) || 0) + 1); });
	}
	function setCount(el, count) {
		el.textContent = count;
		fn_show(el, count > 0);
	}

	function receive(data) {
		if (data.push === "pong") {
			clearTimeout(pongTimer);
			pongTimer = null;
			return;
		}
		if (data.push === "hello") {
			if (data.userno === userno) return;
			other = true;		// 다른 탭에서 다른 사용자로 로그인했다. 그 사람의 메시지를 이 화면에 표시하지 않는다
			ws.close();
			dispatch({push: "expired"});
			showState(fn_t("다른 사용자로 로그인했습니다."), fn_t("새로 고침"));
			return;
		}
		if (data.push === "badge") {
			["msgCount", "alertCount"].forEach(function(name) {
				if (data[name] != null) fn_els("[data-badge=" + name + "]").forEach(function(el) { setCount(el, data[name]); });
			});
			return;
		}
		dispatch(data);
		if (data.push === "alert" || data.push === "invite") {
			if (data.push === "alert" && data.altype !== "메일" && data.altype !== "메신저") addCount("alertCount");		// 새 메일은 메뉴의 배지에 표시한다
			if (!data.quiet) show(data, "[" + fn_t(data.altype) + "] " + (data.hide ? fn_t("새 알림이 있습니다.") : data.altype === "필독" ? data.altitle : fn_tr(data.altitle)), "", data.alurl, "alert:" + data.alurl, "alert:" + data.alurl + Math.round(Date.now() / 5000));
		} else if (data.push === "message") {
			const msg = data.message, tag = "msg:" + msg.mrno;
			if (msg.userno === userno || msg.mmtype === "S") return;
			if (isActive() && (gwPush.room === msg.mrno || isMessenger())) {
				localStorage.gwShown = "msg:" + msg.mmno;		// 보고 있으므로 다른 탭에서도 알리지 않는다
				if (gwPush.room === msg.mrno) return;
			}
			if (data.count) addCount("msgCount");
			if (!data.quiet && !(isActive() && isMessenger())) {
				const kind = msg.mmtype === "F" ? fn_t("[파일]") + " " : msg.mmtype === "C" ? fn_t("[공유]") + " " : "";
				show(data, data.hide ? fn_t("새 메시지") : msg.usernm + (data.mention ? " " + fn_t("(멘션)") : ""), data.hide ? "" : kind + msg.mmcontents, "messenger?mrno=" + msg.mrno, tag, "msg:" + msg.mmno);
			}
		} else if (data.push === "recall" || (data.push === "read" && data.userno === userno)) {
			closePcAlert("msg:" + data.mrno);
		}
	}

	/* ---------- 표시 */
	/**
	 * 보고 있는 화면이면 화면 안에, 아니면 PC 알림으로 표시한다. 여러 탭을 열어도 한 번만 알린다(id).
	 * tag: 같은 대화방(msg:)의 알림은 하나로 합쳐서 마지막 메시지를 표시한다
	 */
	function show(data, title, text, url, tag, id) {
		if (isFocus()) {
			localStorage.gwShown = id;
			showToast(title, text, url, tag);
			if (data.sound) beep();
			return;
		}
		setTimeout(function() {		// 보고 있는 탭이 있으면 그 탭에서 표시한다
			lock(function() {
				if (localStorage.gwShown === id) return;
				localStorage.gwShown = id;
				if (data.sound) beep();
				if (canPcAlert()) {
					if (!isPush()) showPcAlert(title, text, url, tag);		// 푸시를 등록했으면 서버가 기기로 보낸다
				} else if (!document.hidden) showToast(title, text, url, tag);
			});
		}, 300);
	}

	function lock(func) {
		if (navigator.locks) navigator.locks.request("gwShown", func);
		else func();
	}

	function showToast(title, text, url, tag) {
		let box = fn_el("#pushBox");
		if (!box) document.body.append(box = fn_new("<div id='pushBox' class='toast-container position-fixed end-0 p-3 d-print-none'></div>"));
		const old = tag.startsWith("msg:") && Array.from(box.children).find(function(el) { return el.dataset.tag === tag; });
		if (old) {
			old.classList.add("again");
			setToast(old, title, text);
			// 표시할 시간을 다시 센다. 나타나는 중이면 아직 세기 전이고, 다시 부르면 먼저 센 시간이 남아서 일찍 닫힌다
			if (!old.classList.contains("showing")) bootstrap.Toast.getInstance(old).show();
			return;
		}
		if (box.children.length >= 4) box.firstElementChild.remove();
		const toast = fn_new("<div class='toast' role='status'><div class='d-flex'><button type='button' class='toast-body btn text-start flex-grow-1 text-truncate'></button>"
			+ "<button type='button' class='btn-close me-2 m-auto' data-bs-dismiss='toast' aria-label='" + fn_t("닫기") + "'></button></div></div>");
		toast.dataset.tag = tag;
		setToast(toast, title, text);
		fn_el(".toast-body", toast).addEventListener("click", function() {
			fn_openPush(url);
			bootstrap.Toast.getInstance(toast).hide();
		});
		toast.addEventListener("hide.bs.toast", function() {		// 사라지는 중에 온 메시지는 새로 띄운다
			delete toast.dataset.tag;
			toast.classList.remove("again");
		});
		toast.addEventListener("hidden.bs.toast", function() { toast.remove(); });
		box.append(toast);
		new bootstrap.Toast(toast, {delay: 7000}).show();
	}
	function setToast(toast, title, text) {
		const link = fn_el(".toast-body", toast);
		link.replaceChildren(fn_new("<strong></strong>", title));
		if (text) link.append(fn_new("<div class='text-truncate'></div>", text.slice(0, 100)));
	}

	function canPcAlert() {
		return !!window.Notification && Notification.permission === "granted" && localStorage.gwNotify !== "N";
	}
	function isPush() {
		return canPcAlert() && !!localStorage.gwPush && localStorage.gwPushUser === userno;
	}

	function showPcAlert(title, text, url, tag) {
		const options = {body: text.slice(0, 100), tag: tag, renotify: true, silent: true, data: {url: url}};		// 소리는 개인 설정에 따라 낸다
		fn_pushWorker().then(function(worker) {
			if (worker) return worker.showNotification(title, options);		// 모바일은 이 방법만 지원한다
			const n = pcAlerts[tag] = new Notification(title, options);
			n.onclick = function() {
				window.focus();
				fn_openPush(url);
				n.close();
			};
			n.onclose = function() { if (pcAlerts[tag] === n) delete pcAlerts[tag]; };
		}).catch(function(e) { console.error(e); });
	}

	function closePcAlert(tag) {
		if (pcAlerts[tag]) pcAlerts[tag].close();
		if (canPcAlert()) fn_pushWorker().then(function(worker) {
			if (worker) return worker.getNotifications({tag: tag}).then(function(list) { list.forEach(function(n) { n.close(); }); });
		}).catch(function() {});
	}

	// 짧은 소리. 화면을 한 번도 누르지 않았으면 브라우저가 막는다
	function beep() {
		try {
			audio = audio || new AudioContext();
			if (audio.state === "suspended") audio.resume();
			const start = audio.currentTime, gain = audio.createGain(), tone = audio.createOscillator();
			gain.gain.setValueAtTime(0.0001, start);
			gain.gain.exponentialRampToValueAtTime(0.15, start + 0.02);
			gain.gain.exponentialRampToValueAtTime(0.0001, start + 0.35);
			tone.frequency.setValueAtTime(880, start);
			tone.frequency.setValueAtTime(1175, start + 0.12);
			tone.connect(gain).connect(audio.destination);
			tone.start(start);
			tone.stop(start + 0.4);
		} catch (e) {}
	}

	/* ---------- 상단의 대화 버튼 (navigation.jsp). 작은 대화창을 열고 닫는다. 메신저 화면에서는 표시하지 않는다 */
	function isMessenger() {
		return /\/messenger$/.test(location.pathname);
	}
	function showButton() {
		if (isMessenger()) fn_closeMessenger();
		fn_show("#msgButton", !isMessenger());
	}
	if (fn_el("#msgButton")) {		// 없으면 관리자가 메신저를 끔
		fn_el("#msgButton > a").addEventListener("click", function(e) {
			e.preventDefault();
			if (fn_el("#msgPanel")) fn_closeMessenger();
			else fn_openMessenger("");
		});
		document.addEventListener("gw:module", showButton);
	}

	/* ---------- 푸시 */
	if (navigator.serviceWorker) {
		navigator.serviceWorker.addEventListener("message", function(e) { if (e.data && e.data.url) fn_openPush(e.data.url); });		// PC 알림을 누름 (sw.js)
	}
	if (localStorage.gwPush && window.isSecureContext) {
		if (localStorage.gwPushUser !== userno) fn_pushOff();		// 전에 이 PC를 쓴 사람의 등록
		else if (sessionStorage.gwPushSaved !== userno) fn_pushOn(userno).catch(function(e) { console.warn(e); });		// 로그인할 때마다 확인한다
	}

	if (fn_el("#msgButton")) showButton();
	connect();
})();

/* =============================================================== 이동 */
// 알림을 누르면 읽기 화면은 별창으로, 대화는 화면 옆에, 나머지는 그 화면으로 이동
function fn_openPush(url) {
	if (/^messenger\?/.test(url)) fn_openMessenger(url.split("?")[1]);
	else if (/Read\?/.test(url)) fn_openLayer(url);
	else fn_go(url);
}

// 저장된 알림: 읽음 처리한 뒤 이동한다
function fn_openAlert(alno, url) {
	const link = "alertRead?alno=" + alno;
	if (/Read\?/.test(url)) fn_openLayer(link);
	else fn_go(link);
	return false;
}

/**
 * 메신저를 화면 옆에 연다. 메신저 화면이면 그 화면에서 처리한다.
 * query: mrno(대화방), userno(1:1 대화), share와 title(공유). 다른 화면에서는 fn_chat과 fn_share를 사용한다 (groupware.js)
 */
function fn_openMessenger(query) {
	if (!fn_el("#msgBadge")) {
		fn_alert(fn_t("메신저를 사용할 수 없습니다."));
		return;
	}
	const params = Object.fromEntries(new URLSearchParams(query));
	let panel = fn_el("#msgPanel");
	if (/\/messenger$/.test(location.pathname) || (panel && panel.ready)) {
		if (fn_el(".layerPopup") && !panel) fn_hideLayer();
		gwPush.dispatch(Object.assign({push: "goto"}, params));
		return;
	}
	if (panel) panel.remove();
	panel = fn_new("<div id='msgPanel' class='d-print-none' role='dialog' aria-label='" + fn_t("메신저") + "'><div class='msgPanelHead'><strong><i class='far fa-comments fa-fw'></i> " + fn_t("메신저") + "</strong>"
		+ "<a href='messenger' class='ms-auto' title='" + fn_t("크게 보기") + "' aria-label='" + fn_t("크게 보기") + "'><i class='fa fa-up-right-and-down-left-from-center fa-fw'></i></a>"
		+ "<button type='button' class='btn-close' title='" + fn_t("닫기") + "' aria-label='" + fn_t("닫기") + "'></button></div><iframe class='layerFrame msgFrame' title='" + fn_t("메신저") + "'></iframe></div>");
	fn_el(".btn-close", panel).addEventListener("click", fn_closeMessenger);
	fn_el("a", panel).addEventListener("click", function(e) {
		e.preventDefault();
		const room = gwPush.room;
		fn_closeMessenger();
		fn_hideLayer();
		fn_go("messenger" + (room ? "?mrno=" + room : ""));
	});
	panel.addEventListener("focusin", function(e) { e.stopPropagation(); });		// 별창이 열려 있으면 Bootstrap이 포커스를 가져간다
	fn_el("iframe", panel).src = "messenger" + (query ? "?" + query : "");
	document.body.append(panel);
}

function fn_closeMessenger() {
	const panel = fn_el("#msgPanel");
	if (!panel) return;
	panel.remove();		// iframe의 화면도 함께 해제된다
	gwPush.room = null;
}

/* =============================================================== PC 알림과 푸시 */
// 서비스 워커. 사용할 수 없으면 null
function fn_pushWorker() {
	if (!navigator.serviceWorker || !window.isSecureContext) return Promise.resolve(null);
	return navigator.serviceWorker.getRegistration().then(function(worker) {
		return worker && worker.active ? worker : null;
	});
}

// 이 브라우저를 등록한다. 화면을 닫아도 알림을 받는다
function fn_pushOn(userno) {
	if (!navigator.serviceWorker || !window.PushManager) return Promise.reject(new Error("push"));
	const call = function(url, data) {		// 화면을 이동해도 계속한다
		return fetch(url, {method: data ? "POST" : "GET", body: data && new URLSearchParams(data), headers: {"X-Requested-With": "XMLHttpRequest"}}).then(function(response) {
			if (!response.ok) throw new Error(url + ": " + response.status);
			return response.json();
		});
	};
	const toBytes = function(str) {
		return Uint8Array.from(atob(str.replace(/-/g, "+").replace(/_/g, "/")), function(c) { return c.charCodeAt(0); });
	};
	return navigator.serviceWorker.register("sw.js").then(function() {
		return Promise.all([navigator.serviceWorker.ready, call("pushKey")]);
	}).then(function(result) {
		const manager = result[0].pushManager, key = toBytes(result[1].key);
		return manager.getSubscription().then(function(sub) {
			const old = sub && new Uint8Array(sub.options.applicationServerKey || []);
			if (sub && old.length === key.length && old.every(function(b, i) { return b === key[i]; })) return sub;
			return Promise.resolve(sub && sub.unsubscribe()).then(function() { return manager.subscribe({userVisibleOnly: true, applicationServerKey: key}); });		// 서버 키가 바뀐 경우
		});
	}).then(function(sub) {
		const json = sub.toJSON();
		return call("pushSubSave", {psurl: json.endpoint, pskey: json.keys.p256dh, psauth: json.keys.auth});
	}).then(function(result) {
		localStorage.gwPush = result.pshash;
		localStorage.gwPushUser = userno;
		sessionStorage.gwPushSaved = userno;
	}).catch(function(e) {
		localStorage.removeItem("gwPush");		// 화면이 열려 있을 때의 알림만 사용한다
		throw e;
	});
}

function fn_pushOff() {
	const pshash = localStorage.gwPush;
	localStorage.removeItem("gwPush");
	localStorage.removeItem("gwPushUser");
	sessionStorage.removeItem("gwPushSaved");
	if (pshash) fetch("pushSubDelete", {method: "POST", body: new URLSearchParams({pshash: pshash}), headers: {"X-Requested-With": "XMLHttpRequest"}}).catch(function() {});
	return fn_pushWorker().then(function(worker) { return worker && worker.pushManager && worker.pushManager.getSubscription(); }).then(function(sub) {
		if (sub) return sub.unsubscribe();
	}).catch(function() {});
}

// PC 알림 켜기/끄기
function fn_togglePcAlert() {
	if (!window.Notification || !window.isSecureContext) {
		fn_alert(fn_t("이 브라우저나 주소(http)에서는 PC 알림을 사용할 수 없습니다."));
		return;
	}
	if (Notification.permission === "granted" && localStorage.gwNotify !== "N") {
		localStorage.gwNotify = "N";
		fn_pushOff();
		fn_alert(fn_t("PC 알림을 껐습니다."));
		return;
	}
	Notification.requestPermission().then(function(result) {
		if (result !== "granted") {
			fn_alert(fn_t("브라우저 설정에서 이 사이트의 알림을 허용해 주세요."));
			return;
		}
		localStorage.gwNotify = "Y";
		return fn_pushOn(gwPush.userno).then(function() {
			fn_alert(fn_t("PC 알림을 켰습니다. 그룹웨어를 닫아도 이 기기에서 알림을 받습니다."));
		}, function() {
			fn_alert(fn_t("PC 알림을 켰습니다. 그룹웨어가 열려 있고 다른 창을 보고 있을 때 표시됩니다."));
		});
	});
}
