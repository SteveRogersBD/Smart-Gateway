#!/bin/bash

echo "=== Security Gateway Test Suite ==="
echo ""

BASE_URL="http://localhost:8080"

echo "1. Testing Rate Limiting..."
echo "Sending 10 rapid requests..."
for i in {1..10}; do
  curl -s -o /dev/null -w "Request $i: %{http_code}\n" $BASE_URL/user
done
echo ""

echo "2. Testing Failed Login (Threat Scoring)..."
for i in {1..3}; do
  curl -s -X POST $BASE_URL/public/auth/login \
    -H "Content-Type: application/json" \
    -d '{"email":"fake@test.com","password":"wrong"}' \
    -w "\nStatus: %{http_code}\n"
done
echo ""

echo "3. Testing Honeypot..."
curl -s $BASE_URL/admin -w "\nStatus: %{http_code}\n"
echo ""

echo "4. Checking Threat Score..."
curl -s $BASE_URL/security/threat-score/ip:127.0.0.1 | python -m json.tool
echo ""

echo "5. Viewing Blocklist..."
curl -s $BASE_URL/security/blocklist | python -m json.tool
echo ""

echo "6. Getting Statistics..."
curl -s $BASE_URL/security/stats | python -m json.tool
echo ""

echo "=== Test Complete ==="
