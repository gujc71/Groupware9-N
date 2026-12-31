<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
        <div class="modal-dialog modal-lg">
            <div class="modal-content">
                <div class="modal-header"><h4 class="modal-title">${t['외부 캘린더']}</h4><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button></div>
                <div class="modal-body">
                	<h5>${t['내보내기']}</h5>
                	<p>${t['구글 캘린더(다른 캘린더 &gt; URL로 추가), 아웃룩, 아이폰의 구독 캘린더에 아래 주소를 등록하면 볼 수 있는 일정이 표시됩니다.']}</p>
                	<c:choose>
                		<c:when test="${empty feedUrl}"><button type="button" class="btn btn-primary" data-onclick="fn_icalKey('Y')">${t['구독 주소 만들기']}</button></c:when>
                		<c:otherwise>
                			<div class="input-group mb-2"><input type="text" class="form-control" id="feedUrl" readonly value="<c:out value="${feedUrl}"/>" aria-label="${t['구독 주소']}" data-onclick="fn_selectText(this)">
                				<button type="button" class="btn btn-light" data-onclick="fn_copy('#feedUrl')"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#copy"/></svg> ${t['복사']}</button></div>
                			<div class="form-text mb-2">${t['주소를 아는 사람은 누구나 일정을 볼 수 있으므로 다른 사람에게 알려주지 마세요. 구글처럼 외부 서비스에서 구독하려면 인터넷에서 이 서버에 접속할 수 있어야 합니다.']}</div>
                			<button type="button" class="btn btn-light" data-onclick="fn_icalKey('Y', '${t['기존 주소로는 더 이상 구독할 수 없습니다. 새로 만드시겠습니까?']}')">${t['새 주소로 바꾸기']}</button>
                			<button type="button" class="btn btn-light" data-onclick="fn_icalKey('N', '${t['구독을 중지하시겠습니까?']}')">${t['사용 안 함']}</button>
                		</c:otherwise>
                	</c:choose>
                	<h5 class="mt-4">${t['가져오기']}</h5>
                	<p>${t['다른 캘린더에서 내보낸 .ics 파일을 개인 일정으로 저장합니다.']}</p>
                	<div class="input-group"><input type="file" class="form-control" id="icsFile" accept=".ics,text/calendar" aria-label="${t['ics 파일']}"><button type="button" class="btn btn-primary" data-onclick="fn_icalImport()">${t['가져오기']}</button></div>
                </div>
            </div>
        </div>
