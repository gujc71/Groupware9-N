<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['js/lexical/lexicalEditor.css']}" rel="stylesheet">
    <script src="${asset['js/lexical/lexicalEditor.js']}"></script>
    <script src="${asset['js/editor.js']}"></script>
    <link href="${asset['css/sign.css']}" rel="stylesheet">
    <script src="${asset['js/signField.js']}"></script>
    <script src="${asset['js/signDesigner.js']}"></script>
<script nonce="${cspNonce}">
fn_ready(function() {
	fn_createEditor('dtcontents');
	fn_initDesigner(JSON.parse(fn_el("#fieldList").getAttribute("data-fields") || "[]"));
});
function fn_formSubmit(){
	fn_updateEditor("dtcontents");
	
	if ( ! checkInputValue("#dttitle", fn_t("문서양식명"))) return false;
	
	const lines = [];
	let valid = true;
	fn_els("#autoLines > tr").forEach(function(tr) {
		const line = {
			altarget: fn_el(".altarget", tr).value, userno: tr.getAttribute("data-no") || null, sstype: fn_el(".sstype", tr).value,
			minamount: fn_el(".minamount", tr).value, maxpos: fn_el(".maxpos", tr).value
		};
		if (line.altarget==="U" && !line.userno) valid = false;
		lines.push(line);
	});
	if (!valid) {
		fn_alert(fn_t("자동 결재선의 사용자를 지정해 주세요."));
		return false;
	}
	fn_val("#autoline", JSON.stringify(lines));
	fn_checkDesign(fn_readFields(), function(fields) {
		const amount = fields.some(function(field){ return field.role==="amount"; });
		if (!amount && lines.some(function(line){ return line.minamount; })) {
			fn_alert(fn_t("자동 결재선에 금액 조건을 사용하려면 입력항목 하나의 용도를 '결재 금액'으로 지정해 주세요."));
			return;
		}
		fn_val("#dtfields", JSON.stringify(fields));
		fn_submit("#form1");
	});
} 

