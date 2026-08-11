package com.itheima.soundscape1.config;

import jakarta.annotation.Nonnull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @SuppressWarnings("override")
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        // 前端端口8080，后端端口8081
                        .allowedOrigins("http://127.0.0.1:8080", "http://localhost:8080",
                                "http://127.0.0.1:8081", "http://localhost:8081")  // 添加后端端口
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .maxAge(3600);
            }
        };
    }
}