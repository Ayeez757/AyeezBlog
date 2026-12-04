package cn.ayeez.blogserver;

import cn.ayeez.blogcommon.util.JwtUtil;
import cn.ayeez.blogpojo.bo.Auth;
import cn.ayeez.blogserver.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminCredentialsTest {

    @Test
    void rejectsMissingShortAndFormerDefaultSigningKeys() {
        assertThrows(IllegalStateException.class, () -> JwtUtil.initialize(""));
        assertThrows(IllegalStateException.class, () -> JwtUtil.initialize("short"));
        assertThrows(IllegalStateException.class,
                () -> JwtUtil.initialize("dev-secret-key-change-this-at-least-32bytes"));
    }

    @Test
    void acceptsTokensSignedWithTheConfiguredKey() {
        JwtUtil.initialize(UUID.randomUUID().toString());
        String token = JwtUtil.generateToken(Map.of("username", "editor"));
        assertEquals("editor", JwtUtil.parseToken(token).get("username"));
    }

    @Test
    void rejectsFormerDefaultAdminBeforeQueryingTheDatabase() {
        Auth auth = new Auth();
        auth.setUsername(" Admin ");
        auth.setPassword("admin");
        assertNull(new AuthServiceImpl(null, null, null, null).login(auth));
    }

    @Test
    void rejectsPasswordsThatExceedBcryptByteLimit() {
        Auth auth = new Auth();
        auth.setUsername("editor");
        auth.setPassword("密".repeat(25));
        assertNull(new AuthServiceImpl(null, null, null, null).login(auth));
    }
}
