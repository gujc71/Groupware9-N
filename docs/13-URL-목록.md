# 13. 주소 목록

context path는 `/groupware9`. 화면과 처리 주소 238개.

- **화면**: HTML(JSP)을 돌려준다. 별창과 Ajax로 넣는 조각도 포함한다.
- **처리**: POST로 처리하고 화면으로 이동하거나 조각을 돌려준다.
- **자료**: JSON이나 글자, 파일을 돌려준다.
- 자료를 바꾸는 주소는 [03](03-공통기능-보안.md) 2절의 이름 규칙(Save, Delete, Send …)을 따라야 CSRF 보호를 받는다.
- 로그인 없이 여는 주소와 권한은 [03](03-공통기능-보안.md), [11](11-관리자.md) 1절을 본다. WebSocket은 `/messengerWs`.

## 첫 화면, 로그인, 내 정보

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `/` | 화면 | 첫 화면 |
| GET | `index` | 화면 | 첫 화면 |
| GET | `mainWeekCalendar` | 화면 | 첫 화면의 주간 달력 |
| GET | `memberLogin` | 화면 | 로그인 화면 |
| POST | `memberLoginProcess` | 처리 | 로그인 처리. |
| GET | `loginOtp` | 화면 | 2단계 인증: 비밀번호를 확인한 뒤에 인증번호를 입력하는 화면. 인증 앱을 등록하지 않은 계정은 여기에서 등록한다. |
| POST | `loginOtpProcess` | 처리 | 인증번호 확인 |
| GET | `passwordChange` | 화면 | 임시 비밀번호로 로그인한 경우의 비밀번호 변경. |
| GET | `accountStatus` | 화면 | 승인 대기/비활성 계정 안내. 다시 확인했을 때 승인되었으면 로그인 처리. |
| GET | `demoUserList` | 화면 | 데모 계정 목록. 데모 계정이나 관리자로 로그인한 경우에만 조회된다. |
| POST | `demoSwitch` | 자료 | 데모 계정으로 전환. 관리자로 돌아가려면 다시 로그인해야 한다. |
| GET | `sessionCheck` | 자료 | 로그인 상태 확인 및 세션 유지. 로그인하지 않았으면 LoginInterceptor에서 401을 반환한다. |
| GET | `memberLogout` | 화면 | 로그아웃. |
| GET | `noAuthMessage` | 화면 | 권한 없음 안내 |
| GET | `myInfoForm` | 화면 | 내정보와 개인 설정. tab: info, security, alert, view, mail |
| POST | `myInfoSave` | 처리 | 내 정보 저장 |
| POST | `myConfigSave` | 자료 | 개인 설정 저장. alertOn: 화면에 표시할 알림. 언어(lang)는 LocaleChangeInterceptor가 바로 적용한다. |
| POST | `myPasswordSave` | 자료 | 비밀번호 변경. 현재 비밀번호가 맞아야 한다. 이 로그인만 유지하고 다른 기기의 로그인은 끝낸다. (LoginInterceptor) |
| GET | `memberSearch` | 화면 | 직원 조회 |

## 공통: 선택창, 파일, 알림

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| POST | `editorImageUpload` | 자료 | 웹에디터의 본문 이미지 업로드 처리. 이미지가 아닌 파일은 저장하지 않는다. ({"url": "..."} 반환) |
| GET | `fileDownload` | 자료 | 파일(첨부파일, 이미지등) 다운로드. |
| GET | `alertList` | 화면 | 전체 알림 |
| GET | `alertRecentList` | 화면 | 상단 알림 목록(종류마다 5건) |
| GET | `alertRead` | 화면 | 알림을 읽음 처리하고 해당 화면으로 이동. |
| POST | `alertReadAllSave` | 처리 | 결재와 게시판을 제외한 알림을 모두 읽음 처리. |
| GET | `adminAuditList` | 화면 | 감사 기록. 기간이 없으면 최근 7일 |
| GET | `userPostList` | 화면 | 사용자가 쓴 글 |
| GET | `deptSelect` | 화면 | 부서 선택창 |
| GET | `userSelect` | 화면 | 직원 한 명 선택창 |
| GET | `userSelectList` | 화면 | 부서의 직원(한 명 선택) |
| GET | `userMultiSelect` | 화면 | 직원 여러 명 선택창 |
| GET | `signPathSelect` | 화면 | 결재경로 선택창 |
| GET | `userMultiSelectList` | 화면 | 부서의 직원(여러 명 선택) |
| GET | `userNameList` | 자료 | 직원 이름 자동 완성에 쓰는 전체 직원. 화면에서 한 번만 받아서 거른다. (groupware.js의 fn_userComplete) |

