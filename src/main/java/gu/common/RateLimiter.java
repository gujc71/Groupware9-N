package gu.common;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 한 사람(또는 IP)이 정해진 시간에 할 수 있는 횟수를 제한한다. 서버마다 따로 센다.
 */
public class RateLimiter {
    private final Map<String, Deque<Long>> map = new ConcurrentHashMap<String, Deque<Long>>();
    private final int max;
    private final long period;

    public RateLimiter(int max, int seconds) {
        this.max = max;
        this.period = seconds * 1000L;
    }

    public void check(String key) {
        long now = System.currentTimeMillis();
        boolean[] over = {false};
        map.compute(key, (k, old) -> {
            Deque<Long> times = old == null ? new ArrayDeque<Long>() : old;
            while (!times.isEmpty() && now - times.peekFirst() >= period) {
                times.pollFirst();
            }
            over[0] = times.size() >= max;
            if (!over[0]) {
                times.addLast(now);
            }
            return times;
        });
        if (over[0]) {
            throw new UserError("너무 빠르게 보내고 있습니다. 잠시 뒤에 다시 시도해 주세요.");
        }
    }

    /**
     * 세지 않고 횟수를 넘었는지만 확인한다. 실패한 것만 셀 때 add와 함께 쓴다.
     */
    public boolean isOver(String key) {
        long now = System.currentTimeMillis();
        boolean[] over = {false};
        map.computeIfPresent(key, (k, times) -> {
            over[0] = times.stream().filter(time -> now - time < period).count() >= max;
            return times;
        });
        return over[0];
    }

    public void add(String key) {
        map.compute(key, (k, old) -> {
            Deque<Long> times = old == null ? new ArrayDeque<Long>() : old;
            times.addLast(System.currentTimeMillis());
            if (times.size() > max) {
                times.pollFirst();
            }
            return times;
        });
    }

    /**
     * 오래된 기록을 지운다.
     */
    public void clean() {
        long now = System.currentTimeMillis();
        map.keySet().forEach(key -> map.computeIfPresent(key, (k, times) -> times.isEmpty() || now - times.peekLast() >= period ? null : times));
    }
}
