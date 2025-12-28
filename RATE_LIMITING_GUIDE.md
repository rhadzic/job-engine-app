# 🚦 Rate Limiting - Objašnjenje i Demo

## 🎯 Što je Rate Limiting?

**Rate limiting** = Ograničavanje broja zahtjeva (requests) koje API prihvata u određenom vremenskom periodu.

### **Zašto je potreban?**

1. **Zaštita servera** - Sprječava preopterećenje
2. **Fer korištenje** - Niko ne može monopolizovati resurse
3. **DDoS zaštita** - Blokira maliciozne napade
4. **Troškovi** - Kontrola API poziva prema vanjskim servisima

---

## 📊 Tvoja Implementacija

### **Limit:**
```
100 zahtjeva / minut (po IP adresi)
```

### **Algoritam:**
**Sliding Window** - Prati broj zahtjeva u posljednjih 60 sekundi

### **Response kada prekoračiš:**
```http
HTTP/1.1 429 Too Many Requests
Retry-After: 45
Content-Type: application/json

{
  "status": "rate_limited",
  "message": "Rate limit exceeded. Retry after 45 seconds",
  "eventId": "evt_123"
}
```

---

## 🏗️ Kako Radi u Kodu?

### **1. RateLimiter.java (Core Logic)**

```java
// In-memory tracking per IP
private final ConcurrentHashMap<String, RequestWindow> requestWindows;

public RateLimitResult checkLimit(String clientIp) {
    RequestWindow window = requestWindows.get(clientIp);
    
    // Reset window if expired (after 60 seconds)
    if (now.isAfter(window.windowStart.plus(WINDOW_DURATION))) {
        window.reset(now);
    }
    
    int currentCount = window.requestCount.get();
    
    if (currentCount >= MAX_REQUESTS_PER_MINUTE) {
        // BLOCK - return 429
        return new RateLimitResult(false, retryAfterSeconds);
    }
    
    // ALLOW - increment counter
    window.requestCount.incrementAndGet();
    return new RateLimitResult(true, 0);
}
```

**Struktura podataka:**
```
requestWindows = {
    "127.0.0.1": RequestWindow {
        windowStart: 2025-12-27T15:30:00Z,
        requestCount: 95  // ← Brojač
    },
    "192.168.1.100": RequestWindow {
        windowStart: 2025-12-27T15:29:00Z,
        requestCount: 120  // ← Prekoračio limit!
    }
}
```

---

### **2. WebhookController.java (Integration)**

```java
@PostMapping("/webhooks/clickup")
public ResponseEntity<WebhookEventResponse> handleClickUpWebhook(...) {
    
    // 0. FIRST CHECK - Rate limiting
    String clientIp = getClientIp(request);
    RateLimitResult result = rateLimiter.checkLimit(clientIp);
    
    if (!result.allowed()) {
        // RETURN 429 with Retry-After header
        return ResponseEntity.status(429)
            .header("Retry-After", String.valueOf(result.retryAfterSeconds()))
            .body(WebhookEventResponse.rateLimited(...));
    }
    
    // 1. Continue with signature validation
    // 2. Store event
    // ...
}
```

**Flow:**
```
Request → Rate Limiter → Signature Validator → Store Event → Return 200
            ↓ (if > 100/min)
          Return 429
```

---

## 🧪 Test Scenario u Dashboard-u

### **Kako Testirati:**

1. **Otvori Dashboard:**
   ```
   http://localhost:8080
   ```

2. **Klikni "🚦 Test Rate Limit (105 requests)"**

3. **Što se dešava:**
   ```
   Šalje 105 webhook-ova brzo (bez delay-a)
   
   Request 1-100:  ✅ 200 OK (Accepted)
   Request 101:    ❌ 429 Too Many Requests (Rejected)
   Request 102:    ❌ 429 Too Many Requests (Rejected)
   Request 103:    ❌ 429 Too Many Requests (Rejected)
   Request 104:    ❌ 429 Too Many Requests (Rejected)
   Request 105:    ❌ 429 Too Many Requests (Rejected)
   
   Total: 100 accepted, 5 rejected
   ```

4. **Dashboard Prikazuje:**
   - **Progress Bar** → 0% → 100%
   - **✅ Accepted:** 100
   - **❌ Rejected (429):** 5
   - **First 429 Response:** Request #101, Retry-After: 60 seconds

5. **Activity Log:**
   ```
   [15:30:00] Rate limit test started: sending 105 requests...
   [15:30:02] Rate limit test: 100 accepted, 5 rejected (429)
   ```

---

## 📈 Real-World Scenario

### **Problem:**
ClickUp šalje burst webhook-ova kada korisnik promijeni 50 taskova odjednom.

### **Bez Rate Limiting:**
```
50 webhook-ova → Svi poslani istovremeno
→ Database overload
→ Worker thread pool exhausted
→ Out of Memory Error
→ 💥 Server crashes
```

### **Sa Rate Limiting:**
```
50 webhook-ova poslanih brzo:
  - First 100 → ✅ Accepted (saved to raw_events)
  - Remaining 50 → ❌ 429 Too Many Requests
  
ClickUp dobija 429 sa Retry-After: 45 seconds
→ ClickUp čeka 45 sekundi
→ Ponovo šalje preostalih 50
→ ✅ Svi webhook-ovi procesuirani sigurno
```

---

## 🔄 Retry Strategy (ClickUp strana)

