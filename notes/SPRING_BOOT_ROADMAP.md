# Spring Boot — Complete Learning Roadmap 🧭

> [!NOTE]
> [⬅️ Back to Notes Master Index](README.md)
>
> This roadmap is about **Spring Boot itself**, not any one project. Every lesson uses small standalone
> examples (shop, library, blog …) that you can build in your `backend/` playground.
> Status: ✅ you have notes · 🔶 touched briefly · ⬜ not yet

---

## Part A — Core Spring (the engine under everything)

| # | Topic | What you will learn | Status |
|---|---|---|---|
| A1 | IoC container & DI | beans, constructor injection, `@Component/@Service/@Repository` | ✅ |
| A2 | Bean lifecycle & scopes | `@PostConstruct/@PreDestroy`, singleton vs prototype vs request scope, `BeanPostProcessor` | ⬜ |
| A3 | `@Configuration` / `@Bean` | manual wiring, `@Import`, bean method proxying | 🔶 |
| A4 | Conditional beans | `@ConditionalOnProperty/Class/MissingBean`, profiles | 🔶 |
| A5 | Configuration properties | `@Value` vs `@ConfigurationProperties`, records, validation, relaxed binding | ⬜ |
| A6 | Auto-configuration internals | how starters work, `AutoConfiguration.imports`, writing your own starter | ⬜ |
| A7 | AOP | proxies (JDK vs CGLIB), `@Aspect`, advice types, the self-invocation trap explained properly | ⬜ |
| A8 | Application events | `ApplicationEventPublisher`, `@EventListener`, `@TransactionalEventListener` | ⬜ |
| A9 | SpEL, resources, i18n | `#{...}` expressions, `ResourceLoader`, `MessageSource` | ⬜ |

## Part B — Web layer

| # | Topic | What you will learn | Status |
|---|---|---|---|
| B1 | REST controllers, DTOs, validation, error handling | | ✅ |
| B2 | Filters vs interceptors vs advice | where each runs, ordering, when to use which | 🔶 |
| B3 | Content negotiation & JSON | Jackson (and Jackson 3 changes), custom serializers, `@JsonView`, records | 🔶 |
| B4 | Error responses the modern way | `ProblemDetail` (RFC 9457), `ResponseEntityExceptionHandler` | ⬜ |
| B5 | Pagination, sorting, filtering | `Pageable`, `Page`, `Slice`, query params | ⬜ |
| B6 | File upload/download, streaming | `MultipartFile`, `Resource`, `StreamingResponseBody` | ⬜ |
| B7 | Calling other HTTP APIs | `RestClient`, `@HttpExchange` interface clients, timeouts, retries | ⬜ |
| B8 | Real-time | Server-Sent Events, WebSocket/STOMP | ⬜ |
| B9 | Reactive stack | WebFlux, `Mono/Flux`, when (not) to use it | ⬜ |
| B10 | Virtual threads | `spring.threads.virtual.enabled`, what changes for blocking code | ⬜ |
| B11 | API design | versioning, idempotency, HATEOAS, OpenAPI | 🔶 |

## Part C — Data

| # | Topic | What you will learn | Status |
|---|---|---|---|
| C1 | JPA basics | entities, repositories, derived queries | ✅ |
| C2 | **Relationships** | `@OneToMany/@ManyToOne/@ManyToMany`, owning side, cascade, orphan removal | 📖 Lesson written: `Phase11/01` |
| C3 | **Fetching & the N+1 problem** | lazy vs eager, `JOIN FETCH`, entity graphs, batch fetching, open-in-view | ⬜ |
| C4 | **Transactions** | `@Transactional`, propagation, isolation, rollback rules, read-only, common traps | 🔶 |
| C5 | Queries | JPQL, native queries, projections/DTO queries, `Specification`, Querydsl | ⬜ |
| C6 | Concurrency | optimistic (`@Version`) vs pessimistic locking, lost updates | ⬜ |
| C7 | Auditing & lifecycle | `@CreatedDate`, `@PrePersist`, soft delete | ⬜ |
| C8 | Migrations | Flyway/Liquibase, versioning schema, baseline | ⬜ |
| C9 | JDBC & JdbcClient | when to skip JPA | ⬜ |
| C10 | Other stores | Redis, MongoDB, Elasticsearch basics | ⬜ |
| C11 | Pools & performance | HikariCP tuning, slow-query diagnosis, indexes | ⬜ |
| C12 | Caching | Spring Cache abstraction, Redis, TTL, stampede | ⬜ |

## Part D — Background work & messaging

