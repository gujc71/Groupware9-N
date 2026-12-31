<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
// 시간표의 빈 곳을 누르면 그 시간부터 1시간을 예약
function fn_reserveAt(event, el) {
	if (event.target.closest(".rsvItem")) return;
	const rect = el.getBoundingClientRect();
	const minutes = ${startHour} * 60 + Math.floor((event.clientX - rect.left) / rect.width * ${(endHour - startHour) * 2}) * 30;
	const time = function(m) { return "<c:out value="${date}"/>T" + String(Math.floor(m / 60)).padStart(2, "0") + ":" + String(m % 60).padStart(2, "0"); };
	fn_openLayer("reserveForm?rsno=" + el.dataset.no + "&rvstart=" + time(minutes) + "&rvend=" + time(minutes + 60));
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-door-open fa-fw"></i> ${t['자원 예약']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 날']}" href="reserveList?date=<c:out value="${prevDate}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<input type="date" class="form-control w-auto" value="<c:out value="${date}"/>" aria-label="${t['날짜']}" data-url="reserveList?date=" data-onchange="fn_goValue(this)">
            			(${t['요일|'.concat(fn:substring('일월화수목금토', dayofweek, dayofweek+1))]})
            			<a class="btn btn-light" title="${t['다음 날']}" href="reserveList?date=<c:out value="${nextDate}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            			<a class="btn btn-light" href="reserveList"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['오늘']}</a>
            		</div>
            		<a class="btn btn-light btnCreate" title="${t['예약']}" href="reserveForm?rvstart=<c:out value="${date}"/>T09:00&rvend=<c:out value="${date}"/>T10:00" data-onclick="return fn_openLayer(this.href)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['예약']}</a>
            	</div>
            	<div class="card-body">
            		<c:if test="${empty listview}"><div class="text-muted">${t['예약할 수 있는 자원이 없습니다. 관리자가 자원 관리에서 회의실이나 장비를 등록해야 합니다.']}</div></c:if>
            		<c:if test="${not empty listview}">
            		<div class="rsvTable">
            			<div class="rsvRow rsvHead"><div class="rsvName"></div><div class="rsvLine"><c:forEach var="hour" begin="${startHour}" end="${endHour-1}"><span>${hour}</span></c:forEach></div></div>
            			<c:forEach var="resource" items="${listview}">
            				<div class="rsvRow">
            					<div class="rsvName" title="<c:out value="${resource.rsnote}"/>"><strong><c:out value="${resource.rsname}"/></strong><br><span class="text-muted small"><c:out value="${resource.rstype=='1' ? t['회의실'] : resource.rstype=='2' ? t['차량'] : t['장비']}"/> <c:out value="${resource.rsplace}"/> <c:if test="${not empty resource.rscapacity}">${t.f('%s명', resource.rscapacity)}</c:if></span></div>
            					<div class="rsvLine" style="--hours:${endHour-startHour}" data-no="<c:out value="${resource.rsno}"/>" data-onclick="fn_reserveAt(event, this)" title="${t['누르면 예약합니다']}">
            						<c:forEach var="row" items="${resource.list}">
            							<a class="rsvItem <c:if test="${row.userno==sessionScope.userno}">mine</c:if>" style="left:${row.left}%; width:${row.width}%" href="reserveForm?rvno=<c:out value="${row.rvno}"/>" data-onclick="return fn_openLayer(this.href)"
            							   title="<c:out value="${fn:replace(fn:substring(row.rvstart, 5, 16), 'T', ' ')}"/> ~ <c:out value="${fn:replace(fn:substring(row.rvend, 5, 16), 'T', ' ')}"/> <c:out value="${row.usernm}"/> <c:out value="${row.rvpurpose}"/>"><c:out value="${row.usernm}"/> <c:out value="${row.rvpurpose}"/></a>
            						</c:forEach>
            					</div>
            				</div>
            			</c:forEach>
            		</div>
            		</c:if>
            	</div>
            </div>
            <div class="card">
            	<div class="card-header">${t['내 예약']}</div>
            	<div class="card-body">
            		<c:if test="${empty myList}"><div class="text-muted">${t['예정된 예약이 없습니다.']}</div></c:if>
            		<c:forEach var="row" items="${myList}">
            			<div class="listBody">
            				<div class="listTitle"><a href="reserveForm?rvno=<c:out value="${row.rvno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${row.rsname}"/></a> <c:out value="${row.rvpurpose}"/></div>
            				<div class="text-nowrap"><c:out value="${fn:replace(row.rvstart, 'T', ' ')}"/> ~ <c:out value="${fn:replace(fn:substring(row.rvend, fn:substring(row.rvstart, 0, 10)==fn:substring(row.rvend, 0, 10) ? 11 : 5, 16), 'T', ' ')}"/></div>
            			</div>
            		</c:forEach>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
