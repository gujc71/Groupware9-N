<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>

<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
var selectedNode = null;

fn_ready(function(){
	fn_createTree("#tree", <c:out value="${treeStr}" escapeXml="false"/>, fn_treeNodeActivate);
    fn_el("#photofile").addEventListener("change", function(){
    	readImage(this);
    });
});

    function readImage(input) {
        if (input.files && input.files[0]) {
            const reader = new FileReader();
            reader.onload = function (e) {
                fn_el("#previewImg").src = e.target.result;
            }
            reader.readAsDataURL(input.files[0]);
        }
    }
function fn_treeNodeActivate(node) {
	selectedNode = node; 
	
    if (selectedNode==null || selectedNode.key==0) return;
    
    fn_get("adminUserList", { deptno : selectedNode.key }).then(function(result){
    			fn_html("#userlist", result);
		}    		
    );
}

function fn_addUser(){
    if (selectedNode==null || selectedNode.key==0) {
    	fn_alert("<s:message code="msg.err.selectDept"/>");
    	return;
    }
	fn_val("#deptno", selectedNode.key);	
	fn_val("#userno", "");	
	fn_html("#userHist", "");
	fn_val("#userid", "");
    fn_el("#userid").readOnly = false;
	fn_val("#usernm", "");
	fn_val("#userpw", "");
	fn_val("#userpw2", "");
	fn_val("#phone", "");
	fn_val("#userpos", "01");
	fn_val("#userstatus", "A");
	fn_val("#telno, #workemail, #hiredate", "");
	fn_setSubdepts("");
	fn_setPerm("");
	fn_show("#userTools", false);
	fn_radio("userrole", "U");
	fn_show("#pwDiv", true);
	fn_val("#photofile", "");
    fn_el("#previewImg").src = "images/noPhoto.svg";
	
	fn_modal("#myModal", true);	
}

function fn_addUserSave(){
	if ( ! checkInputValue("#userid", "<s:message code="common.id"/>")) return false;
	if ( ! checkInputValue("#usernm", "<s:message code="common.name"/>")) return false;
	if ( fn_el("#userno").value === ""){
		if ( ! checkInputValue("#userpw", "<s:message code="common.password"/>")) return false;
		if ( ! checkInputValue("#userpw2", "<s:message code="common.passwordRe"/>")) return false;
		if ( fn_el("#userpw").value !== fn_el("#userpw2").value){
			fn_alert("<s:message code="msg.err.noMatchPW"/>");
			return false;
		}
	}
	
	fn_readSubdepts();
	const formData = new FormData(document.getElementById("form1"));
	formData.append("listDeptno", selectedNode.key);
	fn_ajax("adminUserSave", formData).then(saveResult);
}

function saveResult(result){
	if (result==="") {
		fn_alert("<s:message code="msg.err.usedID"/>");
	} else{
		fn_modal("#myModal", false);	
		fn_html("#userlist", result);
		fn_alert("<s:message code="msg.boardSave"/>");
	}	
}

function fn_checkUserid(){
	if ( ! checkInputValue("#userid", "<s:message code="common.id"/>")) return false;
	fn_get("adminUserIdCheck", {userid: fn_el("#userid").value}).then(function(result){
		if (result) {
			fn_alert("<s:message code="msg.usedID"/>");
		} else{
			fn_alert("<s:message code="msg.NoUsedID"/>");
		}
	});
}

function fn_userRead(userno){
	fn_get("adminUserRead", {userno:userno}).then(function(result){
		fn_val("#deptno", result.deptno);	
		fn_val("#userno", result.userno);
		fn_html("#userHist", "");
		fn_val("#userid", result.userid);	
	    fn_el("#userid").readOnly = true;
		fn_val("#usernm", result.usernm);
		fn_val("#phone", result.phone);
		fn_val("#userpos", result.userpos || "01");
		fn_val("#userstatus", result.userstatus);
		fn_radio("userrole", result.userrole);
		fn_val("#telno", result.telno);
		fn_val("#workemail", result.workemail);
		fn_val("#hiredate", result.hiredate);
		fn_setSubdepts(result.subdepts);
		fn_setPerm(result.adminperm);
		fn_show("#userTools", true);
		fn_show("#btnOtpDelete", result.otpyn === "Y");
		fn_show("#pwDiv", false);
		fn_val("#photofile", "");
		if (result.photo){
	    	fn_el("#previewImg").src = "fileDownload?downname="+result.photo;
		} else {
	    	fn_el("#previewImg").src = "images/noPhoto.svg";
		}

		fn_modal("#myModal", true);	
	});
}

