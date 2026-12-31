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
function fn_batch(){
	const cnt = fn_els("input[name=doc]:checked").length;
	if (cnt===0) {
		fn_alert(fn_t("승인할 문서를 선택해 주세요."));
		return;
	}
	fn_moveToURLbyForm("form1", "signApprovalBatch", fn_t("선택한 %s건을 승인", cnt));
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
                    <h1 class="page-header"><i class="fa fa-pen-to-square fa-fw"></i> ${t['결재 할(한) 문서']}</h1>
                </div>
            </div>

            <div class="filterBar">
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="sign" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="sign"}'>checked</c:if>> ${t['진행중']}</label>
				 	<label><input name="searchExt1" id="searchExt1" type="radio" value="signed" data-onclick="fn_formSubmit()" <c:if test='${searchVO.searchExt1=="signed"}'>checked</c:if>> ${t['완료']}</label>
                </div>
            
            <!-- /.row -->
            <c:set var="batch" value="${searchVO.searchExt1=='sign'}"/>
            <%@ include file="signListBody.jspf"%>
            <!-- /.row -->
        </div>
        </form>	
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
