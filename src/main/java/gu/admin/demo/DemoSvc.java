package gu.admin.demo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import gu.admin.board.BoardGroupSvc;
import gu.admin.board.BoardGroupVO;
import gu.admin.organ.DepartmentVO;
import gu.admin.organ.DeptSvc;
import gu.admin.organ.UserMapper;
import gu.admin.organ.UserSvc;
import gu.admin.sign.SignDocTypeSvc;
import gu.admin.sign.SignDocTypeVO;
import gu.admin.sign.SignFieldVO;
import gu.attend.AttendSvc;
import gu.attend.AttendVO;
import gu.attend.LeaveVO;
import gu.board.BoardReplyVO;
import gu.board.BoardSvc;
import gu.board.BoardVO;
import gu.common.CommonUtil;
import gu.common.Field3VO;
import gu.common.FileVO;
import gu.common.PasswordUtil;
import gu.common.SearchVO;
import gu.contact.ContactSvc;
import gu.contact.ContactVO;
import gu.etc.EtcMapper;
import gu.etc.EtcSvc;
import gu.member.UserVO;
import gu.messenger.MessengerSvc;
import gu.project.MilestoneVO;
import gu.project.ProjectSvc;
import gu.project.ProjectVO;
import gu.project.TaskTimeVO;
import gu.project.TaskVO;
import gu.project.TemplateVO;
import gu.reserve.ReserveSvc;
import gu.reserve.ReserveVO;
import gu.reserve.ResourceVO;
import gu.schedule.AttendeeVO;
import gu.schedule.ScheduleSvc;
import gu.schedule.ScheduleVO;
import gu.sign.SignDocVO;
import gu.sign.SignFields;
import gu.sign.SignSvc;
import gu.sign.SignVO;

/**
 * 데모 데이터 생성/삭제. 화면에서 입력한 것과 같은 결과가 되도록 각 서비스를 그대로 사용한다.
 */
@Service
public class DemoSvc {
    /* 부서 5개(회사 > 팀), 인원 합계 20명. 상위 부서를 먼저 적는다. */
    static final String[][] DEPTS = {       // 코드, 부서명, 상위 부서 코드, 인원(부서장 포함), 부서장 직위
        {"DEMO-ROOT", "시연기술", null, "1", "11"},
        {"DEMO-ADMIN", "경영지원팀", "DEMO-ROOT", "5", "06"},
        {"DEMO-DEV", "개발팀", "DEMO-ROOT", "6", "05"},
        {"DEMO-DESIGN", "디자인팀", "DEMO-ROOT", "4", "05"},
        {"DEMO-SALES", "영업팀", "DEMO-ROOT", "4", "05"}
    };
    /* 게시글, 결재, 일정, 프로젝트, 대화에 나오는 직원. 순서로 참조하므로 바꾸지 않는다. 나머지 직원은 buildUsers에서 만든다. */
    static final String[][] USERS = {       // 이름, 부서 코드, 직위, 권한
        {"김민수", "DEMO-DEV", "05", "M"}, {"이서연", "DEMO-DEV", "03", "U"}, {"박준호", "DEMO-DEV", "01", "U"},
        {"최지은", "DEMO-ADMIN", "06", "M"}, {"정하늘", "DEMO-DESIGN", "05", "M"}, {"강도윤", "DEMO-DESIGN", "02", "U"},
        {"윤서아", "DEMO-SALES", "05", "M"}, {"임지호", "DEMO-SALES", "03", "U"}, {"한유진", "DEMO-SALES", "01", "U"},
        {"오세훈", "DEMO-ADMIN", "03", "U"}
    };
    /* 성 20개와 이름 37개는 서로소이므로 순서대로 짝지으면 740명까지 겹치지 않는다. */
    static final String[] LAST_NAMES = {
        "김", "이", "박", "최", "정", "강", "조", "윤", "장", "임", "한", "오", "서", "신", "권", "황", "안", "송", "류", "홍"
    };
    static final String[] FIRST_NAMES = {
        "민준", "서윤", "도현", "지우", "예준", "하은", "시우", "수빈", "주원", "지민", "건우", "채원", "현우", "다은", "준서", "유나", "우진", "소연", "성민",
        "가영", "재현", "은지", "태영", "혜진", "승우", "나연", "동현", "보라", "정훈", "미경", "상현", "지혜", "영호", "수진", "경민", "은서", "진우"
    };
    static final String[] STAFF_POS = {"04", "03", "02", "01", "03", "02", "01"};
    /* 데모 부서만 볼 수 있는 게시판. 필독 알림이 실제 직원에게 가지 않도록 여기에만 필독 글을 쓴다. 자원과 함께 DEMOFLAG로 구분한다. */
    static final String BOARD_NAME = "시연기술 소식";
    static final String[][] RESOURCES = {       // 종류, 이름, 위치, 인원, 안내
        {"1", "대회의실", "본관 3층", "20", "화상회의 장비가 있습니다."},
        {"1", "소회의실", "본관 2층", "6", null},
        {"2", "업무용 승용차", "지하 1층 주차장", "5", "사용한 뒤 주행 거리를 기록해 주세요."},
        {"3", "빔프로젝터", "경영지원팀", null, "반납할 때 전원 케이블을 확인해 주세요."}
    };
    static final int ROWS = 500;        // 한 번에 저장할 행 수
    /* 데모 계정이 만든 데이터 삭제 순서 */
    private static final List<Consumer<DemoMapper>> DEMO_DELETE = List.of(
        DemoMapper::demoDelAlert, DemoMapper::demoDelUserDept, DemoMapper::demoDelUserHist, DemoMapper::demoDelUserConfig, DemoMapper::demoDelContact, DemoMapper::demoDelReserve, DemoMapper::demoUpdResource, DemoMapper::demoDelWork, DemoMapper::demoDelLeave,
        DemoMapper::demoDelBoardAuth, DemoMapper::demoDelBoardFile, DemoMapper::demoDelBoardLike, DemoMapper::demoUpdBoardLike, DemoMapper::demoDelBoardRead, DemoMapper::demoDelReply, DemoMapper::demoUpdReply, DemoMapper::demoDelBoard, DemoMapper::demoUpdBoardGroup,
        DemoMapper::demoDelSign, DemoMapper::demoDelSignRef, DemoMapper::demoDelSignFile, DemoMapper::demoDelSignReceive, DemoMapper::demoDelSignAlert, DemoMapper::demoDelSignAbsence, DemoMapper::demoDelSignHistory, DemoMapper::demoDelSignPath, DemoMapper::demoDelSignValue, DemoMapper::demoDelSignDoc,
        DemoMapper::demoDelSchAttendee, DemoMapper::demoDelSchExcept, DemoMapper::demoDelSchDetail, DemoMapper::demoDelSch,
        DemoMapper::demoDelTaskReply, DemoMapper::demoDelTaskFile, DemoMapper::demoDelTaskTime, DemoMapper::demoDelTemplate, DemoMapper::demoDelTask, DemoMapper::demoUpdTask, DemoMapper::demoDelProjectMember, DemoMapper::demoDelProject,
        DemoMapper::demoDelMention, DemoMapper::demoDelReaction, DemoMapper::demoDelBookmark, DemoMapper::demoDelEdit, DemoMapper::demoDelReserveMessage, DemoMapper::demoDelAuditRequest, DemoMapper::demoDelMessage, DemoMapper::demoDelRoomMember, DemoMapper::demoDelRoom, DemoMapper::demoDelPushSub,
        DemoMapper::demoDelLoginout, DemoMapper::demoUpdUser, DemoMapper::demoUpdDept);
    /* 모든 데이터 삭제 대상. 감사 기록(COM_AUDIT)과 달력(COM_DATE)은 남긴다. 직원, 부서, 공휴일, 환경 설정(화면 설정)은 일부를 남기므로 따로 지운다. */
    static final String[] ALL_TABLES = {
        "COM_ALERT", "COM_USERDEPT", "COM_USERHIST", "COM_USERCONFIG", "ADR_CONTACT", "RSC_RESERVE", "RSC_RESOURCE", "ATD_WORK", "ATD_LEAVE",
        "TBL_BOARDAUTH", "TBL_BOARDFILE", "TBL_BOARDLIKE", "TBL_BOARDREAD", "TBL_BOARDREPLY", "TBL_BOARD", "TBL_BOARDGROUP",
        "SGN_SIGN", "SGN_DOCREF", "SGN_HISTORY", "SGN_DOCFILE", "SGN_RECEIVE", "SGN_ALERT", "SGN_ABSENCE", "SGN_NUMBER", "SGN_PATHUSER", "SGN_PATH", "SGN_DOCVALUE", "SGN_DOC", "SGN_AUTOLINE", "SGN_DOCTYPE",
        "SCH_ATTENDEE", "SCH_EXCEPT", "SCH_DETAIL", "SCH_SCHEDULE", "PRJ_TASKREPLY", "PRJ_TASKFILE", "PRJ_TASKLINK", "PRJ_TASKTIME", "PRJ_TASK", "PRJ_MILESTONE", "PRJ_TEMPLATE", "PRJ_MEMBER", "PRJ_PROJECT",
        "MSG_MENTION", "MSG_REACTION", "MSG_BOOKMARK", "MSG_EDIT", "MSG_RESERVE", "MSG_AUDITREQ", "MSG_MESSAGE", "MSG_MEMBER", "MSG_ROOM", "COM_PUSHSUB",
        "EML_MAILINFO", "COM_LOGINOUT", "COM_CODE"
    };
    /* 모든 데이터를 삭제한 뒤 다시 넣는 설치 기본값 */
    private static final List<Consumer<DemoMapper>> BASE_INSERT = List.of(DemoMapper::baseInsCode, DemoMapper::baseInsConfig, DemoMapper::baseInsBoardGroup, DemoMapper::baseInsDocType, DemoMapper::baseInsHoliday);

