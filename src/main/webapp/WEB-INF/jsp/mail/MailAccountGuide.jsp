<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
// 메일 쓰기는 별창으로 열지만 안내는 다른 메일 화면처럼 원래 화면에 표시한다
if (fn_isLayer()) fn_finishLayer("receiveMailList", true);
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="far fa-envelope fa-fw"></i> <s:message code="nav.mail"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
             
            <!-- /.row -->
            <div class="text-center py-5">
            	<svg class="icon text-primary mb-3" width="3.5em" height="3.5em" style="width:3.5em;height:3.5em" aria-hidden="true"><use href="css/icons.svg#mail"/></svg>
            	<h2 class="h5 mb-2">${t['연결된 메일 계정이 없습니다']}</h2>
            	<p class="text-muted mb-4">${t['Gmail, 네이버 등 사용 중인 메일 계정을 연결하면']}<br>${t['그룹웨어에서 메일을 읽고 보낼 수 있습니다.']}</p>
            	<a class="btn btn-primary" href="myInfoForm?tab=mail"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['메일 계정 등록']}</a>
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper --> 

    </div>
    <!-- /#wrapper -->
</body>

</html>
