<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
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
                    <h1 class="page-header"><i class="fa fa-list-check fa-fw"></i> ${t['내 업무']}</h1>
                </div>
            </div>

            <ul class="nav nav-tabs mb-3">
            	<li class="nav-item"><a class="nav-link ${searchVO.mine!='created' ? 'active' : ''}" href="myTaskList">${t['담당 업무']}</a></li>
            	<li class="nav-item"><a class="nav-link ${searchVO.mine=='created' ? 'active' : ''}" href="myTaskList?mine=created">${t['등록한 업무']}</a></li>
            </ul>
            <div class="row">
                <div class="col-xl-12 pageToolbar">
		            <c:set var="searchTypes" scope="request" value=""/>
		            <form role="form" id="form1" name="form1" method="get" class="searchBar">
		            	<input type="hidden" name="mine" value="<c:out value="${searchVO.mine}"/>">
		            	<label class="text-nowrap"><input type="checkbox" name="done" value="Y" <c:if test="${searchVO.done=='Y'}">checked</c:if> data-onchange="fn_submit(this.form)"> ${t['완료 포함']}</label>
		            	<jsp:include page="/WEB-INF/jsp/common/searchBox.jsp"><jsp:param name="placeholder" value="업무명, 프로젝트"/></jsp:include>
		            </form>
				</div>
            </div>
            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listTitle">${t['업무명']}</div>
						<div class="listHiddenField field200">${t['프로젝트']}</div>
						<div class="listHiddenField field100">${t['담당자']}</div>
						<div class="listHiddenField field100">${t['단계']}</div>
						<div class="listHiddenField field100">${t['우선순위']}</div>
						<div class="listHiddenField field100">${t['마감일']}</div>
					</div>
					<c:if test="${empty listview}"><div class="listBody listEmpty">${t['업무가 없습니다.']}</div></c:if>
					<c:forEach var="task" items="${listview}">
						<c:set var="late" value="${not empty task.duedate and task.duedate lt today and task.ptstatus!='4'}"/>
						<c:set var="status" value="${task.ptstatus=='1' ? t['할 일'] : task.ptstatus=='2' ? t['진행 중'] : task.ptstatus=='3' ? t['검토'] : t['완료']}"/>
						<div class="listBody">
							<div class="listTitle" title="<c:out value="${task.pttitle}"/>"><a href="taskRead?ptno=<c:out value="${task.ptno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${task.pttitle}"/></a></div>
							<div class="listHiddenField field200"><a href="projectRead?prno=<c:out value="${task.prno}"/>"><c:out value="${task.prtitle}"/></a></div>
							<div class="listHiddenField field100 textCenter"><c:out value="${task.managernm}"/></div>
							<div class="listHiddenField field100 textCenter">${status}</div>
							<div class="listHiddenField field100 textCenter">${task.ptpriority=='3' ? t['높음'] : task.ptpriority=='1' ? t['낮음'] : t['보통']}</div>
							<div class="listHiddenField field100 textCenter ${late ? 'text-danger' : ''}"><c:out value="${task.duedate}"/></div>
							<div class="showField text-muted small"><c:out value="${task.prtitle}"/> · ${status} <span class="${late ? 'text-danger' : ''}"><c:out value="${task.duedate}"/></span></div>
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
