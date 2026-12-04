package cn.ayeez.blogserver.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

public final class AdminSessionCookie {
    private static final String NAME = "__Host-ayeez-admin";

    private AdminSessionCookie() {
    }

    public static String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (NAME.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    public static void set(HttpServletResponse response, String token) {
        Duration age = token.isEmpty() ? Duration.ZERO : Duration.ofHours(1);
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(NAME, token)
                .httpOnly(true).secure(true).sameSite("Strict").path("/").maxAge(age).build().toString());
    }
}