## 게시판

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `boardList` | 화면 | 게시물 목록 |
| GET | `boardForm` | 화면 | 글쓰기, 수정 |
| POST | `boardSave` | 처리 | 글 저장. |
| GET | `boardTempList` | 화면 | 임시저장한 내 글. |
| GET | `boardReserveList` | 화면 | 예약한 내 글. |
| GET | `boardReaderList` | 화면 | 필독 글을 읽은 사람과 읽지 않은 사람. 글쓴이와 관리자만 |
| POST | `boardReaderSend` | 자료 | 읽지 않은 사람에게 다시 알린다. |
| GET | `boardRead` | 화면 | 글 읽기. |
| POST | `boardDelete` | 처리 | 글 삭제. |
| GET | `boardGroupTree` | 자료 | 게시판 트리. |
| POST | `boardLikeSave` | 자료 | 좋아요 저장. |
| POST | `boardReplySave` | 처리 | 댓글 저장. |
| POST | `boardReplyDelete` | 자료 | 댓글 삭제. |

## 전자결재

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `adminSignDocTypeList` | 화면 | 결재 양식 목록 |
| GET | `adminSignDocTypeForm` | 화면 | 결재 양식 쓰기 |
| POST | `adminSignDocTypeSave` | 처리 | 결재 양식 저장 |
| POST | `adminSignFieldCheck` | 자료 | 입력항목 확인. 미리보기용 잘못되었으면 msg |
| POST | `adminSignDocTypeDelete` | 처리 | 결재 양식 삭제 |
| GET | `signDraftList` | 화면 | 내가 기안한 문서 |
| GET | `signApprovalList` | 화면 | 결재할 문서와 결재한 문서 |
| GET | `signReferenceList` | 화면 | 참조/공람 문서 리스트. |
| GET | `signReceiveList` | 화면 | 수신 문서 리스트: 우리 부서가 받은 문서. |
| GET | `signDeptList` | 화면 | 부서 문서 리스트: 우리 부서가 기안해서 완료된 문서 중 공개 양식. |
| GET | `adminSignDocList` | 화면 | 전체 문서 리스트: 관리자용. |
| GET | `signDraftTypeSelect` | 화면 | 기안하기: 양식 선택 |
| GET | `signDocForm` | 화면 | 신규(dtno), 수정(docno), 재기안(copyno). |
| GET | `signAutoPath` | 자료 | 금액에 맞는 자동 결재선. 규칙이 없으면 빈 값 |
| POST | `signDocSave` | 처리 | 문서 임시저장, 상신 |
| GET | `signDocRead` | 화면 | 문서 읽기 |
| GET | `signDocPrint` | 화면 | 인쇄용 화면. 본문을 iframe 없이 출력하므로 CSP로 스크립트와 style 태그를 막는다. (본문이 결재란을 바꿔 보이지 못하도록) |
| POST | `signDocDelete` | 처리 | 삭제. 결재 시작 전의 본인 문서 또는 관리자(사유 필수). |
| POST | `signApprovalSave` | 처리 | 승인, 전결, 반려, 보류 |
| POST | `signApprovalBatch` | 처리 | 일괄 승인. doc: 문서번호:버전. 목록을 연 뒤에 바뀐 문서는 처리하지 않는다. |
| POST | `signCommentSave` | 처리 | 의견. |
| POST | `signRemindSave` | 처리 | 재촉: 기안자가 지금 결재할 차례인 사람에게 다시 알린다. |
| POST | `signReceiveSave` | 처리 | 수신 문서 처리: 접수, 처리 완료, 반송. |
| POST | `signLineSave` | 처리 | 결재선 변경: 관리자용. 결재자의 퇴사 등으로 멈춘 문서를 처리한다. |
| POST | `signDocCancel` | 처리 | 회수. |
| GET | `signAbsenceList` | 화면 | 부재 설정. |
| GET | `signAbsenceForm` | 화면 | 부재 등록 화면 |
| POST | `signAbsenceSave` | 처리 | 부재 저장 |
| POST | `signAbsenceDelete` | 처리 | 부재 삭제 |
| GET | `signPathList` | 자료 | 등록된 결재선. |
| POST | `signPathSave` | 자료 | 자주 쓰는 결재선 저장 |
| POST | `signPathDelete` | 자료 | 자주 쓰는 결재선 삭제 |

