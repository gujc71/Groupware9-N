<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['js/lexical/lexicalEditor.css']}" rel="stylesheet">
    <link href="${asset['css/mail.css']}" rel="stylesheet">
    <script src="${asset['js/lexical/lexicalEditor.js']}"></script>
    <script src="${asset['js/editor.js']}"></script>
    <script src="${asset['js/dexie.min.js']}"></script>
    <script src="${asset['js/purify.min.js']}"></script>
    <script src="${asset['js/mail.js']}"></script>
<script nonce="${cspNonce}">
fn_ready(async function() {
	["strTo", "strCc", "strBcc"].forEach(function(name) { recipients[name] = fn_mailRecipient("#" + name, fn_loadAddress); });
	const param = new URLSearchParams(location.search);
	if (param.get("mode")) {
		fn_el("#btnSend").disabled = true;
		fn_show("#sendSpinner", true);
		fn_el("#sendState").textContent = fn_t("원래 메일을 가져오고 있습니다.");
		try {
			await fn_quote(param);
		} catch (e) {
			fn_el("#sendState").textContent = "";
			fn_mailError(e);
		}
		fn_show("#sendSpinner", false);
		fn_el("#btnSend").disabled = false;
	}
	fn_createEditor('emcontents');
});

// 답장과 전달. 원래 메일을 인용하고, 전달이면 첨부파일도 붙인다. 원래 메일은 브라우저에서 해석하므로 여기에서 채운다
async function fn_quote(param) {
	const mode = param.get("mode"), data = fn_el("#form1").dataset, account = fn_el("#emino").dataset;
	const db = fn_mailOpen(data.userno), box = {emino: param.get("emino"), key: account.key, folder: param.get("folder")};
	const mail = await fn_mailParse(await fn_mailRaw(db, box, param.get("uidvalidity"), param.get("uid")));
	db.close();
	const isMine = function(item) { return account.user.toLowerCase() === item.address.toLowerCase(); };
	const join = function(list) { return list.map(fn_mailAddress).join("; "); };
	const prefix = mode === "forward" ? "FW: " : "RE: ";
	const subject = mail.subject.toUpperCase().startsWith(prefix.trim()) ? mail.subject : prefix + mail.subject;
	fn_val("#emsubject", subject.slice(0, 150));

	if (mode !== "forward") {
		// 내가 보낸 메일이면 받은 사람에게 다시 보낸다
		const isSent = mail.from && isMine(mail.from);
		const to = isSent ? mail.to : mail.replyTo.length ? mail.replyTo : mail.from ? [mail.from] : [];
		recipients.strTo.set(to);
		if (mode === "replyall") {
			const seen = new Set(to.map(function(item) { return item.address.toLowerCase(); }));
			recipients.strCc.set((isSent ? [] : mail.to).concat(mail.cc).filter(function(item) {
				const address = item.address.toLowerCase();
				return !isMine(item) && !seen.has(address) && seen.add(address);
			}));
		}
		fn_val("#inreplyto", mail.messageId);
	}

	// 본문 이미지는 서버에 올려서 에디터에 넣은 이미지와 같게 한다. 보낼 때 메일에 포함된다
	const body = await fn_mailHtml(mail, function(file) { return fn_uploadEditorImage(new Blob([file.content], {type: file.type}), file.filename); }, param.get("images") === "Y");
	const text = function(value) { return fn_new("<div></div>", value).innerHTML; };
	fn_el("#emcontents").value += "<p>-----Original Message-----</p><p>" + fn_t("보낸 사람") + ": " + text(mail.from ? join([mail.from]) : "")
		+ "<br>" + fn_t("날짜") + ": " + text(fn_mailDate(mail.date)) + "<br>" + fn_t("받는 사람") + ": " + text(join(mail.to)) + "<br>" + fn_t("제목") + ": " + text(mail.subject) + "</p>" + body.html;
	if (mode === "forward" && body.files.length) {
		const transfer = new DataTransfer();
		body.files.forEach(function(file) { transfer.items.add(new File([file.content], file.filename, {type: file.type})); });
		fn_el("#uploadfile").files = transfer.files;
		fn_drawFiles();
	}
	fn_el("#sendState").textContent = body.blocked ? fn_t("외부 이미지는 빼고 인용했습니다. 읽기 화면에서 이미지를 표시한 뒤 답장이나 전달을 누르면 함께 넣습니다.") : "";
}

// 고른 첨부파일의 이름
function fn_drawFiles() {
	fn_el("#uploadNames").textContent = Array.from(fn_el("#uploadfile").files).map(function(file) { return file.name + " (" + fn_mailSize(file.size) + ")"; }).join(", ");
}

// 보내기. 실패해도 작성한 내용이 그대로 있도록 Ajax로 보낸다
function fn_send() {
	if ( ! recipients.strTo.check(fn_t("받는 사람")) || ! recipients.strCc.check() || ! recipients.strBcc.check()) return;
	if ( ! checkInputValue("#emsubject", fn_t("제목"))) return;

	fn_updateEditor("emcontents");
	if ( ! checkInputValue("#emcontents", fn_t("내용"))) return;
	const button = fn_el("#btnSend");
	button.disabled = true;		// 두 번 보내지 않도록
	fn_show("#sendSpinner", true);
	fn_el("#sendState").textContent = fn_t("보내고 있습니다.");
	fn_ajax("mailSend", new FormData(fn_el("#form1"))).then(async function() {
		// 처음 보내면 메일 서버에 보낸 메일함이 생기므로 메일함 목록을 다시 받게 한다
		const db = fn_mailOpen(fn_el("#form1").dataset.userno);
		await db.folders.update(fn_el("#emino").dataset.key, {date: 0}).catch(console.error);
		db.close();
		fn_alert(fn_t("메일을 보냈습니다."));
		fn_finishLayer("receiveMailList");
	}).catch(function(e) {
		button.disabled = false;
		fn_show("#sendSpinner", false);
		fn_el("#sendState").textContent = "";
		if (e.status !== 400 && e.status !== 401) fn_alert(fn_t("처리 결과를 확인하지 못했습니다. 다시 보내기 전에 보낸 메일함을 확인해 주세요."));
	});
}

