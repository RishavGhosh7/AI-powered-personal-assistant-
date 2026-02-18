package com.productivity.agent.scheduler;

import com.productivity.agent.service.AnalyticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

@Component
public class WeeklySummaryScheduler {

    private static final Logger log = LoggerFactory.getLogger(WeeklySummaryScheduler.class);

    private final AnalyticsService analyticsService;

    public WeeklySummaryScheduler(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Scheduled(cron = "${weekly-summary.cron:0 0 20 * * SUN}")
    public void runWeeklySummary() {
        try {
            LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            String summary = analyticsService.getProductivitySummary(null, weekStart);
            log.info("Weekly summary: {}", summary);
        } catch (Exception e) {
            log.error("Weekly summary scheduler error", e);
        }
    }
}
