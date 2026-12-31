<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['부재 설정']}</h1>
                </div>
            </div>

            <div class="row">
                <div class="col-xl-12 pageToolbar">
		            <button type="button" class="btn btn-light btnCreate" title="${t['부재 등록']}" data-onclick="fn_openLayer('signAbsenceForm')">
		            <svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['부재 등록']}</button>      
				</div>
            </div>
            <p class="text-muted">${t['부재 기간에는 대결자가 대신 결재할 수 있습니다. 본인도 계속 결재할 수 있고, 대결한 문서에는 대결자의 이름이 남습니다.']}</p>

            <div class="card"> 
            	<div class="card-header">${t['내 부재 기간']}</div>
            	<div class="card-body">
            		<c:if test="${empty listview}"><div class="listBody listEmpty">${t['등록된 부재 기간이 없습니다.']}</div></c:if>
            		<c:if test="${not empty listview}">
	            		<table class="table table-sm leftHead">
	            			<thead><tr><th>${t['기간']}</th><th>${t['대결자']}</th><th>${t['사유']}</th><th>${t['상태']}</th><th></th></tr></thead>
	            			<tbody>
	            				<c:forEach var="absence" items="${listview}">
	            					<tr>
	            						<td><c:out value="${absence.startdate}"/> ~ <c:out value="${absence.enddate}"/></td>
	            						<td><c:out value="${absence.deputynm}"/></td>
	            						<td><c:out value="${absence.reason}"/></td>
	            						<td><c:out value="${t[absence.sastatus]}"/></td>
	            						<td class="text-end"><button type="button" class="btn btn-sm btn-outline-secondary" data-onclick="fn_postToURL('signAbsenceDelete?sano=<c:out value="${absence.sano}"/>', '<s:message code="common.btnDelete"/>')"><s:message code="common.btnDelete"/></button></td>
	            					</tr>
	            				</c:forEach>
	            			</tbody>
	            		</table>
            		</c:if>
            	</div>
            </div>

            <c:if test="${not empty deputyList}">
	            <div class="card"> 
	            	<div class="card-header">${t['내가 대결하는 기간']}</div>
	            	<div class="card-body">
	            		<table class="table table-sm leftHead">
	            			<thead><tr><th>${t['기간']}</th><th>${t['부재자']}</th><th>${t['상태']}</th></tr></thead>
	            			<tbody>
	            				<c:forEach var="absence" items="${deputyList}">
	            					<tr>
	            						<td><c:out value="${absence.startdate}"/> ~ <c:out value="${absence.enddate}"/></td>
	            						<td><c:out value="${absence.usernm}"/></td>
	            						<td><c:out value="${t[absence.sastatus]}"/></td>
	            					</tr>
	            				</c:forEach>
	            			</tbody>
	            		</table>
	            	</div>
	            </div>
            </c:if>
        </div>
    </div>
</body>

</html>
