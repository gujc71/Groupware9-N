<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

					 <div class="table-responsive">
					 <table class="table text-nowrap table-striped table-bordered table-hover">
						<colgroup>
							<col width='10%' />
							<col width='25%' />
							<col width='25%' />
							<col width='12%' />
							<col width='12%' />
							<col width='16%' />
							<col width='5%' />
						</colgroup>
						<thead>
							<tr>
								<th><s:message code="board.no"/></th> 
								<th><s:message code="common.id"/></th>
								<th><s:message code="common.name"/></th>
								<th>${t['직위']}</th>
								<th><s:message code="common.role"/></th>
								<th>${t['상태']}</th>
								<th></th>
							</tr>
						</thead>
						<tbody>
							<c:forEach var="listview" items="${listview}" varStatus="status">	
								<tr>
									<td><c:out value="${status.index+1}"/></td>
									<td><a href="#" data-onclick="fn_userRead(<c:out value="${listview.userno}"/>); return false"><c:out value="${listview.userid}"/></a></td>
									<td><a href="#" data-onclick="fn_userRead(<c:out value="${listview.userno}"/>); return false"><c:out value="${listview.usernm}"/></a><c:if test="${not empty listview.subdepts}"> <span class="badge text-bg-secondary"><c:out value="${t[listview.subdepts]}"/></span></c:if></td>
									<td><c:out value="${listview.userposnm}"/></td>
									<td><c:out value="${t[listview.userrole]}"/><c:if test="${not empty listview.adminperm}"> <span class="badge text-bg-info">${t['관리 권한']}</span></c:if></td>
									<td>
										<c:choose>
											<c:when test="${listview.userstatus=='P'}">
												<span class="badge text-bg-warning">${t['승인대기']}</span>
												<button type="button" class="btn btn-sm btn-outline-primary" data-onclick="fn_userApprove(<c:out value="${listview.userno}"/>)"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> ${t['처리|승인']}</button>
											</c:when>
											<c:when test="${listview.userstatus=='I'}"><span class="badge text-bg-secondary">${t['비활성']}</span></c:when>
											<c:otherwise>${t['활성']}</c:otherwise>
										</c:choose>
										<c:if test="${listview.lockyn=='Y'}"><span class="badge text-bg-danger" title="${t['로그인 실패로 잠긴 계정입니다. 비밀번호를 초기화하면 풀립니다.']}">${t['잠김']}</span></c:if>
									</td>
									<td><a href="#" data-onclick="fn_userDelete(<c:out value="${listview.userno}"/>); return false"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></a></td>
								</tr>
							</c:forEach>
						</tbody>
					</table>
					</div>
