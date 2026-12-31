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

		<jsp:include page="../../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['결재문서양식']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="row">
                <div class="col-xl-12 pageToolbar">
		            <button type="button" class="btn btn-light btnCreate" title="${t['양식추가']}" data-onclick="fn_openLayer('adminSignDocTypeForm')">
		            <svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> ${t['양식추가']}</button>      
				</div>
            </div>
            <!-- /.row -->
            <div class="card"> 
            	<div class="card-body">
					<div class="listHead">
						<div class="listHiddenField field60"><s:message code="board.no"/></div>
						<div class="listTitle">${t['문서종류명']}</div>
					</div>
					
					<c:if test="${listview.size()==0}">
						<div class="listBody listEmpty">${t['등록된 양식이 없습니다.']}</div>
					</c:if>
					
					<c:forEach var="listview" items="${listview}" varStatus="status">
						<c:url var="link" value="adminSignDocTypeForm">
							<c:param name="dtno" value="${listview.dtno}" />
						</c:url>
					
						<div class="listBody">
							<div class="listHiddenField field60 textCenter"><c:out value="${searchVO.totRow-((searchVO.page-1)*searchVO.displayRowCount + status.index)}"/></div>
							<div class="listTitle" title="<c:out value="${listview.dttitle}"/>">
								<a href="${link}" data-onclick="return fn_openLayer(this.href)"><c:out value="${listview.dttitle}"/></a>
							</div>
						</div>
					</c:forEach>	
					
					<form role="form" id="form1" name="form1"  method="get">
					    <jsp:include page="../../common/paging.jsp" />
				    
					</form>	
            	</div>    
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
