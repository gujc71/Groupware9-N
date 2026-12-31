<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%-- 인쇄용. 본문을 그대로 출력하므로 SignCtr.signDocPrint의 CSP(스크립트, style 태그 금지)가 반드시 있어야 한다. --%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <title><c:out value="${signDocInfo.doctitle}"/></title>
    <link href="${asset['css/sign.css']}" rel="stylesheet">
    <link href="${asset['css/signPrint.css']}" rel="stylesheet">
</head>
<body>
	<h1><c:out value="${signDocInfo.dttitle}"/></h1>
	<%@ include file="signBoxes.jspf"%>
	<table class="docInfo">
		<tr><th>${t['문서번호']}</th><td><c:out value="${empty signDocInfo.docnum ? t['미부여'] : signDocInfo.docnum}"/></td><th>${t['기안자']}</th><td><c:out value="${signDocInfo.usernm}"/> (<c:out value="${signDocInfo.deptnm}"/>)</td></tr>
		<tr><th>${t['상신일시']}</th><td><c:out value="${signDocInfo.draftdate}"/></td><th>${t['완료일시']}</th><td><c:out value="${signDocInfo.finishdate}"/></td></tr>
		<c:if test="${not empty receiveList}"><tr><th>${t['수신']}</th><td colspan="3"><c:forEach var="receive" items="${receiveList}" varStatus="status"><c:if test="${not status.first}">, </c:if><c:out value="${receive.deptnm}"/></c:forEach></td></tr></c:if>
		<c:if test="${not empty refList}"><tr><th>${t['참조/공람']}</th><td colspan="3"><c:forEach var="ref" items="${refList}" varStatus="status"><c:if test="${not status.first}">, </c:if><c:out value="${ref.usernm}"/> <c:out value="${ref.userpos}"/></c:forEach></td></tr></c:if>
		<tr><th>${t['제목']}</th><td colspan="3"><c:out value="${signDocInfo.doctitle}"/></td></tr>
		<c:if test="${not empty fileList}"><tr><th>${t['첨부파일']}</th><td colspan="3"><c:forEach var="file" items="${fileList}"><div><c:out value="${file.filename}"/></div></c:forEach></td></tr></c:if>
	</table>
	<%@ include file="signFields.jspf"%>
	<div class="docBody"><c:out value="${signDocInfo.doccontents}" escapeXml="false"/></div>
</body>
</html>
