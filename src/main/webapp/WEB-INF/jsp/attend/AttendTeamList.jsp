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
function fn_edit(el) {
	fn_val("#editUser", el.dataset.no);
	fn_el("#editName").textContent = el.dataset.nm + " " + "<c:out value="${date}"/>";
	fn_val("#editStart", el.dataset.start);
	fn_val("#editEnd", el.dataset.end.slice(-5));
	fn_val("#editMemo", "");
	fn_modal("#popupEdit", true);
}
function fn_save() {
	fn_ajax("attendEditSave", new FormData(fn_el("#editForm"))).then(fn_refreshPage);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-user-clock fa-fw"></i> ${t['부서 근무현황']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 날']}" href="attendTeamList?date=<c:out value="${prevDate}"/>&deptno=<c:out value="${deptno}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<input type="date" class="form-control w-auto" value="<c:out value="${date}"/>" aria-label="${t['날짜']}" data-url="attendTeamList?deptno=<c:out value="${deptno}"/>&date=" data-onchange="fn_goValue(this)">
            			<a class="btn btn-light" title="${t['다음 날']}" href="attendTeamList?date=<c:out value="${nextDate}"/>&deptno=<c:out value="${deptno}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            			<a class="btn btn-light" href="attendTeamList?deptno=<c:out value="${deptno}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['오늘']}</a>
            			<c:if test="${not empty holiday}"><span class="text-danger"><c:out value="${holiday}"/></span></c:if>
            		</div>
            		<c:if test="${isAdmin}">
            			<select class="form-select w-auto" aria-label="${t['부서']}" data-url="attendTeamList?date=<c:out value="${date}"/>&deptno=" data-onchange="fn_goValue(this)">
            				<option value="">${t['모든 부서']}</option>
            				<c:forEach var="dept" items="${deptList}"><option value="<c:out value="${dept.key}"/>" <c:if test="${dept.key==deptno}">selected</c:if>><c:out value="${dept.title}"/></option></c:forEach>
            			</select>
            		</c:if>
            	</div>
            	<div class="card-body">
            		<c:if test="${empty listview}"><div class="text-muted">${t['부서장으로 지정된 부서가 없습니다. 부서장은 관리자가 부서 관리에서 지정합니다.']}</div></c:if>
            		<c:if test="${not empty listview}">
            		<div class="d-flex flex-wrap gap-2 gap-md-4 mb-3">
            			<span>${t['전체']} <strong><c:out value="${fn:length(listview)}"/></strong></span><span>${t['근무 중']} <strong><c:out value="${working}"/></strong></span><span>${t['휴가']} <strong><c:out value="${leave}"/></strong></span>
            			<span>${t['지각']} <strong><c:out value="${late}"/></strong></span><span>${t['기록 없음']} <strong><c:out value="${absent}"/></strong></span>
            		</div>
            		<div class="table-responsive">
            			<table class="table table-sm table-hover align-middle leftHead">
            				<thead><tr><th>${t['이름']}</th><th class="d-none d-md-table-cell">${t['부서']}</th><th>${t['출근']}</th><th>${t['퇴근']}</th><th>${t['상태']}</th><th></th></tr></thead>
            				<tbody>
            					<c:forEach var="day" items="${listview}">
            						<tr>
            							<td class="text-nowrap"><a href="attendList?userno=<c:out value="${day.userno}"/>&month=<c:out value="${fn:substring(date, 0, 7)}"/>"><c:out value="${day.usernm}"/></a><div class="d-md-none text-muted small"><c:out value="${day.deptnm}"/></div></td>
            							<td class="d-none d-md-table-cell"><c:out value="${day.deptnm}"/></td>
            							<td title="<c:out value="${day.startip}"/>"><c:out value="${day.starttime}"/></td>
            							<td title="<c:out value="${day.endip}"/>" class="text-nowrap"><c:out value="${day.endtime}"/></td>
            							<td class="text-nowrap"><%@ include file="/WEB-INF/jsp/attend/status.jspf"%></td>
            							<td class="text-nowrap text-end">
            								<a class="btn btn-sm btn-light" href="leaveList?userno=<c:out value="${day.userno}"/>">${t['연차']}</a>
            								<c:if test="${isAdmin or day.userno!=sessionScope.userno}"><button type="button" class="btn btn-sm btn-light" title="${t['출퇴근 정정']}" aria-label="${t['출퇴근 정정']}" data-no="<c:out value="${day.userno}"/>" data-nm="<c:out value="${day.usernm}"/>" data-start="<c:out value="${day.starttime}"/>" data-end="<c:out value="${day.endtime}"/>" data-onclick="fn_edit(this)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg><span class="d-none d-md-inline"> ${t['정정']}</span></button></c:if>
            							</td>
            						</tr>
            					</c:forEach>
            				</tbody>
            			</table>
            		</div>
            		</c:if>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupEdit" class="modal fade" tabindex="-1">
    	<div class="modal-dialog"><div class="modal-content">
    		<div class="modal-header"><h4 class="modal-title">${t['출퇴근 정정:']} <span id="editName"></span></h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="${t['닫기']}"></button></div>
    		<div class="modal-body">
    			<form id="editForm" data-onsubmit="return false">
    				<input type="hidden" name="userno" id="editUser"><input type="hidden" name="awdate" value="<c:out value="${date}"/>">
    				<div class="d-flex align-items-center gap-2 mb-2">
    					<input type="time" class="form-control" name="starttime" id="editStart" aria-label="${t['출근']}"> ~ <input type="time" class="form-control" name="endtime" id="editEnd" aria-label="${t['퇴근']}">
    				</div>
    				<input type="text" class="form-control" name="awmemo" id="editMemo" maxlength="200" placeholder="${t['정정 사유']}">
    				<div class="form-text">${t['퇴근 시각이 출근 시각보다 빠르면 다음 날 퇴근한 것으로 저장합니다.']}</div>
    			</form>
    		</div>
    		<div class="modal-footer"><button type="button" class="btn btn-primary" data-onclick="fn_save()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button></div>
    	</div></div>
    </div>
</body>

</html>