## 일정, 공휴일

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `adminHolidayList` | 화면 | 공휴일 관리 |
| POST | `adminHolidaySave` | 처리 | 추가. every=Y면 매년 |
| POST | `adminHolidayDelete` | 처리 | 공휴일 삭제 |
| GET | `scheduleList` | 화면 | 일정 달력 |
| GET | `scheduleForm` | 화면 | 일정 쓰기. one=Y면 반복 일정에서 cddate의 회차만 수정 |
| POST | `scheduleSave` | 처리 | 일정 저장 |
| GET | `scheduleBusy` | 자료 | 참석자와 자원의 빈 시간. 일정의 내용은 보내지 않는다. |
| POST | `scheduleReplySave` | 처리 | 참석 여부 회신. sastatus 1:수락, 2:거절 |
| GET | `scheduleSummary` | 화면 | 일정 요약(툴팁) |
| GET | `scheduleRead` | 화면 | 일정 읽기 |
| POST | `scheduleDelete` | 처리 | 삭제. cddate가 있으면 그 회차만 삭제한다. |
| GET | `scheduleIcal` | 화면 | 구독 주소와 가져오기 화면(팝업). |
| POST | `scheduleIcalSave` | 처리 | 구독 주소를 새로 만들거나(use=Y) 없앤다. 예전 주소는 바로 쓸 수 없게 된다. |
| GET | `calendarFeed` | 자료 | 구글 캘린더, 아웃룩 등에서 읽어 가는 주소. 로그인하지 않으므로 키로 사용자를 확인한다. |
| POST | `scheduleImport` | 자료 | .ics 파일 가져오기. 개인 일정으로 저장한다. |

## 자원 예약

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `reserveList` | 화면 | 자원 예약 시간표와 내 예약 |
| GET | `reserveForm` | 화면 | 예약 등록/수정. 다른 사람의 예약은 내용만 보여준다. |
| POST | `reserveSave` | 처리 | 예약 저장 |
| POST | `reserveDelete` | 처리 | 예약 취소 |
| GET | `adminResourceList` | 화면 | 자원 관리 |
| GET | `adminResourceForm` | 화면 | 자원 쓰기 |
| POST | `adminResourceSave` | 처리 | 자원 저장 |
| POST | `adminResourceDelete` | 처리 | 자원 삭제 |

## 근태, 휴가

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| POST | `attendSave` | 자료 | 출근(type=start), 퇴근(type=end). |
| GET | `attendList` | 화면 | 월별 근태. userno가 있으면 부서원의 근태 |
| GET | `attendTeamList` | 화면 | 부서 근무현황. 부서장과 관리자 |
| POST | `attendEditSave` | 자료 | 출퇴근 정정. 부서장(본인 제외)과 관리자. |
| GET | `leaveList` | 화면 | 연차 현황. userno가 있으면 부서원의 연차 |
| GET | `adminLeaveList` | 화면 | 연차 관리: 모든 사용자의 연차와 근무 시간 설정 |
| POST | `adminLeaveSave` | 자료 | 연차 조정. 여러 사용자를 한 번에 조정할 수 있다. |
| POST | `adminLeaveDelete` | 자료 | 연차 조정 삭제 |
| POST | `adminAttendConfigSave` | 자료 | 근무 시간 설정. |

