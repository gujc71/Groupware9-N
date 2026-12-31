<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

		<div class="card schTip schType<c:out value="${scheduleInfo.sstypecd}"/>">
             <div class="card-body">
             	<div class="schTipTitle"><span class="schBadge"><c:out value="${t[scheduleInfo.sstype]}"/></span> <c:out value="${scheduleInfo.sstitle}"/></div>
             	<div><i class="far fa-clock fa-fw"></i>
                     	<c:if test='${scheduleInfo.ssrepeattype=="1"}'> 
	                     	<c:choose>
	                            		<c:when test="${scheduleInfo.ssallday=='Y'}"><c:out value="${scheduleInfo.ssstartdate}"/> ~ <c:out value="${scheduleInfo.ssenddate}"/> ${t['(종일)']}</c:when>
	                            		<c:otherwise>
			                            	<c:out value="${scheduleInfo.ssstartdate}"/> <c:out value="${scheduleInfo.ssstarthour}"/>:<c:out value="${scheduleInfo.ssstartminute}"/>
			                             	~ <c:out value="${scheduleInfo.ssenddate}"/> <c:out value="${scheduleInfo.ssendhour}"/>:<c:out value="${scheduleInfo.ssendminute}"/>
	                            		</c:otherwise>
	                            	</c:choose>
	                    </c:if>
	                    <c:if test='${scheduleInfo.ssrepeattype!="1"}'>
	                    	<c:out value="${cddate}"/> <c:if test="${scheduleInfo.ssallday=='Y'}">${t['(종일)']}</c:if>
	                    	<i class="fa fa-repeat fa-fw"></i> <c:out value="${t[scheduleInfo.ssrepeattypenm]}"/>
	                    </c:if>
                </div>
             	<c:if test="${not empty scheduleInfo.ssplace}"><div><i class="fa fa-location-dot fa-fw"></i> <c:out value="${scheduleInfo.ssplace}"/></div></c:if>
             	<div><i class="fa fa-user fa-fw"></i> <c:out value="${scheduleInfo.usernm}"/> · <c:out value="${t[scheduleInfo.ssisopen]}"/></div>
             	<c:if test="${not empty scheduleInfo.sscontents}"><div class="schTipContents"><c:out value="${scheduleInfo.sscontents}"/></div></c:if>
             </div>
         </div>
