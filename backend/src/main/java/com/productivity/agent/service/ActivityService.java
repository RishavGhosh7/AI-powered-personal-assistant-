package com.productivity.agent.service;

import com.productivity.agent.model.UserActivity;
import com.productivity.agent.repository.UserActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);

    private final UserActivityRepository userActivityRepository;

    public ActivityService(UserActivityRepository userActivityRepository) {
        this.userActivityRepository = userActivityRepository;
    }

    public void record(Long userId, String activityType) {
        record(userId, activityType, null);
    }

    public void record(Long userId, String activityType, String details) {
        if (userId == null) return;
        try {
            UserActivity a = new UserActivity();
            a.setUserId(userId);
            a.setActivityType(activityType);
            a.setDetails(details != null && details.length() > 2000 ? details.substring(0, 2000) : details);
            userActivityRepository.save(a);
        } catch (Exception e) {
            log.warn("Failed to record activity {} for user {}: {}", activityType, userId, e.getMessage());
        }
    }
}