## 프로젝트

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `projectList` | 화면 | 참여 프로젝트 리스트. 관리자는 전체를 볼 수 있다. |
| GET | `projectForm` | 화면 | 프로젝트 쓰기 |
| POST | `projectSave` | 처리 | 프로젝트 저장 |
| GET | `projectRead` | 화면 | 읽기: 업무 보드. |
| POST | `projectDelete` | 처리 | 프로젝트 삭제 |
| POST | `taskSave` | 자료 | 업무 저장. |
| POST | `taskMove` | 자료 | 업무 단계 이동. |
| POST | `taskDelete` | 자료 | 업무 삭제. |
| GET | `taskRead` | 화면 | 업무 읽기: 상세, 하위 업무, 첨부, 댓글과 변경 이력. |
| POST | `taskLinkSave` | 자료 | 선행 업무 연결과 해제. |
| POST | `taskLinkDelete` | 자료 | 선행 업무 해제 |
| POST | `taskTimeSave` | 자료 | 투입 시간. 본인의 시간만 등록하고 삭제한다. |
| POST | `taskTimeDelete` | 자료 | 투입 시간 삭제 |
| POST | `projectMilestoneSave` | 자료 | 마일스톤: 프로젝트 등록자와 관리자가 관리한다. |
| POST | `projectMilestoneDelete` | 자료 | 마일스톤 삭제 |
| GET | `projectTemplateList` | 화면 | 템플릿 목록. |
| POST | `projectTemplateSave` | 자료 | 프로젝트를 템플릿으로 저장. 참여자와 관리자. |
| POST | `projectTemplateDelete` | 자료 | 템플릿 삭제: 등록자와 관리자. |
| POST | `taskReplySave` | 자료 | 업무 댓글. |
| POST | `taskReplyDelete` | 자료 | 업무 댓글 삭제 |
| POST | `taskFileSave` | 자료 | 업무 첨부파일 등록 |
| POST | `taskFileDelete` | 자료 | 첨부 삭제: 올린 사람, 담당자, 업무 등록자와 관리자. |
| GET | `myTaskList` | 화면 | 내 업무: 모든 프로젝트의 담당 업무(mine=created면 등록한 업무). |

## 메신저, 푸시

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `adminMessenger` | 화면 | 메신저 관리 |
| POST | `adminMessengerSave` | 자료 | 메신저 운영 설정 저장 |
| POST | `adminMessengerRequestSave` | 자료 | 메시지 열람 신청 |
| POST | `adminMessengerApprove` | 자료 | 열람 신청 승인, 반려 |
| GET | `adminMessengerAuditList` | 화면 | 승인된 메시지 조회. |
| GET | `messenger` | 화면 | 메신저 화면 |
| GET | `messengerRooms` | 자료 | 대화방 목록. 50개씩: {rooms, hasMore}. mrno가 있으면 그 방만 |
| POST | `messengerRoomSave` | 자료 | 대화방 생성. |
| POST | `messengerSelfSave` | 자료 | 나와의 대화 열기 |
| POST | `messengerSourceSave` | 자료 | 부서(D)와 프로젝트(P)의 대화방. 부서번호가 없으면 내 부서 |
| POST | `messengerInviteSave` | 자료 | 초대 |
| POST | `messengerMemberDelete` | 자료 | 나가기. |
| POST | `messengerKickDelete` | 자료 | 내보내기. |
| POST | `messengerManagerSave` | 자료 | 방장 위임 |
| POST | `messengerTitleSave` | 자료 | 대화방 이름 변경 |
| POST | `messengerInviteynSave` | 자료 | 초대 권한 변경 |
| POST | `messengerNoticeSave` | 자료 | 공지 등록. mmno가 없으면 공지를 내린다. |
| POST | `messengerMineSave` | 자료 | 나만의 설정: 알림(alertyn), 고정(pinyn), 숨기기(hide) |
| POST | `messengerStatusSave` | 자료 | 나의 상태. 비우면 자동(접속, 일정, 휴가) |
| GET | `messengerMessages` | 자료 | 메시지 50건: {messages, hasOld, hasNew}. info=Y면 방과 참여자, 공지도 함께 보낸다. 읽음 처리는 화면에서 따로 요청한다. |
| GET | `messengerInfo` | 자료 | 대화방 정보와 참여자 |
| POST | `messengerSend` | 자료 | 메시지 전송. clientid가 같으면 다시 보내도 한 번만 저장한다. |
| POST | `messengerEditSave` | 자료 | 메시지 수정 |
| POST | `messengerMessageDelete` | 자료 | 메시지 회수. |
| POST | `messengerReactSave` | 자료 | 반응 등록, 취소 |
| POST | `messengerMarkSave` | 자료 | 책갈피 등록, 취소 |
| POST | `messengerForwardSend` | 자료 | 다른 대화방으로 전달. mrnos: 콤마 구분 |
| POST | `messengerShareSend` | 자료 | 다른 화면(게시글, 결재, 일정, 업무)의 주소 공유. |
| POST | `messengerReadSave` | 자료 | 읽음 처리하고, 다른 참여자의 화면에서 안 읽은 수를 줄이도록 알린다. mmno: 화면에 표시한 마지막 메시지 |
| GET | `messengerSearch` | 자료 | 대화 검색, 파일 모아보기, 책갈피. 30건씩: {messages, hasOld} |
| GET | `messengerReserveList` | 자료 | 예약한 메시지 |
| POST | `messengerReserveSave` | 자료 | 메시지 예약, 수정 |
| POST | `messengerReserveDelete` | 자료 | 예약 삭제 |
| POST | `messengerFileSend` | 자료 | 파일 보내기 |
| GET | `messengerThumb` | 자료 | 대화에 표시하는 작은 그림. 없으면 원본 |
| GET | `messengerImage` | 자료 | 크게 보기. |
| GET | `messengerProjects` | 자료 | 참여 중인 프로젝트. 저장은 /taskSave를 사용한다. |
| GET | `messengerProjectMembers` | 자료 | 프로젝트 참여자(업무 담당자 선택) |
| GET | `sw.js` | 자료 | 서비스 워커는 있는 폴더의 아래만 담당하므로 js/ 밖의 주소로 보낸다. 로그인하지 않아도 받을 수 있다. |
| GET | `manifest.json` | 자료 | PWA 정보 |
| GET | `pushKey` | 자료 | 푸시 공개키 |
| POST | `pushSubSave` | 자료 | 푸시 등록 |
| POST | `pushSubDelete` | 자료 | 푸시 해제 |

