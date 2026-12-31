<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

		
<div class="card replyParent<c:out value="${replyInfo.reparent}"/>" id="replyItem<c:out value="${replyInfo.reno}"/>" style="margin-left: <c:out value="${20*replyInfo.redepth}"/>px;">
	<div class="card-body">
		<div class="float-start photoOutline">
			<c:choose>
			    <c:when test="${replyInfo.photo==null}">
					<a href="" class="img-circle">
						<i class="fa fa-user noPhoto"></i>
					</a>
			    </c:when>
			    <c:otherwise>
			    	<img class="img-circle" src="fileDownload?downname=<c:out value="${replyInfo.photo}"/>" title="<c:out value="${replyInfo.rewriter}"/>"/>
			    </c:otherwise>
			</c:choose>
		</div>					
	    <div class="photoTitle">
			<div> 
				<c:out value="${replyInfo.rewriter}"/> <c:out value="${replyInfo.redate}"/>
				<c:if test='${replyInfo.userno==sessionScope.userno}' >
					<a href="#" data-onclick="fn_replyDelete('<c:out value="${replyInfo.reno}"/>'); return false" title="<s:message code="common.btnDelete"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg></span></a>
					<a href="#" data-onclick="fn_replyUpdate('<c:out value="${replyInfo.reno}"/>'); return false" title="<s:message code="common.btnUpdate"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg></span></a>
				</c:if>
				<a href="#" data-onclick="fn_replyReply('<c:out value="${replyInfo.reno}"/>'); return false" title="<s:message code="common.btnReply"/>" ><span class="text-muted"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#comment"/></svg></span></a>
			</div>
			<div id="reply<c:out value="${replyInfo.reno}"/>"><c:out value="${replyInfo.getRememoByHTML()}" escapeXml="false"/></div>
		</div>
	</div>
</div>