// 관리 권한
function fn_setPerm(value) {
	fn_els("[data-perm]").forEach(function(el) { el.checked = (value || "").indexOf(el.dataset.perm) >= 0; });
	fn_permChange();
}
function fn_permChange() {
	fn_val("#adminperm", fn_els("[data-perm]").filter(function(el) { return el.checked; }).map(function(el) { return el.dataset.perm; }).join(""));
}

// 겸직
function fn_setSubdepts(value) {
	fn_html("#subdeptList", "");
	(value || "").split(",").forEach(function(item) { if (item) fn_addSubdept(item.split(":")[0], item.split(":")[1]); });
	fn_val("#subdepts", value);
}
function fn_addSubdept(deptno, userpos) {
	const div = fn_new('<div class="input-group input-group-sm mb-1"></div>');
	const dept = fn_el("#deptno").cloneNode(true), pos = fn_el("#userpos").cloneNode(true);
	[dept, pos].forEach(function(el) { el.removeAttribute("id"); el.removeAttribute("name"); div.append(el); });
	dept.setAttribute("aria-label", fn_t("겸직 부서"));
	pos.setAttribute("aria-label", fn_t("겸직 직위"));
	if (deptno) { dept.value = deptno; pos.value = userpos; }
	const btn = fn_new('<button type="button" class="btn btn-outline-secondary">" + fn_t("삭제") + "</button>');
	btn.onclick = function() { div.remove(); };
	div.append(btn);
	fn_el("#subdeptList").append(div);
}
function fn_readSubdepts() {
	fn_val("#subdepts", fn_els("#subdeptList > div").map(function(div) {
		const list = fn_els("select", div);
		return list[0].value + ":" + list[1].value;
	}).join(","));
}

async function fn_resetPassword() {
	if (!await fn_confirm(fn_t("비밀번호를 초기화하고 임시 비밀번호를 만드시겠습니까?"))) return;
	fn_ajax("adminUserPasswordSave", {userno: fn_el("#userno").value}).then(function(result){
		if (result.error) fn_alert(result.error);
		else fn_prompt(fn_t("임시 비밀번호입니다. 지금만 볼 수 있으니 본인에게 전달해 주세요."), result.userpw);
	});
}
async function fn_otpDelete() {
	if (!await fn_confirm(fn_t("등록한 인증 앱을 지우시겠습니까? 다음에 로그인할 때 다시 등록합니다."))) return;
	fn_ajax("adminUserOtpDelete", {userno: fn_el("#userno").value}).then(function(result){
		fn_alert(result === "OK" ? fn_t("초기화했습니다.") : result);
		fn_show("#btnOtpDelete", result !== "OK");
	});
}
function fn_userHist() {
	fn_get("adminUserHistList", {userno: fn_el("#userno").value}).then(function(list){
		const body = fn_el("#userHist");
		body.textContent = list.length ? "" : fn_t("변경 이력이 없습니다.");
		list.forEach(function(h) {
			body.append(fn_new("<div class='small'></div>", h.insertdate + "  [" + fn_t(h.uhtype) + "] " + (h.uhbefore ? fn_t(h.uhbefore) : "-") + " → " + (h.uhafter ? fn_t(h.uhafter) : "-") + (h.adminnm ? "  (" + h.adminnm + ")" : "")));
		});
	});
}

function fn_excelSave() {
	if (!fn_el("#excelfile").files.length) { fn_alert(fn_t("엑셀 파일을 선택해 주세요.")); return; }
	fn_ajax("adminUserExcelSave", new FormData(fn_el("#excelForm"))).then(function(result){
		const div = fn_el("#excelErrors");
		div.textContent = "";
		if (result.errors.length === 0) {
			fn_alert(fn_t("%s명을 등록했습니다.", result.count));
			fn_refreshPage();
			return;
		}
		div.append(fn_new("<p class='text-danger mb-1'></p>", fn_t("아래 내용을 고친 뒤 다시 올려 주세요. 아직 아무도 등록하지 않았습니다.")));
		result.errors.forEach(function(msg) { div.append(fn_new("<div class='small'></div>", msg)); });
	});
}

async function fn_userApprove(userno){
    if(!await fn_confirm(fn_t("이 계정을 승인하시겠습니까?"))) return;
	fn_ajax("adminUserApprove", {userno:userno, deptno:selectedNode.key}).then(function(result){
		fn_html("#userlist", result);
	});		
}

