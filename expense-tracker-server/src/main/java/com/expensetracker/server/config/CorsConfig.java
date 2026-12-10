package com.expensetracker.server.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {
    /**
     * Fix: the original mapping allowed only http://localhost:8080 - i.e. the server
     * itself. The JavaFX client does not send an Origin header at all (so it was
     * unaffected), while any browser tooling on other ports was blocked.
     * Allowed origins are now configurable via the CORS_ORIGINS env variable.
     */
    @Value("${app.cors.origins:http://localhost:3000,http://localhost:5500,http://127.0.0.1:5500}")
    private String corsOrigins;

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(corsOrigins.split(","))
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true);
            }
        };
    }
}
