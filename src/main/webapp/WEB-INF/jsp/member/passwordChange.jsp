<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
if (fn_isLayer()) fn_finishLayer("passwordChange", true);

function fn_formSubmit(){
	if ( ! checkInputValue("#oldpw", fn_t("현재 비밀번호"))) return false;
	if ( ! checkInputValue("#userpw", fn_t("새 비밀번호"))) return false;
	if ( fn_el("#userpw").value !== fn_el("#userpw2").value){
		fn_alert("<s:message code="msg.err.noMatchPW"/>");
		return false;
	}
	fn_ajax("myPasswordSave", {oldpw:fn_el("#oldpw").value, userpw:fn_el("#userpw").value}).then(function(result){
		if (result==="OK") location.href = "index";
		else fn_alert(result==="WrongPW" ? fn_t("현재 비밀번호가 맞지 않습니다.") : result);
	});
	return false;
}
</script>
</head>

<body>
    <div class="container">
        <div class="row">
            <div class="col-lg-4 offset-lg-4">
                <div class="login-panel card">
                    <div class="card-header">
                        <h3 class="card-title">${t['비밀번호 변경']}</h3>
                    </div>
                    <div class="card-body">
                        <form data-onsubmit="return fn_formSubmit()">
                            <p>${t['처음 로그인했거나 관리자가 비밀번호를 초기화했습니다. 사용할 비밀번호로 바꿔 주세요.']}</p>
                            <div class="mb-3">
                                <label for="oldpw">${t['현재 비밀번호']}</label>
                                <input type="password" class="form-control" id="oldpw" maxlength="72" autocomplete="current-password" autofocus>
                            </div>
                            <div class="mb-3">
                                <label for="userpw">${t['새 비밀번호']}</label>
                                <input type="password" class="form-control" id="userpw" maxlength="72" autocomplete="new-password">
                                <div class="form-text">${t['8자 이상, 영문자와 숫자를 모두 포함해 주세요.']}</div>
                            </div>
                            <div class="mb-3">
                                <label for="userpw2">${t['새 비밀번호 확인']}</label>
                                <input type="password" class="form-control" id="userpw2" maxlength="72" autocomplete="new-password">
                            </div>
                            <button class="btn btn-lg btn-success w-100">${t['변경']}</button>
                        </form>
                        <a href="memberLogout" class="btn btn-light w-100 mt-2"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#login"/></svg> ${t['로그아웃']}</a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
