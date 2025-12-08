# Security Gateway Architecture

## System Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client Request                          │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                    SecurityGatewayFilter                        │
│                         (Order 1)                               │
└─────────────────────────────┬───────────────────────────────────┘
                              │
                              ▼
                    ┌─────────────────┐
                    │ Extract ClientId│
                    │ (JWT/API/IP)    │
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │ Check Blocklist │◄──────┐
                    │    (Redis)      │       │
                    └────────┬────────┘       │
                             │                │
                    ┌────────▼────────┐       │
                    │   Blocked?      │       │
                    └────────┬────────┘       │
                             │                │
                    Yes ◄────┴────► No        │
                     │              │         │
                     ▼              ▼         │
              ┌──────────┐   ┌──────────┐    │
              │ Return   │   │  Check   │    │
              │   403    │   │ Honeypot │    │
              └──────────┘   └─────┬────┘    │
                                   │         │
                          ┌────────▼────────┐│
                          │   Honeypot?     ││
                          └────────┬────────┘│
                                   │         │
                          Yes ◄────┴────► No │
                           │              │  │
                           ▼              ▼  │
                    ┌──────────┐   ┌──────────┐
                    │ +100 pts │   │  Check   │
                    │  Block   │   │RateLimit │
                    │Return 404│   └─────┬────┘
                    └──────────┘         │
                                         │
                                ┌────────▼────────┐
                                │  Rate Limited?  │
                                └────────┬────────┘
                                         │
                                Yes ◄────┴────► No
                                 │              │
                                 ▼              ▼
                          ┌──────────┐   ┌──────────┐
                          │ +10 pts  │   │  Allow   │
                          │Return 429│   │ Request  │
                          └──────────┘   └─────┬────┘
                                               │
                                               ▼
                                        ┌──────────┐
                                        │JWTFilter │
                                        └─────┬────┘
                                              │
                                              ▼
                                        ┌──────────┐
                                        │Controller│
                                        └─────┬────┘
                                              │
                                              ▼
                                        ┌──────────┐
                                        │ Response │
                                        └─────┬────┘
                                              │
                                              ▼
                                    ┌──────────────────┐
                                    │ Analyze Response │
                                    │  (Status Code)   │
                                    └────────┬─────────┘
                                             │
                                             ▼
                                    ┌──────────────────┐
                                    │ Update Threat    │
                                    │     Score        │
                                    └────────┬─────────┘
                                             │
                                             ▼
                                    ┌──────────────────┐
                                    │ Publish Event    │
                                    │  to RabbitMQ     │
                                    └────────┬─────────┘
                                             │
                                             ▼
                                    ┌──────────────────┐
                                    │ Return Response  │
                                    │   to Client      │
                                    └──────────────────┘
```

## Component Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Gateway Service                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                    Security Layer                        │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │                                                          │  │
│  │  ┌────────────────┐  ┌────────────────┐  ┌───────────┐ │  │
│  │  │SecurityGateway │  │ClientIdentifier│  │RateLimit  │ │  │
│  │  │    Filter      │  │    Service     │  │  Service  │ │  │
│  │  └────────────────┘  └────────────────┘  └───────────┘ │  │
│  │                                                          │  │
│  │  ┌────────────────┐  ┌────────────────┐  ┌───────────┐ │  │
│  │  │ ThreatScoring  │  │SecurityEvent   │  │  Admin    │ │  │
│  │  │    Service     │  │   Publisher    │  │Controller │ │  │
│  │  └────────────────┘  └────────────────┘  └───────────┘ │  │
│  │                                                          │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                    Existing Layer                        │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │                                                          │  │
│  │  ┌────────────────┐  ┌────────────────┐  ┌───────────┐ │  │
│  │  │   JWTFilter    │  │   JWTUtil      │  │Controllers│ │  │
│  │  └────────────────┘  └────────────────┘  └───────────┘ │  │
│  │                                                          │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                             │
                             │
        ┌────────────────────┼────────────────────┐
        │                    │                    │
        ▼                    ▼                    ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│     Redis     │    │   RabbitMQ    │    │  Microservices│
├───────────────┤    ├───────────────┤    ├───────────────┤
│               │    │               │    │               │
│ • Rate limits │    │ • Events      │    │ • UserService │
│ • Threat score│    │ • Analytics   │    │ • PostService │
│ • Blocklist   │    │ • Alerts      │    │ • CommentSvc  │
│ • Counters    │    │               │    │ • AuthService │
│               │    │               │    │               │
└───────────────┘    └───────────────┘    └───────────────┘
```

## Data Flow

### 1. Rate Limiting Flow
```
Request → Extract ClientId → Redis Key: "ratelimit:{clientId}:{minute}"
                           → Increment counter
                           → Check if > limit
                           → If yes: 429 + add threat score
                           → If no: Allow
```

### 2. Threat Scoring Flow
```
Bad Action → Calculate Points → Redis Key: "threat:score:{clientId}"
                              → Increment score
                              → Check if >= 50
                              → If yes: Block (Redis: "threat:blocked:{clientId}")
                              → Publish event to RabbitMQ
```

### 3. Honeypot Flow
```
Request → Check path against honeypot list
        → If match: +100 points
                 → Block immediately
                 → Return 404
                 → Publish HONEYPOT_HIT event
```

### 4. Event Publishing Flow
```
Security Action → Create SecurityEvent object
                → Serialize to JSON
                → Publish to "security.events" exchange
                → Fanout to "security.analytics" queue
                → Consumer processes (logs/DB)
```

