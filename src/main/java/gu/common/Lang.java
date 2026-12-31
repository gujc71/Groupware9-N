package gu.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.context.i18n.LocaleContextHolder;

import tools.jackson.databind.ObjectMapper;

/**
 * 다국어. 한국어 문구가 그대로 키이고 영어는 화면의 스크립트와 같이 쓰는 js/lang_en.js에 있다. 사전에 없으면 한국어로 표시한다.
 * JSP: ${t['문구']}, 값이 들어가면 ${t.f('%s명', 값)}, 서버가 만들었거나 저장한 문장은 ${t.tr(값)}. HTML로 바꾸지 않으므로 사용자의 글이 들어가면 c:out으로 감싼다.
 * 서버의 안내(UserError 등)는 한국어로 쓰면 보내기 직전에 번역한다 (LangAdvice, common/message.jsp)
 */
public class Lang extends AbstractMap<String, String> {
    private record Rule(String key, Pattern pattern) {
    }

    private static final Pattern HOLE = Pattern.compile("%(?:(\\d)\\$)?s");
    private static final Pattern USER_TEXT = Pattern.compile("[:\\]] %s$");
    private static final Pattern KOREAN = Pattern.compile("[가-힣]");

    private static volatile Map<String, String> dict = Map.of();
    private static volatile List<Rule> rules = List.of();

    /**
     * js/lang_en.js를 읽는다. var langText = 뒤는 JSON이다. 고친 뒤에는 서버를 다시 시작해야 한다.
     */
    @SuppressWarnings("unchecked")
    public static void load(InputStream file) throws IOException {
        String text = new String(file.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new ObjectMapper().readValue(text.substring(text.indexOf("langText = {") + 11, text.lastIndexOf('}') + 1), Map.class);
        // 글자가 많이 맞는 문장부터 찾는다
        rules = map.keySet().stream().filter(key -> key.contains("%s") && !key.contains("|"))
                .sorted(Comparator.comparingInt((String key) -> key.replace("%s", "").length()).reversed())
                .map(key -> new Rule(key, Pattern.compile(Pattern.compile("%s").splitAsStream(key + "\0").map(part -> Pattern.quote(part.replace("\0", "")))
                        .collect(Collectors.joining("(.+?)")), Pattern.DOTALL)))
                .toList();
        dict = map;
    }

    /**
     * 요청한 사용자의 언어. 예약 작업처럼 요청이 없으면 한국어
     */
    private static boolean isEnglish() {
        return LocaleContextHolder.getLocaleContext() != null && isEnglish(LocaleContextHolder.getLocale().getLanguage());
    }

    private static boolean isEnglish(String lang) {
        return Locale.ENGLISH.getLanguage().equals(lang);
    }

    private static String find(String key, boolean english) {
        String ret = english ? dict.get(key) : null;
        return ret == null ? key.substring(key.indexOf('|') + 1) : ret;       // "요일|일"의 앞은 같은 글자를 구분하는 것
    }

    private static String fill(String text, Object... args) {
        int[] no = {0};
        return HOLE.matcher(text).replaceAll(match -> Matcher.quoteReplacement(String.valueOf(args[match.group(1) == null ? no[0]++ : Integer.parseInt(match.group(1)) - 1])));
    }

    /**
     * 서버가 만든 문장. 사전의 "%s님이 나갔습니다."처럼 값이 들어간 문장도 찾는다. ": %s"로 끝나는 값은 제목 같은 사용자의 글이므로 그대로 둔다.
     */
    public static String translate(String text) {
        return isEnglish() ? toEnglish(text) : text;
    }

    public static String translate(String text, String lang) {
        return isEnglish(lang) ? toEnglish(text) : text;
    }

    private static String toEnglish(String text) {
        if (text == null || !KOREAN.matcher(text).find()) {
            return text;
        }
        String same = dict.get(text);
        if (same != null) {
            return same;
        }
        if (text.contains("\n")) {
            return text.lines().map(Lang::toEnglish).collect(Collectors.joining("\n"));
        }
        for (Rule rule : rules) {
            Matcher match = rule.pattern.matcher(text);
            if (match.matches()) {
                Object[] args = new Object[match.groupCount()];
                for (int i = 0; i < args.length; i++) {
                    boolean user = i == args.length - 1 && USER_TEXT.matcher(rule.key).find();
                    args[i] = user ? match.group(i + 1) : toEnglish(match.group(i + 1));
                }
                return fill(dict.get(rule.key), args);
            }
        }
        return text;
    }

    /**
     * JSP의 ${t['문구']}. ${t.lang}은 언어(ko, en)
     */
    @Override
    public String get(Object key) {
        if ("lang".equals(key)) {
            return isEnglish() ? "en" : "ko";
        }
        return key == null ? "" : find(key.toString(), isEnglish());
    }

    public String f(String key, Object... args) {
        return fill(find(key, isEnglish()), args);
    }

    public String tr(String text) {
        return translate(text);
    }

    @Override
    public Set<Entry<String, String>> entrySet() {
        return Set.of();
    }
}
