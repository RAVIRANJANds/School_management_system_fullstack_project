package com.school.management.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credentials for the very first ADMIN account - "app.bootstrap.admin.*".
 * Supply them through environment variables; leave blank to skip creation.
 */
@ConfigurationProperties(prefix = "app.bootstrap.admin")
public record BootstrapAdminProperties(String username, String email, String password) {

    public boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}
