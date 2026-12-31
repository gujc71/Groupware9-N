<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
<script nonce="${cspNonce}">
var previewNo = 0;

// 색상, 크기를 바꾸면 이 화면에 바로 적용해서 보여준다. 저장하지 않으면 다른 화면으로 이동할 때 없어진다
function fn_preview() {
	const form = fn_el("#form1"), no = ++previewNo;
	fn_els(".uiColor").forEach(function(el) { el.classList.toggle("active", el.dataset.color === form.color.value); });
	fn_ajax("adminUiPreview", {color: form.color.value, menuTheme: form.menuTheme.value, font: form.font.value, list: form.list.value}).then(function(css) {
		if (no !== previewNo) return;
		fn_el("#uiTheme").textContent = css;
		document.documentElement.dataset.bsTheme = form.menuTheme.value === "dark" ? "dark" : "light";
	});
}

function fn_color(color) {
	fn_el("#color").value = color;
	fn_preview();
}

// 선택한 그림 표시
function fn_image(input) {
	const img = fn_el("#" + input.name + "Img"), file = input.files[0];
	if (!file) return;
	const url = URL.createObjectURL(file);
	img.onload = img.onerror = function() { URL.revokeObjectURL(url); };
	img.src = url;
	fn_show(img, true);
}

// 순서 이동. 저장할 때 화면에 나열한 순서대로 전송된다
function fn_order(button, up) {
	const item = button.closest("li"), other = up ? item.previousElementSibling : item.nextElementSibling;
	if (!other) return;
	if (up) other.before(item);
	else other.after(item);
	button.focus();
}

function fn_uiSave() {
	fn_ajax("adminUiSave", new FormData(fn_el("#form1"))).then(function() {
		fn_alert(fn_t("저장했습니다. 다른 사용자에게는 화면을 이동하거나 새로 고칠 때 적용됩니다."));
		location.reload();
	}, function(error) {
		if (error.status !== 400 && error.status !== 401) fn_alert(fn_t("저장하지 못했습니다."));		// 400, 401은 fn_ajax에서 안내한다
	});
}

async function fn_uiReset() {
	if (!await fn_confirm(fn_t("사이트 이름, 로고, 테마, 메뉴, 첫 화면을 모두 기본값으로 되돌리시겠습니까?"))) return;
	fn_ajax("adminUiDelete").then(function() { location.reload(); });
}
</script>
</head>

