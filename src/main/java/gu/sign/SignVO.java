package gu.sign;

public class SignVO {

    private String  ssno,		// 결재번호
					docno,		// 문서번호
					ssstep, 	// 결재단계
					sstype,		// 결재종류
					ssresult,	// 결재결과
					sscomment,	// 코멘트
					receivedate,
					signdate,
					userno,
					usernm,
					userpos;	// 직위

	public String getSsno() {
		return ssno;
	}

	public String getDocno() {
		return docno;
	}

	public String getSsstep() {
		return ssstep;
	}

	public String getSstype() {
		return sstype;
	}

	public String getSsresult() {
		return ssresult;
	}

	public String getSscomment() {
		return sscomment;
	}

	public String getReceivedate() {
		return receivedate;
	}

	public String getSigndate() {
		return signdate;
	}

	public String getUserno() {
		return userno;
	}

	public void setSsno(String ssno) {
		this.ssno = ssno;
	}

	public void setDocno(String docno) {
		this.docno = docno;
	}

	public void setSsstep(String ssstep) {
		this.ssstep = ssstep;
	}

	public void setSstype(String sstype) {
		this.sstype = sstype;
	}

	public void setSsresult(String ssresult) {
		this.ssresult = ssresult;
	}

	public void setSscomment(String sscomment) {
		this.sscomment = sscomment;
	}

	public void setReceivedate(String receivedate) {
		this.receivedate = receivedate;
	}

	public void setSigndate(String signdate) {
		this.signdate = signdate;
	}

	public void setUserno(String userno) {
		this.userno = userno;
	}

	public String getUsernm() {
		return usernm;
	}

	public void setUsernm(String usernm) {
		this.usernm = usernm;
	}

	public String getUserpos() {
		return userpos;
	}

	public void setUserpos(String userpos) {
		this.userpos = userpos;
	}

    private String deptnm;

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    private String docver;      // 결재자가 읽은 문서의 버전(마지막 처리 이력 번호)

    public String getDocver() {
        return docver;
    }

    public void setDocver(String docver) {
        this.docver = docver;
    }

    private String signusernm; // 대결자명. 본인이 처리했으면 없음
    private String arbitrary; // 전결 가능 여부

    public String getSignusernm() {
        return signusernm;
    }

    public void setSignusernm(String signusernm) {
        this.signusernm = signusernm;
    }

    public String getArbitrary() {
        return arbitrary;
    }

    public void setArbitrary(String arbitrary) {
        this.arbitrary = arbitrary;
    }
}
