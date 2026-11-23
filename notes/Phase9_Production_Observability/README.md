# Phase 9: Production Readiness & Observability 🩺

> [!NOTE]
> [⬅️ Back to Notes Master Index](../README.md)

Welcome to **Phase 9: Production Readiness & Observability**! Building an API that works locally is only half the battle. In production, an application must be inspectable, observable, resilient, and adaptable to different operational environments without code changes.

---

## 🗺️ Phase 9 Guidebook

| Document | Key Concepts |
|---|---|
| **[01_Actuator_and_Health_Probes.md](01_Actuator_and_Health_Probes.md)** | Spring Boot Actuator, Zero-boilerplate telemetry, `/health`, `/metrics`, `/loggers`, `/info`, Kubernetes Liveness & Readiness probes, custom `HealthIndicator`, Prometheus exposition, and dynamic runtime log-level switching. |
| **[02_Production_Logging_and_MDC.md](02_Production_Logging_and_MDC.md)** | SLF4J façade vs Logback engine, parameterized logging vs string concatenation, log levels, Mapped Diagnostic Context (MDC), distributed correlation IDs (`X-DevOpsHub-Request-Id`), and structured JSON logging. |
| **[03_Multi_Environment_Profiles.md](03_Multi_Environment_Profiles.md)** | Twelve-Factor App configuration principles, profile hierarchy (`application.yaml` vs `application-dev.yaml` vs `application-prod.yaml`), profile activation methods, and bean conditioning with `@Profile`. |

---

## 🧠 The 3 Mental Models of Phase 9

### 1. Actuator: The Car OBD-II Diagnostic Port 🚗
Your application logic is the engine driving the car. Actuator is the **standard diagnostic plug under the steering wheel**. Mechanics (Kubernetes, Prometheus, and SREs) don't rip open the engine to see if oil pressure or battery voltage is healthy; they plug their diagnostic scanner into the standard OBD-II port (`/actuator/health` and `/actuator/metrics`).

```text
┌────────────────────────────────────────────────────────┐
│  The Car Engine & Diagnostic Scanner (Actuator)        │
│                                                        │
│  [ Business Code ] ──> The Engine powering the car.    │
│  [ Actuator Port ] ──> The universal OBD-II socket.    │
│                                                        │
│  • Kubelet Scanner     ──> Plugs into /actuator/health │
│  • Prometheus Scraper  ──> Plugs into /actuator/metrics│
│  • SRE Incident Team   ──> Plugs into /actuator/loggers│
└────────────────────────────────────────────────────────┘
```

### 2. Logging & MDC: The Airplane Flight Recorder (Black Box) ✈️
Standard logs tell you *what* happened, but during an incident with thousands of concurrent requests, logs from different users interleave into an unreadable mess. **MDC (Mapped Diagnostic Context)** stamps every log entry with a unique passenger ticket number (Correlation ID). Even if 10,000 requests hit the server at the exact same millisecond, you can filter `grep [requestId=abc-123]` to isolate that exact passenger's flight path.

### 3. Profiles: The Universal Climate Control Dial 🎛️
You don't buy three different cars for winter, summer, and rainy weather. You use the climate control dial. Similarly, you never compile three different JAR files for Local, Staging, and Production. You build **one single immutable JAR file** and turn the operational dial via `SPRING_PROFILES_ACTIVE=prod`.

---

## 🛠️ Verification Endpoints

When your Spring Boot application is running with Actuator enabled:

* **Aggregated Health Status:**  
  👉 `http://localhost:8080/actuator/health`
* **Kubernetes Liveness Probe:**  
  👉 `http://localhost:8080/actuator/health/liveness`
* **Kubernetes Readiness Probe:**  
  👉 `http://localhost:8080/actuator/health/readiness`
* **Prometheus Metrics Stream:**  
  👉 `http://localhost:8080/actuator/prometheus`
* **Runtime Log Level Directory:**  
  👉 `http://localhost:8080/actuator/loggers`

