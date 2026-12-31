package gu.messenger;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import gu.attend.AttendMapper;
import gu.attend.AttendSvc;
import gu.attend.LeaveVO;
import gu.common.TtlCache;
import gu.member.UserConfig;
import gu.member.UserConfigSvc;
import gu.schedule.ScheduleSvc;

/**
 * 사용자의 상태: 접속 여부, 직접 정한 상태, 휴가와 일정(근태와 일정에서 자동으로 표시).
 */
@Service
public class PresenceSvc {
    private final AttendMapper attendMapper;
    private final MessengerMapper messengerMapper;
    private final MessengerHandler messengerHandler;
    private final UserConfigSvc userConfigSvc;
    private final ScheduleSvc scheduleSvc;
    private final AttendSvc attendSvc;

    public PresenceSvc(AttendMapper attendMapper, MessengerMapper messengerMapper, MessengerHandler messengerHandler, UserConfigSvc userConfigSvc,
            @Lazy ScheduleSvc scheduleSvc, @Lazy AttendSvc attendSvc) {
        this.attendMapper = attendMapper;
        this.messengerMapper = messengerMapper;
        this.messengerHandler = messengerHandler;
        this.userConfigSvc = userConfigSvc;
        this.scheduleSvc = scheduleSvc;
        this.attendSvc = attendSvc;
    }

    private final TtlCache<String, Set<String>> cache = new TtlCache<String, Set<String>>(60);
    private final TtlCache<LocalDate, Boolean> dayOffCache = new TtlCache<LocalDate, Boolean>(600);

    /**
     * 사용자번호 -> {online, state}. state: busy 방해 금지, leave 휴가, meeting 일정 중, away 자리 비움, 없으면 빈 글자
     */
    public Map<String, Map<String, Object>> selectStatus(Collection<String> usernos) {
        Set<String> leaves = cache.get("leave", this::selectLeave);
        Set<String> meetings = cache.get("meeting", () -> new HashSet<String>(messengerMapper.selectMeetingUser()));
        Map<String, Map<String, Object>> ret = new HashMap<String, Map<String, Object>>();
        for (String userno : usernos) {
            String online = messengerHandler.getState(userno);
            String mine = online == null ? "" : userConfigSvc.selectConfig(userno).getStatus();
            String state = !mine.isEmpty() ? mine : leaves.contains(userno) ? "leave" : online == null ? "" : meetings.contains(userno) ? "meeting" : "I".equals(online) ? "away" : "";
            ret.put(userno, Map.of("online", online != null, "state", state));
        }
        return ret;
    }

    /**
     * 지금 휴가인 사람. 반차는 13시를 기준으로 나눈다.
     */
    private Set<String> selectLeave() {
        String today = LocalDate.now().toString();
        boolean morning = LocalTime.now().getHour() < 13;
        Set<String> ret = new HashSet<String>();
        for (LeaveVO leave : attendMapper.selectLeavePeriod(Map.of("from", today, "to", today))) {
            String reason = leave.getAlreason() == null ? "" : leave.getAlreason();
            if (!reason.contains(morning ? "오후 반차" : "오전 반차")) {
                ret.add(leave.getUserno());
            }
        }
        return ret;
    }

    /**
     * 알림을 띄우지 않을 때인지: 방해 금지 상태, 방해 금지 시간, 근무 시간이 아닐 때 받지 않도록 정한 경우
     */
    public boolean isQuiet(UserConfig config) {
        return "busy".equals(config.getStatus()) || isQuietTime(config, LocalTime.now()) || ("Y".equals(config.getOffwork()) && isOffWork());
    }

    static boolean isQuietTime(UserConfig config, LocalTime now) {
        if (config.getDndfrom().isEmpty() || config.getDndto().isEmpty()) {
            return false;
        }
        int from = Integer.parseInt(config.getDndfrom()), to = Integer.parseInt(config.getDndto()), hour = now.getHour();
        return from <= to ? hour >= from && hour < to : hour >= from || hour < to;       // 22시~7시처럼 자정을 넘길 수 있다
    }

    private boolean isOffWork() {
        if (dayOffCache.get(LocalDate.now(), () -> scheduleSvc.getDayOff(LocalDate.now()) != null)) {
            return true;
        }
        Map<String, String> work = attendSvc.selectConfig();
        String now = LocalTime.now().toString();
        return now.compareTo(work.get("work.start")) < 0 || now.compareTo(work.get("work.end")) >= 0;
    }
}