    private final DemoMapper demoMapper;
    private final UserMapper userMapper;
    private final EtcMapper etcMapper;
    private final TransactionTemplate tx;
    private final DeptSvc deptSvc;
    private final UserSvc userSvc;
    private final BoardSvc boardSvc;
    private final SignSvc signSvc;
    private final SignDocTypeSvc signDocTypeSvc;
    private final ScheduleSvc scheduleSvc;
    private final ProjectSvc projectSvc;
    private final MessengerSvc messengerSvc;
    private final BoardGroupSvc boardGroupSvc;
    private final AttendSvc attendSvc;
    private final ReserveSvc reserveSvc;
    private final ContactSvc contactSvc;
    private final EtcSvc etcSvc;

    public DemoSvc(DemoMapper demoMapper, UserMapper userMapper, EtcMapper etcMapper, PlatformTransactionManager txManager, DeptSvc deptSvc,
            UserSvc userSvc, BoardSvc boardSvc, SignSvc signSvc, SignDocTypeSvc signDocTypeSvc, ScheduleSvc scheduleSvc, ProjectSvc projectSvc,
            MessengerSvc messengerSvc, BoardGroupSvc boardGroupSvc, AttendSvc attendSvc, ReserveSvc reserveSvc, ContactSvc contactSvc, EtcSvc etcSvc) {
        this.demoMapper = demoMapper;
        this.userMapper = userMapper;
        this.etcMapper = etcMapper;
        this.tx = readCommitted(txManager);
        this.deptSvc = deptSvc;
        this.userSvc = userSvc;
        this.boardSvc = boardSvc;
        this.signSvc = signSvc;
        this.signDocTypeSvc = signDocTypeSvc;
        this.scheduleSvc = scheduleSvc;
        this.projectSvc = projectSvc;
        this.messengerSvc = messengerSvc;
        this.boardGroupSvc = boardGroupSvc;
        this.attendSvc = attendSvc;
        this.reserveSvc = reserveSvc;
        this.contactSvc = contactSvc;
        this.etcSvc = etcSvc;
    }

    public Integer selectDemoCount() {
        return demoMapper.selectDemoCount();
    }

    /**
     * 데모 데이터 생성. 기존 데모 데이터는 지우고 다시 만든다.
     */
    public void insertDemo() {
        tx.executeWithoutResult(status -> {
            deleteDemoRows();
            String[] users = insertUsers();
            insertOrgan(users);
            insertBoards(users);
            insertSigns(users);
            insertSchedules(users);
            insertMeetings(users, insertResources(users));
            insertAttends(users);
            insertContacts(users);
            insertProjects(users);
            insertRooms(users);
        });
        clearCache();
    }

