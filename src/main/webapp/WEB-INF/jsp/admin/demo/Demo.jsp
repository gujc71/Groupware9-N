<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
function fn_post(url, data, msg, waitMsg){
	fn_wait(waitMsg);
	fn_ajax(url, data).then(function(result){
		fn_waitEnd(result==="OK" ? msg : result, result==="OK");
	}, function(){
		fn_waitEnd(fn_t("처리 중 오류가 발생했습니다. 변경된 내용은 없습니다."), false);
	});
}
function fn_wait(waitMsg){
	fn_els("button").forEach(function(button){ button.disabled = true; });
	fn_el("#waitMsg").textContent = waitMsg;
	fn_el("#waitLayer").classList.remove("d-none");
}
// alert는 화면 갱신을 막으므로 대기 표시가 사라진 뒤에 띄운다.
function fn_waitEnd(msg, reload){
	fn_el("#waitLayer").classList.add("d-none");
	fn_els("button").forEach(function(button){ button.disabled = false; });
	setTimeout(function(){
		fn_alert(msg);
		if (reload) location.reload();
	}, 50);
}
async function fn_demoSave(){
	if (!await fn_confirm(fn_t("데모 데이터를 생성하시겠습니까? 기존 데모 데이터는 지우고 다시 만듭니다."))) return;
	fn_post("adminDemoSave", {}, fn_t("데모 데이터를 생성했습니다."), fn_t("데모 데이터를 생성하고 있습니다."));
}
async function fn_demoDelete(){
	if (!await fn_confirm(fn_t("데모 데이터만 삭제하시겠습니까?"))) return;
	fn_post("adminDemoDelete", {}, fn_t("데모 데이터를 삭제했습니다."), fn_t("데모 데이터를 삭제하고 있습니다."));
}
async function fn_deleteAll(){
	if (!await fn_confirm(fn_t("정말 모든 데이터를 삭제하시겠습니까?\n직접 입력한 설정과 본인의 메일을 포함해 모든 데이터가 삭제되며 되돌릴 수 없습니다."))) return;
	fn_post("adminDemoDeleteAll", {}, fn_t("모든 데이터를 삭제했습니다."), fn_t("모든 데이터를 삭제하고 있습니다."));
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-flask fa-fw"></i> ${t['데모 데이터']}</h1>
                </div>
            </div>

            <div class="card mb-3">
            	<div class="card-header">${t['데모 데이터 생성/삭제']}</div>
            	<div class="card-body">
            		<p>${t['현재 데모 직원']}: <strong>${t.f('%s명', demoCount)}</strong></p>
            		<p>${t['다음 데이터를 만듭니다.']}</p>
            		<ul>
            			<li>${t['조직: 부서 5건(회사 &gt; 팀), 직원 20명, 겸직 3건, 인사 이력']}</li>
            			<li>${t['근태·휴가: 지난달 1일부터 오늘까지의 출퇴근 기록, 연차·반차 사용과 연차 조정']}</li>
            			<li>${t['전자결재 10건, 일정 60건과 회의(반복 일정, 참석자, 알림), 자원 4건과 예약']}</li>
            			<li>${t['게시판 1개와 게시글 13건(필독, 공지 기간, 예약 게시), 댓글 5건']}</li>
            			<li>${t['프로젝트 2건(업무 14건, 하위 업무와 댓글, 마일스톤, 선행 업무, 투입 시간)과 템플릿 1건, 대화방 4건, 주소록 8건']}</li>
            		</ul>
            		<p>${t['데모 부서는 "시연기술" 아래에 만들어집니다. 데모 게시판과 자원은 이름을 바꿔도 데모 데이터를 삭제할 때 함께 삭제됩니다. 메일은 메일 서버에서 직접 읽으므로 데모 데이터가 없습니다.']}</p>
            		<p class="text-danger">${t['데모 직원(demo_emp_01 ~ demo_emp_20)의 비밀번호는 아이디와 같습니다. 외부에 공개된 서버에서는 사용 후 삭제하세요.']}</p>
            		<div class="btnBar">
                		<button class="btn btn-outline-primary" data-onclick="fn_demoDelete()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> ${t['데모 데이터만 삭제']}</button>
                		<button class="btn btn-outline-primary" data-onclick="fn_demoSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#database"/></svg> ${t['데모 데이터 생성']}</button>
            		</div>
            	</div>
            </div>

            <div class="card border-danger">
            	<div class="card-header text-danger">${t['모든 데이터 삭제']}</div>
            	<div class="card-body">
            		<p>${t['현재 로그인한 관리자 계정과 소속 부서를 제외한 모든 직원, 부서, 게시글, 결재, 일정, 예약, 근태·휴가, 프로젝트, 대화, 알림, 메일 계정과 임시 저장한 메일, 주소록을 삭제합니다. 관리자 본인의 데이터도 삭제합니다.']} <strong>${t['되돌릴 수 없습니다.']}</strong></p>
            		<p>${t['직접 추가하거나 수정한 공통코드, 게시판, 결재 양식, 공휴일, 예약 자원, 근무 시간도 삭제하고 설치할 때의 기본값으로 되돌립니다. 감사 기록과 화면 설정은 남습니다. 업로드된 파일은 서버의 저장 폴더에서 직접 삭제해야 합니다.']}</p>
                        		<div class="btnBar">
            			<button class="btn btn-danger" data-onclick="fn_deleteAll()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> ${t['모든 데이터 삭제']}</button>
            		</div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->

    <div id="waitLayer" class="d-none d-flex justify-content-center align-items-center position-fixed top-0 start-0 w-100 h-100" style="z-index: 2000; background: rgba(0, 0, 0, .4);">
    	<div class="card shadow text-center p-4" role="status" aria-live="polite">
    		<div class="spinner-border text-primary mx-auto mb-3" style="width: 3rem; height: 3rem;" aria-hidden="true"></div>
    		<strong id="waitMsg"></strong>
    		<span class="text-muted">${t['잠시만 기다려 주세요.']}</span>
    	</div>
    </div>
</body>

</html>