## 메일

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `mailAccountList` | 화면 | 메일 계정 설정은 개인 설정의 탭에 있다. 알림에서 이 주소로 이동한다. |
| GET | `mailAccountForm` | 화면 | 메일 계정 등록, 수정. 한 사람에 하나 |
| POST | `mailAccountSave` | 처리 | 메일 계정 저장(접속 확인) |
| POST | `mailAccountDelete` | 처리 | 메일 계정 삭제 |
| GET | `receiveMailList` | 화면 | 메일함. folder: 메일함 이름. 없으면 받은 메일. 목록은 화면에서 채운다. |
| GET | `mailRead` | 화면 | 읽기. 원문은 화면에서 받는다(mailRaw). |
| POST | `mailFolderList` | 자료 | 메일함 목록과 안 읽은 수 |
| POST | `mailSync` | 자료 | 메일함에서 달라진 것. min, next: 받아 둔 범위 |
| POST | `mailOlder` | 자료 | 이전 메일 목록 |
| POST | `mailSearch` | 자료 | 메일 서버에서 검색 |
| GET | `mailRaw` | 자료 | 메일 원문. 공용 PC의 디스크에 남지 않도록 브라우저가 캐시하지 않게 한다. (보관은 js/mail.js에서 한다) |
| POST | `mailFlagSave` | 자료 | 읽음, 별표. flag: seen, flagged |
| POST | `mailMove` | 자료 | 메일 이동 |
| POST | `mailDelete` | 자료 | 삭제. 휴지통에 있는 메일이면 완전히 삭제한다. |
| POST | `mailFolderSave` | 자료 | 메일함 추가, 이름 변경. folder: 이름을 바꿀 메일함 |
| POST | `mailFolderDelete` | 자료 | 메일함 삭제 |
| GET | `mailForm` | 화면 | 쓰기. to: 받는 사람을 지정한 새 메일 mode: reply 답장, replyall 전체 답장, forward 전달. 원래 메일(emino, folder, uidvalidity, uid)은 화면에서 읽어서 인용한다. |
| POST | `mailSend` | 자료 | 메일 보내기 |

## 주소록

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `contactList` | 화면 | 주소록 목록 |
| GET | `contactRead` | 화면 | 연락처 읽기 |
| GET | `contactForm` | 화면 | 연락처 쓰기 |
| POST | `contactSave` | 처리 | 연락처 저장 |
| POST | `contactDelete` | 처리 | 연락처 삭제 |
| GET | `contactSelect` | 화면 | 메일 받는 사람 선택(팝업). 조직도와 주소록 탭. 사람은 메일 쓰기 화면이 받아 둔 목록(contactSelectList)에서 보여준다. |
| GET | `contactSelectList` | 자료 | 메일을 보낼 수 있는 직원과 연락처 전체. 화면에서 한 번만 받아서 거른다. (mail.js의 fn_mailRecipient) |

