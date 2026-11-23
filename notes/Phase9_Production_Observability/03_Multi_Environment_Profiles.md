# Phase 9: Multi-Environment Profiles & Configuration 🎛️

> [!NOTE]
> [⬅️ Back to Phase 9 Index](README.md) \| [⬅️ Back to Notes Master Index](../README.md)

---

## 1. The Core Problem: The "Works on My Machine" Dilemma

In traditional software development:
* Developers hardcode `localhost:5432` into code or property files.
* Before deploying to production, someone manually edits the file to point to AWS RDS.
* A developer accidentally commits database passwords to GitHub.

### The Twelve-Factor App Rule (Factor III: Config):
> **"Store config in the environment."**  
> An application should be compiled **once** into an immutable artifact (JAR or Docker image). The exact same binary that runs in Local Dev should run in Staging and Production—only the configuration environment changes!

---

## 2. Spring Profiles Architecture

Spring Profiles allow you to map configuration files and Java beans to specific runtime targets:

```mermaid
flowchart TD
    BASE["application.yaml<br/>(Universal Base Defaults)"]

    DEV["application-dev.yaml<br/>(Local Dev Overrides)"]
    PROD["application-prod.yaml<br/>(Production AWS Overrides)"]

    BASE -.->|Overridden by| DEV
    BASE -.->|Overridden by| PROD

    subgraph Runtime Activation
        ENV["SPRING_PROFILES_ACTIVE=prod"]
    end

    ENV --> PROD
    PROD --> RUN["Running Spring Application"]
```

---

## 3. Configuration File Separation

### A. Base Configuration (`application.yaml`)
Contains settings shared across all environments:

```yaml
server:
  port: 8080

spring:
  application:
    name: devopshub-platform
  profiles:
    active: dev # Default fallback if nothing is specified

# Common Actuator settings
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics, prometheus
```

---

### B. Developer Workstation (`application-dev.yaml`)
Optimized for developer velocity, verbose logs, and automated schema migrations:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/devopshub
    username: myuser
    password: secret

  jpa:
    hibernate:
      ddl-auto: update # Automatically sync Java entity changes to SQL
    show-sql: true     # Print generated SQL queries to console

logging:
  level:
    com.devopshub: DEBUG # Detailed debug logs
```

---

### C. Production AWS Environment (`application-prod.yaml`)
Optimized for security, performance, and externalized secrets:

```yaml
spring:
  datasource:
    # URL, username, and password MUST come from environment variables!
    url: jdbc:postgresql://${RDS_HOSTNAME}:${RDS_PORT:5432}/${RDS_DB_NAME}?currentSchema=projects
    username: ${RDS_USERNAME}
    password: ${RDS_PASSWORD}
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000

  jpa:
    hibernate:
      ddl-auto: validate # NEVER auto-update DB in prod; validate schema only!
    show-sql: false      # Keep logs clean and prevent memory leaks

logging:
  level:
    com.devopshub: INFO # Quiet, high-signal logs
```

---

## 4. How to Activate Profiles

Spring evaluates profiles in the following order of precedence:

### 1. Environment Variable (The Cloud / Docker / K8s Standard):
```bash
export SPRING_PROFILES_ACTIVE=prod
java -jar app.jar
```
Or in Kubernetes:
```yaml
env:
  - name: SPRING_PROFILES_ACTIVE
    value: "prod"
```

### 2. JVM Command-Line Flag:
```bash
java -Dspring.profiles.active=prod -jar app.jar
```

### 3. Maven Command (Local Dev):
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## 5. Bean Conditioning with `@Profile`

What if an entire Java class or bean should only run in a specific environment? Use the `@Profile` annotation.

### Example: Mock vs Real Production Notification Dispatcher

```mermaid
flowchart LR
    A[NotificationService Interface]
    B["MockNotificationService<br/>(@Profile 'dev')"]
    C["AwsSesNotificationService<br/>(@Profile 'prod')"]

    A --> B
    A --> C
```

```java
// Common Interface
public interface NotificationClient {
    void send(String recipient, String message);
}

// Dev Implementation: Logs to console, saves money
@Component
@Profile("dev")
public class ConsoleMockNotificationClient implements NotificationClient {
    private static final Logger log = LoggerFactory.getLogger(ConsoleMockNotificationClient.class);

    @Override
    public void send(String recipient, String message) {
        log.info("[MOCK EMAIL] To: {} | Body: {}", recipient, message);
    }
}

// Prod Implementation: Calls AWS SES
@Component
@Profile("prod")
public class AwsSesNotificationClient implements NotificationClient {
    private final AmazonSimpleEmailService sesClient;

    public AwsSesNotificationClient(AmazonSimpleEmailService sesClient) {
        this.sesClient = sesClient;
    }

    @Override
    public void send(String recipient, String message) {
        // Dispatches real email over AWS SES network
    }
}
```

*When running with `SPRING_PROFILES_ACTIVE=dev`:* Spring only instantiates `ConsoleMockNotificationClient`. No AWS credentials needed!  
*When running with `SPRING_PROFILES_ACTIVE=prod`:* Spring instantiates `AwsSesNotificationClient`.

