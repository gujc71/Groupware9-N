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
                    <h1 class="page-header"><i class="fa fa-bell fa-fw"></i> <s:message code="common.alert"/></h1>
                </div>
                <!-- /.col-lg-12 -->
            </div>
            
            <c:if test="${not empty alertList}">
            	<div class="card">
            		<div class="card-header cardHeaderTool">${t['새 알림']}
            			<button class="btn btn-sm btn-outline-primary" data-onclick="fn_postToURL('alertReadAllSave')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> ${t['모두 읽음']}</button>
            		</div>
            		<div class="card-body">
            			<c:forEach var="item" items="${alertList}">
            				<div class="listBody">
            					<div class="listTitle" title="<c:out value="${item.altype=='필독' ? item.altitle : t.tr(item.altitle)}"/>">
            						<span class="badge text-bg-secondary"><c:out value="${t[item.altype]}"/></span>
            						<a href="alertRead?alno=<c:out value="${item.alno}"/>" data-url="<c:out value="${item.alurl}"/>" data-onclick="return fn_openAlert('<c:out value="${item.alno}"/>', this.dataset.url)"><c:out value="${item.altype=='필독' ? item.altitle : t.tr(item.altitle)}"/></a>
            					</div>
            					<div class="listHiddenField field100 textCenter"><c:out value="${item.fromnm}"/></div>
            					<div class="listHiddenField field130 textCenter"><c:out value="${item.insertdate}"/></div>
            					<div class="showField text-muted small"><c:out value="${item.fromnm}"/> <c:out value="${item.insertdate}"/></div>
            				</div>
            			</c:forEach>
            		</div>
            	</div>
            </c:if>
            <c:if test="${not empty signAlertList}">
            	<div class="card">
            		<div class="card-header">${t['전자결재']}</div>
            		<div class="card-body">
            			<c:forEach var="sign" items="${signAlertList}">
            				<div class="listBody">
            					<div class="listTitle" title="<c:out value="${sign.doctitle}"/>">
            						<span class="badge text-bg-secondary"><c:out value="${t[sign.sltype]}"/></span>
            						<a href="signDocRead?docno=<c:out value="${sign.docno}"/>" data-onclick="return fn_openLayer(this.href)"><c:out value="${sign.doctitle}"/></a>
            					</div>
            					<div class="listHiddenField field100 textCenter"><c:out value="${sign.fromnm}"/></div>
            					<div class="listHiddenField field130 textCenter"><c:out value="${sign.insertdate}"/></div>
            					<div class="showField text-muted small"><c:out value="${sign.fromnm}"/> <c:out value="${sign.insertdate}"/></div>
            				</div>
            			</c:forEach>
            		</div>
            	</div>
            </c:if>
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
					
					<c:if test="${empty listview and empty signAlertList}">
						<div class="listBody listEmpty">${t['알림이 없습니다.']}</div>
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
							<div class="listHiddenField field130 textCenter"><c:out value="${t.tr(listview.brddate)}"/></div>
							<div class="listHiddenField field60 textCenter"><c:out value="${listview.brdhit}"/></div>
							<div class="listHiddenField field60"><c:out value="${listview.brdlike}"/></div>
							<div class="showField text-muted small">
								<c:out value="${listview.brdwriter}"/> 
								<c:out value="${t.tr(listview.brddate)}"/>
								<i class="fa fa-eye fa-fw"></i> <c:out value="${listview.brdhit}"/>
								<i class="far fa-thumbs-up fa-fw"> <c:out value="${listview.brdlike}"/></i>
							</div>
						</div>
					
					</c:forEach>	
					<br/>

            	</div>    
            </div>
            <!-- /.row -->
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
