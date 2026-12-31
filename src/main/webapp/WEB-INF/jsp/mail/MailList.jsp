<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/mail.css']}" rel="stylesheet">
    <script src="${asset['js/dexie.min.js']}"></script>
    <script src="${asset['js/mail.js']}"></script>
<script nonce="${cspNonce}">
var PAGE = 50;
var mailDb = null, mailBox = null, mailFolders = [], mailRole = "";
var mailLimit = PAGE;			// 화면에 표시할 메일 수. 아래로 내리면 늘어난다
var mailFound = null;			// 메일 서버에서 검색한 결과. 없으면 저장한 목록을 표시한다
var mailChecked = new Set();	// 선택한 메일. 목록을 다시 그려도 유지한다
var mailSyncing = null, mailStopped = false, mailMore = false, mailDrawNo = 0;

fn_ready(async function() {
	const data = fn_el("#mailPage").dataset;
	mailDb = fn_mailOpen(data.userno);
	mailBox = {emino: data.emino, key: data.key, folder: ""};
	fn_mailPrune(mailDb, data.key).catch(console.error);
	try {
		let saved = await mailDb.folders.get(mailBox.key);
		if (!saved) saved = await fn_loadFolders();
		mailFolders = saved.list;
		if (!fn_findFolder(data)) saved = await fn_loadFolders();		// 저장한 뒤에 생긴 메일함
		fn_selectFolder(data);
		fn_drawFolders();
		await fn_draw();
		await fn_sync();
		if (Date.now() - saved.date > 60 * 1000) fn_loadFolders().then(fn_drawFolders).catch(console.error);
	} catch (e) {
		fn_syncError(e);
	}

	fn_interval(function() { if (document.visibilityState === "visible" && !mailStopped) fn_syncNow(); }, 60 * 1000);
	fn_on(document, "gw:push", function(e) { if (e.detail.altype === "메일") fn_syncNow(); });
	fn_on(document, "visibilitychange", function() { if (document.visibilityState === "visible" && !mailStopped) fn_syncNow(); });
	const observer = new IntersectionObserver(function(list) { if (list[0].isIntersecting && mailMore) fn_more(); });
	observer.observe(fn_el("#mailMore"));
	fn_onLeave(function() { observer.disconnect(); });
	fn_el("#mailKeyword").addEventListener("input", function() {
		mailFound = null;
		mailLimit = PAGE;
		fn_draw();
	});
});

// 메일 서버에서 가져오는 동안 목록 위에 진행 막대를 표시한다
function fn_busy(promise) {
	const bar = fn_el("#mailProgress");
	bar.busy = (bar.busy || 0) + 1;
	bar.classList.add("on");
	return promise.finally(function() { if (!--bar.busy) bar.classList.remove("on"); });
}

/* ---------- 메일함 */
async function fn_loadFolders() {
	const saved = {key: mailBox.key, list: await fn_busy(fn_mailAjax("mailFolderList", mailBox)), date: Date.now()};
	await mailDb.folders.put(saved);
	mailFolders = saved.list;
	return saved;
}

function fn_findFolder(data) {
	return mailFolders.find(function(item) { return data.folder ? item.name === data.folder : item.role === "inbox"; });
}

function fn_selectFolder(data) {
	let folder = fn_findFolder(data);
	if (!folder) {
		if (data.folder) fn_alert(fn_t("메일 서버에서 메일함을 찾지 못해 받은 메일을 표시합니다."));
		folder = mailFolders.find(function(item) { return item.role === "inbox"; }) || {name: "INBOX", role: "inbox", text: fn_t("받은 메일")};
	}
	mailBox.folder = folder.name;
	mailRole = folder.role;
	fn_el("#mailTitle").textContent = fn_mailFolder(folder);
	fn_el("#mailPerson").textContent = fn_isSent() ? fn_t("받는 사람") : fn_t("보낸 사람");
	fn_show("#btnFolderEdit, #btnFolderDelete", !mailRole);
}

// 받는 사람을 표시하는 메일함
function fn_isSent() {
	return mailRole === "sent" || mailRole === "drafts";
}

