<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
</head>

<body>

    <div class="container">
        <div class="row">
            <div class="col-lg-4 offset-lg-4">
                <div class="login-panel card">
                    <div class="card-header">
                        <h3 class="card-title"><c:out value="${userInfo.userstatus=='P' ? t['승인 대기 중인 계정입니다'] : t['사용이 중지된 계정입니다']}"/></h3>
                    </div>
                    <div class="card-body">
                        <p><c:out value="${t.f('%s(%s)님,', userInfo.usernm, userInfo.userid)}"/></p>
                        <c:choose>
                        	<c:when test="${userInfo.userstatus=='P'}">
                        		<p>${t['관리자가 계정을 승인하면 사용할 수 있습니다.']}</p>
                        		<a href="accountStatus" class="btn btn-success w-100"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#refresh"/></svg> ${t['승인 상태 다시 확인']}</a>
                        	</c:when>
                        	<c:otherwise><p>${t['계정을 다시 사용하려면 관리자에게 문의해 주세요.']}</p></c:otherwise>
                        </c:choose>
                        <a href="memberLogin" class="btn btn-light w-100 mt-2"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#login"/></svg> ${t['로그인 화면으로']}</a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
