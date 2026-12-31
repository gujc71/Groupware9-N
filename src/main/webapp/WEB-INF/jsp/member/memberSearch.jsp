<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>

<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
fn_ready(function() { fn_userComplete("#searchKeyword", fn_formSubmit); });
function fn_formSubmit(){
	if ( ! checkInputValue("#searchKeyword", "<s:message code="common.keyword"/>")) return false;
	
	fn_submit("#form1");
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-users fa-fw"></i> <s:message code="menu.users"/></h1>
                </div>
            </div>
            
            <!-- /.row -->
            <div>
				<form role="form" id="form1" name="form1" method="get">
					<div class="searchBar">
						<div class="checkbox">
							${t['이름, 부서, 전화번호로 찾을 수 있습니다.']}
	                   	</div>
	                   	<div class="input-group custom-search-form">
                        	<input class="form-control" placeholder="Search..." type="text" id="searchKeyword" name="searchKeyword" 
                                	   value='<c:out value="${searchVO.searchKeyword}"/>' >
                            <button class="btn btn-light" data-onclick="fn_formSubmit()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
                       	</div>
					</div>
				</form>
            </div>
            
            <!-- /.row -->
            <div class="table-responsive">
					 <table class="table table-striped table-bordered table-hover">
						<colgroup>
							<col width='6%' />
							<col width='16%' />
							<col width='18%' />
							<col width='12%' />
							<col width='20%' />
							<col width='28%' />
						</colgroup>
						<thead>
							<tr>
								<th><s:message code="board.no"/></th> 
								<th><s:message code="common.name"/></th>
								<th><s:message code="common.deptName"/></th>
								<th>${t['직위']}</th>
								<th>${t['업무 전화']}</th>
								<th>${t['업무 메일']}</th>
							</tr>
						</thead>
						<tbody>
							<c:forEach var="listview" items="${listview}" varStatus="status">	
								<tr>
									<td><c:out value="${status.index+1}"/></td>
									<td><c:out value="${listview.usernm}"/><c:if test="${ui.on.messenger and listview.userno!=sessionScope.userno}"> <button type="button" class="btn btn-sm btn-light py-0" title="${t['대화']}" aria-label="${t['대화']}" data-onclick="fn_chat('<c:out value="${listview.userno}"/>')"><i class="far fa-comment"></i></button></c:if></td>
									<td><c:out value="${listview.deptnm}"/><c:if test="${not empty listview.subdepts}"> <span class="text-muted small">(${t['겸직']}: <c:out value="${listview.subdepts}"/>)</span></c:if></td>
									<td><c:out value="${listview.userposnm}"/></td>
									<td class="text-nowrap"><a href="tel:<c:out value="${listview.telno}"/>"><c:out value="${listview.telno}"/></a></td>
									<td><c:if test="${not empty listview.workemail}"><c:choose><c:when test="${ui.on.mail}"><a href="mailForm?to=<c:out value="${listview.workemail}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${listview.workemail}"/></a></c:when><c:otherwise><a href="mailto:<c:out value="${listview.workemail}"/>"><c:out value="${listview.workemail}"/></a></c:otherwise></c:choose></c:if></td>
								</tr>
							</c:forEach>
							<c:if test="${empty listview and not empty searchVO.searchKeyword}">
								<tr><td colspan="6" class="text-center text-muted">${t['검색 결과가 없습니다.']}</td></tr>
							</c:if>
						</tbody>
					</table>
					<jsp:include page="/WEB-INF/jsp/common/paging.jsp" />
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
