/**
 * 메신저 화면 (Messenger.jsp). 메뉴에서 연 화면과 화면 옆에 띄운 창(notify.js의 #msgPanel)에서 함께 쓴다.
 * 이 파일은 한 번 불러오면 계속 남으므로 상태는 모두 gwMessenger() 안에 두고, 화면을 떠날 때 destroy()로 해제한다.
 *
 * 메시지: 50건씩 조회하고, 위아래로 스크롤하면 이어서 조회한다. 화면에는 MAX_ITEMS건까지만 둔다.
 * hasNew가 true면 최근까지 불러오지 않은 상태(지난 대화를 보는 중)이다. 이때 받은 새 메시지는 표시하지 않고 버튼으로 알린다.
 * 번호(mmno) 순서로 끼워 넣으므로 순서가 바뀌거나 두 번 받아도 된다.
 * 사용자가 입력한 값은 textContent로만 표시한다.
 */
function gwMessenger(opts) {
	const MAX_ITEMS = 300, NEAR = 250, FILE_MAX = 100000000, FILE_COUNT = 20;
	const EMOJI = {"1": ["👍", fn_t("좋아요")], "2": ["✅", fn_t("확인")], "3": ["❤️", fn_t("하트")], "4": ["😄", fn_t("웃음")], "5": ["😮", fn_t("놀람")], "6": ["🙏", fn_t("감사")]};
	const STATE = {busy: fn_t("방해 금지"), leave: fn_t("휴가"), meeting: fn_t("일정 중"), away: fn_t("자리 비움")};
	const SHARE = {boardRead: ["fa fa-clipboard-list", fn_t("게시글")], signDocRead: ["fa fa-pen-to-square", fn_t("결재 문서")], scheduleRead: ["fa fa-calendar-days", fn_t("일정")], taskRead: ["fa fa-list-check", fn_t("업무")], projectRead: ["fa fa-diagram-project", fn_t("프로젝트")]};
	const IMAGE = /\.(png|jpe?g|gif|webp|bmp)$/i, WEEK = "일월화수목금토";

	const host = fn_isLayer() ? parent : window, push = host.gwPush, myno = opts.userno;
	const root = fn_el("#msgRoot"), listEl = fn_el("#msgList"), input = fn_el("#mmcontents");
	let alive = true;
	const offs = [];

	// 대화방 목록
	const rooms = new Map();
	let hasMoreRooms = false;
	const status = {};
	let users = null, roomTimer = null;
	// 열린 대화방
	let room = null, members = [], items = [], hasOld = false, hasNew = false, loading = false, pending = [], seq = 0;
	let stuck = true, newCount = 0, lineNo = 0, reading = false, drawer = null;
	// 입력
	const outbox = new Map();
	let sendChain = Promise.resolve();
	const files = new Map();
	let upload = null, compose = null, picks = {};
	let menuMsg = null, inviting = false, target = null;

	function on(el, type, func, options) {
		el.addEventListener(type, func, options);
		offs.push(function() { el.removeEventListener(type, func, options); });
	}
	function btn(html, text, func) {
		const el = fn_new(html, text);
		el.type = "button";
		el.addEventListener("click", func);
		return el;
	}
	function icon(name) {
		return fn_new("<i class='" + name + " fa-fw' aria-hidden='true'></i>");
	}
	function ajax(url, data, options) {
		return fn_ajax(url, data, options).then(function(result) { return alive ? result : new Promise(function() {}); });
	}
	function get(url, data, options) {
		return ajax(url, data, Object.assign({}, options, {method: "get"}));
	}
	// 오류는 fn_ajax가 안내한다(400, 401). 나머지는 여기서 안내한다
	function failed(error) {
		if (error.status !== 400 && error.status !== 401) {
			console.error(error);
			fn_alert(fn_t("처리하지 못했습니다. 잠시 뒤에 다시 시도해 주세요."));
		}
	}
	// 이름을 정하지 않은 대화방
	function titleOf(r) {
		return /^(나와의 대화|그룹 대화)$/.test(r.mrtitle) ? fn_t(r.mrtitle) : r.mrtitle;
	}
	// 목록과 답장에 줄여서 표시하는 글. 서버가 만든 안내만 번역한다
	function shortText(text) {
		return /^(회수한 메시지입니다\.|보관 기간이 지난 메시지입니다\.|\[(파일|공유)\] .*|이제 .* 초대할 수 있습니다\.|.+님이 .+습니다\.)$/s.test(text) ? fn_tr(text) : text;
	}
	function dayText(date) {
		const d = new Date(date.slice(0, 10) + "T00:00:00");
		return fn_t("%s년 %s월 %s일 %s요일", d.getFullYear(), d.getMonth() + 1, d.getDate(), fn_t("요일|" + WEEK[d.getDay()]));
	}
	function today() {
		const d = new Date();
		return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
	}
	function photo(name, title) {
		const img = fn_new("<img class='msgPhoto' alt='' loading='lazy'>");
		img.src = name ? "fileDownload?downname=" + encodeURIComponent(name) : "images/noPhoto.svg";
		img.addEventListener("error", function() { if (!/noPhoto/.test(img.src)) img.src = "images/noPhoto.svg"; });
		if (title) img.title = title;
		return img;
	}
	function fileSize(size) {
		return size >= 1048576 ? (size / 1048576).toFixed(1) + "MB" : Math.ceil(size / 1024).toLocaleString() + "KB";
	}

	/* =============================================================== 접속 상태 */
	function mark(userno) {
		const el = fn_new("<span class='onlineMark'></span>");
		el.dataset.status = userno;
		setMark(el);
		return el;
	}
	function setMark(el) {
		const s = status[el.dataset.status] || {};
		el.className = "onlineMark" + (s.online ? " on" : "") + (s.state ? " " + s.state : "");
		el.title = STATE[s.state] || (s.online ? fn_t("접속 중") : fn_t("접속하지 않음"));
	}
	function askStatus() {
		const nos = new Set(members.map(function(m) { return m.userno; }));
		rooms.forEach(function(r) { if (r.otherno) nos.add(r.otherno); });
		if (nos.size) push.send({type: "status", users: Array.from(nos)});
	}
	function showStatus() {
		fn_els("[data-status]", root).forEach(setMark);
		const other = room && room.mrtype === "1" && status[room.otherno];
		fn_el("#roomState").textContent = other ? STATE[other.state] || "" : "";
	}

	/* =============================================================== 대화방 목록 */
	function loadRooms(more) {
		return get("messengerRooms", {offset: more ? rooms.size : 0}, {quiet: true}).then(function(result) {
			if (!more) rooms.clear();
			result.rooms.forEach(function(r) { rooms.set(r.mrno, r); });
			hasMoreRooms = result.hasMore;
			if (room && rooms.has(room.mrno)) room = rooms.get(room.mrno);
			showRooms();
			askStatus();
		});
	}
	// 방 하나만 다시 조회한다
	function loadRoom(mrno) {
		return get("messengerRooms", {mrno: mrno}, {quiet: true}).then(function(result) {
			rooms.set(mrno, result.rooms[0]);
			if (room && room.mrno === mrno) {
				room = result.rooms[0];
				showHead();
			}
			showRooms();
			return result.rooms[0];
		}, function(error) {
			if (error.status === 400) rooms.delete(mrno);
			showRooms();
			throw error;
		});
	}
	function sortRooms() {
		return Array.from(rooms.values()).sort(function(a, b) {
			return (b.pinyn === "Y") - (a.pinyn === "Y") || (b.lastdate || "").localeCompare(a.lastdate || "") || b.lastno - a.lastno;
		});
	}
	function showRooms() {
		clearTimeout(roomTimer);
		roomTimer = setTimeout(function() { if (alive) drawRooms(); });		// 여러 건을 받아도 한 번만 그린다
	}
	function drawRooms() {
		const list = fn_el("#roomList"), keyword = fn_el("#roomKeyword").value.trim();
		if (keyword) {
			finder(list, keyword, function(r) { openRoom(r.mrno); }, function(user) { openUser(user.userno); });
			return;
		}
		const top = list.scrollTop, nodes = sortRooms().map(function(r) { return roomItem(r, function() { openRoom(r.mrno); }); });
		if (!nodes.length) nodes.push(fn_new("<div class='p-3 text-muted'></div>", fn_t("대화방이 없습니다. 위에서 이름을 찾아 대화를 시작하세요.")));
		if (hasMoreRooms) nodes.push(btn("<button class='btn btn-link w-100'></button>", fn_t("더 보기"), function() { loadRooms(true).catch(failed); }));
		list.replaceChildren.apply(list, nodes);
		list.scrollTop = top;
	}
	function roomItem(r, func) {
		const el = btn("<button class='msgRoomItem'></button>", null, func), text = fn_new("<div class='msgRoomText'></div>"), head = fn_new("<div class='msgRoomHead'></div>"), last = fn_new("<div class='msgRoomHead small text-muted'></div>");
		el.classList.toggle("active", !!room && r.mrno === room.mrno);
		if (r.mrtype === "1") el.append(photo(r.photo));
		else {
			const type = fn_new("<span class='msgPhoto msgPhotoIcon'></span>");
			type.append(icon(r.mrtype === "3" ? "fa fa-bookmark" : r.srctype === "D" ? "fa fa-building" : r.srctype === "P" ? "fa fa-diagram-project" : "fa fa-users"));
			el.append(type);
		}
		if (r.mrtype === "1") head.append(mark(r.otherno));
		head.append(fn_new("<strong class='text-truncate'></strong>", titleOf(r)));
		if (r.mrtype === "2") head.append(fn_new("<span class='small text-muted'></span>", r.membercnt));
		if (r.pinyn === "Y") head.append(fn_new("<i class='fa fa-thumbtack small text-muted' title='" + fn_t("고정") + "'></i>"));
		if (r.alertyn !== "Y") head.append(fn_new("<i class='fa fa-bell-slash small text-muted' title='" + (r.alertyn === "M" ? fn_t("멘션만 알림") : fn_t("알림 끔")) + "'></i>"));
		head.append(fn_new("<span class='msgRoomDate small text-muted'></span>", !r.lastdate ? "" : r.lastdate.slice(0, 10) === today() ? r.lastdate.slice(11, 16) : r.lastdate.slice(5, 10)));
		const draft = r.mrno !== (room && room.mrno) && getDraft(r.mrno);
		if (draft) last.append(fn_new("<span class='text-danger'></span>", fn_t("[작성 중]")));
		last.append(fn_new("<span class='text-truncate'></span>", draft || shortText(r.lastmsg || "")));
		if (r.mention > 0) last.append(fn_new("<span class='badge text-bg-warning ms-auto' title='" + fn_t("나를 부른 메시지") + "'></span>", "@"));
		if (r.unread > 0) last.append(fn_new("<span class='badge " + (r.alertyn === "N" ? "text-bg-secondary" : "text-bg-danger") + (r.mention > 0 ? "" : " ms-auto") + "'></span>", r.unread > 999 ? "999+" : r.unread));
		text.append(head, last);
		el.append(text);
		return el;
	}

	// 직원은 한 번만 받아서 화면에서 거른다
	function loadUsers() {
		if (!users) {
			users = [];
			get("userNameList", null, {quiet: true}).then(function(result) {
				users = result.filter(function(u) { return u.userno !== myno; });
				showRooms();
				if (target) target.draw();
			}, function() { users = null; });
		}
		return users;
	}
	// 이름으로 대화방과 사람 찾기. 불러오지 않은 방과 참여자의 이름은 서버에서 찾는다(Enter)
	function finder(list, keyword, onRoom, onUser) {
		const word = keyword.toLowerCase(), nodes = [];
		const foundRooms = sortRooms().filter(function(r) { return titleOf(r).toLowerCase().indexOf(word) >= 0; });
		const foundUsers = loadUsers().filter(function(u) { return u.usernm.toLowerCase().indexOf(word) >= 0 || (u.deptnm || "").toLowerCase().indexOf(word) >= 0; }).slice(0, 30);
		if (foundRooms.length) nodes.push(fn_new("<div class='msgSection'></div>", fn_t("대화방")));
		foundRooms.forEach(function(r) { nodes.push(roomItem(r, function() { onRoom(r); })); });
		if (foundUsers.length) nodes.push(fn_new("<div class='msgSection'></div>", fn_t("사람")));
		foundUsers.forEach(function(u) {
			const el = btn("<button class='msgRoomItem'></button>", null, function() { onUser(u); }), text = fn_new("<div class='msgRoomText'></div>");
			text.append(fn_new("<strong></strong>", u.usernm), fn_new("<div class='small text-muted'></div>", [u.deptnm, u.userpos].filter(Boolean).join(" · ")));
			el.append(text);
			nodes.push(el);
		});
		const more = btn("<button class='btn btn-link w-100'></button>", fn_t("참여자의 이름으로 대화방 찾기"), function() { findRooms(list, keyword, onRoom); });
		nodes.push(more);
		list.replaceChildren.apply(list, nodes);
	}
	function findRooms(list, keyword, onRoom) {
		get("messengerRooms", {keyword: keyword}).then(function(result) {
			const nodes = result.rooms.map(function(r) { return roomItem(r, function() { onRoom(r); }); });
			nodes.unshift(fn_new("<div class='msgSection'></div>", nodes.length ? fn_t("'%s' 대화방", keyword) : fn_t("'%s' 대화방이 없습니다.", keyword)));
			list.replaceChildren.apply(list, nodes);
		}).catch(failed);
	}
	function openUser(userno) {
		return ajax("messengerRoomSave", {members: userno}).then(function(result) { return openRoom(result.mrno); }).catch(failed);
	}

	/* =============================================================== 대화방 열기 */
	// around: 이 메시지로 이동
	function openRoom(mrno, around) {
		saveDraft();
		cancelCompose();
		closeMenu();
		closeDrawer();
		if (fn_el("#roomKeyword").value) fn_val("#roomKeyword", "");
		const no = ++seq;
		reset();
		room = rooms.get(mrno) || {mrno: mrno, mrtitle: "", mrtype: ""};
		members = [];
		lineNo = 0;
		push.room = mrno;
		root.classList.add("opened");
		fn_show("#msgEmpty", false);
		fn_el("#roomDiv").style.display = "flex";
		showHead();
		showNotice(null);
		showFiles();
		fn_val(input, getDraft(mrno));
		fitInput();
		loading = true;
		// 읽지 않은 것이 많으면 읽던 곳부터 보여준다
		const known = rooms.get(mrno), from = around || (known && known.unread > 40 && known.readno ? known.readno : null);
		return get("messengerMessages", {mrno: mrno, around: from, info: "Y"}, {quiet: true}).then(function(result) {
			if (no !== seq) return;
			loading = false;
			setInfo(result);
			const me = members.find(function(m) { return m.userno === myno; }), last = result.messages[result.messages.length - 1];
			if (me && last && me.readno < last.mmno && me.readno >= me.joinno && me.readno > 0) lineNo = me.readno;
			hasOld = result.hasOld;
			hasNew = result.hasNew;
			insert(result.messages);
			mergePending();
			showOutbox();
			const line = fn_el(".msgLine", listEl);
			if (around) jump(around);
			else if (line && listEl.scrollHeight - line.offsetTop > listEl.clientHeight) {
				listEl.scrollTop = line.offsetTop - 10;
				stuck = false;
			} else toBottom();
			showNew();
			read();
			fill();
			if (!("ontouchstart" in window)) input.focus();
			showRooms();
			askStatus();
		}).catch(function(error) {
			if (no !== seq) return;
			loading = false;
			if (error.status === 400) closeRoom();
			else listEl.replaceChildren(btn("<button class='btn btn-light d-block mx-auto my-3'></button>", fn_t("불러오지 못했습니다. 다시 시도"), function() { openRoom(mrno, around); }));
		});
	}
	function reset() {
		items = [];
		pending = [];
		hasOld = hasNew = loading = false;
		stuck = true;
		newCount = 0;
		listEl.replaceChildren();
		showNew();
	}
	function closeRoom() {
		saveDraft();
		seq++;
		reset();
		room = null;
		push.room = null;
		members = [];
		closeDrawer();
		root.classList.remove("opened");
		fn_show("#msgEmpty", true);
		fn_el("#roomDiv").style.display = "none";
		showRooms();
	}
	function setInfo(result) {
		room = result.room;
		rooms.set(room.mrno, room);
		members = result.members;
		members.forEach(function(m) { status[m.userno] = m.status; });
		showHead();
		showNotice(result.notice);
	}
	function loadInfo() {
		const no = seq;
		return get("messengerInfo", {mrno: room.mrno}, {quiet: true}).then(function(result) {
			if (no !== seq) return;
			setInfo(result);
			decorate();
			showRooms();
			if (drawer === "info") showInfo();
		});
	}
	function isManager() {
		return room.mrtype === "2" && !room.srctype && room.mmrole === "M";
	}
	function canSend() {
		return room.activeyn !== "N";
	}
	function showHead() {
		const el = fn_el("#roomTitle");
		el.replaceChildren();
		if (room.mrtype === "1") el.append(mark(room.otherno));
		el.append(fn_new("<strong></strong>", titleOf(room)));
		fn_el("#roomCount").textContent = room.mrtype === "2" ? fn_t("%s명", room.membercnt) : "";
		fn_show("#msgStop", !canSend());
		fn_show("#msgInput", canSend());
		showStatus();
	}
	function showNotice(notice) {
		const bar = fn_el("#msgNotice");
		fn_show(bar, !!notice);
		if (!notice) return;
		fn_el("span", bar).textContent = (notice.mmtype === "F" ? fn_t("[파일]") + " " : "") + notice.mmcontents;
		bar.title = notice.usernm + " · " + notice.insertdate;
		bar.dataset.no = notice.mmno;
	}

	/* =============================================================== 메시지 불러오기 */
	function load(param) {
		if (loading || !room) return Promise.resolve();
		loading = true;
		const no = seq;
		return get("messengerMessages", Object.assign({mrno: room.mrno}, param), {quiet: true}).then(function(result) {
			if (no !== seq) return;
			loading = false;
			keep(function() {
				if (param.before) hasOld = result.hasOld;
				if (param.after) hasNew = result.hasNew;
				insert(result.messages);
				trim(param.before ? "end" : "start");
			});
			mergePending();
			showNew();
			read();
			fill();
		}, function() {
			if (no === seq) loading = false;		// 다시 스크롤하면 시도한다
		});
	}
	// 스크롤이 끝에 가까우면 이어서 불러온다
	function fill() {
		if (loading || !items.length) return;
		if (hasNew && listEl.scrollHeight - listEl.scrollTop - listEl.clientHeight < NEAR) load({after: items[items.length - 1].msg.mmno});
		else if (hasOld && listEl.scrollTop < NEAR) load({before: items[0].msg.mmno});
	}
	// 불러오는 동안 받은 새 메시지
	function mergePending() {
		const list = pending;
		pending = [];
		list.forEach(receive);
	}
	// 보던 메시지의 위치를 유지하면서 func를 실행한다
	function keep(func) {
		if (stuck && !hasNew) {
			func();
			if (!hasNew) toBottom();
			return;
		}
		const top = listEl.scrollTop, anchor = items.find(function(item) { return item.el.offsetTop + item.el.offsetHeight > top; });
		const offset = anchor ? anchor.el.offsetTop - top : 0;
		func();
		if (anchor && anchor.el.isConnected) listEl.scrollTop = anchor.el.offsetTop - offset;
		stuck = isBottom();
	}
	function trim(side) {
		while (items.length > MAX_ITEMS) {
			if (side === "end") {
				items.pop().el.remove();
				hasNew = true;
			} else {
				items.shift().el.remove();
				hasOld = true;
			}
		}
		decorate();
	}
	// 최근 대화로 돌아간다
	function openLatest() {
		const no = ++seq;
		reset();
		loading = true;
		return get("messengerMessages", {mrno: room.mrno, info: "Y"}, {quiet: true}).then(function(result) {
			if (no !== seq) return;
			loading = false;
			setInfo(result);
			hasOld = result.hasOld;
			insert(result.messages);
			mergePending();
			showOutbox();
			toBottom();
			showNew();
			read();
			fill();
		}, function(error) {
			if (no !== seq) return;
			loading = false;
			if (error.status === 400) closeRoom();
			else listEl.replaceChildren(btn("<button class='btn btn-light d-block mx-auto my-3'></button>", fn_t("불러오지 못했습니다. 다시 시도"), openLatest));
		});
	}
	// 연결이 끊긴 동안 바뀐 것(새 메시지, 회수, 수정)을 반영하도록 보던 곳을 다시 불러온다
	function reload() {
		if (!room) return;
		if (!items.length) {
			openRoom(room.mrno);
			return;
		}
		if (stuck && !hasNew) {
			openLatest();
			return;
		}
		const top = listEl.scrollTop, item = items.find(function(i) { return i.el.offsetTop + i.el.offsetHeight > top; }) || items[0];
		const offset = item.el.offsetTop - top, mmno = item.msg.mmno, no = ++seq;
		loading = true;
		get("messengerMessages", {mrno: room.mrno, around: mmno, info: "Y"}, {quiet: true}).then(function(result) {
			if (no !== seq) return;
			const keepPending = pending;
			reset();
			setInfo(result);
			hasOld = result.hasOld;
			hasNew = result.hasNew;
			insert(result.messages);
			pending = keepPending;
			mergePending();
			showOutbox();
			const same = find(mmno);
			if (same) listEl.scrollTop = same.el.offsetTop - offset;
			stuck = isBottom();
			showNew();
			fill();
		}, function() { if (no === seq) loading = false; });
	}
	// 메시지로 이동. 불러오지 않았으면 그 앞뒤를 불러온다
	function goTo(mmno) {
		if (find(mmno)) jump(mmno);
		else openRoom(room.mrno, mmno);
	}
	function jump(mmno) {
		const item = find(mmno);
		if (!item) {
			toBottom();
			return;
		}
		listEl.scrollTop = item.el.offsetTop - listEl.clientHeight / 3;
		stuck = isBottom();
		item.el.classList.remove("flash");
		void item.el.offsetWidth;		// 다시 눌러도 표시한다
		item.el.classList.add("flash");
	}
	function find(mmno) {
		return items.find(function(item) { return item.msg.mmno === Number(mmno); });
	}

	/* =============================================================== 메시지 표시 */
	// 번호 순서로 끼워 넣는다. 이미 있으면 내용만 바꾼다
	function insert(list) {
		list.forEach(function(msg) {
			let at = items.length;
			while (at > 0 && items[at - 1].msg.mmno > msg.mmno) at--;
			const old = at > 0 && items[at - 1].msg.mmno === msg.mmno ? items[at - 1] : null;
			if (old) {
				old.msg = msg;
				redraw(old);
				return;
			}
			const item = {msg: msg, el: fn_new("<div class='msgRow'></div>")};
			draw(item);
			listEl.insertBefore(item.el, at < items.length ? items[at].el : fn_el(".msgRow.sending", listEl));
			items.splice(at, 0, item);
			if (msg.clientid && outbox.has(msg.clientid) && msg.userno === myno) removeOut(msg.clientid);
		});
		decorate();
	}
	function redraw(item) {
		draw(item);
		decorate();
	}

	// 날짜, 묶음, 읽지 않은 수처럼 앞뒤 메시지에 따라 달라지는 것
	function decorate() {
		let before = null, lined = false;
		items.forEach(function(item) {
			const msg = item.msg, el = item.el, day = !before || before.insertdate.slice(0, 10) !== msg.insertdate.slice(0, 10);
			fn_els(":scope > .msgDay, :scope > .msgLine", el).forEach(function(old) { old.remove(); });
			const line = !lined && lineNo && msg.mmno > lineNo && before;
			if (line) {
				lined = true;
				el.prepend(fn_new("<div class='msgLine'></div>", fn_t("여기까지 읽었습니다.")));
			}
			if (day) el.prepend(fn_new("<div class='msgDay'></div>", dayText(msg.insertdate)));
			el.classList.toggle("cont", !day && !line && before.mmtype !== "S" && before.userno === msg.userno && before.insertdate === msg.insertdate);
			const count = fn_el(".msgUnread", el);
			if (count) {
				const no = unreadMembers(msg).length;
				count.textContent = no || "";
				count.hidden = !no;
			}
			before = msg;
		});
	}
	function unreadMembers(msg) {
		return members.filter(function(m) { return m.userno !== msg.userno && m.activeyn === "Y" && m.joinno < msg.mmno && m.readno < msg.mmno; });
	}

	function draw(item) {
		const msg = item.msg, el = item.el, mine = msg.userno === myno, deleted = msg.deleteflag === "Y";
		el.replaceChildren();
		el.dataset.no = msg.mmno;
		if (msg.mmtype === "S") {
			el.append(fn_new("<div class='msgSystem small text-muted'></div>", fn_tr(msg.mmcontents)));
			return;
		}
		el.classList.toggle("mine", mine);
		el.classList.toggle("mention", !deleted && !mine && isMentioned(msg));
		const box = fn_new("<div class='msgItem'></div>"), body = fn_new("<div class='msgText'></div>"), line = fn_new("<div class='msgBody'></div>"), info = fn_new("<div class='msgInfo small text-muted'></div>");
		if (!mine) {
			el.append(photo(msg.photo, msg.usernm));
			box.append(fn_new("<div class='msgName small'></div>", msg.usernm));
		}
		if (deleted) {
			body.textContent = fn_t("회수한 메시지입니다.");
			body.classList.add("text-muted");
		} else {
			if (msg.fwdflag === "Y") body.append(fn_new("<div class='small text-muted'><i class='fa fa-share fa-fw'></i> " + fn_t("전달한 메시지") + "</div>"));
			if (msg.replyno) {
				const quote = btn("<button class='msgQuote small'></button>", null, function() { goTo(msg.replyno); });
				quote.append(fn_new("<strong></strong>", msg.replynm || ""), fn_new("<div class='text-truncate'></div>", shortText(msg.replytext)));
				body.append(quote);
			}
			if (msg.mmtype === "F") drawFile(body, msg);
			else if (msg.mmtype === "C") drawCard(body, msg);
			else linkText(body, msg.mmcontents);
		}
		info.append(fn_new("<span class='msgUnread' title='" + fn_t("읽지 않은 사람") + "' hidden></span>"), fn_new("<span class='msgTime'></span>", (msg.editdate && !deleted ? fn_t("수정됨") + " " : "") + msg.insertdate.slice(11, 16)));
		if (msg.markyn === "Y" && !deleted) info.append(fn_new("<i class='fa fa-bookmark' title='" + fn_t("책갈피") + "'></i>"));
		line.append(body, info);
		if (!deleted) {
			const more = btn("<button class='msgMore' title='" + fn_t("메뉴") + "' aria-label='" + fn_t("메시지 메뉴") + "'></button>", "⋯", function(e) { openMenu(msg, more.getBoundingClientRect(), true); e.stopPropagation(); });
			line.append(more);
		}
		box.append(line);
		if (msg.reactions && !deleted) {
			const reacts = fn_new("<div class='msgReacts'></div>");
			Object.keys(msg.reactions).forEach(function(key) {
				if (!EMOJI[key]) return;
				const nos = msg.reactions[key], el2 = btn("<button></button>", EMOJI[key][0] + " " + nos.length, function() { react(msg, key); });
				el2.classList.toggle("on", nos.indexOf(myno) >= 0);
				el2.title = nos.map(nameOf).join(", ");
				reacts.append(el2);
			});
			box.append(reacts);
		}
		el.append(box);
	}
	function nameOf(userno) {
		const member = members.find(function(m) { return m.userno === userno; });
		return member ? member.usernm : fn_t("나간 사람");
	}
	function isMentioned(msg) {
		if (msg.mmtype !== "T" || !room || room.mrtype !== "2") return false;
		const me = members.find(function(m) { return m.userno === myno; });
		return msg.mmcontents.indexOf("@전체") >= 0 || (!!me && msg.mmcontents.indexOf("@" + me.usernm) >= 0);
	}
	function drawFile(body, msg) {
		const url = "fileDownload?filename=" + encodeURIComponent(msg.mmcontents) + "&downname=" + encodeURIComponent(msg.realname);
		const link = fn_new("<a class='msgFile' download></a>");
		link.href = url;
		link.append(icon("fa fa-file-arrow-down"), fn_new("<span></span>", msg.mmcontents), fn_new("<span class='small text-muted text-nowrap'></span>", fileSize(msg.filesize || 0)));
		if (!IMAGE.test(msg.mmcontents)) {
			body.append(link);
			return;
		}
		const button = btn("<button class='msgImageBtn'></button>", null, function() { openImage(msg); }), img = fn_new("<img class='msgImage' loading='lazy'>");
		img.alt = msg.mmcontents;
		img.src = "messengerThumb?mmno=" + msg.mmno;
		img.addEventListener("error", function() { button.replaceWith(link); });		// 깨진 그림
		button.append(img);
		body.append(button);
	}
	function drawCard(body, msg) {
		const type = SHARE[(msg.mmurl || "").split("?")[0]] || ["fa fa-link", fn_t("공유")];
		const card = btn("<button class='msgCard'></button>", null, function() { openUrl(msg.mmurl); }), text = fn_new("<span class='text-start'></span>");
		text.append(fn_new("<span class='small text-muted d-block'></span>", type[1]), fn_new("<strong></strong>", msg.mmcontents));
		card.append(icon(type[0]), text);
		body.append(card);
	}
	// 읽기 화면을 별창으로 연다. 이미 열려 있으면 그 별창에서 바꾼다. 프로젝트는 본문에 표시한다
	function openUrl(url) {
		if (/^projectRead\?/.test(url) && !host.fn_el(".layerPopup")) {
			if (host.innerWidth < 768) host.fn_closeMessenger();		// 좁은 화면에서는 대화창이 본문을 가린다
			host.fn_go(url);
			return;
		}
		const frame = host.fn_el(".layerPopup .layerFrame");
		if (frame) frame.src = url;
		else host.fn_openLayer(url);
	}

	// 주소는 링크로, 부른 이름은 굵게 표시한다. keyword: 검색어 표시
	function linkText(el, text, keyword) {
		const names = room && room.mrtype === "2" ? members.map(function(m) { return m.usernm; }).concat("전체") : [];
		const esc = function(str) { return str.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"); };
		const parts = ["https?:\\/\\/[^\\s<>\"']+"];
		if (names.length) parts.push("@(?:" + names.sort(function(a, b) { return b.length - a.length; }).map(esc).join("|") + ")");
		if (keyword) parts.push(esc(keyword));
		const regex = new RegExp(parts.join("|"), "gi");
		let last = 0, match;
		while ((match = regex.exec(text))) {
			let word = match[0], node;
			if (/^https?:/i.test(word)) {
				word = word.replace(/[.,;:!?)\]}]+$/, "");
				regex.lastIndex = match.index + word.length;
				node = fn_new("<a target='_blank' rel='noopener noreferrer'></a>", word);
				node.href = word;
				bindLink(node);
			} else node = fn_new(word[0] === "@" ? "<span class='msgMention'></span>" : "<mark></mark>", word);
			el.append(text.slice(last, match.index), node);
			last = match.index + word.length;
		}
		el.append(text.slice(last));
	}
	// 이 그룹웨어의 읽기 화면이면 별창으로 연다
	function bindLink(link) {
		if (link.origin !== location.origin || !/Read$/.test(link.pathname)) return;
		link.addEventListener("click", function(e) {
			e.preventDefault();
			openUrl(link.href);
		});
	}

	/* =============================================================== 스크롤과 읽음 */
	function isBottom() {
		return listEl.scrollHeight - listEl.scrollTop - listEl.clientHeight < 40;
	}
	function toBottom() {
		listEl.scrollTop = listEl.scrollHeight;
		stuck = true;
	}
	function showNew() {
		const button = fn_el("#msgNewBtn");
		if (stuck && !hasNew) newCount = 0;
		fn_show(button, !!room && (hasNew || !stuck));
		button.classList.toggle("btn-primary", newCount > 0);
		button.classList.toggle("btn-light", !newCount);
		button.textContent = (newCount ? fn_t("새 메시지 %s", newCount) : fn_t("최근 대화로")) + " ↓";
	}
	// 최근 메시지까지 보고 있을 때만 읽음 처리한다
	function read() {
		if (!room || !items.length || reading || loading || hasNew || !stuck || !push.isActive()) return;
		const me = members.find(function(m) { return m.userno === myno; }), last = items[items.length - 1].msg.mmno;
		if (!me || me.readno >= last) return;
		const mrno = room.mrno;
		reading = true;
		ajax("messengerReadSave", {mrno: mrno, mmno: last}, {quiet: true}).then(function() {
			reading = false;
			me.readno = Math.max(me.readno, last);
			setRead(mrno, last);
			read();		// 그 사이에 받은 메시지
		}, function() { reading = false; });
	}
	function setRead(mrno, readno) {
		const r = rooms.get(mrno);
		if (!r) return;
		r.readno = Math.max(r.readno, readno);
		if (readno >= r.lastno) r.unread = r.mention = 0;
		else if (!room || room.mrno !== mrno) loadRoom(mrno).catch(function() {});
		showRooms();
	}

	/* =============================================================== 서버에서 받은 내용 */
	function onPush(e) {
		const data = e.detail;
		let item;
		switch (data.push) {
		case "open":
			root.classList.remove("locked");
			fn_show("#msgState", false);
			if (data.retry) {
				loadRooms().catch(function() {});
				reload();
				retryOut();
			}
			askStatus();
			break;
		case "close":
			fn_show("#msgState", true);
			break;
		case "expired":		// 자리를 비운 사이에 다른 사람이 보지 못하게 한다
			root.classList.add("locked");
			break;
		case "active":
			read();
			askStatus();
			break;
		case "status":
			Object.assign(status, data.users);
			showStatus();
			break;
		case "message":
			updateRoom(data);
			if (room && data.message.mrno === room.mrno) receive(data.message);
			break;
		case "read":
			if (room && data.mrno === room.mrno) {
				members.forEach(function(m) { if (m.userno === data.userno) m.readno = Math.max(m.readno, data.readno); });
				decorate();
			}
			if (data.userno === myno) setRead(data.mrno, data.readno);
			break;
		case "edit":
			item = find(data.mmno);
			if (item) {
				item.msg.mmcontents = data.mmcontents;
				item.msg.editdate = data.editdate;
				keep(function() { redraw(item); });
			}
			setLast(data.mrno, data.mmno, data.mmcontents.slice(0, 50));
			break;
		case "recall":
			recalled(data);
			break;
		case "react":
			item = find(data.mmno);
			if (item) {
				item.msg.reactions = data.reactions;
				keep(function() { redraw(item); });
			}
			break;
		case "out":
			rooms.delete(data.mrno);
			if (room && room.mrno === data.mrno) closeRoom();
			showRooms();
			break;
		case "goto":
			if (data.share) openPicker("share", {url: data.share, title: data.title || ""});
			else if (data.userno) openUser(data.userno);
			else if (data.mrno && (!room || room.mrno !== data.mrno)) openRoom(data.mrno);
			break;
		}
	}
	function updateRoom(data) {
		const msg = data.message, r = rooms.get(msg.mrno);
		if (!r) {		// 새 방, 숨긴 방, 아직 불러오지 않은 방
			loadRoom(msg.mrno).then(askStatus, function() {});
			return;
		}
		if (msg.mmno <= r.lastno) return;
		r.lastno = msg.mmno;
		r.lastdate = msg.insertdate;
		r.lastmsg = (msg.mmtype === "F" ? "[파일] " : msg.mmtype === "C" ? "[공유] " : "") + msg.mmcontents.slice(0, 50);
		if (msg.userno !== myno && msg.mmtype !== "S") {
			r.unread++;
			if (data.mention) r.mention++;
		}
		if (msg.mmtype === "S" && (!room || room.mrno !== msg.mrno)) loadRoom(msg.mrno).catch(function() {});		// 이름과 참여자가 바뀜
		showRooms();
	}
	function setLast(mrno, mmno, text) {
		const r = rooms.get(mrno);
		if (!r || r.lastno !== mmno) return;
		r.lastmsg = text;
		showRooms();
	}
	// 열린 방의 새 메시지
	function receive(msg) {
		if (loading) {
			pending.push(msg);
			return;
		}
		if (msg.mmtype === "S") loadInfo().catch(function() {});
		if (hasNew) {		// 지난 대화를 보는 중
			if (msg.userno !== myno && msg.mmtype !== "S") newCount++;
			showNew();
			return;
		}
		if (items.length && items[0].msg.mmno > msg.mmno && hasOld) return;		// 불러오지 않은 이전 메시지
		const isNew = !find(msg.mmno);
		keep(function() { insert([msg]); });
		if (stuck) trim("start");
		else if (isNew && msg.userno !== myno && msg.mmtype !== "S") newCount++;
		if (stuck) toBottom();
		showNew();
		read();
	}
	function recalled(data) {
		const item = find(data.mmno);
		if (item) {
			item.msg.deleteflag = "Y";
			item.msg.mmcontents = item.msg.realname = item.msg.mmurl = null;
			keep(function() { redraw(item); });
			if (compose && compose.msg.mmno === data.mmno) cancelCompose();
			if (menuMsg && menuMsg.mmno === data.mmno) closeMenu();
		}
		items.forEach(function(other) {
			if (other.msg.replyno !== data.mmno) return;
			other.msg.replytext = fn_t("회수한 메시지입니다.");
			redraw(other);
		});
		if (fn_el("#msgNotice").dataset.no === String(data.mmno)) showNotice(null);
		const r = rooms.get(data.mrno);
		setLast(data.mrno, data.mmno, fn_t("회수한 메시지입니다."));
		if (r && r.unread && r.readno < data.mmno && item === undefined) loadRoom(data.mrno).catch(function() {});
	}

	/* =============================================================== 보내기 */
	function draftKey(mrno) {
		return "gwDraft:" + myno + ":" + mrno;
	}
	function getDraft(mrno) {
		return sessionStorage.getItem(draftKey(mrno)) || "";
	}
	// 방마다 작성하던 글을 따로 보관한다. 탭을 닫으면 없어진다
	function saveDraft() {
		if (!room || (compose && compose.type === "edit")) return;
		if (input.value.trim()) sessionStorage.setItem(draftKey(room.mrno), input.value);
		else sessionStorage.removeItem(draftKey(room.mrno));
	}
	function fitInput() {
		input.style.height = "auto";
		input.style.height = Math.min(input.scrollHeight + 2, 160) + "px";
		if (stuck) toBottom();
	}
	function newId() {
		const bytes = crypto.getRandomValues(new Uint32Array(3));
		return Date.now().toString(36) + "-" + Array.from(bytes, function(n) { return n.toString(36); }).join("");
	}

	function send() {
		if (!room || !canSend()) return;
		const text = input.value.trim(), mrno = room.mrno;
		if (compose && compose.type === "edit") {
			const msg = compose.msg;
			if (!text) return;
			if (text === msg.mmcontents) cancelCompose();
			else ajax("messengerEditSave", {mmno: msg.mmno, mmcontents: text}).then(function() { if (compose && compose.msg === msg) cancelCompose(); }).catch(failed);
			return;
		}
		if ((files.get(mrno) || []).length) sendFiles();
		if (!text) return;
		if (text.length > 2000) {
			fn_alert(fn_t("메시지는 2000자까지 보낼 수 있습니다."));
			return;
		}
		const out = {clientid: newId(), mrno: mrno, text: text, replyno: compose ? compose.msg.mmno : null, mentions: findMentions(text), state: "sending"};
		outbox.set(out.clientid, out);
		fn_val(input, "");
		picks = {};
		cancelCompose();
		saveDraft();
		fitInput();
		if (hasNew) openLatest();
		else {
			showOutbox();
			toBottom();
			showNew();
		}
		post(out);
	}
	// 순서대로 하나씩 보낸다. 응답을 받지 못하면 같은 번호(clientid)로 다시 보내므로 두 번 저장되지 않는다
	function post(out) {
		out.state = "sending";
		sendChain = sendChain.then(function() {
			if (!outbox.has(out.clientid)) return;
			return ajax("messengerSend", {mrno: out.mrno, mmcontents: out.text, replyno: out.replyno, mentions: out.mentions, clientid: out.clientid}).then(function(result) {
				removeOut(out.clientid);
				updateRoom({message: result.message});
				if (room && room.mrno === out.mrno) receive(result.message);
			}, function(error) {
				out.state = "failed";
				out.fatal = error.status === 400;
				showOutbox();
			});
		});
	}
	// 연결이 끊겨서 보내지 못한 것
	function retryOut() {
		outbox.forEach(function(out) { if (out.state === "failed" && !out.fatal) post(out); });
		showOutbox();
	}
	function removeOut(clientid) {
		outbox.delete(clientid);
		const el = fn_el(".msgRow.sending[data-client='" + clientid + "']", listEl);
		if (el) el.remove();
	}
	function showOutbox() {
		fn_els(".msgRow.sending", listEl).forEach(function(el) { el.remove(); });
		if (!room || hasNew) return;
		outbox.forEach(function(out) {
			if (out.mrno !== room.mrno) return;
			const el = fn_new("<div class='msgRow mine sending'><div class='msgItem'><div class='msgBody'><div class='msgText'></div><div class='msgInfo small text-muted'></div></div></div></div>"), info = fn_el(".msgInfo", el);
			el.dataset.client = out.clientid;
			fn_el(".msgText", el).textContent = out.text;
			if (out.state === "failed") {
				info.append(fn_new("<span class='text-danger'></span>", fn_t("보내지 못함")),
					btn("<button class='btn btn-link btn-sm p-0'></button>", fn_t("다시 보내기"), function() { post(out); showOutbox(); }),
					btn("<button class='btn btn-link btn-sm p-0'></button>", fn_t("삭제"), function() {
						if (!input.value.trim()) fn_val(input, out.text);
						removeOut(out.clientid);
						fitInput();
					}));
			} else info.append(fn_t("보내는 중"));
			listEl.append(el);
		});
		if (stuck) toBottom();
	}

	/* ---------- 답장과 수정 */
	function setCompose(type, msg) {
		if (type === "edit") saveDraft();
		else if (compose && compose.type === "edit") cancelCompose();
		compose = {type: type, msg: msg};
		const bar = fn_el("#msgCompose");
		fn_el("strong", bar).textContent = type === "edit" ? fn_t("메시지 수정") : fn_t("%s님에게 답장", msg.usernm);
		fn_el("span", bar).textContent = (msg.mmtype === "F" ? fn_t("[파일]") + " " : "") + msg.mmcontents;
		fn_show(bar, true);
		if (type === "edit") fn_val(input, msg.mmcontents);
		fitInput();
		input.focus();
	}
	function cancelCompose() {
		const edit = compose && compose.type === "edit";
		compose = null;
		fn_show("#msgCompose", false);
		if (!edit || !room) return;
		fn_val(input, getDraft(room.mrno));
		fitInput();
	}

	/* ---------- 멘션 */
	// 글에 있는 @이름. 이름이 같은 사람이 있으면 목록에서 고른 사람만
	function findMentions(text) {
		if (room.mrtype !== "2") return "";
		if (text.indexOf("@전체") >= 0) return "all";
		return members.filter(function(m) {
			return m.userno !== myno && text.indexOf("@" + m.usernm) >= 0 && (!picks[m.usernm] || picks[m.usernm].has(m.userno));
		}).map(function(m) { return m.userno; }).join(",");
	}
	function showMentions() {
		const list = fn_el("#mentionList"), match = room && room.mrtype === "2" && /(?:^|\s)@([^\s@]*)$/.exec(input.value.slice(0, input.selectionStart));
		list.replaceChildren();
		fn_show(list, false);
		if (!match) return;
		const word = match[1].toLowerCase(), found = members.filter(function(m) { return m.userno !== myno && m.activeyn === "Y" && m.usernm.toLowerCase().indexOf(word) >= 0; }).slice(0, 8);
		if ("전체".indexOf(word) === 0 || fn_t("전체").toLowerCase().indexOf(word) === 0) found.unshift({usernm: "전체", deptnm: fn_t("모든 참여자")});
		found.forEach(function(m, i) {
			const el = btn("<button class='dropdown-item'></button>", null, function() {
				const at = input.selectionStart, start = at - match[1].length;
				if (m.userno) (picks[m.usernm] = picks[m.usernm] || new Set()).add(m.userno);
				input.setRangeText(m.usernm + " ", start, at, "end");
				showMentions();
				input.focus();
				saveDraft();
			});
			el.classList.toggle("active", i === 0);
			el.append(fn_new("<strong></strong>", m.usernm), " ", fn_new("<span class='small'></span>", [m.deptnm, m.userposnm].filter(Boolean).join(" ")));
			list.append(el);
		});
		fn_show(list, found.length > 0);
	}
	function mentionKey(e) {
		const list = fn_el("#mentionList"), all = fn_els("button", list), at = all.findIndex(function(el) { return el.classList.contains("active"); });
		if (!all.length || list.style.display === "none") return false;
		if (e.key === "ArrowDown" || e.key === "ArrowUp") {
			all[at].classList.remove("active");
			const next = all[(at + (e.key === "ArrowDown" ? 1 : all.length - 1)) % all.length];
			next.classList.add("active");
			next.scrollIntoView({block: "nearest"});
		} else if (e.key === "Enter" || e.key === "Tab") all[at].click();
		else if (e.key === "Escape") fn_show(list, false);
		else return false;
		e.preventDefault();
		e.stopPropagation();
		return true;
	}

	/* ---------- 파일. 보내기 전에 확인할 수 있게 먼저 목록에 넣는다 */
	function addFiles(list) {
		if (!room || !canSend()) return;
		const all = files.get(room.mrno) || [];
		Array.from(list).forEach(function(file) {
			if (all.length >= FILE_COUNT) return;
			const url = /^image\/(png|jpe?g|gif|webp|bmp)$/.test(file.type) ? URL.createObjectURL(file) : null;
			all.push({file: file, url: url});
		});
		files.set(room.mrno, all);
		if (Array.from(list).length && all.length >= FILE_COUNT) fn_alert(fn_t("한 번에 %s개까지 보낼 수 있습니다.", FILE_COUNT));
		showFiles();
		input.focus();
	}
	function removeFile(mrno, item) {
		if (item.url) URL.revokeObjectURL(item.url);
		files.set(mrno, files.get(mrno).filter(function(other) { return other !== item; }));
		if (room && room.mrno === mrno) showFiles();
	}
	function showFiles() {
		const box = fn_el("#msgFiles"), all = room && files.get(room.mrno) || [];
		box.replaceChildren();
		fn_show(box, all.length > 0);
		all.forEach(function(item) {
			const el = fn_new("<div class='msgFileItem'></div>");
			if (item.url) {
				const img = fn_new("<img alt=''>");
				img.src = item.url;
				el.append(img);
			} else el.append(icon("fa fa-file"));
			el.append(fn_new("<span class='text-truncate'></span>", item.file.name), fn_new("<span class='small text-muted text-nowrap'></span>", fileSize(item.file.size)));
			el.append(btn("<button class='btn-close' aria-label='" + fn_t("빼기") + "'></button>", null, function() { removeFile(room.mrno, item); }));
			box.append(el);
		});
	}
	// 진행률을 표시하고 취소할 수 있도록 fetch 대신 XMLHttpRequest를 사용한다
	function sendFiles() {
		if (upload) {
			fn_alert(fn_t("앞의 파일을 보내고 있습니다."));
			return;
		}
		const mrno = room.mrno, all = files.get(mrno), total = all.reduce(function(sum, item) { return sum + item.file.size; }, 0);
		if (total > FILE_MAX - 100000) {
			fn_alert(fn_t("한 번에 %s까지 보낼 수 있습니다.", fileSize(FILE_MAX)));
			return;
		}
		const data = new FormData(), xhr = upload = new XMLHttpRequest(), bar = fn_el("#msgUpload");
		data.append("mrno", mrno);
		all.forEach(function(item) { data.append("uploadfile", item.file, item.file.name); });
		const show = function(rate) {
			fn_el(".progress-bar", bar).style.width = rate + "%";
			fn_el("span", bar).textContent = rate < 100 ? fn_t("파일 보내는 중 %s", rate + "%") : fn_t("파일 확인 중");
		};
		const done = function(message) {
			upload = null;
			if (!alive) return;
			fn_show(bar, false);
			if (message) fn_alert(message);
		};
		show(0);
		fn_show(bar, true);
		xhr.upload.onprogress = function(e) { if (e.lengthComputable) show(Math.floor(e.loaded / e.total * 100)); };
		xhr.onload = function() {
			let result = {};
			try {
				result = JSON.parse(xhr.responseText);
			} catch (e) {}
			if (xhr.status === 200) {
				all.slice().forEach(function(item) { removeFile(mrno, item); });
				done();
			} else done(xhr.status === 401 ? fn_t("로그인 시간이 만료되었습니다. 새 탭에서 로그인한 뒤 다시 보내 주세요.") : xhr.status === 400 && result.message || fn_t("파일을 보내지 못했습니다. 파일 크기를 확인해 주세요."));
		};
		xhr.onerror = function() { done(fn_t("연결이 끊겨 파일을 보내지 못했습니다.")); };
		xhr.onabort = function() { done(); };
		xhr.open("POST", "messengerFileSend");
		xhr.setRequestHeader("X-Requested-With", "XMLHttpRequest");
		xhr.send(data);
	}

	/* ---------- 크게 보기 */
	function openImage(msg) {
		let list = items.map(function(item) { return item.msg; }).filter(function(m) { return m.mmtype === "F" && m.deleteflag !== "Y" && IMAGE.test(m.mmcontents); });
		let at = list.findIndex(function(m) { return m.mmno === msg.mmno; });
		if (at < 0) {		// 파일 모아보기에서 연 경우
			list = [msg];
			at = 0;
		}
		const doc = host.document, box = host.fn_new("<div id='msgLightbox' role='dialog' aria-modal='true' aria-label='" + fn_t("사진 보기") + "' tabindex='-1'><div class='msgLightboxHead'><span class='text-truncate'></span></div><img alt=''></div>");
		const img = host.fn_el("img", box), save = host.fn_new("<a class='btn btn-dark ms-auto' download>" + fn_t("내려받기") + "</a>");
		const close = function() {
			doc.removeEventListener("keydown", key, true);
			box.remove();
			window.focus();
		};
		const move = function(step) {
			at = (at + step + list.length) % list.length;
			const m = list[at];
			img.src = "messengerImage?mmno=" + m.mmno;
			host.fn_el("span", box).textContent = m.mmcontents + " · " + m.usernm + " · " + m.insertdate + (list.length > 1 ? " (" + (at + 1) + "/" + list.length + ")" : "");
			save.href = "fileDownload?filename=" + encodeURIComponent(m.mmcontents) + "&downname=" + encodeURIComponent(m.realname);
		};
		const key = function(e) {
			if (e.key === "Escape") close();
			else if (e.key === "ArrowLeft" && list.length > 1) move(-1);
			else if (e.key === "ArrowRight" && list.length > 1) move(1);
			else return;
			e.preventDefault();
			e.stopPropagation();
		};
		const tool = function(html, label, func) {
			const el = host.fn_new(html);
			el.type = "button";
			el.setAttribute("aria-label", label);
			el.addEventListener("click", func);
			return el;
		};
		host.fn_el(".msgLightboxHead", box).append(save, tool("<button class='btn btn-dark'><i class='fa fa-xmark'></i></button>", fn_t("닫기"), close));
		if (list.length > 1) box.append(tool("<button class='btn btn-dark prev'><i class='fa fa-chevron-left'></i></button>", fn_t("이전"), function() { move(-1); }), tool("<button class='btn btn-dark next'><i class='fa fa-chevron-right'></i></button>", fn_t("다음"), function() { move(1); }));
		box.addEventListener("click", function(e) { if (e.target === box) close(); });
		doc.addEventListener("keydown", key, true);
		doc.body.append(box);
		offs.push(close);
		move(0);
		box.focus();
	}

	/* =============================================================== 메시지의 메뉴 */
	function openMenu(msg, rect, focus) {
		closeMenu();
		if (msg.deleteflag === "Y") return;
		menuMsg = msg;
		const menu = fn_el("#msgMenu"), mine = msg.userno === myno, reacts = fn_new("<div class='msgMenuReacts'></div>");
		const recent = Date.now() - new Date(msg.insertdate.replace(" ", "T")).getTime() < 24 * 3600000;
		let line = false;		// 다음 항목 앞에 구분선
		const add = function(name, text, func) {
			const el = btn("<button class='dropdown-item'></button>", null, function() {
				closeMenu();
				func(msg);
			});
			el.append(icon(name), text);
			if (line) menu.append(fn_new("<hr class='dropdown-divider'>"));
			line = false;
			menu.append(el);
			return el;
		};
		menu.replaceChildren(reacts);
		line = true;
		Object.keys(EMOJI).forEach(function(key) {
			reacts.append(btn("<button title='" + EMOJI[key][1] + "' aria-label='" + EMOJI[key][1] + "'></button>", EMOJI[key][0], function() {
				closeMenu();
				react(msg, key);
			}));
		});
		if (canSend()) add("fa fa-reply", fn_t("답장"), function() { setCompose("reply", msg); });
		if (msg.mmtype === "T") add("far fa-copy", fn_t("복사"), function() { copy(msg.mmcontents); });
		add("fa fa-share", fn_t("전달"), function() { openPicker("forward", msg); });
		line = true;
		add("fa fa-bookmark", msg.markyn === "Y" ? fn_t("책갈피 해제") : fn_t("책갈피"), toggleMark);
		if (room.mrtype !== "2" || room.srctype || isManager()) add("fa fa-bullhorn", fn_t("공지로 등록"), function() { post2("messengerNoticeSave", {mrno: room.mrno, mmno: msg.mmno}); });
		if (room.mrtype === "2" && mine) add("fa fa-user-check", fn_t("읽은 사람"), showReaders);
		line = true;
		if (opts.project) add("fa fa-list-check", fn_t("업무로 등록"), openTask);
		if (opts.schedule) add("fa fa-calendar-plus", fn_t("일정으로 등록"), openSchedule);
		line = true;
		if (mine && msg.mmtype === "T" && recent) add("fa fa-pen", fn_t("수정"), function() { setCompose("edit", msg); });
		if (mine && recent) add("fa fa-rotate-left", fn_t("회수"), async function() {
			if (await fn_confirm(fn_t("모든 참여자의 화면에서 지워집니다. 회수하시겠습니까?"))) post2("messengerMessageDelete", {mmno: msg.mmno});
		}).classList.add("msgMenuDanger");
		menu.classList.add("show");
		const x = rect.left;
		let y = rect.bottom === undefined ? rect.top : rect.bottom;
		if (y + menu.offsetHeight > innerHeight) y = Math.max(0, rect.top - menu.offsetHeight);
		menu.style.left = Math.max(0, Math.min(x, document.documentElement.clientWidth - menu.offsetWidth)) + "px";
		menu.style.top = Math.max(0, Math.min(y, innerHeight - menu.offsetHeight)) + "px";
		if (focus) menu.focus({preventScroll: true});		// 첫 항목이 선택된 것처럼 보이지 않도록 메뉴에 둔다
	}
	function closeMenu() {
		menuMsg = null;
		fn_el("#msgMenu").classList.remove("show");
	}
	function menuKey(e) {
		const all = fn_els("#msgMenu button");
		let at = all.indexOf(document.activeElement);
		if (at < 0) at = e.key === "ArrowDown" ? all.indexOf(fn_el("#msgMenu .dropdown-item")) - 1 : 0;		// 처음에는 첫 항목(위는 마지막 항목)으로
		if (e.key === "Escape") closeMenu();
		else if (e.key === "ArrowDown" || e.key === "ArrowUp") all[(at + (e.key === "ArrowDown" ? 1 : all.length - 1)) % all.length].focus();
		else return;
		e.preventDefault();
	}
	// 결과는 서버가 보내는 내용(gw:push)으로 화면에 반영한다
	function post2(url, data) {
		return ajax(url, data).catch(failed);
	}
	function react(msg, key) {
		post2("messengerReactSave", {mmno: msg.mmno, emoji: key});
	}
	function toggleMark(msg) {
		ajax("messengerMarkSave", {mmno: msg.mmno}).then(function(result) {
			const item = find(msg.mmno);
			msg.markyn = result.markyn;
			if (item) {
				item.msg.markyn = result.markyn;
				redraw(item);
			}
			if (drawer === "mark") showMarks();
		}).catch(failed);
	}
	function copy(text) {
		fn_copyText(text).catch(failed);
	}

	/* =============================================================== 오른쪽 칸 */
	function openDrawer(kind, title) {
		drawer = kind;
		target = null;
		const el = fn_el("#msgDrawer"), body = fn_new("<div class='msgDrawerBody'></div>");
		fn_el("strong", el).textContent = title;
		fn_el(".msgDrawerBody", el).replaceWith(body);
		fn_show(el, true);
		return body;
	}
	function closeDrawer() {
		drawer = target = null;
		fn_show("#msgDrawer", false);
		fn_el("#msgDrawer .msgDrawerBody").replaceWith(fn_new("<div class='msgDrawerBody'></div>"));
	}

	function memberItem(m) {
		const el = fn_new("<div class='msgMember'></div>"), text = fn_new("<div class='msgRoomText'></div>"), head = fn_new("<div></div>"), s = STATE[(status[m.userno] || {}).state];
		head.append(mark(m.userno), fn_new("<strong></strong>", m.usernm));
		if (m.mmrole === "M") head.append(fn_new("<span class='badge text-bg-secondary ms-1'>" + fn_t("방장") + "</span>"));
		if (m.activeyn !== "Y") head.append(fn_new("<span class='badge text-bg-light ms-1'>" + fn_t("사용 중지") + "</span>"));
		text.append(head, fn_new("<div class='small text-muted'></div>", [m.deptnm, m.userposnm, s].filter(Boolean).join(" · ")));
		el.append(photo(m.photo), text);
		return el;
	}

	// 대화방 정보와 설정
	function showInfo() {
		const body = openDrawer("info", fn_t("대화방 정보")), mrno = room.mrno, manager = isManager(), manual = room.mrtype === "2" && !room.srctype;
		const row = function(label, el) {
			const div = fn_new("<label class='d-flex justify-content-between align-items-center mb-2'></label>");
			div.append(fn_new("<span></span>", label), el);
			body.append(div);
		};
		if (room.srctype) body.append(fn_new("<div class='small text-muted mb-2'></div>", fn_t("%s의 참여자에 자동으로 맞추는 대화방입니다.", room.srctype === "D" ? fn_t("부서") : fn_t("프로젝트"))));
		if (manager) {
			const form = fn_new("<form class='input-group input-group-sm mb-2'><input class='form-control' maxlength='100' aria-label='" + fn_t("대화방 이름") + "'><button class='btn btn-light'>" + fn_t("이름 변경") + "</button></form>");
			fn_el("input", form).value = room.mrtitle;
			form.addEventListener("submit", function(e) {
				e.preventDefault();
				post2("messengerTitleSave", {mrno: mrno, mrtitle: fn_el("input", form).value});
			});
			body.append(form);
		}
		const select = fn_new("<select class='form-select form-select-sm w-auto'><option value='Y'>" + fn_t("모두") + "</option><option value='M'>" + fn_t("나를 부를 때만") + "</option><option value='N'>" + fn_t("끔") + "</option></select>");
		select.value = room.alertyn;
		select.addEventListener("change", function() { mine({alertyn: select.value}); });
		row(fn_t("알림"), select);
		const pin = fn_new("<input type='checkbox' class='form-check-input'>");
		pin.checked = room.pinyn === "Y";
		pin.addEventListener("change", function() { mine({pinyn: pin.checked ? "Y" : "N"}); });
		row(fn_t("목록 위에 고정"), pin);
		if (manager) {
			const invite = fn_new("<input type='checkbox' class='form-check-input'>");
			invite.checked = room.inviteyn !== "N";
			invite.addEventListener("change", function() { post2("messengerInviteynSave", {mrno: mrno, inviteyn: invite.checked ? "Y" : "N"}); });
			row(fn_t("누구나 초대할 수 있음"), invite);
		}
		const tools = fn_new("<div class='d-flex flex-wrap gap-1 mb-3'></div>");
		tools.append(btn("<button class='btn btn-sm btn-light'></button>", fn_t("사진·파일·링크"), function() { showCollect("I"); }));
		if (manual && (manager || room.inviteyn !== "N")) tools.append(btn("<button class='btn btn-sm btn-light'></button>", fn_t("초대"), function() { selectUsers(true); }));
		if (room.mrtype === "1") tools.append(btn("<button class='btn btn-sm btn-light'></button>", fn_t("함께 대화할 사람 추가"), function() { selectUsers(false, room.otherno, room.mrtitle); }));
		if (manual) tools.append(btn("<button class='btn btn-sm btn-outline-danger'></button>", fn_t("나가기"), async function() {
			if (await fn_confirm(fn_t("이 대화방에서 나가시겠습니까? 지난 대화는 다시 볼 수 없습니다."))) post2("messengerMemberDelete", {mrno: mrno});
		}));
		else tools.append(btn("<button class='btn btn-sm btn-light'></button>", fn_t("목록에서 숨기기"), function() {
			ajax("messengerMineSave", {mrno: mrno, hide: "Y"}).then(function() {
				rooms.delete(mrno);
				if (room && room.mrno === mrno) closeRoom();
				showRooms();
			}).catch(failed);
		}));
		body.append(tools, fn_new("<div class='msgSection'></div>", fn_t("참여자 %s명", members.filter(function(m) { return m.activeyn === "Y"; }).length)));
		members.forEach(function(m) {
			const el = memberItem(m), buttons = fn_new("<div class='d-flex gap-1 flex-shrink-0'></div>");
			if (m.userno !== myno) {
				if (m.activeyn === "Y" && room.mrtype === "2") buttons.append(btn("<button class='btn btn-sm btn-light' title='" + fn_t("1:1 대화") + "' aria-label='" + fn_t("1:1 대화") + "'><i class='far fa-comment'></i></button>", null, function() { openUser(m.userno); }));
				if (manager && m.activeyn === "Y") buttons.append(btn("<button class='btn btn-sm btn-light' title='" + fn_t("방장 위임") + "' aria-label='" + fn_t("방장 위임") + "'><i class='fa fa-crown'></i></button>", null, async function() {
					if (await fn_confirm(fn_t("%s님에게 방장을 넘기시겠습니까?", m.usernm))) post2("messengerManagerSave", {mrno: mrno, targetno: m.userno});
				}));
				if (manager) buttons.append(btn("<button class='btn btn-sm btn-light' title='" + fn_t("내보내기") + "' aria-label='" + fn_t("내보내기") + "'><i class='fa fa-user-minus'></i></button>", null, async function() {
					if (await fn_confirm(fn_t("%s님을 내보내시겠습니까?", m.usernm))) post2("messengerKickDelete", {mrno: mrno, targetno: m.userno});
				}));
			}
			el.append(buttons);
			body.append(el);
		});
	}
	function mine(data) {
		const current = room;
		ajax("messengerMineSave", Object.assign({mrno: current.mrno}, data)).then(function() {
			Object.assign(current, data);
			showRooms();
		}).catch(failed);
	}

	function showReaders(msg) {
		const body = openDrawer("reader", fn_t("읽은 사람")), unread = unreadMembers(msg);
		const readers = members.filter(function(m) { return m.userno !== msg.userno && m.activeyn === "Y" && m.joinno < msg.mmno && m.readno >= msg.mmno; });
		[[fn_t("읽지 않음"), unread], [fn_t("읽음"), readers]].forEach(function(part) {
			body.append(fn_new("<div class='msgSection'></div>", fn_t("%s %s명", part[0], part[1].length)));
			part[1].forEach(function(m) { body.append(memberItem(m)); });
		});
	}

	// 검색 결과를 30건씩 이어서 표시한다
	function showResult(box, param, keyword, grid) {
		const no = box.no = (box.no || 0) + 1;
		if (!param.before) box.replaceChildren();
		get("messengerSearch", param).then(function(result) {
			if (no !== box.no) return;
			if (!result.messages.length && !param.before) box.append(fn_new("<div class='p-2 text-muted'></div>", fn_t("없습니다.")));
			result.messages.forEach(function(msg) {
				if (grid) {
					const image = btn("<button class='msgGridItem'><img loading='lazy' alt=''></button>", null, function() { openImage(msg); });
					fn_el("img", image).src = "messengerThumb?mmno=" + msg.mmno;
					image.title = msg.mmcontents + " · " + msg.usernm + " · " + msg.insertdate;
					box.append(image);
					return;
				}
				const el = fn_new("<div class='msgResult'></div>"), text = fn_new("<div class='msgResultText'></div>");
				el.append(fn_new("<div class='small text-muted'></div>", [param.mrno ? "" : titleOf(msg), msg.usernm, msg.insertdate].filter(Boolean).join(" · ")));
				if (msg.mmtype === "F") drawFile(text, msg);
				else if (msg.mmtype === "C") drawCard(text, msg);
				else linkText(text, msg.mmcontents, keyword);
				el.append(text, btn("<button class='btn btn-link btn-sm p-0'></button>", fn_t("대화에서 보기"), function() {
					if (root.offsetWidth < 1000) closeDrawer();
					if (room && room.mrno === msg.mrno && find(msg.mmno)) jump(msg.mmno);
					else {
						const state = drawer, saved = fn_el("#msgDrawer .msgDrawerBody"), title = fn_el("#msgDrawer strong").textContent;
						openRoom(msg.mrno, msg.mmno);
						if (state) {		// 다른 결과를 이어서 볼 수 있게 그대로 둔다
							openDrawer(state, title).replaceWith(saved);
						}
					}
				}));
				box.append(el);
			});
			if (result.hasOld) {
				const more = btn("<button class='btn btn-link w-100'></button>", fn_t("더 보기"), function() {
					more.remove();
					showResult(box, Object.assign({}, param, {before: result.messages[result.messages.length - 1].mmno}), keyword, grid);
				});
				box.append(more);
			}
		}).catch(failed);
	}
	function showSearch() {
		const body = openDrawer("search", fn_t("대화 검색")), box = fn_new("<div></div>");
		const form = fn_new("<form class='mb-2'><input class='form-control mb-1' name='keyword' maxlength='50' placeholder='" + fn_t("내용, 파일 이름") + "' aria-label='" + fn_t("검색어") + "'>"
			+ "<input class='form-control form-control-sm mb-1' name='sender' maxlength='50' placeholder='" + fn_t("보낸 사람") + "' aria-label='" + fn_t("보낸 사람") + "'>"
			+ "<div class='d-flex align-items-center gap-1 mb-1'><input type='date' class='form-control form-control-sm' name='fromdate' aria-label='" + fn_t("시작일") + "'>~<input type='date' class='form-control form-control-sm' name='todate' aria-label='" + fn_t("종료일") + "'></div>"
			+ "<div class='d-flex justify-content-between align-items-center'><label><input type='checkbox' class='form-check-input' name='here'> " + fn_t("이 대화방에서만") + "</label><button class='btn btn-sm btn-primary'>" + fn_t("검색") + "</button></div></form>");
		const here = form.elements.here;
		here.checked = !!room;
		here.disabled = !room;
		form.addEventListener("submit", function(e) {
			e.preventDefault();
			const el = form.elements, keyword = el.keyword.value.trim();
			if (!keyword && !el.sender.value.trim()) {
				fn_alert(fn_t("검색어나 보낸 사람을 입력해 주세요."));
				return;
			}
			showResult(box, {keyword: keyword, sender: el.sender.value.trim(), fromdate: el.fromdate.value, todate: el.todate.value, mrno: here.checked && room ? room.mrno : ""}, keyword);
		});
		body.append(form, box);
		form.elements.keyword.focus();
	}
	function showCollect(kind) {
		const body = openDrawer("collect", fn_t("사진·파일·링크")), tabs = fn_new("<div class='btn-group btn-group-sm w-100 mb-2'></div>"), box = fn_new("<div></div>");
		[["I", fn_t("사진")], ["F", fn_t("파일")], ["L", fn_t("링크")]].forEach(function(tab) {
			const el = btn("<button class='btn btn-light'></button>", tab[1], function() { showCollect(tab[0]); });
			el.classList.toggle("active", tab[0] === kind);
			tabs.append(el);
		});
		box.classList.toggle("msgGrid", kind === "I");
		body.append(tabs, box);
		showResult(box, {kind: kind, mrno: room.mrno}, "", kind === "I");
	}
	function showMarks() {
		const box = fn_new("<div></div>");
		openDrawer("mark", fn_t("책갈피")).append(box);
		showResult(box, {kind: "M"}, "");
	}

	/* ---------- 전달과 공유할 대화방 선택 */
	function openPicker(type, value) {
		const body = openDrawer("picker", type === "forward" ? fn_t("메시지 전달") : fn_t("대화방에 공유")), chosen = new Map();
		const preview = fn_new("<div class='msgCard mb-2'></div>"), keyword = fn_new("<input class='form-control mb-2' maxlength='50' placeholder='" + fn_t("대화방, 사람 찾기") + "' aria-label='" + fn_t("대화방, 사람 찾기") + "'>");
		const names = fn_new("<div class='d-flex flex-wrap gap-1 mb-2'></div>"), list = fn_new("<div class='msgPickList'></div>"), send = btn("<button class='btn btn-primary w-100 mb-2'></button>", fn_t("보내기"), submit);
		preview.append(fn_new("<span class='text-truncate'></span>", type === "forward" ? value.mmcontents : value.title));
		body.append(preview, keyword, names, send, list);
		function toggle(r) {
			if (chosen.has(r.mrno)) chosen.delete(r.mrno);
			else if (chosen.size >= 10) fn_alert(fn_t("10개까지 선택할 수 있습니다."));
			else chosen.set(r.mrno, r);
			fn_val(keyword, "");
			draw();
		}
		function draw() {
			names.replaceChildren.apply(names, Array.from(chosen.values()).map(function(r) { return btn("<button class='btn btn-sm btn-outline-primary'></button>", titleOf(r) + " ×", function() { toggle(r); }); }));
			send.disabled = !chosen.size;
			const word = keyword.value.trim();
			if (word) finder(list, word, toggle, pickUser);
			else list.replaceChildren.apply(list, sortRooms().filter(function(r) { return r.activeyn !== "N" && !chosen.has(r.mrno); }).map(function(r) { return roomItem(r, function() { toggle(r); }); }));
		}
		function pickUser(user) {
			ajax("messengerRoomSave", {members: user.userno}).then(function(result) { return loadRoom(result.mrno); }).then(toggle).catch(failed);
		}
		function submit() {
			const mrnos = Array.from(chosen.keys());
			send.disabled = true;
			ajax(type === "forward" ? "messengerForwardSend" : "messengerShareSend", type === "forward" ? {mmno: value.mmno, mrnos: mrnos.join(",")} : {mrnos: mrnos.join(","), url: value.url, title: value.title}).then(function() {
				closeDrawer();
				if (mrnos.length === 1 && (!room || room.mrno !== mrnos[0])) openRoom(mrnos[0]);
			}).catch(function(error) {
				send.disabled = false;
				failed(error);
			});
		}
		keyword.addEventListener("input", draw);
		target = {draw: draw};
		draw();
		keyword.focus();
	}

	/* ---------- 예약 발송 */
	function showReserves() {
		const body = openDrawer("reserve", fn_t("예약한 메시지"));
		get("messengerReserveList").then(function(list) {
			if (!list.length) body.append(fn_new("<div class='p-2 text-muted'></div>", fn_t("예약한 메시지가 없습니다.")));
			list.forEach(function(rv) {
				const el = fn_new("<div class='msgResult'></div>"), text = fn_new("<div class='msgResultText'></div>", rv.rvcontents);
				el.append(fn_new("<div class='small text-muted'></div>", titleOf(rv) + " · " + rv.senddate.replace("T", " ")));
				if (rv.rvstatus === "F") el.append(fn_new("<div class='small text-danger'></div>", fn_t("보내지 못함: %s", fn_tr(rv.rverror))));
				el.append(text);
				if (rv.rvstatus !== "P") el.append(btn("<button class='btn btn-link btn-sm p-0 me-2'></button>", fn_t("수정"), function() { openReserve(rv); }), btn("<button class='btn btn-link btn-sm p-0'></button>", fn_t("삭제"), async function() {
					if (await fn_confirm(fn_t("예약을 삭제하시겠습니까?"))) ajax("messengerReserveDelete", {rvno: rv.rvno}).then(showReserves).catch(failed);
				}));
				body.append(el);
			});
		}).catch(failed);
	}
	function openReserve(rv) {
		const form = fn_el("#reserveForm"), d = new Date(Date.now() + 3600000);
		const local = function(date) { return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16); };
		form.elements.rvno.value = rv ? rv.rvno : "";
		form.elements.mrno.value = rv ? rv.mrno : room.mrno;
		form.elements.rvcontents.value = rv ? rv.rvcontents : input.value;
		form.elements.senddate.value = rv ? rv.senddate : local(d);
		form.elements.senddate.min = local(new Date());
		fn_el("#reserveRoom").textContent = titleOf(rv || room);
		form.isNew = !rv;
		fn_modal("#popupReserve", true);
	}
	function saveReserve(e) {
		e.preventDefault();
		const form = fn_el("#reserveForm");
		ajax("messengerReserveSave", new FormData(form)).then(function() {
			fn_modal("#popupReserve", false);
			if (form.isNew && room && room.mrno === form.elements.mrno.value) {
				fn_val(input, "");
				saveDraft();
				fitInput();
			}
			showReserves();
		}).catch(failed);
	}

	/* ---------- 업무와 일정으로 등록 */
	function openTask(msg) {
		const form = fn_el("#taskForm"), project = form.elements.prno;
		form.reset();
		form.elements.pttitle.value = msg.mmcontents.split("\n")[0].slice(0, 100);
		form.elements.ptcontents.value = msg.mmcontents + "\n\n(" + fn_t("메신저") + ": " + msg.usernm + ", " + msg.insertdate + ")";
		get("messengerProjects").then(function(list) {
			if (!list.length) {
				fn_alert(fn_t("참여 중인 프로젝트가 없습니다."));
				return;
			}
			project.replaceChildren.apply(project, list.map(function(p) { return new Option(p.prtitle, p.prno); }));
			if (room && room.srctype === "P" && list.some(function(p) { return p.prtitle === room.mrtitle; })) project.value = list.find(function(p) { return p.prtitle === room.mrtitle; }).prno;
			loadManagers();
			fn_modal("#popupTask", true);
		}).catch(failed);
	}
	function loadManagers() {
		const form = fn_el("#taskForm"), select = form.elements.managerno, prno = form.elements.prno.value;
		get("messengerProjectMembers", {prno: prno}).then(function(list) {
			if (prno !== form.elements.prno.value) return;
			select.replaceChildren.apply(select, [new Option(fn_t("담당자 없음"), "")].concat(list.map(function(u) { return new Option(u.usernm, u.userno); })));
		}).catch(failed);
	}
	function saveTask(e) {
		e.preventDefault();
		ajax("taskSave", new FormData(fn_el("#taskForm"))).then(function(result) {
			if (result !== "OK") {
				fn_alert(result);
				return;
			}
			fn_modal("#popupTask", false);
			fn_alert(fn_t("업무를 등록했습니다."));
		}).catch(failed);
	}
	function openSchedule(msg) {
		openUrl("scheduleForm?" + new URLSearchParams({sstitle: msg.mmcontents.split("\n")[0].slice(0, 50), sscontents: msg.mmcontents.slice(0, 500)}));
	}

	/* ---------- 새 대화, 초대 */
	// base: 1:1 대화에 사람을 더할 때의 상대
	function selectUsers(invite, base, basenm) {
		inviting = invite;
		get("userMultiSelect").then(function(result) {
			fn_showPopup("#popupUsers", result);
			if (base) fn_setUsers(base, basenm);
		}).catch(failed);
	}
	async function usersSelected(usernos) {
		const others = usernos.split(",").filter(function(no) { return no && no !== myno; });
		if (!others.length) {
			fn_alert(fn_t("대화 상대를 선택해 주세요."));
			return;
		}
		if (inviting) {
			ajax("messengerInviteSave", {mrno: room.mrno, members: others.join(",")}).then(function() { fn_modal("#popupUsers", false); }).catch(failed);
			return;
		}
		let title = "";
		if (others.length > 1) {
			title = await fn_prompt(fn_t("그룹 대화방 이름을 입력하세요."), "");
			if (title === null) return;
		}
		ajax("messengerRoomSave", {members: others.join(","), mrtitle: title}).then(function(result) {
			fn_modal("#popupUsers", false);
			openRoom(result.mrno);
		}).catch(failed);
	}
	function openSource(type, no) {
		return ajax("messengerSourceSave", {srctype: type, srcno: no || ""}).then(function(result) { return openRoom(result.mrno); }).catch(failed);
	}

	/* =============================================================== 이벤트 */
	on(host.document, "gw:push", onPush);
	on(input, "keydown", function(e) {
		if (e.isComposing || mentionKey(e)) return;		// 한글 조합 중의 Enter는 전송하지 않는다
		if (e.key === "Enter" && !e.shiftKey && !fn_el("#msgRoot").classList.contains("touch")) {
			e.preventDefault();
			send();
		} else if (e.key === "Escape" && compose) cancelCompose();
	});
	on(input, "input", function() {
		saveDraft();
		fitInput();
		showMentions();
	});
	on(input, "blur", function() { setTimeout(function() { if (alive && !fn_el("#mentionList").contains(document.activeElement)) fn_show("#mentionList", false); }, 200); });
	on(input, "paste", function(e) {		// 엑셀처럼 글자와 그림을 함께 복사했으면 글자를 붙여넣는다
		if (!e.clipboardData.files.length || e.clipboardData.getData("text/plain")) return;
		e.preventDefault();
		addFiles(e.clipboardData.files);
	});
	const roomDiv = fn_el("#roomDiv");
	on(roomDiv, "dragover", function(e) { if (Array.from(e.dataTransfer.types).indexOf("Files") >= 0) e.preventDefault(); });
	on(roomDiv, "drop", function(e) {
		if (!e.dataTransfer.files.length) return;
		e.preventDefault();
		addFiles(e.dataTransfer.files);
	});
	on(fn_el("#uploadfile"), "change", function() {
		addFiles(this.files);
		this.value = "";
	});
	on(listEl, "scroll", function() {
		stuck = isBottom();
		closeMenu();
		showNew();
		read();
		fill();
	}, {passive: true});
	on(listEl, "contextmenu", function(e) {		// 글자를 선택했거나 링크면 브라우저의 메뉴를 표시한다
		const row = e.target.closest(".msgText") && e.target.closest(".msgRow[data-no]");
		if (!row || !getSelection().isCollapsed || e.target.closest("a")) return;
		const item = find(row.dataset.no);
		if (!item || item.msg.deleteflag === "Y") return;
		e.preventDefault();
		openMenu(item.msg, {left: e.clientX, top: e.clientY}, true);
	});
	on(document, "pointerdown", function(e) { if (!e.target.closest("#msgMenu, .msgMore")) closeMenu(); });
	on(fn_el("#msgMenu"), "keydown", menuKey);
	on(window, "resize", closeMenu);
	on(fn_el("#roomKeyword"), "input", showRooms);
	on(fn_el("#roomKeyword"), "keydown", function(e) {
		if (e.key !== "Enter" || e.isComposing || !this.value.trim()) return;
		e.preventDefault();
		findRooms(fn_el("#roomList"), this.value.trim(), function(r) { openRoom(r.mrno); });
	});
	on(fn_el("#reserveForm"), "submit", saveReserve);
	on(fn_el("#taskForm"), "submit", saveTask);
	on(fn_el("#taskForm").elements.prno, "change", loadManagers);
	on(fn_el("#myStatus"), "change", function() { post2("messengerStatusSave", {status: this.value}).then(askStatus); });
	on(root, "click", function(e) {
		const el = e.target.closest("[data-act]");
		if (!el) return;
		({
			send: send,
			file: function() { fn_el("#uploadfile").click(); },
			cancel: function() { if (upload) upload.abort(); },
			back: closeRoom,
			info: function() { if (drawer === "info") closeDrawer(); else showInfo(); },
			search: showSearch,
			mark: showMarks,
			reserves: showReserves,
			reserve: function() { openReserve(); },
			close: closeDrawer,
			compose: cancelCompose,
			latest: function() { if (hasNew) openLatest(); else { toBottom(); showNew(); read(); } },
			notice: function() { goTo(Number(fn_el("#msgNotice").dataset.no)); },
			unnotice: async function() { if (await fn_confirm(fn_t("공지를 내리시겠습니까?"))) post2("messengerNoticeSave", {mrno: room.mrno}); },
			room: function() { selectUsers(false); },
			self: function() { ajax("messengerSelfSave").then(function(result) { return openRoom(result.mrno); }).catch(failed); },
			dept: function() { openSource("D"); }
		})[el.dataset.act]();
	});
	const observer = new ResizeObserver(function() { if (stuck) toBottom(); });		// 입력칸이 커지거나 창의 크기가 바뀜
	observer.observe(listEl);
	const timer = setInterval(askStatus, 60000);
	const touch = matchMedia("(pointer: coarse)").matches;		// 화면 키보드의 Enter는 줄바꿈으로 쓴다
	root.classList.toggle("touch", touch);
	if (touch || root.offsetWidth < 500) input.placeholder = fn_t("메시지 입력");

	/* =============================================================== 시작과 끝 */
	loadRooms().then(function() {
		if (opts.share) openPicker("share", {url: opts.share, title: opts.title});
		else if (opts.target) openUser(opts.target);
		else if (opts.srctype) openSource(opts.srctype, opts.srcno);
		else if (opts.mrno) openRoom(opts.mrno);
	}, function(error) {
		if (error.status !== 401) fn_el("#roomList").replaceChildren(btn("<button class='btn btn-light d-block mx-auto my-3'></button>", fn_t("불러오지 못했습니다. 다시 시도"), function() { loadRooms().catch(failed); }));
	});
	const panel = fn_isLayer() && window.frameElement.closest("#msgPanel");
	if (panel) panel.ready = true;		// 이제부터 다른 화면의 요청을 받는다 (fn_openMessenger)

	function destroy() {
		if (!alive) return;
		saveDraft();
		alive = false;
		if (upload) upload.abort();
		if (push.room && room && push.room === room.mrno) push.room = null;
		clearInterval(timer);
		clearTimeout(roomTimer);
		observer.disconnect();
		offs.forEach(function(off) { off(); });
		files.forEach(function(list) { list.forEach(function(item) { if (item.url) URL.revokeObjectURL(item.url); }); });
	}

	return {destroy: destroy, usersSelected: usersSelected};
}
