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
<script nonce="${cspNonce}">
async function fn_leaveDelete(alno) {
	if (await fn_confirm(fn_t("이 조정을 취소하시겠습니까?"))) fn_ajax("adminLeaveDelete", {alno: alno}).then(fn_refreshPage);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-user-clock fa-fw"></i> ${t['연차']}</h1>
                </div>
            </div>

            <div class="card">
            	<div class="card-header schToolbar">
            		<div class="schMonth">
            			<a class="btn btn-light" title="${t['이전 해']}" href="leaveList?userno=<c:if test="${!mine}"><c:out value="${sum.userno}"/></c:if>&year=<c:out value="${year-1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
            			<h2>${t.f('%s년', year)}</h2>
            			<a class="btn btn-light" title="${t['다음 해']}" href="leaveList?userno=<c:if test="${!mine}"><c:out value="${sum.userno}"/></c:if>&year=<c:out value="${year+1}"/>"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
            		</div>
            		<div><c:if test="${!mine}"><strong><c:out value="${sum.usernm}"/></strong> <c:out value="${sum.deptnm}"/> </c:if><span class="text-muted">${t['입사일']} <c:out value="${empty sum.hiredate ? t['없음'] : sum.hiredate}"/></span>
            			<c:if test="${mine and ui.on.sign}"><a class="btn btn-primary" href="signDraftTypeSelect"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> ${t['휴가 신청']}</a></c:if></div>
            	</div>
            	<div class="card-body">
            		<div class="row mb-3">
            			<div class="col-6 col-xl-3"><div class="card summaryCard">${t['기본 부여']}<strong><c:out value="${sum.basic}"/></strong></div></div>
            			<div class="col-6 col-xl-3"><div class="card summaryCard">${t['조정']}<strong><c:out value="${sum.adjust}"/></strong></div></div>
            			<div class="col-6 col-xl-3"><div class="card summaryCard">${t['사용']}<strong><c:out value="${sum.used}"/></strong></div></div>
            			<div class="col-6 col-xl-3"><div class="card summaryCard">${t['잔여']}<strong class="<c:if test="${sum.remain<0}">text-danger</c:if>"><c:out value="${sum.remain}"/></strong></div></div>
            		</div>
            		<c:if test="${empty sum.hiredate}"><div class="alert alert-warning">${t['입사일이 등록되지 않아 기본 연차를 계산할 수 없습니다. 관리자에게 입사일 등록을 요청해 주세요.']}</div></c:if>
            		<div class="table-responsive">
            			<table class="table table-sm table-hover leftHead">
            				<thead><tr><th>${t['기간']}</th><th>${t['내용']}</th><th class="text-end">${t['일수']}</th><th>${t['등록']}</th><th></th></tr></thead>
            				<tbody>
            					<c:forEach var="row" items="${listview}">
            						<tr>
            							<td class="text-nowrap"><c:if test="${row.altype=='U'}"><c:out value="${row.startdate}"/> ~ <c:out value="${row.enddate}"/></c:if></td>
            							<td><c:if test="${row.altype=='G'}"><span class="badge text-bg-secondary">${t['조정']}</span> </c:if>
            								<c:choose><c:when test="${not empty row.docno and mine}"><a href="signDocRead?docno=<c:out value="${row.docno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${t[row.alreason]}"/></a></c:when><c:otherwise><c:out value="${t[row.alreason]}"/></c:otherwise></c:choose></td>
            							<td class="text-end"><c:out value="${row.aldays}"/></td>
            							<td class="text-nowrap"><c:out value="${row.insertdate}"/> <c:out value="${row.adminnm}"/></td>
            							<td class="text-end"><c:if test="${isAdmin and row.altype=='G'}"><button type="button" class="btn btn-sm btn-light" data-onclick="fn_leaveDelete('<c:out value="${row.alno}"/>')" title="${t['조정 취소']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></button></c:if></td>
            						</tr>
            					</c:forEach>
            					<c:if test="${empty listview}"><tr><td colspan="5" class="text-center text-muted">${t['사용한 휴가가 없습니다.']}</td></tr></c:if>
            				</tbody>
            			</table>
            		</div>
            		<div class="form-text">${t['기본 부여는 회계연도(1월 1일) 기준입니다. 입사한 해에는 한 달에 1일, 다음 해에는 근무한 날에 비례한 15일, 그 뒤로는 15일부터 2년마다 1일씩 늘어 25일까지입니다. 휴가 문서가 최종 승인되면 주말과 공휴일을 뺀 일수가 차감됩니다.']}</div>
            	</div>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
