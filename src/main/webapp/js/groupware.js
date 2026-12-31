var pageNonce = document.currentScript.nonce;		// 이 문서에서 스크립트를 실행할 때 쓰는 번호 (CspFilter)

/* ---------- 화면의 이벤트
 * onclick 속성은 CSP가 막으므로 data-onclick="fn_name('글자', 1, true, this, this.value, event); return false"처럼 쓴다.
 * 전역 함수 하나만 부를 수 있고 인자는 값과 this, event의 속성만 된다. 식이 필요하면 함수를 만든다.
 * 함수가 false를 반환하거나 뒤에 return false를 붙이면 기본 동작(링크 이동, 폼 전송)을 막는다.
 * data-onenter: 입력칸에서 Enter를 눌렀을 때. data-fallback: 그림을 불러오지 못했을 때 대신 표시할 그림
 * 나중에 생긴 요소에서도 동작하도록 document에서 받는다. 다른 이벤트보다 먼저 실행하도록 이 파일의 맨 앞에 둔다.
 */
function fn_parseHandler(code) {
	const match = /^(?:return )?([\w$]+)\((.*)\)(; ?return false)?$/s.exec(code.trim());
	if (!match) return null;
	const args = [];
	let rest = match[2].trim(), item;
	while (rest) {
		item = /^(?:'((?:[^'\\]|\\.)*)'|(-?\d+)|(true|false|null)|(this|event)((?:\.\w+)*))\s*(?:,\s*|$)/s.exec(rest);
		if (!item) return null;
		if (item[1] != null) args.push({value: item[1].replace(/\\(.)/gs, "$1")});
		else if (item[2]) args.push({value: Number(item[2])});
		else if (item[3]) args.push({value: {"true": true, "false": false, "null": null}[item[3]]});
		else args.push({from: item[4], names: item[5].split(".").slice(1)});
		rest = rest.slice(item[0].length);
	}
	return {name: match[1], args: args, prevent: !!match[3]};
}

function fn_runHandler(code, el, event) {
	if (/^return (true|false)$/.test(code)) return code === "return true";
	const handler = fn_parseHandler(code);
	if (!handler || typeof window[handler.name] !== "function") throw new Error("실행할 수 없는 이벤트: " + code);
	const result = window[handler.name].apply(el, handler.args.map(function(arg) {
		return arg.from ? arg.names.reduce(function(value, name) { return value[name]; }, arg.from === "this" ? el : event) : arg.value;
	}));
	return handler.prevent ? false : result;
}

["click", "change", "input", "submit", "keydown", "mouseover", "mouseout"].forEach(function(type) {
	document.addEventListener(type, function(event) {
		event.composedPath().some(function(el) {
			if (!el.dataset) return false;
			[el.dataset["on" + type], type === "keydown" && event.key === "Enter" && !event.isComposing && el.dataset.onenter].forEach(function(code) {
				if (code && fn_runHandler(code, el, event) === false) event.preventDefault();
			});
			return event.cancelBubble;
		});
	});
});
// 위로 전달되지 않는 이벤트라 내려갈 때 받는다
document.addEventListener("load", function(event) {
	const data = event.target.dataset;
	if (data && data.onload) fn_runHandler(data.onload, event.target, event);
}, true);
document.addEventListener("error", function(event) {
	const src = event.target.dataset && event.target.dataset.fallback;
	if (src && event.target.getAttribute("src") !== src) event.target.src = src;
}, true);

/* ---------- 언어. 한국어 문구가 그대로 키이고 영어는 lang_en.js(영어로 볼 때만 head.jspf가 불러온다)에 있다. 없으면 한국어로 표시한다 */
// %s에 값을 넣는다. 영어에서 순서가 다르면 %2$s처럼 번호를 붙인다. 같은 글자의 뜻이 여럿이면 "요일|일"처럼 앞에 구분을 붙인다. 서버의 Lang.java와 같다
function fn_t(text) {
	const args = arguments, dict = window.langText;
	let no = 0;
	const ret = dict && Object.hasOwn(dict, text) ? dict[text] : text.slice(text.indexOf("|") + 1);
	return args.length < 2 ? ret : ret.replace(/%(?:(\d)\$)?s/g, function(all, inx) { return args[inx || ++no]; });
}

