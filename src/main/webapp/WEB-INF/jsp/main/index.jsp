<%@ page language="java" contentType="text/html; charset=UTF-8"    pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>
<head>
    <%@ include file="/WEB-INF/jsp/common/head.jspf"%>
    <link href="${asset['css/index.css']}" rel="stylesheet">
    <link href="${asset['css/groupware.css']}" rel="stylesheet">
    <script src="${asset['js/schedule.js']}"></script>
<script nonce="${cspNonce}">
function fn_moveDate(date){
    fn_get("mainWeekCalendar", {date: date}).then(function(result){
        fn_html("#calenDiv", result);
        calcCalendarHeight();
    });
}
 
// responsive week calendar
function fn_resizeCalendar(x) {
    if (!x.matches || fn_el("#weekDiv > .columnSelected")) return; // max-width: 450px
	// 반응형 시작: 오늘과 다음 날(토요일이면 전날), 오늘이 없으면 처음 이틀을 표시
	const columns = fn_els("#weekDiv > .calendarColumn");
	const inx = Math.max(0, columns.findIndex(function(column) { return column.classList.contains("today"); }));
	columns.slice(Math.min(inx, columns.length-2)).slice(0, 2).forEach(function(column) { column.classList.add("columnSelected"); });
}

fn_ready(function () {
	const x = window.matchMedia("(max-width: 450px)")
	fn_on(x, "change", fn_resizeCalendar); 
	fn_resizeCalendar(x);
	
	calcCalendarHeight();
});

function calcCalendarHeight() {
	const calendars = fn_els(".calendarColumn .card-body");
	let max = 180;
	calendars.forEach(function(el) { max = Math.max(max, parseInt(getComputedStyle(el).height)); });
	calendars.forEach(function(el) { el.style.height = max+"px"; });
}

function fn_prevSlide() {
	fn_slide("previousElementSibling", ".calenSlideButton_left", ".calenSlideButton_right");
}

function fn_nextSlide() {
	fn_slide("nextElementSibling", ".calenSlideButton_right", ".calenSlideButton_left");
}

// 표시하는 이틀을 하루씩 옮긴다. 끝에 닿으면 그 방향의 버튼을 숨긴다
function fn_slide(sibling, button, opposite) {
	const isColumn = function(el) { return el && el.classList.contains("calendarColumn"); };
	const selected = fn_els("#weekDiv > .columnSelected");
	if (sibling==="nextElementSibling") selected.reverse();
	const node = selected.length ? selected[0][sibling] : null;
	if (!isColumn(node)) return;

	node.classList.add("columnSelected");
	selected[selected.length-1].classList.remove("columnSelected");
	if (!isColumn(node[sibling])) fn_show(button, false);
	fn_show(opposite, true);
}
</script>
    
</head>

<body>

    <div id="wrapper">

        <jsp:include page="../common/navigation.jsp" />
        
        <div id="page-wrapper">
            <%-- 표시할 카드와 순서는 화면 설정에서 정한다. 카드를 추가하면 UiVO.CARDS와 IndexCtr에도 추가한다 --%>
            <div class="dashGrid">
                <c:if test="${empty ui.cards}"><div class="dashWide text-muted">${t['표시할 항목이 없습니다.']}</div></c:if>
                <c:forEach var="card" items="${ui.cards}">
                    <c:choose>
                        <c:when test="${card=='calendar'}"><div class="dashWide"><div id="calenDiv" class="row"><jsp:include page="mainWeekCalendar.jsp"/></div></div></c:when>
                        <c:when test="${card=='attend'}"><div class="dashWide"><jsp:include page="../attend/AttendCard.jsp"/></div></c:when>
                        <c:when test="${card=='summary'}"><div class="dashWide"><%@ include file="card/summary.jspf"%></div></c:when>
                        <c:when test="${card=='sign'}"><div class="dashItem"><%@ include file="card/sign.jspf"%></div></c:when>
                        <c:when test="${card=='schedule'}"><div class="dashItem"><%@ include file="card/schedule.jspf"%></div></c:when>
                        <c:when test="${card=='project'}"><div class="dashItem"><%@ include file="card/project.jspf"%></div></c:when>
                        <c:when test="${card=='news'}"><div class="dashItem dashNews"><%@ include file="card/news.jspf"%></div></c:when>
                        <c:when test="${card=='notice'}"><div class="dashItem"><%@ include file="card/notice.jspf"%></div></c:when>
                        <c:when test="${card=='timeline'}"><div class="dashItem"><%@ include file="card/timeline.jspf"%></div></c:when>
                    </c:choose>
                </c:forEach>
            </div>
        </div>
        <!-- /#page-wrapper -->

    </div>
    <!-- /#wrapper -->
    <div class="calendarTooltip"></div>
</body>

</html>