    /**
     * 데모 데이터만 삭제.
     */
    public void deleteDemo() {
        tx.executeWithoutResult(status -> deleteDemoRows());
        clearCache();
    }

    /**
     * 데모 계정을 찾으며 읽은 실제 직원의 행까지 잠그면 처리하는 동안 로그인이 실패하므로, 조건에 맞는 행만 잠근다.
     */
    private static TransactionTemplate readCommitted(PlatformTransactionManager txManager) {
        TransactionTemplate ret = new TransactionTemplate(txManager);
        ret.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return ret;
    }

    private void clearCache() {
        deptSvc.clearCache();
        boardGroupSvc.clearCache();
        signDocTypeSvc.clearCache();
        scheduleSvc.clearHolidayCache();
        attendSvc.clearConfigCache();
        etcSvc.clearClassCode();
    }

    private void deleteDemoRows() {
        DEMO_DELETE.forEach(sql -> sql.accept(demoMapper));
    }

    /**
     * 현재 관리자와 소속 부서를 제외한 모든 데이터 삭제. 사용자가 입력하거나 고친 설정도 지우고 설치 기본값으로 되돌린다. 화면 설정은 남긴다.
     */
    public void deleteAll(String userno) {
        tx.executeWithoutResult(status -> {
            for (String table : ALL_TABLES) {
                demoMapper.deleteAllRows(table);
            }
            demoMapper.allDelHoliday();
            demoMapper.allDelConfig();
            BASE_INSERT.forEach(sql -> sql.accept(demoMapper));
            demoMapper.allDelUser(userno);
            demoMapper.allDelDept(userno);
            demoMapper.allUpdDept();
        });
        clearCache();
    }

    /**
     * 부서 5건(계층형), 직원 20명.
     */
    private String[] insertUsers() {
        Map<String, DepartmentVO> depts = new HashMap<String, DepartmentVO>();
        for (int i = 0; i < DEPTS.length; i++) {
            DepartmentVO dept = new DepartmentVO();
            dept.setDeptcd(DEPTS[i][0]);
            dept.setDeptnm(DEPTS[i][1]);
            dept.setParentno(DEPTS[i][2] == null ? null : depts.get(DEPTS[i][2]).getDeptno());
            dept.setSortno(String.valueOf(100 + i));
            dept.setUseflag("Y");
            dept.setDeptno(demoMapper.selectDemoDeptno(DEPTS[i][0]));
            if (dept.getDeptno() == null) {
                deptSvc.insertDepartment(dept);
            } else {
                demoMapper.updateDemoDept(dept);
            }
            depts.put(DEPTS[i][0], dept);
        }

        List<String[]> users = buildUsers();
        String[] usernos = new String[users.size()];
        for (int i = 0; i < usernos.length; i++) {
            String[] row = users.get(i);
            DepartmentVO dept = depts.get(row[1]);
            UserVO user = new UserVO();
            user.setUserid(String.format("demo_emp_%02d", i + 1));
            user.setUserpw(PasswordUtil.hashDemo(user.getUserid()));
            user.setTelno(String.format("02-0000-%04d", i + 1));
            user.setWorkemail(user.getUserid() + "@example.com");
            user.setHiredate(LocalDate.now().minusMonths(4L + i * 7L % 130).withDayOfMonth(1).toString());
            user.setUsernm(row[0]);
            user.setDeptno(dept.getDeptno());
            user.setUserpos(row[2]);
            user.setUserrole(row[3]);
            user.setUserstatus("A");
            user.setUserno(demoMapper.selectDemoUserno(user.getUserid()));
            if (user.getUserno() == null) {
                userSvc.insertUser(user);
                user.setUserno(demoMapper.selectDemoUserno(user.getUserid()));
            } else {
                demoMapper.updateDemoUser(user);
            }
            usernos[i] = user.getUserno();

            if ("M".equals(row[3])) {
                dept.setManagerno(user.getUserno());
                demoMapper.updateDemoDeptManager(dept);
            }
        }
        return usernos;
    }

    /**
     * USERS 뒤에 부서별 인원이 찰 때까지 직원을 채운다. 부서장이 없는 부서는 첫 직원이 부서장이 된다.
     */
    static List<String[]> buildUsers() {
        List<String[]> users = new ArrayList<String[]>(Arrays.asList(USERS));
        Set<String> names = new HashSet<String>();
        for (String[] user : USERS) {
            names.add(user[0]);
        }

        int seq = 0;
        for (String[] dept : DEPTS) {
            int count = 0;
            boolean hasManager = false;
            for (String[] user : USERS) {
                if (user[1].equals(dept[0])) {
                    count++;
                    hasManager |= "M".equals(user[3]);
                }
            }
            for (; count < Integer.parseInt(dept[3]); count++) {
                String name;
                do {
                    name = LAST_NAMES[seq % LAST_NAMES.length] + FIRST_NAMES[seq % FIRST_NAMES.length];
                    seq++;
                } while (!names.add(name));
                users.add(new String[] {name, dept[0], hasManager ? STAFF_POS[count % STAFF_POS.length] : dept[4], hasManager ? "U" : "M"});
                hasManager = true;
            }
        }
        return users;
    }

    /**
     * 겸직 3명과 인사 이력(입사, 승진, 부서장 발령).
     */
    private void insertOrgan(String[] u) {
        insertUserDept(u[3], "DEMO-ROOT", "06");
        insertUserDept(u[4], "DEMO-DEV", "05");
        insertUserDept(u[6], "DEMO-ADMIN", "05");
        demoMapper.demoDelUserHist();       // 새로 등록한 계정은 등록하면서 이력이 생겼다
        demoMapper.insertDemoUserHist();
    }

    private void insertUserDept(String userno, String deptcd, String userpos) {
        userMapper.insertUserDept(new Field3VO(userno, demoMapper.selectDemoDeptno(deptcd), userpos));
    }

