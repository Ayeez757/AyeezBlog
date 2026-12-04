package cn.ayeez.blogserver.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

@Component
public final class AdminSessionStore {
    private final Path directory;
    private final AtomicLong cleanupAt = new AtomicLong();

    public AdminSessionStore(@Value("${hm.admin.session-directory:./admin-sessions}") Path directory) throws IOException {
        this.directory = Files.createDirectories(directory);
    }

    public void create(UUID id, String credentials) {
        try {
            cleanup();
            Files.writeString(file(id), fingerprint(credentials), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot persist administrator session", e);
        }
    }

    public synchronized boolean matches(UUID id, String credentials) {
        try {
            Path session = file(id);
            Instant now = Instant.now();
            if (Files.getLastModifiedTime(session).toInstant().isBefore(now.minus(Duration.ofMinutes(15)))) {
                Files.deleteIfExists(session);
                return false;
            }
            if (!Files.readString(session).equals(fingerprint(credentials))) return false;
            Files.setLastModifiedTime(session, FileTime.from(now));
            return true;
        } catch (NoSuchFileException e) {
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read administrator session", e);
        }
    }

    public synchronized void revoke(UUID id) {
        try {
            Files.deleteIfExists(file(id));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot revoke administrator session", e);
        }
    }

    private Path file(UUID id) {
        return directory.resolve(id + ".session");
    }

    private void cleanup() throws IOException {
        long now = System.currentTimeMillis();
        long previous = cleanupAt.get();
        if (now < previous || !cleanupAt.compareAndSet(previous, now + Duration.ofMinutes(10).toMillis())) {
            return;
        }
        Instant cutoff = Instant.ofEpochMilli(now).minus(Duration.ofHours(2));
        try (var files = Files.newDirectoryStream(directory, "*.session")) {
            for (Path file : files) {
                try {
                    if (Files.getLastModifiedTime(file).toInstant().isBefore(cutoff)) {
                        Files.deleteIfExists(file);
                    }
                } catch (NoSuchFileException ignored) {
                    // A concurrent logout already removed the session.
                }
            }
        }
    }

    private static String fingerprint(String credentials) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(credentials.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
