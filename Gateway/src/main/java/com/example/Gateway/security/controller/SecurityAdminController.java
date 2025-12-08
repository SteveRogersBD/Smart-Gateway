package com.example.Gateway.security.controller;

import com.example.Gateway.security.service.ThreatScoringService;
import com.example.Gateway.security.service.RateLimitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/security")
public class SecurityAdminController {

    @Autowired
    private ThreatScoringService threatScoringService;

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @GetMapping("/threat-score/{clientId}")
    public ResponseEntity<?> getThreatScore(@PathVariable String clientId) {
        int score = threatScoringService.getThreatScore(clientId);
        boolean blocked = threatScoringService.isBlocked(clientId);
        String reason = blocked ? threatScoringService.getBlockReason(clientId) : null;

        Map<String, Object> response = new HashMap<>();
        response.put("clientId", clientId);
        response.put("threatScore", score);
        response.put("blocked", blocked);
        response.put("blockReason", reason);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/blocklist")
    public ResponseEntity<?> getBlocklist() {
        Set<String> keys = redisTemplate.keys("threat:blocked:*");
        List<Map<String, Object>> blockedClients = new ArrayList<>();

        if (keys != null) {
            for (String key : keys) {
                String clientId = key.replace("threat:blocked:", "");
                String reason = redisTemplate.opsForValue().get(key);
                int score = threatScoringService.getThreatScore(clientId);

                Map<String, Object> client = new HashMap<>();
                client.put("clientId", clientId);
                client.put("reason", reason);
                client.put("threatScore", score);
                blockedClients.add(client);
            }
        }

        return ResponseEntity.ok(Map.of("blockedClients", blockedClients, "count", blockedClients.size()));
    }

    @DeleteMapping("/blocklist/{clientId}")
    public ResponseEntity<?> unblockClient(@PathVariable String clientId) {
        String blockKey = "threat:blocked:" + clientId;
        Boolean deleted = redisTemplate.delete(blockKey);

        if (Boolean.TRUE.equals(deleted)) {
            return ResponseEntity.ok(Map.of("message", "Client unblocked", "clientId", clientId));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        Set<String> blockedKeys = redisTemplate.keys("threat:blocked:*");
        Set<String> scoreKeys = redisTemplate.keys("threat:score:*");
        Set<String> rateLimitKeys = redisTemplate.keys("ratelimit:*");

        Map<String, Object> stats = new HashMap<>();
        stats.put("blockedClients", blockedKeys != null ? blockedKeys.size() : 0);
        stats.put("clientsWithThreatScore", scoreKeys != null ? scoreKeys.size() : 0);
        stats.put("activeRateLimits", rateLimitKeys != null ? rateLimitKeys.size() : 0);

        return ResponseEntity.ok(stats);
    }

    @PostMapping("/test-honeypot")
    public ResponseEntity<?> testHoneypot(@RequestParam String path) {
        boolean isHoneypot = threatScoringService.isHoneypot(path);
        return ResponseEntity.ok(Map.of("path", path, "isHoneypot", isHoneypot));
    }
}
