package com.school.management.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Services ask this Clock for "today" instead of calling LocalDate.now() directly.
 * In tests we replace it with a fixed clock, which makes date logic (due dates,
 * late fines, overdue fees) easy to test.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
