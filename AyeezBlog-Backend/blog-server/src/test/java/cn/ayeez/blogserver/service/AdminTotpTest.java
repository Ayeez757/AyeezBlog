package cn.ayeez.blogserver.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminTotpTest {
    @TempDir
    Path directory;

    @Test
    void rejectsReplayAcrossRestarts() {
        String rfcSeed = "3132333435363738393031323334353637383930";
        Clock clock = Clock.fixed(Instant.ofEpochSecond(59), ZoneOffset.UTC);
        assertTrue(new AdminTotp(rfcSeed, true, directory, clock).verify("287082"));
        assertFalse(new AdminTotp(rfcSeed, true, directory, clock).verify("287082"));
    }
}
