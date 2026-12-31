<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

        <nav class="navbar topbar">
            <a class="navbar-brand" href="index"><img class="siteLogo" src="<c:choose><c:when test="${empty ui.logo}">images/logo.svg</c:when><c:otherwise>siteImage?type=logo&amp;v=<c:out value="${ui.logo}"/></c:otherwise></c:choose>" alt=""><span class="text-truncate"><c:out value="${ui.name}"><s:message code="common.projectTitle"/></c:out></span></a>

            <ul class="nav navbar-top-links ms-auto">
                    <c:if test="${sessionScope.userrole == 'A' or fn:startsWith(sessionScope.userid, 'demo_emp_')}">
		                <li>
		                    <a href="#" data-onclick="fn_demoUserList(); return false" title="<s:message code="nav.demo"/>"><i class="fa fa-people-arrows fa-fw"></i> <span class="d-none d-sm-inline"><s:message code="nav.demo"/></span></a>
		                    <script nonce="${cspNonce}">
		                    	function fn_demoUserList(){
		                    		fn_get("demoUserList").then(function(result){
		                    			if (!fn_el("#popupDemoUsers")) document.body.append(fn_new("<div id='popupDemoUsers' class='modal fade' tabindex='-1' role='dialog'></div>"));
		                    			fn_showPopup("#popupDemoUsers", result);
		                    		});
		                    	}
		                    	function fn_demoSwitch(userno){
		                    		fn_ajax("demoSwitch", {userno: userno}).then(function(result){
		                    			if (result!=="OK") fn_alert(fn_t("계정을 변경할 수 없습니다."));
		                    			else if (${sessionScope.userrole == 'A'}) location.href = "index";
		                    			else location.reload();
		                    		});
		                    	}
		                    </script>
		                </li>
                    </c:if>
		                <li>
		                    <a href="memberSearch" title="<s:message code="menu.users"/>"><i class="fa fa-users fa-fw"></i> <span class="d-none d-sm-inline"><s:message code="menu.users"/></span></a>
		                </li>
                    <c:if test="${ui.on.messenger}">
		                <li id="msgButton">
		                    <a href="#" title="<s:message code="nav.messenger"/>" aria-label="<s:message code="nav.messenger"/>">
		                        <i class="far fa-comments fa-fw"></i>
		                        <div class="msgAlert" data-badge="msgCount" <c:if test="${empty menuBadge.msgCount or menuBadge.msgCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.msgCount}"/></div>
		                    </a>
		                </li>
                    </c:if>
		                <li class="dropdown">
		                    <a class="dropdown-toggle" data-bs-toggle="dropdown" href="#" data-onclick="showAlertList()" title="<s:message code="common.alert"/>">
		                        <i class="fa fa-bell fa-fw"></i>
		                        <div class="msgAlert" id="alertBadge" data-badge="alertCount" <c:if test="${empty menuBadge.alertCount or menuBadge.alertCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.alertCount}"/></div>
		                    </a>
		                    <script nonce="${cspNonce}">
		                    	function showAlertList(){
		                    		fn_get("alertRecentList").then(function(result){
	                    				if (result!=="") {
	                    					fn_html("#alertlist", result);
	                    				}
	                    			});
		                    	}
		                    </script>
		                    <ul id="alertlist" class="dropdown-menu dropdown-menu-end dropdown-alerts">
		                    </ul>
		                    <!-- /.dropdown-alerts -->
		                </li>
	                <!-- /.dropdown -->
	                <li class="dropdown">
	                    <a class="dropdown-toggle" data-bs-toggle="dropdown" href="#">
	                        <i class="fa fa-user fa-fw"></i>
	                    </a>
	                    <ul class="dropdown-menu dropdown-menu-end dropdown-user">
	                        <li><a class="dropdown-item" href="myInfoForm"><i class="fa fa-user fa-fw"></i> <c:out value="${sessionScope.usernm}"/></a></li>
	                        <li><a class="dropdown-item" href="myInfoForm?tab=view"><i class="fa fa-sliders fa-fw"></i> <s:message code="nav.myConfig"/></a></li>
	                        <li><hr class="dropdown-divider"></li>
	                        <li><a class="dropdown-item" href="memberLogout"><i class="fa fa-right-from-bracket fa-fw"></i> <s:message code="nav.logout"/></a>
	                        </li>
	                    </ul>
	                    <!-- /.dropdown-user -->
	                </li>
	                <!-- /.dropdown -->
	            </ul>
	            <!-- /.navbar-top-links -->

            <button type="button" class="navbar-toggler" data-bs-toggle="collapse" data-bs-target="#sidebar-nav" aria-controls="sidebar-nav" aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>
        </nav>


            <div class="sidebar" role="navigation">
                <div class="sidebar-nav collapse d-md-block" id="sidebar-nav">
                    <ul id="side-menu">
                        <%-- 사용하는 메뉴를 설정한 순서로 표시한다. 메뉴를 추가하면 UiVO.MENUS와 UiSvc.URLS에도 추가한다 --%>
                        <c:forEach var="menu" items="${ui.menus}">
                        <c:choose>
                        <c:when test="${menu=='board'}">
                        <li>
                            <a href="#"><i class="far fa-copy fa-fw"></i> <s:message code="board.boardName"/><span class="fa arrow"></span></a>
							<ul class="nav-second-level">
                                <li>
                                    <a href="boardList"><s:message code="nav.all"/></a>
                                </li>
                                <c:set var="boardMenuItems" value="${boardMenuList}" scope="request"/>
                                <jsp:include page="boardMenu.jsp"/>
	                        </ul>
                        </li>
                        </c:when>
                        <c:when test="${menu=='sign'}">
                        <li>
                            <a href="#"><i class="fa fa-pen-to-square fa-fw"></i> <s:message code="nav.sign"/> <span class="badge text-bg-danger" data-badge="signCount" <c:if test="${empty menuBadge.signCount or menuBadge.signCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.signCount}"/></span><span class="fa arrow"></span></a>
							<ul class="nav-second-level">
                                <li>
                                    <a href="signDraftTypeSelect"><s:message code="nav.signNew"/></a>
                                </li>
                                <li>
		                            <a href="signDraftList"><s:message code="nav.signDraft"/> </a>
                                </li>
                                <li>
		                            <a href="signApprovalList"><s:message code="nav.signApproval"/> <span class="badge text-bg-danger" data-badge="signCount" <c:if test="${empty menuBadge.signCount or menuBadge.signCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.signCount}"/></span></a>
                                </li>
                                <li>
		                            <a href="signReferenceList"><s:message code="nav.signReference"/></a>
                                </li>
                                <li>
		                            <a href="signReceiveList"><s:message code="nav.signReceive"/></a>
                                </li>
                                <li>
		                            <a href="signDeptList"><s:message code="nav.signDept"/></a>
                                </li>
                                <li>
		                            <a href="signAbsenceList"><s:message code="nav.signAbsence"/></a>
                                </li>
		                        <c:if test='${sessionScope.userrole == "A"}'>
	                                <li>
			                            <a href="adminSignDocList"><s:message code="nav.signAll"/></a>
	                                </li>
		                        </c:if>
	                        </ul>
                        </li>
                        </c:when>
                        <c:when test="${menu=='schedule'}">
                        <li>
                            <a href="scheduleList"><i class="fa fa-calendar-days fa-fw"></i> <s:message code="nav.schedule"/></a>
                        </li>
                        </c:when>
                        <c:when test="${menu=='reserve'}">
                        <li>
                            <a href="reserveList"><i class="fa fa-door-open fa-fw"></i> <s:message code="nav.reserve"/></a>
                        </li>
                        </c:when>
                        <c:when test="${menu=='attend'}">
                        <li>
                            <a href="#"><i class="fa fa-user-clock fa-fw"></i> <s:message code="nav.attend"/><span class="fa arrow"></span></a>
							<ul class="nav-second-level">
                                <li><a href="attendList"><s:message code="nav.attendMy"/></a></li>
                                <li><a href="leaveList"><s:message code="nav.leaveMy"/></a></li>
                                <li><a href="attendTeamList"><s:message code="nav.attendTeam"/></a></li>
	                        </ul>
                        </li>
                        </c:when>
                        <c:when test="${menu=='project'}">
                        <li>
                            <a href="#"><i class="fa fa-diagram-project fa-fw"></i> <s:message code="nav.project"/><span class="fa arrow"></span></a>
							<ul class="nav-second-level">
                                <li><a href="projectList"><s:message code="nav.projectList"/></a></li>
                                <li><a href="myTaskList"><s:message code="nav.myTask"/></a></li>
	                        </ul>
                        </li>
                        </c:when>
                        <c:when test="${menu=='messenger'}">
                        <li>
                            <a href="messenger"><i class="far fa-comments fa-fw"></i> <s:message code="nav.messenger"/> <span id="msgBadge" data-badge="msgCount" class="badge text-bg-danger" <c:if test="${empty menuBadge.msgCount or menuBadge.msgCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.msgCount}"/></span></a>
                        </li>
                        </c:when>
                        <c:when test="${menu=='mail'}">
                        <li>
                            <a href="receiveMailList"><i class="far fa-envelope fa-fw"></i> <s:message code="nav.mail"/> <span class="badge text-bg-danger" data-badge="mailCount" <c:if test="${empty menuBadge.mailCount or menuBadge.mailCount==0}">style="display:none"</c:if>><c:out value="${menuBadge.mailCount}"/></span></a>
                        </li>
                        </c:when>
                        <c:when test="${menu=='contact'}">
                        <li>
                            <a href="contactList"><i class="far fa-address-book fa-fw"></i> <s:message code="nav.contact"/></a>
                        </li>
                        </c:when>
                        </c:choose>
                        </c:forEach>
                       
                        <c:set var="isAdmin" value="${sessionScope.userrole == 'A'}"/>
                        <c:set var="perm" value="${sessionScope.adminperm}"/>
                        <c:if test="${isAdmin or not empty perm}">
	                        <li>
	                            <a href="#"> <s:message code="menu.admin"/></a>
	                        </li>
	                        <c:if test="${isAdmin or fn:contains(perm, 'T') or fn:contains(perm, 'R')}">
	                        <li>
	                            <a href="#"><i class="fa fa-chart-column fa-fw"></i> <s:message code="nav.adminStat"/><span class="fa arrow"></span></a>
	                            <ul class="nav-second-level">
	                                <c:if test="${isAdmin}">
	                                <li><a href="adminStatList"><s:message code="nav.adminStatMain"/></a></li>
	                                <li><a href="adminStatSignList"><s:message code="nav.adminStatSign"/></a></li>
	                                </c:if>
	                                <c:if test="${isAdmin or fn:contains(perm, 'T')}">
	                                <li><a href="adminStatAttendList"><s:message code="nav.adminStatAttend"/></a></li>
	                                </c:if>
	                                <c:if test="${isAdmin or fn:contains(perm, 'R')}">
	                                <li><a href="adminStatReserveList"><s:message code="nav.adminStatReserve"/></a></li>
	                                </c:if>
	                                <c:if test="${isAdmin}">
	                                <li><a href="adminStatSecurityList"><s:message code="nav.adminStatSecurity"/></a></li>
	                                </c:if>
	                            </ul>
	                        </li>
	                        </c:if>
	                        <c:if test="${isAdmin or fn:contains(perm, 'B')}">
	                        <li>
	                            <a href="adminBoardGroupList"><i class="far fa-copy fa-fw"></i> <s:message code="menu.board"/></a>
	                        </li>
	                        </c:if>
	                        <c:if test="${isAdmin or fn:contains(perm, 'O')}">
	                        <li>
	                            <a href="#"><i class="fa fa-sitemap fa-fw"></i> <s:message code="menu.organ"/><span class="fa arrow"></span></a>
	                            <ul class="nav-second-level">
	                                <li>
	                                    <a href="adminDeptTree"><s:message code="menu.dept"/></a>
	                                </li>
	                                <li>
	                                    <a href="adminUser"><s:message code="menu.user"/></a>
	                                </li>
	                            </ul>
	                        </li>
	                        </c:if>
	                        <c:if test="${isAdmin or fn:contains(perm, 'S')}">
                             <li>
                                 <a href="adminSignDocTypeList"><i class="fa fa-pen-to-square fa-fw"></i> <s:message code="nav.adminSign"/></a>
                             </li>
	                        </c:if>
	                        <c:if test="${isAdmin or fn:contains(perm, 'T')}">
                             <li>
                                 <a href="adminLeaveList"><i class="fa fa-user-clock fa-fw"></i> <s:message code="nav.adminLeave"/></a>
                             </li>
	                        </c:if>
	                        <c:if test="${isAdmin or fn:contains(perm, 'R')}">
                             <li>
                                 <a href="adminResourceList"><i class="fa fa-door-open fa-fw"></i> <s:message code="nav.adminResource"/></a>
                             </li>
                             <li>
                                 <a href="adminHolidayList"><i class="fa fa-calendar-xmark fa-fw"></i> <s:message code="nav.adminHoliday"/></a>
                             </li>
	                        </c:if>
	                        <c:if test="${isAdmin}">
                             <li>
                                 <a href="adminAuditList"><i class="fa fa-shield-halved fa-fw"></i> <s:message code="nav.adminAudit"/></a>
                             </li>
                             <li>
                                 <a href="adminMessenger"><i class="far fa-comments fa-fw"></i> <s:message code="nav.adminMessenger"/></a>
                             </li>
                             <li>
                                 <a href="adminSecurity"><i class="fa fa-lock fa-fw"></i> <s:message code="nav.adminSecurity"/></a>
                             </li>
                             <li>
                                 <a href="adminUi"><i class="fa fa-palette fa-fw"></i> <s:message code="nav.adminUi"/></a>
                             </li>
                             <li>
                                 <a href="adminDemo"><i class="fa fa-flask fa-fw"></i> <s:message code="nav.adminDemo"/></a>
                             </li>
	                        </c:if>
	                	</c:if>	        
                    </ul>
                </div>
                <!-- /.sidebar-collapse -->
            </div>
            <!-- /.navbar-static-side -->
            <script nonce="${cspNonce}">document.body.dataset.userno = "<c:out value="${sessionScope.userno}"/>"; document.body.dataset.keep = "<c:out value="${keepHours}"/>";</script>
            <script src="${asset['js/notify.js']}"></script>
            <%-- 이 다음부터 본문. 메뉴를 누르면 여기부터 바꾼다 (module.js) --%>
            <template id="moduleStart"></template>
