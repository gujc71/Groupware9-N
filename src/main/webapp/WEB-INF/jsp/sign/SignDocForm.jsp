<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['js/lexical/lexicalEditor.css']}" rel="stylesheet">
    <link href="${asset['css/sign.css']}" rel="stylesheet" type="text/css">
    <script src="${asset['js/lexical/lexicalEditor.js']}"></script>
    <script src="${asset['js/editor.js']}"></script>
    <script src="${asset['js/signField.js']}"></script>
<script nonce="${cspNonce}">                        
fn_ready(function() {
	fn_createEditor('doccontents');
	const notice = fn_el("#pathNotice").dataset, removed = notice.removed, missing = notice.missing;
	if (removed) fn_alert(fn_t("사용할 수 없는 계정이라 결재선에서 제외했습니다: %s", removed));
	if (missing) fn_alert(fn_t("자동 결재선에서 찾지 못한 결재자가 있습니다: %s", missing) + "\n" + fn_t("결재경로를 확인해 주세요."));
	const data = fn_el("#docFields").dataset;
	fieldAmount = fn_initFields("#docFields", JSON.parse(data.fields), JSON.parse(data.values || "{}"), fn_autoPath);
});
function fn_formSubmit(){
	if (pathLoading) {		// 금액을 고친 직후. 바뀐 결재선을 확인하지 않은 채로 상신하지 않게 한다
		const path = fn_el("#docsignpath").value;
		pathLoading.catch(function(){}).then(function(){
			if (path===fn_el("#docsignpath").value) fn_formSubmit();
			else fn_alert(fn_t("금액에 따라 결재선이 바뀌었습니다. 확인한 뒤 다시 상신해 주세요."));
		});
		return false;
	}
	fn_updateEditor("doccontents");

	if ( ! checkInputValue("#doctitle", fn_t("제목"))) return false;
	if (!fn_checkFields()) return false;
	if (!signFields.length && ! checkInputValue("#doccontents", fn_t("내용"))) return false;
	if (!/,[124],[^|]*\|\|/.test(fn_el("#docsignpath").value)) {
		fn_alert(fn_t("결재자를 지정해 주세요."));
		fn_signPath();
		return false;
	}
	fn_val("#docvalues", JSON.stringify(fn_getFields()));
	fn_val("#docstatus", "1");
	
	fn_submit("#form1");
} 

function fn_tempSubmit(){
	fn_updateEditor("doccontents");

	if ( ! checkInputValue("#doctitle", fn_t("제목"))) return false;
	
	fn_val("#docvalues", JSON.stringify(fn_getFields()));
	fn_val("#docstatus", "0");
	fn_submit("#form1");
} 

// 금액에 따라 자동 결재선이 달라진다. 사용자가 바꾼 결재선은 그대로 둔다
var fieldAmount = "", pathLoading = null;
function fn_autoPath(amount) {
	fieldAmount = amount;
	const old = fn_el("#autoPath").value;
	if (old==="" || old!==fn_el("#docsignpath").value) return;
	const request = fn_get("signAutoPath", {dtno: fn_el("#form1 input[name=dtno]").value, amount: amount}).then(function(result){
		if (!result.path || amount!==fieldAmount || fn_el("#docsignpath").value!==old) return;
		fn_val("#autoPath, #docsignpath", result.path);
		fn_showSignPath();
	}).finally(function(){ if (pathLoading===request) pathLoading = null; });
	pathLoading = request;
}

// 입력항목의 사용자, 부서 선택
var pickCallback = null;
function fn_pickField(type, callback) {
	pickCallback = callback;
	if (type==="dept") fn_deptPopup();
	else fn_get("userSelect").then(function(result){ fn_showPopup("#popupUser", result); });
}
function deptTreeInUserActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userSelectList", { deptno : node.key }).then(function(result){ fn_html("#userlist", result); });
}
function fn_selectUser(userno, usernm) {
	pickCallback(userno, usernm);
	fn_modal("#popupUser", false);
}

