<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

	 <table class="table mb-0 table-striped table-bordered table-hover">
		<colgroup>
			<col width='20%' />
			<col width='40%' />
			<col width='40%' />
		</colgroup>
		<tbody>
			<c:forEach var="listview" items="${listview}" varStatus="status">	
				<tr>
					<td><c:out value="${status.index+1}"/></td>
					<td><a href="#" data-no="<c:out value="${listview.userno}"/>" data-nm="<c:out value="${listview.usernm}"/>" data-dept="<c:out value="${listview.deptnm}"/>" data-pos="<c:out value="${listview.userpos}"/>"
						data-onclick="fn_addUser(this.dataset.no, this.dataset.nm, this.dataset.dept, this.dataset.pos); return false"><c:out value="${listview.usernm}"/></a></td>
					<td><c:out value="${listview.userpos}"/></td>
				</tr>
			</c:forEach>
		</tbody>
	</table>
