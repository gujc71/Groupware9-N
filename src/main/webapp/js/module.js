/**
 * 상단과 왼쪽 메뉴는 그대로 두고 본문(모듈)만 바꾼다. head.jspf에서 groupware.js 다음에 불러온다.
 * 본문: navigation.jsp의 #moduleStart 다음부터 끝까지. #page-wrapper와 화면별 모달이 들어 있다.
 *
 * 같은 문서를 계속 사용하므로 본문을 떠날 때 해제하지 않은 것은 계속 메모리에 남는다. 화면을 만들 때 지킬 것:
 * - document, window처럼 본문 밖에 붙이는 이벤트는 addEventListener 대신 fn_on()
 * - 반복 실행은 setInterval 대신 fn_interval()
 * - 그 밖에 정리할 것(observer 등)은 fn_onLeave()에 등록
 * 트리, Bootstrap 모달, 화면별 전역 변수와 함수는 자동으로 해제한다. 본문 안의 요소에 붙인 이벤트는 요소와 함께 없어진다.
 */
var leaveFuncs = [];				// 본문을 떠날 때 실행할 함수
var moduleNames = new Set();		// 본문의 스크립트가 만든 전역 이름
var moduleFiles = null;				// 불러온 JS. 경로 -> 전체 주소(버전 포함)
var moduleUrl = null;				// 표시하고 있는 본문의 주소 (# 제외)
var moduleRequest = null;			// 진행 중인 요청 (AbortController)

/* ---------- 해제 */
// 본문을 떠날 때 실행할 함수를 등록
function fn_onLeave(func) {
	leaveFuncs.push(func);
}

// 본문을 떠나면 없어지는 이벤트
function fn_on(target, type, func) {
	target.addEventListener(type, func);
	fn_onLeave(function() { target.removeEventListener(type, func); });
}

// 본문을 떠나면 멈추는 반복 실행
function fn_interval(func, delay) {
	const timer = setInterval(func, delay);
	fn_onLeave(function() { clearInterval(timer); });
	return timer;
}

// root 안의 트리, Bootstrap 객체를 해제. 이들은 요소를 지워도 라이브러리가 참조를 가지고 있어서 남는다
function fn_release(root, self) {
	if (root.nodeType !== 1) return;
	const selector = ".orgTree, .modal, .collapse, .toast, [data-bs-toggle]";
	const list = fn_els(selector, root);
	if (self && root.matches(selector)) list.push(root);
	list.forEach(function(el) {
		try {
			["Modal", "Dropdown", "Collapse", "Tab", "Toast", "Tooltip", "Popover"].forEach(function(name) {
				const item = bootstrap[name].getInstance(el);
				if (item) item.dispose();
			});
			if (el.tree) {
				const tree = el.tree;
				el.tree = null;
				// document에 붙인 드래그 이벤트. Wunderbaum 0.15의 destroy()가 해제하지 않는다
				if (tree.extensions.grid && tree.extensions.grid.observer) tree.extensions.grid.observer.disconnect();
				tree.destroy();
			}
		} catch (e) {
			console.error(e);
		}
	});
}

// 스크립트가 만드는 전역 이름을 기록. 첫 칸에서 시작하는 function과 var만 전역으로 본다
function fn_addNames(code) {
	Array.from(code.matchAll(/^(?:async function|function|var)\s+([\w$]+)/gm)).forEach(function(match) { moduleNames.add(match[1]); });
}

// 실행할 스크립트인지 (템플릿 제외)
function fn_isScript(el) {
	return !el.type || /javascript|module/.test(el.type);
}

// 화면에 넣은 스크립트를 실행. 새로 만든 script만 실행된다
function fn_runScript(old, parent) {
	const script = document.createElement("script");
	Array.from(old.attributes).forEach(function(attr) { script.setAttribute(attr.name, attr.value); });
	script.nonce = old.nonce;		// 속성의 값은 문서에 넣을 때 브라우저가 비운다
	script.textContent = old.textContent;
	if (!parent) old.replaceWith(script);
	else {
		parent.append(script);
		script.remove();
	}
}

// 본문에 해당하는 노드. 알림, 별창, 떠 있는 메신저는 본문이 바뀌어도 유지한다
function fn_moduleNodes(doc) {
	const nodes = [];
	const addNext = function(node) {
		while ((node = node.nextSibling)) {
			if (node.nodeType !== 1 || !node.matches("#pushBox, #pushState, #msgPanel, #alertBox, .layerPopup, .modal-backdrop")) nodes.push(node);
		}
	};
	addNext(doc.getElementById("moduleStart"));
	addNext(doc.getElementById("wrapper"));
	return nodes;
}

