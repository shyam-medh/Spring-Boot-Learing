# Spring Boot Learning Notes 📖

This folder is my reference library for every concept, architectural pattern, mental model, annotation and bug fix from learning Spring Boot.

---

## 🌟 The Core Master References

Before diving into individual phases, these three documents are your **daily developer toolkit**:

1. **[ANNOTATIONS.md](ANNOTATIONS.md)**  
   *The Single Source of Truth for all Spring annotations.* Features collapsible dropdowns (`<details>`) categorized across all 8 phases, complete with syntax, use cases, and the Master Quick Reference Table.
2. **[MENTAL_MODELS.md](MENTAL_MODELS.md)**  
   *Intuitive, zero-jargon analogies.* Contains all 12 mental models (The Restaurant Analogy, The Movie Stunt Double, The Nightclub Bouncer & VIP Badges, The 3-Bucket Security Model, The 4 Import Buckets, and The Front Door vs Circuit Breaker).
3. **[Errors_and_Fixes/README.md](Errors_and_Fixes/README.md)**  
   *The Master Troubleshooting Catalog.* Comprehensive diagnostic guides for all 7 real-world errors encountered and fixed throughout this project.

---

## 🗺️ Phase-by-Phase Curriculum

```text
notes/
├── ANNOTATIONS.md                     (Master Annotation Cheatsheet)
├── MENTAL_MODELS.md                   (12 Intuitive Real-World Analogies)
├── Errors_and_Fixes/                  (Master Troubleshooting Catalog - 7 Guides)
│   └── README.md
├── Phase1_Fundamentals/               (Spring IoC, DI, Beans, Maven Structure)
│   └── README.md
├── Phase2_REST_API/                   (Controllers, DTOs, HTTP Verbs, PathVariables)
│   └── README.md
├── Phase3_Database_JPA/               (Docker, PostgreSQL, JPA Entities, Repositories)
│   └── README.md
├── Phase4_Architecture/               (The 5-Layer Monolithic Pattern)
│   └── README.md
├── Phase5_Validation/                 (Jakarta Validation, @Valid, RestControllerAdvice)
│   └── README.md
├── Phase6_Security/                   (Spring Security, BCrypt, JWT Filters, RBAC)
│   └── README.md
├── Phase7_Testing/                    (The Testing Pyramid: Unit, Slice, Security, E2E)
│   └── README.md
├── Phase8_Documentation/              (OpenAPI 3, Swagger UI, Interactive Docs, CORS)
│   └── README.md
├── Phase9_Production_Observability/   (Actuator, Health Probes, Logging, MDC, Profiles)
│   └── README.md
├── Phase10_Advanced_Spring/           (Asynchronous Execution @Async, Scheduling, Redis Caching)
│   └── README.md
└── Phase11_JPA_Deep_Dive/             (Relationships, Fetching, Transactions, Locking)
    └── README.md
```

### 1. [Phase 1: Spring Fundamentals](Phase1_Fundamentals/README.md)
* **[01_What_Is_Spring.md](Phase1_Fundamentals/01_What_Is_Spring.md)**: Core purpose of the Spring framework.
* **[02_Spring_vs_Spring_Boot.md](Phase1_Fundamentals/02_Spring_vs_Spring_Boot.md)**: Why Spring Boot eliminated XML and boilerplate configuration.
* **[03_Core_Concepts_IoC_DI.md](Phase1_Fundamentals/03_Core_Concepts_IoC_DI.md)**: Inversion of Control and Dependency Injection explained.
* **[03_Maven_Project_Structure.md](Phase1_Fundamentals/03_Maven_Project_Structure.md)**: Standard directory layout and `pom.xml`.
* **[04_Reading_Stack_Traces.md](Phase1_Fundamentals/04_Reading_Stack_Traces.md)**: How to debug Java exceptions systematically.
* **[05_Layered_Architecture.md](Phase1_Fundamentals/05_Layered_Architecture.md)**: Layered Architecture Intro.

