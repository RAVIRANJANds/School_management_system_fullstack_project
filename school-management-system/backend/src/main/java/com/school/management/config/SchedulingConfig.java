package com.school.management.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables @Scheduled methods (outbox publisher, overdue-fee job, token cleanup). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
