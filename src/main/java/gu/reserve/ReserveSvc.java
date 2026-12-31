package gu.reserve;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gu.common.UserError;

/**
 * 자원(회의실, 차량, 장비) 예약.
 */
@Service
public class ReserveSvc {
    public static final int START_HOUR = 7;         // 시간표에 표시할 시간
    public static final int END_HOUR = 22;
    static final int MAX_DAYS = 31;                 // 한 번에 예약할 수 있는 기간

    private final ReserveMapper reserveMapper;
    public ReserveSvc(ReserveMapper reserveMapper) {
        this.reserveMapper = reserveMapper;
    }

    /* =============================================================== 자원 */

    /**
     * usable: true면 예약할 수 있는 것만
     */
    public List<ResourceVO> selectResourceList(boolean usable) {
        return reserveMapper.selectResourceList(usable ? "Y" : "");
    }

    public ResourceVO selectResourceOne(String rsno) {
        return reserveMapper.selectResourceOne(rsno);
    }

    public void saveResource(ResourceVO param) {
        if (param.getRsno() == null || "".equals(param.getRsno())) {
            reserveMapper.insertResource(param);
        } else {
            reserveMapper.updateResource(param);
        }
    }

    public void deleteResource(String rsno) {
        reserveMapper.deleteResource(rsno);
    }

    /* =============================================================== 예약 */

    /**
     * 하루의 시간표. 자원마다 예약과 표시할 위치를 담는다.
     */
    public List<ResourceVO> selectTimeTable(LocalDate date) {
        List<ResourceVO> resources = selectResourceList(true);
        Map<String, ResourceVO> map = new HashMap<String, ResourceVO>();
        for (ResourceVO resource : resources) {
            resource.setList(new ArrayList<ReserveVO>());
            map.put(resource.getRsno(), resource);
        }
        List<ReserveVO> reserves = reserveMapper.selectReserveList(Map.of("from", date.toString(), "to", date.plusDays(1).toString()));
        LocalDateTime from = date.atTime(START_HOUR, 0);
        double total = (END_HOUR - START_HOUR) * 60.0;
        for (ReserveVO reserve : reserves) {
            ResourceVO resource = map.get(reserve.getRsno());
            if (resource == null) {
                continue;
            }
            // 표시하는 시간 밖의 예약은 가장자리에 좁게 표시한다
            double left = Math.max(0, Math.min(98, Duration.between(from, LocalDateTime.parse(reserve.getRvstart())).toMinutes() / total * 100));
            double right = Math.max(2, Math.min(100, Duration.between(from, LocalDateTime.parse(reserve.getRvend())).toMinutes() / total * 100));
            reserve.setLeft(left);
            reserve.setWidth(Math.max(2, right - left));
            resource.getList().add(reserve);
        }
        return resources;
    }

    public List<ReserveVO> selectMyReserve(String userno) {
        return reserveMapper.selectMyReserve(userno);
    }

    public ReserveVO selectReserveOne(String rvno) {
        return reserveMapper.selectReserveOne(rvno);
    }

    /**
     * 예약 저장. 시간이 겹치면 UserError
     */
    @Transactional
    public void saveReserve(ReserveVO param) {
        checkPeriod(param);
        save(param);
    }

    static void checkPeriod(ReserveVO param) {
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(param.getRvstart());
            end = LocalDateTime.parse(param.getRvend());
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("예약 시간을 확인해 주세요.");
        }
        if (!start.isBefore(end)) {
            throw new UserError("종료 시간이 시작 시간보다 늦어야 합니다.");
        }
        if (end.isBefore(LocalDateTime.now())) {
            throw new UserError("지난 시간은 예약할 수 없습니다.");
        }
        if (end.isAfter(start.plusDays(MAX_DAYS))) {
            throw new UserError("한 번에 " + MAX_DAYS + "일까지 예약할 수 있습니다.");
        }
    }

    /**
     * 자원을 잠그고 겹치는 예약이 없는지 확인한 뒤 저장한다. 트랜잭션 안에서 호출한다.
     */
    private void save(ReserveVO param) {
        String name = reserveMapper.selectResourceLock(param.getRsno());
        if (name == null) {
            throw new UserError("예약할 수 없는 자원입니다.");
        }
        ReserveVO conflict = reserveMapper.selectReserveConflict(param);
        if (conflict != null) {
            throw new UserError(name + ": 이미 예약된 시간입니다. (" + conflict.getUsernm() + ", " + conflict.getRvstart().replace('T', ' ').substring(5)
                    + " ~ " + conflict.getRvend().replace('T', ' ').substring(5) + ")");
        }
        if (param.getRvno() == null || "".equals(param.getRvno())) {
            reserveMapper.insertReserve(param);
        } else {
            reserveMapper.updateReserve(param);
        }
    }

    public void deleteReserve(String rvno) {
        reserveMapper.deleteReserve(rvno);
    }

    /* =============================================================== 일정과 함께 예약 */

    /**
     * 일정의 자원 예약을 다시 만든다. 일정을 저장하는 트랜잭션 안에서 호출한다. periods: {시작, 종료}. 지난 회차는 예약하지 않는다.
     */
    public void saveBySchedule(String ssno, String userno, List<String> rsnos, List<LocalDateTime[]> periods, String title) {
        deleteBySchedule(ssno, null);
        // 여러 자원을 항상 같은 순서로 잠가서 서로 기다리지 않도록 한다
        for (String rsno : rsnos.stream().distinct().sorted().toList()) {
            for (LocalDateTime[] period : periods) {
                if (period[1].isBefore(LocalDateTime.now())) {
                    continue;
                }
                ReserveVO param = new ReserveVO();
                param.setRsno(rsno);
                param.setUserno(userno);
                param.setSsno(ssno);
                param.setRvstart(period[0].toString());
                param.setRvend(period[1].toString());
                param.setRvpurpose(title);
                save(param);
            }
        }
    }

    /**
     * date(yyyy-MM-dd)가 있으면 그 회차의 예약만 지운다.
     */
    public void deleteBySchedule(String ssno, String date) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("ssno", ssno);
        param.put("date", date);
        reserveMapper.deleteReserveBySchedule(param);
    }

    public List<ResourceVO> selectScheduleResource(String ssno) {
        return reserveMapper.selectScheduleResource(ssno);
    }
}
