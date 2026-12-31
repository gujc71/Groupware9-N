<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    
</head>

<body>

    <div id="wrapper">

		<jsp:include page="../common/navigation.jsp" />
		
        <div id="page-wrapper">
            <div class="row">
                <div class="col-xl-12">
                    <h1 class="page-header"><i class="fa fa-th-list fa-fw"></i> <s:message code="common.list4user"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <!-- /.row -->
            <div class="card">
            	<div class="card-body">
					<div class="listHead">
						<div class="listTitle"><s:message code="board.title"/></div>
						<div class="listHiddenField field100"><s:message code="board.writer"/></div>
						<div class="listHiddenField field130"><s:message code="board.date"/></div>
						<div class="listHiddenField field60"><s:message code="board.hitCount"/></div>
						<div class="listHiddenField field60"><s:message code="common.like"/></div>
					</div>
					
					<c:if test="${empty listview}">
						<div class="listBody listEmpty">${t['게시글이 없습니다.']}</div>
					</c:if>
					<c:forEach var="listview" items="${listview}" varStatus="status">
						<c:url var="link" value="boardRead">
							<c:param name="brdno" value="${listview.brdno}" />
						</c:url>
					
						<div class="listBody">
							<div class="listTitle" title="<c:out value="${listview.brdtitle}"/>">
								<span class="field30">
							    	<i class="fa fa-<c:out value="${listview.extfield1}"/> fa-fw"></i> 
								</span>
							
								<a href="${link}" data-onclick="return fn_openLayer(this.href)" <c:if test="${listview.brdnotice=='Y'}">class="notice"</c:if>><c:out value="${listview.brdtitle}"/></a>
								<c:if test="${listview.replycnt>0}">
									(<c:out value="${listview.replycnt}"/>)
								</c:if>								
							</div>
							<div class="listHiddenField field100 textCenter"><a href="boardList?bgno=<c:out value="${searchVO.bgno}"/>&searchExt1=<c:out value="${listview.userno}"/>"><c:out value="${listview.brdwriter}"/></a></div>
							<div class="listHiddenField field130 textCenter"><c:out value="${listview.brddate}"/></div>
							<div class="listHiddenField field60 textCenter"><c:out value="${listview.brdhit}"/></div>
							<div class="listHiddenField field60"><c:out value="${listview.brdlike}"/></div>
							<div class="showField text-muted small">
								<c:out value="${listview.brdwriter}"/> 
								<c:out value="${listview.brddate}"/>
								<i class="fa fa-eye fa-fw"></i> <c:out value="${listview.brdhit}"/>
								<i class="far fa-thumbs-up fa-fw"> <c:out value="${listview.brdlike}"/></i>
							</div>
						</div>
					
					</c:forEach>	
					<form role="form" id="form1" name="form1"  method="get">
					    <jsp:include page="../common/paging.jsp" />
					    </form>
            	</div>    
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
