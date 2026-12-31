package gu.member;

import jakarta.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

public class UserVO {
    private String userno;
    @Size(max = 20, message = "아이디: {max}자 이내로 입력해 주세요.")
    private String userid;
    private String userpw;
    @Size(max = 20, message = "이름: {max}자 이내로 입력해 주세요.")
    private String usernm;
    private String photo;
    private String userrole;
    private String userpos;
    private String ip;
    private String deptno;
    private String deptnm;

    /* 
     * 사진 
     */
    private MultipartFile photofile;

    public String getUserid() {
        return userid;
    }

    public void setUserid(String userid) {
        this.userid = userid;
    }

    public String getUserpw() {
        return userpw;
    }

    public void setUserpw(String userpw) {
        this.userpw = userpw;
    }

    public String getUserno() {
        return userno;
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

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getUserrole() {
        return userrole;
    }

    public void setUserrole(String userrole) {
        this.userrole = userrole;
    }

    public String getUserpos() {
		return userpos;
	}

	public void setUserpos(String userpos) {
		this.userpos = userpos;
	}

	public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public MultipartFile getPhotofile() {
        return photofile;
    }

    public void setPhotofile(MultipartFile photofile) {
        this.photofile = photofile;
    }

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    private String userposnm; // 직위명
    private String userstatus; // A:활성, P:승인대기, I:비활성
    @Size(max = 30, message = "휴대폰: {max}자 이내로 입력해 주세요.")
    private String phone; // 연락처

    public String getUserposnm() {
        return userposnm;
    }

    public void setUserposnm(String userposnm) {
        this.userposnm = userposnm;
    }

    public String getUserstatus() {
        return userstatus;
    }

    public void setUserstatus(String userstatus) {
        this.userstatus = userstatus;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    private String adminperm;  // 관리 권한(B 게시판, O 조직, S 결재양식, T 근태, R 자원·공휴일)
    @Size(max = 30, message = "전화: {max}자 이내로 입력해 주세요.")
    private String telno;  // 업무 전화(공개)
    @Size(max = 100, message = "회사 이메일: {max}자 이내로 입력해 주세요.")
    private String workemail;  // 업무 메일(공개)
    private String hiredate;  // 입사일
    private String subdepts;  // 겸직(부서번호:직위, 콤마로 구분)
    private String pwchange;  // Y면 비밀번호를 바꿔야 사용할 수 있다
    private String pwdate;  // 비밀번호를 바꾼 시각
    private String lockyn;  // 로그인 실패로 잠긴 계정
    private String otpyn;  // 2단계 인증 앱 등록 여부
    private String otpsecret;  // 로그인할 때만 조회한다
    private String adminno;  // 변경한 관리자(이력용)

    public String getAdminperm() {
        return adminperm;
    }

    public void setAdminperm(String adminperm) {
        this.adminperm = adminperm;
    }

    public String getTelno() {
        return telno;
    }

    public void setTelno(String telno) {
        this.telno = telno;
    }

    public String getWorkemail() {
        return workemail;
    }

    public void setWorkemail(String workemail) {
        this.workemail = workemail;
    }

    public String getHiredate() {
        return hiredate;
    }

    public void setHiredate(String hiredate) {
        this.hiredate = hiredate;
    }

    public String getSubdepts() {
        return subdepts;
    }

    public void setSubdepts(String subdepts) {
        this.subdepts = subdepts;
    }

    public String getPwchange() {
        return pwchange;
    }

    public void setPwchange(String pwchange) {
        this.pwchange = pwchange;
    }

    public String getPwdate() {
        return pwdate;
    }

    public void setPwdate(String pwdate) {
        this.pwdate = pwdate;
    }

    public String getLockyn() {
        return lockyn;
    }

    public void setLockyn(String lockyn) {
        this.lockyn = lockyn;
    }

    public String getOtpyn() {
        return otpyn;
    }

    public void setOtpyn(String otpyn) {
        this.otpyn = otpyn;
    }

    public String getOtpsecret() {
        return otpsecret;
    }

    public void setOtpsecret(String otpsecret) {
        this.otpsecret = otpsecret;
    }

    public String getAdminno() {
        return adminno;
    }

    public void setAdminno(String adminno) {
        this.adminno = adminno;
    }
}
