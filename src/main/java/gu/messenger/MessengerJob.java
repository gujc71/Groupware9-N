package gu.messenger;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import gu.common.Field3VO;
import gu.common.UserError;
import gu.member.MemberSvc;

/**
 * 메신저의 예약 작업: 예약 발송, 부서와 프로젝트 대화방의 참여자 맞추기, 보관 기간이 지난 메시지 삭제.
 */
@Component
public class MessengerJob {
    private static final Logger LOGGER = LoggerFactory.getLogger(MessengerJob.class);

    private final MessengerMapper messengerMapper;
    private final TransactionTemplate tx;
    private final MessengerSvc messengerSvc;
    private final MessengerNotifier messengerNotifier;
    private final MessengerAdminSvc messengerAdminSvc;
    private final MessengerFileSvc messengerFileSvc;
    private final MemberSvc memberSvc;

    public MessengerJob(MessengerMapper messengerMapper, TransactionTemplate tx, MessengerSvc messengerSvc,
            MessengerNotifier messengerNotifier, MessengerAdminSvc messengerAdminSvc, MessengerFileSvc messengerFileSvc, MemberSvc memberSvc) {
        this.messengerMapper = messengerMapper;
        this.tx = tx;
        this.messengerSvc = messengerSvc;
        this.messengerNotifier = messengerNotifier;
        this.messengerAdminSvc = messengerAdminSvc;
        this.messengerFileSvc = messengerFileSvc;
        this.memberSvc = memberSvc;
    }

    @Scheduled(cron = "2 * * * * *")
    public void sendReserve() {
        for (ReserveMessageVO reserve : messengerMapper.selectReserveDue()) {
            if (messengerMapper.updateReserveStart(reserve.getRvno()) == 0) {      // 다른 서버가 보내는 중
                continue;
            }
            try {
                if (memberSvc.selectActiveUsernos(reserve.getUserno()).isEmpty()) {
                    throw new UserError("보내는 사람이 로그인할 수 없는 상태입니다.");
                }
                String clientid = "reserve-" + reserve.getRvno();
                if (messengerSvc.selectSent(reserve.getUserno(), clientid) == null) {   // 보낸 뒤에 서버가 멈춘 경우 다시 보내지 않는다
                    messengerSvc.checkSend(reserve.getMrno(), reserve.getUserno());
                    MessageVO message = new MessageVO();
                    message.setMrno(reserve.getMrno());
                    message.setUserno(reserve.getUserno());
                    message.setMmcontents(reserve.getRvcontents());
                    message.setClientid(clientid);
                    messengerNotifier.sendMessage(messengerSvc.insertMessage(message, null));
                }
                messengerMapper.deleteReserveDone(reserve.getRvno());
            } catch (UserError ex) {
                messengerMapper.updateReserveFail(new Field3VO(reserve.getRvno().toString(), ex.getMessage(), null));
                messengerNotifier.sendAlert(List.of(reserve.getUserno()), "메신저", "예약한 메시지를 보내지 못했습니다: " + ex.getMessage(), "messenger?mrno=" + reserve.getMrno());
            } catch (RuntimeException ex) {     // 한 건 때문에 나머지를 못 보내지 않도록. 10분 뒤에 다시 보낸다
                LOGGER.error("reserve message {}", reserve.getRvno(), ex);
            }
        }
    }

    @Scheduled(cron = "20 */10 * * * *")
    public void syncRooms() {
        messengerSvc.syncRooms().forEach(messengerNotifier::sendMessage);
    }

    /**
     * 보관 기간이 지난 메시지와 회수한 메시지의 내용을 지운다.
     */
    @Scheduled(cron = "0 20 3 * * *")
    public void deleteOld() {
        MessengerConfig config = messengerAdminSvc.selectConfig();
        if (config.keepdays() > 0) {
            List<MessageVO> list;
            while (!(list = messengerMapper.selectExpiredMessage(config.keepdays())).isEmpty()) {
                List<Integer> nos = list.stream().map(MessageVO::getMmno).toList();
                tx.executeWithoutResult(status -> {
                    for (String table : List.of("MSG_MENTION", "MSG_REACTION", "MSG_BOOKMARK", "MSG_EDIT", "MSG_MESSAGE")) {
                        messengerMapper.deleteExpiredMessage(Map.of("table", table, "list", nos));
                    }
                    messengerMapper.clearExpiredNotice(nos);
                });
                deleteFiles(list);
            }
        }
        List<MessageVO> list;
        while (!(list = messengerMapper.selectRecalledMessage(config.recalldays())).isEmpty()) {
            List<Integer> nos = list.stream().map(MessageVO::getMmno).toList();
            tx.executeWithoutResult(status -> {
                messengerMapper.deleteExpiredMessage(Map.of("table", "MSG_EDIT", "list", nos));
                messengerMapper.purgeMessage(nos);
            });
            deleteFiles(list);
        }
    }

    private void deleteFiles(List<MessageVO> list) {
        list.stream().map(MessageVO::getRealname).filter(name -> name != null && messengerMapper.selectFileUse(name) == 0).distinct().forEach(messengerFileSvc::deleteFile);
    }
}