// 수신 부서
function fn_recvDept(){
	pickCallback = fn_addRecvDept;
	fn_deptPopup();
}
function fn_deptPopup(){
	fn_get("deptSelect").then(function(result){ fn_showPopup("#popupDept", result); });
}
function deptTreeActivate(node) {
	if (node==null || node.key==0) return;
	pickCallback(node.key, node.title);
	fn_modal("#popupDept", false);
}
function fn_addRecvDept(deptno, deptnm) {
	deptno = String(deptno);
	if (fn_el("#recvDepts [data-no='" + deptno + "']")) return;
	const item = fn_new("<span class='badge text-bg-light me-1'>", deptnm + " "), remove = fn_new("<a href='#' title='${t['삭제']}'>", "×");
	item.dataset.no = deptno;
	remove.addEventListener("click", function(e){ e.preventDefault(); item.remove(); fn_setRecvDepts(); });
	item.append(remove);
	fn_el("#recvDepts").append(item);
	fn_setRecvDepts();
}
function fn_setRecvDepts() {
	fn_val("#recvdepts", fn_els("#recvDepts > span").map(function(el){ return el.dataset.no; }).join(","));
}
fn_ready(function() {
	fn_els("#recvInit > span").forEach(function(el){ fn_addRecvDept(el.dataset.no, el.textContent); });
});

// 결재 경로
function fn_signPath(){
    fn_get("signPathSelect").then(function(result){
                fn_showPopup("#popupUsers", result);
                fn_setUsers(fn_el("#docsignpath").value); 
    });
}
function deptTreeInUsersActivate(node) {
    if (node==null || node.key==0) return;
    
    fn_get("userMultiSelectList", { deptno : node.key }).then(function(result){
                fn_html("#userMultiSelectList", result);
    });
}

