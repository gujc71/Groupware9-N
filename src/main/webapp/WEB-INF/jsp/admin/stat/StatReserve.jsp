<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/admin/stat/head.jspf"%>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-chart-column fa-fw"></i> ${t['자원 예약 통계']}</h1>
            <c:set var="statPage" value="adminStatReserve"/><c:set var="statType" value="${true}"/>
            <%@ include file="/WEB-INF/jsp/admin/stat/filter.jspf"%>

            <div class="statCards">
            	<div class="card summaryCard">${t['예약']}<strong><fmt:formatNumber value="${stat.cnt}"/></strong></div>
            	<div class="card summaryCard">${t['평균 가동률']}<strong><c:out value="${stat.rate}"/>%</strong></div>
            	<div class="card summaryCard">${t['예약할 수 있는 자원']}<strong><c:out value="${stat.usable}"/></strong></div>
            	<div class="card summaryCard">${t['예약이 없는 자원']}<strong><c:out value="${fn:length(stat.unused)}"/></strong></div>
            </div>
            <c:if test="${not empty stat.unused}"><p>${t['예약이 없는 자원:']} <c:forEach var="row" items="${stat.unused}"><span class="badge text-bg-secondary"><c:out value="${row.name}"/></span> </c:forEach></p></c:if>

            <div class="card">
            	<div class="card-header">${t['요일과 시간대']} <small class="text-muted">${t['그 시간에 걸친 예약 수. 많을수록 진합니다.']}</small></div>
            	<div class="card-body table-responsive">
            		<table class="statHeat">
            			<thead><tr><th></th><c:forEach var="hour" items="${stat.heatHours}"><th>${t.f('%s시', hour)}</th></c:forEach></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.heatList}">
            					<tr><th>${t['요일|'.concat(row.name)]}</th><c:forEach var="cell" items="${row.cells}"><td class="heat<c:out value="${cell.level}"/>" title="${t.f('%s요일 %s시: %s건', t['요일|'.concat(row.name)], cell.hour, cell.cnt)}"><c:if test="${cell.cnt>0}"><c:out value="${cell.cnt}"/></c:if></td></c:forEach></tr>
            				</c:forEach>
            			</tbody>
            		</table>
            	</div>
            </div>

            <div class="card">
            	<div class="card-header">${t['자원별']} <small class="text-muted"><c:out value="${t.f('가동률: 근무일 %s일의 근무 시간(%s) 중 예약된 시간', stat.workdays, stat.worktime)}"/></small></div>
            	<div class="card-body statScroll">
            		<table class="table table-sm table-hover statTable">
            			<thead><tr><th>${t['종류']}</th><th>${t['자원']}</th><th>${t['위치']}</th><th class="num">${t['예약']}</th><th class="num">${t['예약자 수']}</th><th class="num">${t['예약 시간']}</th><th>${t['가동률']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${stat.resourceList}">
            					<tr><td>${t[row.typenm]}</td><td><c:out value="${row.name}"/> <c:if test="${row.useflag!='Y'}"><span class="badge text-bg-secondary">${t['사용 안 함']}</span></c:if></td><td><c:out value="${row.place}"/></td>
            						<td class="num"><c:out value="${row.cnt}"/></td><td class="num"><c:out value="${row.usercnt}"/></td><td class="num"><c:out value="${row.hours}"/></td><td><div class="statRate"><div class="progress"><div class="progress-bar" style="width:<c:out value="${row.rate}" default="0"/>%"></div></div><span><c:out value="${row.rate}" default="0"/>%</span></div></td></tr>
            				</c:forEach>
            				<c:if test="${empty stat.resourceList}"><tr><td colspan="7" class="text-center text-muted">${t['자료가 없습니다.']}</td></tr></c:if>
            			</tbody>
            		</table>
            	</div>
            </div>
        </div>
    </div>
</body>
</html>
