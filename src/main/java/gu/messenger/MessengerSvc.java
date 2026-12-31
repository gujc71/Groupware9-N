package gu.messenger;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import gu.common.Field3VO;
import gu.common.UserError;
import gu.member.MemberSvc;
import gu.member.UserVO;

@Service
public class MessengerSvc {
    static final int MAX_LENGTH = 2000;
    static final int PAGE = 50;             // 한 번에 조회하는 메시지
    static final int ROOM_PAGE = 50;
    static final int MAX_RESERVE = 20;
    static final int MAX_FORWARD = 10;
    /** 공유할 수 있는 화면. 받은 사람이 볼 수 있는지는 각 화면에서 확인한다. */
    private static final Pattern SHARE_URL = Pattern.compile(
            "^(boardRead\\?bgno=\\d+&brdno=\\d+|signDocRead\\?docno=\\d+|scheduleRead\\?ssno=\\d+(&cddate=\\d{4}-\\d{2}-\\d{2})?|taskRead\\?ptno=\\d+|projectRead\\?prno=\\d+)$");

    private final MessengerMapper messengerMapper;
    private final TransactionTemplate tx;
    private final MemberSvc memberSvc;
    private final MessengerAdminSvc messengerAdminSvc;

    public MessengerSvc(MessengerMapper messengerMapper, TransactionTemplate tx, MemberSvc memberSvc,
            MessengerAdminSvc messengerAdminSvc) {
        this.messengerMapper = messengerMapper;
        this.tx = tx;
        this.memberSvc = memberSvc;
        this.messengerAdminSvc = messengerAdminSvc;
    }

    private <T> T inTx(java.util.function.Supplier<T> func) {
        return tx.execute(status -> func.get());
    }

    /* =============================================================== 대화방 조회 */

