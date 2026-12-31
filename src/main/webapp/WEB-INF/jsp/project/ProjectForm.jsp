<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
function fn_formSubmit(){
	if ( ! checkInputValue("#prtitle", fn_t("프로젝트명"))) return false;
	const start = fn_el("#startdate").value, end = fn_el("#enddate").value;
	if (start && end && start > end) {
		fn_alert(fn_t("종료일이 시작일보다 빠릅니다."));
		return false;
	}
	fn_submit("#form1");
}
// 참여자 선택
function fn_users(){
    fn_get("userMultiSelect").then(function(result){
        fn_showPopup("#popupUsers", result);
        if (fn_el("#members").value) fn_setUsers(fn_el("#members").value, fn_el("#membernms").value);
    });
}
function deptTreeInUsersActivate(node) {
    if (node==null || node.key==0) return;
    fn_get("userMultiSelectList", { deptno : node.key }).then(function(result){
        fn_html("#userMultiSelectList", result);
    });
}
function fn_selectUsers(usernos, usernms) {
	if (usernos.split(",").length > 20) {
		fn_alert(fn_t("참여 인원은 20명까지 지정할 수 있습니다."));
		return;
	}
	fn_val("#members", usernos);
	fn_val("#membernms", usernms);
	fn_modal("#popupUsers", false);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-diagram-project fa-fw"></i> ${t['프로젝트']}</h1>
                </div>
            </div>

        	<form id="form1" name="form1" role="form" action="projectSave" method="post">
        		<input type="hidden" name="prno" value="<c:out value="${projectInfo.prno}"/>">
        		<input type="hidden" name="members" id="members" value="<c:out value="${projectInfo.members}"/>">
				<div class="card">
                    <div class="card-body">
                    	<c:if test="${not empty templateList}">
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label" for="plno">${t['템플릿']}</label>
                            <div class="col-xl-10">
                            	<select class="form-select" id="plno" name="plno">
                            		<option value="">${t['사용하지 않음']}</option>
                            		<c:forEach var="template" items="${templateList}"><option value="<c:out value="${template.plno}"/>" <c:if test="${template.plno==projectInfo.plno}">selected</c:if>><c:out value="${template.pltitle}"/> (${template.taskcnt})</option></c:forEach>
                            	</select>
                            	<div class="form-text">${t['템플릿의 업무와 마일스톤을 함께 만듭니다. 날짜는 시작일을 기준으로 계산하며, 시작일이 없으면 오늘을 기준으로 합니다.']}</div>
                            </div>
                        </div>
                    	</c:if>
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label">${t['프로젝트명']}</label>
                            <div class="col-xl-10"><input type="text" class="form-control" id="prtitle" name="prtitle" maxlength="100" value="<c:out value="${projectInfo.prtitle}"/>"></div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label">${t['상태']}</label>
                            <div class="col-xl-3">
                            	<select class="form-select" name="prstatus">
                            		<c:forTokens var="item" items="1:기획,2:진행 중,3:보류,4:완료" delims=",">
                            			<option value="${fn:substringBefore(item, ':')}" <c:if test="${fn:substringBefore(item, ':')==projectInfo.prstatus}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option>
                            		</c:forTokens>
                            	</select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label">${t['기간']}</label>
                            <div class="col-xl-10 fieldLine">
                            	<input type="date" class="form-control" style="width:auto" id="startdate" name="startdate" value="<c:out value="${projectInfo.startdate}"/>">
                            	<span>~</span>
                            	<input type="date" class="form-control" style="width:auto" id="enddate" name="enddate" value="<c:out value="${projectInfo.enddate}"/>">
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label">${t['참여자']}</label>
                            <div class="col-xl-10">
                            	<div class="input-group">
                            		<input type="text" class="form-control" id="membernms" readonly value="<c:out value="${projectInfo.membernms}"/>">
                            		<button type="button" class="btn btn-outline-primary" data-onclick="fn_users()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg> ${t['선택']}</button>
                            	</div>
                            	<div class="form-text">${t['등록자를 포함해 20명까지 지정할 수 있으며, 등록자는 자동으로 포함됩니다. 부서를 선택하고 [전체 추가]를 누르면 부서원을 한 번에 지정합니다.']}</div>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-xl-2 col-form-label">${t['설명']}</label>
                            <div class="col-xl-10"><textarea class="form-control" name="prcontents" rows="5" maxlength="5000"><c:out value="${projectInfo.prcontents}"/></textarea></div>
                        </div>
                    </div>
                </div>
			</form>
	        <div class="btnBar">
    	        <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    	        <button class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
	        </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
  <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
