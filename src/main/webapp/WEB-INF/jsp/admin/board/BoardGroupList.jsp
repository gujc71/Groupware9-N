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
	fn_createTree("#tree", <c:out value="${treeStr}" escapeXml="false"/>, fn_treeNodeActivate, "fa-regular fa-clipboard");
	fn_boardGroupNew();
});
function fn_treeNodeActivate(node) {
	selectedNode = node;
	
    if (selectedNode==null || selectedNode.key==0) return;
    fn_get("adminBoardGroupRead", { bgno : selectedNode.key }).then(fn_showBoardGroup);
}

function fn_showBoardGroup(data){
    fn_val("#bgno", data.bgno);
    fn_val("#bgname", data.bgname);
	fn_radio("bgused", data.bgused);
	fn_radio("bgreadonly", data.bgreadonly);
	fn_radio("bgreply", data.bgreply);
	fn_radio("bgnotice", data.bgnotice);
	fn_radio("bgdept", data.bgdept);
	fn_showAuth(data.authdepts, data.authdeptnms, data.authusers, data.authusernms);
}
// 조회할 수 있는 부서와 사용자
var authDepts = [];
function fn_showAuth(depts, deptnms, users, usernms){
	const names = (deptnms || "").split("\n");
	authDepts = depts ? depts.split(",").map(function(no, i) { return {no: no, name: names[i]}; }) : [];
	fn_val("#authusers", users || "");
	fn_val("#authusernms", usernms || "");
	fn_drawDepts();
}
function fn_drawDepts(){
	fn_el("#authdepts").replaceChildren.apply(fn_el("#authdepts"), authDepts.map(function(dept) {
		const item = fn_new("<span class='badge text-bg-light me-1'>", dept.name + " "), remove = fn_new("<a href='#' title='${t['삭제']}'>", "×");
		remove.addEventListener("click", function(e) {
			e.preventDefault();
			authDepts.splice(authDepts.indexOf(dept), 1);
			fn_drawDepts();
		});
		item.append(remove);
		return item;
	}));
	fn_show("#authRow", fn_radio("bgdept")==="S");
}
function fn_selectDept(){
	fn_get("deptSelect").then(function(result) { fn_showPopup("#popupDept", result); });
}
function deptTreeActivate(node) {
	if (node==null || node.key==0) return;
	if (!authDepts.some(function(dept) { return dept.no===String(node.key); })) authDepts.push({no: String(node.key), name: node.title});
	fn_drawDepts();
	fn_modal("#popupDept", false);
}
function fn_selectAuthUsers(){
	fn_get("userMultiSelect").then(function(result) {
		fn_showPopup("#popupUsers", result);
		if (fn_el("#authusers").value) fn_setUsers(fn_el("#authusers").value, fn_el("#authusernms").value);
	});
}
function deptTreeInUsersActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userMultiSelectList", { deptno : node.key }).then(function(result) { fn_html("#userMultiSelectList", result); });
}
function fn_selectUsers(usernos, usernms) {
	fn_val("#authusers", usernos);
	fn_val("#authusernms", usernms);
	fn_modal("#popupUsers", false);
}

function fn_boardGroupNew(){
    fn_val("#bgno", "");
    fn_val("#bgname", "");
	fn_radio("bgused", "Y");
	fn_radio("bgreadonly", "N");
	fn_radio("bgreply", "Y");
	fn_radio("bgnotice", "Y");
	fn_radio("bgdept", "N");
	fn_showAuth();
}

async function fn_boardGroupDelete(value){
    if (selectedNode==null){
    	fn_alert("<s:message code="msg.err.boardDelete"/>");
    	return;
    }
    if (selectedNode.hasChildren()){
    	fn_alert("<s:message code="msg.err.boardDeleteHasChild"/>");
    	return;
    }
    
    if(!await fn_confirm("<s:message code="ask.Delete"/>")) return;
    fn_ajax("adminBoardGroupDelete", { bgno : selectedNode.key }).then(fn_afterDelete);
}

function fn_afterDelete(data){
	fn_alert("<s:message code="msg.boardDelete"/>");
	selectedNode.remove();		
	selectedNode = null;
	fn_boardGroupNew();
}

async function fn_boardGroupSave(){
	if(fn_el("#bgname").value == ""){
		fn_alert("<s:message code="msg.boardInputName"/>");
		return;
	}
	let pid=null;
    if (selectedNode!=null) pid=selectedNode.key;

    if (fn_radio("bgdept")==="S" && !authDepts.length && !fn_el("#authusers").value) {
    	fn_alert(fn_t("조회할 부서나 사용자를 지정해 주세요."));
    	return;
    }
    if (!await fn_confirm("<s:message code="ask.Save"/>")) return;

    fn_ajax("adminBoardGroupSave", { bgno:fn_el("#bgno").value, bgname:fn_el("#bgname").value, bgparent: pid,
    			bgused : fn_radio("bgused"), 
    			bgreadonly : fn_radio("bgreadonly"), 
    			bgreply : fn_radio("bgreply"),
    			bgnotice : fn_radio("bgnotice"),
    			bgdept : fn_radio("bgdept"),
    			authdepts : authDepts.map(function(dept) { return dept.no; }).join(","),
    			authusers : fn_el("#authusers").value}).then(fn_afterSave);
}

