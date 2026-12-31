<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
var ptno = "<c:out value="${task.ptno}"/>";
function fn_result(result){
	if (result==="OK") fn_refreshPage();
	else fn_alert(result);
}
async function fn_taskSave(){
	if ( ! checkInputValue("#pttitle", fn_t("업무명"))) return;
	<c:if test="${task.waitcnt>0 and task.ptstatus=='1'}">if (fn_el("#ptstatus").value !== "1" && !await fn_confirm(fn_t("끝나지 않은 선행 업무가 있습니다. 그래도 옮기시겠습니까?"))) return;</c:if>
	fn_ajax("taskSave", new URLSearchParams(new FormData(document.taskForm)).toString()).then(function(result){
		if (result==="OK") fn_alert(fn_t("저장했습니다."));
		fn_result(result);
	});
}
async function fn_taskDelete(){
	if (!await fn_confirm("<s:message code="ask.Delete"/>")) return;
	fn_ajax("taskDelete", {ptno: ptno}).then(function(result){
		if (result==="OK") fn_closeLayer("projectRead?prno=<c:out value="${task.prno}"/>");
		else fn_alert(result);
	});
}
function fn_subSave(){
	if ( ! checkInputValue("#subtitle", fn_t("하위 업무"))) return;
	fn_ajax("taskSave", {prno: "<c:out value="${task.prno}"/>", parentno: ptno, pttitle: fn_el("#subtitle").value, ptstatus: "1", ptpriority: "2", managerno: fn_el("#submanager").value}).then(fn_result);
}
function fn_linkSave(){
	if (!fn_el("#prevno").value) return fn_alert(fn_t("선행 업무를 선택해 주세요."));
	fn_ajax("taskLinkSave", {ptno: ptno, prevno: fn_el("#prevno").value}).then(fn_result);
}
function fn_linkDelete(prevno){
	fn_ajax("taskLinkDelete", {ptno: ptno, prevno: prevno}).then(fn_result);
}
function fn_timeSave(){
	if ( ! checkInputValue("#tthour", fn_t("투입 시간"))) return;
	fn_ajax("taskTimeSave", {ptno: ptno, ttdate: fn_el("#ttdate").value, tthour: fn_el("#tthour").value, ttmemo: fn_el("#ttmemo").value}).then(fn_result);
}
async function fn_timeDelete(ttno){
	if (await fn_confirm("<s:message code="ask.Delete"/>")) fn_ajax("taskTimeDelete", {ttno: ttno}).then(fn_result);
}
function fn_replySave(){
	if ( ! checkInputValue("#trcontents", fn_t("댓글"))) return;
	fn_ajax("taskReplySave", {ptno: ptno, trcontents: fn_el("#trcontents").value}).then(fn_result);
}
async function fn_replyDelete(trno){
	if (await fn_confirm("<s:message code="ask.Delete"/>")) fn_ajax("taskReplyDelete", {trno: trno}).then(fn_result);
}
function fn_fileSave(input){
	if (!input.files.length) return;
	const data = new FormData();
	data.append("ptno", ptno);
	Array.from(input.files).forEach(function(file) { data.append("uploadfile", file); });
	fn_ajax("taskFileSave", data).then(fn_result);
}
async function fn_fileDelete(fileno){
	if (await fn_confirm("<s:message code="ask.Delete"/>")) fn_ajax("taskFileDelete", {fileno: fileno}).then(fn_result);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-diagram-project fa-fw"></i> ${t['업무']}</h1>
                </div>
            </div>

            <p><a href="projectRead?prno=<c:out value="${task.prno}"/>" target="_top"><i class="fa fa-diagram-project fa-fw"></i> <c:out value="${task.prtitle}"/></a>
            	<c:if test="${not empty task.parenttitle}"> › <a href="taskRead?ptno=<c:out value="${task.parentno}"/>"><c:out value="${task.parenttitle}"/></a></c:if>
            	<span class="text-muted ms-2">${t['작성|등록']} <c:out value="${task.usernm}"/>, <c:out value="${task.insertdate}"/></span></p>
            <div class="row">
            <div class="col-xl-7">
            <form id="taskForm" name="taskForm" class="card mb-3" data-onsubmit="fn_taskSave(); return false">
            	<div class="card-body">
            		<input type="hidden" name="ptno" value="<c:out value="${task.ptno}"/>">
            		<input type="hidden" name="prno" value="<c:out value="${task.prno}"/>">
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="pttitle">${t['업무명']}</label><div class="col-sm-9"><input type="text" class="form-control" id="pttitle" name="pttitle" maxlength="100" value="<c:out value="${task.pttitle}"/>"></div></div>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="ptstatus">${t['단계']}</label><div class="col-sm-9"><select class="form-select" id="ptstatus" name="ptstatus">
            			<c:forTokens var="item" items="1:할 일,2:진행 중,3:검토,4:완료" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${task.ptstatus==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens></select></div></div>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="managerno">${t['담당자']}</label><div class="col-sm-9"><select class="form-select" id="managerno" name="managerno">
            			<option value="">${t['담당자 없음']}</option>
            			<c:forEach var="member" items="${memberList}"><option value="<c:out value="${member.userno}"/>" <c:if test="${member.userno==task.managerno}">selected</c:if>><c:out value="${member.usernm}"/></option></c:forEach></select></div></div>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="ptpriority">${t['우선순위']}</label><div class="col-sm-9"><select class="form-select" id="ptpriority" name="ptpriority">
            			<c:forTokens var="item" items="3:높음,2:보통,1:낮음" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${task.ptpriority==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens></select></div></div>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label">${t['기간']}</label><div class="col-sm-9 d-flex align-items-center gap-1"><input type="date" class="form-control" name="startdate" aria-label="${t['시작일']}" value="<c:out value="${task.startdate}"/>"> ~ <input type="date" class="form-control" name="duedate" aria-label="${t['마감일']}" value="<c:out value="${task.duedate}"/>"></div></div>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="planhour">${t['예상 시간']}</label><div class="col-sm-9"><input type="number" class="form-control" id="planhour" name="planhour" min="0.25" max="9999" step="0.25" value="<c:out value="${task.planhour}"/>"></div></div>
            		<c:if test="${not empty milestoneList}">
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="pmno">${t['마일스톤']}</label><div class="col-sm-9"><select class="form-select" id="pmno" name="pmno">
            			<option value="">${t['없음']}</option>
            			<c:forEach var="item" items="${milestoneList}"><option value="<c:out value="${item.pmno}"/>" <c:if test="${item.pmno==task.pmno}">selected</c:if>><c:out value="${item.pmtitle}"/> (<c:out value="${item.pmdate}"/>)</option></c:forEach></select></div></div>
            		</c:if>
            		<c:if test="${empty subList}">
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="parentno">${t['상위 업무']}</label><div class="col-sm-9"><select class="form-select" id="parentno" name="parentno">
            			<option value="">${t['없음']}</option>
            			<c:forEach var="parent" items="${parentList}"><option value="<c:out value="${parent.ptno}"/>" <c:if test="${parent.ptno==task.parentno}">selected</c:if>><c:out value="${parent.pttitle}"/></option></c:forEach></select></div></div>
            		</c:if>
            		<div class="row mb-3"><label class="col-sm-3 col-form-label" for="ptcontents">${t['설명']}</label><div class="col-sm-9"><textarea class="form-control" id="ptcontents" name="ptcontents" rows="6" maxlength="5000"><c:out value="${task.ptcontents}"/></textarea></div></div>
            		<div class="btnBar">
            			<button type="button" class="btn btn-outline-danger" data-onclick="fn_taskDelete()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
            			<button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            			<c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-title="<c:out value="${task.pttitle}"/>" data-onclick="fn_share('taskRead?ptno=<c:out value="${task.ptno}"/>', this.dataset.title)"><i class="far fa-comments"></i> ${t['대화방에 공유']}</button></c:if>
            			<button type="button" class="btn btn-light" data-onclick="fn_closeLayer('projectRead?prno=<c:out value="${task.prno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
            		</div>
            	</div>
            </form>
            </div>
            <div class="col-xl-5">
            	<c:if test="${empty task.parentno}">
            	<div class="card mb-3">
            		<div class="card-header">${t['하위 업무']}</div>
            		<div class="card-body">
            			<c:forEach var="sub" items="${subList}">
            				<div class="mb-1"><i class="${sub.ptstatus=='4' ? 'fa fa-circle-check text-success' : 'far fa-circle text-muted'} fa-fw"></i> <a href="taskRead?ptno=<c:out value="${sub.ptno}"/>"><c:out value="${sub.pttitle}"/></a> <span class="small text-muted"><c:out value="${sub.managernm}"/> <c:if test="${not empty sub.duedate}">~<c:out value="${sub.duedate}"/></c:if></span></div>
            			</c:forEach>
            			<div class="d-flex gap-1 mt-2">
            				<input type="text" class="form-control" id="subtitle" maxlength="100" placeholder="${t['하위 업무 추가']}" aria-label="${t['하위 업무']}" data-onenter="fn_subSave()">
            				<select class="form-select w-auto" id="submanager" aria-label="${t['담당자']}"><option value="">${t['담당자']}</option><c:forEach var="member" items="${memberList}"><option value="<c:out value="${member.userno}"/>"><c:out value="${member.usernm}"/></option></c:forEach></select>
            				<button type="button" class="btn btn-outline-primary text-nowrap" data-onclick="fn_subSave()">${t['추가']}</button>
            			</div>
            		</div>
            	</div>
            	</c:if>
            	<div class="card mb-3">
            		<div class="card-header">${t['선행 업무']}</div>
            		<div class="card-body">
            			<c:forEach var="prev" items="${prevList}">
            				<div class="mb-1"><i class="${prev.ptstatus=='4' ? 'fa fa-circle-check text-success' : 'fa fa-lock text-muted'} fa-fw"></i> <a href="taskRead?ptno=<c:out value="${prev.ptno}"/>"><c:out value="${prev.pttitle}"/></a> <span class="small text-muted"><c:out value="${prev.managernm}"/> <c:if test="${not empty prev.duedate}">~<c:out value="${prev.duedate}"/></c:if></span>
            					<a href="#" title="${t['연결 해제']}" data-onclick="fn_linkDelete('<c:out value="${prev.ptno}"/>'); return false" class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg></a></div>
            			</c:forEach>
            			<c:if test="${not empty linkList}">
            			<div class="d-flex gap-1 mt-2">
            				<select class="form-select" id="prevno" aria-label="${t['선행 업무']}"><option value="">${t['먼저 끝나야 하는 업무']}</option><c:forEach var="item" items="${linkList}"><option value="<c:out value="${item.ptno}"/>"><c:out value="${item.pttitle}"/></option></c:forEach></select>
            				<button type="button" class="btn btn-outline-primary text-nowrap" data-onclick="fn_linkSave()">${t['추가']}</button>
            			</div>
            			</c:if>
            			<c:if test="${not empty nextList}"><div class="small text-muted mt-2">${t['후행 업무']}:
            				<c:forEach var="next" items="${nextList}" varStatus="status"><c:if test="${!status.first}">, </c:if><a href="taskRead?ptno=<c:out value="${next.ptno}"/>"><c:out value="${next.pttitle}"/></a></c:forEach></div></c:if>
            		</div>
            	</div>
            	<div class="card mb-3">
            		<div class="card-header">${t['투입 시간']} <span class="float-end ${not empty task.planhour and useSum+0 gt task.planhour+0 ? 'text-danger' : 'text-muted'}"><c:out value="${useSum}"/><c:if test="${not empty task.planhour}"> / <c:out value="${task.planhour}"/></c:if></span></div>
            		<div class="card-body">
            			<c:forEach var="item" items="${timeList}">
            				<div class="mb-1"><c:out value="${item.ttdate}"/> <c:out value="${item.usernm}"/> <b><c:out value="${item.tthour}"/></b>${t['단위|시간']} <span class="small text-muted"><c:out value="${item.ttmemo}"/></span>
            					<c:if test="${item.userno==sessionScope.userno}"><a href="#" title="<s:message code="common.btnDelete"/>" data-onclick="fn_timeDelete('<c:out value="${item.ttno}"/>'); return false" class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></a></c:if></div>
            			</c:forEach>
            			<div class="d-flex flex-wrap gap-1 mt-2">
            				<input type="date" class="form-control w-auto" id="ttdate" aria-label="${t['일한 날짜']}" value="${today}" max="${today}">
            				<input type="number" class="form-control w-auto" id="tthour" min="0.25" max="24" step="0.25" placeholder="${t['단위|시간']}" aria-label="${t['투입 시간']}" data-onenter="fn_timeSave()">
            				<input type="text" class="form-control w-auto flex-grow-1" id="ttmemo" maxlength="200" placeholder="${t['메모']}" aria-label="${t['메모']}" data-onenter="fn_timeSave()">
            				<button type="button" class="btn btn-outline-primary text-nowrap" data-onclick="fn_timeSave()">${t['추가']}</button>
            			</div>
            		</div>
            	</div>
            	<div class="card mb-3">
            		<div class="card-header">${t['첨부파일']}</div>
            		<div class="card-body">
            			<c:forEach var="file" items="${fileList}">
            				<c:url var="fileUrl" value="fileDownload"><c:param name="filename" value="${file.filename}"/><c:param name="downname" value="${file.realname}"/></c:url>
            				<div><a href="<c:out value="${fileUrl}"/>"><c:out value="${file.filename}"/></a> <c:out value="${file.sizeToString()}"/> <a href="#" title="<s:message code="common.btnDelete"/>" data-onclick="fn_fileDelete('<c:out value="${file.fileno}"/>'); return false" class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></a></div>
            			</c:forEach>
            			<input type="file" class="form-control mt-2" multiple aria-label="${t['파일 첨부']}" data-onchange="fn_fileSave(this)">
            		</div>
            	</div>
            </div>
            </div>
            <div class="card mb-3">
            	<div class="card-header">${t['댓글과 변경 이력']}</div>
            	<div class="card-body">
            		<c:forEach var="reply" items="${replyList}">
            			<c:choose>
            				<c:when test="${reply.trtype=='L'}"><div class="small text-muted mb-2"><c:out value="${reply.insertdate}"/> <c:out value="${reply.usernm}"/> · <span style="white-space:pre-wrap"><c:out value="${t.tr(reply.trcontents)}"/></span></div></c:when>
            				<c:otherwise><div class="border rounded p-2 mb-2"><b><c:out value="${reply.usernm}"/></b> <span class="small text-muted"><c:out value="${reply.insertdate}"/></span>
            					<c:if test="${reply.userno==sessionScope.userno}"><a href="#" class="text-muted" title="<s:message code="common.btnDelete"/>" data-onclick="fn_replyDelete('<c:out value="${reply.trno}"/>'); return false"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></a></c:if>
            					<div style="white-space:pre-wrap"><c:out value="${reply.trcontents}"/></div></div></c:otherwise>
            			</c:choose>
            		</c:forEach>
            		<div class="d-flex gap-1"><textarea class="form-control" id="trcontents" rows="2" maxlength="1000" placeholder="${t['댓글을 입력하세요']}" aria-label="${t['댓글']}"></textarea>
            		<button type="button" class="btn btn-primary text-nowrap" data-onclick="fn_replySave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button></div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
