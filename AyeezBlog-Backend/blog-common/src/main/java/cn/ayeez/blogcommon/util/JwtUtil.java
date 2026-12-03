package cn.ayeez.blogcommon.util;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

/**
 * JWT 工具类
 */
public class JwtUtil {


    private static SecretKey secretKey;

    // 默认过期时间：1 小时（单位：毫秒）
    private static final long EXPIRATION = 60 * 60 * 1000L;

    /**
     * 启动时校验签名密钥，避免服务启动后才发现管理端无法登录。
     */
    public static void initialize(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("缺少 JWT 签名密钥，请配置 HM_JWT_SECRET_KEY");
        }
        if ("dev-secret-key-change-this-at-least-32bytes".equals(secret)) {
            throw new IllegalStateException("JWT 签名密钥仍使用旧版默认值，请更换为随机密钥");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT 签名密钥须至少为 32 字节");
        }
        secretKey = Keys.hmacShaKeyFor(secretBytes);
    }

    /**
     * 生成 JWT Token
     *
     * @param claims 要放入 token 的自定义载荷（如用户ID、用户名等）
     * @return JWT 字符串
     */
    public static String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .setClaims(claims)
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析 JWT Token，获取 Claims
     *
     * @param token JWT 字符串
     * @return Claims 对象，包含载荷数据
     * @throws io.jsonwebtoken.ExpiredJwtException     token 过期
     * @throws io.jsonwebtoken.UnsupportedJwtException 不支持的 token 格式
     * @throws io.jsonwebtoken.MalformedJwtException   token 结构损坏
     * @throws io.jsonwebtoken.SignatureException      签名验证失败
     * @throws IllegalArgumentException                token 为空或无效
     */
    public static Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 解析 JWT 并返回完整 Jws 对象（含 Header + Claims）。
     */
    public static Jws<Claims> parseTokenJws(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token);
    }
}

