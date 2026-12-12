# Phase 10: Asynchronous Execution (`@Async` & `CompletableFuture`) ⚡

> [!NOTE]
> [⬅️ Back to Phase 10 Index](README.md) \| [⬅️ Back to Notes Master Index](../README.md)

---

## 1. The Core Problem: Thread Starvation in Embedded Tomcat

Embedded Tomcat handles incoming HTTP requests using a fixed pool of worker threads (`200` threads by default).

### What Happens Without `@Async` (Synchronous Blocking):
Imagine a developer triggers a deployment that requires:
1. Saving deployment metadata to PostgreSQL (`15 ms`)
2. Provisioning Git webhooks and CI triggers (`2,500 ms`)
3. Sending Slack & AWS SES alerts (`1,500 ms`)

```text
Client ──[POST /api/projects]──> [Tomcat Thread-1]
                                     ├── DB Save (15ms)
                                     ├── Provision Webhooks (2,500ms)  <-- Thread-1 blocked!
                                     ├── Send Slack Alert (1,500ms)    <-- Thread-1 blocked!
                                     └── HTTP 200 OK (Total: 4,015ms)
```

If 200 developers hit this endpoint simultaneously, **all 200 Tomcat threads freeze** waiting on external network I/O. User #201 cannot even load a fast `GET /actuator/health` endpoint—the whole application appears dead!

---

## 2. The Solution: Cashier vs. Barista Ticket Rail (`@Async`)

Splitting fast HTTP acceptance from slow background work keeps Tomcat responsive under heavy load:

1. **Tomcat HTTP Thread (The Cashier):** Validates input, saves the database record (`15 ms`), drops the heavy job onto a queue, and returns **`HTTP 202 Accepted`** immediately.
2. **Thread Pool Queue (The Ticket Rail):** Safely holds pending jobs during sudden traffic spikes.
3. **`ThreadPoolTaskExecutor` Workers (The Baristas):** Background threads dedicated to executing slow I/O, external APIs, and AI analysis without holding open user HTTP connections.

```mermaid
flowchart LR
    C[Client / Browser] -->|POST /api/projects/async-provision| T[Tomcat Thread: Cashier]
    T -->|1. Quick Save / Validate 15ms| DB[(PostgreSQL)]
    T -->|2. Submit Task| Q[BlockingQueue: Ticket Rail]
    T -->|3. Immediate 202 Accepted| C
    Q -->|Pulled by worker| W["AsyncWorker Thread Pool<br/>(DevOpsHub-Async-1..N)"]
    W -->|Slow I/O 2-5s| EXT[Webhooks / Email / Slack / AI]
```

---

## 3. Configuration: Never Rely on Default `@EnableAsync`

> [!WARNING]
> **The Hidden Default Trap:**
> Adding `@EnableAsync` *without* configuring an `Executor` bean causes Spring to fall back to `SimpleAsyncTaskExecutor`, which **does not pool threads**—it spawns a brand-new OS thread for every single method call. Under heavy traffic, this causes `OutOfMemoryError: unable to create new native thread`.

Always define a bounded **`ThreadPoolTaskExecutor`** in an `@Configuration` class:

```java
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    @Bean(name = "taskExecutor")
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(3);      // Minimum worker threads always kept alive
        executor.setQueueCapacity(25);    // Tasks wait in queue once core threads are busy
        executor.setMaxPoolSize(10);      // Extra threads spawned ONLY after queue fills up
        executor.setThreadNamePrefix("DevOpsHub-Async-");
        executor.initialize();
        return executor;
    }
}
```

### How `corePoolSize`, `queueCapacity`, and `maxPoolSize` Actually Scale (Interview Classic!)

Developers often mistakenly think Spring grows threads from `corePoolSize` $\rightarrow$ `maxPoolSize` *first* before using the queue. **Java's `ThreadPoolExecutor` works in the opposite order:**

```text
Incoming Tasks
  ├── Tasks 1 to 3   ──► Assigned immediately to Core Threads (corePoolSize = 3)
  ├── Tasks 4 to 28  ──► Placed into Waiting Queue (queueCapacity = 25)
  ├── Tasks 29 to 35 ──► Queue is FULL -> Spawns temporary threads up to Max (maxPoolSize = 10)
  └── Task 36+       ──► Queue FULL + Max Threads BUSY -> Throws TaskRejectedException
```

---

## 4. Two Usage Patterns: `void` vs. `CompletableFuture<T>`

### Pattern A: Fire-and-Forget (`void`)
Use when the user does not need the outcome right away (emails, Slack alerts, audit logs, webhook notifications).

```java
@Service
public class ProjectProvisioningService {

    @Async("taskExecutor")
    public void provisionProjectResourcesAsync(String projectName) {
        // Executes on thread "DevOpsHub-Async-1"
        // Tomcat thread already returned 202 Accepted to the client!
    }
}
```

### Pattern B: Parallel Fan-Out & Merge (`CompletableFuture<T>`)
Use when one endpoint must fetch data from multiple independent slow sources and combine them. Running them in parallel slashes total response latency.

```java
// Task 1: Runs on DevOpsHub-Async-1 (~2s)
@Async("taskExecutor")
public CompletableFuture<String> runGitPolicyCheckAsync(String projectName) {
    // ... simulate slow GitHub check
    return CompletableFuture.completedFuture("Git Branch Protection: PASSED");
}

// Task 2: Runs on DevOpsHub-Async-2 AT THE SAME TIME (~2s)
@Async("taskExecutor")
public CompletableFuture<String> runVulnerabilityScanAsync(String projectName) {
    // ... simulate slow container CVE scan
    return CompletableFuture.completedFuture("Container CVE Scan: 0 Critical");
}
```

