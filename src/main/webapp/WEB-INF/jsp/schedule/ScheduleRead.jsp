<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper"> 
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-calendar-days fa-fw"></i> ${t['일정관리']}</h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="card schView schType<c:out value="${scheduleInfo.sstypecd}"/>">
            	<div class="card-body">
            		<div class="schViewHead">
            			<span class="schBadge"><c:out value="${t[scheduleInfo.sstype]}"/></span>
            			<h2><c:out value="${scheduleInfo.sstitle}"/></h2>
            		</div>
            		<dl class="scheduleInfo">
            			<dt><i class="far fa-clock fa-fw"></i> ${t['일시']}</dt>
            			<dd>
            				<c:choose>
            					<c:when test="${scheduleInfo.ssrepeattype!='1'}"><c:out value="${empty cddate ? scheduleInfo.ssstartdate : cddate}"/>
            						<c:if test="${scheduleInfo.ssallday=='Y'}">${t['(종일)']}</c:if><c:if test="${scheduleInfo.ssallday!='Y'}"><c:out value="${scheduleInfo.ssstarthour}"/>:<c:out value="${scheduleInfo.ssstartminute}"/> ~ <c:out value="${scheduleInfo.ssendhour}"/>:<c:out value="${scheduleInfo.ssendminute}"/></c:if></c:when>
            					<c:when test="${scheduleInfo.ssallday=='Y'}"><c:out value="${scheduleInfo.ssstartdate}"/> ~ <c:out value="${scheduleInfo.ssenddate}"/> ${t['(종일)']}</c:when>
            					<c:otherwise>
            						<c:out value="${scheduleInfo.ssstartdate}"/> <c:out value="${scheduleInfo.ssstarthour}"/>:<c:out value="${scheduleInfo.ssstartminute}"/>
            						~ <c:out value="${scheduleInfo.ssenddate}"/> <c:out value="${scheduleInfo.ssendhour}"/>:<c:out value="${scheduleInfo.ssendminute}"/>
            					</c:otherwise>
            				</c:choose>
            			</dd>
            			<dt><i class="fa fa-repeat fa-fw"></i> ${t['반복']}</dt>
            			<dd><c:out value="${t[scheduleInfo.ssrepeattypenm]}"/>
            				<c:if test="${scheduleInfo.ssrepeattype=='2'}">(<c:forTokens var="item" items="${scheduleInfo.ssrepeatoption}" delims=",">${t['요일|'.concat(fn:substring('일월화수목금토', item, item+1))]}</c:forTokens>)</c:if>
            				<c:if test="${scheduleInfo.ssrepeattype!='1' and not empty scheduleInfo.ssrepeatend}"> (~ <c:out value="${scheduleInfo.ssrepeatend}"/>)</c:if></dd>
            			<dt><i class="fa fa-location-dot fa-fw"></i> ${t['장소']}</dt>
            			<dd><c:out value="${empty scheduleInfo.ssplace ? '-' : scheduleInfo.ssplace}"/></dd>
            			<c:if test="${not empty resourceList}">
            				<dt><i class="fa fa-door-open fa-fw"></i> ${t['자원']}</dt>
            				<dd><c:forEach var="row" items="${resourceList}" varStatus="status"><c:if test="${!status.first}">, </c:if><c:out value="${row.rsname}"/></c:forEach></dd>
            			</c:if>
            			<c:if test="${not empty attendeeList}">
            				<dt><i class="fa fa-users fa-fw"></i> ${t['참석자']}</dt>
            				<dd><c:forEach var="row" items="${attendeeList}"><span class="me-2 text-nowrap"><c:out value="${row.usernm}"/>
            					<span class="badge ${row.sastatus=='1' ? 'text-bg-success' : row.sastatus=='2' ? 'text-bg-danger' : 'text-bg-secondary'}">${row.sastatus=='1' ? t['수락'] : row.sastatus=='2' ? t['거절'] : t['미응답']}</span></span></c:forEach></dd>
            			</c:if>
            			<c:if test="${scheduleInfo.userno==sessionScope.userno and scheduleInfo.ssalarm!=null}">
            				<dt><i class="far fa-bell fa-fw"></i> ${t['미리 알림']}</dt>
            				<dd>${scheduleInfo.ssalarm==0 ? t['시작할 때'] : scheduleInfo.ssalarm>=1440 ? t['1일 전'] : scheduleInfo.ssalarm>=60 ? t['1시간 전'] : ''}<c:if test="${scheduleInfo.ssalarm>0 and scheduleInfo.ssalarm<60}">${t.f('%s분 전', scheduleInfo.ssalarm)}</c:if></dd>
            			</c:if>
            			<dt><i class="fa fa-user fa-fw"></i> ${t['작성자']}</dt>
            			<dd><c:out value="${scheduleInfo.usernm}"/></dd>
            			<dt><i class="fa fa-eye fa-fw"></i> ${t['공개 범위']}</dt>
            			<dd><c:out value="${t[scheduleInfo.ssisopen]}"/></dd>
            		</dl>
            		<div class="schContents"><c:out value="${scheduleInfo.sscontents}"/></div>
            	</div>
            </div>
            <div class="btnBar">
		        <c:if test="${not empty scheduleInfo.sastatus}">
		        	<c:if test="${scheduleInfo.sastatus!='1'}"><button type="button" class="btn btn-primary" data-onclick="fn_postToURL('scheduleReplySave?sastatus=1&ssno=<c:out value="${scheduleInfo.ssno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> ${t['수락']}</button></c:if>
		        	<c:if test="${scheduleInfo.sastatus!='2'}"><button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('scheduleReplySave?sastatus=2&ssno=<c:out value="${scheduleInfo.ssno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> ${t['거절']}</button></c:if>
		        </c:if>
		        <c:if test="${scheduleInfo.userno==sessionScope.userno or sessionScope.userrole=='A'}">
		        	<c:set var="one" value="${scheduleInfo.ssrepeattype!='1' and not empty cddate}"/>
		        	<c:if test="${one}">
		        		<button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('scheduleDelete?ssno=<c:out value="${scheduleInfo.ssno}"/>&cddate=<c:out value="${cddate}"/>', '${t['이 날짜만 삭제']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> ${t['이 날짜만 삭제']}</button>
		        		<button type="button" class="btn btn-outline-primary" data-onclick="fn_openLayer('scheduleForm?one=Y&ssno=<c:out value="${scheduleInfo.ssno}"/>&cddate=<c:out value="${cddate}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> ${t['이 날짜만 수정']}</button>
		        	</c:if>
		        	<button type="button" class="btn btn-outline-danger" data-onclick="fn_postToURL('scheduleDelete?ssno=<c:out value="${scheduleInfo.ssno}"/>', '${one ? t['모든 반복 일정을 삭제'] : t['삭제']}')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#trash"/></svg> ${one ? t['전체 삭제'] : t['삭제']}</button>
		        	<button type="button" class="btn btn-outline-primary" data-onclick="fn_openLayer('scheduleForm?ssno=<c:out value="${scheduleInfo.ssno}"/>')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#edit"/></svg> ${one ? t['전체 수정'] : t['수정']}</button>
		        </c:if>
		        <c:if test="${ui.on.messenger}"><button type="button" class="btn btn-outline-primary" data-title="<c:out value="${scheduleInfo.sstitle}"/>" data-onclick="fn_share('scheduleRead?ssno=<c:out value="${scheduleInfo.ssno}"/><c:if test="${not empty cddate}">&cddate=<c:out value="${cddate}"/></c:if>', this.dataset.title)"><i class="far fa-comments"></i> ${t['대화방에 공유']}</button></c:if>
		        <button type="button" class="btn btn-outline-primary" data-onclick="fn_closeLayer()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
            </div>
            <!-- /.row -->
        </div> 
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
