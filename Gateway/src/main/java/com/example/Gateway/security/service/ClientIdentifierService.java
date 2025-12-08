package com.example.Gateway.security.service;

import com.example.Gateway.jwtFIles.JWTUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ClientIdentifierService {

    @Autowired
    private JWTUtil jwtUtil;

    public String extractClientId(HttpServletRequest request) {
        // Try JWT first
        String jwt = jwtUtil.getTokenFromRequest(request);
        if (jwt != null) {
            try {
                String username = jwtUtil.getUsernameFromJWT(jwt);
                if (username != null) {
                    return "jwt:" + username;
                }
            } catch (Exception e) {
                // Invalid JWT, fall through to IP
            }
        }

        // Check for API key header
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isEmpty()) {
            return "api:" + apiKey;
        }

        // Fallback to IP address
        String ip = getClientIP(request);
        return "ip:" + ip;
    }

    private String getClientIP(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // Handle multiple IPs in X-Forwarded-For
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
