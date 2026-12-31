<%@ page language="java" contentType="text/html; charset=UTF-8"    pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>


     <div class="col-xl-12">
         <h1 class="page-header">
         <a href="#" data-onclick="fn_moveDate('<c:out value="${prevWeek}"/>'); return false"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#left"/></svg></a>
         
         ${t.f('%s월 %s째주', month, week)}
         <a href="#" data-onclick="fn_moveDate('<c:out value="${nextWeek}"/>'); return false"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#right"/></svg></a>
         </h1>
     </div>
 
     <div class="col-xl-12" id="weekDiv">
     	<c:forEach var="calendarDay" items="${calendarList}" varStatus="status">    
             <div class="calendarColumn <c:if test="${calendarDay.istoday}">today</c:if>">
                 <div class="card <c:if test="${calendarDay.istoday}">card-red</c:if> <c:if test="${!calendarDay.istoday}"></c:if> height100">
                     <div class="card-header" style="text-align:center">
                     	${t.f('%s월 %s일', calendarDay.month, calendarDay.day)} (${t['요일|'.concat(calendarDay.week)]})
                     </div> 
                     <div class="card-body">
							<c:forEach var="items" items="${calendarDay.list}" varStatus="status"> 
				             	<div class="calendarDay" data-onmouseover="calendarDayMouseover(event, '<c:out value="${items.ssno}"/>', '<c:out value="${calendarDay.date}"/>')" data-onmouseout="calendarDayMouseout()">
					             	<c:if test="${items.ssno!=null and items.userno==sessionScope.userno and items.ssrepeattype=='1'}">
					             		<a data-onclick="return fn_openLayer(this.href)" href="scheduleForm?ssno=<c:out value="${items.ssno}"/>&cddate=<c:out value="${calendarDay.date}"/>"><c:out value="${items.sstitle}"/></a>
				             		</c:if>
					             	<c:if test="${items.ssno!=null and (items.userno!=sessionScope.userno or items.ssrepeattype!='1')}"> 
					              		<a data-onclick="return fn_openLayer(this.href)" href="scheduleRead?ssno=<c:out value="${items.ssno}"/>&cddate=<c:out value="${calendarDay.date}"/>"><c:out value="${items.sstitle}"/></a>
				             		</c:if>
					             	<c:if test='${items.ssno==null}'> 
					             		<span class="dayColor" style="--day-color:<c:out value="${items.fontcolor}"/>"><c:out value="${items.sstitle}"/></span>
				             		</c:if>				             		
				             	</div>
				             </c:forEach>                     
                     </div> 
                 </div>
             </div>
        </c:forEach>
		<div class="calenSlideButton calenSlideButton_left" data-onclick="fn_prevSlide()">&#10094;</div>
		<div class="calenSlideButton calenSlideButton_right" data-onclick="fn_nextSlide()">&#10095;</div>
     </div>
