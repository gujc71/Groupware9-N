package gu.messenger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import gu.common.Lang;
import gu.member.UserConfig;
import gu.member.UserConfigSvc;

/**
 * 메시지와 알림을 화면(WebSocket)과 기기(푸시)로 보낸다. 받는 사람의 알림 설정에 따라 다음을 함께 보낸다.
 * lang: 받는 사람의 언어. 화면은 한국어로 받아서 번역하고(notify.js) 푸시는 여기에서 번역한다
 * quiet: 숫자만 늘리고 띄우지 않는다, hide: 내용을 감춘다, sound: 소리를 낸다, mention: 나를 부른 메시지
 */
@Service
public class MessengerNotifier {
    // 알림의 종류 -> 개인 설정에서 끄는 메뉴 (UserConfig.ALERTS). 여기에 없는 종류는 항상 띄운다
    private static final Map<String, String> ALERT_MENU = Map.of("결재", "sign", "댓글", "board", "필독", "board", "메일", "mail", "일정", "schedule", "업무", "project", "근태", "attend");

    private record Flag(boolean quiet, boolean hide, boolean sound, boolean mention, String lang) {
    }

    private final MessengerHandler messengerHandler;
    private final MessengerSvc messengerSvc;
    private final PresenceSvc presenceSvc;
    private final PushSvc pushSvc;
    private final UserConfigSvc userConfigSvc;

    public MessengerNotifier(MessengerHandler messengerHandler, MessengerSvc messengerSvc, PresenceSvc presenceSvc, PushSvc pushSvc,
            UserConfigSvc userConfigSvc) {
        this.messengerHandler = messengerHandler;
        this.messengerSvc = messengerSvc;
        this.presenceSvc = presenceSvc;
        this.pushSvc = pushSvc;
        this.userConfigSvc = userConfigSvc;
    }

    /**
     * 새 메시지를 참여자에게 보낸다.
     */
    public void sendMessage(MessageVO message) {
        List<RoomMemberVO> members = messengerSvc.selectActiveMember(message.getMrno());
        Map<String, String> alerts = new HashMap<String, String>();
        members.forEach(m -> alerts.put(m.getUserno(), m.getAlertyn()));
        List<String> mentions = message.getMentions() == null ? List.of() : message.getMentions();
        boolean system = "S".equals(message.getMmtype());

        Map<Flag, List<String>> groups = group(alerts.keySet(), userno -> {
            UserConfig config = userConfigSvc.selectConfig(userno);
            boolean mention = mentions.contains(userno), all = "Y".equals(alerts.get(userno));
            boolean quiet = system || userno.equals(message.getUserno()) || !(all || (mention && "M".equals(alerts.get(userno))))
                    || config.getMutes().contains("messenger") || presenceSvc.isQuiet(config);
            return new Flag(quiet, "N".equals(config.getPreview()), "Y".equals(config.getSound()), mention, config.getLang());
        });
        String kind = "F".equals(message.getMmtype()) ? "[파일]" : "C".equals(message.getMmtype()) ? "[공유]" : null;
        groups.forEach((flag, users) -> {
            // 메뉴의 숫자는 알림을 끈 방을 세지 않는다 (selectUnreadCount)
            Map<Boolean, List<String>> counted = new HashMap<Boolean, List<String>>();
            users.forEach(no -> counted.computeIfAbsent("Y".equals(alerts.get(no)) || (flag.mention && "M".equals(alerts.get(no))), key -> new ArrayList<String>()).add(no));
            counted.forEach((count, list) -> messengerHandler.send(list, toMap(flag, "push", "message", "message", message, "count", count)));
            if (!flag.quiet) {
                String title = flag.hide ? Lang.translate("새 메시지", flag.lang) : message.getUsernm() + (flag.mention ? " " + Lang.translate("(멘션)", flag.lang) : "");
                String body = flag.hide ? "" : (kind == null ? "" : Lang.translate(kind, flag.lang) + " ") + message.getMmcontents();
                pushSvc.send(users, title, body, "messenger?mrno=" + message.getMrno(), "msg:" + message.getMrno());
            }
        });
    }

    /**
     * 대화방에 초대된 사람에게 알린다.
     */
    public void sendInvite(String mrno, String title, String usernm, Collection<String> users) {
        sendAlert(users, "메신저", usernm + "님이 대화방에 초대했습니다: " + title, "messenger?mrno=" + mrno, "messenger", "invite");
    }

    /**
     * 메시지가 아닌 알림: 결재, 일정, 업무 등 (AlertSvc)
     */
    public void sendAlert(Collection<String> users, String altype, String title, String url) {
        sendAlert(users, altype, title, url, ALERT_MENU.get(altype), "alert");
    }

    private void sendAlert(Collection<String> users, String altype, String title, String url, String menu, String push) {
        group(users, userno -> {
            UserConfig config = userConfigSvc.selectConfig(userno);
            return new Flag((menu != null && config.getMutes().contains(menu)) || presenceSvc.isQuiet(config), "N".equals(config.getPreview()), "Y".equals(config.getSound()), false, config.getLang());
        }).forEach((flag, list) -> {
            messengerHandler.send(list, toMap(flag, "push", push, "altype", altype, "altitle", title, "alurl", url));
            if (!flag.quiet) {
                String head = "[" + Lang.translate(altype, flag.lang) + "]";
                String text = "필독".equals(altype) ? title : Lang.translate(title, flag.lang);        // 필독은 글의 제목이다
                pushSvc.send(list, flag.hide ? head : head + " " + text, flag.hide ? Lang.translate("새 알림이 있습니다.", flag.lang) : "", url, "alert:" + url);
            }
        });
    }

    /**
     * 화면만 갱신하는 내용(읽음, 회수, 수정, 반응 등)을 참여자에게 보낸다.
     */
    public void sendRoom(String mrno, Map<String, Object> value) {
        messengerHandler.send(messengerSvc.selectActiveMember(mrno).stream().map(RoomMemberVO::getUserno).toList(), value);
    }

    public void send(Collection<String> users, Map<String, Object> value) {
        messengerHandler.send(users, value);
    }

    private Map<Flag, List<String>> group(Collection<String> users, Function<String, Flag> func) {
        Map<Flag, List<String>> ret = new LinkedHashMap<Flag, List<String>>();
        users.forEach(userno -> ret.computeIfAbsent(func.apply(userno), key -> new ArrayList<String>()).add(userno));
        return ret;
    }

    private Map<String, Object> toMap(Flag flag, Object... values) {
        Map<String, Object> ret = new HashMap<String, Object>(Map.of("quiet", flag.quiet, "hide", flag.hide, "sound", flag.sound, "mention", flag.mention));
        for (int i = 0; i < values.length; i += 2) {
            ret.put(values[i].toString(), values[i + 1]);
        }
        return ret;
    }
}
