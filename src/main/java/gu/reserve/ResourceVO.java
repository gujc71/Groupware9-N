package gu.reserve;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 예약 자원. 회의실, 차량, 장비
 */
public class ResourceVO {
    private String rsno;
    private String rstype;  // 1 회의실, 2 차량, 3 장비
    @NotBlank(message = "이름을 입력해 주세요.")
    @Size(max = 50, message = "이름: {max}자 이내로 입력해 주세요.")
    private String rsname;
    @Size(max = 100, message = "위치: {max}자 이내로 입력해 주세요.")
    private String rsplace;
    private String rscapacity;
    @Size(max = 500, message = "설명: {max}자 이내로 입력해 주세요.")
    private String rsnote;
    private String useflag;
    private List<ReserveVO> list;  // 하루의 예약

    public String getRsno() {
        return rsno;
    }

    public void setRsno(String rsno) {
        this.rsno = rsno;
    }

    public String getRstype() {
        return rstype;
    }

    public void setRstype(String rstype) {
        this.rstype = rstype;
    }

    public String getRsname() {
        return rsname;
    }

    public void setRsname(String rsname) {
        this.rsname = rsname;
    }

    public String getRsplace() {
        return rsplace;
    }

    public void setRsplace(String rsplace) {
        this.rsplace = rsplace;
    }

    public String getRscapacity() {
        return rscapacity;
    }

    public void setRscapacity(String rscapacity) {
        this.rscapacity = rscapacity;
    }

    public String getRsnote() {
        return rsnote;
    }

    public void setRsnote(String rsnote) {
        this.rsnote = rsnote;
    }

    public String getUseflag() {
        return useflag;
    }

    public void setUseflag(String useflag) {
        this.useflag = useflag;
    }

    public List<ReserveVO> getList() {
        return list;
    }

    public void setList(List<ReserveVO> list) {
        this.list = list;
    }
}
