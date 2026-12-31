package gu.board;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

public class BoardVO {

    private String bgno;
    private String bgname;
    private String brdno;
    @NotBlank(message = "제목을 입력해 주세요.")
    @Size(max = 255, message = "제목: {max}자 이내로 입력해 주세요.")
    private String brdtitle; 
    private String brdwriter; 
    private String brdmemo; 
    private String brddate; 
    private String brdhit;  
    private String brddeleteflag; 
    private String filecnt;
    private String replycnt;
    private String userno;
    private String brdnotice;
    private String brdtemp;             // Y: 임시저장
    private String brdlike;
    private String brdlikechk;          // like button click check
    private String extfield1;           // etc
    
    /* 첨부파일 */
    private List<MultipartFile> uploadfile;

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

    public String getBrdno() {
        return brdno;
    }

    public void setBrdno(String brdno) {
        this.brdno = brdno;
    }

    public String getBrdtitle() {
        return brdtitle; 
    }

    public void setBrdtitle(String brdtitle) {
        this.brdtitle = brdtitle;
    }

    public String getBrdwriter() {
        return brdwriter;
    }

    public void setBrdwriter(String brdwriter) {
        this.brdwriter = brdwriter;
    }

    public String getBrdmemo() {
        return brdmemo.replaceAll("(?i)<script", "&lt;script");
    }

    public void setBrdmemo(String brdmemo) {
        this.brdmemo = brdmemo;
    }

    public String getBrddate() {
        return brddate;
    }

    public void setBrddate(String brddate) {
        this.brddate = brddate;
    }

    public String getBrdhit() {
        return brdhit;
    }

    public void setBrdhit(String brdhit) {
        this.brdhit = brdhit;
    }

    public String getBrddeleteflag() {
        return brddeleteflag;
    }

    public void setBrddeleteflag(String brddeleteflag) {
        this.brddeleteflag = brddeleteflag;
    }

    public List<MultipartFile> getUploadfile() {
        return uploadfile;
    }

    public void setUploadfile(List<MultipartFile> uploadfile) {
        this.uploadfile = uploadfile;
    }

    public String getFilecnt() {
        return filecnt;
    }

    public void setFilecnt(String filecnt) {
        this.filecnt = filecnt;
    }

    public String getReplycnt() {
        return replycnt;
    }

    public void setReplycnt(String replycnt) {
        this.replycnt = replycnt;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getBrdnotice() {
        return brdnotice;
    }

    public void setBrdnotice(String brdnotice) {
        this.brdnotice = brdnotice;
    }

    public String getBrdlike() {
        return brdlike;
    }

    public void setBrdlike(String brdlike) {
        this.brdlike = brdlike;
    }

    public String getBrdlikechk() {
        return brdlikechk;
    }

    public void setBrdlikechk(String brdlikechk) {
        this.brdlikechk = brdlikechk;
    }

    public String getExtfield1() {
        return extfield1;
    }

    public void setExtfield1(String extfield1) {
        this.extfield1 = extfield1;
    }

    private String opendate;  // 예약 게시 일시
    private String noticestart;  // 공지 시작일
    private String noticeend;  // 공지 종료일
    private String brdmust;  // 필독. Y 알리기 전, S 알림
    private int myread;  // 내가 읽었으면 1

    public String getOpendate() {
        return opendate;
    }

    public void setOpendate(String opendate) {
        this.opendate = opendate;
    }

    public String getNoticestart() {
        return noticestart;
    }

    public void setNoticestart(String noticestart) {
        this.noticestart = noticestart;
    }

    public String getNoticeend() {
        return noticeend;
    }

    public void setNoticeend(String noticeend) {
        this.noticeend = noticeend;
    }

    public String getBrdmust() {
        return brdmust;
    }

    public void setBrdmust(String brdmust) {
        this.brdmust = brdmust;
    }

    public int getMyread() {
        return myread;
    }

    public void setMyread(int myread) {
        this.myread = myread;
    }

    public String getBrdtemp() {
        return brdtemp;
    }

    public void setBrdtemp(String brdtemp) {
        this.brdtemp = brdtemp;
    }

    /**
     * 임시저장한 글인지
     */
    public boolean isTemp() {
        return "Y".equals(brdtemp);
    }

    /**
     * 게시된 글인지. 예약 중이거나 임시저장한 글이면 false
     */
    public boolean isOpen() {
        return opendate == null && !isTemp();
    }
}
