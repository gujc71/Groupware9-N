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
		
		<form role="form" id="form1" name="form1"  method="get">
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> <c:out value="${searchVO.searchExt1=='ref' ? t['참조/공람 문서'] : searchVO.searchExt1=='receive' ? t['수신 문서'] : searchVO.searchExt1=='dept' ? t['부서 문서'] : t['전체 문서']}"/></h1>
                </div>
            </div>

            <!-- /.row -->
            <c:set var="statusFilter" value="${searchVO.searchExt1=='ref' or searchVO.searchExt1=='all'}"/>
            <%@ include file="signListBody.jspf"%>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->
		</form>	

    </div>
    <!-- /#wrapper -->
</body>

</html>
