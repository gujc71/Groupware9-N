/**
 * 메일. 목록은 브라우저(IndexedDB)에 저장하고 메일 서버에서 달라진 것만 받는다. 원문은 메일을 열 때 받아서 브라우저에서 해석한다.
 * dexie.min.js 다음에 불러온다. 본문을 표시하는 화면은 purify.min.js도 필요하다.
 *
 * box: 메일함 하나. {emino: 계정, key: 계정의 구분(MailAccountVO.getCacheKey), folder: 메일함 이름}
 * 사용자마다 DB를 따로 만든다. 화면을 떠나면 닫는다(fn_onLeave). Worker는 해석이 끝나면 없앤다.
 */
var MAIL_DB = "gwmail:";				// DB 이름의 앞부분. 뒤에 사용자 번호가 붙는다
var MAIL_CLEAR = "gwmailClear:";		// localStorage. 로그아웃할 때 지울 사용자
var MAIL_MAX_BODIES = 200;				// 보관할 원문 수
var MAIL_MAX_SIZE = 10 * 1024 * 1024;	// 이보다 큰 원문은 보관하지 않는다

/* ---------- 저장소 */
function fn_mailOpen(userno) {
	const db = new Dexie(MAIL_DB + userno);
	db.version(1).stores({
		messages: "[box+uid], [box+date]",		// 목록
		boxes: "box",							// 메일함별로 받은 범위. uidvalidity, min(가장 이전), next(다음에 받을 번호), done(이전 메일이 없음)
		bodies: "key, box, used",				// 원문
		folders: "key"							// 계정별 메일함 목록
	});
	fn_onLeave(function() { db.close(); });
	return db;
}

function fn_mailKey(box) {
	return box.key + ":" + box.folder;
}

// 없어졌거나 서버를 바꾼 계정의 자료 삭제. key: 지금 사용하는 계정
async function fn_mailPrune(db, key) {
	const isOld = function(name) { return name !== key && !name.startsWith(key + ":"); };
	const old = (await db.boxes.toCollection().primaryKeys()).filter(isOld);
	for (const name of old) await fn_mailForget(db, name);
	await db.folders.bulkDelete((await db.folders.toCollection().primaryKeys()).filter(isOld));
}

// 메일함 하나의 자료 삭제
function fn_mailForget(db, name) {
	return db.transaction("rw", db.messages, db.boxes, db.bodies, async function() {
		await db.messages.where("[box+uid]").between([name, Dexie.minKey], [name, Dexie.maxKey]).delete();
		await db.bodies.where("box").equals(name).delete();
		await db.boxes.delete(name);
	});
}

/* ---------- 메일 서버 */
// 요청. 메일 서버의 오류(error)는 예외로 바꾼다. 별창을 닫을 때 목록 화면 전체를 갱신하지 않도록 한다(fn_ajax의 dirty)
async function fn_mailAjax(url, box, data) {
	const frame = fn_isLayer() ? window.frameElement : null, dirty = frame && frame.dirty;
	const result = await fn_ajax(url, Object.assign({emino: box.emino, folder: box.folder}, data), {quiet: true});
	if (frame) frame.dirty = dirty;
	if (result.error) throw new Error(result.error);
	return result;
}

// "1:5,7" 형식을 Set으로
function fn_mailUids(text) {
	const set = new Set();
	if (text) text.split(",").forEach(function(part) {
		const range = part.split(":").map(Number);
		for (let uid = range[0]; uid <= (range[1] || range[0]); uid++) set.add(uid);
	});
	return set;
}

/**
 * 메일함에서 달라진 것을 받아서 저장한다. 새 메일, 다른 곳에서 읽거나 옮기거나 지운 메일을 반영한다.
 * 반환: {unread: 안 읽은 메일 수, badge: 메뉴에 표시할 수(받은 메일함만)}
 */
