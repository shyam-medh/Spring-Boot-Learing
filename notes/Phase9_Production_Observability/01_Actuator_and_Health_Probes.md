# Phase 9: Spring Boot Actuator & Health Probes Deep-Dive 🩺

> [!NOTE]
> [⬅️ Back to Phase 9 Index](README.md) \| [⬅️ Back to Notes Master Index](../README.md)

---

## 1. The Core Problem: Black-Box Applications in Production

In a traditional microservice or containerized environment (Kubernetes, AWS ECS, Docker Swarm):
1. How does Kubernetes know if your application is deadlocked or out of memory?
2. How does Prometheus scrape query latency and heap memory without intrusive agents?
3. How does an SRE diagnose an active production outage without restarting containers?

Without Actuator, developers are forced to manually write boilerplate controllers for `/healthz`, `/metrics`, and custom ping scripts.

---

## 2. The Solution: Spring Boot Actuator

**Spring Boot Actuator** (`spring-boot-starter-actuator`) is an in-process telemetry engine. 
By dropping in a single dependency, Spring uses reflection and component scanning to automatically connect to internal subsystems—**generating production-grade operational endpoints with zero boilerplate code.**

```mermaid
flowchart TD
    subgraph Inside Spring Boot Application
        HIKARI[HikariCP Database Pool]
        DISK[OS Storage Subsystem]
        JVM[JVM Heap & GC Engine]
        LOG[Logback Logging Framework]
        
        ACT[Actuator Sensor Engine]
    end

    HIKARI -.->|Auto-detected| ACT
    DISK -.->|Auto-detected| ACT
    JVM -.->|Auto-detected| ACT
    LOG -.->|Auto-detected| ACT

    subgraph Exposed Diagnostic Endpoints
        E1["/actuator/health<br/>(Liveness & Readiness)"]
        E2["/actuator/metrics<br/>& /actuator/prometheus"]
        E3["/actuator/loggers<br/>(Dynamic Log Level Control)"]
        E4["/actuator/info<br/>(Version & Git Commit)"]
    end

    ACT --> E1
    ACT --> E2
    ACT --> E3
    ACT --> E4

    K8S[Kubernetes Kubelet] -->|Probes every 10s| E1
    PROM[Prometheus / CloudWatch] -->|Scrapes metrics| E2
    SRE[SRE Incident Team] -->|POST log level change| E3
```

---

## 3. Core Endpoints Reference

| Endpoint | Path | HTTP Method | What It Does |
|---|---|---|---|
| **Health** | `/actuator/health` | `GET` | Aggregated health check (DB, disk, custom indicators). Returns `200 UP` or `503 DOWN`. |
| **Liveness** | `/actuator/health/liveness` | `GET` | Reports if the JVM is alive. If failed, orchestrators **restart** the pod. |
| **Readiness** | `/actuator/health/readiness` | `GET` | Reports if the app is ready for traffic. If failed, load balancers **remove** it from traffic. |
| **Metrics** | `/actuator/metrics` | `GET` | Raw operational metrics (JVM memory, GC pauses, HTTP request latencies). |
| **Prometheus** | `/actuator/prometheus` | `GET` | Metrics formatted in standard Prometheus exposition text format for scraping. |
| **Loggers** | `/actuator/loggers` | `GET` / `POST` | Inspect and **change log levels dynamically at runtime without pod restarts**. |
| **Info** | `/actuator/info` | `GET` | Arbitrary application metadata, build version, and Git commit tags. |
| **Env** | `/actuator/env` | `GET` | Inspect active Spring properties and environment variables (masked for secrets). |

---

## 4. Kubernetes Integration: Liveness vs Readiness

```text
┌────────────────────────────────────────────────────────────────────────┐
│                        KUBERNETES POD LIFECYCLE                        │
│                                                                        │
│   [ Kubelet ]                                                          │
│        │                                                               │
│        ├──> Liveness Probe (/actuator/health/liveness)                 │
│        │    Question: "Is the JVM frozen, locked, or dead?"            │
│        │    • Success: Pod continues running.                          │
│        │    • Failure: Kubelet KILLS and RESTARTS the container.       │
│        │                                                               │
│        └──> Readiness Probe (/actuator/health/readiness)               │
│             Question: "Can the app take incoming user HTTP requests?" │
│             • Success: Load balancer routes user traffic to Pod.       │
│             • Failure: REMOVED from Service Endpoints. NO kill.        │
│                        Waits for DB reconnection or cache warmup.      │
└────────────────────────────────────────────────────────────────────────┘
```