function fn_drawFolders() {
	const list = fn_el("#mailFolders");
	list.replaceChildren();
	mailFolders.forEach(function(item) {
		const link = fn_new('<a class="list-group-item list-group-item-action"><span class="mailFolder"></span> <span class="badge text-bg-danger"></span></a>');
		link.href = "receiveMailList?" + new URLSearchParams({folder: item.name});
		link.classList.toggle("active", item.name === mailBox.folder);
		fn_el(".mailFolder", link).textContent = fn_mailFolder(item);
		fn_el(".badge", link).textContent = item.unread || "";
		list.append(link);
	});
}

async function fn_folder(isEdit) {
	const name = await fn_prompt(fn_t("메일함 이름을 입력하세요."), isEdit ? mailBox.folder : "");
	if (!name || (isEdit && name === mailBox.folder)) return;
	fn_mailAjax("mailFolderSave", mailBox, {folder: isEdit ? mailBox.folder : "", name: name}).then(fn_loadFolders).then(function() {
		fn_go("receiveMailList?" + new URLSearchParams({folder: name.trim()}));
	}).catch(function(e) { fn_mailError(e); });
}

async function fn_folderDelete() {
	if (!await fn_confirm(fn_t("메일 서버에서 이 메일함을 삭제하시겠습니까?"))) return;
	fn_mailAjax("mailFolderDelete", mailBox).then(fn_loadFolders).then(function() {
		fn_go("receiveMailList");
	}).catch(function(e) { fn_mailError(e); });
}

/* ---------- 목록 */
// 메일 서버에서 달라진 것을 받아서 다시 표시한다. 이미 받고 있으면 끝날 때까지 기다린다
function fn_sync() {
	if (mailSyncing) return mailSyncing;
	fn_el("#mailState").textContent = fn_t("메일을 가져오고 있습니다.");
	mailSyncing = fn_busy(fn_mailSync(mailDb, mailBox)).then(function(result) {
		mailStopped = false;
		fn_show("#mailError", false);
		fn_el("#mailState").textContent = fn_t("%s 확인", fn_mailDate(Date.now(), true));
		const folder = mailFolders.find(function(item) { return item.name === mailBox.folder; });
		if (folder && folder.unread !== result.unread && !fn_isSent() && mailRole !== "trash") {
			folder.unread = result.unread;
			mailDb.folders.update(mailBox.key, {list: mailFolders});
			fn_drawFolders();
		}
		if (result.badge != null) fn_els("[data-badge=mailCount]").forEach(function(el) {
			el.textContent = result.badge;
			el.style.display = result.badge ? "" : "none";
		});
		return fn_draw();
	}).finally(function() { mailSyncing = null; });
	return mailSyncing;
}

function fn_syncNow() {
	fn_sync().catch(fn_syncError);
}

// 확인하지 못하면 자동 확인을 멈춘다. 비밀번호가 틀린 채로 계속 접속하면 계정이 잠길 수 있다
function fn_syncError(e) {
	mailStopped = true;
	fn_el("#mailState").textContent = "";
	fn_mailError(e, "#mailError");
	fn_el("#mailRows").replaceChildren();
	fn_draw();
}

// 저장한 목록에서 조건에 맞는 메일. 최근 메일부터
function fn_query() {
	const name = fn_mailKey(mailBox), word = fn_el("#mailKeyword").value.trim().toLowerCase();
	const filter = fn_el("#mailFilter").value, flagged = fn_el("#mailFlagged").checked;
	const isFiltered = function(row) {
		return (!filter || (filter === "read" ? row.seen : filter === "unread" ? !row.seen : row.attach)) && (!flagged || row.flagged);
	};
	const isMatch = function(row) {
		return isFiltered(row)
			&& (!word || [row.subject, row.from, row.fromMail, row.to].some(function(text) { return text.toLowerCase().includes(word); }));
	};
	if (mailFound) return Promise.resolve(mailFound.filter(isFiltered));
	let rows = mailDb.messages.where("[box+date]").between([name, Dexie.minKey], [name, Dexie.maxKey]).reverse();
	if (word || filter || flagged) rows = rows.filter(isMatch);
	return rows.limit(mailLimit + 1).toArray();
}