Caller joins both futures concurrently (`~2s` total instead of `4s`):

```java
CompletableFuture<String> gitCheck = provisioningService.runGitPolicyCheckAsync(name);
CompletableFuture<String> secCheck = provisioningService.runVulnerabilityScanAsync(name);

CompletableFuture.allOf(gitCheck, secCheck).join();

String combined = gitCheck.join() + " | " + secCheck.join();
```

---

## 5. Three Critical Production Traps & How to Prevent Them

### Trap 1: The Self-Invocation Trap (Silent Failure)
Spring implements `@Async` by wrapping your bean in a **Dynamic Proxy** (stunt double) inside the `ApplicationContext`.

```text
External Bean ──► [ Spring Proxy Wrapper ] ──► Submits to Async Pool ✅
Same Class (this.method()) ──────────────────► Bypasses Proxy! Runs Synchronously! ❌
```

* ❌ **Broken:** Calling `this.sendEmailAsync()` from another method inside the same `ProjectService` class. It runs synchronously on the Tomcat thread!
* ✅ **Fix:** Always place `@Async` methods in a **separate `@Service` bean** (e.g., `ProjectProvisioningService`) injected into the caller.

*(Note: `@Async` methods must also be `public`—Spring proxies cannot intercept `private` methods.)*

---

### Trap 2: Swallowed Exceptions on `void` Methods
If an `@Async` method returns `CompletableFuture<T>`, exceptions are captured inside the future and thrown when the caller calls `.join()` or `.get()`.

However, if an `@Async` method returns **`void`**, the HTTP request thread has already completed! Your `@RestControllerAdvice` (`GlobalExceptionHandler`) **will never catch it**. Without a handler, errors disappear silently or only hit `stderr`.

✅ **Fix:** Register an `AsyncUncaughtExceptionHandler` in `AsyncConfig`:

```java
@Override
public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
    return (throwable, method, params) ->
        log.error("Unhandled @Async exception in method '{}' with params {}: {}",
                method.getName(), params, throwable.getMessage(), throwable);
}
```

---

### Trap 3: Lost `MDC` & `SecurityContext` (`ThreadLocal` Loss)
From Phase 9, remember that SLF4J `MDC` (`requestId`) and Spring Security `SecurityContextHolder` are stored inside `ThreadLocal` variables tied strictly to the **HTTP thread**.

When Tomcat `Thread-1` delegates work to `DevOpsHub-Async-1`, the worker thread starts with an **empty `ThreadLocal` backpack**—meaning background logs lose their correlation `requestId`!

✅ **Fix:** Attach a **`TaskDecorator`** to your `ThreadPoolTaskExecutor` to copy the parent thread's MDC map right before task handoff, and clear it in `finally`:

```java
executor.setTaskDecorator(runnable -> {
    Map<String, String> callerMdcContext = MDC.getCopyOfContextMap();
    return () -> {
        try {
            if (callerMdcContext != null) {
                MDC.setContextMap(callerMdcContext);
            }
            runnable.run();
        } finally {
            MDC.clear(); // Never leak MDC across reused pool threads!
        }
    };
});
```

---

## 6. The **C → S → C** Implementation Checklist (How to Remember Every File)

Whenever you implement `@Async` from scratch in a blank project, follow the **3 folders in order**: **`config/` → `service/` → `controller/`**.

### Minimum Required Core (~20 Lines) vs. Production Add-ons

| Folder / File | What You Write | Category | Why? |
|---|---|---|---|
| **`config/AsyncConfig.java`** | `@Configuration` + `@EnableAsync` + `@Bean("taskExecutor")` (`ThreadPoolTaskExecutor`) | **Must-Have Core** | Activates `@Async` proxy interception and prevents unbounded thread creation. |
| **`config/AsyncConfig.java`** | `setWaitForTasksToCompleteOnShutdown(true)` | Production Add-on | Lets running background tasks finish cleanly on Docker/K8s `SIGTERM`. |
| **`config/AsyncConfig.java`** | `implements AsyncConfigurer` + `getAsyncUncaughtExceptionHandler()` | Production Add-on | Captures exceptions in `void` `@Async` methods that `@RestControllerAdvice` misses. |
| **`config/AsyncConfig.java`** | `setTaskDecorator(mdcPreservingDecorator())` | Production Add-on | Copies HTTP thread's MDC `requestId` onto the worker thread (`finally -> MDC.clear()`). |
| **`service/ProjectProvisioningService.java`** | Separate `@Service` + `@Async("taskExecutor")` returning `void` or `CompletableFuture<T>` | **Must-Have Core** | Separate bean guarantees calls go through Spring's proxy instead of `this.` bypass. |
| **`service/ProjectProvisioningService.java`** | `@Value("${...simulated-delay-ms}")` + `simulateExternalIo()` | **Demo Only** | Used only in learning/tests to simulate I/O latency; replace with real network calls in prod. |
| **`controller/ProjectController.java`** | Constructor-inject service; return `202 Accepted` or `CompletableFuture.allOf(...).join()` | **Must-Have Core** | Keeps Tomcat HTTP threads fast and merges parallel background calls cleanly. |