// 지금 본문을 해제하고 지운다
function fn_leaveModule() {
	moduleNo++;		// 이 본문에서 요청한 Ajax의 결과를 버린다 (fn_ajax)
	leaveFuncs.splice(0).forEach(function(func) {
		try {
			func();
		} catch (e) {
			console.error(e);
		}
	});

	let layer = fn_el(".layerPopup");
	if (layer && !layer.closing) {		// 뒤로 가기 등. 닫히는 중이면 스스로 없어진다
		layer.closing = true;
		bootstrap.Modal.getInstance(layer).dispose();
		layer.remove();
		layer = null;
	}

	const nodes = fn_moduleNodes(document);
	// 주소로 바로 연 첫 화면의 스크립트는 브라우저가 실행했으므로 여기서 이름을 찾는다
	fn_els("script", document.head).concat(nodes.flatMap(function(node) { return node.nodeType === 1 ? fn_els("script", node) : []; }))
		.forEach(function(el) { if (fn_isScript(el)) fn_addNames(el.textContent); });
	fn_els("script:not([src])", document.head).forEach(function(el) { el.remove(); });
	nodes.forEach(function(node) {
		fn_release(node, true);
		node.remove();
	});
	fn_els(".askBox").forEach(function(dialog) { dialog.close(); });
	window.onload = null;
	moduleNames.forEach(function(name) { window[name] = undefined; });
	moduleNames.clear();

	if (!layer) {		// 모달이 열린 채로 떠난 경우 배경과 스크롤 잠금을 되돌린다
		fn_els(".modal-backdrop").forEach(function(el) { el.remove(); });
		document.body.classList.remove("modal-open");
		["overflow", "padding-right"].forEach(function(name) {
			document.body.style.removeProperty(name);
			document.body.removeAttribute("data-bs-" + name);
		});
	}
}

/* ---------- 이동 */
// 본문만 바꿀 수 있는 주소인지. 로그인, 다운로드, 언어 변경 등은 전체 화면으로 이동한다
function fn_canGo(url) {
	const folder = function(path) { return path.replace(/[^/]*$/, ""); };
	return !fn_isLayer() && !!fn_el("#moduleStart") && url.origin === location.origin && folder(url.pathname) === folder(location.pathname)
		&& !/(Logout|Login|Process|Excel\w*|Download|Print|Feed|Callback)$/i.test(url.pathname) && !url.searchParams.has("lang")
		&& !fn_hasEditor(document);		// 에디터는 문서 전체에 이벤트를 붙이므로 전체 화면으로 이동해서 해제한다
}

function fn_hasEditor(doc) {
	return !!fn_el("script[src*='lexical']", doc);
}

/**
 * 화면 이동. 본문만 바꾸고, 바꿀 수 없는 화면이면 전체 화면으로 이동한다. location.href 대신 사용한다.
 * options.refresh: 현재 화면 갱신. 방문 기록을 추가하지 않고 스크롤을 유지한다
 * options.state: 뒤로/앞으로 가기로 이동한 기록의 상태
 */
function fn_go(url, options) {
	options = options || {};
	url = new URL(url, location.href);
	const isPop = "state" in options;
	const goFull = function(target) {
		if (target.href === location.href) location.reload();
		else if (isPop || options.refresh) location.replace(target);
		else location.href = target;
	};
	if (moduleRequest) moduleRequest.abort();
	if (!fn_canGo(url)) {
		goFull(url);
		return;
	}

	const request = moduleRequest = new AbortController();
	document.body.classList.add("moduleLoading");
	fetch(url, {cache: "no-store", signal: request.signal, headers: {"X-Requested-With": "XMLHttpRequest", "X-Nonce": pageNonce}}).then(function(response) {
		if (response.status === 401) {		// 로그인 만료 (SecurityConfig)
			location.href = "memberLogin";
			return;
		}
		let target = url;
		if (response.redirected) {
			target = new URL(response.url);
			target.hash = url.hash;
		}
		if (!response.ok || !/text\/html/.test(response.headers.get("Content-Type")) || response.headers.has("Content-Disposition")) {
			request.abort();		// 받지 않은 내용을 버린다
			goFull(url);
			return;
		}
		return response.text().then(function(html) {
			const doc = new DOMParser().parseFromString(html, "text/html");
			if (!fn_canShow(doc)) {
				goFull(target);
				return;
			}
			return fn_loadFiles(doc).then(function() {
				if (!request.signal.aborted) fn_showModule(doc, target, options);
			});
		});
	}).catch(function(error) {
		if (request.signal.aborted) return;		// 다른 화면으로 이동
		console.error(error);
		goFull(url);
	}).then(function() {
		if (moduleRequest !== request) return;
		moduleRequest = null;
		document.body.classList.remove("moduleLoading");
	});
}

