package gu.sign;

public class SignDocVO {

    private String docno,
				    doctitle,
				    doccontents,
				    docstatus,		// 문서 상태
				    docstep,		// 결재 단
				    dtno,			// 양식번호
				    dttitle,		// 양식명
				    userno,
				    usernm,
				    deptnm,
				    updatedate,
				    docsignpath		// 결재경로문자열
				    ;

	public String getDocno() {
		return docno;
	}

	public String getDoctitle() {
		return doctitle;
	}

	public String getDoccontents() {
		return doccontents;
	}

	public String getDocstatus() {
		return docstatus;
	}

	public String getDocstep() {
		return docstep;
	}

	public String getDtno() {
		return dtno;
	}

	public String getUserno() {
		return userno;
	}

	public String getUsernm() {
		return usernm;
	}

	public void setUsernm(String usernm) {
		this.usernm = usernm;
	}

	public String getDeptnm() {
		return deptnm;
	}

	public void setDocno(String docno) {
		this.docno = docno;
	}

	public void setDoctitle(String doctitle) {
		this.doctitle = doctitle;
	}

	public void setDoccontents(String doccontents) {
		this.doccontents = doccontents;
	}

	public void setDocstatus(String docstatus) {
		this.docstatus = docstatus;
	}

	public void setDocstep(String docstep) {
		this.docstep = docstep;
	}

	public void setDtno(String dtno) {
		this.dtno = dtno;
	}

	public String getDttitle() {
		return dttitle;
	}

	public void setDttitle(String dttitle) {
		this.dttitle = dttitle;
	}

	public void setUserno(String userno) {
		this.userno = userno;
	}

	public void setDeptnm(String deptnm) {
		this.deptnm = deptnm;
	}

	public String getUpdatedate() {
		return updatedate;
	}

	public void setUpdatedate(String updatedate) {
		this.updatedate = updatedate;
	}

	public String getDocsignpath() {
		return docsignpath;
	}

	public void setDocsignpath(String docsignpath) {
		this.docsignpath = docsignpath;
	}

    private String dtkind; // 양식 구분
    private String startdate; // 휴가 시작일(용도가 휴가 기간인 항목)
    private String enddate; // 휴가 종료일
    private String amount; // 결재 금액(용도가 결재 금액인 항목)

    public String getDtkind() {
        return dtkind;
    }

    public void setDtkind(String dtkind) {
        this.dtkind = dtkind;
    }

    public String getStartdate() {
        return startdate;
    }

    public void setStartdate(String startdate) {
        this.startdate = startdate;
    }

    public String getEnddate() {
        return enddate;
    }

    public void setEnddate(String enddate) {
        this.enddate = enddate;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    private String docnum; // 문서번호(완료될 때 부여)
    private String deptno; // 기안 부서
    private String orgdocno; // 재기안한 원래 문서
    private String ssno; // 완료된 휴가의 일정번호
    private String draftdate; // 상신일시
    private String finishdate; // 완료일시
    private String deleteflag; // 삭제 여부
    private String filecnt; // 첨부파일 수
    private String docver; // 문서의 버전(마지막 상신 이력 번호)
    private String copyno; // 재기안할 문서
    private String recvdepts; // 수신 부서번호(쉼표로 구분)

    public String getDocnum() {
        return docnum;
    }

    public void setDocnum(String docnum) {
        this.docnum = docnum;
    }

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public String getOrgdocno() {
        return orgdocno;
    }

    public void setOrgdocno(String orgdocno) {
        this.orgdocno = orgdocno;
    }

    public String getSsno() {
        return ssno;
    }

    public void setSsno(String ssno) {
        this.ssno = ssno;
    }

    public String getDraftdate() {
        return draftdate;
    }

    public void setDraftdate(String draftdate) {
        this.draftdate = draftdate;
    }

    public String getFinishdate() {
        return finishdate;
    }

    public void setFinishdate(String finishdate) {
        this.finishdate = finishdate;
    }

    public String getDeleteflag() {
        return deleteflag;
    }

    public void setDeleteflag(String deleteflag) {
        this.deleteflag = deleteflag;
    }

    public String getFilecnt() {
        return filecnt;
    }

    public void setFilecnt(String filecnt) {
        this.filecnt = filecnt;
    }

    public String getDocver() {
        return docver;
    }

    public void setDocver(String docver) {
        this.docver = docver;
    }

    public String getCopyno() {
        return copyno;
    }

    public void setCopyno(String copyno) {
        this.copyno = copyno;
    }

    public String getRecvdepts() {
        return recvdepts;
    }

    public void setRecvdepts(String recvdepts) {
        this.recvdepts = recvdepts;
    }

    private String docfields; // 저장할 때의 입력항목 정의(JSON)
    private String docvalues; // 입력값(JSON)
    private String fieldsver; // 작성 화면을 열 때의 입력항목 버전

    public String getDocfields() {
        return docfields;
    }

    public void setDocfields(String docfields) {
        this.docfields = docfields;
    }

    public String getDocvalues() {
        return docvalues;
    }

    public void setDocvalues(String docvalues) {
        this.docvalues = docvalues;
    }

    public String getFieldsver() {
        return fieldsver;
    }

    public void setFieldsver(String fieldsver) {
        this.fieldsver = fieldsver;
    }
}
