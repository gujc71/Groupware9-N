<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<div class="modal-dialog modal-dialog-scrollable" role="document">
	<div class="modal-content">
		<div class="modal-header">
			<h4 class="modal-title">${t['필독 확인 현황']}</h4>
			<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
		</div>
		<div class="modal-body">
			<h5>${t.f('%s %s명', t['읽지 않음'], fn:length(unreadList))}
				<c:if test="${not empty unreadList}"><button type="button" class="btn btn-sm btn-outline-primary" data-onclick="fn_readerSend('<c:out value="${boardInfo.brdno}"/>')">${t['다시 알리기']}</button></c:if></h5>
			<p><c:forEach var="user" items="${unreadList}" varStatus="status"><c:if test="${!status.first}">, </c:if><c:out value="${user.field2}"/></c:forEach></p>
			<h5>${t.f('%s %s명', t['읽음'], fn:length(readList))}</h5>
			<c:forEach var="user" items="${readList}"><div><c:out value="${user.field2}"/> <span class="small text-muted"><c:out value="${user.field3}"/></span></div></c:forEach>
		</div>
	</div>
</div>