// 서버가 저장했거나 보낸 한국어 문장을 번역한다. 사전의 "%s님이 나갔습니다."처럼 값이 들어간 문장도 찾는다. ": %s"로 끝나는 값은 제목 같은 사용자의 글이므로 그대로 둔다
var langRules = null;
function fn_tr(text) {
	const dict = window.langText;
	if (!dict || !text || !/[가-힣]/.test(text)) return text;
	if (Object.hasOwn(dict, text)) return dict[text];
	if (text.includes("\n")) return text.split("\n").map(fn_tr).join("\n");
	if (!langRules) {
		langRules = Object.keys(dict).filter(function(key) { return key.includes("%s") && !key.includes("|"); }).sort(function(a, b) { return b.replaceAll("%s", "").length - a.replaceAll("%s", "").length; })
			.map(function(key) { return [key, new RegExp("^" + key.split("%s").map(function(part) { return part.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"); }).join("([\\s\\S]+?)") + "$")]; });
	}
	for (const [key, regex] of langRules) {
		const match = regex.exec(text);
		if (match) return fn_t.apply(null, [key].concat(match.slice(1).map(function(value, inx, all) { return inx === all.length - 1 && /[:\]] %s$/.test(key) ? value : fn_tr(value); })));
	}
	return text;
}

/* ---------- 안내와 확인. 브라우저의 alert, confirm, prompt 대신 사용한다 */
// 별창과 메신저 창은 닫혀도 안내가 남도록 바깥 화면에 표시한다
function fn_mainWindow() {
	return window.frameElement && parent.fn_alert ? parent.fn_mainWindow() : window;
}

/**
 * 화면 위쪽에 안내를 표시한다. 기다리지 않고 다음을 실행하며, 다른 화면으로 이동해도 남은 시간 동안 표시한다.
 * stay: true면 닫을 때까지 표시
 */
function fn_alert(msg, stay) {
	const main = fn_mainWindow();
	if (main !== window) {
		main.fn_alert(msg, stay);
		return;
	}
	msg = String(msg);
	fn_showAlert(msg, stay ? null : Date.now() + Math.min(Math.max(msg.length * 100, 4000), 15000));
}

var shownAlerts = new Map();		// 표시 중인 안내. 글자 -> 끝나는 시각 (null이면 닫을 때까지)
function fn_showAlert(msg, until) {
	const box = fn_el("#alertBox") || fn_new("<div id='alertBox'></div>");
	let timer;
	if (!box.isConnected) document.body.append(box);
	const item = fn_new("<div class='alertItem' role='alert'><span></span><button type='button' class='btn-close' aria-label='" + fn_t("닫기") + "'></button></div>");
	fn_el("span", item).textContent = msg;
	const save = function() { sessionStorage.gwAlerts = JSON.stringify(Array.from(shownAlerts)); };
	const close = function() {
		clearTimeout(timer);
		item.remove();
		if (shownAlerts.get(msg) === until) shownAlerts.delete(msg);
		save();
	};
	const start = function(delay) { if (until) timer = setTimeout(close, delay); };
	fn_els(".alertItem", box).forEach(function(old) { if (old.textContent === msg) old.remove(); });		// 같은 안내는 하나만
	fn_el("button", item).addEventListener("click", close);
	item.addEventListener("mouseenter", function() { clearTimeout(timer); });		// 읽는 동안에는 없애지 않는다
	item.addEventListener("mouseleave", function() { start(2000); });
	shownAlerts.set(msg, until);
	save();
	box.append(item);
	start(until - Date.now());
}

// 이전 화면에서 표시하던 안내. 뒤로 가기로 저장된 화면이 다시 나올 때도 확인한다. common/message.jsp도 gwAlerts에 넣는다
window.addEventListener("pageshow", function() {
	if (window.frameElement || !sessionStorage.gwAlerts) return;
	JSON.parse(sessionStorage.gwAlerts).forEach(function(item) {
		if (!shownAlerts.has(item[0]) && (!item[1] || item[1] > Date.now())) fn_showAlert(item[0], item[1]);
	});
});

// 확인을 누르면 true. 사용: if (!await fn_confirm("삭제하시겠습니까?")) return;
function fn_confirm(msg) {
	return fn_ask(msg).then(function(result) { return result !== null; });
}

// 입력한 글자. 취소하면 null
function fn_prompt(msg, value) {
	return fn_ask(msg, value || "");
}

function fn_ask(msg, value) {
	const main = fn_mainWindow();
	if (main !== window) return main.fn_ask(msg, value);
	return new Promise(function(resolve) {
		const dialog = fn_new("<dialog class='askBox' aria-labelledby='askText'><form method='dialog'><p id='askText'></p><input type='text' class='form-control mb-3' aria-labelledby='askText'>"
			+ "<div class='text-end'><button type='button' class='btn btn-light'>" + fn_t("취소") + "</button> <button type='submit' class='btn btn-primary'>" + fn_t("확인") + "</button></div></form></dialog>");
		const input = fn_el("input", dialog), before = document.activeElement, isInput = value !== undefined;
		fn_el("p", dialog).textContent = msg;
		if (isInput) input.value = value;
		else input.remove();
		fn_el("button[type=button]", dialog).addEventListener("click", function() { dialog.close(); });
		fn_el("form", dialog).addEventListener("submit", function(event) {
			event.preventDefault();
			dialog.close("ok");
		});
		dialog.addEventListener("keydown", function(event) { event.stopPropagation(); });		// Esc로 뒤의 모달이 닫히지 않도록
		dialog.addEventListener("close", function() {
			dialog.remove();
			if (before && before.isConnected) before.focus();
			resolve(dialog.returnValue === "ok" ? input.value : null);
		});
		document.body.append(dialog);
		dialog.showModal();
		if (isInput) input.select();
		else fn_el("button[type=submit]", dialog).focus();
	});
}

/* ---------- DOM 도우미. selector 대신 요소를 넘겨도 된다 */
// 첫 번째 요소. 없으면 null
function fn_el(selector, root) {
	return typeof selector === "string" ? (root || document).querySelector(selector) : selector;
}

// 모든 요소의 배열
function fn_els(selector, root) {
	return typeof selector === "string" ? Array.from((root || document).querySelectorAll(selector)) : [selector];
}

var moduleNo = 0;		// 본문이 바뀔 때마다 늘어난다 (module.js)

// 화면이 준비되면 실행. 이미 준비된 화면(Ajax로 받은 내용)에서는 바로 다음에 실행한다
function fn_ready(func) {
	if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", function() { func(); });
	else {
		const no = moduleNo;
		setTimeout(function() { if (no === moduleNo) func(); });
	}
}

// 입력값 지정. null은 빈 값
function fn_val(selector, value) {
	fn_els(selector).forEach(function(el) { el.value = value == null ? "" : value; });
}

// 보이기/숨기기. CSS에서 숨긴 요소는 block으로 표시한다
function fn_show(selector, visible) {
	fn_els(selector).forEach(function(el) {
		el.style.display = visible ? "" : "none";
		if (visible && getComputedStyle(el).display === "none") el.style.display = "block";
	});
}

// 서버에서 받은 HTML을 표시. innerHTML과 달리 포함된 스크립트도 실행한다
function fn_html(selector, html) {
	fn_els(selector).forEach(function(el) {
		fn_release(el);		// 전에 표시한 트리 등
		el.innerHTML = html;
		fn_els("script", el).filter(fn_isScript).forEach(function(old) {
			if (!el.closest(".topbar")) fn_addNames(old.textContent);
			fn_runScript(old);
		});
	});
}

// 목록의 체크박스를 모두 선택하거나 해제
function fn_checkRows(all, name) {
	fn_els("input[name=" + name + "]").forEach(function(el) { el.checked = all.checked; });
}

// 고른 값을 붙인 주소(data-url)로 이동. 날짜를 지운 경우는 이동하지 않는다
function fn_goValue(el) {
	if (el.value || el.tagName === "SELECT") fn_go(el.dataset.url + encodeURIComponent(el.value));
}

function fn_selectText(input) {
	input.select();
}

// 글자 복사. 클립보드 API는 https와 localhost에서만 쓸 수 있어서 http로 접속하면 예전 방식으로 복사한다
function fn_copyText(text) {
	if (navigator.clipboard) return navigator.clipboard.writeText(text);
	const area = fn_new("<textarea style='position:fixed; opacity:0'></textarea>");
	area.value = text;
	document.body.append(area);
	area.select();
	document.execCommand("copy");
	area.remove();
	return Promise.resolve();
}

function fn_copy(selector) {
	fn_copyText(fn_el(selector).value).then(function() { fn_alert(fn_t("복사했습니다.")); });
}

// 요소 생성. html에는 고정된 태그만 쓰고, 사용자가 입력한 값은 text로 넘긴다
function fn_new(html, text) {
	const template = document.createElement("template");
	template.innerHTML = html.trim();
	const el = document.importNode(template.content, true).firstElementChild;
	if (text != null) el.textContent = text;
	return el;
}

// 선택 목록에 항목 추가
function fn_addOption(select, value, text) {
	select.add(new Option(text, value));
}

// Bootstrap 모달 열기/닫기
function fn_modal(selector, visible) {
	const modal = bootstrap.Modal.getOrCreateInstance(fn_el(selector));
	if (visible) modal.show();
	else modal.hide();
}

// 라디오 버튼의 선택한 값. value를 넘기면 그 값을 선택한다
function fn_radio(name, value) {
	const radios = fn_els("input[type=radio][name=" + name + "]");
	if (arguments.length > 1) radios.forEach(function(el) { if (el.value === String(value)) el.checked = true; });
	const checked = radios.find(function(el) { return el.checked; });
	return checked ? checked.value : undefined;
}

// 폼 전송. form.submit()과 달리 submit 이벤트가 발생하므로 저장하기 전의 로그인 확인이 동작한다
function fn_submit(selector) {
	const form = fn_el(selector);
	if (form.dispatchEvent(new Event("submit", {bubbles: true, cancelable: true}))) HTMLFormElement.prototype.submit.call(form);
}

function checkInputValue(id, msg){
	const el = fn_el(id);
	if (!el || el.value.trim() == "") {
		fn_alert(fn_t("%s을(를) 입력해주세요.", msg));
		if (el) el.focus();
		return false;
	}
	return true;
}

async function fn_moveToURL(url, msg){
	if (msg) {
		if (!await fn_confirm(fn_t("%s 하시겠습니까??", msg))) return;
	}
	fn_go(url);
}

// 삭제, 회수처럼 자료를 바꾸는 요청. data: 추가로 보낼 값
async function fn_postToURL(url, msg, data){
	if (msg) {
		if (!await fn_confirm(fn_t("%s 하시겠습니까??", msg))) return;
	}
	const form = fn_new("<form method='post'></form>");
	form.setAttribute("action", url.split("?")[0]);
	const addField = function(value, name) {
		const input = fn_new("<input type='hidden'>");
		input.name = name;
		input.value = value;
		form.append(input);
	};
	new URLSearchParams(url.split("?")[1] || "").forEach(addField);
	Object.keys(data || {}).forEach(function(name) { addField(data[name], name); });
	if (fn_isLayer()) window.frameElement.dirty = true;		// 별창을 닫을 때 원래 화면을 갱신
	document.body.append(form);
	HTMLFormElement.prototype.submit.call(form);
}

// 인쇄용 화면을 보이지 않는 iframe으로 불러와서 인쇄한다
function fn_print(url){
	const old = fn_el("#printFrame");
	if (old) old.remove();
	const frame = fn_new("<iframe id='printFrame' title='" + fn_t("인쇄") + "' style='position:fixed; right:0; bottom:0; width:0; height:0; border:0'></iframe>");
	frame.addEventListener("load", function() {
		frame.contentWindow.focus();
		frame.contentWindow.print();
	});
	frame.src = url;
	document.body.append(frame);
}

async function fn_moveToURLbyForm(formid, url, msg){
	if (msg) {
		if (!await fn_confirm(fn_t("%s 하시겠습니까??", msg))) return;
	}
	const form = document.getElementById(formid);
	form.method="post";		// 목록의 검색 폼(get)이어도 자료를 바꾸는 주소는 POST만 받는다
	form.action=url;
	form.submit();
}

/**
 * 서버에 요청하고 결과를 Promise로 반환 (fetch). 결과가 JSON이면 객체로, 아니면 글자(HTML)로 전달한다.
 * data: 객체, FormData 또는 "a=1&b=2" 형식의 글자
 * 조회는 fn_get을 쓴다. 서버의 주소는 GET이나 POST 하나만 받는다.
 * options.method: 기본값 "post". options.quiet: true면 로그인 만료를 알리지 않는다
 * 오류(HTTP 오류, 연결 실패)는 reject. HTTP 오류는 error.status로 구분한다
 */
function fn_ajax(url, data, options) {
	options = options || {};
	const init = {
		method: (options.method || "post").toUpperCase(),
		cache: "no-store",
		headers: {"X-Requested-With": "XMLHttpRequest", "X-Nonce": pageNonce}		// SecurityConfig에서 Ajax를 구분
	};
	let body = data;
	if (!(data instanceof FormData)) {
		body = new URLSearchParams(typeof data === "string" ? data : "");
		if (data && typeof data === "object") {
			Object.keys(data).forEach(function(name) { body.append(name, data[name] == null ? "" : data[name]); });
		}
	}
	let target = url;
	if (init.method === "GET") {
		const query = body.toString();
		if (query) target += (url.indexOf("?") < 0 ? "?" : "&") + query;
	} else {
		init.body = body;
	}

	const no = moduleNo;
	return fetch(target, init).then(function(response) {
		if (no !== moduleNo) return new Promise(function() {});		// 기다리는 동안 다른 화면으로 이동했으면 결과를 버린다
		if (!response.ok) {
			// 로그인 시간이 끝난 뒤의 요청 (SecurityConfig에서 401 반환)
			if (response.status === 401 && !options.quiet) fn_alert(fn_t("로그인 시간이 만료되어 처리하지 못했습니다.\n새 탭에서 로그인한 뒤 이 화면에서 다시 시도해 주세요. 작성 중인 내용은 그대로 있습니다."));
			const error = new Error(url + ": " + response.status);
			error.status = response.status;
			if (response.status !== 400) throw error;
			// 입력한 내용에 문제가 있는 경우 (ErrorAdvice)
			return response.json().catch(function() { throw error; }).then(function(result) {
				fn_alert(result.message);
				throw error;
			});
		}
		return /json/.test(response.headers.get("Content-Type")) ? response.json() : response.text();
	}).then(function(result) {
		// 별창에서 댓글, 업무 등을 변경했으면 별창을 닫을 때 원래 화면을 갱신
		if (fn_isLayer() && /(Save|Delete|Move|Like)$/.test(url.split("?")[0])) window.frameElement.dirty = true;
		return result;
	});
}

// 조회 요청. 인자는 fn_ajax와 같다
function fn_get(url, data, options) {
	return fn_ajax(url, data, Object.assign({}, options, {method: "get"}));
}

// 작성 중인 글을 저장할 때 로그인 화면으로 넘어가서 내용이 없어지지 않도록 먼저 확인한다
document.addEventListener("submit", function(event) {
	const form = event.target;
	if (event.defaultPrevented || form.method !== "post" || !fn_el("textarea", form)) return;
	event.preventDefault();
	if (form.sessionChecking) return;		// 확인하는 동안 다시 누른 경우
	form.sessionChecking = true;
	fn_get("sessionCheck").catch(function(error) {
		return error.status === 401 ? "expired" : null;		// 다른 오류는 저장을 막지 않는다
	}).then(function(result) {
		form.sessionChecking = false;
		if (result !== "expired") HTMLFormElement.prototype.submit.call(form);		// submit 이벤트는 다시 발생하지 않는다
	});
});

// 입력하는 동안에는 로그인이 유지되도록 한다
var typed = false;
["input", "keydown"].forEach(function(type) { document.addEventListener(type, function() { typed = true; }); });
setInterval(function() {
	if (!typed) return;
	typed = false;
	fn_get("sessionCheck", null, {quiet: true}).catch(function() {});
}, 5 * 60 * 1000);

/**
 * 등록/수정/읽기 화면을 별창(화면 안의 div 레이어)으로 연다. 저장하면 이 화면을 갱신한다.
 * 화면끼리 id와 스크립트가 섞이지 않도록 레이어 안에서는 iframe으로 표시한다.
 * moveAfterSave: true면 갱신 대신 저장 결과 목록으로 이동
 * 링크에서는 data-onclick="return fn_openLayer(this.href)"로 사용
 */
function fn_openLayer(url, moveAfterSave) {
	if (fn_isLayer()) {		// 별창의 읽기에서 수정으로: 같은 별창에서 이동하고, 취소하면 읽기로 돌아온다
		window.frameElement.returnUrl = location.href;
		location.href = url;
		return false;
	}
	if (fn_el(".layerPopup")) return false;

	const layer = fn_new('<div class="modal fade layerPopup loading" tabindex="-1" role="dialog" aria-modal="true">'
		+ '<div class="modal-dialog modal-fullscreen-md-down"><div class="modal-content">'
		+ '<div class="modal-header"><h5 class="modal-title"></h5>'
		+ '<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="' + fn_t("닫기") + '"></button></div>'
		+ '<iframe class="layerFrame" title="' + fn_t("별창") + '"></iframe></div></div></div>');
	const frame = fn_el("iframe", layer);
	frame.loads = 0;
	frame.moveAfterSave = moveAfterSave;
	frame.addEventListener("load", function() {
		frame.loads++;
		try {
			const title = fn_el("h1.page-header", frame.contentDocument);
			fn_el(".modal-title", layer).textContent = title ? title.textContent.trim() : "";
			frame.contentWindow.focus();
			// 별창 안에서 화면을 이동하는 동안(읽기에서 수정 등) 내용을 감춘다
			frame.contentWindow.addEventListener("pagehide", function() {
				layer.classList.add("moving");
				showLater(3000);
			});
		} catch (e) {}		// 외부 화면
		showLater(50);		// 높이를 맞춘 뒤에 표시
	});
	// 빈 창이 번쩍이지 않도록 내용이 준비된 뒤에 표시한다. 오래 걸리면 준비가 안 됐어도 표시
	let timer;
	function showLater(delay) {
		if (layer.closing) return;		// iframe을 지울 때의 pagehide
		clearTimeout(timer);
		timer = setTimeout(function() {
			if (!layer.closing) layer.classList.remove("loading", "moving");
		}, delay);
	}
	showLater(3000);
	layer.addEventListener("shown.bs.modal", function() {
		layer.shown = true;
		if (layer.closing) fn_hideLayer();
		else if (frame.loads) frame.contentWindow.focus();		// 모달이 가져간 포커스를 화면으로 돌려준다
	});
	layer.addEventListener("hidden.bs.modal", function(event) {
		if (event.target !== layer) return;
		clearTimeout(timer);
		bootstrap.Modal.getInstance(layer).dispose();
		layer.remove();		// iframe의 화면도 함께 해제된다
		if (frame.dirty) fn_refreshPage();
	});
	frame.src = url;
	layer.style.display = "block";		// 배경이 나타나는 동안에도 높이를 계산할 수 있도록
	document.body.append(layer);
	// 작성 중에 실수로 닫히지 않도록 바깥 클릭과 ESC로는 닫지 않는다
	new bootstrap.Modal(layer, {backdrop: "static", keyboard: false}).show();
	return false;
}

function fn_hideLayer() {
	const layer = fn_el(".layerPopup");
	if (!layer) return;
	layer.closing = true;
	// Bootstrap은 열리는 애니메이션 중의 hide()를 무시하므로 다 열린 뒤에 닫는다(shown.bs.modal)
	if (layer.shown) bootstrap.Modal.getInstance(layer).hide();
}

// 현재 화면이 별창 안에 있는지
function fn_isLayer() {
	return !!window.frameElement && window.frameElement.classList.contains("layerFrame");
}

// 별창 안의 화면 초기화 (head.jspf에서 호출)
function fn_initLayer() {
	document.documentElement.classList.add("inLayer");
	// 별창에서 입력하는 동안에도 자리에 있는 것으로 본다 (notify.js)
	["pointerdown", "pointermove", "keydown", "wheel"].forEach(function(type) {
		document.addEventListener(type, function() { if (parent.gwPush) parent.gwPush.touch(); }, {passive: true});
	});
	window.addEventListener("focus", function() { if (parent.gwPush) parent.gwPush.touch(); });
	window.addEventListener("blur", function() { if (parent.gwPush) parent.gwPush.check(); });
	if (window.frameElement.classList.contains("msgFrame")) {		// 화면 옆의 메신저는 크기가 정해져 있다
		document.documentElement.classList.add("inPanel");
		return;
	}
	// 본문의 외부 링크는 새 탭으로
	document.addEventListener("click", function(event) {
		const link = event.target.closest("a[href^='http']");
		if (link && link.host !== location.host) link.target = "_blank";
	});
	// 내용이 바뀔 때마다 별창 높이를 맞춘다
	fn_ready(function() {
		const observer = new ResizeObserver(fn_fitLayer);
		fn_els("#page-wrapper").forEach(function(el) { observer.observe(el); });
		document.addEventListener("shown.bs.modal", function(event) {
			fn_els(".modal-dialog", event.target).forEach(function(el) { observer.observe(el); });
			fn_fitLayer();
		});
		document.addEventListener("hidden.bs.modal", fn_fitLayer);
	});
}

/* ---------- 메신저 (notify.js) */
// 1:1 대화를 화면 옆에 연다
function fn_chat(userno) {
	(fn_isLayer() ? parent : window).fn_openMessenger("userno=" + userno);
	return false;
}

// 읽기 화면의 주소를 대화방에 공유한다. 받은 사람이 볼 수 있는지는 그 화면에서 확인한다. url: MessengerSvc.SHARE_URL
function fn_share(url, title) {
	(fn_isLayer() ? parent : window).fn_openMessenger(new URLSearchParams({share: url, title: title.trim().slice(0, 200)}).toString());
	return false;
}

// 별창 높이를 내용(안에서 열린 모달 포함)에 맞춘다. 최대 높이는 CSS에서 제한
function fn_fitLayer() {
	const page = fn_el("#page-wrapper");
	let height = page ? page.offsetHeight : 0;
	fn_els(".modal.show .modal-dialog").forEach(function(el) {
		const style = getComputedStyle(el);
		height = Math.max(height, el.offsetHeight + parseFloat(style.marginTop) + parseFloat(style.marginBottom));
	});
	if (height && window.frameElement) window.frameElement.style.height = Math.ceil(height) + "px";
}

// 본문 iframe(common/htmlBody.jspf)의 높이를 내용에 맞춘다. 폭이 바뀌면 다시 맞춘다
function fn_fitHtmlBody(frame) {
	let width = 0;
	const observer = new ResizeObserver(function() {
		const root = frame.contentDocument && frame.contentDocument.documentElement;
		if (!root || !frame.clientWidth || width === frame.clientWidth) return;
		width = frame.clientWidth;
		frame.style.height = "0";
		const scrollbar = root.scrollWidth > root.clientWidth ? 20 : 0;		// 가로 스크롤바 자리
		frame.style.height = (root.scrollHeight + scrollbar) + "px";
	});
	observer.observe(frame);
	fn_onLeave(function() { observer.disconnect(); });
}

/**
 * 닫기/취소. 별창이 아니면 url(없으면 이전 화면)로 이동
 */
function fn_closeLayer(url) {
	if (!fn_isLayer()) {
		if (url) fn_go(url);
		else history.back();
		return;
	}
	const frame = window.frameElement;
	if (frame.returnUrl) {
		const returnUrl = frame.returnUrl;
		frame.returnUrl = null;
		location.replace(returnUrl);
	} else {
		parent.fn_hideLayer();
	}
}

/**
 * 저장, 삭제 등의 완료. 별창이면 닫고 원래 화면을 갱신(또는 url로 이동)한다.
 */
function fn_finishLayer(url, move, deleted) {
	if (!fn_isLayer()) {
		location.replace(url);
		return;
	}
	const frame = window.frameElement, main = parent;
	url = new URL(url, location.href).href;
	// 삭제된 자료의 읽기 화면은 갱신할 수 없으므로 목록으로 이동
	move = move || frame.moveAfterSave || (deleted && /Read$/.test(main.location.pathname));
	frame.dirty = !move;		// 닫히면서 갱신
	if (move) main.fn_go(url);
	main.fn_hideLayer();
}

/**
 * 현재 화면 갱신. 목록은 검색 조건과 페이지를 유지한다.
 */
function fn_refreshPage() {
	const form = document.form1, active = fn_el(".pagination .active");
	if (form && form.page) form.page.value = active ? active.textContent.trim() : "";
	fn_go(form && fn_formUrl(form) || location.href, {refresh: true});
}

// textToHtml()로 만든 HTML을 원래 글자로 되돌린다
function htmlToText(str) {
    return str.replace(/&nbsp;/gi, " ").replace(/<br>/gi, "\n")
        .replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, "\"").replace(/&#39;/g, "'").replace(/&amp;/g, "&");
}

// 글자를 HTML로 변환. 태그가 실행되지 않도록 이스케이프한다 (CommonUtil.textToHtml과 같은 규칙)
function textToHtml(str) {
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;")
        .replace(/ /g, "&nbsp;").replace(/\n/g, "<br>");
}

/**
 * 트리(Wunderbaum)에 필요한 파일을 처음 사용할 때 한 번만 불러온다.
 */
var treeLoading = null;
function fn_loadTree() {
	if (treeLoading) return treeLoading;
	treeLoading = Promise.all([
		new Promise(function(resolve, reject) {
			const link = document.createElement("link");
			link.rel = "stylesheet";
			link.dataset.keep = "Y";		// 본문이 바뀌어도 유지
			link.href = "js/wunderbaum/wunderbaum.css";
			link.onload = resolve;
			link.onerror = reject;
			document.head.appendChild(link);
		}),
		new Promise(function(resolve, reject) {
			const script = document.createElement("script");
			script.src = "js/wunderbaum/wunderbaum.umd.min.js";
			script.onload = resolve;
			script.onerror = reject;
			document.head.appendChild(script);
		})
	]);
	treeLoading.catch(function() { treeLoading = null; });		// 다음에 다시 시도
	return treeLoading;
}

/**
 * 트리 생성. 모든 노드를 펼쳐서 보여준다. 필요한 파일은 자동으로 불러온다.
 * onActivate(node): 노드 선택시 호출. node.key, node.title 사용
 * leafIcon: 하위가 없는 노드의 아이콘 (기본값은 부서)
 */
function fn_createTree(selector, source, onActivate, leafIcon) {
	const ROW_HEIGHT = 30, MAX_HEIGHT = 390;
	const el = document.querySelector(selector);
	function toNode(item) {
		const node = {key: item.key, title: item.title};
		if (item.children && item.children.length) {
			node.expanded = true;
			node.children = item.children.map(toNode);
		}
		return node;
	}
	return fn_loadTree().then(function() {
		if (!el.isConnected) return;		// 불러오는 동안 다른 화면으로 이동
		el.classList.add("orgTree");
		el.tree = new mar10.Wunderbaum({
			element: el,
			source: source.map(toNode),
			debugLevel: 1,
			rowHeightPx: ROW_HEIGHT,
			iconMap: "fontawesome6",
			tooltip: true,		// 이름이 잘릴 때 전체 이름을 확인
			icon: function(e) {
				if (!e.node.hasChildren()) return leafIcon || "fa-regular fa-building";
				return e.node.isExpanded() ? "fa-solid fa-folder-open" : "fa-solid fa-folder";
			},
			activate: function(e) {
				onActivate(e.node);
			},
			update: function(e) {		// 보이는 행만 그리므로 높이가 필요하다. 내용에 맞추고 넘치면 스크롤
				el.style.height = Math.min(Math.max(e.tree.count(true), 1) * ROW_HEIGHT, MAX_HEIGHT) + "px";
			}
		});
	});
}

// 선택한 노드의 아래(없으면 최상위)에 노드를 추가
function fn_addTreeNode(selector, key, title) {
	const tree = document.querySelector(selector).tree;
	const parent = tree.getActiveNode();
	(parent || tree).addChildren({key: key, title: title});
	if (parent) parent.setExpanded();
}

/**
 * Ajax로 받은 내용을 모달로 표시.
 * Bootstrap 5는 .modal-dialog가 있어야 모달을 생성할 수 있어서 내용을 먼저 채운 뒤 생성한다.
 */
function fn_showPopup(selector, html) {
	const el = fn_el(selector);
	const old = bootstrap.Modal.getInstance(el);
	if (old) old.dispose();
	fn_html(el, html);
	new bootstrap.Modal(el).show();
}

/**
 * 직원 이름 자동 완성. 전체 직원을 처음 입력할 때 한 번만 받고, 그 뒤에는 서버에 묻지 않고 받은 목록에서 거른다.
 * 목록은 입력칸의 이벤트만 가지고 있으므로 입력칸이 없어지면 함께 해제된다.
 * onPick(user): 고른 직원 {userno, usernm, deptnm, userpos}. 부르기 전에 입력칸에 이름을 넣는다
 * 고르지 않고 Enter를 누르면 원래의 검색이 동작한다
 */
function fn_userComplete(selector, onPick) {
	const MAX = 30;
	const input = fn_el(selector), list = fn_new("<ul class='userComplete' role='listbox'></ul>");
	let loading = null, users = [], found = [], active = -1, composing = false;
	list.id = input.id + "Users";
	list.hidden = true;
	input.after(list);
	input.autocomplete = "off";
	input.setAttribute("role", "combobox");
	input.setAttribute("aria-autocomplete", "list");
	input.setAttribute("aria-controls", list.id);
	input.setAttribute("aria-expanded", "false");

	function load() {
		if (loading) return;
		loading = fn_get("userNameList", null, {quiet: true}).then(function(result) {
			users = result.sort(function(a, b) { return a.usernm.localeCompare(b.usernm); });
			if (document.activeElement === input && input.value !== input.defaultValue) show();		// 받는 동안 입력한 경우
		}).catch(function() { loading = null; });		// 다음에 다시 시도. 검색은 그대로 쓸 수 있다
	}

	function close() {
		found = [];
		active = -1;
		list.hidden = true;
		list.replaceChildren();
		input.setAttribute("aria-expanded", "false");
		input.removeAttribute("aria-activedescendant");
	}

	// 이름에 입력한 글자가 있는 직원. 그 글자로 시작하는 이름을 먼저 보여준다
	function show() {
		close();
		const keyword = input.value.trim().toLowerCase();
		if (!keyword) return;
		const starts = [], others = [];
		users.forEach(function(user) {
			const at = user.usernm.toLowerCase().indexOf(keyword);
			if (at === 0) starts.push(user);
			else if (at > 0) others.push(user);
		});
		found = starts.concat(others).slice(0, MAX);
		if (!found.length) return;
		found.forEach(function(user, i) {
			const item = fn_new("<li role='option' aria-selected='false'></li>");
			item.id = list.id + i;
			item.append(fn_new("<b></b>", user.usernm), fn_new("<span></span>", [user.deptnm, user.userpos].filter(Boolean).join(" · ")));
			list.append(item);
		});
		list.hidden = false;
		list.scrollTop = 0;
		input.setAttribute("aria-expanded", "true");
	}

	function move(index) {
		const items = list.children;
		if (items[active]) items[active].setAttribute("aria-selected", "false");
		active = (index + items.length) % items.length;
		items[active].setAttribute("aria-selected", "true");
		items[active].scrollIntoView({block: "nearest"});
		input.setAttribute("aria-activedescendant", items[active].id);
	}

	function pick(user) {
		if (composing) {		// 조합 중인 한글을 끝내야 입력칸의 값을 바꿀 수 있다
			input.blur();
			input.focus();
		}
		close();
		input.value = user.usernm;
		onPick(user);
	}

	input.addEventListener("focus", load);
	input.addEventListener("input", function() { load(); show(); });
	input.addEventListener("compositionstart", function() { composing = true; });
	input.addEventListener("compositionend", function() { composing = false; });
	input.addEventListener("blur", close);
	// 입력칸의 data-onenter(검색)보다 먼저 처리한다
	input.addEventListener("keydown", function(event) {
		if (list.hidden || event.isComposing) return;		// 한글 조합 중의 Enter는 글자를 확정하는 것이다
		if (event.key === "ArrowDown") move(active + 1);
		else if (event.key === "ArrowUp") move(active < 0 ? -1 : active - 1);
		else if (event.key === "Escape") close();
		else if (event.key === "Enter" && active >= 0) pick(found[active]);
		else {
			if (event.key === "Enter") close();
			return;
		}
		event.preventDefault();
		event.stopImmediatePropagation();		// Esc로 모달이 닫히지 않도록
	}, true);
	// 누르는 순간 입력칸이 포커스를 잃으면 목록이 닫힌다
	list.addEventListener("mousedown", function(event) { event.preventDefault(); });
	list.addEventListener("click", function(event) {
		const item = event.target.closest("li");
		if (item) pick(found[Array.from(list.children).indexOf(item)]);
	});
}

/* ---------- 메일 */
// 브라우저에 저장한 메일 삭제. names: DB 이름. 다른 탭에서 열고 있으면 Dexie가 닫는다. 끝나지 않아도 오래 기다리지 않는다
function fn_clearMail(names) {
	return Promise.race([
		Promise.all(names.map(function(name) {
			return new Promise(function(resolve) {
				const request = indexedDB.deleteDatabase(name);
				request.onsuccess = request.onerror = resolve;
			});
		})),
		new Promise(function(resolve) { setTimeout(resolve, 2000); })
	]);
}

// 로그아웃할 때 지우도록 설정했으면(메일 계정 설정) 저장한 메일을 지운 뒤 로그아웃한다
document.addEventListener("click", function(event) {
	const link = event.target.closest("a[href='memberLogout']");
	if (!link) return;
	const names = Object.keys(localStorage).filter(function(key) { return key.startsWith("gwmailClear:"); }).map(function(key) { return "gwmail:" + key.slice(12); });
	if (!names.length) return;
	event.preventDefault();
	fn_clearMail(names).then(function() { location.href = link.href; });
}, true);
