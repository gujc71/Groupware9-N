<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>

<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script src="${asset['js/schedule.js']}"></script>
<script nonce="${cspNonce}">

fn_ready(function(){
	fn_tab("${tab=='mail' and !ui.on.mail ? 'info' : tab}");
	<c:if test="${save eq 'OK'}">
		fn_alert(fn_t("저장되었습니다."));
	</c:if>
	
    fn_el("#photofile").addEventListener("change", function(){
    	readImage(this);
    });
});

function fn_tab(tab) {
	fn_els(".myTab").forEach(function(el) { fn_show(el, el.id === "tab_" + tab); });
	fn_els("[data-tab]").forEach(function(el) { el.classList.toggle("active", el.dataset.tab === tab); });
	fn_show("#configBtn", tab === "alert" || tab === "view");
}

// 알림, 화면·일정 탭을 함께 저장한다. 언어를 바꾸면 메뉴가 달라지므로 fn_go가 전체 화면을 다시 불러온다
function fn_configSave() {
	const tab = fn_el("[data-tab].active").dataset.tab;
	fn_ajax("myConfigSave", new FormData(fn_el("#configForm"))).then(function(result) {
		if (result === "OK") fn_go("myInfoForm?save=OK&tab=" + tab);
		else fn_alert(result);
	});
}

function readImage(input) {
    if (input.files && input.files[0]) {
        const reader = new FileReader();
        reader.onload = function (e) {
            fn_el("#previewImg").src = e.target.result;
        }
        reader.readAsDataURL(input.files[0]);
    }
}
function fn_formSubmit(){
	if ( ! checkInputValue("#usernm", "<s:message code="common.name"/>")) return false;
	
	fn_submit("#form1");
} 

