<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%-- 왼쪽 메뉴의 게시판 목록. 하위 게시판이 있으면 자신을 다시 호출한다. (boardMenuItems: 출력할 게시판) --%>
<c:forEach var="boardMenu" items="${boardMenuItems}">
	<li>
		<c:set var="hasChild" value="${not empty boardMenu.children}"/>
		<a href="<c:choose><c:when test="${boardMenu.bgused=='Y'}">boardList?bgno=<c:out value="${boardMenu.bgno}"/></c:when><c:otherwise>#</c:otherwise></c:choose>"><c:out value="${boardMenu.bgname}"/><c:if test="${hasChild}"><span class="fa arrow"></span></c:if></a>
		<c:if test="${hasChild}">
			<ul>
				<c:set var="boardMenuItems" value="${boardMenu.children}" scope="request"/>
				<jsp:include page="boardMenu.jsp"/>
			</ul>
		</c:if>
	</li>
</c:forEach>
