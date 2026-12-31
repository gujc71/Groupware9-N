<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
async function fn_securitySave() {
	const otp = fn_el("#otp");
	if (otp.value === "Y" && !otp.querySelector("option[value=Y]").defaultSelected
			&& !await fn_confirm(fn_t("다음 로그인부터 모든 사용자가 휴대폰의 인증 앱을 등록하고 인증번호를 입력해야 합니다. 저장하시겠습니까?"))) return;
	fn_ajax("adminSecuritySave", new FormData(fn_el("#configForm"))).then(function() {
		fn_alert(fn_t("저장되었습니다."));
		fn_refreshPage();
	}, function(error) {
		if (error.status!==400 && error.status!==401) fn_alert(fn_t("저장하지 못했습니다."));
	});
}
</script>
</head>

<body>
    <div id="wrapper">
		<jsp:include page="../../common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-lock fa-fw"></i> <s:message code="nav.adminSecurity"/></h1>
            <div class="card mb-3">
            	<div class="card-header">${t['로그인']}</div>
            	<form class="card-body" id="configForm" data-onsubmit="fn_securitySave(); return false">
            		<div class="row mb-3"><label class="col-xl-3 col-form-label" for="otp">${t['2단계 인증(OTP)']}</label>
            			<div class="col-xl-9">
            				<select class="form-select w-auto" id="otp" name="otp">
            					<option value="N">${t['사용 안 함']}</option>
            					<option value="Y" <c:if test="${otpOn}">selected</c:if>>${t['모든 사용자']}</option>
            				</select>
            				<div class="form-text">${t['사용하면 비밀번호를 확인한 뒤 인증 앱(Google Authenticator 등)의 번호를 한 번 더 확인합니다. 인증 앱을 등록하지 않은 사용자는 다음에 로그인할 때 등록합니다. 사용자가 직접 끌 수 없습니다.']}</div>
            				<div class="form-text">${t['휴대폰을 바꾸거나 잃어버린 사용자는 사용자 관리의 "2단계 인증 초기화"로 다시 등록하게 할 수 있습니다. 이미 로그인한 사용자는 로그아웃할 때까지 그대로 쓸 수 있습니다.']}</div>
            			</div></div>
            		<div class="btnBar"><button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button></div>
            	</form>
            </div>
        </div>
    </div>
</body>
</html>
