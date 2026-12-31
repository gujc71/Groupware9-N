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
		<jsp:include page="../../common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="far fa-comments fa-fw"></i> ${t['메시지 열람']}</h1>
            <form id="form1" name="form1" method="get" action="adminMessengerAuditList">
            <input type="hidden" name="rqno" value="<c:out value="${audit.rqno}"/>">
            <div class="card">
            	<div class="card-body">
            		<p><strong><c:out value="${audit.targetnm}"/></strong> · <c:out value="${audit.fromdate}"/> ~ <c:out value="${audit.todate}"/><c:if test="${not empty audit.rqkeyword}"> · ${t['검색어']}: <c:out value="${audit.rqkeyword}"/></c:if>
            			<br><span class="text-muted">${t['사유']}: <c:out value="${audit.rqreason}"/> (${t['승인']}: <c:out value="${audit.approvernm}"/> <c:out value="${audit.approvedate}"/>)</span></p>
            		<div class="table-responsive">
            			<table class="table table-sm table-hover leftHead">
            				<thead><tr><th>${t['일시']}</th><th>${t['대화방']}</th><th>${t['내용']}</th><th>${t['상태']}</th></tr></thead>
            				<tbody>
            					<c:forEach var="item" items="${listview}">
            						<tr>
            							<td class="text-nowrap"><c:out value="${item.insertdate}"/></td>
            							<td><c:out value="${item.mrtitle}"/></td>
            							<td class="text-break" style="white-space:pre-wrap"><c:choose><c:when test="${item.purgeyn=='Y'}"><span class="text-muted">${t['(보관 기간이 지나 삭제됨)']}</span></c:when><c:otherwise><c:out value="${item.mmcontents}"/></c:otherwise></c:choose><c:if test="${not empty item.oldcontents}"><div class="small text-muted">${t['수정 전']}: <c:out value="${item.oldcontents}"/></div></c:if></td>
            							<td class="text-nowrap"><c:choose><c:when test="${item.deleteflag=='Y'}">${t['회수']}</c:when><c:when test="${not empty item.oldcontents}">${t['수정']}</c:when></c:choose></td>
            						</tr>
            					</c:forEach>
            					<c:if test="${empty listview}"><tr><td colspan="4" class="text-center text-muted">${t['메시지가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            		<jsp:include page="/WEB-INF/jsp/common/paging.jsp"/>
            		<div class="btnBar">
            			<a class="btn btn-light" href="adminMessenger">${t['목록']}</a>
            		</div>
            	</div>
            </div>
            </form>
        </div>
    </div>
</body>
</html>
