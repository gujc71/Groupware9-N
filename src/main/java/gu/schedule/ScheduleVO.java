package gu.schedule;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ScheduleVO {

    private String ssno, //일정번호
				    sstype, //구분
				    ssstartdate, //시작일
				    ssstarthour, //시작일-시간
				    ssstartminute, //시작일-분
				    ssenddate, //종료일
				    ssendhour, //종료일-시간
				    ssendminute, //종료일-분
				    ssrepeattype, //반복
				    ssrepeattypenm, ssrepeatoption, //반복 옵션- 주
				    ssrepeatend, //반복종료
				    sscontents, //내용
				    ssisopen, //공개여부
				    userno, //사용자번호
				    usernm;
    @NotBlank(message = "일정명을 입력해 주세요.")
    @Size(max = 50, message = "일정명: {max}자 이내로 입력해 주세요.")
    private String sstitle;

	public String getSsno() {
		return ssno;
	}

	public String getSstitle() {
		return sstitle;
	}

	public String getSstype() {
		return sstype;
	}

	public String getSsstartdate() {
		return ssstartdate;
	}

	public String getSsstarthour() {
		return ssstarthour;
	}

	public String getSsstartminute() {
		return ssstartminute;
	}

	public String getSsenddate() {
		return ssenddate;
	}

	public String getSsendhour() {
		return ssendhour;
	}

	public String getSsendminute() {
		return ssendminute;
	}

	public String getSsrepeattype() {
		return ssrepeattype;
	}

	public String getSsrepeatend() {
		return ssrepeatend;
	}

	public String getSscontents() {
		return sscontents;
	}

	public String getSsisopen() {
		return ssisopen;
	}

	public String getUserno() {
		return userno;
	}

	public void setSsno(String ssno) {
		this.ssno = ssno;
	}

	public void setSstitle(String sstitle) {
		this.sstitle = sstitle;
	}

	public void setSstype(String sstype) {
		this.sstype = sstype;
	}

	public void setSsstartdate(String ssstartdate) {
		this.ssstartdate = ssstartdate;
	}

	public void setSsstarthour(String ssstarthour) {
		this.ssstarthour = ssstarthour;
	}

	public void setSsstartminute(String ssstartminute) {
		this.ssstartminute = ssstartminute;
	}

	public void setSsenddate(String ssenddate) {
		this.ssenddate = ssenddate;
	}

	public void setSsendhour(String ssendhour) {
		this.ssendhour = ssendhour;
	}

	public void setSsendminute(String ssendminute) {
		this.ssendminute = ssendminute;
	}

	public void setSsrepeattype(String ssrepeattype) {
		this.ssrepeattype = ssrepeattype;
	}

	public String getSsrepeattypenm() {
		return ssrepeattypenm;
	}

	public void setSsrepeattypenm(String ssrepeattypenm) {
		this.ssrepeattypenm = ssrepeattypenm;
	}

	public void setSsrepeatend(String ssrepeatend) {
		this.ssrepeatend = ssrepeatend;
	}

	public void setSscontents(String sscontents) {
		this.sscontents = sscontents;
	}

	public void setSsisopen(String ssisopen) {
		this.ssisopen = ssisopen;
	}

	public void setUserno(String userno) {
		this.userno = userno;
	}

	public String getSsrepeatoption() {
		return ssrepeatoption;
	}

	public void setSsrepeatoption(String ssrepeatoption) {
		this.ssrepeatoption = ssrepeatoption;
	}

	public String getUsernm() {
		return usernm;
	}

	public void setUsernm(String usernm) {
		this.usernm = usernm;
	}

    private String deptno; // 부서 일정의 대상 부서
    private String deptnm;
    private String ssallday; // 종일 여부
    @Size(max = 100, message = "장소: {max}자 이내로 입력해 주세요.")
    private String ssplace; // 장소
    private String sddate; // 다가오는 일정의 날짜
    private String ssisopennm;
    private String sstypecd; // 읽기 화면의 구분 코드(sstype은 코드명)

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getSsallday() {
        return ssallday;
    }

    public void setSsallday(String ssallday) {
        this.ssallday = ssallday;
    }

    public String getSsplace() {
        return ssplace;
    }

    public void setSsplace(String ssplace) {
        this.ssplace = ssplace;
    }

    public String getSddate() {
        return sddate;
    }

    public void setSddate(String sddate) {
        this.sddate = sddate;
    }

    public String getSsisopennm() {
        return ssisopennm;
    }

    public void setSsisopennm(String ssisopennm) {
        this.ssisopennm = ssisopennm;
    }

    public String getSstypecd() {
        return sstypecd;
    }

    public void setSstypecd(String sstypecd) {
        this.sstypecd = sstypecd;
    }

    private Integer ssalarm;  // 시작 몇 분 전에 알릴지. 없으면 알리지 않음
    private String attendees;  // 참석자. 사용자번호를 콤마로 구분
    private String attendeenms;
    private String exceptno;  // 반복 일정에서 한 회차만 떼어 수정할 때 원래 일정
    private String exceptdate;  // 그 회차의 날짜
    private String sastatus;  // 내 참석 여부. 참석자가 아니면 없음
    private String rsnos;  // 함께 예약할 자원. 콤마로 구분

    public Integer getSsalarm() {
        return ssalarm;
    }

    public void setSsalarm(Integer ssalarm) {
        this.ssalarm = ssalarm;
    }

    public String getAttendees() {
        return attendees;
    }

    public void setAttendees(String attendees) {
        this.attendees = attendees;
    }

    public String getAttendeenms() {
        return attendeenms;
    }

    public void setAttendeenms(String attendeenms) {
        this.attendeenms = attendeenms;
    }

    public String getExceptno() {
        return exceptno;
    }

    public void setExceptno(String exceptno) {
        this.exceptno = exceptno;
    }

    public String getExceptdate() {
        return exceptdate;
    }

    public void setExceptdate(String exceptdate) {
        this.exceptdate = exceptdate;
    }

    public String getSastatus() {
        return sastatus;
    }

    public void setSastatus(String sastatus) {
        this.sastatus = sastatus;
    }

    public String getRsnos() {
        return rsnos;
    }

    public void setRsnos(String rsnos) {
        this.rsnos = rsnos;
    }
}