## Redis Data Structure

```
Key Pattern                          Value           TTL
─────────────────────────────────────────────────────────────
ratelimit:{clientId}:{minute}        counter         1 min
threat:score:{clientId}              score           1 hour
threat:blocked:{clientId}            reason          30 min
spam:write:{clientId}:{minute}       counter         1 min
```

## RabbitMQ Structure

```
Exchange: security.events (Fanout)
    │
    └──► Queue: security.analytics
              │
              └──► Consumer: SecurityEventConsumer
                        │
                        └──► Logs / Database
```

## Scoring Matrix

```
┌──────────────────────┬────────┬──────────────────────┐
│ Action               │ Points │ Threshold            │
├──────────────────────┼────────┼──────────────────────┤
│ Honeypot hit         │  +100  │ Instant block        │
│ Failed login         │  +20   │ 3 attempts = block   │
│ POST/DELETE spam     │  +15   │ 4 violations = block │
│ Rate limit exceeded  │  +10   │ 5 violations = block │
│ 5xx error            │  +10   │ 5 errors = block     │
│ 4xx error            │  +5    │ 10 errors = block    │
└──────────────────────┴────────┴──────────────────────┘

Block Threshold: 50 points
Block Duration: 30 minutes
Score Decay: 1 hour TTL
```

## Client Identification Logic

```
┌─────────────────────────────────────────────────┐
│              Extract ClientId                   │
├─────────────────────────────────────────────────┤
│                                                 │
│  1. Check Authorization header                  │
│     ├─ Valid JWT? → "jwt:{username}"           │
│     └─ Invalid? → Continue                      │
│                                                 │
│  2. Check X-API-Key header                      │
│     ├─ Present? → "api:{key}"                  │
│     └─ Missing? → Continue                      │
│                                                 │
│  3. Extract IP address                          │
│     ├─ Check X-Forwarded-For                   │
│     ├─ Check X-Real-IP                         │
│     └─ Fallback to RemoteAddr                  │
│     → "ip:{address}"                           │
│                                                 │
└─────────────────────────────────────────────────┘
```

## Filter Execution Order

```
Order 1: SecurityGatewayFilter
         ├─ Blocklist check
         ├─ Honeypot check
         ├─ Rate limit check
         └─ Allow/Deny decision

Order 2: JWTFilter (existing)
         ├─ JWT validation
         ├─ User authentication
         └─ Set SecurityContext

Order 3: Spring Security Filter Chain
         └─ Authorization checks

Order 4: Controller
         └─ Business logic
```

## Performance Characteristics

```
┌──────────────────────┬─────────────────────────────┐
│ Operation            │ Latency                     │
├──────────────────────┼─────────────────────────────┤
│ Redis lookup         │ ~1ms (localhost)            │
│ Rate limit check     │ ~2ms (1 Redis op)           │
│ Threat score check   │ ~2ms (1 Redis op)           │
│ Blocklist check      │ ~1ms (1 Redis op)           │
│ Event publish        │ ~1ms (async, non-blocking)  │
│ Total overhead       │ ~5-7ms per request          │
└──────────────────────┴─────────────────────────────┘

Throughput: Limited by Redis (~10,000 req/sec)
Memory: Minimal (all state in Redis)
Scalability: Horizontal (stateless Gateway)
```

## Deployment Architecture

```
┌─────────────────────────────────────────────────────────┐
│                      Load Balancer                      │
└────────────────────────┬────────────────────────────────┘
                         │
         ┌───────────────┼───────────────┐
         │               │               │
         ▼               ▼               ▼
    ┌────────┐      ┌────────┐      ┌────────┐
    │Gateway │      │Gateway │      │Gateway │
    │   1    │      │   2    │      │   3    │
    └───┬────┘      └───┬────┘      └───┬────┘
        │               │               │
        └───────────────┼───────────────┘
                        │
        ┌───────────────┼───────────────┐
        │               │               │
        ▼               ▼               ▼
    ┌────────┐      ┌────────┐      ┌────────┐
    │ Redis  │      │RabbitMQ│      │Services│
    │Cluster │      │Cluster │      │        │
    └────────┘      └────────┘      └────────┘
```

## Security Event Types

```
CLIENT_BLOCKED
├─ clientId
├─ threatScore
├─ reason
└─ timestamp

RATE_LIMIT_EXCEEDED
├─ clientId
├─ path
├─ currentCount
└─ timestamp

HONEYPOT_HIT
├─ clientId
├─ path
├─ action: "BLOCKED"
└─ timestamp

THREAT_SCORE_UPDATED
├─ clientId
├─ newScore
├─ reason
└─ timestamp
```

## Configuration Hierarchy

```
application.properties
├─ Redis connection
│  ├─ host
│  ├─ port
│  └─ timeout
│
├─ RabbitMQ connection
│  ├─ host
│  ├─ port
│  ├─ username
│  └─ password
│
└─ Security settings
   ├─ threat.block-threshold
   ├─ threat.block-duration-minutes
   ├─ ratelimit.default-per-minute
   ├─ ratelimit.auth-per-minute
   └─ ratelimit.write-per-minute
```

---

This architecture provides:
- **Real-time protection** with minimal latency
- **Scalability** through Redis and stateless design
- **Observability** via RabbitMQ events
- **Flexibility** through configuration
- **Resilience** with TTL-based auto-recovery
