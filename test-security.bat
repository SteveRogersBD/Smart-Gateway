@echo off
echo === Security Gateway Test Suite ===
echo.

set BASE_URL=http://localhost:8080

echo 1. Testing Rate Limiting...
echo Sending 10 rapid requests...
for /L %%i in (1,1,10) do (
  curl -s -o nul -w "Request %%i: %%{http_code}\n" %BASE_URL%/user
)
echo.

echo 2. Testing Failed Login (Threat Scoring)...
for /L %%i in (1,1,3) do (
  curl -s -X POST %BASE_URL%/public/auth/login -H "Content-Type: application/json" -d "{\"email\":\"fake@test.com\",\"password\":\"wrong\"}"
  echo.
)
echo.

echo 3. Testing Honeypot...
curl -s %BASE_URL%/admin
echo.

echo 4. Checking Threat Score...
curl -s %BASE_URL%/security/threat-score/ip:127.0.0.1
echo.

echo 5. Viewing Blocklist...
curl -s %BASE_URL%/security/blocklist
echo.

echo 6. Getting Statistics...
curl -s %BASE_URL%/security/stats
echo.

echo === Test Complete ===
pause
