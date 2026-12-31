package gu.admin.sign;

import jakarta.validation.constraints.Size;

public class SignDocTypeVO {

    private String dtno;        // 번호
    @Size(max = 30, message = "양식 이름: {max}자 이내로 입력해 주세요.")
    private String dttitle;     // 제목
    private String dtcontents;  // 양식 내용

	public String getDtno() {
		return dtno;
	}

	public String getDttitle() {
		return dttitle;
	}

	public String getDtcontents() {
		return dtcontents;
	}

	public void setDtno(String dtno) {
		this.dtno = dtno;
	}

	public void setDttitle(String dttitle) {
		this.dttitle = dttitle;
	}

	public void setDtcontents(String dtcontents) {
		this.dtcontents = dtcontents;
	}

    private String dtkind; // G:일반, V:휴가, E:지출, R:업무보고. V와 E는 입력항목의 용도로 정해진다

    public String getDtkind() {
        return dtkind;
    }

    public void setDtkind(String dtkind) {
        this.dtkind = dtkind;
    }

    private String dtpathlock; // 자동 결재선의 결재자를 뺄 수 없음(Y/N)
    private String dtarbpos; // 전결할 수 있는 최소 직위. 없으면 전결 안 됨
    private String dtdeptopen; // 완료 문서를 기안 부서에 공개(Y/N)
    private String autoline; // 자동 결재선(JSON)

    public String getDtpathlock() {
        return dtpathlock;
    }

    public void setDtpathlock(String dtpathlock) {
        this.dtpathlock = dtpathlock;
    }

    public String getDtarbpos() {
        return dtarbpos;
    }

    public void setDtarbpos(String dtarbpos) {
        this.dtarbpos = dtarbpos;
    }

    public String getDtdeptopen() {
        return dtdeptopen;
    }

    public void setDtdeptopen(String dtdeptopen) {
        this.dtdeptopen = dtdeptopen;
    }

    public String getAutoline() {
        return autoline;
    }

    public void setAutoline(String autoline) {
        this.autoline = autoline;
    }

    private String dtfields; // 입력항목 정의(JSON). SignFields

    public String getDtfields() {
        return dtfields;
    }

    public void setDtfields(String dtfields) {
        this.dtfields = dtfields;
    }
}
