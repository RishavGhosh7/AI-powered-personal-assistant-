package com.productivity.agent.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class OtpStore {

    private static final String PREFIX = "otp:";
    private static final int TTL_MINUTES = 10;

    private final StringRedisTemplate redis;

    public OtpStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void save(String email, String code) {
        redis.opsForValue().set(PREFIX + email.toLowerCase().trim(), code, TTL_MINUTES, TimeUnit.MINUTES);
    }

    public String getAndDelete(String email) {
        String key = PREFIX + email.toLowerCase().trim();
        String code = redis.opsForValue().get(key);
        if (code != null) redis.delete(key);
        return code;
    }
}
