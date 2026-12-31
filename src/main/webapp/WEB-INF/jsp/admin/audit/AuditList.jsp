<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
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
		<jsp:include page="../../common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-shield-halved fa-fw"></i> ${t['감사 기록']}</h1>
            <form id="form1" name="form1" method="get" action="adminAuditList">
	            <div class="card">
	            	<div class="card-body">
	            		<div class="d-flex flex-wrap gap-2 mb-3">
	            			<input type="date" class="form-control w-auto" name="fromdate" value="<c:out value="${searchVO.fromdate}"/>" aria-label="${t['시작일']}">
	            			<input type="date" class="form-control w-auto" name="todate" value="<c:out value="${searchVO.todate}"/>" aria-label="${t['종료일']}">
	            			<select class="form-select w-auto" name="searchExt1" aria-label="${t['종류']}">
	            				<option value="">${t['전체']}</option>
	            				<c:forEach var="type" items="${fn:split('로그인,로그인 실패,비밀번호 변경,2단계 인증,다운로드,메시지 열람,관리', ',')}">
	            					<option value="<c:out value="${type}"/>" <c:if test="${searchVO.searchExt1==type}">selected</c:if>><c:out value="${t[type]}"/></option>
	            				</c:forEach>
	            			</select>
	            			<input class="form-control w-auto" name="searchKeyword" maxlength="50" placeholder="${t['이름, 내용, IP']}" value="<c:out value="${searchVO.searchKeyword}"/>">
	            			<button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg> ${t['조회']}</button>
	            		</div>
	            		<div class="table-responsive">
	            			<table class="table table-sm table-hover leftHead">
	            				<thead><tr><th>${t['일시']}</th><th>${t['사용자']}</th><th>${t['종류']}</th><th>${t['내용']}</th><th>IP</th></tr></thead>
	            				<tbody>
	            					<c:forEach var="item" items="${listview}">
	            						<tr>
	            							<td class="text-nowrap"><c:out value="${item.insertdate}"/></td>
	            							<td class="text-nowrap"><c:out value="${item.usernm}"/></td>
	            							<td class="text-nowrap"><c:out value="${t[item.autype]}"/></td>
	            							<td class="text-break"><c:out value="${item.aucontents}"/></td>
	            							<td class="text-nowrap"><c:out value="${item.auip}"/></td>
	            						</tr>
	            					</c:forEach>
	            					<c:if test="${empty listview}"><tr><td colspan="5" class="text-center text-muted">${t['기록이 없습니다.']}</td></tr></c:if>
	            				</tbody>
	            			</table>
	            		</div>
	            		<jsp:include page="/WEB-INF/jsp/common/paging.jsp"/>
	            	</div>
	            </div>
            </form>
        </div>
    </div>
</body>
</html>
