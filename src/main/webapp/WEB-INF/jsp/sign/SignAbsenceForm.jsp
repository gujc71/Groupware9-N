<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
function fn_formSubmit(){
	if (!fn_el("#startdate").value || !fn_el("#enddate").value || fn_el("#startdate").value > fn_el("#enddate").value) {
		fn_alert(fn_t("부재 기간을 확인해 주세요."));
		return;
	}
	if (fn_el("#deputyno").value==="") {
		fn_alert(fn_t("대결자를 지정해 주세요."));
		return;
	}
	fn_submit("#form1");
}
// 대결자 선택
function fn_deputy(){
	fn_get("userSelect").then(function(result){ fn_showPopup("#popupUser", result); });
}
function deptTreeInUserActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userSelectList", { deptno : node.key }).then(function(result){ fn_html("#userlist", result); });
}
function fn_selectUser(userno, usernm) {
	fn_val("#deputyno", userno);
	fn_val("#deputynm", usernm);
	fn_modal("#popupUser", false);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['부재 등록']}</h1>
                </div>
            </div>
            <form id="form1" name="form1" role="form" action="signAbsenceSave" method="post">
            	<input type="hidden" name="deputyno" id="deputyno">
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label">${t['부재 기간']}</label>
            		<div class="col-xl-10 fieldLine">
            			<input type="date" class="form-control" style="width:auto" id="startdate" name="startdate">
            			<span>~</span>
            			<input type="date" class="form-control" style="width:auto" id="enddate" name="enddate">
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label">${t['대결자']}</label>
            		<div class="col-xl-10 fieldLine">
            			<input type="text" class="form-control" style="width:200px" id="deputynm" readonly="readonly">
            			<button type="button" class="btn btn-light" data-onclick="fn_deputy()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#user"/></svg> ${t['선택']}</button>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label">${t['사유']}</label>
            		<div class="col-xl-10"><input type="text" class="form-control" name="reason" maxlength="100"></div>
            	</div>
            </form>
            <div class="btnBar">
            	<button type="button" class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            	<button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
            </div>
        </div>
    </div>

    <div id="popupUser" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
