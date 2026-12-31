<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
// 자주 쓰는 메일 서버의 주소와 포트
function fn_preset(value) {
	if (!value) return;
	fn_val("#emiimap", "imap." + value);
	fn_val("#emiimapport", "993");
	fn_val("#emismtp", "smtp." + value);
	fn_val("#emismtpport", "465");
}

async function fn_formSubmit(){
	if (!await fn_confirm(fn_t("저장 하시겠습니까?"))) return;
	if ( ! checkInputValue("#emiimap", fn_t("IMAP 서버주소"))) return false;
	if ( ! checkInputValue("#emiimapport", fn_t("IMAP 서버 포트"))) return false;
	if ( ! checkInputValue("#emismtp", fn_t("SMTP 서버주소"))) return false;
	if ( ! checkInputValue("#emismtpport", fn_t("SMTP 서버 포트"))) return false;
	if ( ! checkInputValue("#emiuser", fn_t("계정 정보"))) return false;
	<c:if test="${mailAccountInfo.emino==null}">if ( ! checkInputValue("#emipw", fn_t("비밀번호"))) return false;</c:if>
	
	fn_submit("#form1");
} 

async function fn_delete(){
	if (!await fn_confirm(fn_t("삭제 하시겠습니까?"))) return;
	fn_el("#form1").action = "mailAccountDelete";
	fn_submit("#form1");
}
</script> 
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-envelope fa-fw"></i> ${t['메일 계정 설정']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
             
            <!-- /.row -->
            <div>
            	<form id="form1" name="form1" role="form" action="mailAccountSave" method="post" >
            		<input type="hidden" name="emino" value="<c:out value="${mailAccountInfo.emino}"/>">
					<div class="card">
	                    <div class="card-body">
	                    	<div class="row mb-3">
	                    		<div class="col-xl-12">${t['연동할 메일 서버의 정보를 입력하세요. 메일은 그룹웨어에 저장하지 않고 메일 서버에서 직접 읽습니다. 여기에서 읽거나 옮기거나 삭제하면 메일 서버에도 반영됩니다.']}
	                    			<div class="form-text">${t['Gmail은 2단계 인증을 켠 뒤 만든 앱 비밀번호를 입력해야 합니다. 네이버 등은 메일 환경설정에서 IMAP 사용을 켜야 합니다. Microsoft 365는 비밀번호로 접속할 수 없어서 사용할 수 없습니다.']}</div></div>
	                            
	                        </div>  
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="preset">${t['메일 서비스']}</label>
	                            <div class="col-xl-4">
	                            	<select id="preset" class="form-select" data-onchange="fn_preset(this.value)">
	                            		<option value="">${t['직접 입력']}</option>
	                            		<option value="gmail.com">Gmail, Google Workspace</option>
	                            		<option value="worksmobile.com">${t['네이버웍스']}</option>
	                            		<option value="naver.com">${t['네이버']}</option>
	                            	</select>
	                            </div>
	                        </div> 
	                    	<div class="row mb-3"> 
	                            <label class="col-xl-2 col-form-label">${t['IMAP 서버주소']}</label>
	                            <div class="col-xl-4">
	                            	<input type="text" class="form-control" id="emiimap" name="emiimap" maxlength="100"  value="<c:out value="${mailAccountInfo.emiimap}"/>">
	                            </div>
	                            <label class="col-xl-2 col-form-label">${t['포트']}</label>
	                            <div class="col-xl-4">
	                            	<input type="text" class="form-control" id="emiimapport" name="emiimapport" maxlength="5" value="<c:out value="${mailAccountInfo.emiimapport}"/>">
	                            </div>
	                        </div> 
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['SMTP 서버주소']}</label>
	                            <div class="col-xl-4">
	                            	<input type="text" class="form-control" id="emismtp" name="emismtp" maxlength="100" value="<c:out value="${mailAccountInfo.emismtp}"/>">
	                            </div>
	                            <label class="col-xl-2 col-form-label">${t['포트']}</label>
	                            <div class="col-xl-4">
	                            	<input type="text" class="form-control" id="emismtpport" name="emismtpport" maxlength="5"  value="<c:out value="${mailAccountInfo.emismtpport}"/>">
	                            </div>
	                        </div> 
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['계정']}</label>
	                            <div class="col-xl-4">
	                            	<input type="text" class="form-control" id="emiuser" name="emiuser" maxlength="100" value="<c:out value="${mailAccountInfo.emiuser}"/>">
	                            </div>
	                        </div> 
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label">${t['비밀번호']}</label>
	                            <div class="col-xl-4">
	                            	<input type="password" class="form-control" id="emipw" name="emipw" maxlength="100" autocomplete="new-password">
	                            	<c:if test="${mailAccountInfo.emino!=null}"><div class="form-text">${t['바꾸지 않으면 비워 두세요. 서버나 계정을 바꾸면 다시 입력해야 합니다.']}</div></c:if>
	                            </div>
	                        </div> 
	                    	<div class="row mb-3">
	                            <label class="col-xl-2 col-form-label" for="emisign">${t['서명']}</label>
	                            <div class="col-xl-10">
	                            	<textarea class="form-control" id="emisign" name="emisign" rows="4" maxlength="1000" placeholder="${t['메일을 쓸 때 본문 아래에 넣습니다.']}"><c:out value="${mailAccountInfo.emisign}"/></textarea>
	                            </div>
	                        </div> 
	                    </div>
	                </div>
				</form>	
		        <div class="btnBar">
    		        <c:if test="${mailAccountInfo.emino!=null}">
    		        	<button class="btn btn-outline-primary" data-onclick="fn_delete()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
    		        </c:if>
    		        <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    		        <button type="button" class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
		        </div>
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