function fn_afterSave(data){
	if (selectedNode!==null && selectedNode.key===data.bgno) {
		selectedNode.setTitle(data.bgname);
	} else {
		addNode(data.bgno, data.bgname);
	}
	
	fn_alert("<s:message code="msg.boardSave"/>");
}

function addNode(nodeNo, nodeTitle){
	fn_addTreeNode("#tree", nodeNo, nodeTitle);
}
</script>    
</head>

<body>

    <div id="wrapper">
		<jsp:include page="../../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-copy fa-fw"></i> <s:message code="menu.board"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="row">
            	<div class="col-xl-3">
            	<div class="card">
                    <div class="card-header"><s:message code="board.boardName"/></div>
                    <div style="max-height:400px; overflow:auto;" >
				    	<div id="tree">
						</div>
					</div>
				</div>
            	</div>
                
            	<div class="col-xl-9">
            	<div class="card">
                    <div class="card-header cardHeaderTool">
                    	${t['게시판 정보']}
                    	<button class="btn btn-sm btn-outline-primary" data-onclick="fn_boardGroupNew()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> <s:message code="board.append"/></button>
                    </div>
                    <div class="card-body">
						<input name="bgno" id="bgno" type="hidden" value=""> 
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label"><s:message code="board.groupname"/></label>
			            	<div class="col-xl-9" >
				 				<input name="bgname" id="bgname" type="text" maxlength="100" value="" class="form-control">
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3" ><s:message code="board.used"/></label>
			            	<div class="col-xl-9 checkbox-inline" >
							 	<label><input name="bgused" id="bgused" type="radio" checked="checked" value="Y"><s:message code="board.usedY"/></label>
							 	<label><input name="bgused" id="bgused" type="radio" value="N"><s:message code="board.usedN"/></label>
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3" ><s:message code="board.readonly"/></label>
			            	<div class="col-xl-9 checkbox-inline" >
							 	<label><input name="bgreadonly" id="bgreadonly" type="radio" checked="checked" value="N"><s:message code="board.usedY"/></label>
							 	<label><input name="bgreadonly" id="bgreadonly" type="radio" value="Y"><s:message code="board.usedN"/></label>
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3" ><s:message code="common.btnReply"/></label>
			            	<div class="col-xl-9 checkbox-inline">
							 	<label><input name="bgreply" id="bgreply" type="radio" checked="checked" value="Y"><s:message code="board.usedY"/></label>
							 	<label><input name="bgreply" id="bgreply" type="radio" value="N"><s:message code="board.usedN"/></label>
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3" ><s:message code="common.notice"/></label>
			            	<div class="col-xl-9 checkbox-inline">
							 	<label><input name="bgnotice" id="bgnotice" type="radio" checked="checked" value="Y"><s:message code="board.usedY"/></label>
							 	<label><input name="bgnotice" id="bgnotice" type="radio" value="N"><s:message code="board.usedN"/></label>
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3" >${t['조회 권한']}</label>
			            	<div class="col-xl-9 checkbox-inline">
							 	<label><input name="bgdept" type="radio" checked="checked" value="N" data-onchange="fn_drawDepts()">${t['전체 공개']}</label>
							 	<label><input name="bgdept" type="radio" value="Y" data-onchange="fn_drawDepts()">${t['작성자 부서만']}</label>
							 	<label><input name="bgdept" type="radio" value="S" data-onchange="fn_drawDepts()">${t['지정한 부서와 사용자만']}</label>
			            	</div>
						</div>
						<div id="authRow" style="display:none">
			            <div class="row mb-3">
			            	<label class="col-xl-3" >${t['부서 (하위 부서 포함)']}</label>
			            	<div class="col-xl-9"><span id="authdepts"></span> <button type="button" class="btn btn-sm btn-light" data-onclick="fn_selectDept()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['부서 추가']}</button></div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label" for="authusernms">${t['사용자']}</label>
			            	<div class="col-xl-9 d-flex gap-1"><input type="hidden" id="authusers"><input type="text" class="form-control" id="authusernms" readonly><button type="button" class="btn btn-light text-nowrap" data-onclick="fn_selectAuthUsers()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg> ${t['선택']}</button></div>
						</div>
						</div>

			            <div class="btnBar">
			            	<button class="btn btn-outline-primary" data-onclick="fn_boardGroupDelete()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
			            	<button class="btn btn-primary" data-onclick="fn_boardGroupSave()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
						</div>
				    </div>    
				</div>
            	</div>	
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupDept" class="modal fade" tabindex="-1" role="dialog"></div>
    <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
