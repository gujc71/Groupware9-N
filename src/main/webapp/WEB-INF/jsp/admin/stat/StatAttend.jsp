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
	const data = fn_statData();
	fn_statChart("#lateChart", data.labels, [{name: fn_t("지각"), data: data.late}, {name: fn_t("퇴근 누락"), data: data.noend}], {unit: fn_t("단위|건")});
	fn_statChart("#hourChart", data.labels, [{name: fn_t("하루 평균 근무"), data: data.hours}], {type: "line", unit: fn_t("단위|시간"), decimal: true});
});
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-chart-column fa-fw"></i> ${t['근태·연차 통계']}</h1>
            <script type="application/json" id="statData">${chartJson}</script>
            <c:set var="statPage" value="adminStatAttend"/><c:set var="statDept" value="${true}"/>
            <%@ include file="/WEB-INF/jsp/admin/stat/filter.jspf"%>
            <p class="text-muted">${t.f('지금 재직 중인 직원을 현재 부서로 나누어 오늘까지 계산합니다. 연차는 %s년 기준입니다.', stat.year)}</p>

            <div class="statCards">
            	<div class="card summaryCard">${t['지각']}<strong><fmt:formatNumber value="${stat.sum.late}"/></strong></div>
            	<div class="card summaryCard">${t['퇴근 누락']}<strong><fmt:formatNumber value="${stat.sum.noend}"/></strong></div>
            	<div class="card summaryCard">${t['하루 평균 근무']}<strong><c:out value="${stat.sum.hours}" default="-"/></strong><small>${t['단위|시간']}</small></div>
            	<a class="card summaryCard" href="#week">${t['주 52시간 초과']}<strong class="<c:if test="${stat.overcnt>0}">text-danger</c:if>"><c:out value="${stat.overcnt}"/></strong><small>${t.f('48시간 이상 %s', stat.warncnt)}</small></a>
            	<div class="card summaryCard">${t['연차 사용률']}<strong><c:out value="${stat.leaveSum.rate}" default="0"/>%</strong></div>
            </div>

            <div class="row">
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['월별 지각과 퇴근 누락']}</div><div class="card-body"><div class="statChart"><canvas id="lateChart" role="img" aria-label="${t['월별 지각과 퇴근 누락. 값은 아래 표에 있습니다']}"></canvas></div></div></div></div>
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['하루 평균 근무 시간']}</div><div class="card-body"><div class="statChart"><canvas id="hourChart" role="img" aria-label="${t['월별 하루 평균 근무 시간. 값은 아래 표에 있습니다']}"></canvas></div></div></div></div>
            </div>

            <div class="card" id="week">
            	<div class="card-header">${t['주 48시간 이상 근무']} <small class="text-muted">${t['조회 기간에 걸친 주를 월요일부터 일요일까지 온전히 계산합니다.']}</small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['이름']}</th><th>${t['부서']}</th><th>${t['주']}</th><th class="num">${t['근무(시간)']}</th><th></th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.weekList}">
            					<tr>
            						<td><a href="attendList?userno=<c:out value="${row.userno}"/>&month=<c:out value="${fn:substring(row.from, 0, 7)}"/>"><c:out value="${row.usernm}"/></a></td><td><c:out value="${row.deptnm}"/></td>
            						<td><c:out value="${row.from}"/> ~ <c:out value="${row.to}"/></td><td class="num"><c:out value="${row.hours}"/></td>
            						<td><c:choose><c:when test="${row.over=='Y'}"><span class="badge text-bg-danger">${t['52시간 초과']}</span></c:when><c:otherwise><span class="badge text-bg-warning">${t['주의']}</span></c:otherwise></c:choose></td>
            					</tr>
            				</c:forEach>
            				<c:if test="${empty stat.weekList}"><tr><td colspan="5" class="text-center text-muted">${t['해당하는 직원이 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['월별 근태']}</div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['월']}</th><th class="num">${t['인원']}</th><th class="num">${t['지각']}</th><th class="num">${t['퇴근 누락']}</th><th class="num">${t['기록 없음']}</th><th class="num">${t['정정']}</th><th class="num">${t['하루 평균 근무(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.monthList}">
            					<tr><td><c:out value="${row.ym}"/></td><td class="num"><c:out value="${row.usercnt}"/></td><td class="num"><c:out value="${row.late}"/></td><td class="num"><c:out value="${row.noend}"/></td><td class="num"><c:out value="${row.absent}"/></td><td class="num"><c:out value="${row.edit}"/></td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.monthList}"><tr><td colspan="7" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['부서별 근태']}</div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['부서']}</th><th class="num">${t['인원']}</th><th class="num">${t['지각']}</th><th class="num">${t['퇴근 누락']}</th><th class="num">${t['기록 없음']}</th><th class="num">${t['정정']}</th><th class="num">${t['하루 평균 근무(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.deptList}">
            					<tr><td><c:out value="${t[row.name]}"/></td><td class="num"><c:out value="${row.usercnt}"/></td><td class="num"><c:out value="${row.late}"/></td><td class="num"><c:out value="${row.noend}"/></td><td class="num"><c:out value="${row.absent}"/></td><td class="num"><c:out value="${row.edit}"/></td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.deptList}"><tr><td colspan="7" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="row">
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['부서별 연차 사용률']}</div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>${t['부서']}</th><th class="num">${t['부여']}</th><th class="num">${t['사용']}</th><th class="num">${t['잔여']}</th><th>${t['사용률']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.leaveDeptList}">
            						<tr><td><c:out value="${t[row.name]}"/></td><td class="num"><c:out value="${row.given}"/></td><td class="num"><c:out value="${row.used}"/></td><td class="num"><c:out value="${row.remain}"/></td><td><div class="statRate"><div class="progress"><div class="progress-bar" style="width:<c:out value="${row.rate}" default="0"/>%"></div></div><span><c:out value="${row.rate}" default="0"/>%</span></div></td></tr>
            					</c:forEach>
            					<c:if test="${empty stat.leaveDeptList}"><tr><td colspan="5" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            	<div class="col-xl-6"><div class="card">
            		<div class="card-header">${t['남은 연차가 많은 직원']} <small class="text-muted">${t['상위 50명']}</small></div>
            		<div class="card-body statScroll">
            			<table class="table table-sm table-hover statTable">
            				<thead><tr><th>${t['이름']}</th><th>${t['부서']}</th><th class="num">${t['부여']}</th><th class="num">${t['사용']}</th><th class="num">${t['잔여']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${stat.leaveUserList}" end="49">
            						<tr><td><a href="leaveList?userno=<c:out value="${row.userno}"/>&year=<c:out value="${stat.year}"/>"><c:out value="${row.usernm}"/></a></td><td><c:out value="${row.deptnm}"/></td><td class="num"><c:out value="${row.given}"/></td><td class="num"><c:out value="${row.used}"/></td><td class="num"><c:out value="${row.remain}"/></td></tr>
            					</c:forEach>
            					<c:if test="${empty stat.leaveUserList}"><tr><td colspan="5" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            	</div></div>
            </div>
        </div>
    </div>
</body>
</html>
