<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
<script nonce="${cspNonce}">
async function fn_templateDelete(plno){
	if (await fn_confirm("<s:message code="ask.Delete"/>")) fn_ajax("projectTemplateDelete", {plno: plno}).then(fn_refreshPage);
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-diagram-project fa-fw"></i> ${t['프로젝트 템플릿']}</h1>
                </div>
            </div>
            <p class="text-muted">${t['프로젝트 화면의 [템플릿으로 저장]으로 만듭니다. 업무, 마일스톤, 선후행 관계와 예상 시간이 저장되고 담당자는 저장되지 않습니다.']}</p>

            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listTitle">${t['템플릿 이름']}</div>
						<div class="listHiddenField field100">${t['업무 수']}</div>
						<div class="listHiddenField field100">${t['공개']}</div>
						<div class="listHiddenField field100">${t['등록자']}</div>
						<div class="listHiddenField field100">${t['등록일']}</div>
						<div class="listHiddenField field60"><s:message code="common.btnDelete"/></div>
					</div>
					<c:if test="${empty listview}"><div class="listBody listEmpty">${t['템플릿이 없습니다.']}</div></c:if>
					<c:forEach var="item" items="${listview}">
						<div class="listBody">
							<div class="listTitle"><a href="projectForm?plno=<c:out value="${item.plno}"/>" title="${t['이 템플릿으로 프로젝트 등록']}" data-onclick="return fn_openLayer(this.href)"><c:out value="${item.pltitle}"/></a></div>
							<div class="listHiddenField field100 textCenter">${item.taskcnt}</div>
							<div class="listHiddenField field100 textCenter"><c:out value="${item.shareyn=='Y' ? t['모두'] : t['나만']}"/></div>
							<div class="listHiddenField field100 textCenter"><c:out value="${item.usernm}"/></div>
							<div class="listHiddenField field100 textCenter"><c:out value="${item.insertdate}"/></div>
							<div class="listHiddenField field60 textCenter"><c:if test="${item.userno==sessionScope.userno or sessionScope.userrole=='A'}"><a href="#" class="text-muted" title="<s:message code="common.btnDelete"/>" data-onclick="fn_templateDelete('<c:out value="${item.plno}"/>'); return false"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></a></c:if></div>
							<div class="showField text-muted small"><c:out value="${item.usernm}"/> <c:out value="${item.insertdate}"/></div>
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
