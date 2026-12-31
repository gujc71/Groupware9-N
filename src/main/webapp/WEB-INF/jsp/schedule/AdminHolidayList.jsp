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
                    <h1 class="page-header"><i class="fa fa-calendar-xmark fa-fw"></i> ${t['공휴일 관리']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth"><a class="btn btn-light" title="${t['이전 해']}" href="adminHolidayList?year=<c:out value="${year-1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a><h2>${t.f('%s년', year)}</h2><a class="btn btn-light" title="${t['다음 해']}" href="adminHolidayList?year=<c:out value="${year+1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a></div>
            		<form id="form1" action="adminHolidaySave" method="post" class="d-flex flex-wrap align-items-center gap-2">
            			<input type="date" class="form-control w-auto" name="date" required aria-label="${t['날짜']}">
            			<input type="text" class="form-control w-auto" name="shtitle" maxlength="30" required placeholder="${t['이름']}" aria-label="${t['이름']}">
            			<label><input type="checkbox" name="off" value="Y" checked> ${t['쉬는 날']}</label>
            			<label><input type="checkbox" name="every" value="Y"> ${t['매년']}</label>
            			<button class="btn btn-primary"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['추가']}</button>
            		</form>
            	</div>
            	<div class="card-body">
            		<div class="table-responsive"><table class="table table-sm table-hover align-middle leftHead">
            			<thead><tr><th>${t['날짜']}</th><th>${t['이름']}</th><th>${t['구분']}</th><th></th></tr></thead>
            			<tbody>
            				<c:forEach var="row" items="${listview}">
            					<tr><td class="text-nowrap">${t.f('%s월 %s일', row.shmonth, row.shdate)}</td><td class="dayColor" style="--day-color:<c:out value="${row.shcolor}"/>"><c:out value="${row.shtitle}"/></td><td class="text-nowrap"><c:out value="${empty row.shyear ? t['매년'] : row.shyear}"/> <c:out value="${row.shcolor=='RED' ? t['쉬는 날'] : t['기념일']}"/></td>
            						<td class="text-end"><button type="button" class="btn btn-sm btn-light" title="${t['삭제']}" data-onclick="fn_postToURL('adminHolidayDelete?shno=<c:out value="${row.shno}"/>&year=<c:out value="${year}"/>', '${empty row.shyear ? t['매년 있는 날입니다. 모든 연도에서 삭제'] : t['삭제']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></button></td></tr>
            				</c:forEach>
            			</tbody>
            		</table></div>
            		<div class="form-text">${t['쉬는 날은 일정에 빨간색으로 표시되고 연차 일수와 근태에서 빠집니다. 음력 공휴일과 대체공휴일은 2036년까지 등록되어 있으며, 임시공휴일은 여기에서 추가합니다.']}</div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
