package com.school.management.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Which browser origins (frontend URLs) may call the API - "app.cors.allowed-origins". */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
