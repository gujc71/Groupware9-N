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
	fn_deptNew();
});
function fn_treeNodeActivate(node) {
	selectedNode = node;
	
    if (selectedNode==null || selectedNode.key==0) return;
    fn_get("adminDeptRead", { deptno : selectedNode.key }).then(fn_showDept);
}

function fn_showDept(data){
    fn_val("#deptno", data.deptno);
    fn_val("#deptnm", data.deptnm);
    fn_val("#deptcd", data.deptcd);
    fn_val("#managerno", data.managerno || "");
    fn_val("#sortno", data.sortno);
    fn_radio("useflag", data.useflag);
}

function fn_deptNew(){
    fn_val("#deptno", "");
    fn_val("#deptnm", "");
    fn_val("#deptcd", "");
    fn_val("#managerno", "");
    fn_val("#sortno", "0");
    fn_radio("useflag", "Y");
}

async function fn_deptDelete(value){
    if (selectedNode==null){
    	fn_alert("<s:message code="msg.err.boardDelete"/>");
    	return;
    }
    if (selectedNode.hasChildren()){
    	fn_alert("<s:message code="msg.err.boardDeleteHasChild"/>");
    	return;
    }
    
    if(!await fn_confirm("<s:message code="ask.Delete"/>")) return;
    fn_ajax("adminDeptDelete", { deptno : selectedNode.key }).then(fn_afterDelete);
}

function fn_afterDelete(data){
	if (data==="HasUser") {
		fn_alert(fn_t("소속 직원이 있는 부서는 삭제할 수 없습니다."));
		return;
	}
	if (data==="HasChild") {
		fn_alert("<s:message code="msg.err.boardDeleteHasChild"/>");
		return;
	}
	fn_alert("<s:message code="msg.boardDelete"/>");
	selectedNode.remove();		
	selectedNode = null;
	fn_deptNew();
}

async function fn_deptSave(){
	if ( ! checkInputValue("#deptnm", "<s:message code="common.deptName"/>")) return;

	let pid=null;
    if (selectedNode!=null) pid=selectedNode.key;

    if (!await fn_confirm("<s:message code="ask.Save"/>")) return;

    fn_ajax("adminDeptSave", { deptno:fn_el("#deptno").value, deptnm:fn_el("#deptnm").value, parentno: pid,
    			deptcd:fn_el("#deptcd").value, managerno:fn_el("#managerno").value, sortno:fn_el("#sortno").value,
    			useflag:fn_radio("useflag")}).then(fn_afterSave);
}

function fn_afterSave(data){
	if (data==="BadCode" || data==="UsedCode") {
		fn_alert(data==="BadCode" ? fn_t("부서 코드는 영문, 숫자, 하이픈만 입력할 수 있습니다.") : fn_t("이미 사용 중인 부서 코드입니다."));
		return;
	}
	if (selectedNode!==null && selectedNode.key===data.deptno) {
		selectedNode.setTitle(data.deptnm);
	} else {
		addNode(data.deptno, data.deptnm);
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
                    <h1 class="page-header"><i class="fa fa-sitemap fa-fw"></i> <s:message code="menu.dept"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="row">
            	<div class="col-xl-3">
            	<div class="card">
                    <div class="card-header"><s:message code="common.deptList"/></div>
                    <div style="max-height:400px; overflow:auto;" >
				    	<div id="tree">
						</div>
					</div>
				</div>
            	</div>
                 
            	<div class="col-xl-9">
            	<div class="card">
                    <div class="card-header cardHeaderTool">
                    	${t['부서 정보']}
                    	<button class="btn btn-sm btn-outline-primary" data-onclick="fn_deptNew()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> <s:message code="board.append"/></button>
                    </div>
                    <div class="card-body">
						<input name="deptno" id="deptno" type="hidden" value=""> 
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label"><s:message code="common.deptName"/></label>
			            	<div class="col-xl-9" >
				 				<input name="deptnm" id="deptnm" type="text" maxlength="20" value="" class="form-control fieldMax">
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label">${t['부서 코드']}</label>
			            	<div class="col-xl-9" >
				 				<input name="deptcd" id="deptcd" type="text" maxlength="20" class="form-control fieldMax" placeholder="${t['영문, 숫자, 하이픈']}">
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label">${t['부서장']}</label>
			            	<div class="col-xl-9" >
				 				<select name="managerno" id="managerno" class="form-select fieldMax">
				 					<option value="">${t['지정 안함']}</option>
				 					<c:forEach var="user" items="${userList}">
				 						<option value="<c:out value="${user.userno}"/>"><c:out value="${user.usernm}"/> (<c:out value="${user.deptnm}"/>)</option>
				 					</c:forEach>
				 				</select>
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3 col-form-label">${t['정렬 순서']}</label>
			            	<div class="col-xl-9" >
				 				<input name="sortno" id="sortno" style="max-width: 120px;" type="number" value="0" class="form-control">
			            	</div>
						</div>
			            <div class="row mb-3">
			            	<label class="col-xl-3"><s:message code="board.used"/></label>
			            	<div class="col-xl-9 checkbox-inline" >
							 	<label><input name="useflag" type="radio" checked="checked" value="Y"><s:message code="board.usedY"/></label>
							 	<label><input name="useflag" type="radio" value="N"><s:message code="board.usedN"/></label>
			            	</div>
						</div>

			            <div class="btnBar">
			            	<button class="btn btn-outline-primary" data-onclick="fn_deptDelete()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
			            	<button class="btn btn-primary" data-onclick="fn_deptSave()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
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
</body>

</html>
