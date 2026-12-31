<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>

	  	<div class="modal-dialog modal-dialog-scrollable" role="document">
		    <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title">${t['데모 계정 변경']}</h4>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<c:if test="${empty listview}">${t['데모 계정이 없습니다. 관리자 메뉴의 "데모 데이터"에서 먼저 만들어 주세요.']}</c:if>
                	<div class="list-group">
						<c:forEach var="user" items="${listview}">
							<button type="button" class="list-group-item list-group-item-action" data-onclick="fn_demoSwitch('<c:out value="${user.userno}"/>')"
								<c:if test="${user.userno==sessionScope.userno}">disabled</c:if>>
								<svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#user"/></svg> <strong><c:out value="${user.usernm}"/></strong> <c:out value="${user.userposnm}"/>
								<span class="text-muted">· <c:out value="${user.deptnm}"/> · <c:out value="${user.userid}"/></span>
							</button>
						</c:forEach>
					</div>
                </div>
		    </div>
	  	</div>
