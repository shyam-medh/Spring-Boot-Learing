# Phase 10 · Lesson 2 — Scheduled Tasks (`@Scheduled`) ⏰

> [!NOTE]
> [⬅️ Back to Phase 10](README.md) · [⬅️ Notes Master Index](../README.md)

`@Async` (lesson 1) moves slow work **off the request thread**. `@Scheduled` solves a different problem: work that
has **no request at all** — it must happen *by itself*, on a clock.

Typical uses in any application:

* send a daily sales report at 08:00
* every 5 minutes, retry emails that failed to send
* every night, delete expired password-reset tokens
* every minute, refresh a list of exchange rates

---

## 🧠 Mental model: the building's night-watchman 🔦

```text
Cashier (Tomcat thread)     -> only works when a customer walks in          (HTTP request)
Barista (@Async thread)     -> works when the cashier hands over a ticket   (triggered by code)
Night-watchman (@Scheduled) -> walks the corridors at 02:00 and every hour,
                               whether or not anyone is in the building     (triggered by the clock)
```

There is **one watchman by default**. If he is stuck in room 1 for 10 minutes, rooms 2–50 are not checked.
That one sentence is the most important thing in this lesson.

---

## 1. Switching it on

```java
@SpringBootApplication
@EnableScheduling                       // 1. turn the feature on (once, anywhere)
public class ShopApplication { ... }

@Component
public class ReportJobs {

    @Scheduled(cron = "0 0 8 * * *")    // 2. annotate a method on a Spring bean
    public void sendDailyReport() {
        reportService.emailYesterdaysSales();
    }
}
```

Rules: the method must be on a Spring bean, return `void`, and take **no parameters**.

---

## 2. The timing styles

| Attribute | Meaning | Use when |
|---|---|---|
| `fixedRate = 5000` | start every 5 s, measured **start to start** | a steady beat (sampling) |
| `fixedDelay = 5000` | wait 5 s **after the previous run finished** | most jobs — runs never overlap |
| `initialDelay = 10000` | extra wait before the first run | let the app finish starting |
| `cron = "0 30 3 * * *"` | calendar time | "every night at 03:30" |

Spring cron has **6 fields**: `second minute hour day-of-month month day-of-week`.

```text
"0 30 3 * * *"        every day at 03:30:00
"0 */5 * * * *"       every 5 minutes
"0 0 9 * * MON-FRI"   weekdays at 09:00
"0 0 0 1 * *"         first day of each month at midnight
```

* Cron uses the JVM's time zone unless you write `zone = "UTC"`. (Remember your Asia/Calcutta bug in
  `Errors_and_Fixes/02` — time zones bite here too.)
* Put intervals in properties so tests and production can differ:
  `@Scheduled(fixedDelayString = "${jobs.retry.interval-ms:60000}")`.

**`fixedRate` vs `fixedDelay`.** If a run takes 70 s and `fixedRate = 60 s`, the next one is already late and starts
the moment the first finishes. `fixedDelay` always leaves a clean 60 s gap after the run ends.

---

## 3. The three traps

### Trap 1 — one thread for every job
All `@Scheduled` methods share **one thread** by default. A 3-minute job delays a "every 10 seconds" job by 3 minutes.
Fixes:

1. keep scheduled methods short and hand real work to an executor (lesson 1's `@Async` or your own pool)
2. or enlarge the scheduler: `spring.task.scheduling.pool.size: 4`

### Trap 2 — no request, no transaction, no logged-in user
A scheduled method starts with an **empty context**: no `SecurityContext`, no MDC `requestId`, no open transaction.

* Don't read "the current user" in it — there isn't one.
* Need a transaction? Call a **different bean** that is `@Transactional`. Calling a `@Transactional` method on
  `this` skips the proxy (the *self-invocation trap* from lesson 1).

### Trap 3 — every copy of the app runs the job ⚠️
Deploy 3 instances (3 containers/pods) and **all three** run your "send daily report" job → 3 emails.

| Strategy | How it works |
|---|---|
| Make the job safe to run twice (**idempotent**) | e.g. "mark row as sent" with an optimistic-lock `@Version`; the second writer loses and skips |
| Lock the rows | `SELECT … FOR UPDATE SKIP LOCKED` — each instance claims different rows |
| Lock the job | **ShedLock** library: one DB row says "this job is running on instance X" |
| Move it out of the app | a Kubernetes **CronJob** / cloud scheduler runs a short-lived process on a schedule |

Rule of thumb: *design every scheduled job so that running it twice is harmless.*

---

## 4. What happens when it fails?

* An exception inside a `fixedDelay` / `fixedRate` / `cron` method is **logged and the schedule keeps going**; the
  next tick still fires. (Different from a `void @Async` method, where you needed an `AsyncUncaughtExceptionHandler`.)
* But the exception **aborts the rest of that run**. If a job loops over 50 items, wrap each item in its own
  `try/catch` so one bad item doesn't skip the other 49.

```java
@Scheduled(fixedDelay = 60_000)
public void retryFailedEmails() {
    for (Email e : repo.findFailed()) {
        try { sender.send(e); e.markSent(); }
        catch (Exception ex) { log.warn("email {} failed", e.getId(), ex); e.incrementAttempts(); }
        repo.save(e);
    }
}
```

---

## 5. Testing scheduled code

Never wait for the clock. Split **when** from **what**:

```java
@Component
@ConditionalOnProperty(name = "jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ReportJobs {                              // thin: only the schedule
    @Scheduled(cron = "0 0 8 * * *")
    public void run() { reportService.emailYesterdaysSales(); }
}

class ReportServiceTest {                              // test the real logic directly
    @Test void emailsYesterdaysSales() { ... reportService.emailYesterdaysSales(); ... }
}
```

In integration tests set `jobs.enabled=false` so no background job runs while you assert. If the logic depends on
"now", inject a `java.time.Clock` and use `Clock.fixed(...)` in the test instead of `Instant.now()`.

---

## 6. ✍️ Practice (do this in your `backend/` project)

Add a **cleanup job** to your existing `User`/`Project` API:

1. Add a `lastLoginAt` (or `createdAt`) timestamp to an entity.
2. Every minute, find rows older than N minutes with a repository query and delete/flag them.
3. Make the interval and N configurable in `application.yaml`.
4. Make it switchable with a property and write a test that calls the job's service method directly using a fixed `Clock`.
5. Bonus: log how long each run took, and explain what would happen if you ran two copies of the app.

## 7. ❓ Check yourself

1. Why is `fixedDelay` usually safer than `fixedRate`?
2. A job takes 3 minutes and another `@Scheduled` job must run every 10 seconds. What goes wrong by default? Give two fixes.
3. You run 4 instances. Name two ways to stop all 4 sending the same email.
4. Why can't a scheduled method ask "who is the logged-in user?"
5. How do you test a nightly cron job without waiting until night?

<details><summary>Answers</summary>

1. It waits for the previous run to **finish**, so runs never overlap or pile up.
2. One scheduler thread → the 10 s job is delayed by 3 minutes. Fix: pool size > 1, or hand the heavy work to an executor/other bean.
3. Idempotent job + optimistic lock, `SKIP LOCKED`, ShedLock, or a Kubernetes CronJob.
4. There is no HTTP request, so no authenticated user; it runs as the system.
5. Test the service method directly with a fixed `Clock`; keep the schedule in a thin class and disable it in tests via a property.
</details>
