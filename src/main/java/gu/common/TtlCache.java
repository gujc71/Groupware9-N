package gu.common;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 자주 읽고 거의 바뀌지 않는 조회 결과를 잠시 보관하는 메모리 캐시.
 * 저장/삭제할 때 비우고, DB를 직접 고치거나 서버가 여러 대인 경우에도 보관 시간이 지나면 다시 조회한다.
 * 보관된 객체는 여러 요청이 함께 사용하므로 값을 바꾸지 않는다.
 */
public class TtlCache<K, V> {
    private record Entry<T>(T value, long time) { }

    private final ConcurrentHashMap<K, Entry<V>> map = new ConcurrentHashMap<K, Entry<V>>();
    private final long ttl;

    public TtlCache(int seconds) {
        this.ttl = seconds * 1_000_000_000L;
    }

    public V get(K key, Supplier<V> loader) {
        Entry<V> entry = map.get(key);
        if (!isValid(entry)) {
            // 같은 값을 동시에 여러 번 조회하지 않도록 한 요청만 조회한다.
            entry = map.compute(key, (k, old) -> isValid(old) ? old : new Entry<V>(loader.get(), System.nanoTime()));
        }
        return entry.value();
    }

    public void remove(K key) {
        map.remove(key);
    }

    public void clear() {
        map.clear();
    }

    private boolean isValid(Entry<V> entry) {
        return entry != null && System.nanoTime() - entry.time() < ttl;
    }
}
