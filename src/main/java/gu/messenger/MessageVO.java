package gu.messenger;

import java.util.List;
import java.util.Map;

/**
 * 메신저 메시지. 화면에는 JSON으로 보낸다.
 */
public class MessageVO {
    private Integer mmno;
    private String mrno;
    private String userno;
    private String usernm;
    private String photo;
    private String mmtype;  // T 글자, F 파일, S 안내, C 공유한 화면
    private String mmcontents;  // 글, 파일명, 공유한 화면의 제목
    private String insertdate;
    private String editdate;  // 수정일시. 고치지 않았으면 null
    private String deleteflag;  // Y면 회수한 메시지
    private String realname;
    private Long filesize;
    private String thumbyn;  // 작은 그림이 있는지
    private String mmurl;  // 공유한 화면의 주소
    private String fwdflag;  // Y면 전달한 메시지
    private Integer replyno;  // 답장한 메시지
    private String replynm;
    private String replytext;
    private String clientid;  // 화면에서 붙인 번호
    private String markyn;  // 내가 책갈피한 메시지
    private Map<String, List<String>> reactions;  // 반응의 종류 -> 사용자번호
    private List<String> mentions;  // 불린 사람. 새 메시지에만 있다
    private String mrtitle;  // 검색 결과의 대화방
    private String oldcontents;  // 고치기 전의 내용(열람 신청)
    private String purgeyn;  // 회수한 뒤 내용을 지웠는지(열람 신청)

    public Integer getMmno() {
        return mmno;
    }

    public void setMmno(Integer mmno) {
        this.mmno = mmno;
    }

    public String getMrno() {
        return mrno;
    }

    public void setMrno(String mrno) {
        this.mrno = mrno;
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

    public String getMmtype() {
        return mmtype;
    }

    public void setMmtype(String mmtype) {
        this.mmtype = mmtype;
    }

    public String getMmcontents() {
        return mmcontents;
    }

    public void setMmcontents(String mmcontents) {
        this.mmcontents = mmcontents;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }

    public String getEditdate() {
        return editdate;
    }

    public void setEditdate(String editdate) {
        this.editdate = editdate;
    }

    public String getDeleteflag() {
        return deleteflag;
    }

    public void setDeleteflag(String deleteflag) {
        this.deleteflag = deleteflag;
    }

    public String getRealname() {
        return realname;
    }

    public void setRealname(String realname) {
        this.realname = realname;
    }

    public Long getFilesize() {
        return filesize;
    }

    public void setFilesize(Long filesize) {
        this.filesize = filesize;
    }

    public String getThumbyn() {
        return thumbyn;
    }

    public void setThumbyn(String thumbyn) {
        this.thumbyn = thumbyn;
    }

    public String getMmurl() {
        return mmurl;
    }

    public void setMmurl(String mmurl) {
        this.mmurl = mmurl;
    }

    public String getFwdflag() {
        return fwdflag;
    }

    public void setFwdflag(String fwdflag) {
        this.fwdflag = fwdflag;
    }

    public Integer getReplyno() {
        return replyno;
    }

    public void setReplyno(Integer replyno) {
        this.replyno = replyno;
    }

    public String getReplynm() {
        return replynm;
    }

    public void setReplynm(String replynm) {
        this.replynm = replynm;
    }

    public String getReplytext() {
        return replytext;
    }

    public void setReplytext(String replytext) {
        this.replytext = replytext;
    }

    public String getClientid() {
        return clientid;
    }

    public void setClientid(String clientid) {
        this.clientid = clientid;
    }

    public String getMarkyn() {
        return markyn;
    }

    public void setMarkyn(String markyn) {
        this.markyn = markyn;
    }

    public Map<String, List<String>> getReactions() {
        return reactions;
    }

    public void setReactions(Map<String, List<String>> reactions) {
        this.reactions = reactions;
    }

    public List<String> getMentions() {
        return mentions;
    }

    public void setMentions(List<String> mentions) {
        this.mentions = mentions;
    }

    public String getMrtitle() {
        return mrtitle;
    }

    public void setMrtitle(String mrtitle) {
        this.mrtitle = mrtitle;
    }

    public String getOldcontents() {
        return oldcontents;
    }

    public void setOldcontents(String oldcontents) {
        this.oldcontents = oldcontents;
    }

    public String getPurgeyn() {
        return purgeyn;
    }

    public void setPurgeyn(String purgeyn) {
        this.purgeyn = purgeyn;
    }
}
