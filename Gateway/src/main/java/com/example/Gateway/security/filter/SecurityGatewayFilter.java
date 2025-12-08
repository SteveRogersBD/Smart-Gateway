package com.example.Gateway.security.filter;

import com.example.Gateway.security.service.*;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(1) // Execute before JWT filter
public class SecurityGatewayFilter extends OncePerRequestFilter {

    @Autowired
    private ClientIdentifierService clientIdentifierService;

    @Autowired
    private ThreatScoringService threatScoringService;

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private SecurityEventPublisher eventPublisher;

    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        // Skip security checks for public auth endpoints
        if (path.startsWith("/public/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Extract client identifier
        String clientId = clientIdentifierService.extractClientId(request);

        // 1. Check if client is blocked
        if (threatScoringService.isBlocked(clientId)) {
            String reason = threatScoringService.getBlockReason(clientId);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(String.format(
                "{\"error\":\"Access denied\",\"reason\":\"%s\",\"clientId\":\"%s\"}", 
                reason, clientId
            ));
            eventPublisher.publishBlockEvent(clientId, 
                threatScoringService.getThreatScore(clientId), reason);
            return;
        }

        // 2. Check for honeypot access
        if (threatScoringService.isHoneypot(path)) {
            threatScoringService.addThreatScore(clientId, 100, "Honeypot accessed: " + path);
            eventPublisher.publishHoneypotEvent(clientId, path);
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.getWriter().write("{\"error\":\"Not found\"}");
            return;
        }

        // 3. Rate limiting check
        if (rateLimitService.isRateLimited(clientId, path, method)) {
            threatScoringService.addThreatScore(clientId, 10, "Rate limit exceeded");
            eventPublisher.publishRateLimitEvent(clientId, path);
            response.setStatus(429); // Too Many Requests
            response.setContentType("application/json");
            response.getWriter().write(String.format(
                "{\"error\":\"Rate limit exceeded\",\"clientId\":\"%s\"}", clientId
            ));
            return;
        }

        // Allow request to proceed
        filterChain.doFilter(request, response);

        // 4. Post-processing: analyze response
        int statusCode = response.getStatus();
        threatScoringService.analyzeResponse(clientId, path, method, statusCode);

        // Publish threat score update if significant
        int currentScore = threatScoringService.getThreatScore(clientId);
        if (currentScore > 20) {
            eventPublisher.publishThreatScoreUpdate(clientId, currentScore, 
                "Response analysis: " + statusCode);
        }
    }
}
