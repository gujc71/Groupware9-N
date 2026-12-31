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
	fn_statChart("#loginChart", days, [{name: fn_t("로그인"), data: data.login}], {type: "line", unit: fn_t("단위|건")});
	fn_statChart("#failChart", days, [{name: fn_t("로그인 실패"), data: data.fail}], {unit: fn_t("단위|건"), color: 1});
});
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-chart-column fa-fw"></i> ${t['보안 통계']}</h1>
            <script type="application/json" id="statData">${chartJson}</script>
            <c:set var="statPage" value="adminStatSecurity"/>
            <%@ include file="/WEB-INF/jsp/admin/stat/filter.jspf"%>

            <div class="statCards">
            	<div class="card summaryCard">${t['로그인']}<strong><fmt:formatNumber value="${stat.logincnt}"/></strong></div>
            	<div class="card summaryCard">${t['로그인 실패']}<strong><fmt:formatNumber value="${stat.failcnt}"/></strong></div>
            	<div class="card summaryCard">${t['다운로드']}<strong><fmt:formatNumber value="${stat.downcnt}"/></strong></div>
            	<div class="card summaryCard">${t['2단계 인증 등록']}<strong><c:out value="${stat.otp.otpcnt}"/> / <c:out value="${stat.otp.cnt}"/></strong><small>${t['관리자']} <c:out value="${stat.otp.adminotpcnt}"/> / <c:out value="${stat.otp.admincnt}"/></small></div>
            	<a class="card summaryCard" href="#idle">${t.f('%s일 이상 미접속', idleDays)}<strong><c:out value="${fn:length(stat.idleList)}"/></strong><small>${t['현재 기준']}</small></a>
            </div>

            <div class="row">
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['일별 로그인']}</div><div class="card-body"><div class="statChart"><canvas id="loginChart" role="img" aria-label="${t['일별 로그인 수']}"></canvas></div></div></div></div>
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['일별 로그인 실패']}</div><div class="card-body"><div class="statChart"><canvas id="failChart" role="img" aria-label="${t['일별 로그인 실패 수']}"></canvas></div></div></div></div>
            </div>

            <p class="text-muted">${t['표에는 상위 50건을 표시합니다. IP나 이름을 누르면 감사 기록을 봅니다.']}</p>
            <div class="row">
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['IP별 로그인 실패']}</div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>IP</th><th class="num">${t['실패']}</th><th class="num">${t['시도한 계정']}</th><th>${t['마지막 실패']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.ipList}" end="49">
            						<c:url var="link" value="adminAuditList"><c:param name="fromdate" value="${searchVO.from}"/><c:param name="todate" value="${searchVO.to}"/><c:param name="searchExt1" value="로그인 실패"/><c:param name="searchKeyword" value="${row.ip}"/></c:url>
            						<tr><td><a href="<c:out value="${link}"/>"><c:out value="${row.ip}"/></a></td><td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.usercnt}"/></td><td><c:out value="${row.lastdate}"/></td></tr>
            					</c:forEach>
            					<c:if test="${empty stat.ipList}"><tr><td colspan="4" class="text-center text-muted">${t['로그인 실패가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['계정별 로그인 실패']}</div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>${t['입력한 아이디 또는 이름']}</th><th class="num">${t['실패']}</th><th class="num">${t['IP 수']}</th><th>${t['마지막 실패']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.userList}" end="49">
            						<c:url var="link" value="adminAuditList"><c:param name="fromdate" value="${searchVO.from}"/><c:param name="todate" value="${searchVO.to}"/><c:param name="searchExt1" value="로그인 실패"/><c:param name="searchKeyword" value="${row.name}"/></c:url>
            						<tr><td><a href="<c:out value="${link}"/>"><c:out value="${row.name}" default="${t['(없음)']}"/></a> <c:if test="${row.existyn=='N'}"><span class="badge text-bg-secondary">${t['없는 계정']}</span></c:if></td><td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.ipcnt}"/></td><td><c:out value="${row.lastdate}"/></td></tr>
            					</c:forEach>
            					<c:if test="${empty stat.userList}"><tr><td colspan="4" class="text-center text-muted">${t['로그인 실패가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['다운로드가 많은 사용자']}</div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>${t['이름']}</th><th>${t['부서']}</th><th class="num">${t['다운로드']}</th><th>${t['마지막 다운로드']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.downloadList}" end="49">
            						<c:url var="link" value="adminAuditList"><c:param name="fromdate" value="${searchVO.from}"/><c:param name="todate" value="${searchVO.to}"/><c:param name="searchExt1" value="다운로드"/><c:param name="searchKeyword" value="${row.name}"/></c:url>
            						<tr><td><a href="<c:out value="${link}"/>"><c:out value="${row.name}" default="${t['(없음)']}"/></a></td><td><c:out value="${row.deptnm}"/></td><td class="num"><c:out value="${row.cnt}"/></td><td><c:out value="${row.lastdate}"/></td></tr>
            					</c:forEach>
            					<c:if test="${empty stat.downloadList}"><tr><td colspan="4" class="text-center text-muted">${t['다운로드 기록이 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['2단계 인증을 등록하지 않은 관리자']}</div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>${t['아이디']}</th><th>${t['이름']}</th><th>${t['부서']}</th><th>${t['역할']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.noOtpList}"><tr><td><c:out value="${row.userid}"/></td><td><c:out value="${row.usernm}"/></td><td><c:out value="${row.deptnm}"/></td><td><c:out value="${t[row.role]}"/></td></tr></c:forEach>
            					<c:if test="${empty stat.noOtpList}"><tr><td colspan="4" class="text-center text-muted">${t['모두 등록했습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            </div>

            <div class="card" id="idle">
            	<div class="card-header">${t.f('%s일 이상 로그인하지 않은 계정', idleDays)} <small class="text-muted">${t['최근에 만들었거나 입사한 사람은 뺍니다.']}</small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['아이디']}</th><th>${t['이름']}</th><th>${t['부서']}</th><th>${t['마지막 로그인']}</th><th class="num">${t['지난 일수']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.idleList}" end="49"><tr><td><c:out value="${row.userid}"/></td><td><c:out value="${row.usernm}"/></td><td><c:out value="${row.deptnm}"/></td><td><c:out value="${row.lastdate}" default="${t['기록 없음']}"/></td><td class="num"><c:out value="${row.days}" default="-"/></td></tr></c:forEach>
            				<c:if test="${empty stat.idleList}"><tr><td colspan="5" class="text-center text-muted">${t['해당하는 계정이 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>
        </div>
    </div>
</body>
</html>
