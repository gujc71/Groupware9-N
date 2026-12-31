package gu.sign;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.springframework.util.DigestUtils;

import gu.admin.sign.SignFieldVO;
import gu.common.CommonUtil;
import tools.jackson.core.JacksonException;

/**
 * 결재 양식의 입력항목. 정의 확인, 입력값 확인과 계산, 화면 표시용 변환.
 * 화면(js/signField.js)에서도 같은 확인과 계산을 하지만 저장되는 값은 항상 여기에서 다시 만든다.
 *
 * 입력값(JSON): {항목ID: 값}. 표시되지 않는 항목은 없다.
 *   글자/숫자/날짜/선택: "값", 체크박스: ["값"], 기간: ["시작일","종료일"], 사용자/부서: {"no","nm"}, 표: [{열ID: "값"}]
 */
public class SignFields {
    public static final String AMOUNT = "amount";       // 용도: 결재 금액
    public static final String VACATION = "vacation";   // 용도: 휴가 기간

    static final Set<String> TYPES = Set.of("text", "textarea", "number", "amount", "date", "period", "select", "radio", "checkbox",
            "user", "dept", "table", "calc", "note");
    static final Set<String> COL_TYPES = Set.of("text", "number", "amount", "date", "select", "calc");
    static final int MAX_FIELD = 50;
    static final int MAX_COL = 10;
    static final int MAX_OPTION = 50;
    static final int MAX_TABLE = 5;
    static final int MAX_ROW = 100;
    static final int MAX_TEXT = 1000;
    static final int MAX_TEXTAREA = 4000;
    static final int MAX_JSON = 1000000;
    static final BigDecimal MAX_CALC = new BigDecimal("1000000000000000");
    static final String ID = "[a-z][a-z0-9]{0,19}";

    private SignFields() {}

    /* =============================================================== 정의 */

    /**
     * 저장된 정의를 읽는다. 없으면 빈 목록
     */
    public static List<SignFieldVO> parse(String json) {
        if (json == null || "".equals(json)) {
            return List.of();
        }
        try {
            return List.of(CommonUtil.MAPPER.readValue(json, SignFieldVO[].class));
        } catch (JacksonException | NullPointerException ex) {
            throw new IllegalArgumentException("입력항목을 확인해 주세요.");
        }
    }

