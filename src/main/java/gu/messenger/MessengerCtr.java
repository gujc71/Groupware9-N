package gu.messenger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.FileUtil;
import gu.common.RateLimiter;
import gu.common.SearchVO;
import gu.common.UserError;
import gu.etc.AuditSvc;
import gu.etc.EtcSvc;
import gu.member.UserConfigSvc;
import gu.member.UserVO;
import gu.project.ProjectSvc;

/**
 * 메신저. 화면을 제외하고 모두 Ajax용이다. 자료를 바꾸는 주소의 이름은 CsrfFilter의 규칙을 따른다.
 */
@Controller
public class MessengerCtr {
    private final MessengerSvc messengerSvc;
    private final MessengerNotifier messengerNotifier;
    private final MessengerHandler messengerHandler;
    private final MessengerFileSvc messengerFileSvc;
    private final PresenceSvc presenceSvc;
    private final ProjectSvc projectSvc;
    private final EtcSvc etcSvc;
    private final AuditSvc auditSvc;
    private final UserConfigSvc userConfigSvc;

    public MessengerCtr(MessengerSvc messengerSvc, MessengerNotifier messengerNotifier, MessengerHandler messengerHandler,
            MessengerFileSvc messengerFileSvc, PresenceSvc presenceSvc, ProjectSvc projectSvc, EtcSvc etcSvc, AuditSvc auditSvc,
            UserConfigSvc userConfigSvc) {
        this.messengerSvc = messengerSvc;
        this.messengerNotifier = messengerNotifier;
        this.messengerHandler = messengerHandler;
        this.messengerFileSvc = messengerFileSvc;
        this.presenceSvc = presenceSvc;
        this.projectSvc = projectSvc;
        this.etcSvc = etcSvc;
        this.auditSvc = auditSvc;
        this.userConfigSvc = userConfigSvc;
    }

    private final RateLimiter sendLimit = new RateLimiter(20, 10);
    private final RateLimiter fileLimit = new RateLimiter(10, 60);
    private final RateLimiter searchLimit = new RateLimiter(30, 30);

    @Scheduled(fixedDelay = 600_000)
    public void cleanLimit() {
        sendLimit.clean();
        fileLimit.clean();
        searchLimit.clean();
    }

    @GetMapping("/messenger")
    public String messenger() {
        return "messenger/Messenger";
    }

    /* =============================================================== 대화방 */

    /**
     * 대화방 목록. 50개씩: {rooms, hasMore}. mrno가 있으면 그 방만
     */
    @GetMapping("/messengerRooms")
    @ResponseBody
    public Map<String, ?> messengerRooms(HttpServletRequest request, String keyword, String mrno, Integer offset) {
        if (mrno != null && !mrno.isEmpty()) {
            return Map.of("rooms", List.of(messengerSvc.selectRoom(mrno, getUserno(request))), "hasMore", false);
        }
        List<RoomVO> rooms = messengerSvc.selectRoomList(getUserno(request), keyword, offset == null ? 0 : offset);
        boolean hasMore = rooms.size() > MessengerSvc.ROOM_PAGE;
        return Map.of("rooms", hasMore ? rooms.subList(0, MessengerSvc.ROOM_PAGE) : rooms, "hasMore", hasMore);
    }

    private void setStatus(List<RoomMemberVO> users) {
        Map<String, Map<String, Object>> status = presenceSvc.selectStatus(users.stream().map(RoomMemberVO::getUserno).toList());
        users.forEach(u -> u.setStatus(status.get(u.getUserno())));
    }

    /**
     * 대화방 생성.
     */
    @PostMapping("/messengerRoomSave")
    @ResponseBody
    public Map<String, ?> messengerRoomSave(HttpServletRequest request, String members, String mrtitle) {
        return Map.of("mrno", messengerSvc.insertRoom(getUserno(request), members, mrtitle));
    }

    @PostMapping("/messengerSelfSave")
    @ResponseBody
    public Map<String, ?> messengerSelfSave(HttpServletRequest request) {
        return Map.of("mrno", messengerSvc.insertSelfRoom(getUserno(request)));
    }

