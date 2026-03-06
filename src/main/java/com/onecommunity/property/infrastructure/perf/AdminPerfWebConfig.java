package com.onecommunity.property.infrastructure.perf;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AdminPerfWebConfig implements WebMvcConfigurer {

    private final AdminPerfApiInterceptor adminPerfApiInterceptor;

    public AdminPerfWebConfig(AdminPerfApiInterceptor adminPerfApiInterceptor) {
        this.adminPerfApiInterceptor = adminPerfApiInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminPerfApiInterceptor)
            .addPathPatterns("/api/admin/**")
            .excludePathPatterns("/api/admin/perf/**");
    }
}
