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

window.onload = function() {
    ssrepeattypeChange();
    ssalldayChange();
    fn_val("#ssrepeatday", '<c:out value="${scheduleInfo.ssrepeatoption}"/>'.padStart(2, "0"));
}

async function fn_formSubmit(){
	if ( ! checkInputValue("#sstitle", fn_t("일정명"))) return false;
	if ( ! checkInputValue("#ssstartdate", fn_t("시작일"))) return false;
	if ( ! checkInputValue("#ssenddate", fn_t("종료일"))) return false;
	if (fn_el("#ssrepeattype").value!=="1" && ! checkInputValue("#ssrepeatend", fn_t("반복 종료일"))) return false;
	
	const allday = fn_el("#ssallday").checked;
	const start = fn_el("#ssstartdate").value + (allday ? "" : fn_el("#ssstarthour").value + fn_el("#ssstartminute").value);
	const end = fn_el("#ssenddate").value + (allday ? "" : fn_el("#ssendhour").value + fn_el("#ssendminute").value);
	if (start > end) {
		fn_alert(fn_t("종료일시가 시작일시보다 빠릅니다."));
		return;
	}
	const repeat = fn_el("#ssrepeattype").value;
	let option = "";
	if (repeat==="2") {
		option = fn_els(".repeatWeek").filter(function(el) { return el.checked; }).map(function(el) { return el.value; }).join(",");
		if (!option) {
			fn_alert(fn_t("반복할 요일을 선택해 주세요."));
			return;
		}
	} else if (repeat==="3") option = fn_el("#ssrepeatday").value;
	fn_val("#ssrepeatoption", option);
	fn_val("#rsnos", fn_rsnos());
	if (!await fn_confirm(fn_t("저장 하시겠습니까?"))) return;
	
	fn_submit("#form1");
} 

async function fn_delete(){
	if (!await fn_confirm(fn_t("삭제 하시겠습니까?"))) return;
	
	fn_el("#form1").action = "scheduleDelete";
	fn_submit("#form1");
}

function ssalldayChange(){
	fn_show("#ssstarthour, #ssstartminute, #ssendhour, #ssendminute", !fn_el("#ssallday").checked);
}
function ssrepeattypeChange(){
	const type = fn_el("#ssrepeattype").value, start = fn_el("#ssstartdate").value;
	fn_show("#repeatWeeks", type==="2");
	fn_show("#ssrepeatday", type==="3");
	fn_show("#ssrepeatend, #ssrepeatendText", type!=="1");
	if (type==="1") return;
	
	if (fn_el("#ssrepeatend").value==="")	fn_val("#ssrepeatend", fn_el("#ssenddate").value);
	// 요일과 날짜를 고르지 않았으면 시작일을 기준으로 한다
	if (type==="2" && start && !fn_els(".repeatWeek").some(function(el) { return el.checked; })) fn_els(".repeatWeek")[new Date(start + "T00:00").getDay()].checked = true;
	if (type==="3" && start && !fn_el("#ssrepeatday").value) fn_val("#ssrepeatday", start.slice(8));
}

// ---------- 참석자
function fn_userPopup() {
	fn_get("userMultiSelect").then(function(result) {
		fn_showPopup("#popupUsers", result);
		if (fn_el("#attendees").value) fn_setUsers(fn_el("#attendees").value, fn_el("#attendeenms").value);
	});
}
function deptTreeInUsersActivate(node) {
	if (node==null || node.key==0) return;
	fn_get("userMultiSelectList", { deptno : node.key }).then(function(result) { fn_html("#userMultiSelectList", result); });
}
function fn_selectUsers(usernos, usernms) {
	fn_val("#attendees", usernos);
	fn_val("#attendeenms", usernms);
	fn_modal("#popupUsers", false);
	fn_busy();
}
function fn_rsnos() {
	return fn_els(".resource").filter(function(el) { return el.checked; }).map(function(el) { return el.value; }).join(",");
}

