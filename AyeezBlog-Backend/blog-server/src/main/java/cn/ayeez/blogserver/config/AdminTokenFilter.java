package cn.ayeez.blogserver.config;

import cn.ayeez.blogserver.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

final class AdminTokenFilter extends OncePerRequestFilter {
    private final AuthService auth;
    private final String allowedOrigin;

    AdminTokenFilter(AuthService auth, String allowedOrigin) {
        this.auth = auth;
        this.allowedOrigin = allowedOrigin;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        String method = request.getMethod();
        if (!"GET".equals(method) && !"HEAD".equals(method)
                && (!allowedOrigin.equals(request.getHeader("Origin"))
                || !"1".equals(request.getHeader("X-Ayeez-Admin-Request")))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        boolean login = "POST".equals(method) && "/admin/login".equals(request.getServletPath());
        if (login || auth.hasActiveSession(AdminSessionCookie.read(request))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
