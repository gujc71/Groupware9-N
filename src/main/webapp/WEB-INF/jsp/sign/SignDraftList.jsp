<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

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
		
		<form role="form" id="form1" name="form1"  method="get">
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['결재 받을(은) 문서']}</h1>
                </div>
            </div>

            <div class="filterBar">
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1==""}'>checked</c:if>> ${t['전체']}</label>
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="0" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="0"}'>checked</c:if>> ${t['임시저장']}</label>
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="2" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="2"}'>checked</c:if>> ${t['진행중']}</label>
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="4" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="4"}'>checked</c:if>> ${t['완료']}</label>
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="3" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="3"}'>checked</c:if>> ${t['반려']}</label>
                </div>
            
            <!-- /.row -->
            <%@ include file="signListBody.jspf"%>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->
		</form>	

    </div>
    <!-- /#wrapper -->
</body>

</html>
