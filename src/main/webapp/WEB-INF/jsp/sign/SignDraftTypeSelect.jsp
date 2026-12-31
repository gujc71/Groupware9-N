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
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['기안하기']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="card"> 
            	<div class="card-body">
					<c:if test="${listview.size()==0}">
						<div class="listBody listEmpty"><div>${t['등록된 양식이 없습니다.']}<br/>${t['결재문서양식이 등록되어야 합니다. 관리자에게 연락하세요.']}</div></div>
					</c:if>
					
					<div class="docTypeList">
					<c:forEach var="listview" items="${listview}" varStatus="status">
						<c:url var="link" value="signDocForm">
							<c:param name="dtno" value="${listview.dtno}" />
						</c:url>
					
						<a href="${link}" data-onclick="return fn_openLayer(this.href, true)">
				            <div class="card">
				            	<div class="card-header"><c:out value="${listview.dttitle}"/></div>
				            	<div class="card-body"><img src="images/signDocType.png" alt=""/></div>
							</div>
						</a>
					</c:forEach>
					</div>
						
            	</div>    
            </div>
            <!-- /.row --> 
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
