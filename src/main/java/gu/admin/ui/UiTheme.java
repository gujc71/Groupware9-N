package gu.admin.ui;

import java.util.Map;

/**
 * 화면 설정의 색상과 크기를 CSS 변수로 만든다. 기본값과 변수의 사용은 sb-admin-2.css에 있다.
 * 진하거나 옅은 색은 CSS에서 color-mix()로 만들고, 여기서는 글자가 잘 보이도록 대비를 계산한다.
 */
public class UiTheme {
    static final double MIN_CONTRAST = 4.5;     // WCAG AA
    static final double DARK_CONTRAST = 5.5;    // 선택한 줄처럼 조금 더 밝은 바탕에도 쓴다
    static final int DARK_GRAY = 35;            // 어두운 바탕(sb-admin-2.css의 --bs-body-bg)의 밝기
    private static final Map<String, String> FONT = Map.of("S", ".8125rem", "M", ".875rem", "L", "1rem");
    /* 목록 한 줄의 높이와 위 여백 */
    private static final Map<String, String[]> LIST = Map.of("S", new String[] {"29px", "3px"}, "M", new String[] {"35px", "5px"}, "L", new String[] {"45px", "10px"});

    private UiTheme() {
    }

    public static boolean isColor(String color) {
        return color != null && color.matches("#[0-9a-fA-F]{6}");
    }

    /**
     * 확인한 값(isColor, UiVO.toMenuTheme, UiVO.toSize)만 넘긴다.
     */
    static String toCss(String color, String menuTheme, String font, String list) {
        int[] primary = toRgb(color);
        boolean white = contrast(primary, 255) >= MIN_CONTRAST;
        boolean dark = "dark".equals(menuTheme);
        int[] link = primary;       // 바탕 위의 글자. 읽을 수 있을 때까지 흰 바탕에서는 어둡게, 어두운 바탕에서는 밝게 한다
        while (contrast(link, dark ? DARK_GRAY : 255) < (dark ? DARK_CONTRAST : MIN_CONTRAST)) {
            link = dark ? lighten(link, .05) : darken(link, .95);
        }
        int[] hover = dark ? lighten(link, .35) : darken(link, .68);

        StringBuilder css = new StringBuilder(":root{");
        css.append("--gw-primary:").append(color)
            .append(";--gw-on-primary:").append(white ? "#fff" : "#000")
            .append(";--gw-shade:").append(white ? "#000" : "#fff")
            .append(";--bs-primary-rgb:").append(toList(primary))
            .append(";--bs-link-color:rgb(").append(toList(link)).append(");--bs-link-color-rgb:").append(toList(link))
            .append(";--bs-link-hover-color:rgb(").append(toList(hover)).append(");--bs-link-hover-color-rgb:").append(toList(hover))
            .append(";--gw-font-size:").append(FONT.get(font))
            .append(";--gw-list-height:").append(LIST.get(list)[0])
            .append(";--gw-list-pad:").append(LIST.get(list)[1]);
        if (dark) {
            css.append(";--gw-menu-bg:#1f2933;--gw-menu-border:#323f4b;--gw-menu-hover:#323f4b;--gw-menu-color:#cbd2d9;--gw-menu-hover-color:#fff;--gw-menu-brand:#fff;--gw-menu-icon:invert(1)");
        }
        return css.append("}").toString();
    }

    private static int[] toRgb(String color) {
        int rgb = Integer.parseInt(color.substring(1), 16);
        return new int[] {rgb >> 16, rgb >> 8 & 255, rgb & 255};
    }

    private static int[] darken(int[] rgb, double rate) {
        return new int[] {(int) (rgb[0] * rate), (int) (rgb[1] * rate), (int) (rgb[2] * rate)};
    }

    private static int[] lighten(int[] rgb, double rate) {
        int[] ret = new int[3];
        for (int i = 0; i < 3; i++) {
            ret[i] = Math.min(255, (int) Math.ceil(rgb[i] + (255 - rgb[i]) * rate));
        }
        return ret;
    }

    private static String toList(int[] rgb) {
        return rgb[0] + "," + rgb[1] + "," + rgb[2];
    }

    /**
     * 회색(gray: 0~255)과의 명암비. 1~21
     */
    private static double contrast(int[] rgb, int gray) {
        double a = luminance(rgb);
        double b = luminance(new int[] {gray, gray, gray});
        return (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
    }

    private static double luminance(int[] rgb) {
        double[] weight = {.2126, .7152, .0722};
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double c = rgb[i] / 255.0;
            sum += weight[i] * (c <= .04045 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4));
        }
        return sum;
    }
}