    /**
     * 데모 부서 전용 게시판. 이전에 만든 것이 있으면 되살린다.
     */
    private BoardGroupVO insertBoardGroup() {
        BoardGroupVO group = new BoardGroupVO();
        group.setBgno(demoMapper.selectDemoBoardGroupNo());
        group.setBgname(BOARD_NAME);
        group.setBgused("Y");
        group.setBgreply("Y");
        group.setBgreadonly("Y");
        group.setBgnotice("Y");
        group.setBgdept("S");
        group.setAuthdepts(demoMapper.selectDemoDeptno("DEMO-ROOT"));      // 하위 부서 포함
        boardGroupSvc.insertBoardGroup(group);
        demoMapper.updateDemoBoardGroup(group.getBgno());
        return group;
    }

    /**
     * 게시글 13건(필독, 공지 기간, 예약 포함), 댓글 5건.
     */
    private void insertBoards(String[] u) {
        List<BoardGroupVO> groups = demoMapper.selectDemoBoardGroup();
        BoardGroupVO notice = findGroup(groups, g -> "Y".equals(g.getBgreadonly()));
        BoardGroupVO dept = findGroup(groups, g -> "Y".equals(g.getBgdept()));
        BoardGroupVO data = findGroup(groups, g -> "자료실".equals(g.getBgname()));
        BoardGroupVO free = findGroup(groups, g -> "N".equals(g.getBgreadonly()) && "N".equals(g.getBgdept()) && !"자료실".equals(g.getBgname()));
        BoardGroupVO company = insertBoardGroup();
        LocalDate today = LocalDate.now();

        BoardVO must = newBoard(company, u[3], "정보보안 수칙 개정 안내", "바뀐 보안 수칙을 확인해 주세요. 모든 직원이 읽어야 합니다.", "Y");
        must.setBrdmust("Y");       // 알림은 BoardSvc.alertMust에서 보낸다
        saveBoard(must);
        demoMapper.insertDemoBoardRead(must.getBrdno());
        insertReply(must.getBrdno(), u[1], "확인했습니다. 외부 반출 절차는 어디에 문의하면 되나요?");
        BoardVO period = newBoard(company, u[3], "건강검진 신청 기간 안내", "이번 달 안에 원하는 날짜를 신청해 주세요.", "Y");
        period.setNoticestart(today.minusDays(3).toString());
        period.setNoticeend(today.plusDays(14).toString());
        saveBoard(period);
        BoardVO reserved = newBoard(company, u[3], "다음 주 식당 메뉴", "다음 주 식당 메뉴를 안내합니다.", null);
        reserved.setOpendate(today.plusDays(2).atTime(9, 0).toString());
        saveBoard(reserved);

        if (notice == null) {
            return;     // 사용 중인 게시판이 없음
        }

        insertBoard(notice, u[3], "하반기 전사 워크숍 안내", "워크숍 일정과 장소는 일정관리에서 확인해 주세요.", "Y");
        insertBoard(notice, u[3], "연차 사용 촉진 안내", "남은 연차를 확인하고 사용 계획을 등록해 주세요.", "Y");
        insertBoard(notice, u[0], "사내 시스템 정기 점검", "매월 첫째 주 토요일 오전에 점검합니다.", null);
        insertBoard(dept, u[0], "개발팀 주간 회의록", "이번 주 진행 사항을 공유합니다.", null);
        insertBoard(dept, u[6], "영업팀 고객 방문 일정", "방문 전 자료를 확인해 주세요.", null);
        String free1 = insertBoard(free, u[1], "점심 메뉴 추천 받습니다", "회사 근처 맛집을 알려 주세요.", null);
        String free2 = insertBoard(free, u[7], "사내 독서 모임 모집", "매주 수요일 저녁에 모입니다.", null);
        insertBoard(free, u[5], "새 로고 시안 의견 부탁드립니다", "편하게 의견 남겨 주세요.", null);
        insertBoard(data, u[9], "비품 신청 안내", "지출결의서 양식으로 신청해 주세요.", null);
        insertBoard(data, u[1], "Spring 참고 문서", "개발에 참고할 공식 문서입니다. https://docs.spring.io/spring-framework/reference/", null);

        insertReply(free1, u[2], "정문 앞 국밥집 추천합니다.");
        insertReply(free1, u[4], "샐러드 가게도 좋아요.");
        insertReply(free2, u[8], "참여하고 싶습니다!");
        insertReply(free2, u[3], "좋은 모임이네요.");
        for (int i : new int[] {2, 4, 8}) {
            boardSvc.insertBoardLike(new Field3VO(free1, u[i], null));
        }
    }

    private BoardGroupVO findGroup(List<BoardGroupVO> groups, java.util.function.Predicate<BoardGroupVO> cond) {
        return groups.stream().filter(cond).findFirst().orElse(groups.isEmpty() ? null : groups.get(0));
    }

    private String insertBoard(BoardGroupVO group, String userno, String title, String memo, String notice) {
        return saveBoard(newBoard(group, userno, title, memo, notice));
    }

    private BoardVO newBoard(BoardGroupVO group, String userno, String title, String memo, String notice) {
        BoardVO board = new BoardVO();
        board.setBgno(group.getBgno());
        board.setUserno(userno);
        board.setBrdtitle(title);
        board.setBrdmemo("<p>" + memo + "</p>");
        board.setBrdnotice(notice);
        return board;
    }

    private String saveBoard(BoardVO board) {
        boardSvc.insertBoard(board, new ArrayList<FileVO>(), null);
        return board.getBrdno();
    }

    private void insertReply(String brdno, String userno, String memo) {
        BoardReplyVO reply = new BoardReplyVO();
        reply.setBrdno(brdno);
        reply.setUserno(userno);
        reply.setRememo(memo);
        boardSvc.insertBoardReply(reply);
    }