| # | Topic | What you will learn | Status |
|---|---|---|---|
| D1 | `@Async` | executors, `CompletableFuture`, MDC | ✅ |
| D2 | **Scheduling** | `@Scheduled`, cron, multi-instance traps | ✅ (lesson written: `Phase10/02`) |
| D3 | Messaging basics | queues vs topics, at-least-once, idempotent consumers | ⬜ |
| D4 | RabbitMQ | exchanges, queues, `@RabbitListener` | ⬜ |
| D5 | Kafka | topics, partitions, consumer groups, offsets, `@KafkaListener`, transactions, outbox pattern | ⬜ |
| D6 | Spring Batch | jobs, steps, chunk processing, restartability | ⬜ |
| D7 | Spring Integration / Cloud Stream | message-driven design (overview) | ⬜ |

## Part E — Security

| # | Topic | What you will learn | Status |
|---|---|---|---|
| E1 | Auth basics, BCrypt, JWT filter, RBAC | | ✅ |
| E2 | Method security | `@PreAuthorize`, SpEL rules, ownership checks | 🔶 |
| E3 | OAuth2 / OIDC | resource server, login with Google/Microsoft Entra, scopes vs roles | ⬜ |
| E4 | CSRF, CORS, sessions, headers | when each matters; stateless vs stateful | 🔶 |
| E5 | Token design | access vs refresh tokens, rotation, revocation, key rotation (RS256/JWKS) | ⬜ |
| E6 | Securing secrets | env vars, Vault/Key Vault, config import | ⬜ |

## Part F — Testing

| # | Topic | What you will learn | Status |
|---|---|---|---|
| F1 | Unit, `@WebMvcTest`, security tests, `@SpringBootTest` | | ✅ |
| F2 | Data slice tests | `@DataJpaTest`, `@JsonTest`, `@RestClientTest` | ⬜ |
| F3 | Testcontainers | real Postgres/Kafka/Redis in tests, `@ServiceConnection` | 🔶 |
| F4 | Mocking HTTP & contracts | WireMock, MockRestServiceServer, consumer-driven contracts | ⬜ |
| F5 | Test design | Awaitility, fixed `Clock`, test data builders, speed (context caching) | ⬜ |

## Part G — Production & operations

| # | Topic | What you will learn | Status |
|---|---|---|---|
| G1 | Actuator, health, logging, profiles | | ✅ |
| G2 | Metrics & tracing | Micrometer, Prometheus, OpenTelemetry, custom metrics | ⬜ |
| G3 | Custom health indicators & actuator endpoints | | ⬜ |
| G4 | Graceful shutdown, lifecycle, config reload | | ⬜ |
| G5 | Packaging | executable jar, layered jars, Docker images, buildpacks | ⬜ |
| G6 | Native images | GraalVM, AOT, trade-offs | ⬜ |
| G7 | Kubernetes basics for Spring apps | probes, config maps, secrets, resources, HPA | ⬜ |
| G8 | CI/CD | build/test/publish pipelines | ⬜ |

## Part H — Distributed systems with Spring

| # | Topic | What you will learn | Status |
|---|---|---|---|
| H1 | Service boundaries, sync vs async calls | | ⬜ |
| H2 | API gateway | Spring Cloud Gateway | ⬜ |
| H3 | Resilience | timeouts, retry, circuit breaker, bulkhead (Resilience4j), `@Retryable` | ⬜ |
| H4 | Service discovery & config | Kubernetes-native vs Eureka/Consul/Config Server | ⬜ |
| H5 | Distributed data | sagas, outbox, eventual consistency, idempotency | ⬜ |
| H6 | gRPC | protobuf, Spring gRPC, when REST is better | ⬜ |
| H7 | Observability across services | correlation ids, distributed tracing | ⬜ |

## Part I — Extras worth knowing

* Spring AI (LLM integration) · Spring Modulith · Spring Shell · GraphQL · Spring Data REST · Kotlin with Spring

---

## Suggested order (most value first)

1. **C2 → C3 → C4** — relationships, fetching/N+1, transactions (the #1 source of real-world Spring bugs)
2. **A5, A8** — configuration properties, application events
3. **C6, C8** — locking and migrations
4. **C12 + B7** — caching (Redis) and calling other APIs
5. **A2, A7** — bean lifecycle and AOP (understand the "magic")
6. **F2–F5** — deeper testing
7. **D5 + D3** — Kafka and messaging
8. **E3 + E5** — OAuth2/OIDC and token design
9. **G2, G5, G7, G8** — metrics, Docker, Kubernetes, CI/CD
10. **H1–H7** — distributed patterns, gateway, resilience, gRPC

Each lesson will follow the same shape as your existing notes: mental model → minimal code → traps → practice
exercise in `backend/` → quiz with answers.
