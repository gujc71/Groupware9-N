// 일정 화면(월, 주, 일)의 공통 기능

// ---------- 마우스를 올리면 요약을 표시
function calendarDayMouseover(event, ssno, cddate) {
	if (!ssno) return;		// 공휴일
	const tooltip = fn_el(".calendarTooltip");
	const x = event.clientX, y = event.clientY;
	
	fn_show(tooltip, true);
	placeTooltip(tooltip, x, y);
	
	const key = ssno + "/" + cddate;	// 반복 일정은 날짜마다 내용이 다르다
	if (tooltip.dataset.key===key) return;
	tooltip.dataset.key = key;
	tooltip.replaceChildren();
	fn_get("scheduleSummary", { ssno : ssno, cddate : cddate }).then(function(result) {
		if (tooltip.dataset.key!==key) return;
		fn_html(tooltip, result);
		placeTooltip(tooltip, x, y);
	});
}

// 화면 밖으로 나가지 않도록 마우스 옆에 배치
function placeTooltip(tooltip, x, y) {
	const maxLeft = document.documentElement.clientWidth - tooltip.offsetWidth - 5;
	const maxTop = document.documentElement.clientHeight - tooltip.offsetHeight - 5;
	tooltip.style.left = Math.max(0, Math.min(x + 12, maxLeft)) + "px";
	tooltip.style.top = Math.max(0, Math.min(y + 12, maxTop)) + "px";
}

function calendarDayMouseout() {
	fn_show(".calendarTooltip", false);
}

// ---------- 외부 캘린더
function fn_ical() {
	fn_get("scheduleIcal").then(function(result) { fn_showPopup("#popupIcal", result); });
}
async function fn_icalKey(use, msg) {
	if (msg && !await fn_confirm(msg)) return;
	fn_ajax("scheduleIcalSave", {use: use}).then(function(result) { fn_html("#popupIcal", result); });
}
function fn_icalImport() {
	const file = fn_el("#icsFile").files[0];
	if (!file) {
		fn_alert(fn_t(".ics 파일을 선택해 주세요."));
		return;
	}
	const form = new FormData();
	form.append("uploadfile", file);
	fn_ajax("scheduleImport", form).then(function(result) {
		fn_alert(result.msg);
		fn_refreshPage();
	});
}