    /**
     * 전자결재 10건: 김민수 1차, 최지은 최종.
     */
    private void insertSigns(String[] u) {
        List<?> types = signDocTypeSvc.selectSignDocTypeList(new SearchVO());
        String[] kinds = {"G", "V", "E", "R"};
        String[] titles = {"신규 장비 도입 기안", "연차 휴가 신청", "출장비 지출 결의", "주간 업무 보고", "외부 교육 참가 기안",
                           "반차 신청", "소프트웨어 구매 지출", "월간 업무 보고", "협력사 계약 기안", "경조 휴가 신청"};
        int[] drafters = {1, 2, 7, 5, 8, 1, 9, 2, 7, 5};
        String[] actions = {"", "", "", "1", "1", "11", "11", "11", "2", "12"};     // 결재 순서대로 1:승인, 2:반려
        String path = u[0] + ",,2,||" + u[3] + ",,2,||" + u[9] + ",,3,||";

        for (int i = 0; i < titles.length; i++) {
            SignDocTypeVO type = findType(types, i == 9 ? "V" : i == 8 ? "G" : kinds[i % 4]);
            if (type == null) {
                return;     // 등록된 양식이 없음
            }
            LocalDate start = nextWorkday(LocalDate.now().plusDays(7L + i));
            String leave = titles[i].contains("반차") ? "반차" : titles[i].contains("경조") ? "경조" : "연차";
            SignDocVO doc = new SignDocVO();
            doc.setUserno(u[drafters[i]]);
            doc.setDtno(type.getDtno());
            doc.setDoctitle(titles[i]);
            doc.setDoccontents("<p>" + titles[i] + "에 대한 결재를 요청드립니다.</p>");
            doc.setDocstatus("1");
            doc.setDocvalues(sampleValues(type, start, String.valueOf(150000 + i * 35000), u[0], leave));
            doc.setDocsignpath(path);
            signSvc.insertSignDoc(doc, type, List.of(), null);

            for (int step = 0; step < actions[i].length(); step++) {
                SignVO sign = new SignVO();
                sign.setDocno(doc.getDocno());
                sign.setDocver(signSvc.selectSignVersion(doc.getDocno()));
                sign.setUserno(step == 0 ? u[0] : u[3]);
                sign.setSsresult(actions[i].substring(step, step + 1));
                sign.setSscomment("1".equals(sign.getSsresult()) ? "확인했습니다." : "내용을 보완해 주세요.");
                signSvc.updateSign(sign);
            }
        }
    }

    /**
     * 입력항목의 예시 값. 관리자가 양식을 바꿨을 수 있으므로 필수 항목도 채운다.
     */
    private String sampleValues(SignDocTypeVO type, LocalDate start, String amount, String userno, String leave) {
        Map<String, Object> ret = new HashMap<String, Object>();
        for (SignFieldVO field : SignFields.parse(type.getDtfields())) {
            if (field.isRequired() || field.getRole() != null || "table".equals(field.getType())) {
                ret.put(field.getId(), sampleValue(field, start, amount, userno, leave));
            }
        }
        return CommonUtil.MAPPER.writeValueAsString(ret);
    }

    /**
     * leave: 휴가 종류. 선택 항목에 이 글자가 들어간 값이 있으면 고르고, 반차는 하루만 신청한다.
     */
    private Object sampleValue(SignFieldVO field, LocalDate start, String amount, String userno, String leave) {
        return switch (field.getType()) {
            case "number" -> "1";
            case "amount" -> amount;
            case "date" -> start.toString();
            case "period" -> List.of(start.toString(), "반차".equals(leave) ? start.toString() : nextWorkday(start.plusDays(1)).toString());
            case "select", "radio" -> field.getOptions().stream().filter(option -> option.contains(leave)).findFirst().orElse(field.getOptions().get(0));
            case "checkbox" -> List.of(field.getOptions().get(0));
            case "user" -> Map.of("no", userno);
            case "dept" -> Map.of("no", etcMapper.selectUserDeptno(userno).toString());
            case "table" -> {
                Map<String, Object> row = new HashMap<String, Object>();
                field.getCols().forEach(col -> row.put(col.getId(), sampleValue(col, start, amount, userno, leave)));
                yield List.of(row);
            }
            default -> "예";
        };
    }

    private SignDocTypeVO findType(List<?> types, String kind) {
        SignDocTypeVO first = null;
        for (Object obj : types) {
            SignDocTypeVO type = (SignDocTypeVO) obj;
            if ("Y".equals(type.getDtpathlock())) {     // 결재선이 정해진 양식은 데모 결재선으로 상신할 수 없다
                continue;
            }
            if (kind.equals(type.getDtkind())) {
                return type;
            }
            first = first == null ? type : first;
        }
        return first;
    }

    /**
     * 이번 달부터 6개월, 매월 10건. 주말과 공휴일이면 다음 근무일로 옮긴다.
     */
    private void insertSchedules(String[] u) {
        String[] titles = {"주간 회의", "프로젝트 마감", "연차 휴가", "팀 워크숍", "고객사 미팅", "사내 교육", "외근", "정기 점검", "디자인 리뷰", "월말 결산"};
        String[] types = {"2", "8", "6", "9", "2", "5", "3", "1", "2", "8"};
        String[] scopes = {"Y", "Y", "D", "Y", "D", "Y", "N", "Y", "D", "Y"};
        String[] places = {"대회의실", null, null, "연수원", "고객사", "교육장", "고객사", "전산실", "소회의실", null};

        for (int m = 0; m < 6; m++) {
            YearMonth month = YearMonth.now().plusMonths(m);
            for (int i = 0; i < titles.length; i++) {
                String date = nextWorkday(month.atDay(2 + i * 27 / 10 + m % 2)).toString();
                boolean allday = "6".equals(types[i]) || "8".equals(types[i]) || "9".equals(types[i]);
                ScheduleVO sch = new ScheduleVO();
                sch.setUserno(u[(i + m) % USERS.length]);
                sch.setSstitle(titles[i]);
                sch.setSstype(types[i]);
                sch.setSsstartdate(date);
                sch.setSsenddate(date);
                sch.setSsstarthour(allday ? "00" : "10");
                sch.setSsstartminute("00");
                sch.setSsendhour(allday ? "24" : "11");
                sch.setSsendminute("00");
                sch.setSsallday(allday ? "Y" : "N");
                sch.setSsrepeattype("1");
                sch.setSsisopen(scopes[i]);
                sch.setSsplace(places[i]);
                sch.setSscontents(titles[i]);
                scheduleSvc.insertSchedule(sch);
            }
        }
    }

