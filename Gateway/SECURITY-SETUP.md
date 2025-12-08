# Security Gateway Setup Guide

## Prerequisites

You need Redis and RabbitMQ running on localhost:

### 1. Install and Start Redis (Windows)

**Option A: Using Chocolatey**
```bash
choco install redis-64
redis-server
```

**Option B: Using Docker**
```bash
docker run -d -p 6379:6379 --name redis redis:latest
```

**Option C: Download from GitHub**
- Download from: https://github.com/microsoftarchive/redis/releases
- Extract and run `redis-server.exe`

### 2. Install and Start RabbitMQ (Windows)

**Option A: Using Chocolatey**
```bash
choco install rabbitmq
# RabbitMQ starts automatically as a service
```

**Option B: Using Docker**
```bash
docker run -d -p 5672:5672 -p 15672:15672 --name rabbitmq rabbitmq:3-management
```

**Option C: Download Installer**
- Install Erlang first: https://www.erlang.org/downloads
- Install RabbitMQ: https://www.rabbitmq.com/install-windows.html
- Start service: `rabbitmq-server`

### 3. Verify Services

**Redis:**
```bash
redis-cli ping
# Should return: PONG
```

**RabbitMQ:**
- Open browser: http://localhost:15672
- Login: guest/guest

## Build and Run

```bash
cd Gateway
mvnw clean install
mvnw spring-boot:run
```

## Features Implemented

### 1. Rate Limiting
- **Auth endpoints** (/auth/*, /login): 5 requests/minute
- **Write operations** (POST/PUT/DELETE): 20 requests/minute
- **Read operations** (GET): 60 requests/minute

### 2. Threat Scoring
- Failed login (401 on auth): +20 points
- Client errors (4xx): +5 points
- Server errors (5xx): +10 points
- POST/DELETE spam (>10/min): +15 points
- Honeypot access: +100 points (instant block)
- **Block threshold: 50 points**
- **Block duration: 30 minutes**

### 3. Honeypot Endpoints
These paths trigger instant blocking:
- `/admin`
- `/.env`
- `/wp-admin`
- `/phpmyadmin`
- `/api/internal`
- `/.git`
- `/config`
- `/backup`

### 4. Client Identification
Priority order:
1. JWT username (if valid token)
2. X-API-Key header
3. IP address (with X-Forwarded-For support)

### 5. Event Publishing
All security events published to RabbitMQ exchange: `security.events`

Event types:
- `CLIENT_BLOCKED`
- `RATE_LIMIT_EXCEEDED`
- `HONEYPOT_HIT`
- `THREAT_SCORE_UPDATED`

## Admin API Endpoints

All endpoints are accessible at `/security/*` (no auth required for testing):

### Get Threat Score
```bash
GET /security/threat-score/{clientId}
```

### View Blocklist
```bash
GET /security/blocklist
```

### Unblock Client
```bash
DELETE /security/blocklist/{clientId}
```

### Get Statistics
```bash
GET /security/stats
```

### Test Honeypot
```bash
POST /security/test-honeypot?path=/admin
```

## Testing

### 1. Test Rate Limiting
```bash
# Hit endpoint 10 times rapidly
for i in {1..10}; do curl http://localhost:8080/user; done
```

### 2. Test Failed Login Detection
```bash
# Trigger failed logins
curl -X POST http://localhost:8080/public/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"fake@test.com","password":"wrong"}'
```

### 3. Test Honeypot
```bash
curl http://localhost:8080/admin
# Should return 404 and block client
```

### 4. Check Your Threat Score
```bash
curl http://localhost:8080/security/threat-score/ip:127.0.0.1
```

### 5. View All Blocked Clients
```bash
curl http://localhost:8080/security/blocklist
```

### 6. Monitor RabbitMQ Events
- Open: http://localhost:15672
- Go to Queues → `security.analytics`
- Click "Get Messages" to see events

## Configuration

Edit `application.properties` to customize:

```properties
# Threat scoring
security.threat.block-threshold=50
security.threat.block-duration-minutes=30

# Rate limits
security.ratelimit.default-per-minute=60
security.ratelimit.auth-per-minute=5
security.ratelimit.write-per-minute=20
```

## Architecture

```
Request → SecurityGatewayFilter → [Checks] → JWTFilter → Controller
                ↓
         [Redis: scores, blocks, rate limits]
                ↓
         [RabbitMQ: security events]
```

## Troubleshooting

**Redis connection failed:**
- Check Redis is running: `redis-cli ping`
- Verify port 6379 is not blocked

**RabbitMQ connection failed:**
- Check RabbitMQ is running: http://localhost:15672
- Verify port 5672 is not blocked

**Filter not working:**
- Check filter order (SecurityGatewayFilter should be @Order(1))
- Verify path is not in `/public/**` (those are skipped)

## Next Steps

1. **Analytics Consumer**: Create separate service to consume `security.analytics` queue and store in DB
2. **Anomaly Detection**: Add ML-based pattern detection
3. **Dashboard**: Build UI for monitoring
4. **Alerting**: Add email/Slack notifications for critical events
5. **API Key Management**: Build API key generation/validation system
