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
<script src="${asset['js/schedule.js']}"></script>
<script nonce="${cspNonce}">
fn_ready(function() {
	const body = fn_el(".timeBody");
	body.scrollTop = body.scrollHeight * 8 / 24;		// 오전 8시부터 보이게
});
// 빈 곳을 누르면 그 시간에 일정을 추가
function fn_addAt(event, el) {
	if (event.target.closest(".timeItem")) return;
	fn_openLayer("scheduleForm?cddate=" + el.dataset.date + "&hour=" + Math.floor((event.clientY - el.getBoundingClientRect().top) / el.offsetHeight * 24));
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-calendar-days fa-fw"></i> ${t['일정']}</h1>
                </div>
            </div>

            <c:set var="viewDate" value="${date}"/>
            <div class="card schCard">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전']}" href="scheduleList?view=${view}&date=<c:out value="${prevDate}"/>&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<h2><c:choose><c:when test="${view=='week'}"><c:out value="${from}"/> ~ <c:out value="${fn:substring(to, 5, 10)}"/></c:when><c:otherwise><c:out value="${date}"/></c:otherwise></c:choose></h2>
            			<a class="btn btn-light" title="${t['다음']}" href="scheduleList?view=${view}&date=<c:out value="${nextDate}"/>&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            			<a class="btn btn-light" href="scheduleList?view=${view}&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['오늘']}</a>
            		</div>
            		<%@ include file="/WEB-INF/jsp/schedule/toolbar.jspf"%>
            	</div>
            	<div class="timeWrap" style="--days:${fn:length(listview)}">
            		<div class="timeHead">
            			<div></div>
            			<c:forEach var="day" items="${listview}">
            				<c:set var="dayClass" value="${day.cddayofweek==1 ? 'schSun' : (day.cddayofweek==7 ? 'schSat' : '')}"/>
            				<c:forEach var="items" items="${day.list}"><c:if test="${items.ssno==null and fn:toUpperCase(items.fontcolor)=='RED'}"><c:set var="dayClass" value="schSun"/></c:if></c:forEach>
            				<div class="${dayClass} <c:if test="${day.cddate==today}">schToday</c:if>">
            					<a class="schDate" href="scheduleList?view=day&date=<c:out value="${day.cddate}"/>&scope=<c:out value="${searchVO.scope}"/>"><c:out value="${day.cddd}"/></a> ${t['요일|'.concat(fn:substring('일월화수목금토', day.cddayofweek-1, day.cddayofweek))]}
            					<c:forEach var="items" items="${day.list}">
            						<c:if test="${items.ssno==null}"><div class="schHoliday dayColor" style="--day-color:<c:out value="${items.fontcolor}"/>"><c:out value="${items.sstitle}"/></div></c:if>
            						<c:if test="${items.ssno!=null and items.startmin==0 and items.endmin==1440}"><%@ include file="/WEB-INF/jsp/schedule/item.jspf"%></c:if>
            					</c:forEach>
            				</div>
            			</c:forEach>
            		</div>
            		<div class="timeBody">
            			<div class="timeHours"><c:forEach var="hour" begin="0" end="23"><div>${hour}:00</div></c:forEach></div>
            			<c:forEach var="day" items="${listview}">
            				<div class="timeDay <c:if test="${day.cddate==today}">schToday</c:if>" data-date="<c:out value="${day.cddate}"/>" data-onclick="fn_addAt(event, this)">
            					<c:forEach var="items" items="${day.list}">
            						<c:if test="${items.ssno!=null and !(items.startmin==0 and items.endmin==1440)}">
            							<div class="timeItem" style="top:${items.startmin/14.4}%; height:${(items.endmin-items.startmin)/14.4}%; left:${items.lane*100/items.lanes}%; width:${100/items.lanes}%"><%@ include file="/WEB-INF/jsp/schedule/item.jspf"%></div>
            						</c:if>
            					</c:forEach>
            				</div>
            			</c:forEach>
            		</div>
            	</div>
            	<div class="card-footer schLegend">
            		<c:forEach var="type" items="${sstypeList}"><span class="schType<c:out value="${type.codecd}"/>"><i class="schDot"></i><c:out value="${t[type.codenm]}"/></span></c:forEach>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div class="calendarTooltip"></div>
</body>

</html>