    /**
     * 주말과 공휴일이 아닌 가장 가까운 날(date 포함).
     */
    private LocalDate nextWorkday(LocalDate date) {
        LocalDate ret = date;
        while (scheduleSvc.getDayOff(ret) != null) {
            ret = ret.plusDays(1);
        }
        return ret;
    }

    /**
     * 자원 4개와 앞으로 5일(근무일)의 예약. 자원번호를 반환한다.
     */
    private String[] insertResources(String[] u) {
        String[] rsnos = new String[RESOURCES.length];
        for (int i = 0; i < RESOURCES.length; i++) {
            ResourceVO resource = new ResourceVO();
            resource.setRstype(RESOURCES[i][0]);
            resource.setRsname(RESOURCES[i][1]);
            resource.setRsplace(RESOURCES[i][2]);
            resource.setRscapacity(RESOURCES[i][3]);
            resource.setRsnote(RESOURCES[i][4]);
            resource.setUseflag("Y");
            resource.setRsno(demoMapper.selectDemoResourceNo(resource.getRsname()));
            if (resource.getRsno() == null) {
                demoMapper.insertDemoResource(resource);
            } else {
                demoMapper.updateDemoResource(resource.getRsno());
            }
            reserveSvc.saveResource(resource);
            rsnos[i] = resource.getRsno();
        }

        // 자원, 시작 시각, 종료 시각, 예약자. 대회의실 10~11시와 15~16시는 insertMeetings에서 쓴다
        int[][] times = {{0, 13, 14, 3}, {1, 9, 11, 1}, {1, 14, 16, 5}, {2, 13, 18, 6}, {3, 10, 12, 4}};
        String[] purposes = {"경영지원 회의", "화면 설계 검토", "디자인 시안 리뷰", "고객사 방문", "교육 자료 발표"};
        LocalDate date = LocalDate.now();
        for (int day = 0; day < 5; day++) {
            date = nextWorkday(day == 0 ? date : date.plusDays(1));
            for (int i = 0; i < times.length; i++) {
                if ((day + i) % 3 == 2 || !date.atTime(times[i][2], 0).isAfter(LocalDateTime.now())) {      // 지난 시간은 예약할 수 없다
                    continue;
                }
                ReserveVO reserve = new ReserveVO();
                reserve.setRsno(rsnos[times[i][0]]);
                reserve.setUserno(u[times[i][3]]);
                reserve.setRvstart(date.atTime(times[i][1], 0).toString());
                reserve.setRvend(date.atTime(times[i][2], 0).toString());
                reserve.setRvpurpose(purposes[i]);
                reserveSvc.saveReserve(reserve);
            }
        }
        return rsnos;
    }

    /**
     * 참석자, 회의실, 미리 알림이 있는 일정: 매주 월요일 회의(한 회차는 화요일로 변경), 매월 보고, 1회 회의.
     */
    private void insertMeetings(String[] u, String[] rsnos) {
        LocalDate monday = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1L);
        ScheduleVO weekly = newMeeting(u[0], "개발팀 정기 회의", monday, "10", "11", rsnos[0], u[1], u[2], u[4]);
        weekly.setSsrepeattype("2");
        weekly.setSsrepeatoption("1");      // 월요일
        weekly.setSsrepeatend(monday.plusMonths(3).toString());
        scheduleSvc.insertSchedule(weekly);
        reply(weekly, u[1], USERS[1][0], "1");
        reply(weekly, u[4], USERS[4][0], "2");

        LocalDate moved = monday.plusWeeks(2);
        ScheduleVO once = newMeeting(u[0], "개발팀 정기 회의 (화요일로 변경)", moved.plusDays(1), "15", "16", rsnos[0], u[1], u[2], u[4]);
        once.setExceptno(weekly.getSsno());
        once.setExceptdate(moved.toString());
        scheduleSvc.insertSchedule(once);

        ScheduleVO monthly = newMeeting(u[3], "월간 실적 보고", LocalDate.now().withDayOfMonth(1), "16", "17", null, u[0], u[4], u[6]);
        monthly.setSsrepeattype("3");
        monthly.setSsrepeatoption("5");     // 5일
        monthly.setSsrepeatend(LocalDate.now().plusMonths(6).toString());
        scheduleSvc.insertSchedule(monthly);

