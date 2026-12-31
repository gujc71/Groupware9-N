<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/mail.css']}" rel="stylesheet">
    <script src="${asset['js/dexie.min.js']}"></script>
    <script src="${asset['js/purify.min.js']}"></script>
    <script src="${asset['js/mail.js']}"></script>
<script nonce="${cspNonce}">
var mailDb = null, mailBox = null, mailUid = 0, mailValidity = 0, mailInfo = null, mailRemote = false;
var mailFolders = [];
var mailUrls = [];		// 본문 이미지와 첨부파일의 blob 주소

fn_ready(async function() {
	const data = fn_el("#mailPage").dataset;
	mailDb = fn_mailOpen(data.userno);
	mailBox = {emino: data.emino, key: data.key, folder: data.folder};
	mailUid = Number(data.uid);
	fn_onLeave(fn_revoke);
	try {
		const state = await mailDb.boxes.get(fn_mailKey(mailBox));
		mailValidity = data.uidvalidity || (state ? state.uidvalidity : 0);
		const raw = await fn_mailRaw(mailDb, mailBox, mailValidity, mailUid);
		mailInfo = await fn_mailParse(raw);
		fn_drawInfo();
		await fn_drawBody();
		fn_show("#mailView, .mailBtn", true);
		fn_show("#mailLoading", false);
	} catch (e) {
		fn_show("#mailLoading", false);
		fn_mailError(e, "#mailError");
		return;
	}
	const row = await mailDb.messages.get([fn_mailKey(mailBox), mailUid]);
	if (!row || !row.seen) fn_action("seen", true).catch(console.error);
	const saved = await mailDb.folders.get(mailBox.key);
	mailFolders = saved ? saved.list : [];
	mailFolders.forEach(function(item) {
		if (item.name === mailBox.folder && item.role === "trash") fn_el("#btnDelete").dataset.msg = fn_t("완전히 삭제하시겠습니까? 되돌릴 수 없습니다.");
	});
});

function fn_revoke() {
	mailUrls.splice(0).forEach(function(url) { URL.revokeObjectURL(url); });
}
function fn_url(file, type) {
	const url = URL.createObjectURL(new Blob([file.content], {type: type}));
	mailUrls.push(url);
	return url;
}

function fn_drawInfo() {
	const names = function(list) { return list.map(function(item) { return item.name && item.name !== item.address ? item.name + " <" + item.address + ">" : item.address; }).join("; "); };
	fn_el("#mailSubject").textContent = mailInfo.subject || fn_t("(제목 없음)");
	fn_el("#mailFrom").textContent = (mailInfo.from ? names([mailInfo.from]) : "") + " " + fn_mailDate(mailInfo.date);
	["to", "cc", "bcc"].forEach(function(type) {
		fn_el("#mail_" + type).textContent = names(mailInfo[type]);
		fn_show("#row_" + type, mailInfo[type].length > 0);
	});
}

async function fn_drawBody() {
	fn_revoke();
	const body = await fn_mailHtml(mailInfo, function(file) { return fn_url(file, file.type); }, mailRemote);
	fn_mailFrame(fn_el("#mailBody"), body.html, mailRemote);
	fn_show("#mailBlocked", body.blocked);

	const list = fn_el("#mailFiles");
	list.replaceChildren();
	body.files.forEach(function(file) {
		// 첨부한 HTML이 이 사이트의 권한으로 열리지 않도록 항상 내려받게 한다
		const item = fn_new('<div><a></a> <span class="text-muted small"></span></div>'), link = fn_el("a", item);
		link.href = fn_url(file, "application/octet-stream");
		link.download = link.textContent = file.filename;
		fn_el("span", item).textContent = fn_mailSize(file.content.byteLength);
		list.append(item);
	});
	fn_show("#row_files", body.files.length > 0);
}

// 외부 이미지 표시
function fn_showImages() {
	mailRemote = true;
	fn_drawBody();
}

