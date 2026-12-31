<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
// 등록/수정 별창에서 세션이 끊긴 경우 원래 화면에서 로그인
if (fn_isLayer()) fn_finishLayer("memberLogin", true);

function fn_formSubmit(){
	if ( ! checkInputValue("#userid", "<s:message code="common.id"/>")) return false;
	if ( ! checkInputValue("#userpw", "<s:message code="common.password"/>")) return false;
	
	fn_submit("#form1");
}
</script>

</head>

<body>

    <div class="container">
        <div class="row">
            <div class="col-lg-4 offset-lg-4">
                <div class="login-panel">
                <div class="loginBrand">
                    <img class="siteLogo" src="<c:choose><c:when test="${empty ui.logo}">images/logo.svg</c:when><c:otherwise>siteImage?type=logo&amp;v=<c:out value="${ui.logo}"/></c:otherwise></c:choose>" alt="">
                    <h1><c:out value="${ui.name}"><s:message code="common.projectTitle"/></c:out></h1>
                    <c:if test="${not empty ui.login}"><p class="text-muted"><c:out value="${ui.login}"/></p></c:if>
                </div>
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Please Sign In</h3>
                    </div>
                    <div class="card-body">
                        <form role="form" action="memberLoginProcess" method="post" id="form1" name="form1">
                            <fieldset>
                                <div class="mb-3">
                                    <input class="form-control" placeholder="ID" name="userid" id="userid" type="email" autofocus value="<c:out value="${userid}"/>">
                                </div>
                                <div class="mb-3">
                                    <input class="form-control" placeholder="Password" name="userpw" id="userpw" type="password" value="" data-onenter="fn_formSubmit()">
                                </div>
                                <div class="checkbox">
                                    <label>
                                        <input name="remember" type="checkbox" value="Y"  <c:if test='${userid != null && userid != ""}'>checked</c:if>>Remember Me
                                    </label>
                                </div>
                                <!-- Change this to a button or input when using this as a form -->
                                <a href="#" class="btn btn-lg btn-primary w-100" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#login"/></svg> Login</a>
                            </fieldset>
                        </form>
                    </div>
                </div>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
