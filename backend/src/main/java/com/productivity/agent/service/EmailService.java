package com.productivity.agent.service;

import com.productivity.agent.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Value("${app.notification.from-address:}")
    private String fromAddress;

    @Value("${app.notification.from-name:Productivity Agent}")
    private String fromName;

    @Value("${app.base-url:http://localhost:5173}")
    private String baseUrl;

    private final JavaMailSender mailSender;

    @Async
    public void sendReminder(Task task, String toEmail, String reminderType) {
        if (toEmail == null || toEmail.isBlank()) {
            log.debug("No email configured for reminder");
            return;
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            log.debug("Mail not configured; skipping send");
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromName != null ? fromName + " <" + fromAddress + ">" : fromAddress);
            msg.setTo(toEmail);
            msg.setSubject("Reminder: " + task.getTitle() + " (" + reminderType + ")");
            msg.setText(String.format(
                "Task: %s\nType: %s\nDue: %s\nPriority: %s\n\nView in app: %s/tasks/%d",
                task.getTitle(), task.getType(), task.getDueDate(), task.getPriority(), baseUrl, task.getId()));
            mailSender.send(msg);
            log.info("Sent reminder email for task {} to {}", task.getId(), toEmail);
        } catch (Exception e) {
            log.warn("Failed to send reminder email: {}", e.getMessage());
        }
    }

    /** True if we can send email (from-address and SMTP configured). */
    public boolean isMailConfigured() {
        return fromAddress != null && !fromAddress.isBlank();
    }

    @Async
    public void sendOtp(String toEmail, String code) {
        if (toEmail == null || toEmail.isBlank()) return;
        if (fromAddress == null || fromAddress.isBlank()) {
            log.info("OTP (mail not configured – check server console): {} for {}", code, toEmail);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromName != null ? fromName + " <" + fromAddress + ">" : fromAddress);
            msg.setTo(toEmail.trim());
            msg.setSubject("Your login code - Productivity Agent");
            msg.setText("Your one-time login code is: " + code + "\n\nIt expires in 10 minutes.\n\nIf you didn't request this, you can ignore this email.");
            mailSender.send(msg);
            log.info("Sent OTP email to {}", toEmail);
        } catch (Exception e) {
            log.warn("Failed to send OTP email: {}", e.getMessage());
        }
    }
}
