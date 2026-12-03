package cn.ayeez.blogserver;

import cn.ayeez.blogcommon.util.LoginAttemptGuard;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoginAttemptGuardTest {
    private final LoginAttemptGuard guard = new LoginAttemptGuard(
            Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void concurrentRequestsCannotExceedTheSourceBudget() {
        long allowed = IntStream.range(0, 20).parallel()
                .filter(i -> guard.reserve("192.0.2.1", "user-" + i) == 0)
                .count();

        assertEquals(5, allowed);
        assertEquals(900, guard.reserve("192.0.2.1", "different-account"));
        assertEquals(0, guard.reserve("192.0.2.2", "different-account"));
    }

    @Test
    void accountBudgetIsSharedAcrossSourcesAndAccountSpelling() {
        for (int i = 0; i < 10; i++) {
            assertEquals(0, guard.reserve("192.0.2." + i, " ÉDITOR "));
        }
        assertEquals(900, guard.reserve("192.0.2.10", "editor"));
    }
}