async function fn_draw() {
	if (!mailBox.folder) return;
	const no = ++mailDrawNo, rows = await fn_query(), state = await mailDb.boxes.get(fn_mailKey(mailBox));
	if (no !== mailDrawNo) return;		// 그사이 다시 그렸다
	const isMore = !mailFound && rows.length > mailLimit;
	if (isMore) rows.pop();
	mailMore = isMore || (!mailFound && !!state && !state.done);
	const uids = new Set(rows.map(function(row) { return row.uid; }));
	mailChecked.forEach(function(uid) { if (!uids.has(uid)) mailChecked.delete(uid); });

	const list = document.createDocumentFragment();
	rows.forEach(function(row) { list.append(fn_row(row)); });
	if (!rows.length) list.append(state || mailStopped ? fn_new('<div class="listBody listEmpty"></div>', state ? fn_t("메일이 없습니다.") : "")
		: fn_new('<div class="mailLoading"><span class="spinner-border text-primary" aria-hidden="true"></span>" + fn_t("메일을 가져오고 있습니다.") + "</div>'));
	fn_el("#mailRows").replaceChildren(list);
	fn_show("#mailMore", mailMore);
	fn_show("#mailFoundInfo", !!mailFound);
	fn_el("#chkall").checked = rows.length > 0 && mailChecked.size === rows.length;
}

function fn_row(row) {
	const el = fn_new('<div class="listBody mailRow"><div class="listTitle"><input type="checkbox" aria-label="${t['선택']}"> <button type="button" class="mailStar" title="${t['별표']}"></button> <a></a></div>'
		+ '<div class="listHiddenField field130 textCenter text-truncate"></div><div class="listHiddenField field80 textCenter"></div><div class="listHiddenField field130 textCenter"></div><div class="showField text-muted small"></div></div>');
	const fields = fn_els(".listHiddenField", el), link = fn_el("a", el), check = fn_el("input", el), star = fn_el(".mailStar", el);
	const person = fn_isSent() ? row.to : row.from, date = fn_mailDate(row.date, true);
	el.dataset.uid = row.uid;
	check.checked = mailChecked.has(row.uid);
	check.addEventListener("change", function() {
		if (check.checked) mailChecked.add(row.uid);
		else mailChecked.delete(row.uid);
	});
	star.textContent = row.flagged ? "★" : "☆";
	star.classList.toggle("on", row.flagged);
	star.addEventListener("click", function() { fn_action("flagged", !row.flagged, null, [row.uid]); });
	link.textContent = row.subject || fn_t("(제목 없음)");
	link.title = row.subject;
	link.classList.toggle("fw-bold", !row.seen);
	link.href = "mailRead?" + new URLSearchParams({emino: mailBox.emino, folder: mailBox.folder, uid: row.uid});
	link.addEventListener("click", async function(event) {
		event.preventDefault();
		event.stopPropagation();
		const state = await mailDb.boxes.get(fn_mailKey(mailBox));
		fn_openLayer(link.href + "&uidvalidity=" + state.uidvalidity);
	});
	if (row.attach) link.after(fn_new('<i class="fa fa-paperclip text-muted" title="${t['첨부파일']}" role="img" aria-label="${t['첨부파일']}"></i>'));
	fields[0].textContent = person;
	fields[0].title = fn_isSent() ? person : row.fromMail;
	fields[1].textContent = fn_mailSize(row.size);
	fields[2].textContent = date;
	fn_el(".showField", el).textContent = person + " " + date;
	return el;
}

