package gu.admin.ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import gu.attend.AttendMapper;
import gu.common.Field3VO;
import gu.common.TtlCache;

/**
 * 화면 설정: 브랜드, 테마, 메뉴, 첫 화면. COM_CONFIG에 ui.으로 시작하는 이름으로 저장한다.
 */
@Service
public class UiSvc {
    /* 메뉴별 주소. 새 화면의 주소가 이 규칙에 맞지 않으면 추가한다. contactSelect는 메일의 받는 사람 선택, messengerWs는 모든 알림이 함께 쓰는 연결이다. */
    private static final Map<String, Pattern> URLS = Map.of(
            "board", Pattern.compile("^/?(board|userPost).*"),
            "sign", Pattern.compile("^/?sign.*"),
            "schedule", Pattern.compile("^/?(schedule|calendarFeed|mainWeekCalendar).*"),
            "reserve", Pattern.compile("^/?reserve(?!Mail).*"),
            "attend", Pattern.compile("^/?(attend|leave).*"),
            "project", Pattern.compile("^/?(project|task|myTask).*"),
            "messenger", Pattern.compile("^/?messenger(?!Ws).*"),
            "mail", Pattern.compile("^/?(mail|receiveMail|contactSelect).*"),
            "contact", Pattern.compile("^/?contact(?!Select).*"));

    private final AttendMapper attendMapper;
    private final TransactionTemplate tx;

    public UiSvc(AttendMapper attendMapper, TransactionTemplate tx) {
        this.attendMapper = attendMapper;
        this.tx = tx;
    }

    private final TtlCache<String, UiVO> cache = new TtlCache<String, UiVO>(60);

    public UiVO selectUi() {
        return cache.get("ui", () -> {
            Map<String, String> config = new HashMap<String, String>();
            attendMapper.selectConfigList().forEach(row -> config.put(row.getField1(), row.getField2()));
            return new UiVO(config);
        });
    }

    /**
     * 메뉴를 사용하는지 여부. menu: UiVO.MENUS
     */
    public boolean isOn(String menu) {
        return selectUi().getOn().get(menu);
    }

    /**
     * 사용할 수 있는 주소인지 여부. 끈 메뉴의 화면이면 false. 메뉴에 속하지 않은 주소는 항상 true
     */
    public boolean isUrlOn(String url) {
        List<String> menus = selectUi().getMenus();
        return url == null || URLS.entrySet().stream().noneMatch(e -> !menus.contains(e.getKey()) && e.getValue().matcher(url).matches());
    }

    /**
     * 저장. 값이 null이면 지운다. (기본값 사용)
     */
    public void saveUi(Map<String, String> config) {
        tx.executeWithoutResult(status -> config.forEach((key, value) -> {
            if (value == null) {
                attendMapper.deleteConfig(key);
            } else {
                attendMapper.saveConfig(new Field3VO(key, value, null));
            }
        }));
        cache.clear();
    }

    /**
     * 모두 기본값으로 되돌린다.
     */
    public void deleteUi() {
        attendMapper.deleteUiConfig();
        cache.clear();
    }
}