### 2. [Phase 2: REST API Development](Phase2_REST_API/README.md)
* **[01_HTTP_Methods_and_JSON.md](Phase2_REST_API/01_HTTP_Methods_and_JSON.md)**: GET, POST, PUT, DELETE, and JSON contracts.
* **[02_DTOs.md](Phase2_REST_API/02_DTOs.md)**: Why Data Transfer Objects protect internal database models.
* **[03_Dependency_Injection_Flow.md](Phase2_REST_API/03_Dependency_Injection_Flow.md)**: How Spring wires Controllers to Services.
* **[05_Path_Variables.md](Phase2_REST_API/05_Path_Variables.md)**: `@PathVariable` vs `@RequestParam`.
* **[06_CRUD_Summary.md](Phase2_REST_API/06_CRUD_Summary.md)**: Complete REST CRUD reference.

### 3. [Phase 3: Database & JPA](Phase3_Database_JPA/README.md)
* **[01_Database_Connection.md](Phase3_Database_JPA/01_Database_Connection.md)**: Docker container setup for PostgreSQL and `application.yaml`.
* **[02_JPA_Entities.md](Phase3_Database_JPA/02_JPA_Entities.md)**: Mapping Java classes to SQL tables with `@Entity` and `@Id`.

### 4. [Phase 4: Application Architecture](Phase4_Architecture/README.md)
* **[03_Layered_Architecture.md](Phase4_Architecture/03_Layered_Architecture.md)**: The 5-Layer pattern (Controller, Service, Repository, Entity, DTO).
* **[04_Wiring_Service_to_Repository.md](Phase4_Architecture/04_Wiring_Service_to_Repository.md)**: Clean dependency injection and DTO mapping.