// 받는 사람. 직원과 연락처는 처음 필요할 때 한 번만 받고, 자동 완성과 선택 창에서 함께 쓴다
var recipients = {}, addressLoading = null;
function fn_loadAddress() {
	if (!addressLoading) {
		addressLoading = fn_get("contactSelectList", null, {quiet: true});
		addressLoading.catch(function() { addressLoading = null; });		// 다음에 다시 시도
	}
	return addressLoading;
}

// 조직도와 주소록에서 선택 (ContactSelect.jsp)
var pickTarget = null;
function fn_pick(target) {
	pickTarget = target;
	Promise.all([fn_get("contactSelect"), fn_loadAddress()]).then(function(results) {
		fn_showPopup("#popupUsers", results[0]);
		fn_setAddresses(results[1], recipients[target].get());
	}).catch(function(e) { fn_mailError(e); });
}
function fn_selectAddresses(items) {
	recipients[pickTarget].set(items);
	fn_modal("#popupUsers", false);
}
</script>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-envelope fa-fw"></i> ${t['메일작성']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div> 
            	<form id="form1" name="form1" role="form" method="post" data-onsubmit="fn_send(); return false" data-userno="<c:out value="${sessionScope.userno}"/>">
            		<input type="hidden" name="inreplyto" id="inreplyto">
					<div class="card">
	                    <div class="card-body">
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['보내는 사람']}</label>
	                            <div class="col-xl-4">
	                            	<input type="hidden" id="emino" name="emino" value="<c:out value="${account.emino}"/>" data-user="<c:out value="${account.emiuser}"/>" data-key="<c:out value="${account.cacheKey}"/>">
	                            	<div class="form-control-plaintext"><c:out value="${account.usernm}"/> &lt;<c:out value="${account.emiuser}"/>&gt;</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="strToInput">${t['받는 사람']}</label>
	                            <div class="col-xl-10">
	                            	<input type="hidden" id="strTo" name="strTo" value="<c:out value="${to}"/>">
	                            	<div class="input-group">
	                            		<div class="form-control mailBox"><div class="mailChips"><input type="text" id="strToInput" autocomplete="off" role="combobox" aria-autocomplete="list"></div></div>
	                            		<button type="button" class="btn btn-light" data-onclick="fn_pick('strTo')" title="${t['조직도와 주소록에서 받는 사람 선택']}" aria-label="${t['조직도와 주소록에서 받는 사람 선택']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg></button>
	                            	</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="strCcInput">${t['메일|참조']}</label>
	                            <div class="col-xl-10">
	                            	<input type="hidden" id="strCc" name="strCc">
	                            	<div class="input-group">
	                            		<div class="form-control mailBox"><div class="mailChips"><input type="text" id="strCcInput" autocomplete="off" role="combobox" aria-autocomplete="list"></div></div>
	                            		<button type="button" class="btn btn-light" data-onclick="fn_pick('strCc')" title="${t['조직도와 주소록에서 참조 선택']}" aria-label="${t['조직도와 주소록에서 참조 선택']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg></button>
	                            	</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="strBccInput">${t['숨은 참조']}</label>
	                            <div class="col-xl-10">
	                            	<input type="hidden" id="strBcc" name="strBcc">
	                            	<div class="input-group">
	                            		<div class="form-control mailBox"><div class="mailChips"><input type="text" id="strBccInput" autocomplete="off" role="combobox" aria-autocomplete="list"></div></div>
	                            		<button type="button" class="btn btn-light" data-onclick="fn_pick('strBcc')" title="${t['조직도와 주소록에서 숨은 참조 선택']}" aria-label="${t['조직도와 주소록에서 숨은 참조 선택']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg></button>
	                            	</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['제목']}</label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="emsubject" name="emsubject" maxlength="150">
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <div class="col-xl-12">
	                            	<textarea class="form-control" id="emcontents" name="emcontents"><c:out value="${contents}"/></textarea>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2" for="uploadfile"><s:message code="board.file"/></label>
	                            <div class="col-xl-10">
	                            	<input type="file" name="uploadfile" id="uploadfile" multiple data-onchange="fn_drawFiles()">
	                            	<div id="uploadNames" class="small"></div>
	                            	<div class="form-text">${t['모두 합쳐서 25MB까지 보낼 수 있습니다.']}</div>
	                            </div>
	                        </div>
	                    </div>
	                </div>
			        <div class="btnBar">
    			        <button class="btn btn-primary" id="btnSend"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#send"/></svg> ${t['보내기']}</button>
    			        <span id="sendSpinner" class="spinner-border spinner-border-sm text-muted" style="display:none" aria-hidden="true"></span> <span id="sendState" class="small text-muted" role="status"></span>
    			        <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
			        </div>
				</form>	
                
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
