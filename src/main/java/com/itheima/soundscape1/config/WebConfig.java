package com.itheima.soundscape1.config;

import com.itheima.soundscape1.interceptor.UserStatusInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private UserStatusInterceptor userStatusInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 对需要登录的接口进行拦截检查（可根据实际路径调整）
        registry.addInterceptor(userStatusInterceptor)
                .addPathPatterns("/api/**")          // 拦截所有 /api/ 下的请求
                .excludePathPatterns("/api/users/login", "/api/users/register",
                        "/api/users/captcha", "/api/users/sendVerificationCode",
                        "/api/users/reset-password/**", "/api/users/check-email-securely"); // 排除无需登录的接口
    }
}