### 5. [Phase 5: Validation & Error Handling](Phase5_Validation/README.md)
* **[01_Bean_Validation.md](Phase5_Validation/01_Bean_Validation.md)**: Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Size`).
* **[02_Global_Exception_Handler.md](Phase5_Validation/02_Global_Exception_Handler.md)**: Centralized error interception with `@RestControllerAdvice`.

### 6. [Phase 6: Spring Security & JWT](Phase6_Security/README.md)
* **[01_Basic_Security.md](Phase6_Security/01_Basic_Security.md)**: Spring Security default behavior.
* **[02_Security_Config_and_BCrypt.md](Phase6_Security/02_Security_Config_and_BCrypt.md)**: Password hashing with BCrypt and `SecurityFilterChain`.
* **[03_Complete_JWT_Security_Story.md](Phase6_Security/03_Complete_JWT_Security_Story.md)**: The complete JWT story (creation, parsing, and once-per-request filtering).
* **[04_Registration_and_RBAC.md](Phase6_Security/04_Registration_and_RBAC.md)**: User registration, database seeding, and role-based access (`ADMIN` vs `USER`).
* **[SPRING_SECURITY_FLOW.md](Phase6_Security/SPRING_SECURITY_FLOW.md)**: Visual flowchart of the HTTP request security lifecycle.

### 7. [Phase 7: Automated Testing](Phase7_Testing/README.md)
* **[Phase 7 Master Guide](Phase7_Testing/README.md)**: Complete overview of the 4 testing levels.
* **[01_Unit_Testing_with_Mockito.md](Phase7_Testing/01_Unit_Testing_with_Mockito.md)**: Level 1: Service testing with `@Mock` and `@InjectMocks`.
* **[02_Controller_Testing_with_MockMvc.md](Phase7_Testing/02_Controller_Testing_with_MockMvc.md)**: Level 2: Web slice testing with `@WebMvcTest` and the 4 Import Buckets.
* **[03_Security_Testing_with_MockUser.md](Phase7_Testing/03_Security_Testing_with_MockUser.md)**: Level 2.5: Role-based testing with MockMvc and `.with(csrf())`.
* **[04_Integration_Testing_SpringBootTest.md](Phase7_Testing/04_Integration_Testing_SpringBootTest.md)**: Level 3: Full end-to-end testing with `@SpringBootTest` and real PostgreSQL.

### 8. [Phase 8: API Documentation](Phase8_Documentation/README.md)
* **[Phase 8 Master Guide](Phase8_Documentation/README.md)**: Overview of self-updating documentation and Swagger UI.
* **[01_OpenAPI_and_Swagger_Deep_Dive.md](Phase8_Documentation/01_OpenAPI_and_Swagger_Deep_Dive.md)**: OpenAPI 3 vs Swagger UI, SpringDoc starter, `OpenApiConfig`, JWT Authorize padlock button, `@Tag`, `@Operation`, and `@Schema`.
* **[02_CORS_and_Frontend_Integration.md](Phase8_Documentation/02_CORS_and_Frontend_Integration.md)**: Why frontends need backend permission, Same-Origin Policy (SOP), Preflight `OPTIONS` requests, and Spring Boot CORS configuration.

### 9. [Phase 9: Production Readiness & Observability](Phase9_Production_Observability/README.md)
* **[Phase 9 Master Guide](Phase9_Production_Observability/README.md)**: Overview of Actuator, operational telemetry, and zero-downtime controls.
* **[01_Actuator_and_Health_Probes.md](Phase9_Production_Observability/01_Actuator_and_Health_Probes.md)**: Spring Boot Actuator, Kubernetes Liveness & Readiness probes, custom `HealthIndicator`, Prometheus exposition, and dynamic runtime log-level switching without restarts.
* **[02_Production_Logging_and_MDC.md](Phase9_Production_Observability/02_Production_Logging_and_MDC.md)**: SLF4J façade vs Logback engine, parameterized logging, Mapped Diagnostic Context (MDC), and distributed request correlation IDs.
* **[03_Multi_Environment_Profiles.md](Phase9_Production_Observability/03_Multi_Environment_Profiles.md)**: Twelve-Factor App configuration principles, profile hierarchy (`dev` vs `prod`), activation methods, and bean conditioning with `@Profile`.

### 10. [Phase 10: Advanced Spring Boot Capabilities](Phase10_Advanced_Spring/README.md) *(In Progress)*
* **[Phase 10 Master Guide](Phase10_Advanced_Spring/README.md)**: Overview of asynchronous execution, scheduled tasks, and distributed Redis caching.
* **[01_Async_Execution.md](Phase10_Advanced_Spring/01_Async_Execution.md)**: Blocking Tomcat threads vs `@Async`, `ThreadPoolTaskExecutor` scaling (`core -> queue -> max`), `CompletableFuture<T>`, self-invocation trap, `AsyncUncaughtExceptionHandler`, and `TaskDecorator` for MDC propagation.
* **[02_Scheduled_Tasks.md](Phase10_Advanced_Spring/02_Scheduled_Tasks.md)**: Running work on a timer with `@Scheduled`.

### 11. [Phase 11: JPA Deep Dive](Phase11_JPA_Deep_Dive/README.md) *(In Progress)*
* **[01_Relationships.md](Phase11_JPA_Deep_Dive/01_Relationships.md)**: Mapping relationships between entities.

### What comes next
* **[SPRING_BOOT_ROADMAP.md](SPRING_BOOT_ROADMAP.md)**: The remaining topics to learn.

---

> [!TIP]
> **How to study with these notes:**
> 1. Need an annotation? Open [ANNOTATIONS.md](ANNOTATIONS.md) and use `Ctrl + F`.
> 2. Hit a strange bug? Check [Errors_and_Fixes/README.md](Errors_and_Fixes/README.md).
> 3. Need to recall the big picture? Review [MENTAL_MODELS.md](MENTAL_MODELS.md).