### Kubernetes Pod Manifest Configuration (`deployment.yaml`):

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 20
  periodSeconds: 10
  failureThreshold: 3

readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 15
  periodSeconds: 5
  failureThreshold: 2
```

---

## 5. Superpower Feature: Dynamic Log Level Switching (`/actuator/loggers`)

During an active production incident, reproducing bugs usually requires `DEBUG` logs. In traditional apps, changing log levels requires modifying environment variables and restarting the service—**often clearing the ephemeral in-memory state of the bug!**

With Actuator, you change log levels on-the-fly via HTTP:

### Step 1: Check the current log level
```bash
curl http://localhost:8080/actuator/loggers/com.devopshub
```
**Response:**
```json
{
  "configuredLevel": "INFO",
  "effectiveLevel": "INFO"
}
```

### Step 2: Switch to DEBUG in real-time (No restart!)
```bash
curl -X POST http://localhost:8080/actuator/loggers/com.devopshub \
     -H "Content-Type: application/json" \
     -d '{"configuredLevel": "DEBUG"}'
```
*Instantly, all classes under `com.devopshub` begin printing DEBUG logs!*

### Step 3: Revert back to INFO once resolved
```bash
curl -X POST http://localhost:8080/actuator/loggers/com.devopshub \
     -H "Content-Type: application/json" \
     -d '{"configuredLevel": "INFO"}'
```

---

## 6. Writing a Custom `HealthIndicator`

Spring automatically checks PostgreSQL (via HikariCP) and disk space. If your service relies on a critical external dependency (e.g. GitHub API, license server, payment gateway), you write a custom `HealthIndicator`:

```java
package com.devopshub.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom Health Indicator: Monitors external Git service connectivity.
 * Spring Actuator calls this method automatically on every /actuator/health check.
 */
@Component
public class ExternalGitServiceHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        long startTime = System.currentTimeMillis();
        boolean isReachable = pingGitProvider();
        long responseTimeMs = System.currentTimeMillis() - startTime;

        if (isReachable) {
            return Health.up()
                .withDetail("provider", "GitHub Enterprise")
                .withDetail("latencyMs", responseTimeMs)
                .build();
        } else {
            return Health.down()
                .withDetail("error", "Git provider connection timed out")
                .withDetail("latencyMs", responseTimeMs)
                .build();
        }
    }

    private boolean pingGitProvider() {
        // Simple socket or lightweight HTTP HEAD request
        return true;
    }
}
```

When someone queries `/actuator/health`:
- If all indicators are `UP` $\rightarrow$ HTTP `200 OK` + `"status": "UP"`.
- If **any** indicator returns `DOWN` $\rightarrow$ HTTP `503 Service Unavailable` + `"status": "DOWN"`.

---

## 7. Production Hardening & Security Best Practices

> [!WARNING]
> Exposing Actuator endpoints publicly without protection is a serious security risk! Endpoints like `/actuator/env` or `/actuator/heapdump` can leak database credentials and in-memory secrets.

### Rule 1: Expose only necessary endpoints in `application.yaml`
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics, prometheus
  endpoint:
    health:
      show-details: when_authorized # or 'always' in local dev only
      probes:
        enabled: true # Exposes /actuator/health/liveness and /readiness
```

### Rule 2: Management Port Isolation
In production, you can instruct Actuator to bind to a **completely different, internal network port** (e.g. 8089) that is never exposed to the public Internet load balancer:

```yaml
management:
  server:
    port: 8089 # Actuator listens on 8089; public REST API stays on 8080!
```
Now, external users accessing `http://yourdomain.com/actuator/health` get a `404 Not Found`, while your internal Kubernetes Kubelet scrapes `http://pod-ip:8089/actuator/health` safely inside the VPC.

