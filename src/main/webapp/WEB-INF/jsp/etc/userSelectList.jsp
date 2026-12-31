<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

	 <table class="table table-striped table-bordered table-hover">
		<colgroup>
			<col width='20%' />
			<col width='40%' />
			<col width='40%' />
		</colgroup>
		<thead>
			<tr>
				<th><s:message code="board.no"/></th> 
				<th><s:message code="common.name"/></th>
				<th><s:message code="common.deptName"/></th>
			</tr>
		</thead>
		<tbody>
			<c:forEach var="listview" items="${listview}" varStatus="status">	
				<tr>
					<td><c:out value="${status.index+1}"/></td>
					<td><a href="#" data-no="<c:out value="${listview.userno}"/>" data-nm="<c:out value="${listview.usernm}"/>" data-onclick="fn_selectUser(this.dataset.no, this.dataset.nm); return false"><c:out value="${listview.usernm}"/></a></td>
					<td><c:out value="${listview.userpos}"/></td>
				</tr> 
			</c:forEach>
		</tbody>
	</table>
