package gu.sign;

/**
 * 검색용 입력값. 표는 칸마다, 체크박스는 선택한 값마다 한 행
 */
public class SignDocValueVO {

    private final String fieldid; // 항목ID 또는 표ID.열ID
    private final int rowseq; // 순번
    private final String valtext; // 글자
    private final String valnum; // 숫자
    private final String valdate; // 날짜 또는 시작일
    private final String valdate2; // 날짜 또는 종료일

    public SignDocValueVO(String fieldid, int rowseq, String valtext, String valnum, String valdate, String valdate2) {
        this.fieldid = fieldid;
        this.rowseq = rowseq;
        this.valtext = valtext;
        this.valnum = valnum;
        this.valdate = valdate;
        this.valdate2 = valdate2;
    }

    public String getFieldid() {
        return fieldid;
    }

    public int getRowseq() {
        return rowseq;
    }

    public String getValtext() {
        return valtext;
    }

    public String getValnum() {
        return valnum;
    }

    public String getValdate() {
        return valdate;
    }

    public String getValdate2() {
        return valdate2;
    }
}
