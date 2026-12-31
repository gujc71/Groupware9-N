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
	if ( ! checkInputValue("#rsno", fn_t("자원"))) return false;
	if ( ! checkInputValue("#rvpurpose", fn_t("용도"))) return false;
	if ( ! checkInputValue("#rvstart", fn_t("시작 시간"))) return false;
	if ( ! checkInputValue("#rvend", fn_t("종료 시간"))) return false;
	if (fn_el("#rvstart").value >= fn_el("#rvend").value) {
		fn_alert(fn_t("종료 시간이 시작 시간보다 늦어야 합니다."));
		return false;
	}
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
                    <h1 class="page-header"><i class="fa fa-door-open fa-fw"></i> ${t['자원 예약']}</h1>
                </div>
            </div>

            <form id="form1" name="form1" role="form" action="reserveSave" method="post" data-onsubmit="return ${canChange ? 'true' : 'false'}">
            	<input type="hidden" name="rvno" value="<c:out value="${reserve.rvno}"/>">
				<fieldset class="card" <c:if test="${!canChange}">disabled</c:if>>
	                <div class="card-body">
	                	<c:if test="${not empty reserve.usernm}"><div class="row mb-3"><label class="col-xl-2 col-form-label">${t['예약자']}</label><div class="col-xl-10 col-form-label"><c:out value="${reserve.usernm}"/> <c:out value="${reserve.deptnm}"/></div></div></c:if>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label" for="rsno">${t['자원']}</label>
	                		<div class="col-xl-10"><select class="form-select" id="rsno" name="rsno"><option value="">${t['선택']}</option>
	                			<c:forEach var="row" items="${resourceList}"><option value="<c:out value="${row.rsno}"/>" <c:if test="${row.rsno==reserve.rsno}">selected</c:if>><c:out value="${row.rsname}"/> <c:out value="${row.rsplace}"/><c:if test="${not empty row.rscapacity}"> (${t.f('%s명', row.rscapacity)})</c:if></option></c:forEach></select></div>
	                	</div>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label" for="rvstart">${t['시간']}</label>
	                		<div class="col-xl-10 fieldLine">
	                			<input type="datetime-local" step="600" class="form-control w-auto" id="rvstart" name="rvstart" value="<c:out value="${reserve.rvstart}"/>"> ~
	                			<input type="datetime-local" step="600" class="form-control w-auto" id="rvend" name="rvend" value="<c:out value="${reserve.rvend}"/>" aria-label="${t['종료 시간']}">
	                		</div>
	                	</div>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label" for="rvpurpose">${t['용도']}</label>
	                		<div class="col-xl-10"><input type="text" class="form-control" id="rvpurpose" name="rvpurpose" maxlength="100" value="<c:out value="${reserve.rvpurpose}"/>"></div>
	                	</div>
	                </div>
	            </fieldset>
			</form>
			<c:if test="${canEdit and not empty reserve.ssno}"><div class="alert alert-info">${t['일정과 함께 등록한 예약입니다. 시간은 일정에서 바꿀 수 있습니다.']} <a href="scheduleRead?ssno=<c:out value="${reserve.ssno}"/>" data-onclick="return fn_openLayer(this.href)">${t['일정 보기']}</a></div></c:if>
		    <div class="btnBar">
		    	<c:if test="${canEdit and not empty reserve.rvno}"><button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('reserveDelete?rvno=<c:out value="${reserve.rvno}"/>', '${t['예약을 취소']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> ${t['예약 취소']}</button></c:if>
    		    <c:if test="${canChange}"><button type="button" class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button></c:if>
    		    <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
		    </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