async function fn_mailSync(db, box) {
	const name = fn_mailKey(box);
	for (;;) {
		const state = await db.boxes.get(name) || {box: name, uidvalidity: 0, min: 0, next: 0, change: 0};
		const result = await fn_mailAjax("mailSync", box, {uidvalidity: state.uidvalidity, min: state.min, next: state.next});
		const changes = result.changes;
		const saved = await db.transaction("rw", db.messages, db.boxes, db.bodies, async function() {
			const now = await db.boxes.get(name);
			// 응답을 기다리는 동안 이 화면이나 다른 탭에서 바꿨으면 이전 상태로 덮어쓰지 않도록 다시 받는다
			if (now && (now.change !== state.change || now.next !== state.next || now.min !== state.min)) return false;
			const rows = db.messages.where("[box+uid]").between([name, Dexie.minKey], [name, Dexie.maxKey]);
			if (changes.reset) {
				await rows.delete();
				await db.bodies.where("box").equals(name).delete();
			} else {
				const uids = fn_mailUids(changes.uids), unseen = fn_mailUids(changes.unseen), flagged = fn_mailUids(changes.flagged);
				const removed = [], changed = [];
				(await rows.toArray()).forEach(function(row) {
					if (!uids.has(row.uid)) removed.push([name, row.uid]);
					else if (row.seen === unseen.has(row.uid) || row.flagged !== flagged.has(row.uid)) {
						row.seen = !unseen.has(row.uid);
						row.flagged = flagged.has(row.uid);
						changed.push(row);
					}
				});
				await db.messages.bulkDelete(removed);
				await db.messages.bulkPut(changed);
			}
			await db.messages.bulkPut(changes.messages.map(function(row) { return Object.assign(row, {box: name}); }));
			await db.boxes.put({box: name, uidvalidity: changes.uidvalidity, min: changes.min, next: changes.next, done: changes.done, change: state.change});
			return true;
		});
		if (saved && !changes.more) return {unread: changes.unread, badge: result.badge};
	}
}

// 더 이전의 메일을 받는다
async function fn_mailOlder(db, box) {
	const name = fn_mailKey(box), state = await db.boxes.get(name);
	if (!state || state.done) return;
	const result = await fn_mailAjax("mailOlder", box, {uidvalidity: state.uidvalidity, min: state.min});
	await db.transaction("rw", db.messages, db.boxes, async function() {
		const now = await db.boxes.get(name);
		if (!now || now.min !== state.min || now.uidvalidity !== state.uidvalidity) return;
		await db.messages.bulkPut(result.messages.map(function(row) { return Object.assign(row, {box: name}); }));
		await db.boxes.update(name, {min: result.min, done: result.done, change: now.change + 1});
	});
}

/**
 * 메일 처리. 메일 서버에 반영한 뒤 저장한 목록도 바꾼다.
 * action: seen, flagged(value: true/false), move(value: 옮길 메일함), delete
 */
async function fn_mailAction(db, box, uidvalidity, uids, action, value) {
	const isFlag = action === "seen" || action === "flagged";
	for (let i = 0; i < uids.length; i += 500) {
		const part = uids.slice(i, i + 500), data = {uidvalidity: uidvalidity, uids: part.join(",")};
		if (isFlag) await fn_mailAjax("mailFlagSave", box, Object.assign(data, {flag: action, value: value}));
		else if (action === "move") await fn_mailAjax("mailMove", box, Object.assign(data, {target: value}));
		else await fn_mailAjax("mailDelete", box, data);
		await fn_mailApply(db, fn_mailKey(box), part, isFlag ? {[action]: value} : null);
	}
}

// 저장한 목록에 반영. change가 없으면 목록에서 뺀다
function fn_mailApply(db, name, uids, change) {
	const keys = uids.map(function(uid) { return [name, Number(uid)]; });
	return db.transaction("rw", db.messages, db.boxes, async function() {
		if (change) await db.messages.where("[box+uid]").anyOf(keys).modify(change);
		else await db.messages.bulkDelete(keys);
		await db.boxes.where("box").equals(name).modify(function(row) { row.change++; });
	});
}