    /**
     * 부서(D)와 프로젝트(P)의 대화방. 부서번호가 없으면 내 부서
     */
    @PostMapping("/messengerSourceSave")
    @ResponseBody
    public Map<String, ?> messengerSourceSave(HttpServletRequest request, String srctype, String srcno) {
        String userno = getUserno(request);
        String no = "D".equals(srctype) && (srcno == null || srcno.isEmpty()) ? etcSvc.selectDeptno(userno) : srcno;
        List<MessageVO> messages = new ArrayList<MessageVO>();
        String mrno = messengerSvc.insertSourceRoom(srctype == null ? "" : srctype, no, userno, messages);
        messages.forEach(messengerNotifier::sendMessage);
        return Map.of("mrno", mrno);
    }

    @PostMapping("/messengerInviteSave")
    @ResponseBody
    public String messengerInviteSave(HttpServletRequest request, String mrno, String members) {
        UserVO user = getUser(request);
        List<String> invited = new ArrayList<String>();
        messengerNotifier.sendMessage(messengerSvc.insertInvite(mrno, user, members, invited));
        messengerNotifier.sendInvite(mrno, messengerSvc.selectRoom(mrno, user.getUserno()).getMrtitle(), user.getUsernm(), invited);
        return "OK";
    }

    /**
     * 나가기.
     */
    @PostMapping("/messengerMemberDelete")
    @ResponseBody
    public String messengerMemberDelete(HttpServletRequest request, String mrno) {
        messengerNotifier.sendMessage(messengerSvc.deleteMember(mrno, getUser(request)));
        messengerNotifier.send(List.of(getUserno(request)), Map.of("push", "out", "mrno", mrno));
        return "OK";
    }

    /**
     * 내보내기.
     */
    @PostMapping("/messengerKickDelete")
    @ResponseBody
    public String messengerKickDelete(HttpServletRequest request, String mrno, String targetno) {
        messengerNotifier.sendMessage(messengerSvc.deleteMemberByManager(mrno, getUser(request), targetno));
        messengerNotifier.send(List.of(targetno), Map.of("push", "out", "mrno", mrno));
        return "OK";
    }

    @PostMapping("/messengerManagerSave")
    @ResponseBody
    public String messengerManagerSave(HttpServletRequest request, String mrno, String targetno) {
        messengerNotifier.sendMessage(messengerSvc.updateManager(mrno, getUser(request), targetno));
        return "OK";
    }

    @PostMapping("/messengerTitleSave")
    @ResponseBody
    public String messengerTitleSave(HttpServletRequest request, String mrno, String mrtitle) {
        messengerNotifier.sendMessage(messengerSvc.updateTitle(mrno, getUser(request), mrtitle));
        return "OK";
    }

    @PostMapping("/messengerInviteynSave")
    @ResponseBody
    public String messengerInviteynSave(HttpServletRequest request, String mrno, String inviteyn) {
        messengerNotifier.sendMessage(messengerSvc.updateInviteyn(mrno, getUser(request), inviteyn));
        return "OK";
    }

    /**
     * 공지 등록. mmno가 없으면 공지를 내린다.
     */
    @PostMapping("/messengerNoticeSave")
    @ResponseBody
    public String messengerNoticeSave(HttpServletRequest request, String mrno, Integer mmno) {
        messengerNotifier.sendMessage(messengerSvc.updateNotice(mrno, getUser(request), mmno));
        return "OK";
    }

    /**
     * 나만의 설정: 알림(alertyn), 고정(pinyn), 숨기기(hide)
     */
    @PostMapping("/messengerMineSave")
    @ResponseBody
    public String messengerMineSave(HttpServletRequest request, String mrno, String alertyn, String pinyn, String hide) {
        String userno = getUserno(request);
        if (alertyn != null) {
            messengerSvc.updateAlertyn(mrno, userno, alertyn);
            messengerHandler.sendBadge(userno);
        }
        if (pinyn != null) {
            messengerSvc.updatePin(mrno, userno, pinyn);
        }
        if (hide != null) {
            messengerSvc.updateHide(mrno, userno);
        }
        return "OK";
    }