async function fn_action(action, value) {
	await fn_mailAction(mailDb, mailBox, mailValidity, [mailUid], action, value);
	const main = fn_isLayer() ? parent : null;
	if (main && main.fn_mailChanged) {
		main.fn_mailChanged([mailUid], action, value);
		main.fn_sync().catch(main.fn_syncError);
	}
}
// 처리하고 닫는다
async function fn_actionClose(action, value, msg) {
	if (msg && !await fn_confirm(msg)) return;
	fn_action(action, value).then(function() {
		fn_closeLayer("receiveMailList?" + new URLSearchParams({folder: mailBox.folder}));
	}).catch(function(e) { fn_mailError(e); });
}
function fn_move() {
	fn_mailPickFolder(mailFolders, mailBox.folder, function(name) { fn_actionClose("move", name); });
}
function fn_reply(mode) {
	fn_openLayer("mailForm?" + new URLSearchParams({mode: mode, emino: mailBox.emino, folder: mailBox.folder, uidvalidity: mailValidity, uid: mailUid, images: mailRemote ? "Y" : ""}));
}
// 원문을 파일로 저장
async function fn_saveRaw() {
	const link = document.createElement("a");
	link.href = fn_url({content: await fn_mailRaw(mailDb, mailBox, mailValidity, mailUid)}, "message/rfc822");
	link.download = (mailInfo.subject || "mail").replace(/[\\/:*?"<>|]/g, "_").slice(0, 80) + ".eml";
	link.click();
}
</script>    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-envelope fa-fw"></i> ${t['메일']}</h1>
                </div>
            </div>
            
            <div id="mailPage" data-userno="<c:out value="${sessionScope.userno}"/>" data-emino="<c:out value="${account.emino}"/>" data-key="<c:out value="${account.cacheKey}"/>"
            	data-folder="<c:out value="${folder}"/>" data-uidvalidity="<c:out value="${uidvalidity}"/>" data-uid="<c:out value="${uid}"/>">
            	<div id="mailLoading" class="mailLoading" role="status"><span class="spinner-border text-primary" aria-hidden="true"></span>${t['메일을 가져오고 있습니다.']}</div>
            	<div id="mailError" class="alert alert-danger" role="alert" style="display:none"></div>
            	<div id="mailView" style="display:none">
					<div class="card-header readHeader" id="mailSubject"></div>
					<div class="card readBody">
		                <div class="card-body">
							<div class="list-group mailInfo">
								<div class="list-group-item"><label>${t['보낸 사람']}</label><div id="mailFrom"></div></div>
								<div class="list-group-item" id="row_to"><label>${t['받는 사람']}</label><div id="mail_to"></div></div>
								<div class="list-group-item" id="row_cc"><label>${t['메일|참조']}</label><div id="mail_cc"></div></div>
								<div class="list-group-item" id="row_bcc"><label>${t['숨은 참조']}</label><div id="mail_bcc"></div></div>
								<div class="list-group-item" id="row_files"><label>${t['파일']}</label><div id="mailFiles"></div></div>
				            </div> 
				            <div id="mailBlocked" class="alert alert-warning mt-3 mb-0" style="display:none">${t['읽은 것을 보낸 사람이 알 수 없도록 외부 이미지를 표시하지 않았습니다.']} <a href="#" class="alert-link" data-onclick="fn_showImages(); return false">${t['이미지 표시']}</a></div>
				            <div class="mt-3" id="mailBody"></div>
		                </div> 
	                </div>
                </div>
                <div class="btnBar">
                    <button type="button" class="btn btn-primary mailBtn" style="display:none" data-onclick="fn_reply('reply')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#undo"/></svg> ${t['답장']}</button>
                    <button type="button" class="btn btn-outline-primary mailBtn" style="display:none" data-onclick="fn_reply('replyall')">${t['전체 답장']}</button>
                    <button type="button" class="btn btn-outline-primary mailBtn" style="display:none" data-onclick="fn_reply('forward')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#send"/></svg> ${t['전달']}</button>
                   	<button type="button" class="btn btn-light mailBtn" style="display:none" data-onclick="fn_actionClose('seen', false)">${t['안 읽음으로']}</button>
                   	<button type="button" class="btn btn-light mailBtn" style="display:none" data-onclick="fn_move()">${t['이동']}</button>
                   	<button type="button" class="btn btn-light mailBtn" style="display:none" data-onclick="fn_saveRaw()">${t['원문 저장']}</button>
                    <button type="button" class="btn btn-outline-primary mailBtn" style="display:none" id="btnDelete" data-msg="${t['삭제하시겠습니까? 메일 서버의 휴지통으로 옮깁니다.']}" data-onclick="fn_actionClose('delete', null, this.dataset.msg)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
                    <button type="button" class="btn btn-outline-primary" data-onclick="fn_closeLayer('receiveMailList')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupFolders" class="modal" tabindex="-1" role="dialog"></div>
</body>

</html>