// 메뉴의 구성. 권한, 사용자, 게시판이 바뀌었는지 비교한다
function fn_menuText(doc) {
	return fn_els("#side-menu a, .dropdown-user a", doc).map(function(link) {
		const text = Array.from(link.childNodes).filter(function(node) { return node.nodeType === 3; }).map(function(node) { return node.data.trim(); });
		return link.getAttribute("href") + text.join("");
	}).join("\n");
}

// 화면 설정(테마, 로고, 이름). 관리자가 바꾸면 다음에 이동할 때 전체 화면을 다시 불러와서 적용한다
function fn_uiText(doc) {
	return ["#uiTheme", ".navbar-brand"].map(function(selector) {
		const el = fn_el(selector, doc);
		return el ? el.innerHTML : "";
	}).join("\n");
}

// 화면에 필요한 JS와 CSS. 경로 -> 전체 주소
function fn_fileMap(doc, selector, name) {
	const map = new Map();
	fn_els(selector, doc).forEach(function(el) {
		const url = new URL(el.getAttribute(name), location.href);
		map.set(url.pathname, url.href);
	});
	return map;
}

// 받은 화면의 본문만 표시할 수 있는지. 메뉴나 JS/CSS의 버전이 바뀌었으면 전체 화면을 다시 불러온다
function fn_canShow(doc) {
	if (!doc.getElementById("moduleStart") || fn_hasEditor(doc) || fn_menuText(doc) !== fn_menuText(document) || fn_uiText(doc) !== fn_uiText(document)) return false;
	if (!moduleFiles) moduleFiles = fn_fileMap(document, "script[src]", "src");
	const isSame = function(files, loaded) {
		return Array.from(files).every(function(file) { return !loaded.has(file[0]) || loaded.get(file[0]) === file[1]; });
	};
	const css = "link[rel=stylesheet]";
	return isSame(fn_fileMap(doc, "script[src]", "src"), moduleFiles) && isSame(fn_fileMap(doc, css, "href"), fn_fileMap(document, css, "href"));
}

// 아직 불러오지 않은 CSS와 JS를 불러온다. JS는 순서대로 한 번만 불러오고 계속 사용한다
function fn_loadFiles(doc) {
	const load = function(el) {
		return new Promise(function(resolve, reject) {
			el.onload = resolve;
			el.onerror = function() { reject(new Error(el.src || el.href)); };
			document.head.append(el);
		});
	};
	const css = fn_fileMap(document, "link[rel=stylesheet]", "href"), jobs = [];
	let scripts = Promise.resolve();
	fn_fileMap(doc, "link[rel=stylesheet]", "href").forEach(function(href, path) {
		if (css.has(path)) return;
		const link = document.createElement("link");
		link.rel = "stylesheet";
		link.href = href;
		jobs.push(load(link));
	});
	fn_fileMap(doc, "script[src]", "src").forEach(function(src, path) {
		scripts = scripts.then(function() {
			if (moduleFiles.has(path)) return;
			const script = document.createElement("script");
			script.src = src;
			return load(script).then(function() { moduleFiles.set(path, src); });
		});
	});
	return Promise.all(jobs.concat(scripts));
}

// 본문을 바꾼다. 받은 문서(doc)는 보관하지 않는다. 뒤로 가기는 서버에서 다시 받는다
function fn_showModule(doc, url, options) {
	const isPop = "state" in options;
	let top = window.scrollY;
	fn_leaveModule();

	// 필요 없는 화면별 CSS 제거
	const css = fn_fileMap(doc, "link[rel=stylesheet]", "href");
	fn_els("link[rel=stylesheet]:not([data-keep])", document.head).forEach(function(link) {
		if (!css.has(new URL(link.href).pathname)) link.remove();
	});

	if (!isPop && !options.refresh && url.href !== location.href) {
		fn_saveScroll(top);
		history.pushState({from: moduleUrl}, "", url);		// from: 이전 화면 (fn_goList)
		top = 0;
	} else {
		if (url.href !== location.href) history.replaceState(history.state, "", url);
		if (!options.refresh) top = isPop && options.state && options.state.y || 0;
	}
	moduleUrl = url.pathname + url.search;

	// 본문 표시. 스크립트는 넣은 뒤에 차례로 실행한다
	const scripts = [], wrapper = fn_el("#wrapper"), source = doc.getElementById("wrapper"), after = document.createDocumentFragment();
	fn_moduleNodes(doc).forEach(function(node) {
		const isInner = node.parentNode === source;
		node = document.adoptNode(node);
		if (node.nodeType === 1) {
			const list = fn_els("script", node);
			if (node.matches("script")) list.push(node);
			list.filter(fn_isScript).forEach(function(el) {
				if (el.src) el.remove();		// fn_loadFiles에서 불러왔다
				else scripts.push(el);
			});
			if (node.matches("script[src]")) return;
		}
		(isInner ? wrapper : after).append(node);
	});
	wrapper.after(after);
	document.title = doc.title;
	fn_updateMenu(doc, options);

	fn_els("script:not([src])", doc.head).filter(fn_isScript).forEach(function(el) {
		fn_addNames(el.textContent);
		fn_runScript(el, document.head);
	});
	scripts.forEach(function(el) {
		fn_addNames(el.textContent);
		fn_runScript(el);
	});
	if (window.onload) {		// load 이벤트는 다시 발생하지 않는다
		const onload = window.onload;
		window.onload = null;
		onload.call(window);
	}
	window.scrollTo({top: top, behavior: "instant"});		// Bootstrap의 부드러운 스크롤을 쓰지 않는다
	document.dispatchEvent(new Event("gw:module"));		// notify.js
}