// 시작일의 빈 시간. 참석자와 자원을 고르거나 날짜를 바꾸면 다시 표시한다
function fn_busy() {
	const date = fn_el("#ssstartdate").value, box = fn_el("#busyBox");
	fn_show(box, false);
	if (!date || (!fn_el("#attendees").value && !fn_rsnos())) return;
	fn_get("scheduleBusy", {users: fn_el("#attendees").value, rsnos: fn_rsnos(), date: date, ssno: "<c:out value="${empty scheduleInfo.ssno ? scheduleInfo.exceptno : scheduleInfo.ssno}"/>"}).then(function(list) {
		const from = 7 * 60, total = 15 * 60;		// 7시부터 22시까지 표시
		const place = function(el, start, end) {
			start = Math.max(from, start);
			end = Math.min(from + total, end);
			if (end <= start) return false;
			el.style.left = (start - from) / total * 100 + "%";
			el.style.width = (end - start) / total * 100 + "%";
			return true;
		};
		const allday = fn_el("#ssallday").checked, sameday = fn_el("#ssenddate").value===date;
		const start = allday ? 0 : fn_el("#ssstarthour").value * 60 + Number(fn_el("#ssstartminute").value);
		const end = allday || !sameday ? 1440 : fn_el("#ssendhour").value * 60 + Number(fn_el("#ssendminute").value);
		const table = fn_new("<div class='rsvTable'></div>"), busy = [];
		const head = fn_new("<div class='rsvRow rsvHead'><div class='rsvName'></div><div class='rsvLine'></div></div>");
		for (let hour=7; hour<22; hour++) head.lastElementChild.append(fn_new("<span></span>", hour));
		table.append(head);
		list.forEach(function(row) {
			const line = fn_new("<div class='rsvRow'><div class='rsvName'></div><div class='rsvLine busyLine'></div></div>");
			line.firstElementChild.textContent = row.name;
			const mark = fn_new("<div class='busyMark'></div>");
			if (place(mark, start, end)) line.lastElementChild.append(mark);
			row.blocks.forEach(function(block) {
				const item = fn_new("<div class='rsvItem' title='${t['일정 있음']}'></div>");
				if (place(item, block[0], block[1])) line.lastElementChild.append(item);
			});
			if (row.blocks.some(function(block) { return block[0] < end && block[1] > start; })) busy.push(row.name);
			table.append(line);
		});
		fn_el("#busyTable").replaceChildren(table);
		fn_el("#busyText").textContent = busy.length ? fn_t("%s 겹치는 일정: %s", date, busy.join(", ")) : fn_t("%s 모두 비어 있는 시간입니다.", date);
		fn_show(box, true);
	});
}
fn_ready(function() {
	fn_els("#ssstartdate, #ssenddate, #ssstarthour, #ssstartminute, #ssendhour, #ssendminute, #ssallday, .resource").forEach(function(el) { el.addEventListener("change", fn_busy); });
	fn_busy();
});
</script>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper"> 
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-calendar-days fa-fw"></i> ${t['일정관리']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div>
            	<form id="form1" name="form1" role="form" action="scheduleSave" method="post" >
            		<input type="hidden" name="ssno" value="<c:out value="${scheduleInfo.ssno}"/>">
            		<input type="hidden" name="exceptno" value="<c:out value="${scheduleInfo.exceptno}"/>">
            		<input type="hidden" name="exceptdate" value="<c:out value="${scheduleInfo.exceptdate}"/>">
            		<input type="hidden" name="rsnos" id="rsnos">
            		<input type="hidden" name="ssrepeatoption" id="ssrepeatoption">
            		<c:if test="${not empty scheduleInfo.exceptno}"><div class="alert alert-info"><c:out value="${t.f('%s의 일정만 수정합니다. 나머지 반복 일정은 바뀌지 않습니다.', scheduleInfo.exceptdate)}"/></div></c:if>
					<div class="card schForm">
	                    <div class="card-header"><i class="fa fa-pen-to-square fa-fw"></i> ${empty scheduleInfo.ssno ? t['일정 등록'] : t['일정 수정']}</div>
	                    <div class="card-body">
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-heading fa-fw"></i> ${t['일정명']}</label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="sstitle" name="sstitle" maxlength="50" 
	                            	value="<c:out value="${scheduleInfo.sstitle}"/>">
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-tag fa-fw"></i> ${t['구분']}</label>
	                            <div class="col-xl-10 fieldLine">
									<c:forEach var="listview" items="${sstypeList}" varStatus="status">
									<input type="radio" class="btn-check" id="sstype${status.index}" name="sstype" value="<c:out value="${listview.codecd}"/>" <c:if test='${listview.codecd==scheduleInfo.sstype}'>checked</c:if>>
									<label class="schTypeOption schType<c:out value="${listview.codecd}"/>" for="sstype${status.index}"><c:out value="${t[listview.codenm]}"/></label>
		                            </c:forEach>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="far fa-clock fa-fw"></i> ${t['일시']}</label>
	                            <div class="col-xl-10 fieldLine">
	                            	<input class="form-control fieldDate" type="date" id="ssstartdate" name="ssstartdate" value="<c:out value="${scheduleInfo.ssstartdate}"/>">
	                            
		                           	<select id="ssstarthour" name="ssstarthour" class="form-select">
										<c:forEach var="item" begin="0" end="23">
											<c:set var="sshour" value="0${item}"/>
											<c:set var="sshour" value="${fn:substring(sshour, fn:length(sshour)-2, 3)}"/>
			                           		<option value="${sshour}" <c:if test='${sshour==scheduleInfo.ssstarthour}'>selected</c:if>>${sshour}</option>
									 	</c:forEach>
									</select>						 
								 
		                           	<select id="ssstartminute" name="ssstartminute" class="form-select">
										<c:forTokens var="item" items="00,10,20,30,40,50" delims=",">
			                           		<option value="${item}" <c:if test='${item==scheduleInfo.ssstartminute}'>selected</c:if>>${item}</option>
									 	</c:forTokens>
									 	<c:if test="${not empty scheduleInfo.ssstartminute and not fn:endsWith(scheduleInfo.ssstartminute, '0')}"><option selected><c:out value="${scheduleInfo.ssstartminute}"/></option></c:if>
									</select>						
								 
	                            	<span>~</span>
	                            	<input class="form-control fieldDate" type="date" id="ssenddate" name="ssenddate" value="<c:out value="${scheduleInfo.ssenddate}"/>">
	                             
		                           	<select id="ssendhour" name="ssendhour" class="form-select">
										<c:forEach var="item" begin="0" end="24">
											<c:set var="sshour" value="0${item}"/>
											<c:set var="sshour" value="${fn:substring(sshour, fn:length(sshour)-2, 3)}"/>
			                           		<option value="${sshour}" <c:if test='${sshour==scheduleInfo.ssendhour}'>selected</c:if>>${sshour}</option>
									 	</c:forEach>
									</select>						
								 
		                           	<select id="ssendminute" name="ssendminute" class="form-select">
										<c:forTokens var="item" items="00,10,20,30,40,50" delims=",">
			                           		<option value="${item}" <c:if test='${item==scheduleInfo.ssendminute}'>selected</c:if>>${item}</option>
									 	</c:forTokens>
									 	<c:if test="${not empty scheduleInfo.ssendminute and not fn:endsWith(scheduleInfo.ssendminute, '0')}"><option selected><c:out value="${scheduleInfo.ssendminute}"/></option></c:if>
									</select>
									<div class="form-check form-switch ms-2 mb-0">
										<input type="checkbox" class="form-check-input" id="ssallday" name="ssallday" value="Y" data-onchange="ssalldayChange()" <c:if test="${scheduleInfo.ssallday=='Y'}">checked</c:if>>
										<label class="form-check-label" for="ssallday">${t['종일']}</label>
									</div>
								 </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-location-dot fa-fw"></i> ${t['장소']}</label>
	                            <div class="col-xl-10">
	                            	<input type="text" class="form-control" id="ssplace" name="ssplace" maxlength="100" value="<c:out value="${scheduleInfo.ssplace}"/>">
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-users fa-fw"></i> ${t['참석자']}</label>
	                            <div class="col-xl-10">
	                            	<input type="hidden" name="attendees" id="attendees" value="<c:out value="${scheduleInfo.attendees}"/>">
	                            	<div class="input-group">
	                            		<input type="text" class="form-control" id="attendeenms" readonly placeholder="${t['참석자에게 알림을 보내고 참석 여부를 받습니다']}" value="<c:out value="${scheduleInfo.attendeenms}"/>">
	                            		<button type="button" class="btn btn-light" data-onclick="fn_userPopup()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg> ${t['선택']}</button>
	                            	</div>
	                            </div>
	                        </div>
	                        <c:if test="${not empty resourceList}">
	                        <%-- 자원 예약 메뉴를 꺼도 전에 예약한 것이 저장할 때 없어지지 않도록 감추기만 한다 --%>
	                    	<div class="row mb-3" <c:if test="${!ui.on.reserve}">style="display:none"</c:if>>
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-door-open fa-fw"></i> ${t['자원 예약']}</label>
	                            <div class="col-xl-10 fieldLine">
	                            	<c:set var="rsnos" value=",${scheduleInfo.rsnos},"/>
	                            	<c:forEach var="row" items="${resourceList}"><c:set var="key" value=",${row.rsno},"/>
	                            		<label class="me-2" title="<c:out value="${row.rsplace}"/>"><input type="checkbox" class="resource" value="<c:out value="${row.rsno}"/>" <c:if test="${fn:contains(rsnos, key)}">checked</c:if>> <c:out value="${row.rsname}"/></label>
	                            	</c:forEach>
	                            </div>
	                        </div>
	                        </c:if>
	                    	<div class="row mb-3" id="busyBox" style="display:none">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-user-clock fa-fw"></i> ${t['빈 시간']}</label>
	                            <div class="col-xl-10"><div id="busyTable"></div><div class="form-text" id="busyText"></div></div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-repeat fa-fw"></i> ${t['반복']}</label>
	                            <div class="col-xl-10 fieldLine">
		                           	<select id="ssrepeattype" name="ssrepeattype" class="form-select" data-onchange="ssrepeattypeChange()">
		                           		<option value="1" <c:if test='${scheduleInfo.ssrepeattype==1}'>selected</c:if>>${t['반복없음']}</option>
		                           		<option value="4" <c:if test='${scheduleInfo.ssrepeattype==4}'>selected</c:if>>${t['매일반복']}</option>
		                           		<option value="2" <c:if test='${scheduleInfo.ssrepeattype==2}'>selected</c:if>>${t['주간반복']}</option>
		                           		<option value="3" <c:if test='${scheduleInfo.ssrepeattype==3}'>selected</c:if>>${t['월간반복']}</option>
		                           		<option value="5" <c:if test='${scheduleInfo.ssrepeattype==5}'>selected</c:if>>${t['매년반복']}</option>
									</select>						
	                            
		                           	<span id="repeatWeeks" style="display:none">
		                           		<c:forTokens var="item" items="일,월,화,수,목,금,토" delims="," varStatus="status">
		                           			<label class="me-1"><input type="checkbox" class="repeatWeek" value="${status.index}" <c:if test="${scheduleInfo.ssrepeattype=='2' and fn:contains(scheduleInfo.ssrepeatoption, status.index)}">checked</c:if>> ${t['요일|'.concat(item)]}</label>
		                           		</c:forTokens>
		                           	</span>
		                           	<select id="ssrepeatday" class="form-select" style="display:none" aria-label="${t['반복할 날']}">
		                           		<option value="">${t['날짜']}</option>
		                           		<c:forEach var="item" begin="1" end="31"><option value="${item<10 ? '0' : ''}${item}">${t.f('%s일', item)}</option></c:forEach>
									</select>						
	                            
	                            	<input class="form-control fieldDate" type="date" id="ssrepeatend" name="ssrepeatend" value="<c:out value="${scheduleInfo.ssrepeatend}"/>" style="display:none">
	                            	<span id="ssrepeatendText" style="display:none">${t['까지']}</span>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="ssalarm"><i class="far fa-bell fa-fw"></i> ${t['미리 알림']}</label>
	                            <div class="col-xl-10 fieldLine">
		                           	<select id="ssalarm" name="ssalarm" class="form-select">
		                           		<option value="">${t['없음']}</option>
		                           		<c:forTokens var="item" items="0:시작할 때,10:10분 전,30:30분 전,60:1시간 전,1440:1일 전" delims=",">
		                           			<option value="${fn:substringBefore(item, ':')}" <c:if test="${not empty scheduleInfo.ssalarm and scheduleInfo.ssalarm==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option>
		                           		</c:forTokens>
									</select>
	                            </div>
	                        </div>
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-eye fa-fw"></i> ${t['공개 범위']}</label>
	                            <div class="col-xl-10">
									<div class="btn-group">
										<c:forTokens var="item" items="Y:회사,D:부서,N:개인" delims=",">
											<c:set var="scope" value="${fn:substringBefore(item, ':')}"/>
											<input type="radio" class="btn-check" id="ssisopen${scope}" name="ssisopen" value="${scope}" <c:if test="${scope==scheduleInfo.ssisopen}">checked</c:if>>
											<label class="btn btn-outline-secondary" for="ssisopen${scope}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#scope${scope}"/></svg> ${t[fn:substringAfter(item, ':')]}</label>
										</c:forTokens>
									</div>
	                            </div>
	                        </div> 
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label"><i class="fa fa-align-left fa-fw"></i> ${t['내용']}</label>
	                            <div class="col-xl-10">
	                            	<textarea class="form-control" id="sscontents" name="sscontents" rows="6"><c:out value="${scheduleInfo.sscontents}"/></textarea>
	                            </div> 
	                        </div>
	                    </div>
	                </div>
				</form>	
		        <div class="btnBar">
    		        <c:if test='${scheduleInfo.ssno!=null}'>
    	            	<button class="btn btn-outline-danger" data-onclick="fn_delete()" ><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
    	            </c:if>
    		        <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    		        <button class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
		        </div>
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
</body>

</html>
