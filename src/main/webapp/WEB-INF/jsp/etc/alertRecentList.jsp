<%@ page language="java" contentType="text/html; charset=UTF-8"    pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

    <c:forEach var="item" items="${alertList}">
        <li>
            <a class="dropdown-item" href="alertRead?alno=<c:out value="${item.alno}"/>" data-url="<c:out value="${item.alurl}"/>" data-onclick="return fn_openAlert('<c:out value="${item.alno}"/>', this.dataset.url)">
                <div>
                    <i class="fa fa-bell fa-fw"></i> [<c:out value="${t[item.altype]}"/>] <c:out value="${item.altype=='필독' ? item.altitle : t.tr(item.altitle)}"/>
                    <span class="float-end text-muted small"><c:out value="${item.insertdate}"/></span>
                </div>
            </a>
        </li>
        <li><hr class="dropdown-divider"></li>
    </c:forEach>
    <c:forEach var="sign" items="${signAlertList}">
        <li>
            <a class="dropdown-item" data-onclick="return fn_openLayer(this.href)" href="signDocRead?docno=<c:out value="${sign.docno}"/>">
                <div>
                    <i class="fa fa-pen-to-square fa-fw"></i> [<c:out value="${t[sign.sltype]}"/>] <c:out value="${sign.doctitle}"/>
                    <span class="float-end text-muted small"><c:out value="${sign.insertdate}"/></span>
                </div>
            </a>
        </li>
        <li><hr class="dropdown-divider"></li>
    </c:forEach>
    <c:forEach var="listview" items="${listview}" varStatus="status">
        <li>
            <a class="dropdown-item" data-onclick="return fn_openLayer(this.href)" href="boardRead?brdno=<c:out value="${listview.brdno}"/>">
                <div>
                    <i class="fa fa-<c:out value="${listview.extfield1}"/> fa-fw"></i> <c:out value="${listview.brdtitle}"/>
                    <span class="float-end text-muted small"><c:out value="${t.tr(listview.brddate)}"/></span>
                </div>
            </a>
        </li>
        <li><hr class="dropdown-divider"></li>
    </c:forEach>
    <li>
        <a class="dropdown-item text-center" href="alertList">
            <strong>See All Alerts</strong>
            <i class="fa fa-angle-right"></i>
        </a>
    </li>                        