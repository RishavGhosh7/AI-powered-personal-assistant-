package com.productivity.agent.service;

import com.productivity.agent.model.PushSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class WebPushSender {

    private static final Logger log = LoggerFactory.getLogger(WebPushSender.class);

    @Value("${web-push.vapid-public-key:}")
    private String vapidPublicKey;

    @Value("${web-push.vapid-private-key:}")
    private String vapidPrivateKey;

    public void send(PushSubscription sub, String title, String body, Long taskId) throws Exception {
        if (vapidPrivateKey == null || vapidPrivateKey.isBlank()) {
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("body", body);
        payload.put("taskId", taskId);
        String payloadJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(payload);

        nl.martijndwars.webpush.Notification notification = new nl.martijndwars.webpush.Notification(
            sub.getEndpoint(),
            sub.getP256dhKey(),
            sub.getAuthKey(),
            payloadJson);
        nl.martijndwars.webpush.PushService push = new nl.martijndwars.webpush.PushService(vapidPublicKey, vapidPrivateKey);
        push.send(notification);
    }
}