/**
 * 옮길 메일함을 별창에서 선택한다. 화면에 #popupFolders가 있어야 한다.
 * folders: 메일함 목록, current: 지금 메일함(목록에서 뺀다), onPick(name): 고른 메일함
 */
function fn_mailPickFolder(folders, current, onPick) {
	fn_showPopup("#popupFolders", '<div class="modal-dialog modal-dialog-scrollable" role="document"><div class="modal-content">'
		+ '<div class="modal-header"><h4 class="modal-title">' + fn_t("이동할 메일함 선택") + '</h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="' + fn_t("닫기") + '"></button></div>'
		+ '<div class="modal-body"><div class="list-group"></div></div></div></div>');
	const list = fn_el("#popupFolders .list-group");
	folders.forEach(function(item) {
		if (item.name === current || item.role === "all") return;
		const button = fn_new('<button type="button" class="list-group-item list-group-item-action"></button>', fn_mailFolder(item));
		button.addEventListener("click", function() {
			fn_modal("#popupFolders", false);
			onPick(item.name);
		});
		list.append(button);
	});
	if (!list.children.length) list.textContent = fn_t("이동할 메일함이 없습니다.");
}

/* ---------- 원문 */
// 원문(ArrayBuffer). 전에 읽은 메일이면 저장한 것을 사용한다
async function fn_mailRaw(db, box, uidvalidity, uid) {
	const name = fn_mailKey(box), key = name + ":" + uidvalidity + ":" + uid;
	const body = await db.bodies.get(key);
	if (body) {
		db.bodies.update(key, {used: Date.now()});
		return body.raw;
	}
	const query = new URLSearchParams({emino: box.emino, folder: box.folder, uidvalidity: uidvalidity, uid: uid});
	const response = await fetch("mailRaw?" + query, {cache: "no-store", headers: {"X-Requested-With": "XMLHttpRequest"}});
	if (response.status === 401) throw new Error(fn_t("로그인 시간이 만료되었습니다. 다시 로그인해 주세요."));
	if (!response.ok) throw new Error(fn_t("메일을 받지 못했습니다. (%s)", response.status));
	if (/json/.test(response.headers.get("Content-Type"))) throw new Error((await response.json()).error);
	const raw = await response.arrayBuffer();
	if (raw.byteLength <= MAIL_MAX_SIZE) {
		try {
			await db.bodies.put({key: key, box: name, raw: raw, used: Date.now()});
			const count = await db.bodies.count();
			if (count > MAIL_MAX_BODIES) await db.bodies.bulkDelete(await db.bodies.orderBy("used").limit(count - MAIL_MAX_BODIES).primaryKeys());
		} catch (e) {		// 저장 공간이 부족해도 읽을 수는 있다
			console.warn(e);
		}
	}
	return raw;
}

// 원문을 해석한다. 결과는 mailWorker.js 참고
function fn_mailParse(raw) {
	return new Promise(function(resolve, reject) {
		const worker = new Worker("js/mailWorker.js");
		worker.onmessage = function(event) {
			worker.terminate();
			if (event.data.error) reject(new Error(fn_t("메일의 형식을 해석하지 못했습니다.") + " " + event.data.error));
			else resolve(event.data.mail);
		};
		worker.onerror = function(event) {
			worker.terminate();
			reject(new Error(fn_t("메일을 해석하지 못했습니다.") + " " + (event.message || "")));
		};
		worker.postMessage(raw);
	});
}

/* ---------- 본문 */
/**
 * 본문을 안전한 HTML로 바꾼다. 스크립트, 폼 등을 없애고 본문 이미지(cid)를 연결한다.
 * toUrl(file): 본문 이미지의 주소를 만드는 함수. remote: false면 외부 이미지를 뺀다
 * 반환: {html, files: 본문에 넣지 않은 첨부파일, blocked: 외부 이미지를 뺐는지}
 */
