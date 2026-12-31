package gu.member;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * 개인 설정. 로그인한 모든 화면(JSP)에서 my로 사용한다. 여러 요청이 함께 사용하므로 만든 뒤에는 바꾸지 않는다.
 * 정하지 않은 항목은 빈 문자열이고, 이때는 화면의 기본 동작을 따른다. DB에 잘못된 값이 있어도 정하지 않은 것으로 본다.
 */
public class UserConfig {
    /** 화면에 바로 표시하는 알림을 끌 수 있는 메뉴. 알림의 종류와의 관계는 MessengerNotifier에 있다. */
    static final List<String> ALERTS = List.of("sign", "board", "mail", "schedule", "project", "attend", "messenger");
    /** 끈 알림. 메뉴를 콤마로 연결한다. */
    static final String MUTE = "mute";
    /** 항목마다 고를 수 있는 값. 항목을 추가하면 myInfoForm.jsp에도 추가한다. */
    static final Map<String, List<String>> VALUES = Map.ofEntries(
            Map.entry("rows", List.of("10", "20", "30", "50")),
            Map.entry("view", List.of("month", "week", "day")),
            Map.entry("scope", List.of("Y", "D", "N")),
            Map.entry("alarm", List.of("0", "10", "30", "60", "1440")),
            Map.entry("home", List.of("signApprovalList", "receiveMailList", "scheduleList", "boardList", "myTaskList", "attendList", "messenger")),
            Map.entry("lang", List.of("ko", "en")),
            Map.entry("status", List.of("busy", "away")),
            Map.entry("dndfrom", hours()),
            Map.entry("dndto", hours()),
            Map.entry("offwork", List.of("Y")),
            Map.entry("preview", List.of("N")),
            Map.entry("sound", List.of("Y")));

    private final Map<String, String> config;
    private final List<String> mutes;

    public UserConfig(Map<String, String> config) {
        this.config = Map.copyOf(config);
        this.mutes = Arrays.stream(config.getOrDefault(MUTE, "").split(",")).filter(ALERTS::contains).toList();
    }

    /**
     * 지금 요청한 사용자의 설정. 로그인하지 않았거나 예약 작업처럼 요청이 없으면 null
     */
    public static UserConfig current() {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        return request == null ? null : (UserConfig) request.getAttribute("my", RequestAttributes.SCOPE_REQUEST);
    }

    private static List<String> hours() {
        return IntStream.range(0, 24).mapToObj(h -> String.format("%02d", h)).toList();
    }

    private String get(String key) {
        String value = config.getOrDefault(key, "");
        return VALUES.get(key).contains(value) ? value : "";
    }

    private Integer getInt(String key) {
        String value = get(key);
        return value.isEmpty() ? null : Integer.valueOf(value);
    }

    /** 목록에 표시할 줄 수. 없으면 null */
    public Integer getRows() {
        return getInt("rows");
    }

    /** 일정의 기본 보기: month, week, day */
    public String getView() {
        return get("view");
    }

    /** 일정의 기본 범위: Y 회사, D 부서, N 개인 */
    public String getScope() {
        return get("scope");
    }

    /** 새 일정의 미리 알림(분). 없으면 null */
    public Integer getAlarm() {
        return getInt("alarm");
    }

    /** 로그인한 뒤에 열 화면의 주소 */
    public String getHome() {
        return get("home");
    }

    public String getLang() {
        return get("lang");
    }

    /** 메신저에 표시할 상태. busy 방해 금지(알림을 띄우지 않는다), away 자리 비움, 없으면 자동 */
    public String getStatus() {
        return get("status");
    }

    /** 알림을 띄우지 않을 시간의 시작(00~23) */
    public String getDndfrom() {
        return get("dndfrom");
    }

    public String getDndto() {
        return get("dndto");
    }

    /** Y면 근무 시간이 아닐 때와 휴일에 알림을 띄우지 않는다 */
    public String getOffwork() {
        return get("offwork");
    }

    /** N이면 알림에 내용을 표시하지 않는다 */
    public String getPreview() {
        return get("preview");
    }

    /** Y면 알림 소리를 낸다 */
    public String getSound() {
        return get("sound");
    }

    public List<String> getMutes() {
        return mutes;
    }
}