    /**
     * 대화방 목록. 50개씩 조회한다. keyword: 방 이름이나 참여자
     */
    public List<RoomVO> selectRoomList(String userno, String keyword, int offset) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userno", userno);
        param.put("keyword", escapeLike(keyword));
        param.put("offset", Math.max(0, offset));
        param.put("limit", ROOM_PAGE + 1);
        return messengerMapper.selectRoomList(param);
    }

    /**
     * 참여 중인 방. 아니면 UserError
     */
    public RoomVO selectRoom(String mrno, String userno) {
        RoomVO room = mrno == null || !mrno.matches("\\d{1,9}") ? null
                : messengerMapper.selectRoomList(Map.of("userno", userno, "mrno", mrno, "offset", 0, "limit", 1)).stream().findFirst().orElse(null);
        if (room == null) {
            throw new UserError("참여하고 있지 않은 대화방입니다.");
        }
        return room;
    }

    public List<RoomMemberVO> selectRoomMember(String mrno) {
        return messengerMapper.selectRoomMember(mrno);
    }

    /**
     * 로그인할 수 있는 참여자.
     */
    public List<RoomMemberVO> selectActiveMember(String mrno) {
        return selectRoomMember(mrno).stream().filter(m -> "Y".equals(m.getActiveyn())).toList();
    }

    /** LIKE의 와일드카드를 글자로 검색한다 */
    static String escapeLike(String str) {
        return str == null ? null : str.trim().replaceAll("([\\\\%_])", "\\\\$1");
    }

    /* =============================================================== 대화방 만들기 */

    /**
     * 대화방 생성. 상대가 한 명이고 이름이 없으면 1:1 대화로 보고 기존 방을 다시 사용한다.
     */
    public String insertRoom(String userno, String members, String title) {
        Set<String> nos = new LinkedHashSet<String>(memberSvc.selectActiveUsernos(members));
        nos.remove(userno);
        if (nos.isEmpty()) {
            throw new UserError("대화 상대를 선택해 주세요.");
        }
        checkCount(nos.size() + 1);
        String name = title == null ? "" : title.trim();
        checkTitle(name);

        boolean direct = nos.size() == 1 && name.isEmpty();
        nos.add(userno);
        return inTx(() -> {
            if (direct) {       // 동시에 만들어도 1:1 방이 중복되지 않게 한다
                String other = nos.iterator().next();
                messengerMapper.selectUserForUpdate(List.of(userno, other));
                String mrno = messengerMapper.selectDirectRoom(new Field3VO(userno, other, null));
                if (mrno != null) {
                    messengerMapper.updateMemberShow(new Field3VO(mrno, userno, null));
                    return mrno;
                }
            }
            return insertRoomRow(direct ? "1" : "2", direct ? null : name.isEmpty() ? "그룹 대화" : name, userno, nos);
        });
    }

    /**
     * 나와의 대화. 메모나 파일을 보관하는 용도
     */
    public String insertSelfRoom(String userno) {
        return inTx(() -> {
            messengerMapper.selectUserForUpdate(List.of(userno));
            String mrno = messengerMapper.selectSelfRoom(userno);
            messengerMapper.updateMemberShow(new Field3VO(mrno, userno, null));
            return mrno != null ? mrno : insertRoomRow("3", null, userno, Set.of(userno));
        });
    }

    private String insertRoomRow(String type, String title, String userno, Set<String> nos) {
        RoomVO room = new RoomVO();
        room.setMrtype(type);
        room.setMrtitle(title);
        room.setUserno(userno);
        messengerMapper.insertRoom(room);
        for (String no : nos) {
            messengerMapper.insertRoomMember(new Field3VO(room.getMrno(), no, "2".equals(type) && no.equals(userno) ? "M" : null));
        }
        return room.getMrno();
    }

    private void checkCount(int count) {
        int max = messengerAdminSvc.selectConfig().maxmember();
        if (count > max) {
            throw new UserError("그룹 대화방은 " + max + "명까지 참여할 수 있습니다.");
        }
    }

    private void checkTitle(String title) {
        if (title.length() > 100) {
            throw new UserError("대화방 이름은 100자 이내로 입력해 주세요.");
        }
    }

    /* =============================================================== 부서와 프로젝트의 대화방 */

    /**
     * 부서(D)나 프로젝트(P)의 대화방. 없으면 만든다. 참여자가 아니면 UserError. 새로 생긴 안내 메시지는 messages에 넣는다.
     */
    public String insertSourceRoom(String type, String srcno, String userno, List<MessageVO> messages) {
        Field3VO source = new Field3VO(type, srcno, null);
        String title = srcno == null || !srcno.matches("\\d{1,9}") || !type.matches("[DP]") ? null : messengerMapper.selectSourceTitle(source);
        if (title == null || !messengerMapper.selectSourceMember(source).contains(userno)) {
            throw new UserError("참여할 수 없는 대화방입니다.");
        }
        try {
            return insertSourceRoom(source, title, userno, messages);
        } catch (DuplicateKeyException ex) {        // 다른 참여자가 동시에 만든 경우
            return insertSourceRoom(source, title, userno, messages);
        }
    }

    private String insertSourceRoom(Field3VO source, String title, String userno, List<MessageVO> messages) {
        return inTx(() -> {
            String mrno = messengerMapper.selectSourceRoom(source);
            if (mrno == null) {
                RoomVO room = new RoomVO();
                room.setMrtype("2");
                room.setMrtitle(title);
                room.setUserno(userno);
                room.setSrctype(source.getField1());
                room.setSrcno(source.getField2());
                messengerMapper.insertRoom(room);
                mrno = room.getMrno();
            }
            messages.addAll(syncRoom(mrno, source));
            messengerMapper.updateMemberShow(new Field3VO(mrno, userno, null));
            return mrno;
        });
    }

    /**
     * 부서 이동, 프로젝트 참여자 변경을 대화방에 반영한다. 안내 메시지를 반환한다.
     */
    public List<MessageVO> syncRooms() {
        List<MessageVO> ret = new ArrayList<MessageVO>();
        for (RoomVO room : messengerMapper.selectSourceRoomList()) {
            ret.addAll(inTx(() -> syncRoom(room.getMrno(), new Field3VO(room.getSrctype(), room.getSrcno(), null))));
        }
        return ret;
    }

    /**
     * 프로젝트를 저장한 뒤에 바로 맞춘다. 대화방을 만들지 않은 프로젝트면 아무것도 하지 않는다.
     */
    public List<MessageVO> syncProject(String prno) {
        Field3VO source = new Field3VO("P", prno, null);
        String mrno = messengerMapper.selectSourceRoom(source);
        return mrno == null ? List.of() : inTx(() -> syncRoom(mrno, source));
    }

    private List<MessageVO> syncRoom(String mrno, Field3VO source) {
        RoomVO room = messengerMapper.selectRoomForUpdate(mrno);
        String title = messengerMapper.selectSourceTitle(source);
        if (room == null || title == null) {        // 없어진 부서나 프로젝트. 지난 대화를 볼 수 있게 그대로 둔다
            return List.of();
        }
        if (!title.equals(room.getMrtitle())) {
            messengerMapper.updateRoomTitle(new Field3VO(mrno, title, null));
        }
        List<String> nos = messengerMapper.selectSourceMember(source);
        List<RoomMemberVO> old = selectRoomMember(mrno);
        boolean isNew = old.isEmpty();
        List<MessageVO> ret = new ArrayList<MessageVO>();

        List<RoomMemberVO> outs = old.stream().filter(m -> !nos.contains(m.getUserno())).toList();
        outs.forEach(m -> messengerMapper.deleteRoomMember(new Field3VO(mrno, m.getUserno(), null)));
        if (!outs.isEmpty() && outs.size() < old.size()) {
            ret.add(insertSystem(mrno, outs.get(0).getUserno(), names(outs) + "님이 나갔습니다."));
        }
        List<String> ins = nos.stream().filter(no -> old.stream().noneMatch(m -> m.getUserno().equals(no))).toList();
        ins.forEach(no -> messengerMapper.insertRoomInvite(new Field3VO(mrno, no, null)));
        if (!ins.isEmpty() && !isNew) {
            ret.add(insertSystem(mrno, ins.get(0), names(selectRoomMember(mrno).stream().filter(m -> ins.contains(m.getUserno())).toList()) + "님이 참여했습니다."));
        }
        return ret;
    }

    private String names(List<RoomMemberVO> members) {
        String names = members.stream().limit(20).map(RoomMemberVO::getUsernm).collect(Collectors.joining(", "));
        return members.size() > 20 ? names + " 외 " + (members.size() - 20) + "명" : names;
    }

    /* =============================================================== 대화방 관리 */

    /**
     * 직접 관리하는 그룹 대화방인지 확인한다. manager면 방장만 할 수 있다.
     */
    private RoomVO checkGroup(String mrno, String userno, boolean manager) {
        RoomVO room = messengerMapper.selectRoomForUpdate(mrno);
        List<RoomMemberVO> members = selectRoomMember(mrno);
        RoomMemberVO me = members.stream().filter(m -> m.getUserno().equals(userno)).findFirst().orElseThrow(() -> new UserError("권한이 없습니다."));
        if (!"2".equals(room.getMrtype())) {
            throw new UserError("1:1 대화에서는 할 수 없습니다. 새 그룹 대화를 만들어 주세요.");
        }
        if (room.getSrctype() != null) {
            throw new UserError(("D".equals(room.getSrctype()) ? "부서" : "프로젝트") + "의 참여자와 이름에 자동으로 맞추는 대화방입니다.");
        }
        if (manager && !"M".equals(me.getMmrole())) {
            throw new UserError("방장만 할 수 있습니다.");
        }
        return room;
    }

    /**
     * 그룹 대화방에 초대. 초대된 사람은 그 뒤의 대화만 볼 수 있다. 안내 메시지를 반환한다. invited: 새로 들어온 사람을 넣어 준다
     */
    public MessageVO insertInvite(String mrno, UserVO user, String members, List<String> invited) {
        return inTx(() -> {
            RoomVO room = checkGroup(mrno, user.getUserno(), false);
            if ("N".equals(room.getInviteyn())) {
                checkGroup(mrno, user.getUserno(), true);
            }
            List<RoomMemberVO> old = selectRoomMember(mrno);
            List<String> nos = memberSvc.selectActiveUsernos(members).stream().filter(no -> old.stream().noneMatch(m -> m.getUserno().equals(no))).toList();
            if (nos.isEmpty()) {
                throw new UserError("새로 초대할 사람을 선택해 주세요.");
            }
            checkCount(old.size() + nos.size());
            nos.forEach(no -> messengerMapper.insertRoomInvite(new Field3VO(mrno, no, null)));
            invited.addAll(nos);
            String names = names(selectRoomMember(mrno).stream().filter(m -> nos.contains(m.getUserno())).toList());
            return insertSystem(mrno, user.getUserno(), user.getUsernm() + "님이 " + names + "님을 초대했습니다.");
        });
    }

    public MessageVO insertInvite(String mrno, UserVO user, String members) {
        return insertInvite(mrno, user, members, new ArrayList<String>());
    }

    /**
     * 그룹 대화방에서 나가기. 방장이 나가면 먼저 들어온 사람이 방장이 된다. 안내 메시지를 반환한다.
     */
    public MessageVO deleteMember(String mrno, UserVO user) {
        return inTx(() -> {
            checkGroup(mrno, user.getUserno(), false);
            messengerMapper.deleteRoomMember(new Field3VO(mrno, user.getUserno(), null));
            String text = user.getUsernm() + "님이 나갔습니다.";
            List<RoomMemberVO> members = selectRoomMember(mrno);
            String next = members.stream().anyMatch(m -> "M".equals(m.getMmrole())) ? null : messengerMapper.selectNextManager(mrno);
            if (next != null) {
                messengerMapper.updateRoomManager(new Field3VO(mrno, next, null));
                text += " " + members.stream().filter(m -> m.getUserno().equals(next)).findFirst().get().getUsernm() + "님이 방장이 되었습니다.";
            }
            return insertSystem(mrno, user.getUserno(), text);
        });
    }

    /**
     * 내보내기. 방장만 할 수 있다.
     */
    public MessageVO deleteMemberByManager(String mrno, UserVO user, String targetno) {
        return inTx(() -> {
            checkGroup(mrno, user.getUserno(), true);
            RoomMemberVO target = findOther(mrno, user, targetno);
            messengerMapper.deleteRoomMember(new Field3VO(mrno, targetno, null));
            return insertSystem(mrno, user.getUserno(), user.getUsernm() + "님이 " + target.getUsernm() + "님을 내보냈습니다.");
        });
    }

    public MessageVO updateManager(String mrno, UserVO user, String targetno) {
        return inTx(() -> {
            checkGroup(mrno, user.getUserno(), true);
            RoomMemberVO target = findOther(mrno, user, targetno);
            if (!"Y".equals(target.getActiveyn())) {
                throw new UserError("로그인할 수 없는 사람은 방장이 될 수 없습니다.");
            }
            messengerMapper.updateRoomManager(new Field3VO(mrno, targetno, null));
            return insertSystem(mrno, user.getUserno(), target.getUsernm() + "님이 방장이 되었습니다.");
        });
    }

    private RoomMemberVO findOther(String mrno, UserVO user, String targetno) {
        return selectRoomMember(mrno).stream().filter(m -> m.getUserno().equals(targetno) && !targetno.equals(user.getUserno())).findFirst()
                .orElseThrow(() -> new UserError("참여자를 선택해 주세요."));
    }

    public MessageVO updateTitle(String mrno, UserVO user, String title) {
        String name = title == null ? "" : title.trim();
        checkTitle(name);
        if (name.isEmpty()) {
            throw new UserError("대화방 이름을 입력해 주세요.");
        }
        return inTx(() -> {
            checkGroup(mrno, user.getUserno(), true);
            messengerMapper.updateRoomTitle(new Field3VO(mrno, name, null));
            return insertSystem(mrno, user.getUserno(), user.getUsernm() + "님이 대화방 이름을 '" + name + "'(으)로 바꿨습니다.");
        });
    }

    /**
     * 초대 권한. Y: 누구나, N: 방장만
     */
    public MessageVO updateInviteyn(String mrno, UserVO user, String inviteyn) {
        return inTx(() -> {
            checkGroup(mrno, user.getUserno(), true);
            boolean all = "Y".equals(inviteyn);
            messengerMapper.updateRoomInviteyn(new Field3VO(mrno, all ? "Y" : "N", null));
            return insertSystem(mrno, user.getUserno(), all ? "이제 누구나 초대할 수 있습니다." : "이제 방장만 초대할 수 있습니다.");
        });
    }

    /**
     * 공지로 고정하거나(mmno) 내린다(null). 그룹 대화방은 방장만, 1:1과 자동으로 맞추는 방은 누구나 할 수 있다.
     */
    public MessageVO updateNotice(String mrno, UserVO user, Integer mmno) {
        RoomVO room = selectRoom(mrno, user.getUserno());
        if ("2".equals(room.getMrtype()) && room.getSrctype() == null && !"M".equals(room.getMmrole())) {
            throw new UserError("방장만 할 수 있습니다.");
        }
        if (mmno != null && !mrno.equals(selectReadable(mmno, user.getUserno()).getMrno())) {
            throw new UserError("이 대화방의 메시지가 아닙니다.");
        }
        return inTx(() -> {
            messengerMapper.updateRoomNotice(new Field3VO(mrno, mmno == null ? null : mmno.toString(), null));
            return insertSystem(mrno, user.getUserno(), user.getUsernm() + (mmno == null ? "님이 공지를 내렸습니다." : "님이 공지를 등록했습니다."));
        });
    }

    public MessageVO selectNotice(Integer noticeno) {
        MessageVO notice = noticeno == null ? null : messengerMapper.selectMessageOne(noticeno);
        return notice == null || "Y".equals(notice.getDeleteflag()) ? null : notice;
    }

    /** 나만의 설정: 알림(Y, M, N) */
    public void updateAlertyn(String mrno, String userno, String alertyn) {
        messengerMapper.updateMemberAlert(new Field3VO(mrno, userno, alertyn != null && alertyn.matches("[YMN]") ? alertyn : "Y"));
    }

    /** 나만의 설정: 목록 위에 고정 */
    public void updatePin(String mrno, String userno, String pinyn) {
        messengerMapper.updateMemberPin(new Field3VO(mrno, userno, "Y".equals(pinyn) ? "Y" : "N"));
    }

    /** 나만의 설정: 목록에서 숨기기. 새 메시지가 오면 다시 표시된다 */
    public void updateHide(String mrno, String userno) {
        messengerMapper.updateMemberHide(new Field3VO(mrno, userno, null));
    }

    /* =============================================================== 메시지 조회 */

    /**
     * 메시지를 50건씩 조회한다: {messages, hasOld, hasNew}
     * after: 이 번호 다음부터, before: 이 번호 전까지, around: 이 번호의 앞뒤, 모두 없으면 최근
     */
    public Map<String, Object> selectMessageList(String mrno, String userno, Integer after, Integer before, Integer around) {
        List<MessageVO> list = new ArrayList<MessageVO>();
        boolean hasOld, hasNew;
        if (around != null) {
            List<MessageVO> olds = selectMessages(mrno, userno, null, around, true, PAGE / 2 + 1);
            List<MessageVO> news = selectMessages(mrno, userno, around - 1, null, false, PAGE / 2 + 1);
            hasOld = olds.size() > PAGE / 2;
            hasNew = news.size() > PAGE / 2;
            list.addAll(hasOld ? olds.subList(1, olds.size()) : olds);
            list.addAll(hasNew ? news.subList(0, PAGE / 2) : news);
        } else if (after != null) {
            list.addAll(selectMessages(mrno, userno, after, null, false, PAGE + 1));
            hasOld = true;
            hasNew = list.size() > PAGE;
            if (hasNew) {
                list.remove(PAGE);
            }
        } else {
            list.addAll(selectMessages(mrno, userno, null, before, true, PAGE + 1));
            hasOld = list.size() > PAGE;
            hasNew = before != null;
            if (hasOld) {
                list.remove(0);
            }
        }
        setReactions(list);
        return new HashMap<String, Object>(Map.of("messages", list, "hasOld", hasOld, "hasNew", hasNew));
    }

    private List<MessageVO> selectMessages(String mrno, String userno, Integer from, Integer to, boolean desc, int limit) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("mrno", mrno);
        param.put("userno", userno);
        param.put("from", from);
        param.put("to", to);
        param.put("desc", desc);
        param.put("limit", limit);
        return messengerMapper.selectMessageList(param);
    }

    private void setReactions(List<MessageVO> list) {
        if (list.isEmpty()) {
            return;
        }
        Map<String, Map<String, List<String>>> all = new HashMap<String, Map<String, List<String>>>();
        for (Field3VO row : messengerMapper.selectReactionList(list.stream().map(MessageVO::getMmno).toList())) {
            all.computeIfAbsent(row.getField1(), key -> new TreeMap<String, List<String>>()).computeIfAbsent(row.getField3(), key -> new ArrayList<String>()).add(row.getField2());
        }
        list.forEach(m -> m.setReactions(all.get(m.getMmno().toString())));
    }

    /**
     * 볼 수 있는 메시지. 아니면 UserError
     */
    public MessageVO selectReadable(Integer mmno, String userno) {
        MessageVO message = mmno == null ? null : messengerMapper.selectMessageReadable(new Field3VO(mmno.toString(), userno, null));
        if (message == null) {
            throw new UserError("회수했거나 볼 수 없는 메시지입니다.");
        }
        return message;
    }

    /**
     * 검색, 파일 모아보기, 책갈피. 30건씩 최근 것부터 조회한다: {messages, hasOld}
     */
    public Map<String, Object> selectSearch(MessageSearchVO param) {
        param.setKeyword(escapeLike(param.getKeyword()));
        param.setSender(escapeLike(param.getSender()));
        for (String date : new String[] {param.getFromdate(), param.getTodate()}) {
            if (date != null && !date.isEmpty() && !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
                throw new UserError("날짜를 확인해 주세요.");
            }
        }
        List<MessageVO> list = new ArrayList<MessageVO>(messengerMapper.selectMessageSearch(param));
        boolean hasOld = list.size() > 30;
        return Map.of("messages", hasOld ? list.subList(0, 30) : list, "hasOld", hasOld);
    }

    /* =============================================================== 메시지 보내기 */

    /**
     * 보낼 수 있는 방인지. 1:1 상대가 퇴사했으면 보낼 수 없다.
     */
    public RoomVO checkSend(String mrno, String userno) {
        RoomVO room = selectRoom(mrno, userno);
        if (!"Y".equals(room.getActiveyn())) {
            throw new UserError("퇴사했거나 사용이 중지된 사용자에게는 보낼 수 없습니다.");
        }
        return room;
    }

    static String checkText(String contents) {
        String text = contents == null ? "" : contents.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new UserError("메시지는 " + MAX_LENGTH + "자 이내로 입력해 주세요.");
        }
        return text;
    }

    /**
     * 화면에서 붙인 번호로 이미 저장한 메시지. 응답을 받지 못해서 다시 보낸 경우이다. 없으면 null
     */
    public MessageVO selectSent(String userno, String clientid) {
        Integer mmno = clientid == null || clientid.isEmpty() ? null : messengerMapper.selectMessageByClient(new Field3VO(userno, clientid, null));
        return mmno == null ? null : messengerMapper.selectMessageOne(mmno);
    }

    public MessageVO insertMessage(String mrno, String userno, String contents) {
        MessageVO param = new MessageVO();
        param.setMrno(mrno);
        param.setUserno(userno);
        param.setMmcontents(contents);
        return insertMessage(param, null);
    }

    /**
     * 글 저장. mentions: 부른 사람의 번호(콤마 구분), all이면 전체. 저장된 메시지를 반환한다.
     */
    public MessageVO insertMessage(MessageVO param, String mentions) {
        param.setMmtype("T");
        param.setMmcontents(checkText(param.getMmcontents()));
        if (param.getClientid() != null && !param.getClientid().matches("[\\w-]{1,40}")) {
            param.setClientid(null);
        }
        if (param.getReplyno() != null && !param.getMrno().equals(selectReadable(param.getReplyno(), param.getUserno()).getMrno())) {
            throw new UserError("다른 대화방의 메시지에는 답장할 수 없습니다.");
        }
        return inTx(() -> {
            MessageVO ret = insertRow(param);
            ret.setMentions(insertMention(ret, mentions));
            return ret;
        });
    }

    /**
     * 글에 실제로 이름이 있는 참여자만 저장한다.
     */
    private List<String> insertMention(MessageVO message, String mentions) {
        List<String> nos = mentions == null || mentions.isEmpty() ? List.of() : Arrays.asList(mentions.split(","));
        if (nos.isEmpty()) {
            return List.of();
        }
        boolean all = nos.contains("all") && message.getMmcontents().contains("@전체");
        List<String> users = selectActiveMember(message.getMrno()).stream()
                .filter(m -> !m.getUserno().equals(message.getUserno()) && (all || (nos.contains(m.getUserno()) && message.getMmcontents().contains("@" + m.getUsernm()))))
                .map(RoomMemberVO::getUserno).toList();
        if (!users.isEmpty()) {
            messengerMapper.insertMention(Map.of("users", users, "mmno", message.getMmno(), "mrno", message.getMrno()));
        }
        return users;
    }

    /**
     * 파일 메시지. 모두 저장하거나 모두 저장하지 않는다.
     */
    public List<MessageVO> insertFiles(String mrno, String userno, List<MessageVO> files) {
        return inTx(() -> files.stream().map(file -> {
            file.setMrno(mrno);
            file.setUserno(userno);
            return insertRow(file);
        }).toList());
    }

    /**
     * 다른 대화방으로 전달. 파일은 복사하지 않고 함께 쓴다.
     */
    public List<MessageVO> insertForward(Integer mmno, String userno, List<String> mrnos) {
        MessageVO source = selectReadable(mmno, userno);
        if (mrnos.isEmpty() || mrnos.size() > MAX_FORWARD) {
            throw new UserError("전달할 대화방을 " + MAX_FORWARD + "개까지 선택해 주세요.");
        }
        mrnos.forEach(mrno -> checkSend(mrno, userno));
        return inTx(() -> mrnos.stream().map(mrno -> {
            MessageVO param = new MessageVO();
            param.setMrno(mrno);
            param.setUserno(userno);
            param.setMmtype(source.getMmtype());
            param.setMmcontents(source.getMmcontents());
            param.setRealname(source.getRealname());
            param.setFilesize(source.getFilesize());
            param.setThumbyn(source.getThumbyn());
            param.setMmurl(source.getMmurl());
            param.setFwdflag("Y");
            return insertRow(param);
        }).toList());
    }

    /**
     * 게시글, 결재 문서, 일정, 업무의 주소를 공유한다.
     */
    public MessageVO insertShare(String mrno, String userno, String url, String title) {
        if (url == null || !SHARE_URL.matcher(url).matches()) {
            throw new UserError("공유할 수 없는 화면입니다.");
        }
        String text = title == null || title.isBlank() ? "제목 없음" : title.trim();
        MessageVO param = new MessageVO();
        param.setMrno(mrno);
        param.setUserno(userno);
        param.setMmtype("C");
        param.setMmcontents(text.length() > 200 ? text.substring(0, 200) : text);
        param.setMmurl(url);
        return insertRow(param);
    }

    private MessageVO insertSystem(String mrno, String userno, String text) {
        MessageVO param = new MessageVO();
        param.setMrno(mrno);
        param.setUserno(userno);
        param.setMmtype("S");
        param.setMmcontents(text);
        return insertRow(param);
    }

    private MessageVO insertRow(MessageVO param) {
        messengerMapper.insertMessage(param);
        return messengerMapper.selectMessageOne(param.getMmno());
    }

    /* =============================================================== 메시지 고치기 */

    /**
     * 수정. 부른 사람이 새로 생겨도 다시 알리지 않는다.
     */
    public MessageVO updateMessage(Integer mmno, String userno, String contents) {
        MessageVO param = new MessageVO();
        param.setMmno(mmno);
        param.setUserno(userno);
        param.setMmcontents(checkText(contents));
        return inTx(() -> {
            messengerMapper.insertEdit(param);
            if (messengerMapper.updateMessage(param) == 0) {
                throw new UserError("보낸 지 24시간이 지나지 않은 본인의 글만 수정할 수 있습니다.");
            }
            return messengerMapper.selectMessageOne(mmno);
        });
    }

    /**
     * 메시지 회수. 내용은 보관 기간(recalldays) 뒤에 지운다. 회수할 수 없으면 UserError
     */
    public MessageVO deleteMessage(Integer mmno, String userno) {
        return inTx(() -> {
            if (messengerMapper.deleteMessage(new Field3VO(String.valueOf(mmno), userno, null)) == 0) {
                throw new UserError("보낸 지 24시간이 지나지 않은 본인의 메시지만 회수할 수 있습니다.");
            }
            messengerMapper.deleteMentionByMessage(mmno);
            messengerMapper.deleteReactionByMessage(mmno);
            messengerMapper.deleteBookmarkByMessage(mmno);
            messengerMapper.clearNoticeByMessage(mmno);
            return messengerMapper.selectMessageOne(mmno);
        });
    }

    /**
     * 반응을 남기거나, 이미 남겼으면 지운다. 반응이 바뀐 메시지를 반환한다.
     */
    public MessageVO updateReaction(Integer mmno, String userno, String emoji) {
        MessageVO message = selectReadable(mmno, userno);
        if (emoji == null || !emoji.matches("[1-6]")) {
            throw new UserError("반응을 선택해 주세요.");
        }
        Field3VO param = new Field3VO(mmno.toString(), userno, emoji);
        if (messengerMapper.deleteReaction(param) == 0) {
            messengerMapper.insertReaction(param);
        }
        setReactions(List.of(message));
        return message;
    }

    /**
     * 책갈피를 하거나, 이미 했으면 지운다. 책갈피했으면 true
     */
    public boolean updateBookmark(Integer mmno, String userno) {
        selectReadable(mmno, userno);
        Field3VO param = new Field3VO(mmno.toString(), userno, null);
        return messengerMapper.deleteBookmark(param) == 0 && messengerMapper.insertBookmark(param) > 0;
    }

    public void updateReadno(String mrno, String userno) {
        updateReadno(mrno, userno, Integer.MAX_VALUE);
    }

    /**
     * 화면에 표시한 메시지까지 읽음 처리. 새로 읽은 메시지가 있으면 마지막으로 읽은 번호, 없으면 null
     */
    public Integer updateReadno(String mrno, String userno, int mmno) {
        Field3VO param = new Field3VO(mrno, userno, String.valueOf(mmno));
        return messengerMapper.updateReadno(param) == 0 ? null : messengerMapper.selectReadno(param);
    }

    /* =============================================================== 예약 발송 */

    public List<ReserveMessageVO> selectReserveList(String userno) {
        return messengerMapper.selectReserveMessageList(userno);
    }

    /**
     * 예약하거나 예약한 것을 고친다. (rvno)
     */
    public void insertReserve(ReserveMessageVO param) {
        param.setRvcontents(checkText(param.getRvcontents()));
        LocalDateTime date;
        try {
            date = LocalDateTime.parse(param.getSenddate());
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("보낼 일시를 확인해 주세요.");
        }
        if (!date.isAfter(LocalDateTime.now()) || date.isAfter(LocalDateTime.now().plusDays(30))) {
            throw new UserError("지금부터 30일 안의 일시를 선택해 주세요.");
        }
        param.setSenddate(date.toString().replace('T', ' '));
        if (param.getRvno() != null) {
            if (messengerMapper.updateReserveMessage(param) == 0) {
                throw new UserError("이미 보냈거나 없는 예약입니다.");
            }
            return;
        }
        checkSend(param.getMrno(), param.getUserno());
        if (messengerMapper.selectReserveCount(param.getUserno()) >= MAX_RESERVE) {
            throw new UserError("예약은 " + MAX_RESERVE + "건까지 할 수 있습니다.");
        }
        messengerMapper.insertReserveMessage(param);
    }

    public void deleteReserve(Integer rvno, String userno) {
        ReserveMessageVO param = new ReserveMessageVO();
        param.setRvno(rvno);
        param.setUserno(userno);
        if (messengerMapper.deleteReserveMessage(param) == 0) {
            throw new UserError("이미 보냈거나 없는 예약입니다.");
        }
    }
}
