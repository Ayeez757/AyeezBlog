package cn.ayeez.blogserver.config;

import cn.ayeez.blogpojo.bo.Auth;
import cn.ayeez.blogpojo.dto.response.LoginInfo;
import cn.ayeez.blogserver.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminTokenFilterTest {
    private static final String ORIGIN = "https://example.test";
    private static final AuthService AUTH = new AuthService() {
        public LoginInfo login(Auth credentials) { throw new AssertionError("Unexpected login"); }
        public boolean logout(String token) { throw new AssertionError("Unexpected logout"); }
        public boolean hasActiveSession(String token) { return "active".equals(token); }
    };

    @Test
    void requiresCookieAndSameOriginForAdministrativeWrites() throws Exception {
        var filter = new AdminTokenFilter(AUTH, ORIGIN);
        var status = new AtomicInteger();
        var response = (HttpServletResponse) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{HttpServletResponse.class}, (proxy, method, args) -> {
                    if ("setStatus".equals(method.getName())) status.set((int) args[0]);
                    return null;
                });
        var reached = new AtomicBoolean();
        filter.doFilterInternal(request("POST", Map.of("X-Ayeez-Admin-Request", "1"), true),
                response, (req, res) -> reached.set(true));
        assertEquals(403, status.get());

        filter.doFilterInternal(request("POST", Map.of("Origin", ORIGIN, "X-Ayeez-Admin-Request", "1"), true),
                response, (req, res) -> reached.set(true));
        assertTrue(reached.get());

        filter.doFilterInternal(request("GET", Map.of("token", "active"), false), response, (req, res) -> {});
        assertEquals(401, status.get());
    }

    private HttpServletRequest request(String verb, Map<String, String> headers, boolean cookie) {
        return (HttpServletRequest) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{HttpServletRequest.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> verb;
                    case "getServletPath" -> "/admin/logout";
                    case "getHeader" -> headers.get(args[0]);
                    case "getCookies" -> cookie ? new Cookie[]{new Cookie("__Host-ayeez-admin", "active")} : null;
                    default -> null;
                });
    }
}