async function fn_mailHtml(mail, toUrl, remote) {
	const source = mail.html || '<div style="white-space:pre-wrap">' + fn_new("<div></div>", mail.text).innerHTML + "</div>";
	const body = DOMPurify.sanitize(source, {
		RETURN_DOM: true, FORCE_BODY: true, ADD_ATTR: ["target"],
		FORBID_TAGS: ["script", "iframe", "frame", "object", "embed", "form", "input", "button", "select", "textarea", "base", "link", "meta", "svg", "math", "audio", "video"],
		FORBID_ATTR: ["srcset", "ping"]
	});
	const used = new Set();
	let blocked = false;
	for (const img of fn_els("img", body)) {
		const src = (img.getAttribute("src") || "").trim();
		if (/^cid:/i.test(src)) {
			let cid = src.slice(4).replace(/[<>]/g, "");
			try { cid = decodeURIComponent(cid); } catch (e) {}
			const file = mail.files.find(function(item) { return item.cid && item.cid.toLowerCase() === cid.toLowerCase(); });
			if (file && /^image\//i.test(file.type)) {
				used.add(file);
				img.setAttribute("src", await toUrl(file));
			} else img.remove();
		} else if (!/^data:image\//i.test(src)) {
			if (!/^(https?:)?\/\//i.test(src)) img.remove();
			else if (!remote) {
				blocked = true;
				img.removeAttribute("src");
			}
		}
	}
	if (!remote) {
		fn_els("[background]", body).forEach(function(el) {
			blocked = true;
			el.removeAttribute("background");
		});
		if (/url\(\s*["']?\s*(https?:)?\/\//i.test(body.innerHTML)) blocked = true;		// CSS의 이미지는 CSP가 막는다
	}
	return {html: body.innerHTML, blocked: blocked, files: mail.files.filter(function(file) { return !used.has(file); })};
}

/**
 * 본문을 표시한다. 메일의 스크립트와 스타일이 화면에 영향을 주지 않도록 iframe(sandbox, CSP)에 넣는다. allow-scripts를 추가하면 안 된다.
 * remote가 false면 외부에서 아무것도 불러오지 않는다. 이미지를 불러오면 보낸 사람이 읽은 것을 알 수 있다.
 */
function fn_mailFrame(parent, html, remote) {
	const frame = fn_new('<iframe class="htmlBody" title="' + fn_t("본문") + '" sandbox="allow-same-origin allow-popups allow-popups-to-escape-sandbox"></iframe>');
	frame.addEventListener("load", function() { fn_fitHtmlBody(frame); });
	frame.srcdoc = '<!DOCTYPE html><html><head><meta charset="UTF-8">'
		+ '<meta http-equiv="Content-Security-Policy" content="default-src \'none\'; img-src blob: data:' + (remote ? " https: http:" : "") + '; style-src \'unsafe-inline\'; font-src data:">'
		+ '<meta name="referrer" content="no-referrer"><base target="_blank">'
		+ '<style>body { margin: 0; padding: 12px; overflow-x: auto; background: #fff; color: #111; font: 14px/1.6 "Malgun Gothic", sans-serif; overflow-wrap: break-word; } img { max-width: 100%; }</style>'
		+ '</head><body>' + html + '</body></html>';
	parent.replaceChildren(frame);
}

// 주소를 "이름 <주소>" 형식으로. 쓰기 화면에서 나눌 때 섞이지 않도록 이름을 따옴표로 묶는다
function fn_mailAddress(item) {
	const name = item.name.replace(/["\\<>\r\n]/g, "").trim();
	return name && name !== item.address ? '"' + name + '" <' + item.address + ">" : item.address;
}

/* ---------- 받는 사람 입력 */
var MAIL_ADDRESS = /^[^\s@<>;,"]+@[^\s@<>;,"]+$/;

// 입력한 글자를 한 사람씩 나눈다. 따옴표 안의 콤마는 이름이다. 따옴표를 닫기 전이면 나누지 않는다
function fn_mailSplit(text) {
	const parts = [""];
	let quoted = false;
	for (const ch of text) {
		if (ch === '"') quoted = !quoted;
		if (!quoted && /[;,\n]/.test(ch)) parts.push("");
		else parts[parts.length - 1] += ch;
	}
	return parts;
}

// "이름 <주소>" 또는 주소를 {name, address}로. 주소가 아니면 address에 입력한 글자를 그대로 둔다
function fn_mailParseAddress(text) {
	text = text.trim();
	const match = text.match(/^(.*)<([^<>]*)>$/);
	return match ? {name: match[1].replace(/["\\]/g, "").trim(), address: match[2].trim()} : {name: "", address: text};
}

/**
 * 받는 사람 입력칸. 한 사람을 하나의 항목으로 표시하고 이름, 주소, 부서, 회사로 자동 완성한다.
 * selector: 보낼 값("이름 <주소>; ...")을 넣는 hidden 입력칸. 다음 요소 안의 .mailBox에 입력한다
 * load(): 직원과 연락처 목록의 Promise. [{name, address, info, deptnos}]
 * 항목: 방향키로 이동, Delete/Backspace로 삭제, Enter나 두 번 클릭으로 수정
 */
function fn_mailRecipient(selector, load) {
	const MAX = 30;
	const hidden = fn_el(selector), box = fn_el(".mailBox", hidden.nextElementSibling), chips = fn_el(".mailChips", box), input = fn_el("input", box);
	const list = fn_new("<ul class='userComplete' role='listbox'></ul>");
	let people = [], items = [], found = [], active = -1, composing = false;
	list.id = input.id + "List";
	list.hidden = true;
	box.append(list);
	input.setAttribute("aria-controls", list.id);
	input.setAttribute("aria-expanded", "false");

	/* 항목 */
	function save() {
		hidden.value = items.map(function(item) { return fn_mailAddress(item); }).join("; ");
	}

	function add(item) {
		const address = item.address.toLowerCase();
		if (!address || items.some(function(old) { return old.address.toLowerCase() === address; })) return;
		item = {name: item.name || "", address: item.address};
		const chip = fn_new("<span class='mailChip' tabindex='-1'><span></span><button type='button' tabindex='-1' aria-label='" + fn_t("삭제") + "'>&times;</button></span>");
		chip.firstChild.textContent = item.name && item.name !== item.address ? item.name + " <" + item.address + ">" : item.address;
		chip.item = item;
		if (!MAIL_ADDRESS.test(item.address)) {
			chip.classList.add("invalid");
			chip.title = fn_t("메일 주소가 아닙니다. 두 번 클릭하면 수정할 수 있습니다.");
		}
		items.push(item);
		input.before(chip);
		save();
	}

	function remove(chip) {
		items.splice(items.indexOf(chip.item), 1);
		chip.remove();
		save();
	}

	function edit(chip) {
		commit();
		remove(chip);
		input.value = fn_mailAddress(chip.item);
		input.focus();
	}

	// 입력한 글자를 항목으로. 이름만 입력했으면 같은 이름이 한 명일 때 그 사람으로 한다
	function addText(text) {
		let item = fn_mailParseAddress(text);
		const key = item.address.toLowerCase();
		if (!key) return;
		if (!item.name) {
			const isMail = MAIL_ADDRESS.test(item.address);
			const same = people.filter(function(person) { return (isMail ? person.address : person.name).toLowerCase() === key; });
			if (isMail ? same.length : same.length === 1) item = same[0];
		}
		add(item);
	}

	function commit() {
		close();
		const text = input.value;
		input.value = "";
		fn_mailSplit(text).forEach(addText);
	}

	/* 자동 완성 */
	function close() {
		found = [];
		active = -1;
		list.hidden = true;
		list.replaceChildren();
		input.setAttribute("aria-expanded", "false");
		input.removeAttribute("aria-activedescendant");
	}

	// 이름이나 주소가 입력한 글자로 시작하는 사람을 먼저 보여준다. 이미 넣은 사람은 뺀다
	function show() {
		close();
		const keyword = input.value.trim().toLowerCase();
		if (!keyword) return;
		const used = new Set(items.map(function(item) { return item.address.toLowerCase(); }));
		const starts = [], others = [];
		people.forEach(function(person) {
			const name = person.name.toLowerCase(), address = person.address.toLowerCase();
			if (used.has(address)) return;
			if (name.startsWith(keyword) || address.startsWith(keyword)) starts.push(person);
			else if ((name + " " + address + " " + (person.info || "").toLowerCase()).includes(keyword)) others.push(person);
			else return;
			used.add(address);		// 직원이 주소록에도 있으면 한 번만
		});
		found = starts.concat(others).slice(0, MAX);
		if (!found.length) return;
		found.forEach(function(person, i) {
			const item = fn_new("<li role='option' aria-selected='false'></li>");
			item.id = list.id + i;
			item.append(fn_new("<b></b>", person.name), document.createTextNode(person.address), fn_new("<span></span>", person.info || ""));
			list.append(item);
		});
		list.hidden = false;
		list.scrollTop = 0;
		input.setAttribute("aria-expanded", "true");
		if (!MAIL_ADDRESS.test(input.value.trim())) move(0);		// 주소를 다 입력했으면 입력한 그대로 넣는다
	}

	function move(index) {
		const rows = list.children;
		if (rows[active]) rows[active].setAttribute("aria-selected", "false");
		active = (index + rows.length) % rows.length;
		rows[active].setAttribute("aria-selected", "true");
		rows[active].scrollIntoView({block: "nearest"});
		input.setAttribute("aria-activedescendant", rows[active].id);
	}

	function pick(person) {
		if (composing) {		// 조합 중인 한글을 끝내야 입력칸의 값을 바꿀 수 있다
			picking = true;
			input.blur();
			input.focus();
			picking = false;
		}
		close();
		input.value = "";
		add(person);
		input.scrollIntoView({block: "nearest"});
	}
	let picking = false;

	function typed() {
		const parts = fn_mailSplit(input.value);
		if (parts.length > 1) {		// 세미콜론이나 콤마를 입력하면 그 앞까지 항목으로
			const rest = parts.pop();
			parts.forEach(addText);
			input.value = rest.trimStart();
		}
		show();
	}

	function ready() {
		return load().then(function(result) {
			if (people === result) return;
			people = result;
			if (document.activeElement === input && !composing) show();		// 받는 동안 입력한 경우
		}).catch(function() {});		// 다음에 다시 시도. 주소는 직접 입력할 수 있다
	}

	input.addEventListener("focus", ready);
	input.addEventListener("input", function() {
		if (composing) show();
		else typed();
	});
	input.addEventListener("compositionstart", function() { composing = true; });
	input.addEventListener("compositionend", function() { composing = false; });
	input.addEventListener("blur", function() {
		if (picking) return;
		if (document.activeElement === input) close();		// 다른 창으로 간 것이므로 입력하던 글자를 그대로 둔다
		else commit();
	});
	input.addEventListener("paste", function(event) {
		const text = event.clipboardData.getData("text").trim();
		if (!/[;,\n]/.test(text)) return;
		event.preventDefault();
		input.setRangeText(text.replace(/\r?\n/g, ";"), input.selectionStart, input.selectionEnd, "end");
		commit();
	});
	input.addEventListener("keydown", function(event) {
		if (event.isComposing) return;		// 한글 조합 중의 Enter는 글자를 확정하는 것이다
		const isOpen = !list.hidden, last = input.previousElementSibling;
		if (isOpen && event.key === "ArrowDown") move(active + 1);
		else if (isOpen && event.key === "ArrowUp") move(active < 0 ? -1 : active - 1);
		else if (isOpen && event.key === "Escape") close();
		else if (event.key === "Enter") {		// 메일이 보내지지 않도록 항상 막는다
			if (isOpen && active >= 0) pick(found[active]);
			else commit();
		} else if (event.key === "Tab" && !event.shiftKey && isOpen && active >= 0) {
			pick(found[active]);
			return;		// 다음 칸으로 이동
		} else if ((event.key === "Backspace" || event.key === "ArrowLeft") && last && !input.selectionStart && !input.selectionEnd) last.focus();
		else return;
		event.preventDefault();
	});

	chips.addEventListener("keydown", function(event) {
		const chip = event.target;
		if (!chip.item) return;
		const prev = chip.previousElementSibling, next = chip.nextElementSibling;		// 마지막 항목의 다음은 입력칸
		if (event.key === "ArrowLeft") (prev || chip).focus();
		else if (event.key === "ArrowRight") next.focus();
		else if (event.key === "Delete" || event.key === "Backspace") {
			remove(chip);
			(event.key === "Backspace" && prev || next).focus();
		} else if (event.key === "Enter" || event.key === "F2") edit(chip);
		else return;
		event.preventDefault();
	});
	chips.addEventListener("dblclick", function(event) {
		const chip = event.target.closest(".mailChip");
		if (chip && !event.target.closest("button")) edit(chip);
	});
	chips.addEventListener("click", function(event) {
		const chip = event.target.closest(".mailChip");
		if (chip && event.target.closest("button")) remove(chip);
		if (!chip || !chip.isConnected) input.focus();
	});
	// 누르는 순간 입력칸이 포커스를 잃으면 목록이 닫힌다
	list.addEventListener("mousedown", function(event) { event.preventDefault(); });
	list.addEventListener("click", function(event) {
		const row = event.target.closest("li");
		if (row) pick(found[Array.from(list.children).indexOf(row)]);
	});

	function set(newItems) {
		fn_els(".mailChip", chips).forEach(function(chip) { chip.remove(); });
		items = [];
		newItems.forEach(add);
		save();
	}

	const start = hidden.value;
	set([]);
	fn_mailSplit(start).forEach(addText);
	return {
		set: set,
		get: function() { return items.slice(); },
		// 보내기 전의 확인. 입력하던 글자도 항목으로 만든다. 문제가 있으면 안내하고 false
		check: function(required) {
			commit();
			const wrong = fn_el(".mailChip.invalid", chips);
			if (!wrong && (items.length || !required)) return true;
			fn_alert(wrong ? fn_t("메일 주소를 확인해 주세요: %s", wrong.item.address) : fn_t("%s을(를) 입력해주세요.", required));
			(wrong || input).focus();
			return false;
		}
	};
}

// 메일함의 이름. 받은 메일처럼 역할이 있는 메일함은 서버가 한국어 이름을 보낸다
function fn_mailFolder(folder) {
	return folder.role ? fn_t(folder.text) : folder.text;
}

function fn_mailSize(size) {
	return size < 1024 ? size + "B" : size < 1024 * 1024 ? Math.round(size / 1024) + "KB" : (size / 1024 / 1024).toFixed(1) + "MB";
}

// 날짜. short: 목록용. 오늘이면 시각만
function fn_mailDate(value, short) {
	const date = new Date(value);
	if (!value || isNaN(date)) return "";
	const two = function(no) { return String(no).padStart(2, "0"); };
	const time = two(date.getHours()) + ":" + two(date.getMinutes());
	if (short && date.toDateString() === new Date().toDateString()) return time;
	return (short ? String(date.getFullYear()).slice(2) : date.getFullYear()) + "-" + two(date.getMonth() + 1) + "-" + two(date.getDate()) + " " + time;
}

// 오류 안내. 입력 오류(400)는 fn_ajax에서 이미 안내했다
function fn_mailError(error, target) {
	console.error(error);
	if (error.status === 400) return;
	const text = error.status === 401 ? fn_t("로그인 시간이 만료되었습니다. 다시 로그인해 주세요.") : error.status ? fn_t("처리하지 못했습니다. (%s)", error.status) : error.message;
	if (!target) {
		fn_alert(text);
		return;
	}
	target = fn_el(target);
	target.textContent = text;
	target.style.display = "";
}
