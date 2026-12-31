<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">

function fn_formSubmit(){
	if ( ! checkInputValue("#rememo1", "<s:message code="board.contents"/>")) return;
	
	fn_ajax("boardReplySave", {brdno:fn_el("#brdno").value, rememo: fn_el("#rememo1").value}).then(function(result){
		if (result!=="") {
			fn_val("#rememo1", "");
			fn_el("#replyList").insertAdjacentHTML("beforeend", result);
			fn_alert("<s:message code="msg.boardSave"/>");
		} else{
			fn_alert("<s:message code="msg.err.server"/>");
		}
	});
}

// 필독 확인 현황
function fn_readers(brdno){
	fn_get("boardReaderList", {brdno: brdno}).then(function(result){ fn_showPopup("#popupReaders", result); });
}
function fn_readerSend(brdno){
	fn_ajax("boardReaderSend", {brdno: brdno}).then(function(result){ fn_alert(fn_t("%s명에게 알렸습니다.", result.count)); });
}

async function fn_replyDelete(reno){
	if (!await fn_confirm("<s:message code="ask.Delete"/>")) {
		return;
	}
	fn_ajax("boardReplyDelete", {"reno": reno}).then(function(result){
		if (result=="OK") {
			fn_el("#replyItem"+reno).remove();
			fn_alert("<s:message code="msg.boardDelete"/>");
		} else
		if (result=="Fail") {
			fn_alert("<s:message code="msg.err.delete4reply"/>");
		} else {
			fn_alert("<s:message code="msg.err.delete4error"/>");
		}
	});
}

var updateReno = null, updateRememo = null;
function fn_replyUpdate(reno){
	hideDiv("#replyDialog");
	
	if (updateReno) {
		document.body.append(fn_el("#replyDiv"));
		fn_el("#reply"+updateReno).innerHTML = updateRememo;
	} 
	updateReno   = reno;
	const reply = fn_el("#reply"+reno);
	updateRememo = reply.innerHTML;
	
	fn_val("#reno2", reno);
	fn_val("#rememo2", htmlToText(updateRememo));
	reply.replaceChildren(fn_el("#replyDiv"));
	fn_show("#replyDiv", true);
	fn_el("#rememo2").focus();
} 

function fn_replyUpdateSave(){
	if ( ! checkInputValue("#rememo2", "<s:message code="board.contents"/>")) return;
	
	fn_ajax("boardReplySave", {brdno:fn_el("#brdno").value, reno: updateReno, rememo: fn_el("#rememo2").value}).then(function(result){
		if (result!=="") {
			hideDiv("#replyDiv");
			fn_el("#reply"+updateReno).innerHTML = textToHtml(fn_el("#rememo2").value);
			fn_alert("<s:message code="msg.boardSave"/>");
		} else{
			fn_alert("<s:message code="msg.err.save4error"/>");
		}
		updateReno = updateRememo = null;
	});
} 

function fn_replyUpdateCancel(){
	hideDiv("#replyDiv");
	
	fn_el("#reply"+updateReno).innerHTML = updateRememo;
	updateReno = updateRememo = null;
} 

function hideDiv(id){
	fn_show(id, false);
	document.body.append(fn_el(id));
}

function fn_replyReply(reno){
	fn_show("#replyDialog", true);
	
	if (updateReno) {
		fn_replyUpdateCancel();
	} 
	
	fn_val("#reparent3", reno);
	fn_val("#rememo3", "");
	fn_el("#reply"+reno).append(fn_el("#replyDialog"));
	fn_el("#rememo3").focus();
} 

function fn_replyReplyCancel(){
	hideDiv("#replyDialog");
} 

function fn_replyReplySave(){
	if ( ! checkInputValue("#rememo3", "<s:message code="board.contents"/>")) return;

	fn_ajax("boardReplySave", {brdno:fn_el("#brdno").value, reno: fn_el("#reno3").value, reparent: fn_el("#reparent3").value, rememo: fn_el("#rememo3").value}).then(function(result){
		if (result!=="") {
			const parent = fn_el("#reparent3").value;
			// 부모 댓글 아래의 모든 답글 다음에 표시
			let last = fn_el("#replyItem"+parent);
			const depth = parseInt(last.style.marginLeft);
			while (last.nextElementSibling && parseInt(last.nextElementSibling.style.marginLeft) > depth) last = last.nextElementSibling;
			last.insertAdjacentHTML("afterend", result);
			hideDiv("#replyDialog");
			fn_alert("<s:message code="msg.boardSave"/>");
			fn_val("#rememo3", "");
		} else{
			fn_alert("<s:message code="msg.err.server"/>");
		}
	});
}

