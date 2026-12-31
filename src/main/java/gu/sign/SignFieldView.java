package gu.sign;

import java.util.List;

/**
 * 문서 읽기/인쇄 화면에 표시할 입력항목.
 */
public class SignFieldView {

    private final String label; // 항목명
    private final String type; // 종류
    private final boolean wide; // 전체 너비
    private final String text; // 값
    private final List<String> heads; // 표의 열 이름
    private final List<Boolean> nums; // 표의 열이 숫자인지
    private final List<List<String>> rows; // 표의 행

    public SignFieldView(String label, String type, boolean wide, String text, List<String> heads, List<Boolean> nums, List<List<String>> rows) {
        this.label = label;
        this.type = type;
        this.wide = wide;
        this.text = text;
        this.heads = heads;
        this.nums = nums;
        this.rows = rows;
    }

    public String getLabel() {
        return label;
    }

    public String getType() {
        return type;
    }

    public boolean isWide() {
        return wide;
    }

    public String getText() {
        return text;
    }

    public List<String> getHeads() {
        return heads;
    }

    public List<Boolean> getNums() {
        return nums;
    }

    public List<List<String>> getRows() {
        return rows;
    }
}
