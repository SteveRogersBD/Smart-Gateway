package com.example.Gateway.security.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ThreatScoringService {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Value("${security.threat.block-threshold:50}")
    private int blockThreshold;

    @Value("${security.threat.block-duration-minutes:30}")
    private int blockDurationMinutes;

    // Honeypot paths
    private static final String[] HONEYPOT_PATHS = {
        "/admin", "/.env", "/wp-admin", "/phpmyadmin", 
        "/api/internal", "/.git", "/config", "/backup"
    };

    public boolean isHoneypot(String path) {
        for (String honeypot : HONEYPOT_PATHS) {
            if (path.startsWith(honeypot)) {
                return true;
            }
        }
        return false;
    }

    public void addThreatScore(String clientId, int points, String reason) {
        String scoreKey = "threat:score:" + clientId;
        Long newScore = redisTemplate.opsForValue().increment(scoreKey, points);
        
        // Set expiry for score decay (1 hour)
        redisTemplate.expire(scoreKey, 1, TimeUnit.HOURS);

        if (newScore != null && newScore >= blockThreshold) {
            blockClient(clientId, reason);
        }
    }

    public int getThreatScore(String clientId) {
        String scoreKey = "threat:score:" + clientId;
        String score = redisTemplate.opsForValue().get(scoreKey);
        return score != null ? Integer.parseInt(score) : 0;
    }

    public void blockClient(String clientId, String reason) {
        String blockKey = "threat:blocked:" + clientId;
        redisTemplate.opsForValue().set(blockKey, reason, blockDurationMinutes, TimeUnit.MINUTES);
    }

    public boolean isBlocked(String clientId) {
        String blockKey = "threat:blocked:" + clientId;
        return Boolean.TRUE.equals(redisTemplate.hasKey(blockKey));
    }

    public String getBlockReason(String clientId) {
        String blockKey = "threat:blocked:" + clientId;
        return redisTemplate.opsForValue().get(blockKey);
    }

    public void analyzeResponse(String clientId, String path, String method, int statusCode) {
        // Failed authentication
        if (statusCode == 401 && path.contains("/auth/")) {
            addThreatScore(clientId, 20, "Failed login attempt");
        }
        // Client errors
        else if (statusCode >= 400 && statusCode < 500) {
            addThreatScore(clientId, 5, "Client error: " + statusCode);
        }
        // Server errors
        else if (statusCode >= 500) {
            addThreatScore(clientId, 10, "Server error triggered: " + statusCode);
        }

        // Check for POST/DELETE spam
        if ("POST".equals(method) || "DELETE".equals(method)) {
            checkWriteSpam(clientId);
        }
    }

    private void checkWriteSpam(String clientId) {
        String key = "spam:write:" + clientId + ":" + getCurrentMinute();
        Long count = redisTemplate.opsForValue().increment(key);
        if (count == 1) {
            redisTemplate.expire(key, 1, TimeUnit.MINUTES);
        }

        if (count != null && count > 10) {
            addThreatScore(clientId, 15, "POST/DELETE spam detected");
        }
    }

    private long getCurrentMinute() {
        return System.currentTimeMillis() / 60000;
    }
}
