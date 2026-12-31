package com.school.management.scheduler;

import com.school.management.repository.RefreshTokenRepository;
import com.school.management.service.FeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Background jobs. Cron format: second minute hour day-of-month month day-of-week. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaintenanceJobs {

    private final FeeService feeService;
    private final RefreshTokenRepository refreshTokenRepository;

    /** Every night at 00:30: unpaid fees whose due date has passed become OVERDUE. */
    @Scheduled(cron = "${app.jobs.overdue-fees-cron:0 30 0 * * *}")
    public void markOverdueFees() {
        feeService.markOverdueFees();
    }

    /** Every night at 03:00: delete expired or revoked refresh tokens. */
    @Scheduled(cron = "${app.jobs.token-cleanup-cron:0 0 3 * * *}")
    @Transactional
    public void cleanupRefreshTokens() {
        int deleted = refreshTokenRepository.deleteExpiredOrRevoked(LocalDateTime.now());
        log.info("Removed {} expired/revoked refresh tokens", deleted);
    }
}