ClickUp (ili bilo koji webhook provider) implementira **exponential backoff**:

```python
# ClickUp webhook sender (pseudo-code)
def send_webhook(url, payload):
    max_retries = 5
    retry_count = 0
    
    while retry_count < max_retries:
        response = http.post(url, payload)
        
        if response.status == 200:
            return "success"
        
        elif response.status == 429:
            # Rate limited - wait and retry
            retry_after = int(response.headers['Retry-After'])
            time.sleep(retry_after)
            retry_count += 1
        
        elif response.status == 500:
            # Server error - retry with exponential backoff
            time.sleep(2 ** retry_count)  # 1s, 2s, 4s, 8s, 16s
            retry_count += 1
        
        else:
            # 4xx errors - don't retry (invalid request)
            return "failed"
    
    return "max_retries_exceeded"
```

---

## 🎬 Demo za Interview

### **"How do you handle rate limiting?"**

```
Interviewer: "What if ClickUp sends 1000 webhooks in one second?"

You: "Let me show you our rate limiter..."

1. "We have a 100 requests/minute limit per IP"
   → Point to RateLimiter.java code

2. "I'll demonstrate by sending 105 requests rapidly..."
   → Click "Test Rate Limit" button
   → Progress bar fills up
   → Shows: 100 accepted ✅, 5 rejected ❌

3. "Notice the 429 response with Retry-After header..."
   → Show result: "First 429 at request #101, Retry-After: 60 seconds"
   → "This tells ClickUp when to retry"

4. "The rate limiter is per-IP, in-memory..."
   → "In production, we'd use Redis for distributed rate limiting"
   → "This allows horizontal scaling across multiple instances"

5. "Backend logs show the rejections..."
   → Show console: "🚫 Rate limit exceeded: ip=127.0.0.1"
```

---

## 🛠️ Production Improvements

### **Current (MVP):**
- ✅ In-memory rate limiter
- ✅ Per-IP tracking
- ✅ 100 requests/minute
- ✅ Sliding window
- ✅ Retry-After header

### **Production Enhancements:**

#### **1. Redis-backed Rate Limiting**
```java
// Distributed rate limiter
@Component
public class RedisRateLimiter {
    @Autowired
    private RedisTemplate<String, String> redis;
    
    public boolean checkLimit(String key) {
        String redisKey = "rate_limit:" + key;
        Long count = redis.opsForValue().increment(redisKey);
        
        if (count == 1) {
            redis.expire(redisKey, 60, TimeUnit.SECONDS);
        }
        
        return count <= 100;
    }
}
```

**Benefits:**
- Shared across multiple app instances
- Survives restarts
- Scalable

---

#### **2. Per-Workspace Rate Limiting**
```java
// Instead of per-IP, use workspace_id
String key = webhookRequest.getWorkspaceId();
RateLimitResult result = rateLimiter.checkLimit(key);
```

**Why:**
- Fairer for multi-tenant apps
- Prevents single tenant abuse
- Different limits per tier (free vs paid)

---

#### **3. Tiered Rate Limits**
```java
public class TieredRateLimiter {
    private static final Map<String, Integer> TIER_LIMITS = Map.of(
        "free", 100,      // 100 req/min
        "pro", 500,       // 500 req/min
        "enterprise", 2000 // 2000 req/min
    );
    
    public int getLimitForWorkspace(String workspaceId) {
        String tier = getTier(workspaceId);
        return TIER_LIMITS.get(tier);
    }
}
```

---

#### **4. API Gateway Rate Limiting**
```yaml
# nginx.conf or Kong API Gateway
limit_req_zone $binary_remote_addr zone=webhook_limit:10m rate=100r/m;

location /webhooks/clickup {
    limit_req zone=webhook_limit burst=10 nodelay;
    proxy_pass http://backend;
}
```

**Benefits:**
- Offload rate limiting to gateway
- Protects backend from even receiving requests
- Better performance

---

## 📊 Monitoring & Alerts

### **Metrics to Track:**
```
rate_limit_rejections_total{ip}
rate_limit_current_count{ip}
rate_limit_window_resets_total
```

### **Grafana Dashboard:**
```
Panel 1: Rate Limit Rejections per Minute
Panel 2: Top 10 IPs by Request Count
Panel 3: Average Retry-After seconds
```

### **Alerts:**
```
Alert: High Rate Limit Rejections
IF rate_limit_rejections > 100 FOR 5 minutes
THEN Slack #alerts
→ "Possible DDoS attack or legitimate traffic spike"
```

---

## ✅ Key Takeaways

1. **Rate limiting** = Kontrola broja zahtjeva po vremenu
2. **429 Too Many Requests** = Standard HTTP status za rate limit
3. **Retry-After header** = Govori klijentu kada da ponovo pokuša
4. **In-memory OK za demo** = Redis potreban za production
5. **Per-IP ili per-workspace** = Ovisno o use case-u
6. **Always log rejections** = Za monitoring i debug

---

## 🎊 Summary

**Tvoj sistem:**
- ✅ Rate limiting implementiran (100 req/min)
- ✅ Per-IP tracking
- ✅ 429 response with Retry-After
- ✅ Visual demo u dashboard-u
- ✅ Production-ready thinking

**Refresh dashboard i testiraj:**
```
http://localhost:8080
→ Klikni "🚦 Test Rate Limit"
→ Vidi 100 accepted, 5 rejected
```

🚀 **Perfect interview demo!**

