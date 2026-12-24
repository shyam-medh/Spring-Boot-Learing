# Phase 10: Advanced Spring Boot Capabilities ⚡

> [!NOTE]
> [⬅️ Back to Notes Master Index](../README.md)

Welcome to **Phase 10: Advanced Spring Boot Capabilities**! Basic REST APIs execute everything synchronously—meaning each HTTP request thread blocks until every downstream operation finishes. At production scale, platforms must stay fast and responsive using background thread pools, automated schedules, and in-memory caching.

---

## 🗺️ Phase 10 Guidebook

| Document | Status | Key Concepts |
|---|---|---|
| **[01_Async_Execution.md](01_Async_Execution.md)** | ✅ Completed | Blocking Tomcat threads vs `@Async`, `ThreadPoolTaskExecutor` scaling order (`core -> queue -> max`), `void` vs `CompletableFuture<T>`, parallel fan-out, Self-Invocation proxy trap, `AsyncUncaughtExceptionHandler`, and `TaskDecorator` for MDC preservation. |
| **[02_Scheduled_Tasks.md](02_Scheduled_Tasks.md)** | 📖 Lesson written — exercise pending | `@EnableScheduling`, `@Scheduled`, `fixedRate` vs `fixedDelay`, cron expressions, and thread pool configuration. |
| **03_Redis_Caching.md** | ⏳ Planned | Cache-Aside pattern, `@EnableCaching`, `@Cacheable`, `@CachePut`, `@CacheEvict`, TTLs, and stampede prevention. |

---

## 🧠 Mental Model Spotlight: Coffee Shop Cashier vs. Barista Rail (`@Async`) ☕

```text
┌────────────────────────────────────────────────────────────────────────┐
│  SYNCHRONOUS (No @Async):                                              │
│  Cashier takes order -> walks to blender -> makes drink -> hands over  │
│  Next customer waits 3 minutes just to buy bottled water!              │
│                                                                        │
│  ASYNCHRONOUS (@Async):                                                │
│  1. Cashier (Tomcat Thread) writes ticket & hands receipt (202 Accepted│
│     in 15ms) -> Immediately serves next customer!                      │
│  2. Ticket Rail (Queue) buffers incoming background jobs.              │
│  3. Baristas (ThreadPoolTaskExecutor) make slow drinks in background.  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 🛠️ Verification in `backend/`

* **`AsyncConfig.java`**: Configures `@EnableAsync`, bounded `taskExecutor`, `TaskDecorator` (MDC context propagation), and `AsyncUncaughtExceptionHandler`.
* **`ProjectProvisioningService.java`**: Dedicated bean running background provisioning (`void`) and parallel compliance checks (`CompletableFuture<String>`).
* **Endpoints (`ProjectController`)**:
  * `POST /api/projects/async-provision` -> Returns `202 Accepted` immediately while provisioning runs on `DevOpsHub-Async-*`.
  * `GET /api/projects/{name}/compliance-audit` -> Executes Git scan + Security audit in parallel using `CompletableFuture.allOf(...)`.
