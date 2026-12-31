<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
if (fn_isLayer()) fn_finishLayer("memberLogin", true);

function fn_formSubmit(){
	return checkInputValue("#code", fn_t("인증번호"));
}
</script>
</head>

<body>
    <div class="container">
        <div class="row">
            <div class="col-lg-4 offset-lg-4">
                <div class="login-panel card">
                    <div class="card-header">
                        <h3 class="card-title">${t['2단계 인증']}<c:if test="${not empty secret}"> ${t['등록']}</c:if></h3>
                    </div>
                    <div class="card-body">
                        <form action="loginOtpProcess" method="post" data-onsubmit="return fn_formSubmit()">
                            <c:choose>
                            	<c:when test="${not empty secret}">
                            		<p>${t['휴대폰의 인증 앱(Google Authenticator 등)으로 QR 코드를 찍고, 앱에 표시된 6자리 번호를 입력해 주세요. 다음부터는 번호만 입력합니다.']}</p>
                            		<%-- TotpUtil이 만든 그림. 입력한 값이 그대로 들어가지 않는다 --%>
                            		<div class="text-center mb-2"><c:out value="${svg}" escapeXml="false"/></div>
                            		<p class="small text-muted">${t['직접 입력할 키:']} <code class="text-break"><c:out value="${secret}"/></code></p>
                            	</c:when>
                            	<c:otherwise><p>${t['인증 앱에 표시된 6자리 번호를 입력해 주세요. 휴대폰을 바꿨으면 관리자에게 초기화를 요청해 주세요.']}</p></c:otherwise>
                            </c:choose>
                            <div class="mb-3">
                                <input class="form-control" name="code" id="code" maxlength="6" inputmode="numeric" pattern="[0-9]{6}" autocomplete="one-time-code" aria-label="${t['인증번호']}" autofocus>
                            </div>
                            <button class="btn btn-lg btn-success w-100">${t['확인']}</button>
                        </form>
                        <a href="memberLogin" class="btn btn-light w-100 mt-2"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#login"/></svg> ${t['로그인 화면으로']}</a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
