package gu.admin.board;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.Size;

public class BoardGroupVO {

    private String bgno;
    @Size(max = 50, message = "게시판 이름: {max}자 이내로 입력해 주세요.")
    private String bgname; 
    private String bglevel; 
    private String bgparent; 
    private String bgdeleteflag; 
    private String bgused; 
    private String bgreply; 
    private String bgreadonly; 
    private String bgdate;
    private String bgnotice;

    public String getBgno() {
        return bgno;
    }

    public void setBgno(String bgno) {
        this.bgno = bgno;
    }

    public String getBgname() {
        return bgname;
    }

    public void setBgname(String bgname) {
        this.bgname = bgname;
    }

    public String getBglevel() {
        return bglevel;
    }

    public void setBglevel(String bglevel) {
        this.bglevel = bglevel;
    }

    public String getBgparent() {
        return bgparent;
    }

    public void setBgparent(String bgparent) {
        this.bgparent = bgparent;
    }

    public String getBgdeleteflag() {
        return bgdeleteflag;
    }

    public void setBgdeleteflag(String bgdeleteflag) {
        this.bgdeleteflag = bgdeleteflag;
    }

    public String getBgused() {
        return bgused;
    }

    public void setBgused(String bgused) {
        this.bgused = bgused;
    }

    public String getBgreply() {
        return bgreply;
    }

    public void setBgreply(String bgreply) {
        this.bgreply = bgreply;
    }

    public String getBgreadonly() {
        return bgreadonly;
    }

    public void setBgreadonly(String bgreadonly) {
        this.bgreadonly = bgreadonly;
    }

    public String getBgdate() {
        return bgdate;
    }

    public void setBgdate(String bgdate) {
        this.bgdate = bgdate;
    }

    public String getBgnotice() {
        return bgnotice;
    }

    public void setBgnotice(String bgnotice) {
        this.bgnotice = bgnotice;
    }

    private String bgdept; // 부서 전용 여부

    public String getBgdept() {
        return bgdept;
    }

    public void setBgdept(String bgdept) {
        this.bgdept = bgdept;
    }

    private List<BoardGroupVO> children = new ArrayList<BoardGroupVO>(); // 하위 게시판 (메뉴 출력용)

    public List<BoardGroupVO> getChildren() {
        return children;
    }

    public void setChildren(List<BoardGroupVO> children) {
        this.children = children;
    }

    private String authdepts;  // 조회할 수 있는 부서(bgdept가 S일 때). 콤마로 구분
    private String authusers;  // 조회할 수 있는 사용자
    private String authusernms;

    public String getAuthdepts() {
        return authdepts;
    }

    public void setAuthdepts(String authdepts) {
        this.authdepts = authdepts;
    }

    public String getAuthusers() {
        return authusers;
    }

    public void setAuthusers(String authusers) {
        this.authusers = authusers;
    }

    public String getAuthusernms() {
        return authusernms;
    }

    public void setAuthusernms(String authusernms) {
        this.authusernms = authusernms;
    }

    private String authdeptnms;  // 부서명. 줄바꿈으로 구분

    public String getAuthdeptnms() {
        return authdeptnms;
    }

    public void setAuthdeptnms(String authdeptnms) {
        this.authdeptnms = authdeptnms;
    }
}
