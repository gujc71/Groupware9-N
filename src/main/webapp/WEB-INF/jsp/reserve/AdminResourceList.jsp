<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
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
                    <h1 class="page-header"><i class="fa fa-door-open fa-fw"></i> ${t['자원 관리']}</h1>
                </div>
            </div>

            <div class="row"><div class="col-xl-12 pageToolbar"><a class="btn btn-primary" href="adminResourceForm" data-onclick="return fn_openLayer(this.href)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['자원 추가']}</a></div></div>
            <div class="card"><div class="card-body">
				<div class="listHead"><div class="listTitle">${t['이름']}</div><div class="listHiddenField field100">${t['종류']}</div><div class="listHiddenField field200">${t['위치']}</div><div class="listHiddenField field100">${t['수용 인원']}</div><div class="listHiddenField field100">${t['예약 가능']}</div></div>
				<c:if test="${empty listview}"><div class="listBody listEmpty">${t['자원이 없습니다.']}</div></c:if>
				<c:forEach var="row" items="${listview}">
					<div class="listBody">
						<div class="listTitle"><a href="adminResourceForm?rsno=<c:out value="${row.rsno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${row.rsname}"/></a></div>
						<div class="listHiddenField field100 textCenter"><c:out value="${row.rstype=='1' ? t['회의실'] : row.rstype=='2' ? t['차량'] : t['장비']}"/></div>
						<div class="listHiddenField field200 textCenter text-truncate"><c:out value="${row.rsplace}"/></div>
						<div class="listHiddenField field100 textCenter"><c:out value="${row.rscapacity}"/></div>
						<div class="listHiddenField field100 textCenter"><c:out value="${row.useflag=='Y' ? t['예'] : t['아니오']}"/></div>
					</div>
				</c:forEach>
            </div></div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