        ScheduleVO review = newMeeting(u[6], "제안서 검토 회의", nextWorkday(LocalDate.now().plusDays(1)), "11", "12", rsnos[1], u[7], u[8], u[3]);
        scheduleSvc.insertSchedule(review);
        reply(review, u[7], USERS[7][0], "1");
    }

    private ScheduleVO newMeeting(String userno, String title, LocalDate date, String from, String to, String rsno, String... attendees) {
        ScheduleVO sch = new ScheduleVO();
        sch.setUserno(userno);
        sch.setSstitle(title);
        sch.setSstype("2");
        sch.setSsstartdate(date.toString());
        sch.setSsenddate(date.toString());
        sch.setSsstarthour(from);
        sch.setSsstartminute("00");
        sch.setSsendhour(to);
        sch.setSsendminute("00");
        sch.setSsallday("N");
        sch.setSsrepeattype("1");
        sch.setSsisopen("D");
        sch.setSsplace(rsno == null ? "화상회의" : null);
        sch.setSscontents(title);
        sch.setSsalarm(10);
        sch.setAttendees(String.join(",", attendees));
        sch.setRsnos(rsno);
        return sch;
    }

    private void reply(ScheduleVO sch, String userno, String usernm, String status) {
        AttendeeVO attendee = new AttendeeVO();
        attendee.setSsno(sch.getSsno());
        attendee.setUserno(userno);
        attendee.setSastatus(status);
        scheduleSvc.updateAttendeeReply(attendee, usernm);
    }

    /**
     * 지난달 1일부터 오늘까지 모든 직원의 출퇴근과 사용한 연차. 지각, 야근, 퇴근 누락, 정정도 조금씩 섞는다.
     * 김민수(demo_emp_01)는 출근 버튼을 눌러 볼 수 있도록 오늘 출근 기록을 만들지 않는다.
     */
    private void insertAttends(String[] u) {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        List<LocalDate> days = today.minusMonths(1).withDayOfMonth(1).datesUntil(today).filter(date -> scheduleSvc.getDayOff(date) == null).toList();
        Map<String, String> config = attendSvc.selectConfig();
        LocalTime start = LocalTime.parse(config.get("work.start"));
        LocalTime end = LocalTime.parse(config.get("work.end"));

        List<AttendVO> works = new ArrayList<AttendVO>();
        for (int i = 0; i < u.length; i++) {
            int leave = days.isEmpty() || i % 3 == 0 ? -1 : (i * 5) % days.size();
            int half = days.isEmpty() || i % 5 != 0 ? -1 : (i * 7 + 3) % days.size();
            for (int d = 0; d < days.size(); d++) {
                LocalDate date = days.get(d);
                if (d == leave) {
                    insertLeave(u[i], "U", "-1", date, "연차", null);
                    continue;
                }
                if (d == half) {
                    insertLeave(u[i], "U", "-0.5", date, "오후 반차", null);
                }
                int seed = i * 31 + d * 17;
                if (seed % 397 == 5) {      // 기록이 없는 날
                    continue;
                }
                LocalDateTime in = date.atTime(start).plusMinutes(seed % 41 == 7 ? 12 : -3 - seed % 27);
                LocalDateTime out = d == half ? date.atTime(start).plusHours(5) : date.atTime(end).plusMinutes(seed % 7 == 3 ? 90 + seed % 45 : 2 + seed % 25);
                boolean missing = seed % 113 == 11;
                AttendVO work = newWork(u[i], date, in, missing && d % 2 == 0 ? null : out);
                if (missing && d % 2 == 1) {
                    work.setAwmemo("퇴근 기록 누락 정정");
                    work.setEditnm(u[3]);
                }
                works.add(work);
            }
            LocalDateTime in = today.atTime(start).minusMinutes(3 + i * 31 % 27);
            if (i > 0 && !in.isAfter(now) && scheduleSvc.getDayOff(today) == null) {
                works.add(newWork(u[i], today, in, null));
            }
        }
        for (int i = 0; i < works.size(); i += ROWS) {
            demoMapper.insertDemoWorks(works.subList(i, Math.min(i + ROWS, works.size())));
        }
        insertLeave(u[1], "G", "1", null, "우수 사원 포상 휴가", u[3]);
        insertLeave(u[7], "G", "2", null, "지난해 이월", u[3]);
    }

    private static AttendVO newWork(String userno, LocalDate date, LocalDateTime start, LocalDateTime end) {
        AttendVO work = new AttendVO();
        work.setUserno(userno);
        work.setAwdate(date.toString());
        work.setStarttime(start.toString());
        work.setEndtime(end == null ? null : end.toString());
        return work;
    }

    private void insertLeave(String userno, String type, String days, LocalDate date, String reason, String adminno) {
        LeaveVO leave = new LeaveVO();
        leave.setUserno(userno);
        leave.setAlyear((date == null ? LocalDate.now() : date).getYear());
        leave.setAltype(type);
        leave.setAldays(days);
        leave.setStartdate(date == null ? null : date.toString());
        leave.setEnddate(leave.getStartdate());
        leave.setAlreason(reason);
        leave.setAdminnm(adminno);
        attendSvc.insertLeave(leave);
    }

    /**
     * 주소록 8건: 회사, 부서, 개인.
     */
    private void insertContacts(String[] u) {
        String[][] contacts = {     // 등록자, 공유, 이름, 회사, 부서/직위, 태그, 메모
            {"3", "Y", "나영수", "가온오피스", "영업 대리", "협력사,사무용품", "비품 견적은 메일로 요청합니다."},
            {"3", "Y", "도현주", "한빛여행사", "법인팀 과장", "협력사,출장", "항공권과 숙박 예약 담당"},
            {"6", "D", "마동혁", "누리유통", "구매팀 부장", "고객사", "분기마다 재계약 협의"},
            {"6", "D", "배수지", "다온제조", "기획팀 차장", "고객사", null},
            {"7", "D", "서지훈", "미래교육", "대표", "고객사,신규", "제안서 전달 예정"},
            {"0", "D", "엄태우", "새벽호스팅", "기술지원", "협력사,서버", "장애 접수는 24시간 가능"},
            {"0", "N", "표준영", "개발자모임", "운영진", "커뮤니티", null},
            {"4", "N", "하지민", "스튜디오결", "실장", "디자인,외주", null}
        };
        for (int i = 0; i < contacts.length; i++) {
            String[] row = contacts[i];
            ContactVO contact = new ContactVO();
            contact.setUserno(u[Integer.parseInt(row[0])]);
            contact.setAcshare(row[1]);
            contact.setAcname(row[2]);
            contact.setAccompany(row[3]);
            contact.setAcdept(row[4]);
            contact.setActags(row[5]);
            contact.setAcmemo(row[6]);
            contact.setAcmobile(String.format("010-0000-%04d", i + 1));
            contact.setAcphone(String.format("02-0000-%04d", 9001 + i));
            contact.setAcemail("contact" + (i + 1) + "@example.com");
            contactSvc.insertContact(contact);
        }
    }

    /**
     * 프로젝트 2건, 업무 14건(하위 업무 4건 포함), 마일스톤 4건, 선후행 관계, 투입 시간, 댓글 4건, 템플릿 1건. 단계 변경 이력과 알림도 남는다.
     */
    private void insertProjects(String[] u) {
        LocalDate today = LocalDate.now();
        String[][] tasks = {{"요구사항 정리", "화면 설계", "API 개발", "통합 테스트", "배포 준비"},
                            {"시장 조사", "콘셉트 도출", "시안 제작", "내부 검토", "최종 발표"}};
        String[] titles = {"그룹웨어 고도화", "브랜드 리뉴얼"};
        String[] contents = {"사용자 의견을 반영해 일정과 결재 기능을 개선합니다.", "로고와 홈페이지, 홍보물의 디자인을 새로 정리합니다."};
        int[][] members = {{0, 1, 2, 4}, {4, 5, 6, 7}};
        String[] status = {"4", "3", "2", "1", "1"};
        String[][] milestones = {{"개발 완료", "서비스 오픈"}, {"시안 확정", "최종 발표"}};
        String[][] subs = {{"로그인 API", "일정 API"}, {"로고 시안", "명함 시안"}};       // 세 번째 업무의 하위 업무
        String[] comments = {"먼저 끝난 부분부터 검토해 주세요.", "네, 오늘 안에 의견 드리겠습니다."};

        for (int p = 0; p < titles.length; p++) {
            ProjectVO project = new ProjectVO();
            project.setUserno(u[members[p][0]]);
            project.setPrtitle(titles[p]);
            project.setPrcontents(contents[p]);
            project.setPrstatus("2");
            project.setStartdate(today.minusDays(20).toString());
            project.setEnddate(today.plusDays(60).toString());
            StringBuilder sb = new StringBuilder();
            for (int m : members[p]) {
                sb.append(u[m]).append(",");
            }
            project.setMembers(sb.toString());
            projectSvc.insertProject(project);

            String[] pmnos = new String[2];
            for (int m = 0; m < pmnos.length; m++) {
                MilestoneVO milestone = new MilestoneVO();
                milestone.setPrno(project.getPrno());
                milestone.setPmtitle(milestones[p][m]);
                milestone.setPmdate(today.plusDays(m * 14L + 7).toString());
                projectSvc.saveMilestone(milestone);
                pmnos[m] = milestone.getPmno();
            }
            TaskVO prev = null;
            for (int i = 0; i < tasks[p].length; i++) {
                TaskVO task = new TaskVO();
                task.setPrno(project.getPrno());
                task.setUserno(project.getUserno());
                task.setPttitle(tasks[p][i]);
                task.setPtstatus(status[i]);
                task.setPtpriority(String.valueOf(3 - i % 3));
                task.setStartdate(today.plusDays(i * 7L - 14).toString());
                task.setDuedate(today.plusDays(i * 7L - 7).toString());
                task.setManagerno(u[members[p][i % members[p].length]]);
                task.setPmno(pmnos[i < 3 ? 0 : 1]);
                task.setPlanhour(String.valueOf(16 + i * 8));
                projectSvc.insertTask(task);
                if (prev != null) {
                    projectSvc.insertTaskLink(task, prev.getPtno(), project.getUserno());
                }
                prev = task;
                for (int d = 0; d < 3 && !"1".equals(status[i]); d++) {
                    TaskTimeVO time = new TaskTimeVO();
                    time.setPtno(task.getPtno());
                    time.setUserno(task.getManagerno());
                    time.setTtdate(today.minusDays(d + 1L + i * 3L).toString());
                    time.setTthour(new String[] {"4", "6.5", "3"}[d]);
                    projectSvc.insertTaskTime(time);
                }
                if (i == 2) {
                    for (int s = 0; s < subs[p].length; s++) {
                        TaskVO sub = new TaskVO();
                        sub.setPrno(project.getPrno());
                        sub.setUserno(project.getUserno());
                        sub.setParentno(task.getPtno());
                        sub.setPttitle(subs[p][s]);
                        sub.setPtstatus("2");
                        sub.setPtpriority("2");
                        sub.setStartdate(task.getStartdate());
                        sub.setDuedate(today.plusDays(1 + s * 4L).toString());
                        sub.setManagerno(u[members[p][1 + s]]);
                        projectSvc.insertTask(sub);
                        if (s == 0) {
                            sub.setPtstatus("4");
                            projectSvc.updateTaskStatus(sub, sub.getManagerno());
                        }
                    }
                    TaskVO saved = projectSvc.selectTaskOne(task.getPtno());
                    for (int c = 0; c < comments.length; c++) {
                        int writer = members[p][c + 1];
                        projectSvc.insertTaskReply(saved, u[writer], USERS[writer][0], comments[c]);
                    }
                }
            }
            if (p == 0) {
                TemplateVO template = new TemplateVO();
                template.setPltitle("개발 프로젝트 기본");
                template.setShareyn("Y");
                template.setUserno(project.getUserno());
                projectSvc.insertTemplate(template, project);
            }
        }
    }

    /**
     * 그룹 대화방 3건(방마다 메시지 3건)과 1:1 대화. 첫 방에는 초대와 회수한 메시지도 있다.
     */
    private void insertRooms(String[] u) {
        String[] titles = {"개발팀 대화방", "워크숍 준비", "디자인 협업"};
        int[][] members = {{0, 1, 2}, {3, 0, 6, 9}, {4, 5, 1}};
        String[][] messages = {{"오늘 배포 일정 확인 부탁드립니다.", "네, 오후 3시에 진행합니다.", "테스트 결과 공유하겠습니다."},
                               {"워크숍 장소 후보를 정리했습니다.", "연수원이 좋겠습니다.", "인원 파악해서 알려드릴게요."},
                               {"시안 1차본 올렸습니다.", "색상이 좋네요.", "버튼 크기만 조정하면 될 것 같습니다."}};
        for (int r = 0; r < titles.length; r++) {
            StringBuilder sb = new StringBuilder();
            for (int m : members[r]) {
                sb.append(u[m]).append(",");
            }
            String mrno = messengerSvc.insertRoom(u[members[r][0]], sb.toString(), titles[r]);
            for (int i = 0; i < messages[r].length; i++) {
                messengerSvc.insertMessage(mrno, u[members[r][i]], messages[r][i]);
            }
            if (r == 0) {
                UserVO user = new UserVO();
                user.setUserno(u[0]);
                user.setUsernm(USERS[0][0]);
                messengerSvc.insertInvite(mrno, user, u[4]);
                messengerSvc.deleteMessage(messengerSvc.insertMessage(mrno, u[1], "잘못 보낸 메시지입니다.").getMmno(), u[1]);
                messengerSvc.insertMessage(mrno, u[0], "디자인 관련 문의는 정하늘 님께 해 주세요.");
            }
            for (int i = 0; i < members[r].length - 1; i++) {       // 마지막 사람은 읽지 않았다
                messengerSvc.updateReadno(mrno, u[members[r][i]]);
            }
        }
        String direct = messengerSvc.insertRoom(u[1], u[0], "");
        messengerSvc.insertMessage(direct, u[1], "내일 회의 자료 준비되셨나요?");
    }
}