    /**
     * 나의 상태. 비우면 자동(접속, 일정, 휴가)
     */
    @PostMapping("/messengerStatusSave")
    @ResponseBody
    public String messengerStatusSave(HttpServletRequest request, String status) {
        userConfigSvc.saveConfig(getUserno(request), Map.of("status", status == null ? "" : status));
        return "OK";
    }

    /* =============================================================== 메시지 */

    /**
     * 메시지 50건: {messages, hasOld, hasNew}. info=Y면 방과 참여자, 공지도 함께 보낸다. 읽음 처리는 화면에서 따로 요청한다.
     */
    @GetMapping("/messengerMessages")
    @ResponseBody
    public Map<String, Object> messengerMessages(HttpServletRequest request, String mrno, Integer after, Integer before, Integer around, String info) {
        String userno = getUserno(request);
        RoomVO room = messengerSvc.selectRoom(mrno, userno);
        Map<String, Object> ret = messengerSvc.selectMessageList(mrno, userno, after, before, around);
        if ("Y".equals(info)) {
            putInfo(ret, room, userno);
        }
        return ret;
    }

    @GetMapping("/messengerInfo")
    @ResponseBody
    public Map<String, Object> messengerInfo(HttpServletRequest request, String mrno) {
        Map<String, Object> ret = new HashMap<String, Object>();
        putInfo(ret, messengerSvc.selectRoom(mrno, getUserno(request)), getUserno(request));
        return ret;
    }

    private void putInfo(Map<String, Object> ret, RoomVO room, String userno) {
        List<RoomMemberVO> members = messengerSvc.selectRoomMember(room.getMrno());
        members.stream().filter(m -> !m.getUserno().equals(userno)).forEach(m -> m.setAlertyn(null));      // 알림을 껐는지는 본인만 안다
        setStatus(members);
        ret.put("room", room);
        ret.put("members", members);
        ret.put("notice", messengerSvc.selectNotice(room.getNoticeno()));
    }

    /**
     * 메시지 전송. clientid가 같으면 다시 보내도 한 번만 저장한다.
     */
    @PostMapping("/messengerSend")
    @ResponseBody
    public Map<String, ?> messengerSend(HttpServletRequest request, String mrno, String mmcontents, Integer replyno, String mentions, String clientid) {
        String userno = getUserno(request);
        MessageVO message = messengerSvc.selectSent(userno, clientid);
        if (message == null) {
            sendLimit.check(userno);
            messengerSvc.checkSend(mrno, userno);
            MessageVO param = new MessageVO();
            param.setMrno(mrno);
            param.setUserno(userno);
            param.setMmcontents(mmcontents);
            param.setReplyno(replyno);
            param.setClientid(clientid);
            try {
                message = messengerSvc.insertMessage(param, mentions);
                messengerNotifier.sendMessage(message);
            } catch (DuplicateKeyException ex) {        // 동시에 두 번 보낸 경우
                message = messengerSvc.selectSent(userno, clientid);
            }
        }
        return Map.of("message", message);
    }

    @PostMapping("/messengerEditSave")
    @ResponseBody
    public String messengerEditSave(HttpServletRequest request, Integer mmno, String mmcontents) {
        MessageVO message = messengerSvc.updateMessage(mmno, getUserno(request), mmcontents);
        messengerNotifier.sendRoom(message.getMrno(), Map.of("push", "edit", "mrno", message.getMrno(), "mmno", mmno, "mmcontents", message.getMmcontents(), "editdate", message.getEditdate()));
        return "OK";
    }

    /**
     * 메시지 회수.
     */
    @PostMapping("/messengerMessageDelete")
    @ResponseBody
    public String messengerMessageDelete(HttpServletRequest request, Integer mmno) {
        MessageVO message = messengerSvc.deleteMessage(mmno, getUserno(request));
        messengerNotifier.sendRoom(message.getMrno(), Map.of("push", "recall", "mrno", message.getMrno(), "mmno", mmno));
        return "OK";
    }

