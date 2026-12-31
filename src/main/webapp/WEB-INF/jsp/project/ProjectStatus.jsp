<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%-- request의 prstatus를 상태명으로 표시 --%>
<c:choose>
	<c:when test="${prstatus=='1'}"><span class="badge text-bg-info">${t['기획']}</span></c:when>
	<c:when test="${prstatus=='2'}"><span class="badge text-bg-primary">${t['진행 중']}</span></c:when>
	<c:when test="${prstatus=='3'}"><span class="badge text-bg-warning">${t['보류']}</span></c:when>
	<c:otherwise><span class="badge text-bg-success">${t['완료']}</span></c:otherwise>
</c:choose>