<body>

    <div id="wrapper">

		<jsp:include page="/WEB-INF/jsp/common/navigation.jsp" />

        <div id="page-wrapper">
            <h1 class="page-header"><i class="fa fa-palette fa-fw"></i> <s:message code="nav.adminUi"/></h1>

            <form id="form1" name="form1" data-onsubmit="return false" autocomplete="off">
            	<div class="row">
            		<div class="col-xl-6">
            			<div class="card">
            				<div class="card-header">${t['브랜드']}</div>
            				<div class="card-body">
            					<div class="mb-3">
            						<label for="name">${t['사이트 이름']}</label>
            						<input type="text" class="form-control" id="name" name="name" maxlength="30" placeholder="<s:message code="common.projectTitle"/>" value="<c:out value="${ui.name}"/>">
            						<div class="form-text">${t['화면 왼쪽 위, 브라우저 탭, 로그인 화면에 표시합니다. 비워 두면 기본 이름을 씁니다.']}</div>
            					</div>
            					<div class="mb-3">
            						<label for="login">${t['로그인 안내 문구']}</label>
            						<input type="text" class="form-control" id="login" name="login" maxlength="200" value="<c:out value="${ui.login}"/>">
            					</div>
            					<div class="mb-3">
            						<label for="logo">${t['로고']}</label>
            						<div class="fieldLine">
            							<img id="logoImg" class="uiImage" alt="${t['로고']}" src="<c:choose><c:when test="${empty ui.logo}">images/logo.svg</c:when><c:otherwise>siteImage?type=logo&amp;v=<c:out value="${ui.logo}"/></c:otherwise></c:choose>">
            							<input type="file" id="logo" name="logo" accept="image/png,image/jpeg" data-onchange="fn_image(this)">
            							<c:if test="${not empty ui.logo}"><label class="fw-normal"><input type="checkbox" name="logoDelete" value="Y"> ${t['삭제']}</label></c:if>
            						</div>
            						<div class="form-text">${t['PNG, JPG. 2MB 이하. 높이 80픽셀로 줄여서 저장합니다. 올리지 않으면 기본 로고를 씁니다.']}</div>
            					</div>
            					<div>
            						<label for="favicon">${t['파비콘']}</label>
            						<div class="fieldLine">
            							<img id="faviconImg" class="uiImage" alt="${t['파비콘']}" src="<c:choose><c:when test="${empty ui.favicon}">images/favicon.png</c:when><c:otherwise>siteImage?type=favicon&amp;v=<c:out value="${ui.favicon}"/></c:otherwise></c:choose>">
            							<input type="file" id="favicon" name="favicon" accept="image/png,image/jpeg" data-onchange="fn_image(this)">
            							<c:if test="${not empty ui.favicon}"><label class="fw-normal"><input type="checkbox" name="faviconDelete" value="Y"> ${t['삭제']}</label></c:if>
            						</div>
            						<div class="form-text">${t['브라우저 탭의 아이콘. 정사각형 그림을 권장합니다. 올리지 않으면 기본 아이콘을 씁니다.']}</div>
            					</div>
            				</div>
            			</div>
            		</div>

            		<div class="col-xl-6">
            			<div class="card">
            				<div class="card-header">${t['테마']}</div>
            				<div class="card-body">
            					<div class="mb-3">
            						<label for="color">${t['대표 색상']}</label>
            						<div class="uiColors">
            							<c:forTokens var="item" items="${defaultColor}:파랑,#4f46e5:남보라,#0f766e:청록,#2e7d32:초록,#c2410c:주황,#475569:회색" delims=",">
            								<c:set var="code" value="${fn:substringBefore(item, ':')}"/>
            								<button type="button" class="uiColor ${code==ui.color ? 'active' : ''}" data-color="${code}" style="background:${code}" title="${t[fn:substringAfter(item, ':')]}" aria-label="${t[fn:substringAfter(item, ':')]}" data-onclick="fn_color(this.dataset.color)"></button>
            							</c:forTokens>
            							<input type="color" class="form-control form-control-color" id="color" name="color" title="${t['직접 선택']}" value="<c:out value="${ui.color}"/>" data-onchange="fn_preview()">
            						</div>
            						<div class="form-text">${t['버튼, 링크, 선택 표시에 씁니다. 글자는 읽기 쉽도록 밝기를 자동으로 맞춥니다. 승인, 반려 같은 상태 색상은 바뀌지 않습니다.']}</div>
            					</div>
            					<div class="mb-3">
            						<label for="menuTheme">${t['화면 밝기']}</label>
            						<select class="form-select w-auto" id="menuTheme" name="menuTheme" data-onchange="fn_preview()">
            							<option value="light">${t['밝게']}</option>
            							<option value="dark" <c:if test="${ui.menuTheme=='dark'}">selected</c:if>>${t['어둡게']}</option>
            						</select>
            						<div class="form-text">${t['어둡게 하면 작성자가 글자색을 지정한 글과 메일은 읽기 쉽도록 흰 바탕에 표시합니다.']}</div>
            					</div>
            					<div class="mb-3">
            						<label for="font">${t['글자 크기']}</label>
            						<select class="form-select w-auto" id="font" name="font" data-onchange="fn_preview()">
            							<option value="S" <c:if test="${ui.font=='S'}">selected</c:if>>${t['작게']}</option>
            							<option value="M" <c:if test="${ui.font=='M'}">selected</c:if>>${t['보통']}</option>
            							<option value="L" <c:if test="${ui.font=='L'}">selected</c:if>>${t['크게']}</option>
            						</select>
            					</div>
            					<div>
            						<label for="list">${t['목록 간격']}</label>
            						<select class="form-select w-auto" id="list" name="list" data-onchange="fn_preview()">
            							<option value="S" <c:if test="${ui.list=='S'}">selected</c:if>>${t['좁게']}</option>
            							<option value="M" <c:if test="${ui.list=='M'}">selected</c:if>>${t['보통']}</option>
            							<option value="L" <c:if test="${ui.list=='L'}">selected</c:if>>${t['넓게']}</option>
            						</select>
            						<div class="form-text">${t['게시판, 전자결재, 메일 등의 목록']}</div>
            					</div>
            				</div>
            			</div>
            		</div>

            		<div class="col-xl-6">
            			<div class="card">
            				<div class="card-header">${t['메뉴']}</div>
            				<div class="card-body">
            					<ul class="uiOrder">
            						<c:forEach var="item" items="${ui.on}">
            							<c:set var="itemType" value="menu"/><c:set var="itemCode" value="${item.key=='board' ? 'board.boardName' : 'nav.'.concat(item.key)}"/>
            							<%@ include file="orderItem.jspf"%>
            						</c:forEach>
            					</ul>
            					<div class="form-text">${t['끈 메뉴는 관리자를 포함해 아무도 열 수 없고 알림, 첫 화면에서도 빠집니다. 자료는 지워지지 않으므로 다시 켜면 그대로 쓸 수 있습니다. 관리자 메뉴의 관리 화면은 계속 열 수 있습니다.']}</div>
            					<div class="form-text">${t['메일을 끄면 새 메일을 가져오지 않습니다. 이미 예약한 메일은 발송합니다.']}</div>
            				</div>
            			</div>
            		</div>

            		<div class="col-xl-6">
            			<div class="card">
            				<div class="card-header">${t['첫 화면']}</div>
            				<div class="card-body">
            					<ul class="uiOrder">
            						<c:forEach var="item" items="${ui.home}">
            							<c:set var="itemType" value="home"/><c:set var="itemCode" value="${'ui.card.'.concat(item.key)}"/>
            							<%@ include file="orderItem.jspf"%>
            						</c:forEach>
            					</ul>
            					<div class="form-text">${t['위에서부터 차례로 표시합니다. 관련 메뉴를 끄면 여기에서 켜도 표시하지 않습니다.']}</div>
            				</div>
            			</div>
            		</div>
            	</div>

            	<div class="btnBar">
            		<button type="button" class="btn btn-light me-auto" data-onclick="fn_uiReset()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#undo"/></svg> ${t['모두 기본값으로']}</button>
            		<button type="button" class="btn btn-primary" data-onclick="fn_uiSave()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#save"/></svg> <s:message code="common.btnSave"/></button>
            	</div>
            </form>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
</body>

</html>