function fn_selectUsers(docsignpath) {
    fn_val("#docsignpath", docsignpath);
    fn_modal("#popupUsers", false);
    fn_showSignPath();
}
// 결재경로 문자열을 화면에 표시
function fn_showSignPath() {
    const path = fn_el("#signPath"), agree = fn_el("#signPath4Agree"), ref = fn_el("#signRef");
    [path, agree, ref].forEach(function(el) { el.replaceChildren(); });
    const nos = fn_el("#docsignpath").value.split("||");
    for (const i in nos) {
        if (nos[i]==="") continue;
        const arr = nos[i].split(",");	// 사번, 이름, 기안/합의/결제/참조/병렬합의/공람, 직책
        if (arr[2]==="3" || arr[2]==="5") {
            ref.append(fn_new("<span class='ms-2'>", arr[1] + " " + arr[3] + (arr[2]==="5" ? "(" + fn_t("공람") + ")" : "")));
            continue;
        }
        const signArea = fn_new("<div class='signArea'>");
        signArea.append(fn_new("<div class='signAreaTop'>", arr[3]), fn_new("<div class='signAreaCenter'>", arr[2]==="4" ? fn_t("병렬") : ""), fn_new("<div class='signAreaBottom'>", arr[1]));
        (arr[2]==="1" || arr[2]==="4" ? agree : path).append(signArea);
    }
    fn_show("#signBox4Agree", agree.children.length>0);
    fn_show("#signRefBox", ref.children.length>0);
}
fn_ready(fn_showSignPath);
</script>
   
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['기안하기']} - <c:out value="${signDocInfo.dttitle}"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="d-flex flex-wrap justify-content-between align-items-start gap-2">
                <div class="btnBar justify-content-start mb-0">
                    <button class="btn btn-outline-primary" data-onclick="fn_tempSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#draft"/></svg> ${t['임시저장']}</button>
                    <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#send"/></svg> ${t['결재상신']}</button>
                    <button class="btn btn-outline-primary" data-onclick="fn_signPath()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#route"/></svg> ${t['결재경로']}</button>
                    <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
                </div>
                <div class="ms-auto">
                    <div class="signBox mt-0">
                        <div id="signPath" class="signPath"></div>
                        <div class="signTitle">${t['<br>결<br><br>재']}</div>
                    </div>
                    <div class="signBox" id="signBox4Agree">
                        <div id="signPath4Agree" class="signPath"></div>
                        <div class="signTitle">${t['<br>합<br><br>의']}</div>
                    </div>
                    <div id="signRefBox" class="text-end">${t['참조:']} <span id="signRef"></span></div>
                </div>
            </div>

            <div style="margin-top: 10px">
            	<form id="form1" name="form1" role="form" action="signDocSave" method="post" enctype="multipart/form-data">
            		<input type="hidden" name="docno" value="<c:out value="${signDocInfo.docno}"/>">
            		<input type="hidden" name="copyno" value="<c:out value="${signDocInfo.copyno}"/>">
            		<input type="hidden" name="fieldsver" value="<c:out value="${fieldsver}"/>">
            		<input type="hidden" name="docvalues" id="docvalues">
            		<input type="hidden" name="recvdepts" id="recvdepts">
            		<input type="hidden" id="autoPath" value="<c:out value="${autoPath}"/>">
            		<input type="hidden" id="lastPath" value="<c:out value="${lastPath}"/>">
            		<div id="pathNotice" data-removed="<c:out value="${removed}"/>" data-missing="<c:out value="${missing}"/>"></div>
            		<div id="recvInit" style="display:none"><c:forEach var="receive" items="${receiveList}"><span data-no="<c:out value="${receive.deptno}"/>"><c:out value="${receive.deptnm}"/></span></c:forEach></div>
            		<input type="hidden" name="docstatus" id="docstatus"  value="<c:out value="${signDocInfo.docstatus}"/>">
            		<input type="hidden" name="dtno" value="<c:out value="${signDocInfo.dtno}"/>">
				    <input type="hidden" name="docsignpath" id="docsignpath"  value="<c:out value="${signDocInfo.docsignpath}"/>">
					<div class="card">
	                    <div class="card-body">
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['제목']}</label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="doctitle" name="doctitle" maxlength="50" 
	                            	value="<c:out value="${signDocInfo.doctitle}"/>">
	                            </div>
	                        </div>
	                    	<div class="row" id="docFields" data-fields="<c:out value="${fieldsJson}"/>" data-values="<c:out value="${signDocInfo.docvalues}"/>"></div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['내용']}</label>
	                            <div class="col-xl-10">
	                            	<textarea class="form-control" id="doccontents" name="doccontents"><c:out value="${signDocInfo.doccontents}"/></textarea>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['첨부파일']}</label>
	                            <div class="col-xl-10">
	                            	<c:if test="${not empty fileList}"><div class="form-text">${t['뺄 파일을 선택하세요.']}</div></c:if>
	                            	<c:forEach var="file" items="${fileList}">
	                            		<c:url var="fileUrl" value="fileDownload"><c:param name="filename" value="${file.filename}"/><c:param name="downname" value="${file.realname}"/></c:url>
	                            		<div><input type="checkbox" name="fileno" title="${t['빼기']}" value="<c:out value="${file.fileno}"/>"> <a href="<c:out value="${fileUrl}"/>"><c:out value="${file.filename}"/></a> <c:out value="${file.sizeToString()}"/></div>
	                            	</c:forEach>
	                            	<input type="file" name="uploadfile" multiple="multiple">
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['수신 부서']}</label>
	                            <div class="col-xl-10">
	                            	<span id="recvDepts"></span>
	                            	<button type="button" class="btn btn-sm btn-light" data-onclick="fn_recvDept()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['부서 추가']}</button>
	                            	<div class="form-text">${t['결재가 완료되면 지정한 부서로 전달됩니다.']}</div>
	                            </div>
	                        </div>
	                    </div>
	                </div>
				</form>	
            </div> 
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    
  <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog" 
    aria-labelledby="myLargeModalLabel"></div>    
  <div id="popupUser" class="modal fade" tabindex="-1" role="dialog"></div>
  <div id="popupDept" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
