package gu.messenger;

/**
 * 푸시 알림을 받을 기기(브라우저).
 */
public class PushSubVO {
    private String pshash;
    private String userno;
    private String psurl;
    private String pskey;
    private String psauth;

    public String getPshash() {
        return pshash;
    }

    public void setPshash(String pshash) {
        this.pshash = pshash;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getPsurl() {
        return psurl;
    }

    public void setPsurl(String psurl) {
        this.psurl = psurl;
    }

    public String getPskey() {
        return pskey;
    }

    public void setPskey(String pskey) {
        this.pskey = pskey;
    }

    public String getPsauth() {
        return psauth;
    }

    public void setPsauth(String psauth) {
        this.psauth = psauth;
    }
}
