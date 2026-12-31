<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<script nonce="${cspNonce}">
var selectedNode = null;

fn_ready(function(){
	fn_createTree("#multiSelectDeptTree", <c:out value="${treeStr}" escapeXml="false"/>, deptTreeInUsersActivate);
	fn_userComplete("#multiSelectKeyword", function(user) {
		fn_val("#multiSelectKeyword", "");
		fn_addUser(user.userno, user.usernm, user.deptnm, user.userpos);
	});
});

var docPath = "";	// 창을 열 때 문서에 있던 결재선
function fn_setUsers(usernos) {
	docPath = usernos;
	fn_showUsers(usernos);
}
function fn_showUsers(usernos) {
	fn_el("#seletedUsers > tbody").replaceChildren();
	if (usernos==="") {
		addRow(0, '<c:out value="${sessionScope.userno}"/>', '<s:escapeBody htmlEscape="false" javaScriptEscape="true">${sessionScope.usernm}</s:escapeBody>', '');
		return;
	}
	const nos = usernos.split("||");
	for (const i in nos) { 
		if (nos[i]==="") continue;
		const arr = nos[i].split(","); // 사번, 이름, 기안/합의/결제, 직책 
		if (arr[2]==="0" && arr[0]!==myUserno) continue;	// 다른 사람의 문서를 변경할 때는 기안자를 표시하지 않는다
		addRow(arr[2], arr[0], arr[1], arr[3]);
	}
}

function fn_searchUserList() {
	if ( ! checkInputValue("#multiSelectKeyword", "<s:message code="common.keyword"/>")) return false;
	
    fn_get("userMultiSelectList", { searchKeyword : fn_el("#multiSelectKeyword").value }).then(function(result){
    			fn_html("#userMultiSelectList", result);
		}    		
    );
}
function fn_addUser(userno, usernm, deptnm, userpos) {
    if (document.getElementById("tr"+userno)) {
    	fn_alert("<s:message code="msg.err.existUser"/>");
    	return;
    }
    addRow(2, userno, usernm, userpos);
}

var signTypes = [fn_t("기안"), fn_t("합의"), fn_t("결재"), fn_t("참조"), fn_t("병렬합의"), fn_t("공람")];	// 값(결재종류)이 순서와 같다
var signTypeOrder = [1, 4, 2, 3, 5];
var myUserno = window.signDrafterNo || '<c:out value="${sessionScope.userno}"/>';	// 결재선 변경(관리자)에서는 문서의 기안자

function addRow(type, userno, usernm, userpos) {
	const tr = fn_el("#seletedUsers > tbody").insertRow();
	tr.id = "tr"+userno;
	tr.setAttribute("data-userpos", userpos || "");
	const isMe = String(userno)===myUserno;	// 기안자는 고정
	let td = tr.insertCell();
	if (isMe) {
		td.textContent = signTypes[0];
	} else {
		const select = document.createElement("select");
		signTypeOrder.forEach(function(i){ fn_addOption(select, i, signTypes[i]); });
		select.value = type;
		td.append(select);
	}
	tr.append(fn_new("<td class='text-nowrap'>", usernm));
	td = fn_new("<td class='text-nowrap'>");
	tr.append(td);
	if (isMe) return;
	td.append(
		fn_icon(fn_t("위로"), "fa-angle-up", function(){ const prev = tr.previousElementSibling; if (prev && prev.id!=="tr"+myUserno) prev.before(tr); }),
		fn_icon(fn_t("아래로"), "fa-angle-down", function(){ if (tr.nextElementSibling) tr.nextElementSibling.after(tr); }),
		fn_icon(fn_t("삭제"), "fa-xmark", function(){ tr.remove(); }));
}
function fn_icon(title, icon, func) {
	const link = fn_new("<a href='#'><i class='fa fa-fw'></i></a>");
	link.title = title;
	link.firstChild.classList.add(icon);
	link.addEventListener("click", function(e){ e.preventDefault(); func(); });
	return link;
}

