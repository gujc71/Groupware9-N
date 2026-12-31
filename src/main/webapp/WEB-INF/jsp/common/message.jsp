<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%-- 안내(msg)를 남기고 이전 화면이나 url로 이동한다. 안내는 이동한 화면이 표시한다 (groupware.js의 fn_alert) --%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <c:if test="${t.lang=='en'}"><script src="${asset['js/lang_en.js']}"></script></c:if>
    <script nonce="${cspNonce}" src="${asset['js/groupware.js']}"></script>
</head>
<body data-msg="<c:out value="${t.tr(msg)}"/>" data-url="<c:out value="${url}"/>">
	<script nonce="${cspNonce}">
		fn_alert(document.body.dataset.msg);
		if (document.body.dataset.url) location.replace(document.body.dataset.url);
		// 별창의 첫 화면이면 돌아갈 화면이 없으므로 별창을 닫는다
		else if (window.frameElement && window.frameElement.loads === 0) parent.fn_hideLayer();
		else if (history.length > 1) history.back();
		else location.replace("index");		// 새 탭에서 바로 연 경우
	</script>
</body>
</html>