    @PostMapping("/messengerReactSave")
    @ResponseBody
    public String messengerReactSave(HttpServletRequest request, Integer mmno, String emoji) {
        MessageVO message = messengerSvc.updateReaction(mmno, getUserno(request), emoji);
        messengerNotifier.sendRoom(message.getMrno(), Map.of("push", "react", "mrno", message.getMrno(), "mmno", mmno,
                "reactions", message.getReactions() == null ? Map.of() : message.getReactions()));
        return "OK";
    }

    @PostMapping("/messengerMarkSave")
    @ResponseBody
    public Map<String, ?> messengerMarkSave(HttpServletRequest request, Integer mmno) {
        return Map.of("markyn", messengerSvc.updateBookmark(mmno, getUserno(request)) ? "Y" : "N");
    }

    /**
     * 다른 대화방으로 전달. mrnos: 콤마 구분
     */
    @PostMapping("/messengerForwardSend")
    @ResponseBody
    public String messengerForwardSend(HttpServletRequest request, Integer mmno, String mrnos) {
        sendLimit.check(getUserno(request));
        messengerSvc.insertForward(mmno, getUserno(request), split(mrnos)).forEach(messengerNotifier::sendMessage);
        return "OK";
    }

    /**
     * 다른 화면(게시글, 결재, 일정, 업무)의 주소 공유.
     */
    @PostMapping("/messengerShareSend")
    @ResponseBody
    public String messengerShareSend(HttpServletRequest request, String mrnos, String url, String title) {
        String userno = getUserno(request);
        sendLimit.check(userno);
        List<String> rooms = split(mrnos);
        if (rooms.isEmpty() || rooms.size() > MessengerSvc.MAX_FORWARD) {
            throw new UserError("공유할 대화방을 " + MessengerSvc.MAX_FORWARD + "개까지 선택해 주세요.");
        }
        rooms.forEach(mrno -> messengerSvc.checkSend(mrno, userno));
        rooms.forEach(mrno -> messengerNotifier.sendMessage(messengerSvc.insertShare(mrno, userno, url, title)));
        return "OK";
    }

    private List<String> split(String str) {
        return str == null ? List.of() : Arrays.stream(str.split(",")).filter(s -> s.matches("\\d{1,9}")).distinct().toList();
    }

    /**
     * 읽음 처리하고, 다른 참여자의 화면에서 안 읽은 수를 줄이도록 알린다. mmno: 화면에 표시한 마지막 메시지
     */
    @PostMapping("/messengerReadSave")
    @ResponseBody
    public String messengerReadSave(HttpServletRequest request, String mrno, Integer mmno) {
        String userno = getUserno(request);
        messengerSvc.selectRoom(mrno, userno);
        Integer readno = mmno == null ? null : messengerSvc.updateReadno(mrno, userno, mmno);
        if (readno != null) {
            messengerNotifier.sendRoom(mrno, Map.of("push", "read", "mrno", mrno, "userno", userno, "readno", readno));
            messengerHandler.sendBadge(userno);
        }
        return "OK";
    }

    /**
     * 대화 검색, 파일 모아보기, 책갈피. 30건씩: {messages, hasOld}
     */
    @GetMapping("/messengerSearch")
    @ResponseBody
    public Map<String, Object> messengerSearch(HttpServletRequest request, MessageSearchVO param) {
        param.setUserno(getUserno(request));
        searchLimit.check(param.getUserno());
        boolean empty = (param.getKind() == null || param.getKind().isEmpty()) && (param.getKeyword() == null || param.getKeyword().isBlank()) && (param.getSender() == null || param.getSender().isBlank());
        if (empty) {
            throw new UserError("검색어나 보낸 사람을 입력해 주세요.");
        }
        return messengerSvc.selectSearch(param);
    }

    /* =============================================================== 예약 발송 */

