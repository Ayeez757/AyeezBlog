package cn.ayeez.blogserver;

import cn.ayeez.blogcommon.util.JwtUtil;
import cn.ayeez.blogpojo.bo.Auth;
import cn.ayeez.blogserver.mapper.AuthMapper;
import cn.ayeez.blogserver.service.AdminSessionStore;
import cn.ayeez.blogserver.service.AdminTotp;
import cn.ayeez.blogserver.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminSessionTest {
    @TempDir
    Path sessionDirectory;

    @Test
    void logoutSurvivesRestartAndPasswordChangesInvalidateOtherSessions() throws Exception {
        JwtUtil.initialize(UUID.randomUUID().toString());
        var bcrypt = new BCryptPasswordEncoder(4);
        var user = new cn.ayeez.blogpojo.po.Auth();
        user.setId(1);
        user.setUsername("editor");
        user.setPassword(bcrypt.encode("test-password"));
        AuthMapper mapper = new AuthMapper() {
            public cn.ayeez.blogpojo.po.Auth findByUsername(String username) {
                return user.getUsername().equals(username) ? user : null;
            }

            public int updatePassword(Long id, String previous, String password) {
                throw new AssertionError("Expected a BCrypt password");
            }
        };
        var credentials = new Auth();
        credentials.setUsername("editor");
        credentials.setPassword("test-password");
        var service = new AuthServiceImpl(mapper, bcrypt, new AdminSessionStore(sessionDirectory), new AdminTotp("", false, sessionDirectory));
        String loggedOut = service.login(credentials).getToken();
        String active = service.login(credentials).getToken();
        assertTrue(service.hasActiveSession(loggedOut));
        assertTrue(service.logout(loggedOut));

        var restarted = new AuthServiceImpl(mapper, bcrypt, new AdminSessionStore(sessionDirectory), new AdminTotp("", false, sessionDirectory));
        assertFalse(restarted.hasActiveSession(loggedOut));
        assertFalse(restarted.hasActiveSession(JwtUtil.generateToken(Map.of("username", "editor"))));
        assertTrue(restarted.hasActiveSession(active));

        user.setPassword(bcrypt.encode("replacement-password"));
        assertFalse(restarted.hasActiveSession(active));
    }
}
