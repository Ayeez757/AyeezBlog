package cn.ayeez.blogserver.config;

import cn.ayeez.blogcommon.util.JwtUtil;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtSecretBootstrap {

    @Value("${hm.jwt.secret-key:}")
    private String jwtSecret;

    @PostConstruct
    public void init() {
        JwtUtil.initialize(jwtSecret);
    }
}
