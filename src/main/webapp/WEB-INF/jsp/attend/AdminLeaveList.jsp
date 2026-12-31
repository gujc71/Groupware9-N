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
fn_ready(function() { fn_userComplete("#leaveKeyword", function() { fn_submit("#searchForm"); }); });
function fn_adjust() {
	if (!fn_els("input[name=checkRow]").some(function(el) { return el.checked; })) {
		fn_alert(fn_t("사용자를 선택해 주세요."));
		return;
	}
	fn_ajax("adminLeaveSave", new FormData(fn_el("#form2"))).then(fn_refreshPage);
}
function fn_config() {
	fn_ajax("adminAttendConfigSave", new FormData(fn_el("#configForm"))).then(function() { fn_alert(fn_t("저장했습니다.")); });
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-user-clock fa-fw"></i> ${t['근태/휴가 관리']}</h1>
                </div>
            </div>

            <form id="configForm" class="card" data-onsubmit="return false">
            	<div class="card-header">${t['근무 시간']}</div>
            	<div class="card-body d-flex flex-wrap align-items-center gap-2">
            		<input type="time" class="form-control w-auto" name="start" value="<c:out value="${config['work.start']}"/>" aria-label="${t['출근 시각']}"> ~
            		<input type="time" class="form-control w-auto" name="end" value="<c:out value="${config['work.end']}"/>" aria-label="${t['퇴근 시각']}">
            		<label class="ms-md-3" for="rest">${t['휴게시간(분)']}</label><input type="number" class="form-control field100" id="rest" name="rest" min="0" max="240" value="<c:out value="${config['work.break']}"/>">
            		<button type="button" class="btn btn-primary" data-onclick="fn_config()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            		<a class="btn btn-light ms-md-auto" href="attendTeamList">${t['전체 근무현황']}</a>
            	</div>
            </form>
            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 해']}" href="adminLeaveList?year=<c:out value="${year-1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a><h2>${t.f('%s년 연차', year)}</h2><a class="btn btn-light" title="${t['다음 해']}" href="adminLeaveList?year=<c:out value="${year+1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            		</div>
            		<form method="get" action="adminLeaveList" id="searchForm" class="searchBar"><input type="hidden" name="year" value="<c:out value="${year}"/>">
            			<div class="searchBox"><input type="text" id="leaveKeyword" name="keyword" placeholder="${t['이름, 부서']}" aria-label="${t['검색어']}" value="<c:out value="${keyword}"/>"><button type="submit" title="${t['검색']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button></div></form>
            	</div>
            	<form id="form2" class="card-body" data-onsubmit="return false">
            		<input type="hidden" name="year" value="<c:out value="${year}"/>">
            		<div class="d-flex flex-wrap align-items-center gap-2 mb-3">
            			${t['선택한 사용자의 연차를']} <input type="number" step="0.5" class="form-control field100" name="aldays" placeholder="+1" aria-label="${t['조정 일수']}"> ${t['단위|일']}
            			<input type="text" class="form-control w-auto" name="alreason" maxlength="200" placeholder="${t['사유(이월, 포상 등)']}" aria-label="${t['사유']}">
            			<button type="button" class="btn btn-primary" data-onclick="fn_adjust()">${t['조정']}</button>
            		</div>
            		<div class="table-responsive">
            			<table class="table table-sm table-hover leftHead">
            				<thead><tr><th><input type="checkbox" title="${t['모두 선택']}" data-onclick="fn_checkRows(this, 'checkRow')"></th><th>${t['이름']}</th><th>${t['부서']}</th><th>${t['입사일']}</th><th class="text-end">${t['기본']}</th><th class="text-end">${t['조정']}</th><th class="text-end">${t['사용']}</th><th class="text-end">${t['잔여']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${listview}">
            						<tr>
            							<td><input type="checkbox" name="checkRow" value="<c:out value="${row.userno}"/>" aria-label="${t['선택']}"></td>
            							<td class="text-nowrap"><a href="leaveList?userno=<c:out value="${row.userno}"/>&year=<c:out value="${year}"/>"><c:out value="${row.usernm}"/></a></td>
            							<td><c:out value="${row.deptnm}"/></td>
            							<td class="text-nowrap"><c:choose><c:when test="${empty row.hiredate}"><span class="text-danger">${t['없음']}</span></c:when><c:otherwise><c:out value="${row.hiredate}"/></c:otherwise></c:choose></td>
            							<td class="text-end"><c:out value="${row.basic}"/></td><td class="text-end"><c:out value="${row.adjust}"/></td><td class="text-end"><c:out value="${row.used}"/></td>
            							<td class="text-end fw-bold <c:if test="${row.remain<0}">text-danger</c:if>"><c:out value="${row.remain}"/></td>
            						</tr>
            					</c:forEach>
            				</tbody>
            			</table>
            		</div>
            		<div class="form-text">${t['입사일은 사용자 관리에서 등록합니다.']}</div>
            	</form>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