// 더 보기. 저장한 메일을 모두 표시했으면 이전 메일을 받는다
var moreLoading = false;
async function fn_more() {
	if (moreLoading) return;
	moreLoading = true;
	const more = fn_el("#mailMore button");
	try {
		const before = fn_els(".mailRow").length;
		mailLimit += PAGE;
		await fn_draw();
		if (fn_els(".mailRow").length < before + PAGE) {
			more.disabled = true;
			more.replaceChildren(fn_new('<span class="spinner-border spinner-border-sm" aria-hidden="true"></span>'), " " + fn_t("이전 메일을 가져오고 있습니다."));
			await fn_busy(fn_mailOlder(mailDb, mailBox));
			await fn_draw();
		}
	} catch (e) {
		mailMore = false;
		fn_mailError(e, "#mailError");
	}
	more.disabled = false;
	more.textContent = fn_t("더 보기");
	moreLoading = false;
	// 아직 화면 안에 있으면 계속 받는다. 검색 중에는 끝없이 받지 않도록 직접 누를 때만
	const button = fn_el("#mailMore");
	if (mailMore && !fn_el("#mailKeyword").value && !fn_el("#mailFilter").value && !fn_el("#mailFlagged").checked && button.getBoundingClientRect().top < window.innerHeight) fn_more();
}

// 메일 서버에서 검색. 본문과 아직 받지 않은 이전 메일도 찾는다
async function fn_search() {
	const word = fn_el("#mailKeyword").value.trim();
	if (!word) {
		fn_alert(fn_t("검색어를 입력해 주세요."));
		return;
	}
	const button = fn_el("#btnSearch"), info = fn_el("#mailState"), before = info.textContent;
	button.disabled = true;
	info.textContent = fn_t("메일 서버에서 검색하고 있습니다.");
	try {
		const state = await mailDb.boxes.get(fn_mailKey(mailBox));
		const rows = await fn_busy(fn_mailAjax("mailSearch", mailBox, {uidvalidity: state ? state.uidvalidity : 0, keyword: word}));
		mailFound = rows.sort(function(a, b) { return b.date - a.date; });
		mailChecked.clear();
		await fn_draw();
	} catch (e) {
		fn_mailError(e);
	}
	info.textContent = before;
	button.disabled = false;
}

function fn_clearSearch() {
	mailFound = null;
	fn_val("#mailKeyword", "");
	fn_draw();
}

/* ---------- 메일 처리 */
function fn_checkAll(checked) {
	fn_els(".mailRow").forEach(function(el) {
		fn_el("input", el).checked = checked;
		if (checked) mailChecked.add(Number(el.dataset.uid));
		else mailChecked.delete(Number(el.dataset.uid));
	});
}

async function fn_action(action, value, msg, uids) {
	uids = uids || Array.from(mailChecked);
	if (!uids.length) {
		fn_alert(fn_t("메일을 선택해 주세요."));
		return;
	}
	if (msg && !await fn_confirm(msg)) return;
	try {
		const state = await mailDb.boxes.get(fn_mailKey(mailBox));
		await fn_mailAction(mailDb, mailBox, state.uidvalidity, uids, action, value);
		fn_mailChanged(uids, action, value);
		if (action === "move" || action === "delete") mailChecked.clear();
		await fn_sync();
	} catch (e) {
		fn_mailError(e);
	}
}

