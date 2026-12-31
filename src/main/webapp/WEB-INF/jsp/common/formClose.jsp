<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%-- 등록/수정/읽기 화면의 저장, 삭제, 결재 완료: 별창이면 원래 화면을 갱신하고 닫고, 아니면 url로 이동한다. --%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <c:if test="${t.lang=='en'}"><script src="${asset['js/lang_en.js']}"></script></c:if>
    <script nonce="${cspNonce}" src="${asset['js/groupware.js']}"></script>
</head>
<body data-url="<c:out value="${url}"/>" data-deleted="<c:out value="${deleted}"/>">
	<script nonce="${cspNonce}">
		fn_finishLayer(document.body.dataset.url, false, document.body.dataset.deleted === "true");
	</script>
</body>
</html>