// 선택한 결재선을 문자열로 변환. 인원이 넘으면 null
function fn_getSignPath() {
	let ret = "", signer = 0, ref = 0;
	fn_els("#seletedUsers > tbody > tr").forEach(function(tr) {
		const select = fn_el("select", tr);
		const type = select ? select.value : "0";
		if (type==="3" || type==="5") ref++;
		else if (type!=="0") signer++;
		ret += tr.id.replace("tr","") + "," + tr.cells[1].textContent + "," + type + "," + tr.getAttribute("data-userpos") + "||";
	});
	if (signer>10 || ref>10) {
		fn_alert(fn_t("결재자(합의 포함)는 10명, 참조자(공람 포함)는 10명까지 지정할 수 있습니다."));
		return null;
	}
	return ret;
}
function fn_closeUsers() {
	const ret = fn_getSignPath();
	if (ret!==null) fn_selectUsers(ret);
}

// 등록된 결재선. 목록에는 아래에 표시한 결재선의 이름이 선택되어 있게 한다
var signPaths = [];
// 창을 열 때의 결재선이 어디에서 온 것인지. 사용자가 바꾼 뒤에는 이 문서의 결재선
function fn_docPathName() {
	const last = fn_el("#lastPath"), auto = fn_el("#autoPath");	// 기안 화면에만 있다
	if (docPath && last && last.value===docPath) return fn_t("마지막 사용 결재선");
	if (docPath && auto && auto.value===docPath) return fn_t("자동 결재선");
	return fn_t("이 문서의 결재선");
}
function fn_loadPaths(savedTitle, savedNo) {
	return fn_get("signPathList").then(function(result){
		signPaths = result;
		const select = fn_el("#savedPath");
		select.replaceChildren();
		fn_addOption(select, "", fn_docPathName());
		const group = document.createElement("optgroup");
		group.label = fn_t("등록된 결재선");
		result.forEach(function(path){ group.append(new Option(path.sptitle, path.spno)); });
		if (result.length) select.append(group);
		if (savedNo) select.value = savedNo;
		else if (savedTitle) {
			const saved = fn_findPath(savedTitle);
			if (saved) select.value = saved.spno;
		}
		fn_pathButtons();
	});
}
function fn_findPath(title) {
	return signPaths.filter(function(p){ return p.sptitle===title; })[0];
}
// 수정과 삭제는 등록된 결재선을 선택했을 때만
function fn_pathButtons() {
	const none = !fn_el("#savedPath").value;
	fn_el("#btnPathUpdate").disabled = none;
	fn_el("#btnPathDelete").disabled = none;
}
function fn_applyPath() {
	fn_pathButtons();
	const spno = fn_el("#savedPath").value;
	if (!spno) {
		fn_showUsers(docPath);
		return;
	}
	const path = signPaths.filter(function(p){ return String(p.spno)===spno; })[0];
	if (!path) return;
	fn_showUsers(path.spsignpath);
	if (path.removed) fn_alert(fn_t("사용할 수 없는 계정이라 결재선에서 제외했습니다: %s", path.removed));
}
// 새로 등록. 이름이 같은 결재선이 있으면 확인하고 덮어쓴다
async function fn_insertPath() {
	const ret = fn_getSignPath();
	if (ret===null) return;
	const title = (await fn_prompt(fn_t("등록할 결재선 이름을 입력하세요."), "") || "").trim();
	if (!title) return;
	const same = fn_findPath(title);
	if (same && !await fn_confirm(fn_t("'%s' 결재선이 이미 있습니다. 현재 결재선으로 덮어쓸까요?", title))) return;
	fn_savePath(same ? same.spno : "", title, ret);
}
// 선택한 결재선을 현재 표시된 내용으로 수정. 이름도 바꿀 수 있다
async function fn_updatePath() {
	const select = fn_el("#savedPath"), spno = select.value;
	if (!spno) return;
	const ret = fn_getSignPath();
	if (ret===null) return;
	const old = select.selectedOptions[0].text;
	const title = (await fn_prompt(fn_t("현재 표시된 결재선으로 수정합니다. 이름을 확인하세요."), old) || "").trim();
	if (!title) return;
	if (title!==old && fn_findPath(title)) {
		fn_alert(fn_t("'%s' 결재선이 이미 있습니다. 다른 이름을 입력해 주세요.", title));
		return;
	}
	fn_savePath(spno, title, ret);
}
function fn_savePath(spno, title, signpath) {
	fn_ajax("signPathSave", {spno: spno, sptitle: title, spsignpath: signpath}).then(function(result){
		if (result==="OK") fn_loadPaths(title, spno);
		else fn_alert(result);
	});
}
async function fn_deletePath() {
	if (!fn_el("#savedPath").value || !await fn_confirm("<s:message code="ask.Delete"/>")) return;
	fn_ajax("signPathDelete", {spno: fn_el("#savedPath").value}).then(function(){ return fn_loadPaths(); }).then(fn_applyPath);
}
fn_ready(function(){ fn_loadPaths(); });
</script>    

	  	<div class="modal-dialog modal-lg" role="document">
		    <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="myModalLabel"><s:message code="menu.user"/></h4>
	                <div class="modalSearch">
		                   	<div class="input-group custom-search-form">
	                        	<input class="form-control" type="text" id="multiSelectKeyword" name="multiSelectKeyword" data-onenter="fn_searchUserList()">
	                            	<button class="btn btn-light" data-onclick="fn_searchUserList()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
	                       	</div>
					</div>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                
                <div class="modal-body">
		            <!-- /.row -->
		            <div class="row" style="--bs-gutter-x:6px">
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header">
			                            <s:message code="common.deptList"/>
			                    </div>
			                    <div class="maxHeight400">
							    	<div id="multiSelectDeptTree">
									</div>
								</div>
							</div>
		                </div> 
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header">
			            			<s:message code="common.userList"/>
			                    </div>
			                    <div class="card-body maxHeight400" id="userMultiSelectList">
							    </div>    
							</div>
						</div>	
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header">
			            			<s:message code="common.selectedUser"/>
			                    </div>
			                    <div class="card-body p-2 maxHeight400">
									 <div class="pathTool mb-2">
			                    		<select class="form-select form-select-sm" id="savedPath" data-onchange="fn_applyPath()"></select>
			                    		<button type="button" class="btn btn-sm btn-outline-secondary" data-onclick="fn_insertPath()">${t['새로 등록']}</button>
			                    		<button type="button" class="btn btn-sm btn-outline-secondary" id="btnPathUpdate" data-onclick="fn_updatePath()" disabled>${t['수정']}</button>
			                    		<button type="button" class="btn btn-sm btn-outline-secondary" id="btnPathDelete" data-onclick="fn_deletePath()" disabled><s:message code="common.btnDelete"/></button>
			                    	</div>
									 <table  id="seletedUsers" class="table table-sm table-striped table-bordered table-hover">
										<colgroup>
											<col width='30%' />
											<col width='40%' />
											<col width='30%' />
										</colgroup>
										<thead>
											<tr>
												<th></th> 
												<th><s:message code="common.name"/></th>
												<th></th> 
											</tr>
										</thead>
										<tbody>
										</tbody>
									</table>
							    </div>    
							</div>
						</div>	
		            </div>
		            <div class="form-text">${t['연속된 병렬합의는 동시에 진행됩니다. 참조는 상신할 때부터, 공람은 결재가 완료된 뒤에 볼 수 있습니다.']}</div>
            		<!-- /.row -->                
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_closeUsers()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> <s:message code="common.btnOK"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal" id="close"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
		    </div>
	  	</div>