// ---------- 자동 결재선
var userRow = null;
function fn_addLine(line) {
	line = line || {altarget: "D", sstype: "2"};
	const tr = fn_new(fn_el("#lineTemplate").innerHTML);
	fn_el("#autoLines").append(tr);
	fn_el(".altarget", tr).value = line.altarget;
	fn_el(".altarget", tr).addEventListener("change", function() { fn_showLineUser(tr); });
	fn_el(".sstype", tr).value = line.sstype;
	fn_el(".minamount", tr).value = line.minamount || "";
	fn_el(".maxpos", tr).value = line.maxpos || "";
	if (line.userno) fn_setLineUser(tr, line.userno, line.usernm);
	fn_el(".user", tr).addEventListener("click", function() { userRow = tr; fn_userPopup(); });
	fn_el(".up", tr).addEventListener("click", function() { fn_moveUp(tr); });
	fn_el(".remove", tr).addEventListener("click", function() { tr.remove(); });
	fn_showLineUser(tr);
}
function fn_setLineUser(tr, userno, usernm) {
	tr.setAttribute("data-no", userno);
	fn_el(".usernm", tr).textContent = usernm;
}
function fn_showLineUser(tr) {
	const isUser = fn_el(".altarget", tr).value==="U";
	fn_show(fn_el(".user", tr), isUser);
	fn_show(fn_el(".usernm", tr), isUser);
}
function fn_userPopup() {
	fn_get("userSelect").then(function(result){ fn_showPopup("#popupUser", result); });
}
function deptTreeInUserActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userSelectList", { deptno : node.key }).then(function(result){ fn_html("#userlist", result); });
}
function fn_selectUser(userno, usernm) {
	fn_setLineUser(userRow, userno, usernm);
	fn_modal("#popupUser", false);
}
fn_ready(function() {
	fn_els("#lineInit > span").forEach(function(el) {
		fn_addLine({altarget: el.dataset.target, userno: el.dataset.no, usernm: el.dataset.nm, sstype: el.dataset.type, minamount: el.dataset.amount, maxpos: el.dataset.pos});
	});
});
</script>
</head> 
<body>

    <div id="wrapper">

		<jsp:include page="../../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['결재문서양식']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div>
            	<form id="form1" name="form1" role="form" action="adminSignDocTypeSave" method="post">
            		<input type="hidden" name="autoline" id="autoline">
            		<input type="hidden" name="dtfields" id="dtfields">
            		<input type="hidden" name="dtkind" value="<c:out value="${signInfo.dtkind}"/>">
            		<div id="lineInit" style="display:none"><c:forEach var="line" items="${autoLineList}"><span data-target="<c:out value="${line.altarget}"/>" data-no="<c:out value="${line.userno}"/>" data-nm="<c:out value="${line.usernm}"/>" data-type="<c:out value="${line.sstype}"/>" data-amount="<c:out value="${line.minamount}"/>" data-pos="<c:out value="${line.maxpos}"/>"></span></c:forEach></div>
            		<input type="hidden" name="dtno" value="<c:out value="${signInfo.dtno}"/>">
					<div class="card">
	                    <div class="card-body">
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['문서양식명']}</label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="dttitle" name="dttitle" maxlength="255" 
	                            	value="<c:out value="${signInfo.dttitle}"/>">
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['입력항목']}</label>
	                            <div class="col-xl-10">
	                            	<div id="fieldList" data-fields="<c:out value="${signInfo.dtfields}"/>"></div>
	                            	<div class="form-text mb-2" id="fieldEmpty">${t['입력항목이 없으면 제목과 내용만 작성합니다.']}</div>
	                            	<button type="button" class="btn btn-sm btn-light" data-onclick="fn_addField()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['항목 추가']}</button>
	                            	<button type="button" class="btn btn-sm btn-light" data-onclick="fn_previewFields()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg> ${t['미리보기']}</button>
	                            	<div class="form-text">${t['바꾼 내용은 새로 작성하는 문서부터 적용되고, 이미 상신한 문서는 그대로입니다.']}</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['문서양식내용']}</label>
	                            <div class="col-xl-10">
	                            	<textarea class="form-control" id="dtcontents" name="dtcontents"><c:out value="${signInfo.dtcontents}"/></textarea>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['자동 결재선']}</label>
	                            <div class="col-xl-10">
	                            	<table class="table table-sm align-middle">
	                            		<thead><tr><th>${t['결재자']}</th><th>${t['종류']}</th><th>${t['금액(이상)']}</th><th>${t['기안자 직위(이하)']}</th><th></th></tr></thead>
	                            		<tbody id="autoLines"></tbody>
	                            	</table>
	                            	<button type="button" class="btn btn-sm btn-light" data-onclick="fn_addLine()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['추가']}</button>
	                            	<label class="ms-md-3"><input type="checkbox" name="dtpathlock" value="Y" <c:if test="${signInfo.dtpathlock=='Y'}">checked</c:if>> ${t['기안자가 자동 결재선의 결재자를 뺄 수 없음']}</label>
	                            	<div class="form-text">${t['조건이 없으면 항상 적용됩니다. 금액 조건은 용도가 \'결재 금액\'인 입력항목의 값으로 판단합니다. 부서장은 부서 관리에서 지정합니다.']}</div>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['전결']}</label>
	                            <div class="col-xl-10 fieldLine">
	                            	<select class="form-select" name="dtarbpos">
	                            		<option value="">${t['사용 안 함']}</option>
	                            		<c:forEach var="pos" items="${posList}"><option value="<c:out value="${pos.codecd}"/>" <c:if test="${pos.codecd==signInfo.dtarbpos}">selected</c:if>><c:out value="${t.f('%s 이상', pos.codenm)}"/></option></c:forEach>
	                            	</select>
	                            	<span class="form-text">${t['선택한 직위 이상의 결재자는 남은 결재자를 생략하고 결재를 끝낼 수 있습니다.']}</span>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['부서 공개']}</label>
	                            <div class="col-xl-10">
	                            	<label><input type="checkbox" name="dtdeptopen" value="Y" <c:if test="${signInfo.dtdeptopen=='Y'}">checked</c:if>> ${t['완료된 문서를 기안 부서의 모든 직원이 볼 수 있음']}</label>
	                            </div>
	                        </div>
	                    </div>
	                </div>
				</form>	
			        <div class="btnBar">
    			        <c:if test="${signInfo.dtno!=null}">
    			        	<button class="btn btn-outline-primary" data-onclick="fn_postToURL('adminSignDocTypeDelete?dtno=<c:out value="${signInfo.dtno}"/>', '<s:message code="common.btnDelete"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
    			        </c:if>
    			        <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    		        <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
			        </div>
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupUser" class="modal fade" tabindex="-1" role="dialog"></div>
    <div id="popupPreview" class="modal fade" tabindex="-1" role="dialog"></div>
    <script type="text/template" id="previewTemplate"><div class="modal-dialog modal-xl"><div class="modal-content">
    	<div class="modal-header"><h4 class="modal-title">${t['입력항목 미리보기']}</h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button></div>
    	<div class="modal-body"><div class="row" id="previewFields"></div></div>
    </div></div></script>
    <script type="text/template" id="fieldTemplate"><div class="card mb-2 fieldCard"><div class="card-body p-2">
    	<div class="fieldLine">
    		<input type="text" class="form-control form-control-sm flabel" maxlength="50" placeholder="${t['항목명']}">
    		<select class="form-select form-select-sm fwidth" title="${t['너비']}"><option value="F">${t['전체']}</option><option value="H">${t['절반']}</option></select>
    		<label class="requiredBox"><input type="checkbox" class="frequired"> ${t['필수']}</label>
    		<button type="button" class="btn btn-sm btn-light fdetail">${t['설정']}</button>
    		<span class="text-nowrap"><button type="button" class="btn btn-sm btn-light up" title="${t['위로']}">↑</button> <button type="button" class="btn btn-sm btn-light down" title="${t['아래로']}">↓</button> <button type="button" class="btn btn-sm btn-light remove" title="${t['삭제']}">×</button></span>
    	</div>
    	<div class="fieldDetail" style="display:none">
    		<div class="row doptions"><label class="col-sm-2">${t['선택지']}</label><div class="col-sm-10"><textarea class="form-control form-control-sm foptions" rows="4" placeholder="${t['한 줄에 하나씩 입력']}"></textarea></div></div>
    		<div class="row dcols"><label class="col-sm-2">${t['표의 열']}</label><div class="col-sm-10 table-responsive">
    			<table class="table table-sm align-middle mb-1"><thead><tr><th>${t['열 이름']}</th><th>${t['종류']}</th><th>${t['선택지 / 곱할 열']}</th><th>${t['필수']}</th><th></th></tr></thead><tbody class="fcols"></tbody></table>
    			<button type="button" class="btn btn-sm btn-light addCol">+ ${t['열 추가']}</button></div></div>
    		<div class="row dcalc"><label class="col-sm-2">${t['계산']}</label><div class="col-sm-10"><select class="form-select form-select-sm fop"><option value="sum">${t['선택한 항목 더하기']}</option><option value="mul">${t['선택한 항목 곱하기']}</option></select><div class="frefs optionLine"></div></div></div>
    		<div class="row drole"><label class="col-sm-2">${t['용도']}</label><div class="col-sm-10"><select class="form-select form-select-sm frole"></select></div></div>
    		<div class="row dmax"><label class="col-sm-2">${t['최대 글자 수']}</label><div class="col-sm-10"><input type="number" class="form-control form-control-sm fmax" style="width:120px" min="1" max="4000"></div></div>
    		<div class="row"><label class="col-sm-2 helpName">${t['설명']}</label><div class="col-sm-10"><textarea class="form-control form-control-sm fhelp" rows="2" maxlength="500"></textarea></div></div>
    		<div class="row"><label class="col-sm-2">${t['표시 조건']}</label><div class="col-sm-10 fieldLine"><select class="form-select form-select-sm fcondid" title="${t['조건 항목']}"></select><select class="form-select form-select-sm fcondval" title="${t['조건 값']}"></select><span class="condText">${t['일 때만 표시']}</span></div></div>
    	</div>
    </div></div></script>
    <script type="text/template" id="lineTemplate"><tr>
    	<td class="fieldLine"><select class="form-select form-select-sm altarget"><option value="D">${t['소속 부서장']}</option><option value="P">${t['상위 부서장']}</option><option value="T">${t['최상위 부서장']}</option><option value="U">${t['지정 사용자']}</option></select>
    		<span class="usernm"></span> <button type="button" class="btn btn-sm btn-light user">${t['선택']}</button></td>
    	<td><select class="form-select form-select-sm sstype"><option value="2">${t['결재']}</option><option value="1">${t['합의']}</option><option value="4">${t['병렬합의']}</option><option value="3">${t['참조']}</option><option value="5">${t['공람']}</option></select></td>
    	<td><input type="text" inputmode="numeric" class="form-control form-control-sm text-end minamount" maxlength="15"></td>
    	<td><select class="form-select form-select-sm maxpos"><option value="">${t['모두']}</option><c:forEach var="pos" items="${posList}"><option value="<c:out value="${pos.codecd}"/>"><c:out value="${pos.codenm}"/></option></c:forEach></select></td>
    	<td class="text-nowrap"><button type="button" class="btn btn-sm btn-light up" title="${t['위로']}">↑</button> <button type="button" class="btn btn-sm btn-light remove" title="${t['삭제']}">×</button></td>
    </tr></script>
</body>

</html>