async function fn_userDelete(userno){
    if(!await fn_confirm("<s:message code="ask.Delete"/>")) return;

	fn_ajax("adminUserDelete", {userno:userno, deptno:selectedNode.key}).then(function(result){
		fn_html("#userlist", result);
		fn_alert("<s:message code="msg.boardDelete"/>");
	});
}

</script>    
</head>

<body>

    <div id="wrapper">
		<jsp:include page="../../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-user fa-fw"></i> <s:message code="menu.user"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="row">
            	<div class="col-xl-3" >
	            	<div class="card" >
	            		<div class="card-header">
	                            <s:message code="common.deptList"/>
	                    </div>
	                    <div style="max-height:400px; overflow:auto;" >
					    	<div id="tree">
							</div>
						</div>
					</div>
                </div> 
            	<div class="col-xl-9" >
	            	<div class="card" >
	            		<div class="card-header cardHeaderTool">
	            			<s:message code="common.userList"/>
	            			<div class="d-flex gap-1">
	            			<button class="btn btn-sm btn-outline-primary" data-onclick="fn_addUser()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> <s:message code="board.append"/></button>
	            			<button class="btn btn-sm btn-outline-primary" data-onclick="fn_modal('#excelModal', true)" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#excel"/></svg> ${t['엑셀로 등록']}</button>
	            			</div>
	                    </div>
	                    <div class="card-body" id="userlist">
					    </div>    
					</div>
				</div>	
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    
    <!-- Modal -->
    <div class="modal fade" id="myModal" tabindex="-1" role="dialog" aria-labelledby="myModalLabel" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="myModalLabel"><s:message code="menu.user"/></h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<form id="form1" name="form1">
						<input type="hidden" name="userno" id="userno"> 
                    	<div class="row gy-2 mb-3">
                            <label class="col-sm-3 col-form-label"><s:message code="common.id"/></label>
                            <div class="col-sm-5">
                            	<input type="text" class="form-control" id="userid" name="userid" maxlength="20">
                            </div>
                            <div class="col-sm-4">
			                    <button type="button" class="btn btn-light" data-onclick="fn_checkUserid()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#usercheck"/></svg> <s:message code="common.idchk"/></button>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label"><s:message code="common.name"/></label>
                            <div class="col-sm-9">
                            	<input type="text" class="form-control" id="usernm" name="usernm" maxlength="20">
                            </div>
                        </div>
                    	<div class="row gy-2 mb-3" id="pwDiv">
                            <div class="col-sm-3"><label><s:message code="common.password"/></label></div>
                            <div class="col-sm-4">
                           		<input type="password" class="form-control" id="userpw" name="userpw" maxlength="72" autocomplete="new-password" aria-label="${t['비밀번호']}">
                           	</div>
                           	<div class="col-sm-4">
                           		<input type="password" class="form-control" id="userpw2" name="userpw2" maxlength="72" autocomplete="new-password" aria-label="${t['비밀번호 확인']}">
                           	</div>
                           	<div class="offset-sm-3 col-sm-9 form-text mt-0">${t['8자 이상, 영문자와 숫자를 모두 포함해 주세요. 처음 로그인할 때 본인이 바꿔야 합니다.']}</div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['부서']}</label>
                            <div class="col-sm-9">
                            	<select class="form-select" id="deptno" name="deptno">
                            		<c:forEach var="dept" items="${deptList}">
                            			<option value="<c:out value="${dept.key}"/>"><c:out value="${dept.title}"/></option>
                            		</c:forEach>
                            	</select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['직위']}</label>
                            <div class="col-sm-4">
                            	<select class="form-select" id="userpos" name="userpos">
                            		<c:forEach var="pos" items="${posList}">
                            			<option value="<c:out value="${pos.codecd}"/>"><c:out value="${pos.codenm}"/></option>
                            		</c:forEach>
                            	</select>
                            </div>
                            <label class="col-sm-2 col-form-label">${t['상태']}</label>
                            <div class="col-sm-3">
                            	<select class="form-select" id="userstatus" name="userstatus">
                            		<option value="A">${t['활성']}</option>
                            		<option value="P">${t['승인대기']}</option>
                            		<option value="I">${t['비활성']}</option>
                            	</select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['겸직']}</label>
                            <div class="col-sm-9">
                            	<input type="hidden" name="subdepts" id="subdepts">
                            	<div id="subdeptList"></div>
                            	<button type="button" class="btn btn-sm btn-light" data-onclick="fn_addSubdept()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['겸직 추가']}</button>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="hiredate">${t['입사일']}</label>
                            <div class="col-sm-4">
                            	<input type="date" class="form-control" id="hiredate" name="hiredate">
                            </div>
                            <div class="col-sm-5 form-text">${t['연차를 계산할 때 사용합니다.']}</div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="telno">${t['업무 전화/메일']}</label>
                            <div class="col-sm-4">
                            	<input type="text" class="form-control" id="telno" name="telno" maxlength="30">
                            </div>
                            <div class="col-sm-5">
                            	<input type="text" class="form-control" id="workemail" name="workemail" maxlength="100" aria-label="${t['업무 메일']}">
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['개인 연락처']}</label>
                            <div class="col-sm-9">
                            	<input type="text" class="form-control" id="phone" name="phone" maxlength="30">
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3"><s:message code="common.role"/></label>
                            <div class="col-sm-9 checkbox-inline">
								 	<label><input name="userrole" id="userrole" type="radio" checked="checked" value="U"><s:message code="common.user"/></label>
								 	<label><input name="userrole" type="radio" value="M">${t['부서장']}</label>
								 	<label><input name="userrole" id="userrole" type="radio" value="A"><s:message code="menu.admin"/></label>
                            </div>
                        </div>
                        <input type="hidden" name="adminperm" id="adminperm">
                        <c:if test="${sessionScope.userrole=='A'}">
                    	<div class="row mb-3">
                            <label class="col-sm-3">${t['관리 권한']}</label>
                            <div class="col-sm-9 checkbox-inline">
                            	<label><input type="checkbox" data-perm="B" data-onchange="fn_permChange()">${t['게시판']}</label>
                            	<label><input type="checkbox" data-perm="O" data-onchange="fn_permChange()">${t['조직']}</label>
                            	<label><input type="checkbox" data-perm="S" data-onchange="fn_permChange()">${t['결재양식']}</label>
                            	<label><input type="checkbox" data-perm="T" data-onchange="fn_permChange()">${t['근태·휴가']}</label>
                            	<label><input type="checkbox" data-perm="R" data-onchange="fn_permChange()">${t['자원·공휴일']}</label>
                            	<div class="form-text">${t['관리자가 아닌 직원에게 일부 관리 화면만 열어 줍니다.']}</div>
                            </div>
                        </div>
                        </c:if>
                    	<div class="row mb-3">
                            <div class="col-sm-3"><label><s:message code="common.photo"/></label></div>
                            <div class="col-sm-3">
                            	<img id="previewImg" class="photoPreview" src="images/noPhoto.svg" alt="" data-fallback="images/noPhoto.svg">
                            </div>
                            <div class="col-sm-5">
								<input type="file" name="photofile" id="photofile" accept='image/*'/>
                            </div>
                        </div>  
                	</form>        
                	<div id="userTools">
                		<button type="button" class="btn btn-sm btn-outline-primary" data-onclick="fn_resetPassword()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#key"/></svg> ${t['비밀번호 초기화']}</button>
                		<button type="button" class="btn btn-sm btn-outline-primary" id="btnOtpDelete" data-onclick="fn_otpDelete()">${t['2단계 인증 초기화']}</button>
                		<button type="button" class="btn btn-sm btn-light" data-onclick="fn_userHist()">${t['변경 이력']}</button>
                		<div id="userHist" class="mt-2"></div>
                	</div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_addUserSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal" id="close"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
            <!-- /.modal-content -->
        </div>
        <!-- /.modal-dialog -->
    </div>
    <!-- /.modal -->

    <div class="modal fade" id="excelModal" tabindex="-1" role="dialog" aria-labelledby="excelTitle">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="excelTitle">${t['엑셀로 직원 등록']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<p>${t['양식을 내려받아 2번째 줄의 예시를 지우고 작성해 주세요. 한 번에 500명까지 등록할 수 있습니다.']}</p>
                	<p><a href="adminUserExcelForm"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#excel"/></svg> ${t['양식 내려받기']}</a></p>
                	<form id="excelForm"><input type="file" class="form-control" name="excelfile" id="excelfile" accept=".xlsx" aria-label="${t['엑셀 파일']}"></form>
                	<div id="excelErrors" class="mt-3"></div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_excelSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> ${t['등록']}</button>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
