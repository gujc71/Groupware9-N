package gu.contact;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 주소록. 거래처 연락처
 */
public class ContactVO {
    private String acno;  // 번호
    private String userno;  // 등록자
    private String usernm;
    private String acshare;  // Y 회사, D 부서, N 개인
    @NotBlank(message = "이름을 입력해 주세요.")
    @Size(max = 50, message = "이름: {max}자 이내로 입력해 주세요.")
    private String acname;  // 이름
    @Size(max = 100, message = "회사: {max}자 이내로 입력해 주세요.")
    private String accompany;  // 회사
    @Size(max = 100, message = "부서: {max}자 이내로 입력해 주세요.")
    private String acdept;  // 부서/직위
    @Size(max = 30, message = "휴대폰: {max}자 이내로 입력해 주세요.")
    private String acmobile;  // 휴대전화
    @Size(max = 30, message = "전화: {max}자 이내로 입력해 주세요.")
    private String acphone;  // 회사 전화
    @Pattern(regexp = "\\s*|[^\\s@<>;,]+@[^\\s@<>;,]+", message = "이메일 주소를 확인해 주세요.")
    @Size(max = 100, message = "이메일: {max}자 이내로 입력해 주세요.")
    private String acemail;  // 이메일
    @Size(max = 200, message = "주소: {max}자 이내로 입력해 주세요.")
    private String acaddress;  // 주소
    @Size(max = 200, message = "태그: {max}자 이내로 입력해 주세요.")
    private String actags;  // 태그. 콤마로 구분
    @Size(max = 1000, message = "메모: {max}자 이내로 입력해 주세요.")
    private String acmemo;  // 메모
    private String updatedate;

    public String getAcno() {
        return acno;
    }

    public void setAcno(String acno) {
        this.acno = acno;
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

    public String getAcshare() {
        return acshare;
    }

    public void setAcshare(String acshare) {
        this.acshare = acshare;
    }

    public String getAcname() {
        return acname;
    }

    public void setAcname(String acname) {
        this.acname = acname;
    }

    public String getAccompany() {
        return accompany;
    }

    public void setAccompany(String accompany) {
        this.accompany = accompany;
    }

    public String getAcdept() {
        return acdept;
    }

    public void setAcdept(String acdept) {
        this.acdept = acdept;
    }

    public String getAcmobile() {
        return acmobile;
    }

    public void setAcmobile(String acmobile) {
        this.acmobile = acmobile;
    }

    public String getAcphone() {
        return acphone;
    }

    public void setAcphone(String acphone) {
        this.acphone = acphone;
    }

    public String getAcemail() {
        return acemail;
    }

    public void setAcemail(String acemail) {
        this.acemail = acemail;
    }

    public String getAcaddress() {
        return acaddress;
    }

    public void setAcaddress(String acaddress) {
        this.acaddress = acaddress;
    }

    public String getActags() {
        return actags;
    }

    public void setActags(String actags) {
        this.actags = actags;
    }

    public String getAcmemo() {
        return acmemo;
    }

    public void setAcmemo(String acmemo) {
        this.acmemo = acmemo;
    }

    public String getUpdatedate() {
        return updatedate;
    }

    public void setUpdatedate(String updatedate) {
        this.updatedate = updatedate;
    }
}