    @GetMapping("/messengerReserveList")
    @ResponseBody
    public List<ReserveMessageVO> messengerReserveList(HttpServletRequest request) {
        return messengerSvc.selectReserveList(getUserno(request));
    }

    @PostMapping("/messengerReserveSave")
    @ResponseBody
    public String messengerReserveSave(HttpServletRequest request, ReserveMessageVO param) {
        param.setUserno(getUserno(request));
        messengerSvc.insertReserve(param);
        return "OK";
    }

    @PostMapping("/messengerReserveDelete")
    @ResponseBody
    public String messengerReserveDelete(HttpServletRequest request, Integer rvno) {
        messengerSvc.deleteReserve(rvno, getUserno(request));
        return "OK";
    }

    /* =============================================================== 파일 */

    @PostMapping("/messengerFileSend")
    @ResponseBody
    public String messengerFileSend(HttpServletRequest request, String mrno, List<MultipartFile> uploadfile) {
        String userno = getUserno(request);
        fileLimit.check(userno);
        messengerSvc.checkSend(mrno, userno);
        List<MessageVO> files = messengerFileSvc.saveFiles(uploadfile);
        List<MessageVO> messages;
        try {
            messages = messengerSvc.insertFiles(mrno, userno, files);
        } catch (RuntimeException ex) {
            files.forEach(f -> messengerFileSvc.deleteFile(f.getRealname()));
            throw ex;
        }
        messages.forEach(messengerNotifier::sendMessage);
        return "OK";
    }

    /**
     * 대화에 표시하는 작은 그림. 없으면 원본
     */
    @GetMapping("/messengerThumb")
    public void messengerThumb(HttpServletRequest request, HttpServletResponse response, Integer mmno) throws IOException {
        MessageVO message = messengerSvc.selectReadable(mmno, getUserno(request));
        File thumb = message.getRealname() == null ? null : MessengerFileSvc.getThumb(message.getRealname());
        writeImage(response, thumb != null && thumb.isFile() ? thumb : getFile(message));
    }

    /**
     * 크게 보기.
     */
    @GetMapping("/messengerImage")
    public void messengerImage(HttpServletRequest request, HttpServletResponse response, Integer mmno) throws IOException {
        MessageVO message = messengerSvc.selectReadable(mmno, getUserno(request));
        auditSvc.insertAudit(request, "다운로드", message.getMmcontents() + " (" + message.getRealname() + ")");
        writeImage(response, getFile(message));
    }

    private File getFile(MessageVO message) {
        return message.getRealname() == null ? null : FileUtil.getFile(message.getRealname());
    }

    private void writeImage(HttpServletResponse response, File file) throws IOException {
        String type = file == null ? null : MessengerFileSvc.getImageType(file);
        if (type == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(type);
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "private, max-age=86400");
        response.setContentLengthLong(file.length());
        Files.copy(file.toPath(), response.getOutputStream());
    }

    /* =============================================================== 업무로 등록 */

    /**
     * 참여 중인 프로젝트. 저장은 /taskSave를 사용한다.
     */
    @GetMapping("/messengerProjects")
    @ResponseBody
    public List<?> messengerProjects(HttpServletRequest request) {
        SearchVO param = new SearchVO();
        param.setUserno(getUserno(request));
        param.setDisplayRowCount(100);
        param.pageCalculate(projectSvc.selectProjectCount(param));
        return projectSvc.selectProjectList(param);
    }

    @GetMapping("/messengerProjectMembers")
    @ResponseBody
    public List<Map<String, String>> messengerProjectMembers(HttpServletRequest request, String prno) {
        return projectSvc.isMember(prno, getUserno(request)) ? projectSvc.selectProjectMember(prno).stream()
                .map(u -> Map.of("userno", u.getUserno(), "usernm", u.getUsernm())).toList() : List.of();
    }

    private UserVO getUser(HttpServletRequest request) {
        UserVO user = new UserVO();
        user.setUserno(getUserno(request));
        user.setUsernm(request.getSession().getAttribute("usernm").toString());
        return user;
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }
}
