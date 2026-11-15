package cn.ayeez.blogserver;

import cn.ayeez.blogcommon.util.LoginAttemptGuard;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptGuardTest {

    @Test
    void locksOnFifthFailureAndKeepsTheActiveLock() {
        String clientIp = "192.0.2.1";
        try {
            for (int remaining = 4; remaining > 0; remaining--) {
                var failure = LoginAttemptGuard.recordFailure(clientIp);
                assertFalse(failure.lockedNow());
                assertEquals(remaining, failure.remainingAttempts());
            }
            assertTrue(LoginAttemptGuard.recordFailure(clientIp).lockedNow());
            assertTrue(LoginAttemptGuard.recordFailure(clientIp).lockedNow());
            assertTrue(LoginAttemptGuard.getLockStatus(clientIp).locked());
            assertFalse(LoginAttemptGuard.getLockStatus("192.0.2.2").locked());
        } finally {
            LoginAttemptGuard.recordSuccess(clientIp);
        }
    }
}
