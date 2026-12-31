package gu.admin.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 화면 설정. 모든 화면(JSP)에서 ui로 사용한다. 여러 요청이 함께 사용하므로 만든 뒤에는 바꾸지 않는다.
 * DB에 잘못된 값이 있어도 화면이 깨지지 않도록 읽을 때도 값을 확인하고, 맞지 않으면 기본값을 쓴다.
 */
public class UiVO {
    /** 메뉴와 기본 순서. 메뉴 이름은 message.properties에 있다. */
    static final List<String> MENUS = List.of("board", "sign", "schedule", "reserve", "attend", "project", "messenger", "mail", "contact");
    /** 첫 화면의 카드와 기본 순서 */
    static final List<String> CARDS = List.of("calendar", "attend", "summary", "sign", "schedule", "project", "news", "notice", "timeline");
    /** 카드가 사용하는 메뉴. 메뉴를 끄면 카드도 표시하지 않는다. summary는 항목마다 다르다. */
    private static final Map<String, String> CARD_MENU = Map.of("calendar", "schedule", "attend", "attend", "sign", "sign", "schedule", "schedule",
            "project", "project", "news", "board", "notice", "board", "timeline", "board");
    static final String DEFAULT_COLOR = "#337ab7";

    private final String name;          // 사이트 이름. 없으면 message.properties의 이름
    private final String login;         // 로그인 화면의 안내 문구
    private final String logo;          // 저장된 파일명
    private final String favicon;
    private final String color;
    private final String menuTheme;     // light, dark
    private final String font;          // S, M, L
    private final String list;          // S, M, L
    private final Map<String, Boolean> on;          // 메뉴 -> 사용 여부. 설정한 순서
    private final Map<String, Boolean> home;        // 카드 -> 표시 여부. 설정한 순서
    private final List<String> menus = new ArrayList<String>();     // 사용하는 메뉴
    private final List<String> cards = new ArrayList<String>();     // 표시할 카드
    private final String css;

    public UiVO(Map<String, String> config) {
        name = config.get("ui.name");
        login = config.get("ui.login");
        logo = config.get("ui.logo");
        favicon = config.get("ui.favicon");
        color = UiTheme.isColor(config.get("ui.color")) ? config.get("ui.color") : DEFAULT_COLOR;
        menuTheme = toMenuTheme(config.get("ui.menuTheme"));
        font = toSize(config.get("ui.font"));
        list = toSize(config.get("ui.list"));
        on = toMap(config.get("ui.menu"), MENUS);
        home = toMap(config.get("ui.home"), CARDS);
        css = UiTheme.toCss(color, menuTheme, font, list);

        on.forEach((key, use) -> {
            if (use) {
                menus.add(key);
            }
        });
        home.forEach((key, use) -> {
            if (use && ("summary".equals(key) ? on.get("sign") || on.get("schedule") || on.get("project") : on.get(CARD_MENU.get(key)))) {
                cards.add(key);
            }
        });
    }

    static String toMenuTheme(String value) {
        return "dark".equals(value) ? value : "light";
    }

    static String toSize(String value) {
        return "S".equals(value) || "L".equals(value) ? value : "M";
    }

    /**
     * "board,-mail,..."을 순서가 있는 Map으로 변환. -는 사용하지 않는 것이다. 모르는 이름은 버리고, 없는 이름(새로 추가된 기능)은 사용하는 것으로 끝에 붙인다.
     */
    static Map<String, Boolean> toMap(String value, List<String> keys) {
        Map<String, Boolean> ret = new LinkedHashMap<String, Boolean>();
        for (String item : (value == null ? "" : value).split(",")) {
            String key = item.startsWith("-") ? item.substring(1) : item;
            if (keys.contains(key)) {
                ret.putIfAbsent(key, !item.startsWith("-"));
            }
        }
        keys.forEach(key -> ret.putIfAbsent(key, true));
        return ret;
    }

    public String getName() {
        return name;
    }

    public String getLogin() {
        return login;
    }

    public String getLogo() {
        return logo;
    }

    public String getFavicon() {
        return favicon;
    }

    public String getColor() {
        return color;
    }

    public String getMenuTheme() {
        return menuTheme;
    }

    public String getFont() {
        return font;
    }

    public String getList() {
        return list;
    }

    public Map<String, Boolean> getOn() {
        return on;
    }

    public Map<String, Boolean> getHome() {
        return home;
    }

    public List<String> getMenus() {
        return menus;
    }

    public List<String> getCards() {
        return cards;
    }

    public String getCss() {
        return css;
    }
}
