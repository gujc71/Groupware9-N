package gu.mail;

import java.util.ArrayList;
import java.util.List;

import gu.common.FileVO;

/**
 * 보낼 메일. DB에 저장하지 않는다.
 */
public class MailVO {
    private String emsubject;
    private String emcontents;
    private String strTo;        // 받는 사람. 여러 명은 세미콜론으로 구분
    private String strCc;
    private String strBcc;
    private String userno;
    private String emino;        // 보내는 메일 계정
    private String inreplyto;        // 답장하는 메일의 Message-ID
    private List<FileVO> files = new ArrayList<FileVO>();

    public String getEmsubject() {
        return emsubject;
    }

    public void setEmsubject(String emsubject) {
        this.emsubject = emsubject;
    }

    public String getEmcontents() {
        return emcontents;
    }

    public void setEmcontents(String emcontents) {
        this.emcontents = emcontents;
    }

    public String getStrTo() {
        return strTo;
    }

    public void setStrTo(String strTo) {
        this.strTo = strTo;
    }

    public String getStrCc() {
        return strCc;
    }

    public void setStrCc(String strCc) {
        this.strCc = strCc;
    }

    public String getStrBcc() {
        return strBcc;
    }

    public void setStrBcc(String strBcc) {
        this.strBcc = strBcc;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getEmino() {
        return emino;
    }

    public void setEmino(String emino) {
        this.emino = emino;
    }

    public String getInreplyto() {
        return inreplyto;
    }

    public void setInreplyto(String inreplyto) {
        this.inreplyto = inreplyto;
    }

    public List<FileVO> getFiles() {
        return files;
    }

    public void setFiles(List<FileVO> files) {
        this.files = files;
    }
}
