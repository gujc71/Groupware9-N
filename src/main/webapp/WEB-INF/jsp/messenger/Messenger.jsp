<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<%-- 메신저. 동작은 js/messenger.js에 있다. 화면 옆에 띄운 창(notify.js)에서도 이 화면을 사용한다 --%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/messenger.css']}" rel="stylesheet">
    <script src="${asset['js/messenger.js']}"></script>
<script nonce="${cspNonce}">
var messenger = null;

fn_ready(function(){
	messenger = gwMessenger(fn_el("#msgRoot").dataset);
	fn_onLeave(messenger.destroy);
	window.addEventListener("pagehide", messenger.destroy, {once: true});
});

// userMultiSelect.jsp에서 호출한다
function deptTreeInUsersActivate(node) {
    if (node==null || node.key==0) return;
    fn_get("userMultiSelectList", { deptno : node.key }).then(function(result){
        fn_html("#userMultiSelectList", result);
    });
}
function fn_selectUsers(usernos) {
	messenger.usersSelected(usernos);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-comments fa-fw"></i> <s:message code="nav.messenger"/></h1>
                </div>
            </div>
            <div id="msgRoot" data-userno="<c:out value="${sessionScope.userno}"/>" data-mrno="<c:out value="${param.mrno}"/>" data-target="<c:out value="${param.userno}"/>"
            	data-share="<c:out value="${param.share}"/>" data-title="<c:out value="${param.title}"/>" data-srctype="<c:out value="${param.srctype}"/>" data-srcno="<c:out value="${param.srcno}"/>"
            	data-project="${ui.on.project ? 'Y' : ''}" data-schedule="${ui.on.schedule ? 'Y' : ''}">
            <div class="msgWrap">
            	<div class="msgRooms">
            		<div class="msgTools">
            			<input class="form-control form-control-sm" id="roomKeyword" maxlength="50" autocomplete="off" placeholder="${t['대화방, 사람 찾기']}" aria-label="${t['대화방, 사람 찾기']}">
            			<button type="button" class="btn btn-sm btn-light" data-act="search" title="${t['대화 검색']}" aria-label="${t['대화 검색']}"><i class="fa fa-magnifying-glass fa-fw"></i></button>
            			<div class="dropdown">
            				<button type="button" class="btn btn-sm btn-primary" data-bs-toggle="dropdown" title="${t['새 대화']}" aria-label="${t['새 대화와 설정']}"><i class="fa fa-plus fa-fw"></i></button>
            				<div class="dropdown-menu dropdown-menu-end">
            					<button type="button" class="dropdown-item" data-act="room"><i class="fa fa-users fa-fw"></i> ${t['새 대화']}</button>
            					<button type="button" class="dropdown-item" data-act="dept"><i class="fa fa-building fa-fw"></i> ${t['우리 부서 대화방']}</button>
            					<button type="button" class="dropdown-item" data-act="self"><i class="fa fa-user fa-fw"></i> ${t['나와의 대화']}</button>
            					<hr class="dropdown-divider">
            					<button type="button" class="dropdown-item" data-act="mark"><i class="fa fa-bookmark fa-fw"></i> ${t['책갈피']}</button>
            					<button type="button" class="dropdown-item" data-act="reserves"><i class="fa fa-clock fa-fw"></i> ${t['예약한 메시지']}</button>
            					<hr class="dropdown-divider">
            					<label class="px-3 d-flex align-items-center gap-2 text-nowrap">${t['내 상태']} <select class="form-select form-select-sm" id="myStatus">
            						<option value="">${t['자동']}</option>
            						<option value="away" <c:if test="${my.status=='away'}">selected</c:if>>${t['자리 비움']}</option>
            						<option value="busy" <c:if test="${my.status=='busy'}">selected</c:if>>${t['방해 금지 (알림 안 받음)']}</option>
            					</select></label>
            				</div>
            			</div>
            		</div>
            		<div class="msgRoomList" id="roomList"></div>
            	</div>
            	<div class="msgRoom msgEmpty" id="msgEmpty">${t['대화방을 선택하거나 새 대화를 시작하세요.']}</div>
            	<div class="msgRoom" id="roomDiv" style="display:none">
            		<div class="msgHead">
            			<button type="button" class="btn btn-sm btn-light msgBack" data-act="back" title="${t['목록']}" aria-label="${t['목록']}"><i class="fa fa-chevron-left fa-fw"></i></button>
            			<span id="roomTitle" class="text-truncate"></span> <span class="small text-muted text-nowrap" id="roomCount"></span> <span class="small text-muted text-nowrap" id="roomState"></span>
            			<button type="button" class="btn btn-sm btn-light ms-auto" data-act="info" title="${t['대화방 정보']}" aria-label="${t['대화방 정보']}"><i class="fa fa-bars fa-fw"></i></button>
            		</div>
            		<div id="msgState" class="msgState small" style="display:none">${t['연결이 끊어져 다시 연결하고 있습니다.']}</div>
            		<div id="msgNotice" class="msgNotice" style="display:none">
            			<button type="button" class="text-truncate" data-act="notice"><i class="fa fa-bullhorn fa-fw"></i> <span></span></button>
            			<button type="button" class="btn-close" data-act="unnotice" title="${t['공지 내리기']}" aria-label="${t['공지 내리기']}"></button>
            		</div>
            		<div class="msgListWrap">
            			<div class="msgList" id="msgList" role="log"></div>
            			<button type="button" class="btn btn-sm btn-light" id="msgNewBtn" data-act="latest" style="display:none"></button>
            		</div>
            		<div id="msgUpload" class="msgCompose" style="display:none"><span class="text-nowrap"></span><div class="progress flex-grow-1"><div class="progress-bar"></div></div><button type="button" class="btn btn-sm btn-light" data-act="cancel">${t['취소']}</button></div>
            		<div id="msgCompose" class="msgCompose" style="display:none"><strong class="text-nowrap"></strong> <span class="text-truncate flex-grow-1 text-muted"></span><button type="button" class="btn-close" data-act="compose" aria-label="${t['취소']}"></button></div>
            		<div id="msgFiles" class="msgFiles" style="display:none"></div>
            		<div id="msgStop" class="msgState small" style="display:none">${t['퇴사했거나 사용이 중지된 사용자입니다. 지난 대화만 볼 수 있습니다.']}</div>
            		<div class="msgInput" id="msgInput">
            			<div class="dropdown-menu msgMentions" id="mentionList"></div>
            			<input type="file" id="uploadfile" multiple style="display:none">
            			<button type="button" class="btn btn-light" data-act="file" title="${t['파일']}" aria-label="${t['파일']}"><i class="fa fa-paperclip fa-fw"></i></button>
            			<textarea class="form-control" id="mmcontents" rows="1" maxlength="2000" placeholder="${t['Enter: 전송, Shift+Enter: 줄바꿈, @: 부르기']}" aria-label="${t['메시지']}"></textarea>
            			<button type="button" class="btn btn-light" data-act="reserve" title="${t['예약 발송']}" aria-label="${t['예약 발송']}"><i class="fa fa-clock fa-fw"></i></button>
            			<button type="button" class="btn btn-primary" data-act="send" title="${t['전송']}" aria-label="${t['전송']}"><i class="fa fa-paper-plane fa-fw"></i></button>
            		</div>
            	</div>
            	<div class="msgDrawer" id="msgDrawer" style="display:none">
            		<div class="msgHead"><strong></strong><button type="button" class="btn-close ms-auto" data-act="close" aria-label="${t['닫기']}"></button></div>
            		<div class="msgDrawerBody"></div>
            	</div>
            </div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
  <div id="msgMenu" class="dropdown-menu position-fixed" tabindex="-1"></div>
  <div id="popupUsers" class="modal fade" tabindex="-1" role="dialog"></div>
  <div id="popupReserve" class="modal fade" tabindex="-1" role="dialog">
	<div class="modal-dialog"><form class="modal-content" id="reserveForm">
		<div class="modal-header"><h4 class="modal-title">${t['예약 발송']}</h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="${t['닫기']}"></button></div>
		<div class="modal-body">
			<input type="hidden" name="rvno"><input type="hidden" name="mrno">
			<p>${t['받는 대화방:']} <strong id="reserveRoom"></strong></p>
			<label class="form-label" for="senddate">${t['보낼 일시']}</label>
			<input type="datetime-local" class="form-control mb-3" id="senddate" name="senddate" required>
			<label class="form-label" for="rvcontents">${t['내용']}</label>
			<textarea class="form-control" id="rvcontents" name="rvcontents" rows="5" maxlength="2000" required></textarea>
		</div>
		<div class="modal-footer"><button class="btn btn-primary"><i class="fa fa-clock fa-fw"></i> ${t['예약']}</button><button type="button" class="btn btn-light" data-bs-dismiss="modal">${t['닫기']}</button></div>
	</form></div>
  </div>
  <div id="popupTask" class="modal fade" tabindex="-1" role="dialog">
	<div class="modal-dialog"><form class="modal-content" id="taskForm">
		<div class="modal-header"><h4 class="modal-title">${t['업무로 등록']}</h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="${t['닫기']}"></button></div>
		<div class="modal-body">
			<input type="hidden" name="ptstatus" value="1"><input type="hidden" name="ptpriority" value="2">
			<label class="form-label" for="taskPrno">${t['프로젝트']}</label><select class="form-select mb-2" id="taskPrno" name="prno" required></select>
			<label class="form-label" for="taskTitle">${t['업무명']}</label><input class="form-control mb-2" id="taskTitle" name="pttitle" maxlength="100" required>
			<div class="row mb-2"><div class="col-6"><label class="form-label" for="taskManager">${t['담당자']}</label><select class="form-select" id="taskManager" name="managerno"></select></div>
			<div class="col-6"><label class="form-label" for="taskDue">${t['마감일']}</label><input type="date" class="form-control" id="taskDue" name="duedate"></div></div>
			<label class="form-label" for="taskContents">${t['내용']}</label><textarea class="form-control" id="taskContents" name="ptcontents" rows="6"></textarea>
		</div>
		<div class="modal-footer"><button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> ${t['등록']}</button><button type="button" class="btn btn-light" data-bs-dismiss="modal">${t['닫기']}</button></div>
	</form></div>
  </div>
</body>

</html>
