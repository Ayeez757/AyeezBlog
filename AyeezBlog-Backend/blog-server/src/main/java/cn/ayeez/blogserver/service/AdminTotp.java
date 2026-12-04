package cn.ayeez.blogserver.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;

@Component
public final class AdminTotp {
    private final byte[] key;
    private final Path lastStep;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public AdminTotp(
            @Value("${hm.admin.totp-hex:}") String secret,
            @Value("${hm.admin.require-mfa:false}") boolean required,
            @Value("${hm.admin.session-directory:./admin-sessions}") Path directory) {
        this(secret, required, directory, Clock.systemUTC());
    }

    AdminTotp(String secret, boolean required, Path directory, Clock clock) {
        this.clock = clock;
        this.key = HexFormat.of().parseHex(secret);
        if ((required || key.length > 0) && key.length != 20) {
            throw new IllegalStateException("Administrator MFA requires a 20-byte seed");
        }
        this.lastStep = directory.resolve("totp-last-step");
    }

    public synchronized boolean verify(String code) {
        if (key.length == 0) return true;
        if (code == null || !code.matches("[0-9]{6}")) return false;
        long current = clock.instant().getEpochSecond() / 30;
        try {
            long previous = Files.exists(lastStep) ? Long.parseLong(Files.readString(lastStep)) : -1;
            for (long step = current - 1; step <= current + 1; step++) {
                if (step > previous && MessageDigest.isEqual(code.getBytes(StandardCharsets.US_ASCII), digits(step))) {
                    Path pending = Files.createTempFile(lastStep.getParent(), ".totp-", ".step");
                    try {
                        Files.writeString(pending, Long.toString(step));
                        Files.move(pending, lastStep, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                        Files.deleteIfExists(pending);
                    }
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot validate administrator MFA state", e);
        }
    }

    private byte[] digits(long step) throws java.security.GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(key, "HmacSHA1"));
        byte[] digest = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
        int offset = digest[digest.length - 1] & 0x0f;
        int truncated = ByteBuffer.wrap(digest, offset, Integer.BYTES).getInt() & 0x7fffffff;
        return String.format(Locale.ROOT, "%06d", truncated % 1_000_000).getBytes(StandardCharsets.US_ASCII);
    }
}
