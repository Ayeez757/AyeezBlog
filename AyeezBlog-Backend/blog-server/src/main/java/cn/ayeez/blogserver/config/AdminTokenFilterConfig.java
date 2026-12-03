package cn.ayeez.blogserver.config;

import cn.ayeez.blogserver.service.AuthService;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AdminTokenFilterConfig {
    @Bean
    FilterRegistrationBean<AdminTokenFilter> adminTokenFilter(AuthService auth) {
        var registration = new FilterRegistrationBean<>(new AdminTokenFilter(auth));
        registration.addUrlPatterns("/admin/*");
        return registration;
    }
}
