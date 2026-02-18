package com.productivity.agent.service;

import com.productivity.agent.model.PushSubscription;
import com.productivity.agent.model.Task;
import com.productivity.agent.repository.PushSubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class PushNotificationService {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationService.class);

    @Value("${web-push.vapid-private-key:}")
    private String vapidPrivateKey;

    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final WebPushSender webPushSender;

    public PushNotificationService(PushSubscriptionRepository pushSubscriptionRepository, WebPushSender webPushSender) {
        this.pushSubscriptionRepository = pushSubscriptionRepository;
        this.webPushSender = webPushSender;
    }

    @Async
    public CompletableFuture<Void> sendReminder(Task task, String reminderType, Long userId) {
        if (vapidPrivateKey == null || vapidPrivateKey.isBlank()) {
            return CompletableFuture.completedFuture(null);
        }
        List<PushSubscription> subs = userId != null
            ? pushSubscriptionRepository.findByUserId(userId)
            : pushSubscriptionRepository.findAll();
        for (PushSubscription sub : subs) {
            try {
                webPushSender.send(sub, "Reminder: " + reminderType, task.getTitle() + " — Due: " + task.getDueDate(), task.getId());
            } catch (Exception e) {
                log.warn("Push send failed for subscription {}: {}", sub.getId(), e.getMessage());
            }
        }
        return CompletableFuture.completedFuture(null);
    }
}
