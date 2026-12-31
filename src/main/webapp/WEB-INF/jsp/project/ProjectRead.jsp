<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
async function fn_projectDelete(){
	if (!await fn_confirm("<s:message code="ask.Delete"/>")) return;
	fn_submit("#deleteForm");
}
function fn_result(result){
	if (result==="OK") fn_refreshPage();
	else fn_alert(result);
}
function fn_taskNew(status){
	document.taskForm.reset();
	fn_val("#ptno", "");
	fn_val("#ptstatus", status);
	fn_modal("#taskModal", true);
}
function fn_taskSave(){
	if ( ! checkInputValue("#pttitle", fn_t("업무명"))) return;
	fn_ajax("taskSave", new URLSearchParams(new FormData(document.taskForm)).toString()).then(fn_result);
}
async function fn_taskMove(ptno, status){
	const wait = fn_el(".taskItem[data-ptno='" + ptno + "']").dataset.wait;
	if (status !== "1" && wait !== "0" && !await fn_confirm(fn_t("끝나지 않은 선행 업무가 있습니다. 그래도 옮기시겠습니까?"))) return;
	fn_ajax("taskMove", {ptno: ptno, ptstatus: status}).then(fn_result);
}
// 업무를 다른 단계로 끌어서 이동
fn_ready(function(){
	let dragItem = null;
	fn_els(".taskItem").forEach(function(item){
		item.addEventListener("dragstart", function(e){
			dragItem = item;
			item.classList.add("dragging");
			e.dataTransfer.effectAllowed = "move";
			e.dataTransfer.setData("text/plain", item.dataset.ptno);
		});
		item.addEventListener("dragend", function(){
			item.classList.remove("dragging");
			fn_els(".taskColumn").forEach(function(column){ column.classList.remove("dragOver"); });
			dragItem = null;
		});
	});
	fn_els(".taskColumn").forEach(function(column){
		const status = column.dataset.status;
		column.addEventListener("dragover", function(e){
			if (!dragItem) return;
			e.preventDefault();
			e.dataTransfer.dropEffect = "move";
			column.classList.toggle("dragOver", status !== dragItem.dataset.status);
		});
		column.addEventListener("dragleave", function(e){
			if (!column.contains(e.relatedTarget)) column.classList.remove("dragOver");
		});
		column.addEventListener("drop", function(e){
			if (!dragItem) return;
			e.preventDefault();
			if (status !== dragItem.dataset.status) fn_taskMove(dragItem.dataset.ptno, status);
		});
	});
});
function fn_view(view){
	["board", "gantt", "milestone", "time"].forEach(function(name){
		fn_el("#" + name + "Tab").classList.toggle("active", view===name);
		fn_show(name==="board" ? ".taskBoard" : "#" + name, view===name);
	});
	if (view==="gantt") fn_gantt("#gantt", fn_els(".taskItem"), fn_els(".milestoneItem"));
	history.replaceState(history.state, "", view==="board" ? location.pathname + location.search : "#" + (view==="gantt" ? "chart" : view));		// 새로고침해도 같은 화면
}
fn_ready(function() {
	const view = {"#chart": "gantt", "#milestone": "milestone", "#time": "time"}[location.hash];
	if (view) fn_view(view);
});
<c:if test="${canEdit}">
// el: 고칠 마일스톤의 행. 없으면 새로 등록
function fn_milestone(el){
	const data = el ? el.closest(".milestoneItem").dataset : {};
	fn_val("#pmno", data.pmno || "");
	fn_val("#pmtitle", data.title || "");
	fn_val("#pmdate", data.date || "");
	fn_el("#pmdone").checked = data.done === "Y";
	fn_modal("#milestoneModal", true);
}
function fn_milestoneSave(){
	if ( ! checkInputValue("#pmtitle", fn_t("마일스톤"))) return;
	if ( ! checkInputValue("#pmdate", fn_t("목표일"))) return;
	fn_ajax("projectMilestoneSave", new URLSearchParams(new FormData(document.milestoneForm)).toString()).then(fn_result);
}
async function fn_milestoneDelete(pmno){
	if (await fn_confirm("<s:message code="ask.Delete"/>")) fn_ajax("projectMilestoneDelete", {pmno: pmno}).then(fn_result);
}
</c:if>
function fn_templateSave(){
	if ( ! checkInputValue("#pltitle", fn_t("템플릿 이름"))) return;
	fn_ajax("projectTemplateSave", new URLSearchParams(new FormData(document.templateForm)).toString()).then(function(){
		fn_modal("#templateModal", false);
		fn_alert(fn_t("템플릿으로 저장했습니다. 프로젝트를 등록할 때 선택할 수 있습니다."));
	});
}
</script>
<script src="${asset['js/gantt.js']}"></script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-diagram-project fa-fw"></i> <c:out value="${projectInfo.prtitle}"/></h1>
                </div>
            </div>

			<div class="card mb-3">
                <div class="card-body">
                	<div class="mb-2">
                		<c:set var="prstatus" value="${projectInfo.prstatus}" scope="request"/><jsp:include page="ProjectStatus.jsp"/>
                		<span class="ms-2"><i class="fa fa-calendar-days fa-fw"></i> <c:out value="${projectInfo.startdate}"/> ~ <c:out value="${projectInfo.enddate}"/></span>
                		<span class="ms-2">${t['등록자']} <c:out value="${projectInfo.usernm}"/></span>
                		<span class="ms-2">${t['완료']} <c:out value="${projectInfo.donecnt}"/> / <c:out value="${projectInfo.taskcnt}"/></span>
                	</div>
                	<div class="mb-2"><i class="fa fa-users fa-fw"></i>
                		<c:forEach var="member" items="${memberList}" varStatus="status"><c:if test="${!status.first}">, </c:if><span title="<c:out value="${member.deptnm}"/>"><c:out value="${member.usernm}"/></span></c:forEach>
                	</div>
                	<div style="white-space: pre-wrap;"><c:out value="${projectInfo.prcontents}"/></div>
                </div>
            </div>
            <div class="btnBar">
	            <c:if test="${canEdit}">
		            <form id="deleteForm" action="projectDelete" method="post"><input type="hidden" name="prno" value="<c:out value="${projectInfo.prno}"/>"></form>
		            <button class="btn btn-outline-primary" data-onclick="fn_projectDelete()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
		            <button class="btn btn-outline-primary" data-onclick="fn_openLayer('projectForm?prno=<c:out value="${projectInfo.prno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="common.btnUpdate"/></button>
	            </c:if>
	            <button type="button" class="btn btn-outline-primary" data-onclick="fn_modal('#templateModal', true)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#copy"/></svg> ${t['템플릿으로 저장']}</button>
	            <c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-title="<c:out value="${projectInfo.prtitle}"/>" data-onclick="fn_share('projectRead?prno=<c:out value="${projectInfo.prno}"/>', this.dataset.title)"><i class="far fa-comments"></i> ${t['대화방에 공유']}</button></c:if>
	            <c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-onclick="fn_openMessenger('srctype=P&srcno=<c:out value="${projectInfo.prno}"/>')"><i class="far fa-comments"></i> ${t['대화방']}</button></c:if>
	            <button class="btn btn-outline-primary" data-onclick="fn_goList('projectList')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg> ${t['목록']}</button>
            </div>

            <ul class="nav nav-tabs mb-3">
            	<li class="nav-item"><a class="nav-link active" href="#" id="boardTab" data-onclick="fn_view('board'); return false">${t['보드']}</a></li>
            	<li class="nav-item"><a class="nav-link" href="#" id="ganttTab" data-onclick="fn_view('gantt'); return false">${t['간트 차트']}</a></li>
            	<li class="nav-item"><a class="nav-link" href="#" id="milestoneTab" data-onclick="fn_view('milestone'); return false">${t['마일스톤']}</a></li>
            	<li class="nav-item"><a class="nav-link" href="#" id="timeTab" data-onclick="fn_view('time'); return false">${t['투입 시간']}</a></li>
            </ul>
            <div id="gantt" class="gantt" style="display:none"></div>
            <div id="milestone" class="card mb-3" style="display:none">
            	<div class="card-body">
            		<c:if test="${canEdit}"><div class="mb-2 text-end"><button type="button" class="btn btn-sm btn-outline-primary" data-onclick="fn_milestone()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['마일스톤 등록']}</button></div></c:if>
            		<c:if test="${empty milestoneList}"><div class="listEmpty">${t['마일스톤이 없습니다.']}</div></c:if>
            		<c:if test="${not empty milestoneList}">
            		<div class="table-responsive"><table class="table table-sm align-middle mb-0">
            			<thead><tr><th>${t['목표일']}</th><th>${t['마일스톤']}</th><th style="width:35%">${t['완료 업무']}</th><th>${t['상태']}</th><c:if test="${canEdit}"><th></th></c:if></tr></thead>
            			<tbody>
            				<c:forEach var="item" items="${milestoneList}">
            				<c:set var="rate" value="${item.taskcnt==0 ? 0 : item.donecnt*100/item.taskcnt}"/>
            				<tr class="milestoneItem" data-pmno="<c:out value="${item.pmno}"/>" data-title="<c:out value="${item.pmtitle}"/>" data-date="<c:out value="${item.pmdate}"/>" data-done="<c:out value="${item.pmdone}"/>">
            					<td class="text-nowrap"><c:out value="${item.pmdate}"/></td>
            					<td><c:out value="${item.pmtitle}"/></td>
            					<td><div class="d-flex align-items-center gap-2"><progress class="flex-grow-1" max="100" value="${rate}"></progress><span class="small text-nowrap">${item.donecnt} / ${item.taskcnt}</span></div></td>
            					<td class="text-nowrap"><c:choose><c:when test="${item.pmdone=='Y'}"><span class="badge text-bg-success">${t['달성']}</span></c:when><c:when test="${item.pmdate lt today}"><span class="badge text-bg-danger">${t['지남']}</span></c:when><c:otherwise><span class="badge text-bg-info">${t['예정']}</span></c:otherwise></c:choose></td>
            					<c:if test="${canEdit}"><td class="text-nowrap text-end">
            						<button type="button" class="btn btn-sm btn-light" title="<s:message code="common.btnUpdate"/>" data-onclick="fn_milestone(this)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg></button>
            						<button type="button" class="btn btn-sm btn-light" title="<s:message code="common.btnDelete"/>" data-onclick="fn_milestoneDelete('<c:out value="${item.pmno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></button></td></c:if>
            				</tr>
            				</c:forEach>
            			</tbody>
            		</table></div>
            		</c:if>
            	</div>
            </div>
            <div id="time" class="row" style="display:none">
            	<div class="col-xl-8"><div class="card mb-3">
            		<div class="card-header">${t['업무별']}</div>
            		<div class="card-body table-responsive"><table class="table table-sm mb-0">
            			<thead><tr><th>${t['업무명']}</th><th>${t['담당자']}</th><th class="text-end">${t['예상 시간']}</th><th class="text-end">${t['투입 시간']}</th></tr></thead>
            			<tbody>
            				<c:forEach var="task" items="${taskList}"><c:if test="${not empty task.planhour or not empty task.usehour}">
            				<tr><td><a href="taskRead?ptno=<c:out value="${task.ptno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${task.pttitle}"/></a></td><td><c:out value="${task.managernm}"/></td>
            					<td class="text-end"><c:out value="${task.planhour}"/></td><td class="text-end ${not empty task.planhour and not empty task.usehour and task.usehour+0 gt task.planhour+0 ? 'text-danger' : ''}"><c:out value="${task.usehour}"/></td></tr>
            				</c:if></c:forEach>
            			</tbody>
            			<tfoot><tr><th colspan="2">${t['합계']}</th><th class="text-end"><c:out value="${planSum}"/></th><th class="text-end"><c:out value="${useSum}"/></th></tr></tfoot>
            		</table></div>
            	</div></div>
            	<div class="col-xl-4"><div class="card mb-3">
            		<div class="card-header">${t['사람별']}</div>
            		<div class="card-body"><table class="table table-sm mb-0">
            			<thead><tr><th>${t['이름']}</th><th class="text-end">${t['투입 시간']}</th></tr></thead>
            			<tbody>
            				<c:if test="${empty timeList}"><tr><td colspan="2" class="text-muted text-center">${t['등록한 시간이 없습니다.']}</td></tr></c:if>
            				<c:forEach var="item" items="${timeList}"><tr><td><c:out value="${item.usernm}"/></td><td class="text-end"><c:out value="${item.tthour}"/></td></tr></c:forEach>
            			</tbody>
            		</table></div>
            	</div></div>
            </div>
            <div class="taskBoard">
            	<c:forTokens var="item" items="1:할 일,2:진행 중,3:검토,4:완료" delims=",">
            		<c:set var="ptstatus" value="${fn:substringBefore(item, ':')}"/>
            		<div class="taskColumn" data-status="${ptstatus}">
            			<h5>${t[fn:substringAfter(item, ':')]}
            				<button class="btn btn-sm btn-light" title="${t['업무 추가']}" data-onclick="fn_taskNew('${ptstatus}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg></button>
            			</h5>
            			<c:forEach var="task" items="${taskList}">
            				<c:if test="${task.ptstatus==ptstatus}">
	            				<div class="taskItem" draggable="true" data-ptno="<c:out value="${task.ptno}"/>" data-title="<c:out value="${task.pttitle}"/>" data-status="<c:out value="${task.ptstatus}"/>"
	            					data-priority="<c:out value="${task.ptpriority}"/>" data-managerno="<c:out value="${task.managerno}"/>" data-startdate="<c:out value="${task.startdate}"/>" data-duedate="<c:out value="${task.duedate}"/>" data-manager="<c:out value="${task.managernm}"/>" data-parent="<c:out value="${task.parentno}"/>" data-prev="<c:out value="${task.prevnos}"/>" data-wait="${task.waitcnt}">
	            					<c:if test="${not empty task.parentno}"><span class="text-muted" title="${t['하위 업무']}">└</span> </c:if><a href="taskRead?ptno=<c:out value="${task.ptno}"/>" draggable="false" data-onclick="return fn_openLayer(this.href)"><c:out value="${task.pttitle}"/></a>
	            					<div class="small text-muted">
	            						<c:choose>
	            							<c:when test="${task.ptpriority=='3'}"><span class="badge text-bg-danger">${t['높음']}</span></c:when>
	            							<c:when test="${task.ptpriority=='1'}"><span class="badge text-bg-secondary">${t['낮음']}</span></c:when>
	            							<c:otherwise><span class="badge text-bg-info">${t['보통']}</span></c:otherwise>
	            						</c:choose>
	            						<c:out value="${empty task.managernm ? t['담당자 없음'] : task.managernm}"/>
	            						<c:if test="${not empty task.duedate}">· ~<c:out value="${task.duedate}"/></c:if>
	            						<c:if test="${not empty task.pmtitle}">· <i class="fa fa-flag"></i> <c:out value="${task.pmtitle}"/></c:if>
	            						<c:if test="${task.waitcnt>0 and task.ptstatus!='4'}">· <span title="${t['끝나지 않은 선행 업무']}"><i class="fa fa-lock"></i> ${task.waitcnt}</span></c:if>
	            						<c:if test="${task.subcnt>0}">· ${t['하위']} ${task.subdonecnt}/${task.subcnt}</c:if>
	            						<c:if test="${task.replycnt>0}">· <i class="far fa-comment"></i> ${task.replycnt}</c:if>
	            						<c:if test="${task.filecnt>0}">· <i class="fa fa-paperclip"></i> ${task.filecnt}</c:if>
	            					</div>
	            				</div>
            				</c:if>
            			</c:forEach>
            		</div>
            	</c:forTokens>
            </div>
            <br/>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->

    <div class="modal fade" id="taskModal" tabindex="-1" role="dialog">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title">${t['업무']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<form id="taskForm" name="taskForm" data-onsubmit="fn_taskSave(); return false">
                		<input type="hidden" name="prno" value="<c:out value="${projectInfo.prno}"/>">
                		<input type="hidden" name="ptno" id="ptno">
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['업무명']}</label>
                            <div class="col-sm-9"><input type="text" class="form-control" id="pttitle" name="pttitle" maxlength="100"></div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['단계']}</label>
                            <div class="col-sm-9">
                            	<select class="form-select" id="ptstatus" name="ptstatus"><option value="1">${t['할 일']}</option><option value="2">${t['진행 중']}</option><option value="3">${t['검토']}</option><option value="4">${t['완료']}</option></select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['담당자']}</label>
                            <div class="col-sm-9">
                            	<select class="form-select" id="managerno" name="managerno">
                            		<option value="">${t['담당자 없음']}</option>
                            		<c:forEach var="member" items="${memberList}"><option value="<c:out value="${member.userno}"/>"><c:out value="${member.usernm}"/></option></c:forEach>
                            	</select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['우선순위']}</label>
                            <div class="col-sm-9">
                            	<select class="form-select" id="ptpriority" name="ptpriority"><option value="3">${t['높음']}</option><option value="2" selected>${t['보통']}</option><option value="1">${t['낮음']}</option></select>
                            </div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['기간']}</label>
                            <div class="col-sm-9 d-flex align-items-center gap-1"><input type="date" class="form-control" name="startdate" aria-label="${t['시작일']}"> ~ <input type="date" class="form-control" id="duedate" name="duedate" aria-label="${t['마감일']}"></div>
                        </div>
                        <c:if test="${not empty milestoneList}">
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="taskPmno">${t['마일스톤']}</label>
                            <div class="col-sm-9"><select class="form-select" id="taskPmno" name="pmno"><option value="">${t['없음']}</option><c:forEach var="item" items="${milestoneList}"><option value="<c:out value="${item.pmno}"/>"><c:out value="${item.pmtitle}"/></option></c:forEach></select></div>
                        </div>
                        </c:if>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="planhour">${t['예상 시간']}</label>
                            <div class="col-sm-9"><input type="number" class="form-control" id="planhour" name="planhour" min="0.25" max="9999" step="0.25"></div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label">${t['설명']}</label>
                            <div class="col-sm-9"><textarea class="form-control" id="ptcontents" name="ptcontents" rows="4" maxlength="5000"></textarea></div>
                        </div>
                	</form>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_taskSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
        </div>
    </div>
    <c:if test="${canEdit}">
    <div class="modal fade" id="milestoneModal" tabindex="-1" role="dialog">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title">${t['마일스톤']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<form id="milestoneForm" name="milestoneForm" data-onsubmit="fn_milestoneSave(); return false">
                		<input type="hidden" name="prno" value="<c:out value="${projectInfo.prno}"/>">
                		<input type="hidden" name="pmno" id="pmno">
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="pmtitle">${t['이름']}</label>
                            <div class="col-sm-9"><input type="text" class="form-control" id="pmtitle" name="pmtitle" maxlength="100"></div>
                        </div>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="pmdate">${t['목표일']}</label>
                            <div class="col-sm-9"><input type="date" class="form-control" id="pmdate" name="pmdate"></div>
                        </div>
                		<label><input type="checkbox" id="pmdone" name="pmdone" value="Y"> ${t['달성']}</label>
                	</form>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_milestoneSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
        </div>
    </div>
    </c:if>
    <div class="modal fade" id="templateModal" tabindex="-1" role="dialog">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title">${t['템플릿으로 저장']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<form id="templateForm" name="templateForm" data-onsubmit="fn_templateSave(); return false">
                		<input type="hidden" name="prno" value="<c:out value="${projectInfo.prno}"/>">
                		<p class="text-muted small">${t['업무, 마일스톤, 선후행 관계와 예상 시간을 저장합니다. 담당자, 댓글, 첨부파일은 저장하지 않습니다.']}</p>
                    	<div class="row mb-3">
                            <label class="col-sm-3 col-form-label" for="pltitle">${t['템플릿 이름']}</label>
                            <div class="col-sm-9"><input type="text" class="form-control" id="pltitle" name="pltitle" maxlength="100" value="<c:out value="${projectInfo.prtitle}"/>"></div>
                        </div>
                		<label><input type="checkbox" name="shareyn" value="Y"> ${t['모든 직원이 사용할 수 있게 공개']}</label>
                	</form>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_templateSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
        </div>
    </div>
</body>

</html>
