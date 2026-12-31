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
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-user-clock fa-fw"></i> ${t['근태']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 달']}" href="attendList?userno=<c:out value="${user.userno}"/>&month=<c:out value="${prevMonth}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<h2>${t.f('%s년 %s월', ym.year, ym.monthValue)}</h2>
            			<a class="btn btn-light" title="${t['다음 달']}" href="attendList?userno=<c:out value="${user.userno}"/>&month=<c:out value="${nextMonth}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            			<a class="btn btn-light" href="attendList?userno=<c:out value="${user.userno}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['이번 달']}</a>
            		</div>
            		<div><c:if test="${not empty user}"><strong><c:out value="${user.usernm}"/></strong> <c:out value="${user.deptnm}"/> </c:if>
            			<span class="text-muted">${t['근무 시간']} <c:out value="${config['work.start']}"/> ~ <c:out value="${config['work.end']}"/></span></div>
            	</div>
            	<div class="card-body">
            		<div class="statCards">
            			<div class="card summaryCard">${t['출근']}<strong><c:out value="${workdays}"/></strong><small>${t['단위|일']}</small></div>
            			<div class="card summaryCard">${t['근무']}<strong><fmt:formatNumber value="${total / 60}" maxFractionDigits="1"/></strong><small>${t['단위|시간']}</small></div>
            			<div class="card summaryCard">${t['지각']}<strong><c:out value="${late}"/></strong><small>${t['단위|회']}</small></div>
            			<div class="card summaryCard">${t['조퇴']}<strong><c:out value="${early}"/></strong><small>${t['단위|회']}</small></div>
            			<div class="card summaryCard">${t['기록 없음']}<strong><c:out value="${absent}"/></strong><small>${t['단위|일']}</small></div>
            		</div>
            		<div class="table-responsive">
            			<table class="table table-hover attendTable">
            				<thead><tr><th class="day">${t['날짜']}</th><th class="time">${t['출근']}</th><th class="time">${t['퇴근']}</th><th class="time">${t['근무']}</th><th class="time">${t['주간 누계']}</th><th class="state">${t['상태']}</th><th class="memo">${t['비고']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="day" items="${listview}">
            						<c:set var="dayoff" value="${not empty day.holiday or day.dayofweek==1}"/>
            						<tr class="<c:choose><c:when test="${day.awdate==today}">today</c:when><c:when test="${dayoff or day.dayofweek==7}">dayoff</c:when></c:choose>">
            							<td class="<c:choose><c:when test="${dayoff}">schSun</c:when><c:when test="${day.dayofweek==7}">schSat</c:when></c:choose>"><span class="dayLabel"><c:out value="${fn:substring(day.awdate, 5, 10)}"/> (${t['요일|'.concat(fn:substring('일월화수목금토', day.dayofweek-1, day.dayofweek))]})</span></td>
            							<td title="<c:out value="${day.startip}"/>"><c:out value="${day.starttime}"/></td>
            							<td title="<c:out value="${day.endip}"/>"><c:out value="${day.endtime}"/></td>
            							<td><c:if test="${not empty day.minutes}"><fmt:formatNumber value="${day.minutes / 60}" minFractionDigits="1" maxFractionDigits="1"/>${t['단위|시간']}</c:if></td>
            							<td class="${day.weekminutes>weekLimit ? 'text-danger fw-bold' : 'text-muted'}"><c:if test="${not empty day.minutes}"><fmt:formatNumber value="${day.weekminutes / 60}" minFractionDigits="1" maxFractionDigits="1"/>${t['단위|시간']}</c:if></td>
            							<td><%@ include file="/WEB-INF/jsp/attend/status.jspf"%></td>
            							<td class="memo"><c:if test="${not empty day.holiday}"><span class="schSun"><span class="dayLabel"><c:out value="${day.holiday}"/></span></span> </c:if><c:if test="${not empty day.editnm}">${t['정정']}(<c:out value="${day.editnm}"/>): <c:out value="${day.awmemo}"/></c:if></td>
            						</tr>
            					</c:forEach>
            				</tbody>
            			</table>
            		</div>
            		<div class="form-text">${t.f('근무 시간은 4시간을 넘으면 휴게시간 %s분을 뺀 값입니다. 잘못된 기록은 부서장에게 정정을 요청해 주세요.', config['work.break'])}</div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
