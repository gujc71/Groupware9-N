<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<%-- 출퇴근 버튼. today: AttendVO --%>
<div class="card attendCard">
	<div class="card-body d-flex flex-wrap align-items-center gap-3">
		<strong id="attendClock" class="fs-4"></strong>
		<span>${t['출근']} <strong><c:out value="${empty attendToday.starttime ? '--:--' : attendToday.starttime}"/></strong></span>
		<span>${t['퇴근']} <strong><c:out value="${empty attendToday.endtime ? '--:--' : attendToday.endtime}"/></strong></span>
		<c:if test="${not empty attendToday.leave}"><span class="badge text-bg-info"><c:out value="${t[attendToday.leave]}"/></span></c:if>
		<c:if test="${attendToday.late}"><span class="badge text-bg-warning">${t['지각']}</span></c:if>
		<div class="ms-auto d-flex gap-1">
			<button type="button" class="btn btn-primary" data-onclick="fn_attend('start')" <c:if test="${not empty attendToday.starttime}">disabled</c:if>><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> ${t['출근']}</button>
			<button type="button" class="btn btn-outline-primary" data-onclick="fn_attend('end')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#route"/></svg> ${t['퇴근']}</button>
			<a class="btn btn-light" href="attendList">${t['내 근태']}</a>
		</div>
	</div>
</div>
<jsp:useBean id="serverNow" class="java.util.Date"/>
<script nonce="${cspNonce}">
async function fn_attend(type) {
	if (type==="end" && !await fn_confirm(fn_t("퇴근 처리하시겠습니까?"))) return;
	fn_ajax("attendSave", {type: type}).then(fn_refreshPage);
}
(function() {
	const offset = ${serverNow.time} - Date.now();		// 서버 시각으로 표시
	function show() {
		const now = new Date(Date.now() + offset);
		fn_el("#attendClock").textContent = [now.getHours(), now.getMinutes(), now.getSeconds()].map(function(n) { return String(n).padStart(2, "0"); }).join(":");
	}
	show();
	fn_interval(show, 1000);
})();
</script>
