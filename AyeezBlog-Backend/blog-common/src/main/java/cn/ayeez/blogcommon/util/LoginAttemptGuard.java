package cn.ayeez.blogcommon.util;

import java.text.Normalizer;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class LoginAttemptGuard {
    private static final long WINDOW = Duration.ofMinutes(10).toMillis();
    private static final long LOCK = Duration.ofMinutes(15).toMillis();
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");

    private final Clock clock;
    private final Map<String, Attempts> buckets = new HashMap<>();
    private long cleanupAt;

    public LoginAttemptGuard(Clock clock) {
        this.clock = clock;
    }

    /** Reserves an attempt before the password check. Returns seconds to wait, or zero. */
    public synchronized long reserve(String client, String username) {
        long now = clock.millis();
        if (now >= cleanupAt) {
            buckets.values().removeIf(attempts -> attempts.expiresAt() <= now);
            cleanupAt = now + Duration.ofMinutes(1).toMillis();
        }

        String account = Normalizer.normalize(username.strip(), Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        String[] keys = {"source:" + client, "account:" + DIACRITICS.matcher(account).replaceAll(""), "global"};
        int[] limits = {5, 10, 60};
        long retry = 0;
        for (int i = 0; i < keys.length; i++) {
            Attempts current = buckets.get(keys[i]);
            if (current != null && current.expiresAt() > now && current.count() >= limits[i]) {
                retry = Math.max(retry, current.expiresAt() - now);
            }
        }
        if (retry > 0) {
            return (retry + 999) / 1000;
        }

        for (int i = 0; i < keys.length; i++) {
            Attempts current = buckets.get(keys[i]);
            if (current == null || current.expiresAt() <= now) {
                current = new Attempts(0, now + WINDOW);
            }
            int count = current.count() + 1;
            buckets.put(keys[i], new Attempts(count, count == limits[i] ? now + LOCK : current.expiresAt()));
        }
        return 0;
    }

    private record Attempts(int count, long expiresAt) {
    }
}
