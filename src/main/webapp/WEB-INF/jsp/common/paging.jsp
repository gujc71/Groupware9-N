<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<%-- 목록 아래의 건수와 페이지 이동. form1을 다시 전송해서 검색 조건을 유지한다 --%>
<c:if test="${searchVO.totRow>0}">
	<c:set var="isFirst" value="${searchVO.page==1}"/>
	<c:set var="isLast" value="${searchVO.page==searchVO.totPage}"/>
	<div class="pagingBar">
		<div class="pagingInfo"><s:message code="paging.summary" arguments="${[searchVO.totRow, searchVO.page, searchVO.totPage]}"/></div>
		<c:if test="${searchVO.totPage>1}">
			<nav aria-label="<s:message code="paging.label"/>">
				<ul class="pagination">
					<li class="page-item ${isFirst ? 'disabled' : ''}"><button type="button" class="page-link" title="<s:message code="paging.first"/>" aria-label="<s:message code="paging.first"/>" data-onclick="fn_submitPage(1)" ${isFirst ? 'disabled' : ''}><i class="fa fa-angle-double-left" aria-hidden="true"></i></button></li>
					<li class="page-item ${isFirst ? 'disabled' : ''}"><button type="button" class="page-link" title="<s:message code="paging.prev"/>" aria-label="<s:message code="paging.prev"/>" data-onclick="fn_submitPage(${searchVO.page-1})" ${isFirst ? 'disabled' : ''}><i class="fa fa-angle-left" aria-hidden="true"></i></button></li>
					<c:forEach var="i" begin="${searchVO.pageStart}" end="${searchVO.pageEnd}">
						<c:choose>
							<c:when test="${i==searchVO.page}"><li class="page-item active"><span class="page-link" aria-current="page">${i}</span></li></c:when>
							<%-- 좁은 화면에서는 현재 페이지에서 먼 번호(pageFar)를 감춘다 --%>
							<c:otherwise><li class="page-item ${i<searchVO.page-1 or i>searchVO.page+1 ? 'pageFar' : ''}"><button type="button" class="page-link" data-onclick="fn_submitPage(${i})">${i}</button></li></c:otherwise>
						</c:choose>
					</c:forEach>
					<li class="page-item ${isLast ? 'disabled' : ''}"><button type="button" class="page-link" title="<s:message code="paging.next"/>" aria-label="<s:message code="paging.next"/>" data-onclick="fn_submitPage(${searchVO.page+1})" ${isLast ? 'disabled' : ''}><i class="fa fa-angle-right" aria-hidden="true"></i></button></li>
					<li class="page-item ${isLast ? 'disabled' : ''}"><button type="button" class="page-link" title="<s:message code="paging.last"/>" aria-label="<s:message code="paging.last"/>" data-onclick="fn_submitPage(${searchVO.totPage})" ${isLast ? 'disabled' : ''}><i class="fa fa-angle-double-right" aria-hidden="true"></i></button></li>
				</ul>
			</nav>
		</c:if>
	</div>
	<c:if test="${searchVO.totPage>1}">
		<%-- form1 밖에서 include해도 함께 전송된다 --%>
		<input type="hidden" name="page" id="page" value="" form="form1" />
		<script nonce="${cspNonce}">
		function fn_submitPage(page){
			document.form1.page.value=page;
			fn_submit(document.form1);
		}
		</script>
	</c:if>
</c:if>
