# 🚀 ClickUp Sync Service

**A production-ready webhook ingestion and task synchronization service** built with Spring Boot, PostgreSQL, and Hexagonal Architecture.

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue.svg)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Features](#features)
- [Quick Start](#quick-start)
- [API Endpoints](#api-endpoints)
- [Design Decisions](#design-decisions)
- [Trade-offs](#trade-offs)
- [Demo](#demo)
- [Testing](#testing)

---

## 🎯 Overview

This service ingests ClickUp webhook events and maintains a synchronized, queryable representation of tasks in PostgreSQL. It demonstrates:

- **Idempotent webhook processing** with HMAC-SHA256 validation
- **Background worker** with retry logic and Dead Letter Queue
- **Hexagonal architecture** for clean separation of concerns
- **Production-ready features**: rate limiting, observability, concurrent-safe processing
- **Interactive Web UI** for live demonstration
- **AI-assisted development** with comprehensive verification (see [AI_USAGE.md](AI_USAGE.md))

### Use Case
When ClickUp tasks are created or updated, webhooks are sent to this service. The service:
1. Validates webhook authenticity (HMAC signature)
2. Stores raw events immutably (audit log)
3. Background worker processes events asynchronously
4. Syncs task data to `tasks` table (current state projection)
5. Handles duplicates, out-of-order delivery, and downtime recovery

---

## 🏗️ Architecture

### Hexagonal Architecture (Ports & Adapters)

**Key Principle**: Application core (business logic) is independent of external frameworks, databases, and APIs.

```
┌─────────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│                                         EXTERNAL WORLD (Infrastructure)                                     │
│                                                                                                             │
│  ┌─────────────────────┐         ┌─────────────────────┐         ┌─────────────────────┐                 │
│  │   REST API          │         │   Background Jobs   │         │   External APIs     │                 │
│  │                     │         │                     │         │                     │                 │
│  │ • WebhookController │         │ • EventProcessing   │         │ • MockTask          │                 │
│  │ • BackfillEndpoint  │         │   Worker            │         │   ProviderAdapter   │                 │
│  │ • DashboardAPI      │         │ • @Scheduled        │         │ • (ClickUp API)     │                 │
│  │                     │         │                     │         │                     │                 │
│  │  [INBOUND ADAPTER]  │         │  [INBOUND ADAPTER]  │         │  [OUTBOUND ADAPTER] │                 │
│  └──────────┬──────────┘         └──────────┬──────────┘         └──────────▲──────────┘                 │
│             │                               │                               │                             │
│             │ HTTP Requests                 │ Scheduled Triggers            │ API Calls                   │
│             │                               │                               │                             │
└─────────────┼───────────────────────────────┼───────────────────────────────┼─────────────────────────────┘
              │                               │                               │
              ▼                               ▼                               │
┌─────────────────────────────────────────────────────────────────────────────┼─────────────────────────────┐
│             │                               │                               │                             │
│             │         ╔═══════════════════════════════════════════╗         │                             │
│             │         ║   APPLICATION CORE (Business Logic)      ║         │                             │
│             │         ║   ⭐ FRAMEWORK-INDEPENDENT ⭐            ║         │                             │
│             │         ║                                           ║         │                             │
│             │         ║  ┌─────────────────────────────────────┐ ║         │                             │
│             └────────>║  │    USE CASES (Ports IN)             │ ║         │                             │
│                       ║  │                                      │ ║         │                             │
│                       ║  │  • IngestWebhookUseCase             │ ║         │                             │
│                       ║  │  • SyncTaskUseCase                  │ ║         │                             │
│                       ║  │  • BackfillTasksUseCase             │ ║         │                             │
│                       ║  │                                      │ ║         │                             │
│                       ║  └──────────────┬──────────────────────┘ ║         │                             │
│                       ║                 │                         ║         │                             │
│                       ║                 │ uses                    ║         │                             │
│                       ║                 ▼                         ║         │                             │
│                       ║  ┌─────────────────────────────────────┐ ║         │                             │
│                       ║  │    DOMAIN MODEL (Pure Logic)        │ ║         │                             │
│                       ║  │                                      │ ║         │                             │
│                       ║  │  • Task (isNewer(), updateFrom())   │ ║         │                             │
│                       ║  │  • RawEvent (canRetry())            │ ║         │                             │
│                       ║  │  • Assignee, TaskStatus, Priority   │ ║         │                             │
│                       ║  │                                      │ ║         │                             │
│                       ║  └──────────────┬──────────────────────┘ ║         │                             │
│                       ║                 │                         ║         │                             │
│                       ║                 │ needs                   ║         │                             │
│                       ║                 ▼                         ║         │                             │
│                       ║  ┌─────────────────────────────────────┐ ║         │                             │
│                       ║  │    PORTS OUT (Interfaces)           │ ║─────────┘                             │
│                       ║  │                                      │ ║                                       │
│                       ║  │  • RawEventRepositoryPort           │ ║                                       │
│                       ║  │  • TaskRepositoryPort               │ ║                                       │
│                       ║  │  • TaskProviderPort                 │ ║                                       │
│                       ║  │                                      │ ║                                       │
│                       ║  └─────────────────────────────────────┘ ║                                       │
│                       ║                                           ║                                       │
│                       ╚═══════════════════════════════════════════╝                                       │
│                                        │                                                                   │
│                                        │ Implemented by                                                   │
│                                        ▼                                                                   │
└────────────────────────────────────────┼───────────────────────────────────────────────────────────────────┘
                                         │
┌────────────────────────────────────────┼───────────────────────────────────────────────────────────────────┐
│                                        │                                                                   │
│                     EXTERNAL WORLD (Infrastructure - Persistence)                                         │
│                                        │                                                                   │
│                    ┌───────────────────┴─────────────────────┐                                            │
│                    │                                          │                                            │
│                    ▼                                          ▼                                            │
│         ┌─────────────────────┐                   ┌─────────────────────┐                                 │
│         │ JPA Repositories    │                   │   PostgreSQL DB     │                                 │
│         │                     │                   │                     │                                 │
│         │ • RawEventRepo      │ ───────────────>  │ • raw_events table  │                                 │
│         │   Adapter           │    JDBC/JPA       │ • tasks table       │                                 │
│         │ • TaskRepoAdapter   │                   │                     │                                 │
│         │                     │                   │                     │                                 │
│         │ [OUTBOUND ADAPTER]  │                   │  [EXTERNAL SYSTEM]  │                                 │
│         └─────────────────────┘                   └─────────────────────┘                                 │
│                                                                                                            │
└────────────────────────────────────────────────────────────────────────────────────────────────────────────┘

KEY BENEFITS:
✅ Application core has NO dependencies on Spring, JPA, PostgreSQL, or ClickUp API
✅ Business logic can be tested without databases or HTTP servers
✅ Adapters can be swapped (Mock → Real ClickUp API, PostgreSQL → MongoDB, etc.)
✅ Technology decisions are delayed and reversible
```

### Key Flows

#### 1️⃣ Webhook Ingestion Flow
```
ClickUp → POST /webhooks/clickup
         → Validate HMAC-SHA256 signature
         → Check duplicate (event_id UNIQUE)
         → Store in raw_events table
         → Return 200 OK (or 401/429)
```

#### 2️⃣ Background Processing Flow
```
@Scheduled Worker (every 5 sec)
  → SELECT * FROM raw_events WHERE processed_at IS NULL
     FOR UPDATE SKIP LOCKED
  → Fetch task from ClickUp API (mocked)
  → Compare occurred_at (handle out-of-order)
  → Upsert to tasks table (optimistic locking)
  → Mark event as processed
  → Retry on failure (max 3 attempts) → DLQ
```

#### 3️⃣ Backfill Flow
```
POST /admin/backfill
  → Create webhook events for:
     - 5 new tasks (simulates missed creates)
     - All existing tasks (simulates missed updates)
  → Worker processes them normally
  → Tasks get synced
```

---

## ✨ Features

### Core Functionality
- ✅ **Idempotent Webhook Ingestion** - Duplicate events safely ignored
- ✅ **HMAC-SHA256 Signature Validation** - Ensures webhook authenticity
- ✅ **Background Worker** - Asynchronous event processing
- ✅ **Out-of-Order Handling** - Compares `occurred_at` timestamps
- ✅ **Retry Mechanism** - Max 3 attempts with exponential backoff
- ✅ **Dead Letter Queue** - Failed events flagged for manual review

### Operational Features
- ✅ **Rate Limiting** - 100 requests/min per IP (Bucket4j)
- ✅ **Backfill Endpoint** - Recover from downtime
- ✅ **Health Checks** - Custom worker health indicator
- ✅ **Metrics** - Pending events, sync stats
- ✅ **Structured Logging** - Emoji indicators for easy scanning

### Data Integrity
- ✅ **UNIQUE Constraints** - `event_id`, `clickup_task_id`
- ✅ **Optimistic Locking** - `version` field prevents concurrent updates
- ✅ **Soft Deletes** - `is_deleted` flag preserves history
- ✅ **JSONB Storage** - Flexible payload storage
- ✅ **Indexes** - Optimized for common queries

---

## 🚀 Quick Start

### Prerequisites
- **Java 17+** - [Download](https://adoptium.net/)
- **Maven 3.8+** - [Download](https://maven.apache.org/download.cgi)
- **Podman or Docker** - For PostgreSQL


### 1. Start PostgreSQL
```bash
# Using Podman (Windows/Linux/Mac)
./start-db.sh

# Or using Docker
docker-compose up -d postgres
```

**Connection Details:**
- Host: `localhost`
- Port: `5432`
- Database: `clickup_sync`
- User: `postgres`
- Password: `postgres`

### 2. Build & Run
```bash
# Clean build
mvn clean install

# Run application
mvn spring-boot:run

```

### 3. Open Dashboard
```
http://localhost:8080
```

### 4. Verify Setup
```bash
# Check health
curl http://localhost:8080/actuator/health

# Expected response:
{"status":"UP","components":{"db":{"status":"UP"},"workerHealthIndicator":{"status":"UP"}}}
```

---

## 📡 API Endpoints

### Webhook Endpoint
```http
POST /webhooks/clickup
Content-Type: application/json
X-ClickUp-Signature: sha256=<hmac>
X-ClickUp-Event-Id: evt_123
X-ClickUp-Event-Type: taskCreated

{
  "event_id": "evt_123",
  "event_type": "taskCreated",
  "task_id": "tsk_456",
  "workspace_id": "wk_789",
  "occurred_at": "2025-12-27T10:30:00Z",
  "task": { ... }
}
```

**Responses:**
- `200 OK` - Event accepted
- `200 OK` (duplicate) - Event already processed
- `401 Unauthorized` - Invalid signature
- `429 Too Many Requests` - Rate limit exceeded

### Admin Endpoints
```http
# Trigger backfill
POST /admin/backfill?workspaceId=wk_123&hoursBack=24&limit=50

# Response:
{
  "status": "completed",
  "syncedCount": 8,
  "message": "Created 5 new tasks + updated 3 existing"
}
```

### Monitoring Endpoints
```http
# Health check
GET /actuator/health

# Sync statistics
GET /actuator/sync-stats

# API endpoints for dashboard
GET /api/events?limit=100
GET /api/tasks?limit=100
GET /api/summary
```

---

## 🧠 Design Decisions

### 1. Why Hexagonal Architecture?
**Decision**: Use ports & adapters pattern

**Reasoning**:
- **Testability** - Easy to mock external dependencies
- **Flexibility** - Swap ClickUp API adapter without touching business logic
- **Domain-centric** - Business rules in pure domain layer
- **Clear boundaries** - Adapters isolated from core logic


---

### 2. Why JSONB for Payload Storage?
**Decision**: Store webhook payload as JSONB column

**Reasoning**:
- **Flexibility** - ClickUp API may add fields without schema changes
- **Audit trail** - Complete raw payload preserved
- **Debugging** - Can inspect exact payload received
- **Queryable** - PostgreSQL JSONB supports indexing and queries


---

### 3. Why FOR UPDATE SKIP LOCKED?
**Decision**: Use PostgreSQL row-level locking for concurrent workers

**Reasoning**:
- **Concurrent-safe** - Multiple worker instances won't process same event
- **No blocking** - SKIP LOCKED prevents workers from waiting
- **Horizontal scalability** - Can run multiple instances safely
- **No external coordinator** - Leverage database capabilities


---

### 4. Why Optimistic Locking (version field)?
**Decision**: Use `@Version` annotation on Task entity

**Reasoning**:
- **Concurrent updates** - Prevents lost updates from simultaneous processing
- **Out-of-order handling** - Combined with `occurred_at` comparison
- **Performance** - No pessimistic locks needed
- **JPA standard** - Built-in support


---

### 5. Why Separate raw_events and tasks Tables?
**Decision**: Immutable audit log + mutable current state

**Reasoning**:
- **Audit compliance** - Every event preserved forever
- **Event sourcing lite** - Can replay events if needed
- **Query performance** - `tasks` table optimized for reads
- **Debugging** - Trace task history via raw_events

---

---


### Synchronous vs Asynchronous Processing
**Chosen**: Hybrid (sync ingestion, async processing)

**Pros**:
- Fast webhook response (< 50ms)
- Backpressure handling (queue in database)
- Retry logic isolated from webhook endpoint

**Cons**:
- Eventual consistency (tasks not immediately available)

**Mitigation**: Dashboard shows both raw_events and tasks

---



## 🎬 Demo

### Live Dashboard Demo
1. **Open Dashboard**: http://localhost:8080
2. **Send Webhook**: Click "📤 Send Webhook" → Event appears in table
3. **Duplicate Test**: Click "🔄 Send Duplicate" → Idempotency message
4. **Watch Processing**: Tables auto-refresh, worker processes event
5. **Backfill**: Click "⚡ Start Backfill" → 5 new + updates existing
6. **Inspect Data**: Scroll through 100+ rows in tables

### Command-Line Demo
```bash
# 1. Send valid webhook
curl -X POST http://localhost:8080/webhooks/clickup \
  -H "Content-Type: application/json" \
  -H "X-ClickUp-Signature: sha256=<valid-hmac>" \
  -H "X-ClickUp-Event-Id: evt_demo_001" \
  -H "X-ClickUp-Event-Type: taskCreated" \
  -d '{
    "event_id": "evt_demo_001",
    "task_id": "tsk_demo_001",
    "workspace_id": "wk_123",
    "occurred_at": "2025-12-27T12:00:00Z",
    "task": {
      "id": "tsk_demo_001",
      "name": "Demo Task",
      "status": {"status": "open", "color": "#4CAF50"},
      "priority": {"priority": "high", "color": "#FF5722"}
    }
  }'

# 2. Check raw_events table
psql -d clickup_sync -U postgres -c "SELECT event_id, event_type, processed_at FROM raw_events ORDER BY received_at DESC LIMIT 5;"

# 3. Wait 5-10 seconds for worker

# 4. Check tasks table
psql -d clickup_sync -U postgres -c "SELECT clickup_task_id, name, priority FROM tasks ORDER BY updated_at DESC LIMIT 5;"

# 5. Trigger backfill
curl -X POST "http://localhost:8080/admin/backfill?workspaceId=wk_123&hoursBack=24&limit=50"
```

---

## 🧪 Testing

### Manual Testing (Dashboard)
1. **Idempotency**: Send same event twice → 2nd returns "duplicate"
2. **Invalid Signature**: Edit signature → 401 Unauthorized
3. **Rate Limiting**: Send 101 requests rapidly → 429 Too Many Requests
4. **Worker Processing**: Send event → Wait 5-10 sec → Task appears
5. **Backfill**: Click button → New events created → Worker processes

### Database Verification
```sql
-- Check for duplicates (should return 0 rows)
SELECT event_id, COUNT(*) 
FROM raw_events 
GROUP BY event_id 
HAVING COUNT(*) > 1;

-- Check DLQ events
SELECT event_id, retry_count, error_message
FROM raw_events
WHERE is_dlq = true;

-- Check task versions
SELECT clickup_task_id, version, updated_at
FROM tasks
ORDER BY updated_at DESC;
```
