package com.example.Gateway.security.service;

import com.example.Gateway.security.model.SecurityEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SecurityEventPublisher {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String EXCHANGE = "security.events";

    public void publishEvent(SecurityEvent event) {
        try {
            rabbitTemplate.convertAndSend(EXCHANGE, "", event);
        } catch (Exception e) {
            // Log but don't fail the request
            System.err.println("Failed to publish security event: " + e.getMessage());
        }
    }

    public void publishBlockEvent(String clientId, int threatScore, String reason) {
        SecurityEvent event = new SecurityEvent();
        event.setEventType("CLIENT_BLOCKED");
        event.setClientId(clientId);
        event.setThreatScore(threatScore);
        event.setAction("BLOCKED");
        event.setDetails(reason);
        event.setTimestamp(java.time.LocalDateTime.now());
        publishEvent(event);
    }

    public void publishRateLimitEvent(String clientId, String path) {
        SecurityEvent event = new SecurityEvent();
        event.setEventType("RATE_LIMIT_EXCEEDED");
        event.setClientId(clientId);
        event.setPath(path);
        event.setAction("RATE_LIMITED");
        event.setTimestamp(java.time.LocalDateTime.now());
        publishEvent(event);
    }

    public void publishHoneypotEvent(String clientId, String path) {
        SecurityEvent event = new SecurityEvent();
        event.setEventType("HONEYPOT_HIT");
        event.setClientId(clientId);
        event.setPath(path);
        event.setAction("BLOCKED");
        event.setDetails("Honeypot accessed");
        event.setTimestamp(java.time.LocalDateTime.now());
        publishEvent(event);
    }

    public void publishThreatScoreUpdate(String clientId, int score, String reason) {
        SecurityEvent event = new SecurityEvent();
        event.setEventType("THREAT_SCORE_UPDATED");
        event.setClientId(clientId);
        event.setThreatScore(score);
        event.setDetails(reason);
        event.setTimestamp(java.time.LocalDateTime.now());
        publishEvent(event);
    }
}
