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

            <ul class="nav nav-tabs mb-3">
            	<c:forTokens var="item" items=":전체,Y:회사,D:부서,N:개인" delims=",">
            		<c:set var="share" value="${fn:substringBefore(item, ':')}"/>
            		<li class="nav-item"><a class="nav-link <c:if test="${share==searchVO.acshare or (empty share and empty searchVO.acshare)}">active</c:if>" href="contactList?acshare=${share}">${t[fn:substringAfter(item, ':')]}</a></li>
            	</c:forTokens>
            </ul>
            <div class="row">
                <div class="col-xl-12 pageToolbar">
                	<div class="d-flex flex-wrap gap-1">
                		<a class="btn btn-primary" href="contactForm" data-onclick="return fn_openLayer(this.href)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['연락처 추가']}</a>
                		<a class="btn btn-light" href="memberSearch"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#users"/></svg> ${t['직원 검색']}</a>
                	</div>
		            <c:set var="searchTypes" scope="request">acname=이름;accompany=회사;acemail=이메일;acmobile=전화;actags=태그</c:set>
		            <form role="form" id="form1" name="form1" method="get" class="searchBar">
		            	<input type="hidden" name="acshare" value="<c:out value="${searchVO.acshare}"/>">
		            	<c:if test="${not empty tagList}">
		            		<select class="form-select w-auto" name="actag" aria-label="${t['태그']}" data-onchange="fn_submit(this.form)">
		            			<option value="">${t['모든 태그']}</option>
		            			<c:forEach var="tag" items="${tagList}"><option <c:if test="${tag==searchVO.actag}">selected</c:if>><c:out value="${tag}"/></option></c:forEach>
		            		</select>
		            	</c:if>
		            	<jsp:include page="/WEB-INF/jsp/common/searchBox.jsp" />
		            </form>
				</div>
            </div>

            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listTitle">${t['이름']}</div>
						<div class="listHiddenField field130">${t['회사']}</div>
						<div class="listHiddenField field130">${t['휴대전화']}</div>
						<div class="listHiddenField field130">${t['회사 전화']}</div>
						<div class="listHiddenField field200">${t['이메일']}</div>
					</div>
					<c:if test="${empty listview}"><div class="listBody listEmpty">${t['연락처가 없습니다.']}</div></c:if>
					<c:forEach var="row" items="${listview}">
						<div class="listBody">
							<div class="listTitle" title="<c:out value="${row.acname}"/>">
								<a href="contactRead?acno=<c:out value="${row.acno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${row.acname}"/></a>
								<span class="text-muted small"><c:out value="${row.acdept}"/></span>
								<c:forTokens var="tag" items="${row.actags}" delims=","><c:url var="tagUrl" value="contactList"><c:param name="actag" value="${tag}"/></c:url><a class="badge text-bg-light" href="<c:out value="${tagUrl}"/>"><c:out value="${tag}"/></a> </c:forTokens>
							</div>
							<div class="listHiddenField field130 textCenter text-truncate" title="<c:out value="${row.accompany}"/>"><c:out value="${row.accompany}"/></div>
							<div class="listHiddenField field130 textCenter"><c:out value="${row.acmobile}"/></div>
							<div class="listHiddenField field130 textCenter"><c:out value="${row.acphone}"/></div>
							<div class="listHiddenField field200 textCenter text-truncate" title="<c:out value="${row.acemail}"/>"><c:out value="${row.acemail}"/></div>
							<div class="showField text-muted small"><c:out value="${row.accompany}"/> <c:out value="${row.acmobile}"/></div>
						</div>
					</c:forEach>
					<jsp:include page="/WEB-INF/jsp/common/paging.jsp" />
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
