package com.productivity.agent.scheduler;

import com.productivity.agent.service.ReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final ReminderService reminderService;

    public ReminderScheduler(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(cron = "${reminder.check-interval-cron:0 */5 * * * *}")
    public void runReminders() {
        try {
            log.debug("Running reminder check");
            reminderService.checkAndSendReminders();
            reminderService.escalateOverdue();
        } catch (Exception e) {
            log.error("Reminder scheduler error", e);
        }
    }
}
