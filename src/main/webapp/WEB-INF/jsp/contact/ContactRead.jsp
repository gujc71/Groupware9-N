<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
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

            <div class="card">
            	<div class="card-body">
            		<div class="schViewHead"><h2><c:out value="${contact.acname}"/></h2><c:forTokens var="tag" items="${contact.actags}" delims=","><span class="badge text-bg-light"><c:out value="${tag}"/></span></c:forTokens></div>
            		<dl class="scheduleInfo">
            			<dt>${t['회사']}</dt><dd><c:out value="${empty contact.accompany ? '-' : contact.accompany}"/> <c:out value="${contact.acdept}"/></dd>
            			<dt>${t['휴대전화']}</dt><dd><a href="tel:<c:out value="${contact.acmobile}"/>"><c:out value="${contact.acmobile}"/></a></dd>
            			<dt>${t['회사 전화']}</dt><dd><a href="tel:<c:out value="${contact.acphone}"/>"><c:out value="${contact.acphone}"/></a></dd>
            			<dt>${t['이메일']}</dt><dd><c:if test="${not empty contact.acemail}"><c:url var="mailUrl" value="mailForm"><c:param name="to" value="${contact.acemail}"/></c:url><c:choose><c:when test="${ui.on.mail}"><a href="<c:out value="${mailUrl}"/>" data-onclick="return fn_openLayer(this.href)" title="${t['메일 쓰기']}"><c:out value="${contact.acemail}"/></a></c:when><c:otherwise><a href="mailto:<c:out value="${contact.acemail}"/>"><c:out value="${contact.acemail}"/></a></c:otherwise></c:choose></c:if></dd>
            			<dt>${t['주소']}</dt><dd><c:out value="${empty contact.acaddress ? '-' : contact.acaddress}"/></dd>
            			<dt>${t['공개 범위']}</dt><dd><c:out value="${contact.acshare=='Y' ? t['회사'] : contact.acshare=='D' ? t['부서'] : t['개인']}"/></dd>
            			<dt>${t['등록']}</dt><dd><c:out value="${contact.usernm}"/> <c:out value="${contact.updatedate}"/></dd>
            		</dl>
            		<div class="schContents"><c:out value="${contact.acmemo}"/></div>
            	</div>
            </div>
            <div class="btnBar">
		        <c:if test="${canEdit}">
		        	<button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('contactDelete?acno=<c:out value="${contact.acno}"/>', '${t['삭제']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> <s:message code="common.btnDelete"/></button>
		        	<button type="button" class="btn btn-outline-primary" data-onclick="fn_openLayer('contactForm?acno=<c:out value="${contact.acno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="common.btnUpdate"/></button>
		        </c:if>
		        <button type="button" class="btn btn-outline-primary" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
