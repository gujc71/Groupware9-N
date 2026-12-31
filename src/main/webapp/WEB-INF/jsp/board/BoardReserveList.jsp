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
                    <h1 class="page-header"><i class="far fa-copy fa-fw"></i> ${t['예약 글']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listTitle"><s:message code="board.title"/></div>
						<div class="listHiddenField field130"><s:message code="board.locate"/></div>
						<div class="listHiddenField field130">${t['예약 일시']}</div>
						<div class="listHiddenField field130">${t['저장한 일시']}</div>
					</div>
					<c:if test="${empty listview}"><div class="listBody listEmpty">${t['예약한 글이 없습니다.']}</div></c:if>
					<c:forEach var="item" items="${listview}">
						<div class="listBody">
							<div class="listTitle"><a href="boardRead?brdno=<c:out value="${item.brdno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${item.brdtitle}"/></a></div>
							<div class="listHiddenField field130"><c:out value="${item.bgname}"/></div>
							<div class="listHiddenField field130 textCenter"><c:out value="${item.opendate}"/></div>
							<div class="listHiddenField field130 textCenter"><c:out value="${item.brddate}"/></div>
							<div class="showField text-muted small"><c:out value="${item.bgname}"/> · ${t['예약']} <c:out value="${item.opendate}"/></div>
						</div>
					</c:forEach>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