function fn_changePassword() {
	fn_val("#oldpw, #userpw, #userpw2", "");
	fn_modal("#myModal", true);
}
function fn_changePasswordSave() {
	if ( ! checkInputValue("#oldpw", fn_t("현재 비밀번호"))) return false;
	if ( ! checkInputValue("#userpw", "<s:message code="common.password"/>")) return false;
	if ( ! checkInputValue("#userpw2", "<s:message code="common.passwordRe"/>")) return false;
	if ( fn_el("#userpw").value !== fn_el("#userpw2").value){
		fn_alert("<s:message code="msg.err.noMatchPW"/>");
		return false;
	}
	
	fn_ajax("myPasswordSave", {oldpw:fn_el("#oldpw").value, userpw:fn_el("#userpw").value}).then(function(result){
		if (result==="OK") {
			fn_alert("<s:message code="msg.changeComplete"/>");
			fn_modal("#myModal", false);
		} else if (result==="WrongPW") {
			fn_alert(fn_t("현재 비밀번호가 맞지 않습니다."));
			fn_val("#oldpw", "");
			fn_el("#oldpw").focus();
		} else {
			fn_alert(result);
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
                    <h1 class="page-header"><i class="fa fa-user fa-fw"></i> <s:message code="menu.profile"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <ul class="nav nav-tabs mb-3">
            	<c:forTokens var="item" items="info:기본 정보,security:보안,alert:알림,view:화면·일정" delims=",">
            		<li class="nav-item"><a class="nav-link" href="#" data-tab="${fn:substringBefore(item, ':')}" data-onclick="fn_tab(this.dataset.tab); return false">${t[fn:substringAfter(item, ':')]}</a></li>
            	</c:forTokens>
            	<c:if test="${ui.on.mail}"><li class="nav-item"><a class="nav-link" href="#" data-tab="mail" data-onclick="fn_tab(this.dataset.tab); return false"><s:message code="nav.mailAccount"/></a></li></c:if>
            </ul>
            <div class="myTab" id="tab_info" style="display:none">
            <div class="row">
            	<div class="col-xl-7">
					<form id="form1" name="form1" role="form" action="myInfoSave" method="post" enctype="multipart/form-data"  >
                   		<div class="row mb-3">
                           <label class="col-xl-3 col-form-label"><s:message code="common.id"/></label>
                           <div class="col-xl-5">
                           		<input type="text" class="form-control" id="userid" name="userid" 
                           			maxlength="20" readonly="readonly" value="<c:out value="${userInfo.userid}"/>">
                           </div>
                       	</div>
                   		<div class="row mb-3">
                           <label class="col-xl-3 col-form-label"><s:message code="common.name"/></label>
                           <div class="col-xl-8">
                           	<input type="text" class="form-control" id="usernm" name="usernm" maxlength="20" value="<c:out value="${userInfo.usernm}"/>">
                           </div>
                       	</div>
                   		<div class="row mb-3">
                           <label class="col-xl-3 col-form-label">${t['연락처']}</label>
                           <div class="col-xl-8">
                           	<input type="text" class="form-control" id="phone" name="phone" maxlength="30" value="<c:out value="${userInfo.phone}"/>">
                           	<div class="form-text">${t['다른 직원에게는 공개되지 않습니다.']}</div>
                           </div>
                       	</div>
                   		<div class="row mb-3">
                           <label class="col-xl-3 col-form-label" for="telno">${t['업무 전화']}</label>
                           <div class="col-xl-8">
                           	<input type="text" class="form-control" id="telno" name="telno" maxlength="30" value="<c:out value="${userInfo.telno}"/>">
                           	<div class="form-text">${t['직원 조회에 표시됩니다.']}</div>
                           </div>
                       	</div>
                   		<div class="row mb-3">
                           <label class="col-xl-3 col-form-label" for="workemail">${t['업무 메일']}</label>
                           <div class="col-xl-8">
                           	<input type="text" class="form-control" id="workemail" name="workemail" maxlength="100" value="<c:out value="${userInfo.workemail}"/>">
                           </div>
                       	</div>
                   		<div class="row mb-3">
                           <div class="col-xl-3"><label><s:message code="common.photo"/></label></div>
                           <div class="col-xl-3">
                           	<img id="previewImg" class="photoPreview" alt="" data-fallback="images/noPhoto.svg" src="<c:choose><c:when test="${empty userInfo.photo}">images/noPhoto.svg</c:when><c:otherwise>fileDownload?downname=<c:out value="${userInfo.photo}"/></c:otherwise></c:choose>">
                           </div>
                           <div class="col-xl-5">
							<input type="file" name="photofile" id="photofile" accept='image/*'/>
                           </div>
                       	</div>  
					</form>
				</div>	  
				            
            </div>
            <div class="btnBar">
                <button type="button" class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            </div>
            </div>

            <div class="myTab" id="tab_security" style="display:none">
            	<div class="row mb-3">
            		<div class="col-xl-2 col-form-label">${t['비밀번호']}</div>
            		<div class="col-xl-10"><button type="button" class="btn btn-light" data-onclick="fn_changePassword()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#key"/></svg> <s:message code="common.changePassword"/></button></div>
            	</div>
            </div>

            <form id="configForm" data-onsubmit="fn_configSave(); return false">
            <div class="myTab" id="tab_alert" style="display:none">
            	<div class="row mb-3">
            		<div class="col-xl-2 col-form-label">${t['화면 알림']}</div>
            		<div class="col-xl-10">
            			<c:forEach var="menu" items="${alertMenus}">
            				<c:if test="${ui.on[menu]}">
            				<div class="form-check form-switch">
            					<input class="form-check-input" type="checkbox" role="switch" id="alert_${menu}" name="alertOn" value="${menu}" <c:if test="${!my.mutes.contains(menu)}">checked</c:if>>
            					<label class="form-check-label" for="alert_${menu}"><c:choose>
            						<c:when test="${menu=='board'}">${t['게시판 (댓글, 필독)']}</c:when>
            						<c:when test="${menu=='project'}">${t['프로젝트 업무']}</c:when>
            						<c:otherwise><s:message code="nav.${menu}"/></c:otherwise>
            					</c:choose></label>
            				</div>
            				</c:if>
            			</c:forEach>
            			<div class="form-text">${t['끄면 새 알림이 와도 화면과 PC에 띄우지 않습니다. 알림 목록과 메뉴의 숫자에는 계속 표시됩니다.']}</div>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<div class="col-xl-2 col-form-label">${t['PC 알림']}</div>
            		<div class="col-xl-10">
            			<button type="button" class="btn btn-light" data-onclick="fn_togglePcAlert()"><i class="fa fa-desktop fa-fw"></i> <s:message code="nav.pcAlert"/></button>
            			<div class="form-text">${t['다른 창을 보고 있거나 그룹웨어를 닫았을 때 표시합니다. 이 브라우저에만 바로 적용됩니다. 휴대폰에서는 홈 화면에 추가한 뒤 켜 주세요.']}</div>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="dndfrom">${t['방해 금지 시간']}</label>
            		<div class="col-xl-10">
            			<div class="fieldLine d-flex align-items-center gap-2"><select class="form-select w-auto" id="dndfrom" name="dndfrom"><option value="">${t['사용 안 함']}</option><c:forEach var="h" begin="0" end="23"><c:set var="hh" value="${h < 10 ? '0' : ''}${h}"/><option value="${hh}" <c:if test="${my.dndfrom==hh}">selected</c:if>>${t.f('%s시', hh)}</option></c:forEach></select> ~ <select class="form-select w-auto" name="dndto" aria-label="${t['끝']}"><option value="">${t['사용 안 함']}</option><c:forEach var="h" begin="0" end="23"><c:set var="hh" value="${h < 10 ? '0' : ''}${h}"/><option value="${hh}" <c:if test="${my.dndto==hh}">selected</c:if>>${t.f('%s시', hh)}</option></c:forEach></select></div>
            			<div class="form-text">${t['이 시간에는 알림을 띄우지 않고 숫자만 표시합니다. 22시 ~ 07시처럼 자정을 넘길 수 있습니다.']}</div>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="offwork">${t['근무 시간 외 알림']}</label>
            		<div class="col-xl-10">
            			<select class="form-select w-auto" id="offwork" name="offwork"><option value="">${t['받음']}</option><option value="Y" <c:if test="${my.offwork=='Y'}">selected</c:if>>${t['받지 않음']}</option></select>
            			<div class="form-text">${t['받지 않으면 회사의 근무 시간이 아닐 때와 휴일에 알림을 띄우지 않습니다.']}</div>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="preview">${t['알림 내용']}</label>
            		<div class="col-xl-10">
            			<select class="form-select w-auto" id="preview" name="preview"><option value="">${t['표시']}</option><option value="N" <c:if test="${my.preview=='N'}">selected</c:if>>${t['감춤']}</option></select>
            			<div class="form-text">${t['감추면 새 메시지가 왔다는 것만 표시합니다. 화면을 함께 보거나 공용 PC를 쓸 때 사용하세요.']}</div>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="sound">${t['알림 소리']}</label>
            		<div class="col-xl-10">
            			<select class="form-select w-auto" id="sound" name="sound"><option value="">${t['끔']}</option><option value="Y" <c:if test="${my.sound=='Y'}">selected</c:if>>${t['켬']}</option></select>
            		</div>
            	</div>
            </div>

            <div class="myTab" id="tab_view" style="display:none">
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="home">${t['로그인 후 첫 화면']}</label>
            		<div class="col-xl-10 fieldLine">
            			<select class="form-select" id="home" name="home">
            				<option value="">${t['대시보드']}</option>
            				<c:forTokens var="item" items="sign:signApprovalList:nav.signApproval,mail:receiveMailList:nav.mailReceive,schedule:scheduleList:nav.schedule,board:boardList:board.boardName,project:myTaskList:nav.myTask,attend:attendList:nav.attendMy,messenger:messenger:nav.messenger" delims=",">
            					<c:set var="home" value="${fn:split(item, ':')}"/>
            					<c:if test="${ui.on[home[0]]}"><option value="${home[1]}" <c:if test="${my.home==home[1]}">selected</c:if>><s:message code="${home[2]}"/></option></c:if>
            				</c:forTokens>
            			</select>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="rows">${t['목록 줄 수']}</label>
            		<div class="col-xl-10 fieldLine">
            			<select class="form-select" id="rows" name="rows">
            				<option value="">${t['화면별 기본값']}</option>
            				<c:forTokens var="item" items="10,20,30,50" delims=","><option value="${item}" <c:if test="${not empty my.rows and my.rows==item}">selected</c:if>>${t.f('%s줄', item)}</option></c:forTokens>
            			</select>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="lang">${t['언어']}</label>
            		<div class="col-xl-10 fieldLine">
            			<select class="form-select" id="lang" name="lang">
            				<c:forTokens var="item" items="ko:한국어,en:English" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${lang==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens>
            			</select>
            		</div>
            	</div>
            	<c:if test="${ui.on.schedule}">
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="view">${t['일정 기본 보기']}</label>
            		<div class="col-xl-10 fieldLine">
            			<select class="form-select" id="view" name="view">
            				<c:forTokens var="item" items="month:보기|월,week:보기|주,day:보기|일" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${my.view==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens>
            			</select>
            			<select class="form-select" id="scope" name="scope" aria-label="${t['일정 기본 범위']}">
            				<c:forTokens var="item" items=":전체,Y:회사,D:부서,N:개인" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${my.scope==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens>
            			</select>
            		</div>
            	</div>
            	<div class="row mb-3">
            		<label class="col-xl-2 col-form-label" for="alarm">${t['새 일정의 미리 알림']}</label>
            		<div class="col-xl-10 fieldLine">
            			<select class="form-select" id="alarm" name="alarm">
            				<option value="">${t['없음']}</option>
            				<c:forTokens var="item" items="0:시작할 때,10:10분 전,30:30분 전,60:1시간 전,1440:1일 전" delims=","><option value="${fn:substringBefore(item, ':')}" <c:if test="${not empty my.alarm and my.alarm==fn:substringBefore(item, ':')}">selected</c:if>>${t[fn:substringAfter(item, ':')]}</option></c:forTokens>
            			</select>
            		</div>
            	</div>
            	</c:if>
            	<c:if test="${ui.on.sign or ui.on.schedule}">
            	<div class="row mb-3">
            		<div class="col-xl-2 col-form-label">${t['다른 화면의 설정']}</div>
            		<div class="col-xl-10 fieldLine">
            			<c:if test="${ui.on.sign}"><a class="btn btn-light" href="signAbsenceList"><i class="fa fa-user-clock fa-fw"></i> ${t['결재 부재 설정']}</a></c:if>
            			<c:if test="${ui.on.schedule}"><button type="button" class="btn btn-light" data-onclick="fn_ical()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['외부 캘린더']}</button></c:if>
            		</div>
            	</div>
            	</c:if>
            </div>

            <div class="btnBar" id="configBtn" style="display:none">
                <button type="submit" class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            </div>
            </form>
            <c:if test="${ui.on.mail}"><%@ include file="/WEB-INF/jsp/mail/mailAccountTab.jspf"%></c:if>
            <div id="popupIcal" class="modal fade" tabindex="-1"></div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    
    <div id="myModal" style="display: none;" class="modal fade" role="dialog" tabindex="-1" aria-labelledby="mySmallModalLabel">
    	<div class="modal-dialog modal-sm" role="document"> 
    		<div class="modal-content"> 
    			<div class="modal-header"> 
    				<h4 class="modal-title" id="mySmallModalLabel"><s:message code="common.changePassword"/></h4> 
    				<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
    			</div> 
    			<div class="modal-body">
                   	<div class="row mb-3">
                    	<div class="col-12"><label for="oldpw">${t['현재 비밀번호']}</label></div>
                        <div class="col-12">
                        	<input type="password" class="form-control" id="oldpw" name="oldpw" maxlength="72">
                        </div>
                    </div>
                   	<div class="row mb-3">
                    	<div class="col-12"><label><s:message code="common.password"/></label><div class="form-text">${t['8자 이상, 영문자와 숫자를 모두 포함해 주세요.']}</div></div>
                        <div class="col-12">
                        	<input type="password" class="form-control" id="userpw" name="userpw" maxlength="72">
                        </div>
                    </div>    			 
                   	<div class="row mb-3">
                    	<div class="col-12"><label><s:message code="common.passwordRe"/></label></div>
                        <div class="col-12">
                        	<input type="password" class="form-control" id="userpw2" name="userpw2" maxlength="72">
                        </div>
                    </div>    			 
    			</div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_changePasswordSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal" id="close"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>    			 
    		</div> 
    	</div> 
    </div>
</body>

</html>