## 관리자

| 방식 | 주소 | 결과 | 설명 |
|---|---|---|---|
| GET | `adminBoardGroupList` | 화면 | 게시판 관리 |
| POST | `adminBoardGroupSave` | 자료 | 게시판 저장 |
| GET | `adminBoardGroupRead` | 자료 | 게시판 그룹 읽기. |
| POST | `adminBoardGroupDelete` | 자료 | 게시판 그룹 삭제. |
| GET | `adminDemo` | 화면 | 데모 데이터 화면 |
| POST | `adminDemoSave` | 자료 | 데모 데이터 생성 |
| POST | `adminDemoDelete` | 자료 | 데모 데이터만 삭제 |
| POST | `adminDemoDeleteAll` | 자료 | 모든 데이터 삭제. 되돌릴 수 없으므로 화면에서 확인을 받은 뒤 호출한다. |
| GET | `adminDeptTree` | 화면 | 부서 관리 |
| POST | `adminDeptSave` | 자료 | 부서 등록. |
| GET | `adminDeptRead` | 자료 | 부서 정보(하나). |
| POST | `adminDeptDelete` | 자료 | 부서 삭제. |
| GET | `adminUser` | 화면 | 사용자 관리 |
| GET | `adminUserList` | 화면 | 부서의 직원 목록 |
| POST | `adminUserSave` | 처리 | 사용자 저장. 신규 사용자는 저장 전에 중복 확인 |
| POST | `adminUserPasswordSave` | 자료 | 비밀번호 초기화. 임시 비밀번호는 이 화면에서만 볼 수 있고, 다음에 로그인할 때 바꿔야 한다. 잠긴 계정도 풀리고, 이미 로그인한 기기에서는 로그아웃된다. |
| POST | `adminUserOtpDelete` | 자료 | 2단계 인증 초기화. 휴대폰을 바꿔서 로그인하지 못하는 경우에 사용한다. 다음에 로그인할 때 인증 앱을 다시 등록한다. |
| GET | `adminUserHistList` | 자료 | 인사 변경 이력. |
| GET | `adminUserExcelForm` | 자료 | 직원 일괄 등록용 엑셀 양식. |
| POST | `adminUserExcelSave` | 자료 | 엑셀로 직원 일괄 등록. 오류가 있으면 아무것도 저장하지 않고 오류 목록을 반환한다. |
| POST | `adminUserApprove` | 처리 | 승인 대기 계정 승인. |
| GET | `adminUserIdCheck` | 자료 | ID 중복 확인. |
| GET | `adminUserRead` | 자료 | 사용자 조회. |
| POST | `adminUserDelete` | 처리 | 사용자 삭제. |
| GET | `adminSecurity` | 화면 | 보안 설정 |
| POST | `adminSecuritySave` | 자료 | 저장. otp: Y면 모든 계정이 로그인할 때 인증번호를 입력한다. |
| GET | `adminStatList` | 화면 | 종합 현황 |
| GET | `adminStatSignList` | 화면 | 전자결재. 기간이 없으면 최근 3개월 |
| GET | `adminStatAttendList` | 화면 | 근태, 연차. 기간이 없으면 최근 3개월 |
| GET | `adminStatReserveList` | 화면 | 자원 예약. 기간이 없으면 최근 3개월 |
| GET | `adminStatSecurityList` | 화면 | 보안. 기간이 없으면 최근 30일 |
| GET | `adminUi` | 화면 | 화면 설정 |
| POST | `adminUiPreview` | 자료 | 저장하기 전에 볼 테마의 CSS. |
| POST | `adminUiSave` | 자료 | 저장. menuKeys, homeKeys: 화면에 나열한 순서, menuOn, homeOn: 그중 사용하는 것. |
| POST | `adminUiDelete` | 자료 | 모두 기본값으로. |
| GET | `siteImage` | 자료 | 로고와 파비콘. 로그인 화면에도 표시하므로 로그인하지 않아도 볼 수 있다. 바꾸면 주소(v)가 달라지므로 하루 동안 보관하게 한다. |
