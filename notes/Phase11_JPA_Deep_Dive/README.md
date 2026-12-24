# Phase 11: JPA Deep Dive 🗄️

> [!NOTE]
> [⬅️ Back to Notes Master Index](../README.md) · [Roadmap](../SPRING_BOOT_ROADMAP.md)

Phase 3 taught you to save one entity. This phase teaches what real applications need: **connected data, loading it
efficiently, and changing it safely.** These three topics cause more production bugs than any other part of Spring.

| Lesson | Status | Key concepts |
|---|---|---|
| **[01_Relationships.md](01_Relationships.md)** | 📖 Lesson written — practice pending | owning vs inverse side, `@ManyToOne`, `@OneToMany(mappedBy)`, cascade, `orphanRemoval`, `@OneToOne`/`@MapsId`, why to avoid `@ManyToMany`, helper methods, DTOs vs entities |
| **02_Fetching_and_N_plus_1.md** | ⏳ Next | `LAZY` vs `EAGER`, `LazyInitializationException`, the N+1 problem, `JOIN FETCH`, `@EntityGraph`, batch fetching, `open-in-view` |
| **03_Transactions.md** | ⏳ Planned | `@Transactional`, propagation, isolation, rollback rules, read-only, self-invocation, dirty checking, flush |
| **04_Queries_and_Pagination.md** | ⏳ Planned | JPQL, native, DTO projections, `Specification`, `Pageable` pitfalls |
| **05_Locking_and_Migrations.md** | ⏳ Planned | `@Version` optimistic locking, pessimistic locks, lost updates, Flyway |

## 🧠 Mental model of the whole phase

```text
Entities are not "rows". They are objects a PERSISTENCE CONTEXT (a per-transaction notebook) keeps track of.
Relationships = how the notebook pages link to each other.
Fetching      = when Hibernate goes to the database to fill in the linked pages.
Transactions  = how long the notebook stays open, and when it is written back.
```