function fn_addBoardLike(brdno){
	fn_ajax("boardLikeSave", {brdno: brdno}).then(function(result){
		if (result==="OK") {
			fn_show("#boardLikeBtn", false);
			fn_el("#boardLike").textContent = parseInt(fn_el("#boardLike").textContent)+1;
		}
	});
}

</script>    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-copy fa-fw"></i> <c:out value="${boardGroupInfo.bgname}"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div>
				<c:if test="${!boardInfo.open}"><div class="alert alert-warning">${t['아직 게시하지 않은 글입니다.']} ${t['예약']}: <c:out value="${boardInfo.opendate.replace('T', ' ')}"/></div></c:if>
				<div class="card-header readHeader">
                        <span><c:if test="${boardInfo.brdmust!='N'}"><span class="badge text-bg-danger">${t['필독']}</span> </c:if>
                        	<c:out value="${boardInfo.brdtitle}"/> [ <c:out value="${boardInfo.brdwriter}"/> <c:out value="${boardInfo.brddate}"/>]</span>
                        <span class="text-muted text-nowrap">
                        	<i class="fa fa-eye fa-fw"></i> <c:out value="${boardInfo.brdhit}"/>
                        	<i class="far fa-thumbs-up fa-fw"></i> <span id="boardLike"><c:out value="${boardInfo.brdlike}"/></span>
                        </span>
				</div>
				<div class="card readBody">
                    <div class="card-body">
                        <c:set var="bodyHtml" value="${boardInfo.brdmemo}"/><%@ include file="/WEB-INF/jsp/common/htmlBody.jspf"%>
                    </div>
                    <c:if test="${listview.size()>0}">
		                <div class="card-footer">
		                	<c:forEach var="listview" items="${listview}" varStatus="status">	
		           				<c:url var="fileUrl" value="fileDownload"><c:param name="filename" value="${listview.filename}"/><c:param name="downname" value="${listview.realname}"/></c:url><a href="<c:out value="${fileUrl}"/>"> 							 
								<c:out value="${listview.filename}"/></a> <c:out value="${listview.sizeToString()}"/><br/>
							</c:forEach>
	                     </div>
                    </c:if>
                </div>
                <c:url var="listUrl" value="boardList"><c:param name="bgno" value="${bgno}"/></c:url>
                <div class="btnBar">
    				<c:if test="${boardInfo.brdlikechk == null}" >
    	                <button id="boardLikeBtn" class="btn btn-outline-primary me-auto" data-onclick="fn_addBoardLike(<c:out value="${boardInfo.brdno}"/>)" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#like"/></svg> <s:message code="common.like"/></button>
    				</c:if>
    				<c:if test='${boardInfo.userno==sessionScope.userno}' >
    	                <button class="btn btn-outline-primary" data-onclick="fn_postToURL('boardDelete?bgno=<c:out value="${boardInfo.bgno}"/>&brdno=<c:out value="${boardInfo.brdno}"/>', '<s:message code="common.btnDelete"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
    	                <button class="btn btn-outline-primary" data-onclick="fn_openLayer('boardForm?brdno=<c:out value="${boardInfo.brdno}"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="common.btnUpdate"/></button>
    				</c:if>
                    <c:if test="${boardInfo.brdmust!='N' and boardInfo.open and (sessionScope.userrole=='A' or sessionScope.userno==boardInfo.userno)}"><button class="btn btn-outline-primary" data-onclick="fn_readers('<c:out value="${boardInfo.brdno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg> ${t['확인 현황']}</button></c:if>
                    <c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-title="<c:out value="${boardInfo.brdtitle}"/>" data-onclick="fn_share('boardRead?bgno=<c:out value="${boardInfo.bgno}"/>&brdno=<c:out value="${boardInfo.brdno}"/>', this.dataset.title)"><i class="far fa-comments"></i> ${t['대화방에 공유']}</button></c:if>
                    <button class="btn btn-outline-primary" data-url="<c:out value="${listUrl}"/>" data-onclick="fn_closeLayer(this.dataset.url)" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
							                               
				<input type="hidden" id="brdno" name="brdno" value="<c:out value="${boardInfo.brdno}"/>"> 
				
				<c:if test="${boardGroupInfo.bgreply=='Y'}">
                    <div class="card">
                        <div class="card-body">
	                	<div class="row gy-2">
								<div class="col-md">
									<textarea class="form-control" id="rememo1" name="rememo" maxlength="500" placeholder="<s:message code="msg.inputReply"/>"></textarea>
								</div>
								<div class="col-auto ms-auto">
	                				<button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
								</div>
	                	</div>
                        </div>
                    </div>
						
					<div id="replyList"> 
						<c:forEach var="reply" items="${replyList}" varStatus="status">
							<div class="card replyParent<c:out value="${reply.reparent}"/>" id="replyItem<c:out value="${reply.reno}"/>" style="margin-left: <c:out value="${20*reply.redepth}"/>px;">
			                	<div class="card-body">
			                   		<div class="float-start photoOutline">
										<c:choose>
										    <c:when test="${reply.photo==null}">
												<a href="" class="img-circle">
													<i class="fa fa-user noPhoto"></i>
												</a>
										    </c:when>
										    <c:otherwise>
										    	<img class="img-circle" src="fileDownload?downname=<c:out value="${reply.photo}"/>" title="<c:out value="${reply.rewriter}"/>"/>
										    </c:otherwise>
										</c:choose>
									</div>					
				                   	<div class="photoTitle">
										<div> 
											<c:out value="${reply.rewriter}"/> <c:out value="${reply.redate}"/>
											<c:if test='${reply.userno==sessionScope.userno}' >
												<a href="#" data-onclick="fn_replyDelete('<c:out value="${reply.reno}"/>'); return false" title="<s:message code="common.btnDelete"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></span></a>
												<a href="#" data-onclick="fn_replyUpdate('<c:out value="${reply.reno}"/>'); return false" title="<s:message code="common.btnUpdate"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg></span></a>
											</c:if>
											<a href="#" data-onclick="fn_replyReply('<c:out value="${reply.reno}"/>'); return false" title="<s:message code="common.btnReply"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#comment"/></svg></span></a>
										</div>
										<div id="reply<c:out value="${reply.reno}"/>"><c:out value="${reply.getRememoByHTML()}" escapeXml="false"/></div>
									</div>
								</div>
				            </div>						
						</c:forEach>
					</div>
				</c:if>

				<div id="replyDiv" class="mt-2" style="display:none">
						<input type="hidden" id="brdno2" name="brdno" value="<c:out value="${boardInfo.brdno}"/>"> 
						<input type="hidden" id="reno2" name="reno">
						<div class="row gx-2 gy-2 mx-0">
						<div class="col-md ps-0 pe-0 pe-md-2">
							<textarea class="form-control" id="rememo2" name="rememo2" rows="3" maxlength="500"></textarea>
						</div>
						<div class="col-auto ms-auto pe-0">
               				<button class="btn btn-primary" data-onclick="fn_replyUpdateSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
               				<button class="btn btn-light" data-onclick="fn_replyUpdateCancel()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
						</div>
						</div>
				</div>
				
				<div id="replyDialog" class="mt-2" style="display:none">
						<input type="hidden" id="brdno3" name="brdno" value="<c:out value="${boardInfo.brdno}"/>"> 
						<input type="hidden" id="reno3" name="reno"> 
						<input type="hidden" id="reparent3" name="reparent">
						<div class="row gx-2 gy-2 mx-0">
						<div class="col-md ps-0 pe-0 pe-md-2">
							<textarea class="form-control" id="rememo3" name="rememo3" rows="3" maxlength="500"></textarea>
						</div>
						<div class="col-auto ms-auto pe-0">
               				<button class="btn btn-primary" data-onclick="fn_replyReplySave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
               				<button class="btn btn-light" data-onclick="fn_replyReplyCancel()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
						</div>
						</div>
				</div>								
                
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupReaders" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
