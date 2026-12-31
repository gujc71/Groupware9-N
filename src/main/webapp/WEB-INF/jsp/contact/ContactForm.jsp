<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
function fn_formSubmit(){
	if ( ! checkInputValue("#acname", fn_t("이름"))) return false;
	fn_submit("#form1");
}

function fn_addTag(tag) {
	const el = fn_el("#actags");
	el.value += (el.value.trim() ? ", " : "") + tag;
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-address-book fa-fw"></i> ${t['주소록']}</h1>
                </div>
            </div>

            <form id="form1" name="form1" role="form" action="contactSave" method="post">
            	<input type="hidden" name="acno" value="<c:out value="${contact.acno}"/>">
				<div class="card">
	                <div class="card-body">
	                	<c:forTokens var="item" items="acname:이름:50,accompany:회사:100,acdept:부서/직위:100,acmobile:휴대전화:30,acphone:회사 전화:30,acemail:이메일:100,acaddress:주소:200" delims=",">
	                		<c:set var="cols" value="${fn:split(item, ':')}"/>
	                		<div class="row mb-3">
	                			<label class="col-xl-2 col-form-label" for="${cols[0]}">${t[cols[1]]}</label>
	                			<div class="col-xl-10"><input type="text" class="form-control" id="${cols[0]}" name="${cols[0]}" maxlength="${cols[2]}" value="<c:out value="${contact[cols[0]]}"/>"></div>
	                		</div>
	                	</c:forTokens>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label" for="actags">${t['태그']}</label>
	                		<div class="col-xl-10">
	                			<input type="text" class="form-control" id="actags" name="actags" maxlength="200" value="<c:out value="${contact.actags}"/>" placeholder="${t['거래처, 협력사']}">
	                			<div class="form-text">${t['여러 개는 콤마로 구분합니다.']}
	                				<c:forEach var="tag" items="${tagList}" end="19"><a href="#" data-onclick="fn_addTag(this.textContent); return false"><c:out value="${tag}"/></a> </c:forEach></div>
	                		</div>
	                	</div>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label">${t['공개 범위']}</label>
	                		<div class="col-xl-10">
	                			<div class="btn-group">
	                				<c:forTokens var="item" items="Y:회사,D:부서,N:개인" delims=",">
	                					<c:set var="scope" value="${fn:substringBefore(item, ':')}"/>
	                					<input type="radio" class="btn-check" id="acshare${scope}" name="acshare" value="${scope}" <c:if test="${scope==contact.acshare}">checked</c:if>>
	                					<label class="btn btn-outline-secondary" for="acshare${scope}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#scope${scope}"/></svg> ${t[fn:substringAfter(item, ':')]}</label>
	                				</c:forTokens>
	                			</div>
	                		</div>
	                	</div>
	                	<div class="row mb-3">
	                		<label class="col-xl-2 col-form-label" for="acmemo">${t['메모']}</label>
	                		<div class="col-xl-10"><textarea class="form-control" id="acmemo" name="acmemo" rows="4" maxlength="1000"><c:out value="${contact.acmemo}"/></textarea></div>
	                	</div>
	                </div>
	            </div>
			</form>
		    <div class="btnBar">
    		    <button class="btn btn-primary" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
    		    <button class="btn btn-light" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#cancel"/></svg> <s:message code="common.btnCancel"/></button>
		    </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
