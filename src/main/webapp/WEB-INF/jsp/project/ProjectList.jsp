<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
function fn_formSubmit(){
	fn_submit(document.form1);	
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-diagram-project fa-fw"></i> ${t['프로젝트']}</h1>
                </div>
            </div>
			<form role="form" id="form1" name="form1" method="get" action="projectList">
            <div class="row">
                <div class="col-xl-12 pageToolbar">
		            <div class="searchBar"><jsp:include page="../common/searchBox.jsp"><jsp:param name="placeholder" value="프로젝트명 검색"/></jsp:include></div>
		            <button type="button" class="btn btn-light btnCreate" title="${t['프로젝트 등록']}" data-onclick="fn_openLayer('projectForm')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> ${t['프로젝트 등록']}</button>
		            <a class="btn btn-light" href="projectTemplateList"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#copy"/></svg> ${t['템플릿']}</a>
				</div>
            </div>

            <div class="card">
            	<div class="card-body">
            		<div class="mb-3">
            			<c:forTokens var="item" items=":전체,1:기획,2:진행 중,3:보류,4:완료" delims=",">
            				<label class="me-2"><input type="radio" name="searchType" value="${fn:substringBefore(item, ':')}" data-onclick="fn_formSubmit()"
            					<c:if test="${fn:substringBefore(item, ':')==searchVO.searchType}">checked</c:if>> ${t[fn:substringAfter(item, ':')]}</label>
            			</c:forTokens>
            			<c:if test="${sessionScope.userrole=='A'}">
            				<label class="ms-md-3"><input type="checkbox" name="searchExt1" value="all" data-onclick="fn_formSubmit()" <c:if test="${searchVO.searchExt1=='all'}">checked</c:if>> ${t['참여하지 않은 프로젝트 포함']}</label>
            			</c:if>
            		</div>
					<div class="listHead">
						<div class="listTitle">${t['프로젝트명']}</div>
						<div class="listHiddenField field100">${t['상태']}</div>
						<div class="listHiddenField field130">${t['기간']}</div>
						<div class="listHiddenField field60">${t['인원']}</div>
						<div class="listHiddenField field100">${t['완료 업무']}</div>
						<div class="listHiddenField field100">${t['등록자']}</div>
					</div>
					<c:if test="${listview.size()==0}">
						<div class="listBody listEmpty">${t['참여 중인 프로젝트가 없습니다.']}</div>
					</c:if>
					<c:forEach var="project" items="${listview}">
						<div class="listBody">
							<div class="listTitle" title="<c:out value="${project.prtitle}"/>">
								<a href="projectRead?prno=<c:out value="${project.prno}"/>"><c:out value="${project.prtitle}"/></a>
							</div>
							<div class="listHiddenField field100 textCenter"><c:set var="prstatus" value="${project.prstatus}" scope="request"/><jsp:include page="ProjectStatus.jsp"/></div>
							<div class="listHiddenField field130 textCenter small"><c:out value="${project.startdate}"/> ~<br/><c:out value="${project.enddate}"/></div>
							<div class="listHiddenField field60 textCenter"><c:out value="${project.membercnt}"/></div>
							<div class="listHiddenField field100 textCenter"><c:out value="${project.donecnt}"/> / <c:out value="${project.taskcnt}"/></div>
							<div class="listHiddenField field100 textCenter"><c:out value="${project.usernm}"/></div>
							<div class="showField text-muted small"><jsp:include page="ProjectStatus.jsp"/> <c:out value="${project.usernm}"/></div>
						</div>
					</c:forEach>
				    <jsp:include page="../common/paging.jsp" />
            	</div>
            </div>
			</form>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
