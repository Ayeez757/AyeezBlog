package cn.ayeez.blogcommon.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 登录防暴力破解守卫（进程内）。
 * 规则：10分钟窗口内连续失败5次，锁定15分钟。
 */
public final class LoginAttemptGuard {

    private static final int MAX_FAILURES = 5;
    private static final long WINDOW_MS = 10 * 60 * 1000L;
    private static final long LOCK_MS = 15 * 60 * 1000L;
    private static final long CLEANUP_INTERVAL_MS = 60 * 1000L;
    private static final Map<String, AttemptState> ATTEMPTS = new ConcurrentHashMap<>();
    private static final AtomicLong LAST_CLEANUP_MS = new AtomicLong();

    private LoginAttemptGuard() {
    }

    public static LockStatus getLockStatus(String key) {
        AttemptState state = ATTEMPTS.get(key);
        long now = System.currentTimeMillis();
        if (state == null || state.failureCount() < MAX_FAILURES || state.expiresAtMs() <= now) {
            return new LockStatus(false, 0);
        }
        return new LockStatus(true, (state.expiresAtMs() - now + 999) / 1000);
    }

    public static FailureResult recordFailure(String key) {
        long now = System.currentTimeMillis();
        cleanupExpired(now);
        AttemptState state = ATTEMPTS.compute(key, (ignored, current) -> {
            if (current == null || current.expiresAtMs() <= now) {
                return new AttemptState(1, now + WINDOW_MS);
            }
            // 并发请求可能已进入校验，锁定后保留原到期时间。
            if (current.failureCount() >= MAX_FAILURES) {
                return current;
            }
            int failures = current.failureCount() + 1;
            return new AttemptState(failures, failures == MAX_FAILURES ? now + LOCK_MS : current.expiresAtMs());
        });
        int remaining = MAX_FAILURES - state.failureCount();
        return new FailureResult(remaining == 0, remaining,
                remaining == 0 ? (state.expiresAtMs() - now + 999) / 1000 : 0);
    }

    private static void cleanupExpired(long now) {
        // 有失败请求时才清理，避免每次登录都遍历来源记录。
        long lastCleanup = LAST_CLEANUP_MS.get();
        if (now - lastCleanup >= CLEANUP_INTERVAL_MS && LAST_CLEANUP_MS.compareAndSet(lastCleanup, now)) {
            ATTEMPTS.entrySet().removeIf(entry -> entry.getValue().expiresAtMs() <= now);
        }
    }

    public static void recordSuccess(String key) {
        ATTEMPTS.remove(key);
    }

    public record LockStatus(boolean locked, long lockRemainingSeconds) {
    }

    public record FailureResult(boolean lockedNow, int remainingAttempts, long lockSeconds) {
    }

    private record AttemptState(int failureCount, long expiresAtMs) {
    }
}
