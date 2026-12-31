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
	fn_statChart("#countChart", data.labels, [{name: fn_t("완료"), data: data.done}, {name: fn_t("반려"), data: data.reject}, {name: fn_t("진행 중"), data: data.ing}], {stacked: true, unit: fn_t("단위|건")});
	fn_statChart("#amountChart", data.labels, [{name: fn_t("지출 금액"), data: data.amount}], {unit: fn_t("단위|원")});
	if (location.hash === "#delay") fn_el("#delay").scrollIntoView();
});
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-chart-column fa-fw"></i> ${t['전자결재 통계']}</h1>
            <script type="application/json" id="statData">${chartJson}</script>
            <c:set var="statPage" value="adminStatSign"/><c:set var="statDept" value="${true}"/>
            <%@ include file="/WEB-INF/jsp/admin/stat/filter.jspf"%>

            <div class="statCards">
            	<div class="card summaryCard">${t['기안']}<strong><fmt:formatNumber value="${stat.sum.cnt}"/></strong></div>
            	<div class="card summaryCard">${t['완료율']}<strong><c:out value="${stat.sum.donerate}" default="0"/>%</strong></div>
            	<div class="card summaryCard">${t['반려율']}<strong><c:out value="${stat.sum.rejectrate}" default="0"/>%</strong></div>
            	<div class="card summaryCard">${t['완료까지 평균']}<strong><c:out value="${stat.sum.hours}" default="-"/></strong><small>${t['단위|시간']}</small></div>
            	<a class="card summaryCard" href="#delay">${t['지연 문서']}<strong><c:out value="${fn:length(stat.delayList)}"/></strong><small>${t['현재 기준']}</small></a>
            	<div class="card summaryCard">${t['지출 금액']}<strong><fmt:formatNumber value="${stat.expenseSum}"/></strong><small>${t['원, 완료일 기준']}</small></div>
            </div>

            <div class="row">
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['월별 기안']}</div><div class="card-body"><div class="statChart"><canvas id="countChart" role="img" aria-label="${t['월별 기안 건수. 값은 아래 표에 있습니다']}"></canvas></div></div></div></div>
            	<div class="col-xl-6"><div class="card"><div class="card-header">${t['월별 지출 금액(원)']}</div><div class="card-body"><div class="statChart"><canvas id="amountChart" role="img" aria-label="${t['월별 지출 금액']}"></canvas></div></div></div></div>
            </div>

            <div class="card" id="delay">
            	<div class="card-header">${t['지연 문서']} <small class="text-muted">${t.f('결재자가 받은 지 %s일이 지난 문서. 조회 기간과 관계없이 지금 기다리는 문서입니다.', delayDays)}</small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['제목']}</th><th>${t['양식']}</th><th>${t['기안자']}</th><th>${t['기안 부서']}</th><th>${t['결재자']}</th><th>${t['받은 일시']}</th><th class="num">${t['지난 일수']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.delayList}">
            					<tr>
            						<td class="long"><a href="signDocRead?docno=<c:out value="${row.docno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${row.doctitle}"/></a></td>
            						<td><c:out value="${row.typenm}"/></td><td><c:out value="${row.draftnm}"/></td><td><c:out value="${row.deptnm}"/></td><td><c:out value="${row.signernm}"/></td>
            						<td><c:out value="${row.receivedate}"/></td><td class="num"><c:out value="${row.days}"/></td>
            					</tr>
            				</c:forEach>
            				<c:if test="${empty stat.delayList}"><tr><td colspan="7" class="text-center text-muted">${t['지연된 문서가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['결재자별']} <small class="text-muted">${t['처리 건수와 평균 시간은 조회 기간에 처리한 결재, 대기는 지금 기준입니다. 대결한 문서는 원래 결재자에 넣습니다.']}</small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['결재자']}</th><th>${t['부서']}</th><th class="num">${t['현재 대기']}</th><th class="num">${t['가장 오래 기다린 일수']}</th><th class="num">${t['처리']}</th><th class="num">${t['평균 처리(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.signerList}">
            					<tr><td><c:out value="${row.usernm}"/></td><td><c:out value="${row.deptnm}"/></td><td class="num"><c:out value="${row.waitcnt}"/></td><td class="num"><c:out value="${row.waitdays}" default="-"/></td><td class="num"><c:out value="${row.donecnt}"/></td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.signerList}"><tr><td colspan="6" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['월별']}</div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['월']}</th><th class="num">${t['기안']}</th><th class="num">${t['완료']}</th><th class="num">${t['반려']}</th><th class="num">${t['진행 중']}</th><th class="num">${t['완료율']}</th><th class="num">${t['반려율']}</th><th class="num">${t['평균 소요(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.monthList}">
            					<tr><td><c:out value="${row.ym}"/></td><td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.donecnt}"/></td><td class="num"><c:out value="${row.rejectcnt}"/></td><td class="num"><c:out value="${row.ingcnt}"/></td><td class="num"><c:out value="${row.donerate}" default="0"/>%</td><td class="num"><c:out value="${row.rejectrate}" default="0"/>%</td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.monthList}"><tr><td colspan="8" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['양식별']}</div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['양식']}</th><th class="num">${t['기안']}</th><th class="num">${t['완료']}</th><th class="num">${t['반려']}</th><th class="num">${t['진행 중']}</th><th class="num">${t['완료율']}</th><th class="num">${t['반려율']}</th><th class="num">${t['평균 소요(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.typeList}">
            					<tr><td><c:out value="${t[row.name]}"/></td><td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.donecnt}"/></td><td class="num"><c:out value="${row.rejectcnt}"/></td><td class="num"><c:out value="${row.ingcnt}"/></td><td class="num"><c:out value="${row.donerate}"/>%</td><td class="num"><c:out value="${row.rejectrate}"/>%</td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.typeList}"><tr><td colspan="8" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['부서별']}</div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['기안 부서']}</th><th class="num">${t['기안']}</th><th class="num">${t['완료']}</th><th class="num">${t['반려']}</th><th class="num">${t['진행 중']}</th><th class="num">${t['완료율']}</th><th class="num">${t['반려율']}</th><th class="num">${t['평균 소요(시간)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.deptList}">
            					<tr><td><c:out value="${t[row.name]}"/></td><td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.donecnt}"/></td><td class="num"><c:out value="${row.rejectcnt}"/></td><td class="num"><c:out value="${row.ingcnt}"/></td><td class="num"><c:out value="${row.donerate}"/>%</td><td class="num"><c:out value="${row.rejectrate}"/>%</td><td class="num"><c:out value="${row.hours}" default="-"/></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.deptList}"><tr><td colspan="8" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['부서별 지출']} <small class="text-muted">${t['조회 기간에 완료된 지출 문서']}</small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['기안 부서']}</th><th class="num">${t['금액(원)']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.expenseDeptList}"><tr><td><c:out value="${t[row.name]}"/></td><td class="num"><fmt:formatNumber value="${row.amount}"/></td></tr></c:forEach>
            				<c:if test="${empty stat.expenseDeptList}"><tr><td colspan="2" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>
        </div>
    </div>
</body>
</html>
