package com.example.Gateway.security.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class RateLimitService {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Value("${security.ratelimit.default-per-minute:60}")
    private int defaultLimit;

    @Value("${security.ratelimit.auth-per-minute:5}")
    private int authLimit;

    @Value("${security.ratelimit.write-per-minute:20}")
    private int writeLimit;

    public boolean isRateLimited(String clientId, String path, String method) {
        int limit = determineLimit(path, method);
        String key = "ratelimit:" + clientId + ":" + getCurrentMinute();

        Long count = redisTemplate.opsForValue().increment(key);
        if (count == 1) {
            redisTemplate.expire(key, 1, TimeUnit.MINUTES);
        }

        return count != null && count > limit;
    }

    public int getCurrentCount(String clientId) {
        String key = "ratelimit:" + clientId + ":" + getCurrentMinute();
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Integer.parseInt(value) : 0;
    }

    private int determineLimit(String path, String method) {
        if (path.contains("/auth/") || path.contains("/login")) {
            return authLimit;
        }
        if ("POST".equals(method) || "DELETE".equals(method) || "PUT".equals(method)) {
            return writeLimit;
        }
        return defaultLimit;
    }

    private long getCurrentMinute() {
        return System.currentTimeMillis() / 60000;
    }
}
