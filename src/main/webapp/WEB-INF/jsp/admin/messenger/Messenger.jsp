<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
fn_ready(function(){
	fn_userComplete("#targetnm", function(user) { fn_val("#targetno", user.userno); });
	fn_el("#targetnm").addEventListener("input", function() { fn_val("#targetno", ""); });
});
function fn_send(url, data, msg) {
	fn_ajax(url, data).then(function() {
		fn_alert(msg);
		fn_refreshPage();
	}, function(error) {
		if (error.status!==400 && error.status!==401) fn_alert(fn_t("처리하지 못했습니다."));
	});
}
async function fn_configSave() {
	const days = Number(fn_el("#keepdays").value), old = Number(fn_el("#keepdays").defaultValue);
	if (days && (!old || days < old) && !await fn_confirm(fn_t("%s일이 지난 메시지와 파일을 매일 새벽에 삭제합니다. 삭제한 것은 되돌릴 수 없습니다. 저장하시겠습니까?", days))) return;
	fn_send("adminMessengerSave", new FormData(fn_el("#configForm")), fn_t("저장되었습니다."));
}
function fn_requestSave() {
	if (!fn_el("#targetno").value) {
		fn_alert(fn_t("대상 직원을 목록에서 선택해 주세요."));
		return;
	}
	fn_send("adminMessengerRequestSave", new FormData(fn_el("#requestForm")), fn_t("신청했습니다. 다른 관리자가 승인하면 볼 수 있습니다."));
}
async function fn_approve(rqno, approve) {
	if (await fn_confirm(approve==="Y" ? fn_t("승인하면 신청한 관리자가 7일 동안 메시지를 볼 수 있습니다. 승인하시겠습니까?") : fn_t("반려하시겠습니까?"))) fn_send("adminMessengerApprove", {rqno: rqno, approve: approve}, fn_t("처리했습니다."));
}
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="../../common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="far fa-comments fa-fw"></i> <s:message code="nav.adminMessenger"/></h1>
            <div class="card mb-3">
            	<div class="card-header">${t['운영 설정']}</div>
            	<form class="card-body" id="configForm" data-onsubmit="fn_configSave(); return false">
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="keepdays">${t['메시지 보관 기간(일)']}</label>
            			<div class="col-xl-9"><input type="number" class="form-control w-auto" id="keepdays" name="keepdays" min="0" max="3650" required value="<c:out value="${config.keepdays}"/>"><div class="form-text">${t['지나면 메시지와 파일을 자동으로 삭제합니다. 0이면 계속 보관합니다.']}</div></div></div>
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="recalldays">${t['회수한 메시지의 내용 보관(일)']}</label>
            			<div class="col-xl-9"><input type="number" class="form-control w-auto" id="recalldays" name="recalldays" min="0" max="3650" required value="<c:out value="${config.recalldays}"/>"><div class="form-text">${t['회수하면 화면에서 바로 사라지고, 이 기간이 지나면 내용과 파일도 삭제합니다. 그 전에는 승인된 열람 신청으로 볼 수 있습니다.']}</div></div></div>
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="keephours">${t['로그인 유지(시간)']}</label>
            			<div class="col-xl-9"><input type="number" class="form-control w-auto" id="keephours" name="keephours" min="0" max="12" required value="<c:out value="${config.keephours}"/>"><div class="form-text">${t['화면을 열어 두면 마지막으로 사용한 뒤 이 시간까지 로그인을 유지해서 알림이 끊기지 않습니다. 0이면 30분 동안 사용하지 않을 때 로그아웃합니다.']}</div></div></div>
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="maxmember">${t['그룹 대화방 인원']}</label>
            			<div class="col-xl-9"><input type="number" class="form-control w-auto" id="maxmember" name="maxmember" min="2" max="300" required value="<c:out value="${config.maxmember}"/>"><div class="form-text">${t['부서와 프로젝트의 대화방에는 적용하지 않습니다.']}</div></div></div>
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="blockext">${t['보낼 수 없는 확장자']}</label>
            			<div class="col-xl-9"><input class="form-control" id="blockext" name="blockext" maxlength="200" value="<c:out value="${config.blockext}"/>"></div></div>
            		<div class="btnBar"><button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button></div>
            	</form>
            </div>

            <div class="card mb-3">
            	<div class="card-header">${t['메시지 열람 신청']}</div>
            	<div class="card-body">
            		<p class="text-muted small">${t['감사나 분쟁 등 정당한 사유가 있을 때만 신청해 주세요. 대상 직원이 보낸 메시지만 볼 수 있고, 신청한 사람이 아닌 다른 관리자가 승인해야 합니다. 조회할 때마다 감사 기록에 남습니다.']}</p>
            		<form id="requestForm" class="mb-3" data-onsubmit="fn_requestSave(); return false">
            			<div class="d-flex flex-wrap gap-2 mb-2">
            				<div class="position-relative"><input class="form-control" id="targetnm" placeholder="${t['대상 직원']}" aria-label="${t['대상 직원']}" required></div><input type="hidden" id="targetno" name="targetno">
            				<input type="date" class="form-control w-auto" name="fromdate" aria-label="${t['시작일']}" required>
            				<input type="date" class="form-control w-auto" name="todate" aria-label="${t['종료일']}" required>
            				<input class="form-control w-auto" name="rqkeyword" maxlength="50" placeholder="${t['검색어(선택)']}" aria-label="${t['검색어']}">
            			</div>
            			<div class="d-flex gap-2"><input class="form-control" name="rqreason" minlength="5" maxlength="500" placeholder="${t['사유']}" aria-label="${t['사유']}" required><button class="btn btn-primary text-nowrap">${t['신청']}</button></div>
            		</form>
            		<div class="table-responsive">
            			<table class="table table-sm table-hover leftHead">
            				<thead><tr><th>${t['신청일시']}</th><th>${t['신청자']}</th><th>${t['대상']}</th><th>${t['기간']}</th><th>${t['검색어']}</th><th>${t['사유']}</th><th>${t['상태']}</th><th></th></tr></thead>
            				<tbody>
            					<c:forEach var="item" items="${listview}">
            						<tr>
            							<td class="text-nowrap"><c:out value="${item.insertdate}"/></td>
            							<td class="text-nowrap"><c:out value="${item.usernm}"/></td>
            							<td class="text-nowrap"><c:out value="${item.targetnm}"/></td>
            							<td class="text-nowrap"><c:out value="${item.fromdate}"/> ~ <c:out value="${item.todate}"/></td>
            							<td><c:out value="${item.rqkeyword}"/></td>
            							<td class="text-break"><c:out value="${item.rqreason}"/></td>
            							<td class="text-nowrap"><c:choose><c:when test="${item.rqstatus=='W'}">${t['승인 대기']}</c:when><c:when test="${item.rqstatus=='A'}">${t['승인']}</c:when><c:when test="${item.rqstatus=='E'}">${t['기간 만료']}</c:when><c:otherwise>${t['반려']}</c:otherwise></c:choose>
            								<c:if test="${not empty item.approvernm}"><div class="small text-muted"><c:out value="${item.approvernm}"/> <c:out value="${item.approvedate}"/></div></c:if></td>
            							<td class="text-nowrap">
            								<c:if test="${item.rqstatus=='W' and item.userno!=sessionScope.userno and item.targetno!=sessionScope.userno}">
            									<button type="button" class="btn btn-sm btn-primary" data-onclick="fn_approve('<c:out value="${item.rqno}"/>', 'Y')">${t['처리|승인']}</button>
            									<button type="button" class="btn btn-sm btn-outline-danger" data-onclick="fn_approve('<c:out value="${item.rqno}"/>', 'N')">${t['처리|반려']}</button>
            								</c:if>
            								<c:if test="${item.rqstatus=='A' and item.userno==sessionScope.userno}"><a class="btn btn-sm btn-outline-primary" href="adminMessengerAuditList?rqno=<c:out value="${item.rqno}"/>">${t['보기']}</a></c:if>
            							</td>
            						</tr>
            					</c:forEach>
            					<c:if test="${empty listview}"><tr><td colspan="8" class="text-center text-muted">${t['신청이 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div>
            </div>
        </div>
    </div>
</body>
</html>
