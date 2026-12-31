package gu.schedule;

public class MonthVO {

	private String  year, 
					month;

    public String getYear() {
		return year;
	}

	public String getMonth() {
		return month;
	}

	public void setYear(String year) {
		this.year = year;
	}

	public void setMonth(String month) {
		this.month = month;
	}

    private String scope; // 공개 범위: Y 회사, D 부서, N 개인

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }
}
