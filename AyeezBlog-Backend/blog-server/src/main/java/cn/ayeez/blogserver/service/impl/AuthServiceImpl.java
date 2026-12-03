package cn.ayeez.blogserver.service.impl;

import cn.ayeez.blogpojo.bo.Auth;
import cn.ayeez.blogpojo.dto.response.LoginInfo;
import cn.ayeez.blogserver.mapper.AuthMapper;
import cn.ayeez.blogserver.service.AdminSessionStore;
import cn.ayeez.blogserver.service.AuthService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import cn.ayeez.blogcommon.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthMapper authMapper;
    private final PasswordEncoder passwordEncoder;
    private final AdminSessionStore sessions;

    private static boolean looksLikeBcrypt(String stored) {
        return stored != null
                && stored.length() == 60
                && (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$"));
    }

    /**
     * 执行管理员登录校验，并在成功后签发 JWT。
     *
     * @param auth 登录参数
     * @return 登录信息（含 token）；认证失败返回 null
     */
    @Override
    public LoginInfo login(Auth auth) {
        if (auth.getUsername() == null || auth.getPassword() == null) {
            return null;
        }
        String rawPassword = auth.getPassword();
        // 旧库可能仍保留初始化账号，公开的默认口令一律拒绝。
        if ("admin".equals(rawPassword)) {
            return null;
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            return null;
        }
        cn.ayeez.blogpojo.po.Auth user = authMapper.findByUsername(auth.getUsername().trim());
        if (user == null) {
            return null;
        }
        String stored = user.getPassword();
        boolean passwordOk;
        if (looksLikeBcrypt(stored)) {
            passwordOk = passwordEncoder.matches(rawPassword, stored);
        } else {
            passwordOk = rawPassword.equals(stored);
            if (passwordOk && user.getId() != null) {
                String hashed = passwordEncoder.encode(rawPassword);
                if (authMapper.updatePassword(user.getId().longValue(), stored, hashed) != 1) {
                    return null;
                }
                stored = hashed;
                log.info("用户 {} 的密码已由明文升级为 BCrypt", user.getUsername());
            }
        }
        if (!passwordOk) {
            return null;
        }
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", user.getUsername());
        String jwt = JwtUtil.generateToken(claims);
        sessions.create(UUID.fromString(JwtUtil.parseToken(jwt).getId()), credentialStamp(user, stored));
        return new LoginInfo(user.getId(), user.getUsername(), user.getNickname(), jwt);
    }

    @Override
    public boolean hasActiveSession(String token) {
        Claims claims = validatedClaims(token);
        if (claims == null) {
            return false;
        }
        var user = authMapper.findByUsername(claims.get("username", String.class));
        return user != null && sessions.matches(UUID.fromString(claims.getId()), credentialStamp(user, user.getPassword()));
    }

    @Override
    public boolean logout(String token) {
        Claims claims = validatedClaims(token);
        if (claims == null) {
            return false;
        }
        sessions.revoke(UUID.fromString(claims.getId()));
        return true;
    }

    private static Claims validatedClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims claims = JwtUtil.parseToken(token);
            if (claims.getId() == null || claims.getExpiration() == null || claims.get("username", String.class) == null
                    || !UUID.fromString(claims.getId()).toString().equals(claims.getId())) {
                return null;
            }
            return claims;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    private static String credentialStamp(cn.ayeez.blogpojo.po.Auth user, String passwordHash) {
        return user.getId() + ":" + user.getUsername() + ":" + passwordHash;
    }
}
