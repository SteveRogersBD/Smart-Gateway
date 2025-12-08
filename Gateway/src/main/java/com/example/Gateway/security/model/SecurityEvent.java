package com.example.Gateway.security.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SecurityEvent {
    private String eventType;
    private String clientId;
    private String path;
    private int statusCode;
    private int threatScore;
    private String action;
    private LocalDateTime timestamp;
    private String details;
}
