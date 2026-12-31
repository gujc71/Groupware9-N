<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-copy fa-fw"></i> <c:out value="${boardGroupInfo.bgname}"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="row">
                <div class="col-xl-12 pageToolbar">
		            <c:set var="searchTypes" scope="request">brdtitle=<s:message code="board.title"/>;brdmemo=<s:message code="board.contents"/>;usernm=<s:message code="board.writer"/></c:set>
		            <form role="form" id="form1" name="form1" method="get" class="searchBar">
		            	<jsp:include page="../common/searchBox.jsp" />
		            </form>
					<c:if test="${boardGroupInfo.bgreadonly=='N' || sessionScope.userrole=='A' || sessionScope.userrole=='M'}">
			            <c:url var="formUrl" value="boardForm"><c:param name="bgno" value="${searchVO.bgno}"/></c:url>
			            <button type="button" class="btn btn-light btnCreate" title="<s:message code="board.new"/>" data-url="<c:out value="${formUrl}"/>" data-onclick="fn_openLayer(this.dataset.url)">
			            <svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> <s:message code="board.new"/></button>      
			            <a class="btn btn-light" href="boardTempList" title="${t['임시저장한 내 글']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#draft"/></svg> ${t['임시저장']}</a>
			            <a class="btn btn-light" href="boardReserveList" title="${t['게시를 예약한 내 글']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#calendar"/></svg> ${t['예약 글']}</a>
					</c:if>
				</div>
            </div>
            <!-- /.row -->
            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listHiddenField field60"><s:message code="board.no"/></div>
						<div class="listTitle"><s:message code="board.title"/></div>
						<div class="listHiddenField field100"><s:message code="board.writer"/></div>
						<div class="listHiddenField field100"><s:message code="board.date"/></div>
						<div class="listHiddenField field60"><s:message code="board.hitCount"/></div>
						<div class="listHiddenField field60"><s:message code="board.attach"/></div>
					</div>
					
					<c:forEach var="listview" items="${noticeList}" varStatus="status">
						<c:set var="listitem" value="${listview}" scope="request" />	
						<c:set var="listitemNo" value="" />	
						<jsp:include page="BoardListRows.jsp" >
							<jsp:param name="listitemNo" value="${listitemNo}" />
							<jsp:param name="listitem" value="${listitem}" />
						</jsp:include>
					</c:forEach>					
					<c:if test="${listview.size()==0}">
						<div class="listBody listEmpty">${t['게시글이 없습니다.']}</div>
					</c:if>
					<c:forEach var="listview" items="${listview}" varStatus="status">
						<c:set var="listitem" value="${listview}" scope="request" />	
						<c:set var="listitemNo" value="${searchVO.totRow-((searchVO.page-1)*searchVO.displayRowCount + status.index)}" scope="request" />	
						<jsp:include page="BoardListRows.jsp" >
							<jsp:param name="listitemNo" value="${listitemNo}" />
							<jsp:param name="listitem" value="${listitem}" />
						</jsp:include>
					</c:forEach>	
					
					<jsp:include page="../common/paging.jsp" />
            	</div>    
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
