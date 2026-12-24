# Learning Spring Boot

My notes and practice code from learning Spring Boot with Java 21, one topic at a time.

## What is here

| Folder | Contents |
|---|---|
| [`notes/`](notes/README.md) | Lessons for each phase, an annotation cheatsheet, mental models and a list of errors I hit and fixed |
| [`backend/`](backend/) | A small REST API where I try out what I learn |

## Topics

| Phase | Topic | Status |
|---|---|---|
| 1 | [Spring fundamentals: IoC, dependency injection, beans](notes/Phase1_Fundamentals/README.md) | Done |
| 2 | [REST APIs](notes/Phase2_REST_API/README.md) | Done |
| 3 | [Database and JPA](notes/Phase3_Database_JPA/README.md) | Done |
| 4 | [Layered architecture](notes/Phase4_Architecture/README.md) | Done |
| 5 | [Validation and error handling](notes/Phase5_Validation/README.md) | Done |
| 6 | [Spring Security and JWT](notes/Phase6_Security/README.md) | Done |
| 7 | [Testing](notes/Phase7_Testing/README.md) | Done |
| 8 | [API documentation with OpenAPI](notes/Phase8_Documentation/README.md) | Done |
| 9 | [Actuator, logging and profiles](notes/Phase9_Production_Observability/README.md) | Done |
| 10 | [Async, scheduling and caching](notes/Phase10_Advanced_Spring/README.md) | In progress |
| 11 | [JPA in depth](notes/Phase11_JPA_Deep_Dive/README.md) | In progress |

What comes after these is in the [Spring Boot roadmap](notes/SPRING_BOOT_ROADMAP.md).

## The practice app

The code in `backend/` covers:

- Registration and login with JWT, and `USER` and `ADMIN` roles
- Create, read and delete for a simple `Project` resource
- Request validation and one central error handler
- Background work with `@Async`
- Swagger UI
- Unit, controller, security and integration tests

## Run it

You need Java 21, Maven and Docker.

Start PostgreSQL. These are throwaway local values that match `application.yaml`:

```bash
docker run --name spring-learning-db -e POSTGRES_DB=devopshub -e POSTGRES_USER=myuser -e POSTGRES_PASSWORD=secret -p 5432:5432 -d postgres:15
```

Start the app:

```bash
cd backend
mvn spring-boot:run
```

Then open [Swagger UI](http://localhost:8080/swagger-ui/index.html).

Run the tests:

```bash
cd backend
mvn test
```
