<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%-- 목록의 검색창. form1 안에서 include한다.
     searchTypes(request): 검색 범위. "컬럼=이름;컬럼=이름". 컬럼은 SearchVO.SEARCH_COLUMNS에 있어야 한다.
     하나면 선택 없이 그 컬럼에서 찾고, 없으면 검색어만 보낸다. placeholder(param): 안내 문구 --%>
<c:set var="searchAll" value=""/>
<c:forTokens var="item" items="${searchTypes}" delims=";"><c:set var="searchAll" value="${searchAll}${empty searchAll ? '' : ','}${fn:trim(fn:substringBefore(item, '='))}"/></c:forTokens>
<div class="searchBox">
	<c:choose>
		<c:when test="${fn:contains(searchTypes, ';')}">
			<select name="searchType" aria-label="${t['검색 범위']}">
				<option value="<c:out value="${searchAll}"/>">${t['전체']}</option>
				<c:forTokens var="item" items="${searchTypes}" delims=";">
					<c:set var="column" value="${fn:trim(fn:substringBefore(item, '='))}"/>
					<option value="<c:out value="${column}"/>" <c:if test="${searchVO.searchType==column}">selected</c:if>>${t[fn:substringAfter(item, '=')]}</option>
				</c:forTokens>
			</select>
		</c:when>
		<c:when test="${not empty searchTypes}"><input type="hidden" name="searchType" value="<c:out value="${searchAll}"/>"></c:when>
	</c:choose>
	<input type="text" name="searchKeyword" placeholder="${empty param.placeholder ? t['검색어'] : t[param.placeholder]}" aria-label="${t['검색어']}" value="<c:out value="${searchVO.searchKeyword}"/>">
	<button type="submit" title="${t['검색']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
</div>
