# Security Gateway - Quick Start (5 Minutes)

## Step 1: Start Redis (Choose One)

**Docker (Easiest):**
```bash
docker run -d -p 6379:6379 --name redis redis:latest
```

**Windows (Chocolatey):**
```bash
choco install redis-64
redis-server
```

**Verify:**
```bash
redis-cli ping
# Should return: PONG
```

---

## Step 2: Start RabbitMQ (Choose One)

**Docker (Easiest):**
```bash
docker run -d -p 5672:5672 -p 15672:15672 --name rabbitmq rabbitmq:3-management
```

**Windows (Chocolatey):**
```bash
choco install rabbitmq
# Starts automatically
```

**Verify:**
- Open: http://localhost:15672
- Login: guest/guest

---

## Step 3: Start Gateway

```bash
cd Gateway
mvnw spring-boot:run
```

Wait for: `Started GatewayApplication`

---

## Step 4: Test It!

### Test 1: Rate Limiting
```bash
# Windows
for /L %i in (1,1,10) do @curl http://localhost:8080/user

# Linux/Mac
for i in {1..10}; do curl http://localhost:8080/user; done
```
**Expected:** After 5-6 requests, you'll get `429 Too Many Requests`

### Test 2: Honeypot Trap
```bash
curl http://localhost:8080/admin
```
**Expected:** `404 Not Found` + you're now blocked!

### Test 3: Check Your Status
```bash
curl http://localhost:8080/security/threat-score/ip:127.0.0.1
```
**Expected:**
```json
{
  "clientId": "ip:127.0.0.1",
  "threatScore": 100,
  "blocked": true,
  "blockReason": "Honeypot accessed: /admin"
}
```

### Test 4: View All Blocked Clients
```bash
curl http://localhost:8080/security/blocklist
```

### Test 5: Unblock Yourself
```bash
curl -X DELETE http://localhost:8080/security/blocklist/ip:127.0.0.1
```

---

## What Just Happened?

✅ **Rate Limiting**: Redis tracks requests per client per minute
✅ **Threat Scoring**: Each bad action adds points
✅ **Auto-Blocking**: Hit 50 points = 30-minute block
✅ **Honeypots**: Fake endpoints trap attackers
✅ **Event Streaming**: All events go to RabbitMQ

---

## View Events in RabbitMQ

1. Open: http://localhost:15672
2. Login: guest/guest
3. Go to **Queues** → `security.analytics`
4. Click **Get Messages**
5. See all security events!

---

## Scoring Rules

| Action | Points | Notes |
|--------|--------|-------|
| Failed login | +20 | 401 on /auth/* |
| Honeypot hit | +100 | Instant block |
| Rate limit exceeded | +10 | Per violation |
| 4xx error | +5 | Client errors |
| 5xx error | +10 | Server errors |
| POST/DELETE spam | +15 | >10/min |

**Block at:** 50 points  
**Block duration:** 30 minutes  
**Score decay:** 1 hour TTL

---

## Honeypot Paths (Instant Block)

- `/admin`
- `/.env`
- `/wp-admin`
- `/phpmyadmin`
- `/api/internal`
- `/.git`
- `/config`
- `/backup`

---

## Troubleshooting

**"Connection refused" for Redis:**
```bash
# Check if Redis is running
redis-cli ping

# Start Redis
docker start redis
# OR
redis-server
```

**"Connection refused" for RabbitMQ:**
```bash
# Check if RabbitMQ is running
curl http://localhost:15672

# Start RabbitMQ
docker start rabbitmq
# OR
rabbitmq-server
```

**Gateway won't start:**
```bash
# Make sure Redis and RabbitMQ are running first!
# Check logs for specific errors
```

---

## Next Steps

1. **Run the test script:** `test-security.bat` (Windows) or `test-security.sh` (Linux/Mac)
2. **Monitor events:** Watch RabbitMQ queue fill up
3. **Customize:** Edit `application.properties` to adjust thresholds
4. **Build analytics:** Create consumer service for the events queue

---

## Full Documentation

See `Gateway/SECURITY-SETUP.md` for complete details.
