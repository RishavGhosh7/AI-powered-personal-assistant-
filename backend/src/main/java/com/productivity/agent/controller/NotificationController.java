package com.productivity.agent.controller;

import com.productivity.agent.model.PushSubscription;
import com.productivity.agent.repository.PushSubscriptionRepository;
import com.productivity.agent.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Value("${web-push.vapid-public-key:}")
    private String vapidPublicKey;

    private final PushSubscriptionRepository pushSubscriptionRepository;

    public NotificationController(PushSubscriptionRepository pushSubscriptionRepository) {
        this.pushSubscriptionRepository = pushSubscriptionRepository;
    }

    @GetMapping("/vapid-public-key")
    public ResponseEntity<Map<String, String>> getVapidPublicKey() {
        return ResponseEntity.ok(Map.of("publicKey", vapidPublicKey != null ? vapidPublicKey : ""));
    }

    @PostMapping("/push-subscription")
    public ResponseEntity<Void> savePushSubscription(@RequestBody Map<String, Object> body) {
        String endpoint = (String) body.get("endpoint");
        Map<?, ?> keys = (Map<?, ?>) body.get("keys");
        if (endpoint == null || keys == null) {
            return ResponseEntity.badRequest().build();
        }
        String p256dh = (String) keys.get("p256dh");
        String auth = (String) keys.get("auth");
        if (p256dh == null || auth == null) {
            return ResponseEntity.badRequest().build();
        }
        Long userId = CurrentUser.getIdOrNull();
        PushSubscription sub = new PushSubscription();
        sub.setUserId(userId);
        sub.setEndpoint(endpoint);
        sub.setP256dhKey(p256dh);
        sub.setAuthKey(auth);
        pushSubscriptionRepository.save(sub);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/push-subscription")
    public ResponseEntity<Void> deletePushSubscription(@RequestParam String endpoint) {
        pushSubscriptionRepository.findAll().stream()
            .filter(s -> endpoint.equals(s.getEndpoint()))
            .forEach(pushSubscriptionRepository::delete);
        return ResponseEntity.noContent().build();
    }
}
