package com.example.Gateway.security.consumer;

import com.example.Gateway.security.model.SecurityEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Example consumer for security events.
 * This logs events to console. In production, you'd save to database.
 * 
 * To enable: uncomment @Component annotation
 */
// @Component
public class SecurityEventConsumer {

    @RabbitListener(queues = "security.analytics")
    public void handleSecurityEvent(SecurityEvent event) {
        System.out.println("=== Security Event Received ===");
        System.out.println("Type: " + event.getEventType());
        System.out.println("Client: " + event.getClientId());
        System.out.println("Path: " + event.getPath());
        System.out.println("Threat Score: " + event.getThreatScore());
        System.out.println("Action: " + event.getAction());
        System.out.println("Details: " + event.getDetails());
        System.out.println("Timestamp: " + event.getTimestamp());
        System.out.println("================================");
        
        // TODO: Save to database
        // securityEventRepository.save(event);
    }
}
