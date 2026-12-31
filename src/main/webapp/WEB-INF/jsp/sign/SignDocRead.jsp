<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/sign.css']}" rel="stylesheet" type="text/css">
<script nonce="${cspNonce}">
var docno = "<c:out value="${signDocInfo.docno}"/>";

function fn_sign(){
    fn_modal("#popupUser", true);
}

async function fn_signSave(){
	const result = fn_el("input[name=ssresult]:checked");
	if (!result) return;
	if (/^[2H]$/.test(result.value) && !checkInputValue("#sscomment", fn_t("%s 사유", result.dataset.name))) return;
	if (await fn_confirm(fn_t("%s 처리하시겠습니까?", result.dataset.name))) {
		fn_submit("#dialogForm");
	}	
}

// 사유를 입력받아서 처리
async function fn_postWithReason(url, title, name) {
	const reason = await fn_prompt(fn_t("%s 사유를 입력하세요.", title), "");
	if (reason===null) return;
	if (reason.trim()==="") {
		fn_alert(fn_t("%s 사유를 입력해 주세요.", title));
		return;
	}
	const data = {};
	data[name] = reason;
	fn_postToURL(url, null, data);
}

function fn_commentSave() {
	if (checkInputValue("#comment", fn_t("의견"))) fn_submit("#commentForm");
}
<c:if test="${canChangeLine}">
// 결재선 변경: 아직 처리하지 않은 결재자를 바꾼다
var signDrafterNo = "<c:out value="${signDocInfo.userno}"/>";
function fn_changeLine() {
	fn_get("signPathSelect").then(function(result){
		fn_showPopup("#popupUsers", result);
		fn_setUsers(fn_el("#pendingPath").value);
	});
}
function deptTreeInUsersActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userMultiSelectList", { deptno : node.key }).then(function(result){ fn_html("#userMultiSelectList", result); });
}
function fn_selectUsers(docsignpath) {
	if (!/,[124],[^|]*\|\|/.test(docsignpath)) {
		fn_alert(fn_t("결재자를 지정해 주세요."));
		return;
	}
	fn_postWithReason("signLineSave?" + new URLSearchParams({docno: docno, docsignpath: docsignpath}), fn_t("변경"), "comment");
}
</c:if>
</script>    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['결재문서']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <%@ include file="signBoxes.jspf"%>
            <!-- /.row -->
            <div>
				<div class="card-header readHeader">
                        <c:out value="${signDocInfo.doctitle}"/>
                        <span class="text-muted small"><c:out value="${signDocInfo.dttitle}"/> · ${t['문서번호']} <c:out value="${empty signDocInfo.docnum ? t['미부여'] : signDocInfo.docnum}"/> · <c:out value="${signDocInfo.usernm}"/>(<c:out value="${signDocInfo.deptnm}"/>)</span>
				</div>
				<c:if test="${signDocInfo.deleteflag=='Y'}"><div class="alert alert-danger my-2">${t['삭제된 문서입니다.']}</div></c:if>
				<c:if test="${not empty signDocInfo.orgdocno}">
					<div class="text-muted small my-1">${t['재기안 문서']}
						<c:if test="${signDocInfo.userno==sessionScope.userno or sessionScope.userrole=='A'}">· <a href="signDocRead?docno=<c:out value="${signDocInfo.orgdocno}"/>">${t['원래 문서 보기']}</a></c:if>
					</div>
				</c:if>
				<div class="card readBody">
	                <div class="card-body">
	                	<%@ include file="signFields.jspf"%>
	                	<c:set var="bodyHtml" value="${signDocInfo.doccontents}"/><%@ include file="/WEB-INF/jsp/common/htmlBody.jspf"%>
	                </div>
                </div>
                <c:if test="${not empty fileList}">
                	<div class="my-2"><strong>${t['첨부파일']}</strong>
                		<c:forEach var="file" items="${fileList}">
                			<c:url var="fileUrl" value="fileDownload"><c:param name="filename" value="${file.filename}"/><c:param name="downname" value="${file.realname}"/></c:url>
                			<div><a href="<c:out value="${fileUrl}"/>"><c:out value="${file.filename}"/></a> <c:out value="${file.sizeToString()}"/></div>
                		</c:forEach>
                	</div>
                </c:if>
                <c:if test="${not empty refList}">
                	<div class="my-2">
                		<c:forEach var="ref" items="${refList}"><span class="me-3"><span class="badge text-bg-light"><c:out value="${ref.sstype=='5' ? t['공람'] : t['참조']}"/></span> <c:out value="${ref.usernm}"/> <c:out value="${ref.userpos}"/> (<c:out value="${ref.deptnm}"/>) <span class="text-muted small"><c:out value="${empty ref.signdate ? t['읽지 않음'] : ref.signdate}"/></span></span></c:forEach>
                	</div>
                </c:if>
                <c:if test="${not empty receiveList}">
                	<table class="table table-sm historyTable my-2">
                		<thead><tr><th>${t['수신 부서']}</th><th>${t['상태']}</th><th>${t['처리자']}</th><th>${t['의견']}</th></tr></thead>
                		<tbody>
                			<c:forEach var="receive" items="${receiveList}">
                				<tr>
                					<td><c:out value="${receive.deptnm}"/></td>
                					<td><c:choose><c:when test="${receive.rcstatus=='0'}">${t['결재 완료 후 전달']}</c:when><c:when test="${receive.rcstatus=='1'}">${t['접수 대기']}</c:when><c:when test="${receive.rcstatus=='2'}">${t['접수']}</c:when><c:when test="${receive.rcstatus=='3'}">${t['처리 완료']}</c:when><c:otherwise>${t['반송']}</c:otherwise></c:choose></td>
                					<td><c:out value="${receive.usernm}"/> <span class="text-muted small"><c:out value="${receive.rcdate}"/></span></td>
                					<td><c:out value="${receive.rccomment}"/>
                						<c:if test="${receive.deptno==mydeptno and signDocInfo.deleteflag!='Y'}">
                							<c:if test="${receive.rcstatus=='1'}"><button type="button" class="btn btn-sm btn-primary" data-onclick="fn_postToURL('signReceiveSave?rcstatus=2&docno=<c:out value="${signDocInfo.docno}"/>', '${t['접수']}')">${t['접수']}</button></c:if>
                							<c:if test="${receive.rcstatus=='2'}"><button type="button" class="btn btn-sm btn-primary" data-onclick="fn_postToURL('signReceiveSave?rcstatus=3&docno=<c:out value="${signDocInfo.docno}"/>', '${t['처리 완료']}')">${t['처리 완료']}</button></c:if>
                							<c:if test="${receive.rcstatus=='1' or receive.rcstatus=='2'}"><button type="button" class="btn btn-sm btn-outline-secondary" data-onclick="fn_postWithReason('signReceiveSave?rcstatus=4&docno=<c:out value="${signDocInfo.docno}"/>', '${t['반송']}', 'rccomment')">${t['반송']}</button></c:if>
                						</c:if>
                					</td>
                				</tr>
                			</c:forEach>
                		</tbody>
                	</table>
                </c:if>
                <c:if test="${signerBlocked and signDocInfo.userno==sessionScope.userno}">
                	<div class="alert alert-warning my-2">${t['현재 결재자가 결재할 수 없는 계정입니다. 회수한 뒤 결재경로를 바꿔서 다시 상신해 주세요.']}</div>
                </c:if>
                <c:if test="${signerBlocked and canChangeLine and signDocInfo.userno!=sessionScope.userno}">
                	<div class="alert alert-warning my-2">${t['현재 결재자가 결재할 수 없는 계정입니다. 결재선을 변경해 주세요.']}</div>
                </c:if>
                <c:if test="${not empty turn and turn.userno!=sessionScope.userno}">
                	<div class="alert alert-info my-2"><c:out value="${t.f('%s님의 부재로 대신 결재합니다.', turn.usernm)}"/></div>
                </c:if>
                <div class="btnBar">
                    <c:if test="${signerBlocked and signDocInfo.docstatus==2 and signDocInfo.userno==sessionScope.userno}">
                    	<button class="btn btn-outline-primary" data-onclick="fn_postToURL('signDocCancel?docno=<c:out value="${signDocInfo.docno}"/>', '${t['회수']}')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#undo"/></svg> ${t['회수']}</button>
                    </c:if>
                    <c:if test="${sessionScope.userrole=='A' and signDocInfo.deleteflag!='Y' and not (signDocInfo.userno==sessionScope.userno and signDocInfo.docstatus<=1)}">
                    	<button class="btn btn-outline-danger" data-onclick="fn_postWithReason('signDocDelete?docno=<c:out value="${signDocInfo.docno}"/>', '${t['삭제']}', 'comment')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
                    </c:if>
                    <c:if test="${canChangeLine}">
                    	<button class="btn btn-outline-primary" data-onclick="fn_changeLine()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#route"/></svg> ${t['결재선 변경']}</button>
                    </c:if>
                    <c:if test="${signDocInfo.userno==sessionScope.userno and signDocInfo.docstatus<=1 and signDocInfo.deleteflag!='Y'}" >		
                    	<button class="btn btn-outline-primary" data-onclick="fn_postToURL('signDocDelete?docno=<c:out value="${signDocInfo.docno}"/>', '<s:message code="common.btnDelete"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
                    	<c:if test="${signDocInfo.docstatus==1}">
                    		<button class="btn btn-outline-primary" data-onclick="fn_postToURL('signDocCancel?docno=<c:out value="${signDocInfo.docno}"/>', '${t['회수']}')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#undo"/></svg> ${t['회수']}</button>
                    	</c:if>
                    	<button class="btn btn-outline-primary" data-onclick="fn_openLayer('signDocForm?docno=<c:out value="${signDocInfo.docno}"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="common.btnUpdate"/></button>
                    </c:if>
                    <c:if test="${signDocInfo.userno==sessionScope.userno and (signDocInfo.docstatus==1 or signDocInfo.docstatus==2) and signDocInfo.deleteflag!='Y' and !signerBlocked}">
                    	<button class="btn btn-outline-primary" title="${t['결재할 차례인 사람에게 다시 알립니다']}" data-onclick="fn_postToURL('signRemindSave?docno=<c:out value="${signDocInfo.docno}"/>', '${t['재촉']}')" ><i class="fa fa-bell"></i> ${t['재촉']}</button>
                    </c:if>
                    <c:if test="${copyable}">
                    	<button class="btn btn-outline-primary" data-onclick="fn_openLayer('signDocForm?copyno=<c:out value="${signDocInfo.docno}"/>')" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#copy"/></svg> ${t['재기안']}</button>
                    </c:if>
                    <c:if test="${not empty turn}" >		
                    	<button class="btn btn-primary" data-onclick="fn_sign()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> ${t['결재']}</button>
                    </c:if>
                    <c:if test="${signDocInfo.docstatus!='0'}">
                    	<button class="btn btn-outline-primary" data-onclick="fn_print('signDocPrint?docno=<c:out value="${signDocInfo.docno}"/>')" ><i class="fa fa-print"></i> ${t['인쇄']}</button>
                    </c:if>
                    <c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-title="<c:out value="${signDocInfo.doctitle}"/>" data-onclick="fn_share('signDocRead?docno=<c:out value="${signDocInfo.docno}"/>', this.dataset.title)"><i class="far fa-comments"></i> ${t['대화방에 공유']}</button></c:if>
                    <button class="btn btn-outline-primary" data-onclick="fn_closeLayer()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
            <!-- /.row -->
            
            <!-- /.row -->
            <div class="guStyle2"> 
					<div class="listHead">
						<div class="listHiddenField field60"><s:message code="board.no"/></div>
						<div class="listHiddenField field130">${t['부서']}</div>
						<div class="listHiddenField field100">${t['결재자']}</div>
						<div class="listHiddenField field100">${t['상태']}</div>
						<div class="listHiddenField field130">${t['받은일시']}</div>
						<div class="listHiddenField field130">${t['결재일시']}</div>
						<div class="listTitle">${t['의견']}</div>
					</div>
					
					<c:forEach var="sign" items="${signList}" varStatus="status">
					    <c:if test="${sign.sstype ne '0'}">					
							<div class="listBody">
								<div class="listHiddenField field60 textCenter"><c:out value="${sign.ssstep}"/></div>
								<div class="listHiddenField field130 textCenter"><c:out value="${sign.deptnm}"/></div>
								<div class="listHiddenField field100 textCenter"><c:out value="${sign.usernm}"/> <c:out value="${sign.userpos}"/></div>
								<div class="listHiddenField field100 textCenter"><%@ include file="signBadge.jspf"%></div>
								<div class="listHiddenField field130 textCenter"><c:out value="${sign.receivedate}"/></div>
								<div class="listHiddenField field130 textCenter"><c:out value="${sign.signdate}"/></div>
								<div class="listTitle <c:if test="${empty sign.sscomment}">emptyTitle</c:if>" title="<c:out value="${sign.sscomment}"/>">
									<c:out value="${sign.sscomment}"/>
								</div>
								<div class="showField text-muted small">
									<c:out value="${sign.usernm}"/> <c:out value="${sign.userpos}"/>
									<%@ include file="signBadge.jspf"%>
									<c:out value="${sign.signdate}"/>
								</div>
							</div> 
						</c:if>
					</c:forEach>
            	</div>

            <c:if test="${not empty historyList}">
            	<h5 class="mt-4">${t['처리 이력']}</h5>
            	<table class="table table-sm historyTable">
            		<thead><tr><th>${t['일시']}</th><th>${t['처리']}</th><th>${t['처리자']}</th><th>${t['의견']}</th></tr></thead>
            		<tbody>
            			<c:forEach var="history" items="${historyList}">
            				<tr>
            					<td><c:out value="${history.insertdate}"/></td>
            					<td><c:out value="${t.tr(history.shaction)}"/></td>
            					<td><c:out value="${history.usernm}"/></td>
            					<td><c:out value="${history.shcomment}"/></td>
            				</tr>
            			</c:forEach>
            		</tbody>
            	</table>
            </c:if>
            <c:if test="${signDocInfo.docstatus!='0' and signDocInfo.deleteflag!='Y'}">
            	<form id="commentForm" action="signCommentSave" method="post" class="mb-3">
            		<input type="hidden" name="docno" value="<c:out value="${signDocInfo.docno}"/>">
            		<textarea class="form-control mb-2" id="comment" name="comment" rows="2" maxlength="1000" placeholder="${t['기안자와 결재자에게 의견을 남깁니다.']}"></textarea>
            		<div class="btnBar"><button type="button" class="btn btn-light" data-onclick="fn_commentSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#comment"/></svg> ${t['의견 등록']}</button></div>
            	</form>
            </c:if>
            <input type="hidden" id="pendingPath" value="<c:out value="${pendingPath}"/>">
        </div>
        <!-- /#page-wrapper --> 

    </div>
    <!-- /#wrapper -->
    
	<div id="popupUser" class="modal fade" tabindex="-1" role="dialog" aria-labelledby="myModalLabel" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="myModalLabel">${t['결재']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body" id="myModalBody">
                	<form id="dialogForm" name="dialogForm" role="form" action="signApprovalSave" method="post" >
	            		<input type="hidden" name="docno" value="<c:out value="${signDocInfo.docno}"/>">
	            		<input type="hidden" name="docver" value="<c:out value="${docver}"/>">
			            <!-- /.row -->
			            <div class="row mb-2">
			            	<label class="col-sm-2">${t['결과']}</label>
			            	<div class="col-sm-10 checkbox-inline" >
							 	<label><input name="ssresult" type="radio" checked="checked" value="1" data-name="${t['처리|승인']}"> ${t['처리|승인']}</label>
							 	<c:if test="${turn.arbitrary=='Y'}"><label title="${t['남은 결재자를 생략하고 결재를 끝냅니다.']}"><input name="ssresult" type="radio" value="3" data-name="${t['전결']}"> ${t['전결']}</label></c:if>
							 	<label><input name="ssresult" type="radio" value="2" data-name="${t['처리|반려']}"> ${t['처리|반려']}</label>
							 	<label title="${t['결재 차례는 그대로 두고 기안자에게 사유를 알립니다.']}"><input name="ssresult" type="radio" value="H" data-name="${t['보류']}"> ${t['보류']}</label>
			                </div> 
			            </div> 
			            <div class="row">  
			            	<label class="col-sm-2 col-form-label">${t['의견']}</label>
			            	<div class="col-sm-10" >
			            		<textarea class="form-control" id="sscomment" name="sscomment" rows="4" maxlength="1000"></textarea>
			                </div> 
			            </div> 
	            		<!-- /.row -->
            		</form>
				</div>
                <div class="modal-footer">
                	<button class="btn btn-primary" data-onclick="fn_signSave()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> ${t['등록']}</button>
                	<button type="button" class="btn btn-light" data-bs-dismiss="modal"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
            <!-- /.modal-content --> 
        </div>
        <!-- /.modal-dialog -->		
	</div>
	    
    <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
