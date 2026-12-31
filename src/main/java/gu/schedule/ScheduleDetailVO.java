package gu.schedule;

public class ScheduleDetailVO {

    private String  ssno,	 	//일정번호
				    sddate,		 //날짜
				    sdhour,		 //시간
				    sdminute,	 //분
				    userno,
				    sstitle,				// 일정명
				    fontcolor,
				    sstype,		 //구분
				    ssallday	 //종일 여부
    ;
    private Integer sdseq;		 //순번

	public String getSsno() {
		return ssno;
	}

	public Integer getSdseq() {
		return sdseq;
	}

	public String getSddate() {
		return sddate;
	}
 
	public String getSdminute() {
		return sdminute;
	}

	public void setSdminute(String sdminute) {
		this.sdminute = sdminute;
	}

	public String getSdhour() {
		return sdhour;
	}

	public void setSsno(String ssno) {
		this.ssno = ssno;
	}

	public void setSdseq(Integer sdseq) {
		this.sdseq = sdseq;
	}

	public void setSddate(String sddate) {
		this.sddate = sddate;
	}

	public String getUserno() {
		return userno;
	}

	public void setUserno(String userno) {
		this.userno = userno;
	}

	public String getSstitle() {
		return sstitle;
	}

	public void setSstitle(String sstitle) {
		this.sstitle = sstitle;
	}

	public void setSdhour(String sdhour) {
		this.sdhour = sdhour;
	}

	public String getFontcolor() {
		return fontcolor;
	}

	public void setFontcolor(String fontcolor) {
		this.fontcolor = fontcolor;
	}

	public String getSstype() {
		return sstype;
	}

	public void setSstype(String sstype) {
		this.sstype = sstype;
	}

	public String getSsallday() {
		return ssallday;
	}

	public void setSsallday(String ssallday) {
		this.ssallday = ssallday;
	}

    private Integer shyear;  // 공휴일의 연도. 없으면 매년

    public Integer getShyear() {
        return shyear;
    }

    public void setShyear(Integer shyear) {
        this.shyear = shyear;
    }

    private String ssstartdate;
    private String ssenddate;
    private String ssstarthour;
    private String ssstartminute;
    private String ssendhour;
    private String ssendminute;
    private String ssrepeattype;
    private String ssplace;
    private String sastatus;  // 내 참석 여부
    private int startmin;  // 그 날의 시작(분). 0 ~ 1440
    private int endmin;  // 그 날의 종료(분)
    private int lane;  // 시간표에서 겹치는 일정의 순서
    private int lanes;  // 겹치는 일정의 수

    public String getSsstartdate() {
        return ssstartdate;
    }

    public void setSsstartdate(String ssstartdate) {
        this.ssstartdate = ssstartdate;
    }

    public String getSsenddate() {
        return ssenddate;
    }

    public void setSsenddate(String ssenddate) {
        this.ssenddate = ssenddate;
    }

    public String getSsstarthour() {
        return ssstarthour;
    }

    public void setSsstarthour(String ssstarthour) {
        this.ssstarthour = ssstarthour;
    }

    public String getSsstartminute() {
        return ssstartminute;
    }

    public void setSsstartminute(String ssstartminute) {
        this.ssstartminute = ssstartminute;
    }

    public String getSsendhour() {
        return ssendhour;
    }

    public void setSsendhour(String ssendhour) {
        this.ssendhour = ssendhour;
    }

    public String getSsendminute() {
        return ssendminute;
    }

    public void setSsendminute(String ssendminute) {
        this.ssendminute = ssendminute;
    }

    public String getSsrepeattype() {
        return ssrepeattype;
    }

    public void setSsrepeattype(String ssrepeattype) {
        this.ssrepeattype = ssrepeattype;
    }

    public String getSsplace() {
        return ssplace;
    }

    public void setSsplace(String ssplace) {
        this.ssplace = ssplace;
    }

    public String getSastatus() {
        return sastatus;
    }

    public void setSastatus(String sastatus) {
        this.sastatus = sastatus;
    }

    public int getStartmin() {
        return startmin;
    }

    public void setStartmin(int startmin) {
        this.startmin = startmin;
    }

    public int getEndmin() {
        return endmin;
    }

    public void setEndmin(int endmin) {
        this.endmin = endmin;
    }

    public int getLane() {
        return lane;
    }

    public void setLane(int lane) {
        this.lane = lane;
    }

    public int getLanes() {
        return lanes;
    }

    public void setLanes(int lanes) {
        this.lanes = lanes;
    }
}