// 메뉴의 배지와 현재 화면 표시를 갱신
function fn_updateMenu(doc, options) {
	fn_els("[data-badge]").forEach(function(el) {
		const badge = fn_el("[data-badge='" + el.dataset.badge + "']", doc);
		if (!badge) return;
		el.textContent = badge.textContent;
		el.style.display = badge.style.display;
	});
	fn_activeMenu();
	if (options.refresh) return;
	const menu = fn_el("#sidebar-nav");		// 좁은 화면에서 펼친 메뉴
	if (menu.classList.contains("show")) bootstrap.Collapse.getOrCreateInstance(menu, {toggle: false}).hide();
}

/* ---------- 목록의 검색과 페이지 이동 */
// 폼이 목록을 조회하는 것이면 조건을 붙인 주소를, 아니면(저장 등) null을 반환
function fn_formUrl(form) {
	const url = new URL(form.getAttribute("action") || location.href, location.href);
	if (!/(List|memberSearch)$/.test(url.pathname)) return null;
	// 주소와 폼에 같은 조건이 있으면 값이 중복되므로 폼의 값만 사용. 선택하지 않은 체크박스도 주소에서 없앤다
	const query = url.searchParams;
	query.delete("page");
	Array.from(form.elements).forEach(function(el) { if (el.name) query.delete(el.name); });
	new FormData(form).forEach(function(value, name) {
		if (typeof value === "string" && (name !== "page" || value)) query.append(name, value);
	});
	url.hash = "";
	return url;
}

/* ---------- 방문 기록 */
// 읽기 화면에서 목록으로. 그 목록에서 왔으면 검색 조건과 페이지를 유지한다
function fn_goList(url) {
	const from = history.state && history.state.from;
	fn_go(from && new URL(from, location.href).pathname === new URL(url, location.href).pathname ? from : url);
}

// 뒤로 가기로 돌아왔을 때 보던 위치. 화면의 내용은 저장하지 않는다
function fn_saveScroll(top) {
	if (location.pathname + location.search === moduleUrl) history.replaceState(Object.assign({}, history.state, {y: top}), "");
}

fn_ready(function() {
	if (fn_isLayer() || !fn_el("#moduleStart")) return;
	moduleUrl = location.pathname + location.search;

	document.addEventListener("click", function(event) {
		if (event.defaultPrevented || event.button || event.ctrlKey || event.shiftKey || event.altKey || event.metaKey) return;
		const link = event.target.closest("a[href]");
		if (!link || link.hasAttribute("download") || (link.target && link.target !== "_self") || /^(#|javascript:)/.test(link.getAttribute("href"))) return;
		const url = new URL(link.href);
		if ((url.hash && url.pathname + url.search === moduleUrl) || !fn_canGo(url)) return;
		event.preventDefault();
		fn_go(url);
	});

	document.addEventListener("submit", function(event) {
		if (event.defaultPrevented) return;
		const url = fn_formUrl(event.target);
		if (!url || !fn_canGo(url)) return;
		event.preventDefault();
		fn_go(url);
	});

	window.addEventListener("popstate", function(event) {
		if (location.pathname + location.search !== moduleUrl) fn_go(location.href, {state: event.state});
		else if (moduleRequest) moduleRequest.abort();		// 이동하는 중에 원래 화면으로 돌아온 경우
	});

	history.scrollRestoration = "manual";
	const restore = function() { if (history.state && history.state.y) window.scrollTo({top: history.state.y, behavior: "instant"}); };
	if (document.readyState === "complete") restore();
	else window.addEventListener("load", restore, {once: true});
	let timer;
	window.addEventListener("scroll", function() {
		clearTimeout(timer);
		timer = setTimeout(function() { fn_saveScroll(window.scrollY); }, 150);
	}, {passive: true});
});
