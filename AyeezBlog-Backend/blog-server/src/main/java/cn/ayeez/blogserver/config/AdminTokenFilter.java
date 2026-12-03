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

    AdminTokenFilter(AuthService auth) {
        this.auth = auth;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        boolean login = "POST".equals(request.getMethod()) && "/admin/login".equals(request.getServletPath());
        if ("OPTIONS".equals(request.getMethod()) || login || auth.hasActiveSession(request.getHeader("token"))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