// 메일을 처리한 결과를 화면에 반영. 읽기 화면(MailRead.jsp)에서도 호출한다
function fn_mailChanged(uids, action, value) {
	if (mailFound) {
		if (action === "move" || action === "delete") mailFound = mailFound.filter(function(row) { return !uids.includes(row.uid); });
		else mailFound.forEach(function(row) { if (uids.includes(row.uid)) row[action] = value; });
	}
	fn_draw();
}
function fn_move() {
	const uids = Array.from(mailChecked);
	if (!uids.length) {
		fn_alert(fn_t("메일을 선택해 주세요."));
		return;
	}
	fn_mailPickFolder(mailFolders, mailBox.folder, function(name) { fn_action("move", name, null, uids); });
}
function fn_delete() {
	fn_action("delete", null, mailRole === "trash" ? fn_t("완전히 삭제하시겠습니까? 되돌릴 수 없습니다.") : fn_t("삭제하시겠습니까? 메일 서버의 휴지통으로 옮깁니다."));
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-envelope fa-fw"></i> <span id="mailTitle">${t['메일']}</span></h1>
                </div>
            </div>

            <div id="mailPage" class="mailPage" data-userno="<c:out value="${sessionScope.userno}"/>" data-emino="<c:out value="${account.emino}"/>" data-key="<c:out value="${account.cacheKey}"/>"
            	data-folder="<c:out value="${folder}"/>">
            	<div class="mailSide">
            		<div id="mailFolders" class="list-group"></div>
            		<div class="mailFolderBtns">
            			<button type="button" class="btn btn-sm btn-light" data-onclick="fn_folder(false)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['메일함']}</button>
            			<button type="button" class="btn btn-sm btn-light" id="btnFolderEdit" data-onclick="fn_folder(true)" style="display:none">${t['이름 변경']}</button>
            			<button type="button" class="btn btn-sm btn-light" id="btnFolderDelete" data-onclick="fn_folderDelete()" style="display:none">${t['삭제']}</button>
            		</div>
            	</div>

            	<div class="mailMain">
            		<div id="mailError" class="alert alert-danger" role="alert" style="display:none"></div>
            		<div class="pageToolbar">
	                	<div class="d-flex flex-wrap gap-1 align-items-center">
				            <button type="button" class="btn btn-light btnCreate" title="<s:message code="nav.mailNew"/>" data-onclick="fn_openLayer('mailForm')">
				            <svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="nav.mailNew"/></button>
				            <button type="button" class="btn btn-light" data-onclick="fn_delete()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
			            	<button type="button" class="btn btn-light" data-onclick="fn_move()">${t['이동']}</button>
		            		<select id="mailFilter" class="form-select w-auto" aria-label="${t['표시할 메일']}" data-onchange="fn_draw()">
		            			<option value="">${t['전체']}</option>
		            			<option value="read">${t['읽음']}</option>
		            			<option value="unread">${t['안 읽음']}</option>
		            			<option value="attach">${t['첨부파일']}</option>
		            		</select>
		            		<button type="button" class="btn btn-light" title="${t['새 메일 확인']}" aria-label="${t['새 메일 확인']}" data-onclick="fn_syncNow()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#refresh"/></svg></button>
		            		<span id="mailState" class="small text-muted" role="status"></span>
	                	</div>
			            <form class="searchBar" data-onsubmit="fn_search(); return false">
			            	<label class="text-nowrap"><input type="checkbox" id="mailFlagged" data-onchange="fn_draw()"> ${t['별표']}</label>
			            	<div class="searchBox">
			            		<input type="text" id="mailKeyword" maxlength="100" placeholder="${t['제목, 사람']}" aria-label="${t['검색어']}" autocomplete="off">
			            		<button type="submit" id="btnSearch" title="${t['메일 서버에서 본문까지 검색']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
			            	</div>
			            </form>
            		</div>

		            <div class="card"> 
		            	<div id="mailProgress" class="mailProgress"></div>
		            	<div class="card-body">
		            		<div id="mailFoundInfo" class="alert alert-info" style="display:none">${t['메일 서버에서 본문까지 검색한 결과입니다. 최근 200통까지 표시합니다.']} <a href="#" class="alert-link" data-onclick="fn_clearSearch(); return false">${t['검색 취소']}</a></div>
							<div class="listHead">
								<div class="listHiddenField"><input id="chkall" title="${t['모두선택']}" data-onclick="fn_checkAll(this.checked)" type="checkbox"></div>
								<div class="listTitle">${t['제목']}</div>
								<div class="listHiddenField field130" id="mailPerson">${t['보낸 사람']}</div>
								<div class="listHiddenField field80">${t['크기']}</div>
								<div class="listHiddenField field130">${t['날짜']}</div>
							</div> 
							<div id="mailRows"><div class="mailLoading"><span class="spinner-border text-primary" aria-hidden="true"></span>${t['메일을 가져오고 있습니다.']}</div></div>
							<div id="mailMore" class="text-center mt-3" style="display:none"><button type="button" class="btn btn-light" data-onclick="fn_more()">${t['더 보기']}</button></div>
		            	</div>    
		            </div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupFolders" class="modal" tabindex="-1" role="dialog"></div>
</body>

</html>
