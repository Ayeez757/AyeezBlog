package cn.ayeez.blogserver.config;

import cn.ayeez.blogserver.service.AuthService;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
class AdminTokenFilterConfig {
    @Bean
    FilterRegistrationBean<AdminTokenFilter> adminTokenFilter(AuthService auth, @Value("${hm.admin.origin:http://localhost:5174}") String origin) {
        var registration = new FilterRegistrationBean<>(new AdminTokenFilter(auth, origin));
        registration.addUrlPatterns("/admin/*");
        return registration;
    }
}
