package com.school.management.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** General school info, e.g. the name printed on fee receipts - "app.school.*". */
@ConfigurationProperties(prefix = "app.school")
public record SchoolProperties(String name) {
}
