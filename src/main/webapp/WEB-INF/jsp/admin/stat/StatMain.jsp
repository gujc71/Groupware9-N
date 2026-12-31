<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/admin/stat/head.jspf"%>
<script nonce="${cspNonce}">
fn_ready(function() {
	const data = fn_statData(), days = fn_statDays(data.labels);
	fn_statChart("#loginChart", days, [{name: fn_t("로그인한 사용자"), data: data.login}], {type: "line", unit: fn_t("단위|명")});
	fn_statChart("#signChart", days, [{name: fn_t("상신한 결재"), data: data.sign}], {unit: fn_t("단위|건")});
	fn_statChart("#boardChart", days, [{name: fn_t("새 게시글"), data: data.board}], {unit: fn_t("단위|건")});
});
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-chart-column fa-fw"></i> ${t['종합 현황']}</h1>
            <script type="application/json" id="statData">${chartJson}</script>
            <c:if test="${hasDemo}"><form method="get" action="adminStatList" class="mb-3"><%@ include file="/WEB-INF/jsp/admin/stat/demo.jspf"%></form></c:if>

            <h4>${t['오늘']} <c:out value="${today}"/> <c:if test="${stat.holiday != null}"><small class="text-danger"><c:out value="${empty stat.holiday ? t['주말'] : stat.holiday}"/></small></c:if></h4>
            <div class="statCards">
            	<a class="card summaryCard" href="attendTeamList">${t['재직자']}<strong><c:out value="${stat.usercnt}"/></strong></a>
            	<a class="card summaryCard" href="attendTeamList">${t['출근']}<strong><c:out value="${stat.startcnt}"/></strong></a>
            	<a class="card summaryCard" href="attendTeamList">${t['지각']}<strong><c:out value="${stat.latecnt}"/></strong></a>
            	<a class="card summaryCard" href="attendTeamList">${t['휴가']}<strong><c:out value="${stat.leavecnt}"/></strong></a>
            	<a class="card summaryCard" href="attendTeamList">${t['미출근']}<strong><c:out value="${stat.nonecnt}"/></strong></a>
            </div>

            <h4>${t['처리할 일']}</h4>
            <div class="statCards">
            	<a class="card summaryCard" href="adminUser">${t['가입 승인 대기']}<strong><c:out value="${stat.todo.approvecnt}"/></strong></a>
            	<a class="card summaryCard" href="adminUser">${t['잠긴 계정']}<strong><c:out value="${stat.todo.lockcnt}"/></strong></a>
            	<a class="card summaryCard" href="adminStatSignList#delay">${t['지연 결재']}<strong><c:out value="${stat.todo.delaycnt}"/></strong></a>
            </div>

            <h4>${t['최근 30일']}</h4>
            <div class="row">
            	<div class="col-xl-4"><div class="card"><div class="card-header">${t['로그인한 사용자']}</div><div class="card-body"><div class="statChart"><canvas id="loginChart" role="img" aria-label="${t['일별 로그인한 사용자 수']}"></canvas></div></div></div></div>
            	<div class="col-xl-4"><div class="card"><div class="card-header">${t['상신한 결재']}</div><div class="card-body"><div class="statChart"><canvas id="signChart" role="img" aria-label="${t['일별 상신한 결재 수']}"></canvas></div></div></div></div>
            	<div class="col-xl-4"><div class="card"><div class="card-header">${t['새 게시글']}</div><div class="card-body"><div class="statChart"><canvas id="boardChart" role="img" aria-label="${t['일별 새 게시글 수']}"></canvas></div></div></div></div>
            </div>
        </div>
    </div>
</body>
</html>
