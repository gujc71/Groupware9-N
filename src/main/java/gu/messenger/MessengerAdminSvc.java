package gu.messenger;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import gu.attend.AttendMapper;
import gu.common.Field3VO;
import gu.common.TtlCache;
import gu.common.UserError;

/**
 * 메신저 운영: 설정과 열람 신청. 메시지 열람은 다른 관리자가 승인해야 하고, 조회할 때마다 감사 기록을 남긴다. (MessengerAdminCtr)
 */
@Service
public class MessengerAdminSvc {
    static final int AUDIT_PAGE = 50;

    private final AttendMapper attendMapper;
    private final MessengerMapper messengerMapper;

    public MessengerAdminSvc(AttendMapper attendMapper, MessengerMapper messengerMapper) {
        this.attendMapper = attendMapper;
        this.messengerMapper = messengerMapper;
    }

    private final TtlCache<String, MessengerConfig> cache = new TtlCache<String, MessengerConfig>(60);

    public MessengerConfig selectConfig() {
        return cache.get("msg", () -> {
            Map<String, String> config = new HashMap<String, String>();
            attendMapper.selectConfigList().forEach(row -> config.put(row.getField1(), row.getField2()));
            return MessengerConfig.of(config);
        });
    }

    public void saveConfig(Map<String, String> param) {
        for (String key : List.of("keepdays", "recalldays", "keephours", "maxmember")) {
            if (!Objects.requireNonNullElse(param.get(key), "").matches("\\d{1,4}")) {
                throw new UserError("숫자를 확인해 주세요.");
            }
        }
        String ext = Objects.requireNonNullElse(param.get("blockext"), "").toLowerCase().replaceAll("[\\s.]", "");
        if (!ext.matches("[a-z0-9,]{0,200}")) {
            throw new UserError("확장자는 영문과 숫자를 콤마로 구분해서 200자 이내로 입력해 주세요.");
        }
        Map<String, String> config = new HashMap<String, String>();
        param.forEach((key, value) -> config.put("msg." + key, value));
        config.put("msg.blockext", ext);
        MessengerConfig checked = MessengerConfig.of(config);
        save("msg.keepdays", checked.keepdays());
        save("msg.recalldays", checked.recalldays());
        save("msg.keephours", checked.keephours());
        save("msg.maxmember", checked.maxmember());
        save("msg.blockext", checked.blockext());
        cache.clear();
    }

    private void save(String key, Object value) {
        attendMapper.saveConfig(new Field3VO(key, value.toString(), null));
    }

    /* =============================================================== 열람 신청 */

    public List<AuditRequestVO> selectRequestList() {
        return messengerMapper.selectAuditRequestList();
    }

    public void insertRequest(AuditRequestVO param) {
        String reason = param.getRqreason() == null ? "" : param.getRqreason().trim();
        if (reason.length() < 5 || reason.length() > 500) {
            throw new UserError("사유를 5자 이상 500자 이내로 입력해 주세요.");
        }
        if (param.getTargetno() == null || !param.getTargetno().matches("\\d{1,9}")) {
            throw new UserError("대상 직원을 선택해 주세요.");
        }
        try {
            LocalDate from = LocalDate.parse(param.getFromdate()), to = LocalDate.parse(param.getTodate());
            if (from.isAfter(to) || from.plusMonths(6).isBefore(to)) {
                throw new UserError("기간은 6개월 이내로 선택해 주세요.");
            }
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("기간을 확인해 주세요.");
        }
        String keyword = param.getRqkeyword() == null ? "" : param.getRqkeyword().trim();
        param.setRqkeyword(keyword.isEmpty() ? null : keyword.substring(0, Math.min(50, keyword.length())));
        param.setRqreason(reason);
        messengerMapper.insertAuditRequest(param);
    }

    /**
     * 승인 또는 반려. 신청한 사람과 대상자는 할 수 없다.
     */
    public void updateRequest(Integer rqno, String userno, boolean approve) {
        if (messengerMapper.updateAuditRequest(new Field3VO(String.valueOf(rqno), userno, approve ? "A" : "R")) == 0) {
            throw new UserError("이미 처리했거나, 본인이 신청했거나, 본인이 대상인 건은 처리할 수 없습니다.");
        }
    }

    /**
     * 승인된 본인의 신청. 승인하고 7일이 지나면 볼 수 없다.
     */
    public AuditRequestVO selectApproved(Integer rqno, String userno) {
        AuditRequestVO request = rqno == null ? null : messengerMapper.selectAuditRequestOne(rqno);
        if (request == null || !"A".equals(request.getRqstatus()) || !request.getUserno().equals(userno)) {
            throw new UserError("승인된 본인의 신청만 볼 수 있습니다. 승인하고 7일이 지나면 다시 신청해야 합니다.");
        }
        return request;
    }

    public int selectAuditCount(AuditRequestVO request) {
        return messengerMapper.selectAuditMessageCount(escaped(request, 0, 0));
    }

    public List<MessageVO> selectAuditList(AuditRequestVO request, int offset, int limit) {
        return messengerMapper.selectAuditMessageList(escaped(request, offset, limit));
    }

    private AuditRequestVO escaped(AuditRequestVO request, int offset, int limit) {
        AuditRequestVO param = new AuditRequestVO();
        param.setTargetno(request.getTargetno());
        param.setFromdate(request.getFromdate());
        param.setTodate(request.getTodate());
        param.setRqkeyword(MessengerSvc.escapeLike(request.getRqkeyword()));
        param.setOffset(offset);
        param.setLimit(limit);
        return param;
    }
}
