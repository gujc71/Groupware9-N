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
<script nonce="${cspNonce}">
fn_ready(function() {
	fn_createEditor('brdmemo');
	fn_changeBoard();
	fn_changeNotice();
});
// 공지를 쓸 수 있는 게시판에서만 공지 체크박스 표시
function fn_changeBoard(){
	const board = fn_el("select[name=bgno]"), notice = fn_el("#noticeLabel");
	if (!board || !notice) return;
	const useNotice = board.selectedOptions[0].dataset.notice === "Y";
	fn_show(notice, useNotice);
	if (!useNotice) fn_el("input", notice).checked = false;
	fn_changeNotice();
}
function fn_changeNotice(){
	if (fn_el("#noticePeriod")) fn_show("#noticePeriod", fn_el("#noticeLabel input").checked);
}
function fn_changeOpen(){
	fn_show("#opendate", fn_el("#openLater").checked);
	if (!fn_el("#openLater").checked) fn_val("#opendate", "");
}
// 임시저장: 제목과 게시판만 있으면 저장한다
function fn_tempSubmit(){
	fn_updateEditor("brdmemo");
	const board = fn_el("select[name=bgno]");
	if (board && board.value === "") {
		fn_alert(fn_t("게시판을 선택해 주세요."));
		board.focus();
		return;
	}
	if ( ! checkInputValue("#brdtitle", "<s:message code="board.title"/>")) return;
	fn_val("#brdtemp", "Y");
	fn_submit("#form1");
}
function fn_formSubmit(){
	if (fn_el("#brdtemp").value === "Y") return true;
	fn_updateEditor("brdmemo");
	
	const board = fn_el("select[name=bgno]");
	if (board && board.value === "") {
		fn_alert(fn_t("게시판을 선택해 주세요."));
		board.focus();
		return false;
	}
	if (fn_el("#openLater") && fn_el("#openLater").checked && !fn_el("#opendate").value) {
		fn_alert(fn_t("예약 일시를 입력해 주세요."));
		fn_el("#opendate").focus();
		return false;
	}
	if ( ! checkInputValue("#brdtitle", "<s:message code="board.title"/>")) return false;
	if ( ! checkInputValue("#brdmemo", "<s:message code="board.contents"/>")) return false;
	return true;
} 
</script>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-copy fa-fw"></i> <c:choose><c:when test="${empty boardGroupInfo}"><s:message code="board.new"/></c:when><c:otherwise><c:out value="${boardGroupInfo.bgname}"/></c:otherwise></c:choose></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div>
            	<form id="form1" name="form1" role="form" action="boardSave" method="post" enctype="multipart/form-data" data-onsubmit="return fn_formSubmit()" >
					<div class="card">
	                    <div class="card-body">
	                    	<c:if test="${not empty writableGroupList}">
		                    	<div class="row mb-3">
		                            <label class="col-xl-2 col-form-label" for="bgno"><s:message code="board.boardName"/></label>
		                            <div class="col-xl-10">
		                            	<select class="form-select" id="bgno" name="bgno" data-onchange="fn_changeBoard()">
		                            		<c:if test="${empty bgno}"><option value="">${t['게시판을 선택하세요']}</option></c:if>
		                            		<c:forEach var="bg" items="${writableGroupList}">
		                            			<option value="<c:out value="${bg.bgno}"/>" data-notice="<c:out value="${bg.bgnotice}"/>" <c:if test="${bg.bgno==bgno}">selected</c:if>><c:out value="${bg.bgname}"/></option>
		                            		</c:forEach>
		                            	</select>
		                            </div>
		                        </div>
	                    	</c:if>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><s:message code="board.title"/></label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="brdtitle" name="brdtitle" size="70" maxlength="250" value="<c:out value="${boardInfo.brdtitle}"/>">
	                            	<c:if test="${(not empty writableGroupList or boardGroupInfo.bgnotice=='Y') and (sessionScope.userrole=='A' or sessionScope.userrole=='M')}">
									 	<label id="noticeLabel" class="me-2">
				                        	<input type="checkbox" name="brdnotice" value="Y" data-onchange="fn_changeNotice()" <c:if test="${boardInfo.brdnotice=='Y'}">checked="checked"</c:if>/>
				                        	<s:message code="common.notice"/>
				                        </label>
				                        <span id="noticePeriod" style="display:none"><input type="date" class="form-control d-inline-block w-auto" name="noticestart" aria-label="${t['공지 시작일']}" value="<c:out value="${boardInfo.noticestart}"/>"> ~ <input type="date" class="form-control d-inline-block w-auto" name="noticeend" aria-label="${t['공지 종료일']}" value="<c:out value="${boardInfo.noticeend}"/>"> <span class="small text-muted">${t['비워 두면 계속 공지합니다.']}</span></span>
	                            	</c:if>
	                            	<c:if test="${sessionScope.userrole=='A' or sessionScope.userrole=='M'}">
	                            		<label class="me-2" title="${t['읽어야 하는 사람에게 알리고 확인 현황을 보여 줍니다']}"><input type="checkbox" name="brdmust" value="Y" <c:if test="${not empty boardInfo.brdmust and boardInfo.brdmust!='N'}">checked="checked"</c:if>/> ${t['필독']}</label>
	                            	</c:if>
	                            </div>
	                        </div>
	                        <c:set var="unopened" value="${empty boardInfo.brdno or not empty boardInfo.opendate or boardInfo.temp}"/>
	                        <c:if test="${unopened}">
	                    	<div class="row mb-3">
	                            <label class="col-xl-2" for="openLater">${t['예약 게시']}</label>
	                            <div class="col-xl-10">
	                            	<input type="checkbox" id="openLater" data-onchange="fn_changeOpen()" <c:if test="${not empty boardInfo.opendate}">checked</c:if>>
	                            	<input type="datetime-local" class="form-control d-inline-block w-auto" id="opendate" name="opendate" aria-label="${t['예약 일시']}" value="<c:out value="${boardInfo.opendate}"/>" <c:if test="${empty boardInfo.opendate}">style="display:none"</c:if>>
	                            </div>
	                        </div>
	                        </c:if>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><s:message code="board.contents"/></label>
	                            <div class="col-xl-10">
	                            	<textarea id="brdmemo" class="form-control" name="brdmemo" rows="10" cols="60"><c:out value="${boardInfo.brdmemo}"/></textarea>
	                            </div>
	                        </div>                        
	                    	<div class="row mb-3">
	                            <label class="col-xl-2"><s:message code="board.file"/></label>
	                            <div class="col-xl-10">
	                            	<c:forEach var="listview" items="${listview}" varStatus="status">
										<input type="checkbox" name="fileno" value="<c:out value="${listview.fileno}"/>">	
				            			<c:url var="fileUrl" value="fileDownload"><c:param name="filename" value="${listview.filename}"/><c:param name="downname" value="${listview.realname}"/></c:url><a href="<c:out value="${fileUrl}"/>"> 							 
										<c:out value="${listview.filename}"/></a> <c:out value="${listview.sizeToString()}"/><br/>
									</c:forEach>					
									
									<input type="file" name="uploadfile" multiple="multiple" />
	                            </div>
	                        </div>  
	                    </div>
	                </div>
			        <div class="btnBar">
    			        <c:if test="${empty boardInfo.brdno or boardInfo.temp}"><button type="button" class="btn btn-outline-primary" data-onclick="fn_tempSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#draft"/></svg> ${t['임시저장']}</button></c:if>
    			        <button class="btn btn-primary" data-onclick="fn_val('#brdtemp', 'N')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    			        <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
			        </div>
					<c:if test="${empty writableGroupList}"><input type="hidden" name="bgno" value="<c:out value="${bgno}"/>"></c:if>
					<input type="hidden" name="brdtemp" id="brdtemp" value="N">
					<input type="hidden" name="brdno" value="<c:out value="${boardInfo.brdno}"/>"> 
				</form>	
                
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
