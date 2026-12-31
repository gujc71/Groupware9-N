<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script src="${asset['js/schedule.js']}"></script>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-calendar-days fa-fw"></i> ${t['월간 일정']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="card schCard">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 달']}" aria-label="${t['이전 달']}" href="scheduleList?year=<c:out value="${searchVO.year}"/>&month=<c:out value="${searchVO.month-1}"/>&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<h2>${t.f('%s년 %s월', searchVO.year, searchVO.month)}</h2>
            			<a class="btn btn-light" title="${t['다음 달']}" aria-label="${t['다음 달']}" href="scheduleList?year=<c:out value="${searchVO.year}"/>&month=<c:out value="${searchVO.month+1}"/>&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            			<a class="btn btn-light" href="scheduleList?view=month&scope=<c:out value="${searchVO.scope}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['오늘']}</a>
            		</div>
            		<c:set var="view" value="month"/>
            		<c:set var="viewDate" value="${fn:substring(today, 0, 7)==fn:substring(listview[0].cddate, 0, 7) ? today : listview[0].cddate}"/>
            		<%@ include file="/WEB-INF/jsp/schedule/toolbar.jspf"%>
            	</div>
            	<div class="schGrid">
            		<c:forTokens var="item" items="일,월,화,수,목,금,토" delims="," varStatus="status">
            			<div class="schWeek <c:if test="${status.first}">schSun</c:if> <c:if test="${status.last}">schSat</c:if>">${t['요일|'.concat(item)]}</div>
            		</c:forTokens>

            		<c:forEach begin="1" end="${dayofweek}">
            			<div class="schDay schBlank"></div>
            		</c:forEach>

            		<c:forEach var="day" items="${listview}">
            			<c:set var="cddayofweek" value="${day.cddayofweek}"/>
            			<c:set var="dayClass" value="${cddayofweek==1 ? 'schSun' : (cddayofweek==7 ? 'schSat' : '')}"/>
            			<c:forEach var="items" items="${day.list}">
            				<c:if test="${items.ssno==null and fn:toUpperCase(items.fontcolor)=='RED'}"><c:set var="dayClass" value="schSun"/></c:if>
            			</c:forEach>
            			<div class="schDay ${dayClass} <c:if test="${day.cddate==today}">schToday</c:if>">
            				<div class="schDayHead">
            					<a class="schDate" data-onclick="return fn_openLayer(this.href)" href="scheduleForm?cddate=<c:out value="${day.cddate}"/>" title="<c:out value="${day.cddate}"/> ${t['일정추가']}"><c:out value="${day.cddd}"/></a>
            					<span class="schDayName">${t['요일|'.concat(fn:substring('일월화수목금토', cddayofweek-1, cddayofweek))]}</span>
            					<c:forEach var="items" items="${day.list}">
            						<c:if test="${items.ssno==null}"><span class="schHoliday dayColor" style="--day-color:<c:out value="${items.fontcolor}"/>"><c:out value="${items.sstitle}"/></span></c:if>
            					</c:forEach>
            					<a class="schAdd" data-onclick="return fn_openLayer(this.href)" href="scheduleForm?cddate=<c:out value="${day.cddate}"/>" title="${t['일정추가']}" aria-label="<c:out value="${day.cddate}"/> ${t['일정추가']}"><i class="fa fa-plus"></i></a>
            				</div>
            				<c:forEach var="items" items="${day.list}">
            					<c:if test="${items.ssno!=null}">
            						<%@ include file="/WEB-INF/jsp/schedule/item.jspf"%>
            					</c:if>
            				</c:forEach>
            			</div>
            		</c:forEach>

            		<c:forEach begin="${cddayofweek}" end="6">
            			<div class="schDay schBlank"></div>
            		</c:forEach>
            	</div>
            	<div class="card-footer schLegend">
            		<c:forEach var="type" items="${sstypeList}">
            			<span class="schType<c:out value="${type.codecd}"/>"><i class="schDot"></i><c:out value="${t[type.codenm]}"/></span>
            		</c:forEach>
            	</div>
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div class="calendarTooltip"></div>
</body>

</html>
