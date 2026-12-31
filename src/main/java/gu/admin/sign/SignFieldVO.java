package gu.admin.sign;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 결재 양식의 입력항목 정의. 표의 열(cols)도 같은 구조를 사용한다. 양식(DTFIELDS)과 문서(DOCFIELDS)에 JSON으로 저장
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class SignFieldVO {

    private String id; // 변하지 않는 항목 ID. 이름을 바꿔도 값이 이어진다
    private String label; // 항목명
    private String type; // SignFields.TYPES
    private String width; // F:전체, H:절반
    private String help; // 설명. 안내문이면 안내 내용
    private String role; // amount:결재 금액, vacation:휴가 기간
    private boolean required; // 필수
    private Integer max; // 최대 글자 수
    private List<String> options; // 선택지
    private List<SignFieldVO> cols; // 표의 열
    private String op; // 계산: sum, mul
    private List<String> refs; // 계산에 사용할 항목ID 또는 표ID.열ID
    private String condid; // 이 항목의 값이
    private String condval; // 이 값일 때만 표시

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getWidth() {
        return width;
    }

    public void setWidth(String width) {
        this.width = width;
    }

    public String getHelp() {
        return help;
    }

    public void setHelp(String help) {
        this.help = help;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public Integer getMax() {
        return max;
    }

    public void setMax(Integer max) {
        this.max = max;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public List<SignFieldVO> getCols() {
        return cols;
    }

    public void setCols(List<SignFieldVO> cols) {
        this.cols = cols;
    }

    public String getOp() {
        return op;
    }

    public void setOp(String op) {
        this.op = op;
    }

    public List<String> getRefs() {
        return refs;
    }

    public void setRefs(List<String> refs) {
        this.refs = refs;
    }

    public String getCondid() {
        return condid;
    }

    public void setCondid(String condid) {
        this.condid = condid;
    }

    public String getCondval() {
        return condval;
    }

    public void setCondval(String condval) {
        this.condval = condval;
    }
}
