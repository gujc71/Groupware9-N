<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
function fn_formSubmit(){
	if ( ! checkInputValue("#rsname", fn_t("이름"))) return false;
	fn_submit("#form1");
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-door-open fa-fw"></i> ${t['자원 관리']}</h1>
                </div>
            </div>

            <form id="form1" name="form1" role="form" action="adminResourceSave" method="post">
            	<input type="hidden" name="rsno" value="<c:out value="${resource.rsno}"/>">
				<div class="card"><div class="card-body">
	                <div class="row mb-3"><label class="col-xl-2 col-form-label" for="rsname">${t['이름']}</label><div class="col-xl-10"><input type="text" class="form-control" id="rsname" name="rsname" maxlength="50" value="<c:out value="${resource.rsname}"/>"></div></div>
	                <div class="row mb-3"><label class="col-xl-2 col-form-label" for="rstype">${t['종류']}</label><div class="col-xl-10"><select class="form-select" id="rstype" name="rstype">
	                	<c:forTokens var="item" items="1:회의실,2:차량,3:장비" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${resource.rstype==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens></select></div></div>
	                <div class="row mb-3"><label class="col-xl-2 col-form-label" for="rsplace">${t['위치']}</label><div class="col-xl-10"><input type="text" class="form-control" id="rsplace" name="rsplace" maxlength="100" value="<c:out value="${resource.rsplace}"/>"></div></div>
	                <div class="row mb-3"><label class="col-xl-2 col-form-label" for="rscapacity">${t['수용 인원']}</label><div class="col-xl-10"><input type="number" min="0" max="99999" class="form-control" id="rscapacity" name="rscapacity" value="<c:out value="${resource.rscapacity}"/>"></div></div>
	                <div class="row mb-3"><label class="col-xl-2 col-form-label" for="rsnote">${t['안내']}</label><div class="col-xl-10"><textarea class="form-control" id="rsnote" name="rsnote" rows="3" maxlength="500"><c:out value="${resource.rsnote}"/></textarea></div></div>
	                <label><input type="checkbox" name="useflag" value="Y" <c:if test="${resource.useflag=='Y'}">checked</c:if>> ${t['예약 가능']}</label>
	            </div></div>
			</form>
		    <div class="btnBar">
		    	<c:if test="${not empty resource.rsno}"><button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('adminResourceDelete?rsno=<c:out value="${resource.rsno}"/>', '${t['삭제']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button></c:if>
    		    <button type="button" class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    		    <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
		    </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