    /**
     * 정의의 버전. 작성하는 동안 양식이 바뀌었는지 확인할 때 사용
     */
    public static String version(String json) {
        return DigestUtils.md5DigestAsHex((json == null ? "[]" : json).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 관리자가 입력한 정의를 확인하고 저장할 JSON으로 변환. 종류에 맞지 않는 설정은 지운다.
     */
    public static String check(String json) {
        List<SignFieldVO> fields = parse(json);
        if (fields.size() > MAX_FIELD) {
            throw new IllegalArgumentException("입력항목은 " + MAX_FIELD + "개까지 만들 수 있습니다.");
        }
        Set<String> ids = new HashSet<String>();
        Set<String> roles = new HashSet<String>();
        Map<String, SignFieldVO> before = new HashMap<String, SignFieldVO>();       // 앞에 있는 항목
        int tables = 0;
        for (SignFieldVO field : fields) {
            checkCommon(field, ids, TYPES);
            String type = field.getType();
            field.setWidth("H".equals(field.getWidth()) && !type.matches("table|note") ? "H" : "F");
            field.setCols("table".equals(type) ? checkCols(field) : null);
            if ("table".equals(type) && ++tables > MAX_TABLE) {
                throw new IllegalArgumentException("표는 " + MAX_TABLE + "개까지 만들 수 있습니다.");
            }
            if ("note".equals(type)) {
                field.setRequired(false);
                if (empty(field.getHelp())) {
                    throw error(field, "안내 내용을 입력해 주세요.");
                }
            }
            checkRole(field, roles);
            checkCond(field, before);
            before.put(field.getId(), field);
        }
        for (SignFieldVO field : fields) {
            if ("calc".equals(field.getType())) {
                checkCalc(field, before);
            } else {
                field.setOp(null);
                field.setRefs(null);
            }
        }
        return CommonUtil.MAPPER.writeValueAsString(fields);
    }

    private static void checkCommon(SignFieldVO field, Set<String> ids, Set<String> types) {
        field.setLabel(line(field.getLabel()));
        if (empty(field.getLabel()) || field.getLabel().length() > 50) {
            throw new IllegalArgumentException("입력항목의 이름을 50자 이내로 입력해 주세요.");
        }
        if (field.getType() == null || !types.contains(field.getType())) {
            throw error(field, "종류를 확인해 주세요.");
        }
        if (field.getId() == null || !field.getId().matches(ID) || !ids.add(field.getId())) {
            throw error(field, "항목 ID가 잘못되었거나 중복되었습니다.");
        }
        String help = field.getHelp() == null ? "" : field.getHelp().strip();
        if (help.length() > 500) {
            throw error(field, "설명은 500자까지 입력할 수 있습니다.");
        }
        field.setHelp("".equals(help) ? null : help);

        if (field.getType().matches("text|textarea")) {
            int limit = "text".equals(field.getType()) ? MAX_TEXT : MAX_TEXTAREA;
            if (field.getMax() != null && (field.getMax() < 1 || field.getMax() > limit)) {
                throw error(field, "최대 글자 수는 1~" + limit + " 사이로 입력해 주세요.");
            }
        } else {
            field.setMax(null);
        }
        if (field.getType().matches("select|radio|checkbox")) {
            List<String> options = field.getOptions() == null ? List.of()
                    : field.getOptions().stream().map(SignFields::line).filter(o -> !empty(o)).distinct().toList();
            if (options.isEmpty() || options.size() > MAX_OPTION || options.stream().anyMatch(o -> o.length() > 100)) {
                throw error(field, "선택지를 1~" + MAX_OPTION + "개, 각각 100자 이내로 입력해 주세요.");
            }
            field.setOptions(options);
        } else {
            field.setOptions(null);
        }
    }

    private static List<SignFieldVO> checkCols(SignFieldVO table) {
        List<SignFieldVO> cols = table.getCols();
        if (cols == null || cols.isEmpty() || cols.size() > MAX_COL) {
            throw error(table, "표의 열을 1~" + MAX_COL + "개로 지정해 주세요.");
        }
        Set<String> ids = new HashSet<String>();
        for (SignFieldVO col : cols) {
            if (col == null) {
                throw error(table, "표의 열을 확인해 주세요.");
            }
            checkCommon(col, ids, COL_TYPES);
            col.setWidth(null);
            col.setRole(null);
            col.setCols(null);
            col.setCondid(null);
            col.setCondval(null);
        }
        if (cols.stream().allMatch(c -> "calc".equals(c.getType()))) {
            throw error(table, "입력할 수 있는 열이 있어야 합니다.");
        }
        for (SignFieldVO col : cols) {
            if (!"calc".equals(col.getType())) {
                col.setOp(null);
                col.setRefs(null);
                continue;
            }
            col.setOp("mul");
            col.setRequired(false);
            List<String> refs = col.getRefs() == null ? List.of() : col.getRefs().stream().distinct().toList();
            if (refs.size() < 2 || refs.stream().anyMatch(r -> cols.stream().noneMatch(c -> c.getId().equals(r) && isInputNumber(c)))) {
                throw error(table, "'" + col.getLabel() + "' 열에서 곱할 숫자 열을 두 개 이상 선택해 주세요.");
            }
            col.setRefs(refs);
        }
        return cols;
    }

    private static void checkRole(SignFieldVO field, Set<String> roles) {
        if (empty(field.getRole())) {
            field.setRole(null);
            return;
        }
        boolean valid = AMOUNT.equals(field.getRole()) ? field.getType().matches("amount|calc")
                : VACATION.equals(field.getRole()) && "period".equals(field.getType());
        if (!valid) {
            throw error(field, "이 종류에는 지정할 수 없는 용도입니다.");
        }
        if (!roles.add(field.getRole())) {
            throw error(field, "같은 용도를 두 항목에 지정할 수 없습니다.");
        }
    }

    private static void checkCond(SignFieldVO field, Map<String, SignFieldVO> before) {
        if (empty(field.getCondid())) {
            field.setCondid(null);
            field.setCondval(null);
            return;
        }
        SignFieldVO cond = before.get(field.getCondid());       // 앞의 항목만 허용하므로 조건이 순환하지 않는다
        if (cond == null || cond.getOptions() == null || !cond.getOptions().contains(field.getCondval())) {
            throw error(field, "표시 조건은 위에 있는 선택 항목과 그 선택지로 지정해 주세요.");
        }
    }

    private static void checkCalc(SignFieldVO field, Map<String, SignFieldVO> fields) {
        boolean mul = "mul".equals(field.getOp());
        field.setOp(mul ? "mul" : "sum");
        List<String> refs = field.getRefs() == null ? List.of() : field.getRefs().stream().distinct().toList();
        boolean valid = refs.size() >= (mul ? 2 : 1);
        for (String ref : refs) {
            String[] arr = ref == null ? new String[0] : ref.split("\\.");
            SignFieldVO target = arr.length == 0 ? null : fields.get(arr[0]);
            if (arr.length == 1) {
                valid &= target != null && isInputNumber(target);
            } else {
                valid &= !mul && arr.length == 2 && target != null && target.getCols() != null
                        && target.getCols().stream().anyMatch(c -> c.getId().equals(arr[1]) && isNumber(c));
            }
        }
        if (!valid) {
            throw error(field, mul ? "곱할 숫자 항목을 두 개 이상 선택해 주세요." : "더할 숫자 항목이나 표의 열을 선택해 주세요.");
        }
        field.setRefs(refs);
    }

    /**
     * 해당 용도로 지정된 항목. 없으면 null
     */
    public static SignFieldVO findRole(List<SignFieldVO> fields, String role) {
        return fields.stream().filter(f -> role.equals(f.getRole())).findFirst().orElse(null);
    }

    static boolean isNumber(SignFieldVO field) {
        return field.getType().matches("number|amount|calc");
    }

    private static boolean isInputNumber(SignFieldVO field) {
        return field.getType().matches("number|amount");
    }

    /* =============================================================== 입력값 */

    /**
     * 입력값을 확인하고 계산 항목을 채운다.
     * submit: 필수 항목 확인. lenient: 형식이 맞지 않는 값을 오류로 알리지 않고 버린다(양식이 바뀐 뒤의 임시저장)
     * users, depts: 번호로 이름을 찾는다. 없으면 null
     */
    public static Map<String, Object> clean(List<SignFieldVO> fields, String json, boolean submit, boolean lenient,
            UnaryOperator<String> users, UnaryOperator<String> depts) {
        Map<String, Object> input = readValues(json);
        Map<String, Object> ret = new LinkedHashMap<String, Object>();
        for (SignFieldVO field : fields) {
            if (!isVisible(field, ret)) {
                continue;
            }
            Object value;
            try {
                value = cleanValue(field, input.get(field.getId()), submit, users, depts);
            } catch (IllegalArgumentException ex) {
                if (!lenient) {
                    throw ex;
                }
                value = "";
            }
            if (submit && field.isRequired() && !"calc".equals(field.getType()) && isBlank(value)) {
                throw error(field, "필수 항목입니다.");
            }
            ret.put(field.getId(), value);      // 표시되는 항목은 비어 있어도 저장한다
        }
        for (SignFieldVO field : fields) {
            if ("calc".equals(field.getType()) && ret.containsKey(field.getId())) {
                String value = calc(field, ret);
                ret.put(field.getId(), value);
                if (submit && field.isRequired() && ("".equals(value) || new BigDecimal(value).signum() == 0)) {
                    throw error(field, "계산에 사용하는 항목을 입력해 주세요.");
                }
            }
        }
        return ret;
    }

    /**
     * 저장된 값을 읽는다. 없으면 빈 Map
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> readValues(String json) {
        if (json == null || "".equals(json)) {
            return Map.of();
        }
        if (json.length() > MAX_JSON) {
            throw new IllegalArgumentException("입력한 내용이 너무 많습니다.");
        }
        try {
            Map<String, Object> ret = CommonUtil.MAPPER.readValue(json, LinkedHashMap.class);
            return ret == null ? Map.of() : ret;
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("입력항목의 값을 확인해 주세요.");
        }
    }

    private static boolean isVisible(SignFieldVO field, Map<String, Object> values) {
        if (field.getCondid() == null) {
            return true;
        }
        Object value = values.get(field.getCondid());       // 조건 항목이 표시되지 않으면 값이 없으므로 함께 숨겨진다
        return value instanceof Collection<?> list ? list.contains(field.getCondval()) : field.getCondval().equals(value);
    }

    private static Object cleanValue(SignFieldVO field, Object value, boolean submit, UnaryOperator<String> users, UnaryOperator<String> depts) {
        switch (field.getType()) {
        case "note":
        case "calc":
            return "";
        case "checkbox":
            List<String> checked = strings(value);
            if (!field.getOptions().containsAll(checked)) {
                throw error(field, "선택할 수 없는 값입니다.");
            }
            return field.getOptions().stream().filter(checked::contains).toList();
        case "period":
            List<String> dates = strings(value);
            String from = dates.size() < 1 ? "" : cleanText(field, "date", dates.get(0));
            String to = dates.size() < 2 ? "" : cleanText(field, "date", dates.get(1));
            if (submit && "".equals(from) != "".equals(to)) {
                throw error(field, "시작일과 종료일을 모두 입력해 주세요.");
            }
            if (!"".equals(from) && !"".equals(to) && from.compareTo(to) > 0) {
                throw error(field, "종료일이 시작일보다 빠릅니다.");
            }
            return List.of(from, to);
        case "user":
            return cleanRef(field, value, users);
        case "dept":
            return cleanRef(field, value, depts);
        case "table":
            return cleanTable(field, value, submit);
        default:
            return cleanText(field, field.getType(), value instanceof String str ? str : "");
        }
    }

    private static String cleanText(SignFieldVO field, String type, String value) {
        String str = "textarea".equals(type) ? value.replace("\r\n", "\n").strip() : line(value);
        if ("".equals(str)) {
            return "";
        }
        switch (type) {
        case "number":
        case "amount":
            str = str.replaceAll("[,\\s]", "");
            if (!str.matches("amount".equals(type) ? "\\d{1,12}" : "-?\\d{1,12}(\\.\\d{1,4})?")) {
                throw error(field, "amount".equals(type) ? "금액을 확인해 주세요. (12자리 이내의 정수)" : "숫자를 확인해 주세요. (정수 12자리, 소수 4자리 이내)");
            }
            return plain(new BigDecimal(str));
        case "date":
            if (SignSvc.toDate(str) == null || str.length() != 10) {
                throw error(field, "날짜를 확인해 주세요.");
            }
            return str;
        case "select":
        case "radio":
            if (!field.getOptions().contains(str)) {
                throw error(field, "선택할 수 없는 값입니다.");
            }
            return str;
        default:
            int max = field.getMax() != null ? field.getMax() : "textarea".equals(type) ? MAX_TEXTAREA : MAX_TEXT;
            if (str.length() > max) {
                throw error(field, max + "자까지 입력할 수 있습니다.");
            }
            return str;
        }
    }

    private static Object cleanRef(SignFieldVO field, Object value, UnaryOperator<String> finder) {
        String no = value instanceof Map<?, ?> map && map.get("no") != null ? map.get("no").toString() : "";
        if ("".equals(no)) {
            return "";
        }
        String name = no.matches("\\d{1,9}") ? finder.apply(no) : null;
        if (name == null) {
            throw error(field, "사용할 수 없는 사용자나 부서입니다. 다시 선택해 주세요.");
        }
        return Map.of("no", no, "nm", name);
    }

    private static List<Map<String, String>> cleanTable(SignFieldVO field, Object value, boolean submit) {
        List<Map<String, String>> ret = new ArrayList<Map<String, String>>();
        for (Object item : value instanceof Collection<?> list ? list : List.of()) {
            Map<String, String> row = new LinkedHashMap<String, String>();
            boolean blank = true;
            for (SignFieldVO col : field.getCols()) {
                if (!"calc".equals(col.getType())) {
                    Object cell = item instanceof Map<?, ?> map ? map.get(col.getId()) : null;
                    row.put(col.getId(), cleanText(col, col.getType(), cell instanceof String str ? str : ""));
                    blank &= "".equals(row.get(col.getId()));
                } else {
                    row.put(col.getId(), "");
                }
            }
            if (blank) {
                continue;
            }
            for (SignFieldVO col : field.getCols()) {
                if ("calc".equals(col.getType())) {
                    row.put(col.getId(), result(col, multiply(col.getRefs().stream().map(row::get).toList())));
                } else if (submit && col.isRequired() && "".equals(row.get(col.getId()))) {
                    throw error(field, (ret.size() + 1) + "번째 줄의 '" + col.getLabel() + "'을(를) 입력해 주세요.");
                }
            }
            ret.add(row);
        }
        if (ret.size() > MAX_ROW) {
            throw error(field, MAX_ROW + "줄까지 입력할 수 있습니다.");
        }
        return ret;
    }

    private static String calc(SignFieldVO field, Map<String, Object> values) {
        List<String> numbers = new ArrayList<String>();
        for (String ref : field.getRefs()) {
            String[] arr = ref.split("\\.");
            Object value = values.get(arr[0]);
            if (arr.length == 1) {
                numbers.add(value instanceof String str ? str : "");
            } else if (value instanceof Collection<?> rows) {
                rows.forEach(row -> numbers.add(((Map<?, ?>) row).get(arr[1]).toString()));
            }
        }
        if ("mul".equals(field.getOp())) {
            return result(field, multiply(numbers));
        }
        return result(field, numbers.stream().filter(n -> !"".equals(n)).map(BigDecimal::new).reduce(BigDecimal::add).orElse(null));
    }

    private static BigDecimal multiply(List<String> numbers) {
        return numbers.stream().anyMatch(n -> empty(n)) ? null : numbers.stream().map(BigDecimal::new).reduce(BigDecimal.ONE, BigDecimal::multiply);
    }

    private static String result(SignFieldVO field, BigDecimal number) {
        if (number == null) {
            return "";
        }
        if (number.abs().compareTo(MAX_CALC) >= 0) {
            throw error(field, "계산 결과가 너무 큽니다.");
        }
        return plain(number.setScale(AMOUNT.equals(field.getRole()) ? 0 : 4, RoundingMode.HALF_UP));
    }

    private static String plain(BigDecimal number) {
        return number.signum() == 0 ? "0" : number.stripTrailingZeros().toPlainString();
    }

    /* =============================================================== 표시, 검색 */

    /**
     * 읽기/인쇄 화면용. 저장할 때의 정의와 값을 사용한다.
     */
    public static List<SignFieldView> views(String fieldsJson, String valuesJson) {
        List<SignFieldView> ret = new ArrayList<SignFieldView>();
        Map<String, Object> values = readValues(valuesJson);
        // 표시 조건에 맞지 않는 항목은 값이 없다
        List<SignFieldVO> fields = parse(fieldsJson).stream().filter(f -> values.containsKey(f.getId())).toList();
        boolean right = false;      // 오른쪽 칸 차례
        for (int i = 0; i < fields.size(); i++) {
            SignFieldVO field = fields.get(i);
            Object value = values.get(field.getId());
            // 옆에 놓을 절반 항목이 없으면 전체 너비로 표시한다
            boolean wide = !"H".equals(field.getWidth()) || (!right && (i + 1 == fields.size() || !"H".equals(fields.get(i + 1).getWidth())));
            right = !wide && !right;
            if ("table".equals(field.getType())) {
                ret.add(new SignFieldView(field.getLabel(), field.getType(), true, null,
                        field.getCols().stream().map(SignFieldVO::getLabel).toList(),
                        field.getCols().stream().map(SignFields::isNumber).toList(),
                        tableRows(field, value).stream().map(row -> field.getCols().stream().map(c -> cellText(c, row.get(c.getId()))).toList()).toList()));
            } else {
                ret.add(new SignFieldView(field.getLabel(), field.getType(), wide, text(field, value), null, null, null));
            }
        }
        return ret;
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, String>> tableRows(SignFieldVO field, Object value) {
        return value instanceof List<?> ? (List<Map<String, String>>) value : List.of();
    }

    /**
     * 값을 화면에 표시할 글자로 변환. 표는 제외
     */
    static String text(SignFieldVO field, Object value) {
        if ("note".equals(field.getType())) {
            return field.getHelp();
        }
        if (isBlank(value)) {
            return "";
        }
        if ("period".equals(field.getType())) {
            return String.join(" ~ ", strings(value));
        }
        if (value instanceof Collection<?>) {
            return String.join(", ", strings(value));
        }
        if (value instanceof Map<?, ?> map) {
            return String.valueOf(map.get("nm"));
        }
        if (isNumber(field)) {
            String number = format(value);
            return "amount".equals(field.getType()) || AMOUNT.equals(field.getRole()) ? number + "원" : number;
        }
        return value.toString();
    }

    /** 표의 칸. 숫자는 단위 없이 표시한다 */
    private static String cellText(SignFieldVO col, String value) {
        return isNumber(col) && !empty(value) ? format(value) : text(col, value);
    }

    private static String format(Object number) {
        return new DecimalFormat("#,##0.####").format(new BigDecimal(number.toString()));
    }

    /**
     * 검색 테이블에 저장할 값. 빈 값은 저장하지 않는다.
     */
    static List<SignDocValueVO> indexValues(List<SignFieldVO> fields, Map<String, Object> values) {
        List<SignDocValueVO> ret = new ArrayList<SignDocValueVO>();
        for (SignFieldVO field : fields) {
            Object value = values.get(field.getId());
            if (isBlank(value) || "note".equals(field.getType())) {
                continue;
            }
            if ("table".equals(field.getType())) {
                int seq = 0;
                for (Map<String, String> row : tableRows(field, value)) {
                    for (SignFieldVO col : field.getCols()) {
                        if (!empty(row.get(col.getId()))) {
                            ret.add(indexValue(field.getId() + "." + col.getId(), seq, col, row.get(col.getId())));
                        }
                    }
                    seq++;
                }
            } else if ("checkbox".equals(field.getType())) {
                int seq = 0;
                for (String option : strings(value)) {
                    ret.add(new SignDocValueVO(field.getId(), seq++, option, null, null, null));
                }
            } else if ("period".equals(field.getType())) {
                List<String> dates = strings(value);
                ret.add(new SignDocValueVO(field.getId(), 0, null, null, blankToNull(dates.get(0)), blankToNull(dates.get(1))));
            } else {
                ret.add(indexValue(field.getId(), 0, field, value));
            }
        }
        return ret;
    }

    private static SignDocValueVO indexValue(String id, int seq, SignFieldVO field, Object value) {
        if (isNumber(field)) {
            return new SignDocValueVO(id, seq, null, value.toString(), null, null);
        }
        if ("date".equals(field.getType())) {
            return new SignDocValueVO(id, seq, null, null, value.toString(), value.toString());
        }
        return new SignDocValueVO(id, seq, text(field, value), null, null, null);
    }

    /**
     * 항목의 검색 방법. N:숫자 범위, D:날짜 범위, E:선택지, T:글자 포함. 검색할 수 없는 항목이면 null
     */
    static String searchKind(List<SignFieldVO> fields, String id) {
        if (!id.matches(ID + "(\\." + ID + ")?")) {
            return null;
        }
        String[] arr = id.split("\\.");
        SignFieldVO field = find(fields, arr[0]);
        if (arr.length == 2) {
            field = field == null || field.getCols() == null ? null : find(field.getCols(), arr[1]);
        }
        if (field == null || field.getType().matches("table|note")) {
            return null;
        }
        return isNumber(field) ? "N" : field.getType().matches("date|period") ? "D" : field.getOptions() != null ? "E" : "T";
    }

    private static SignFieldVO find(List<SignFieldVO> fields, String id) {
        return fields.stream().filter(f -> f.getId().equals(id)).findFirst().orElse(null);
    }

    /* =============================================================== 공통 */

    static List<String> strings(Object value) {
        return value instanceof Collection<?> list ? list.stream().map(v -> v == null ? "" : v.toString()).toList() : List.of();
    }

    static boolean isBlank(Object value) {
        return value == null || "".equals(value) || (value instanceof Collection<?> list && list.stream().allMatch(v -> "".equals(v)));
    }

    private static boolean empty(String str) {
        return str == null || "".equals(str);
    }

    private static String blankToNull(String str) {
        return empty(str) ? null : str;
    }

    private static String line(String str) {
        return str == null ? "" : str.replaceAll("[\\r\\n\\t]+", " ").strip();
    }

    private static IllegalArgumentException error(SignFieldVO field, String message) {
        return new IllegalArgumentException(field.getLabel() + ": " + message);
    }
}
