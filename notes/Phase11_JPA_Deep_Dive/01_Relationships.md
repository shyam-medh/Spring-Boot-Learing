# Phase 11 · Lesson 1 — JPA Relationships 🔗

> [!NOTE]
> [⬅️ Back to Phase 11](README.md) · [⬅️ Notes Master Index](../README.md)

Until now every entity in your notes stood alone (`Project`, `User`). Real data is connected: an author **has many**
books, a book **belongs to** one author, students **take many** courses. JPA lets you express those links in Java
objects — but you must understand what SQL they turn into, or you will get slow queries and strange bugs.

All examples use a small **library** domain: `Author`, `Book`, `Review`, `Student`, `Course`.

---

## 🧠 Mental model: the filing cabinet and the sticky note 🗄️

```text
Relational DB (the cabinet)               Java objects (your desk)
┌──────────┐      ┌─────────────────┐     author.getBooks()  ──►  List<Book>
│ authors  │◄─────│ books           │     book.getAuthor()   ──►  Author
│ id  name │      │ id title author_id│
└──────────┘      └─────────────────┘
Only the MANY side stores the link:       Java lets BOTH sides point at each other,
a foreign-key column (author_id).         but the DB still has ONE column.
```

The whole topic is about this mismatch: **the database has one foreign key; Java has two references.**
JPA needs to know *which side owns the foreign key* — that is the **owning side**.

---

## 1. `@ManyToOne` — the side that owns the foreign key

```java
@Entity
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)   // many books -> one author
    @JoinColumn(name = "author_id")                        // the FK column in the books table
    private Author author;
}
```

SQL: `books(id, title, author_id REFERENCES authors(id))`.

* `@JoinColumn` names the FK column. `optional = false` → `NOT NULL`.
* ⚠️ **Default fetch of `@ManyToOne` is EAGER.** Almost always set `fetch = LAZY` (lesson 2 explains why).
* This is the **owning side**: changing `book.setAuthor(a)` is what actually changes `author_id`.

---

## 2. `@OneToMany(mappedBy = …)` — the inverse side (optional, read-only view)

```java
@Entity
public class Author {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;

    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Book> books = new ArrayList<>();
}
```

* `mappedBy = "author"` means "**the `author` field in `Book` owns this link — I'm just a mirror**".
  No extra column/table is created.
* **Changes to the inverse side alone are ignored by the database:**

```java
author.getBooks().add(book);   // book.author is still null  ->  author_id stays NULL / save fails
```

You must set the **owning** side. The safe habit is a helper method that keeps both sides in sync:

```java
public void addBook(Book book) {      // in Author
    books.add(book);
    book.setAuthor(this);
}
public void removeBook(Book book) {
    books.remove(book);
    book.setAuthor(null);
}
```

> Do you even need the `@OneToMany` side? **Often no.** A unidirectional `@ManyToOne` plus a repository query
> (`bookRepository.findByAuthorId(id)`) is simpler and avoids loading huge collections. Add the collection only
> when you really navigate from the parent.

---

## 3. The unidirectional `@OneToMany` trap

```java
@OneToMany                       // NO mappedBy, no @JoinColumn
private List<Book> books;
```

Hibernate invents a **join table** `authors_books` you didn't ask for. Adding `@JoinColumn(name="author_id")`
avoids the table but makes Hibernate INSERT the book first and then UPDATE `author_id` (extra statements, and the
column can't be `NOT NULL`). **Prefer the bidirectional `mappedBy` form (or just `@ManyToOne`).**

---

## 4. Cascade and orphan removal — "when I save/delete the parent…"

```java
@OneToMany(mappedBy = "author", cascade = CascadeType.ALL, orphanRemoval = true)
```

| Option | Meaning |
|---|---|
| `PERSIST` | saving the author also saves new books in its list |
| `MERGE` | `save()` of a detached author also merges its books |
| `REMOVE` | deleting the author deletes its books |
| `ALL` | all of the above (+ `REFRESH`, `DETACH`) |
| `orphanRemoval = true` | a book **removed from the list** is deleted from the DB |

```java
Author a = authorRepository.findById(1L).orElseThrow();
a.removeBook(a.getBooks().get(0));      // with orphanRemoval=true -> DELETE FROM books WHERE id=...
```

**When to cascade:** only for a **true parent→child ownership** (Order → OrderLines, Author → its Books it fully
controls). The child's lifecycle is inside the parent.

**Never** put `CascadeType.ALL` / `REMOVE` on:
* `@ManyToOne` (deleting one book would delete the author and *all their other books*)
* `@ManyToMany` (deleting one student would delete shared courses)

---

## 5. `@OneToOne`

```java
@Entity
public class Author {
    @OneToOne(mappedBy = "author", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private AuthorProfile profile;
}

@Entity
public class AuthorProfile {
    @Id private Long id;                       // same value as the author's id
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId                                    // share the primary key -> no extra id column
    @JoinColumn(name = "id")
    private Author author;
    private String bio;
}
```

* Default fetch of `@OneToOne` is also **EAGER**; the inverse (`mappedBy`) side often can't really be lazy, which
  is another reason `@MapsId` on the owning side is the clean way.
* Ask yourself first: *does this need to be a separate table at all?* Often a few columns on the main entity
  (or an `@Embeddable`) is simpler.

---

## 6. `@ManyToMany` — and why you usually shouldn't

```java
@Entity
public class Student {
    @ManyToMany
    @JoinTable(name = "enrollments",
               joinColumns = @JoinColumn(name = "student_id"),
               inverseJoinColumns = @JoinColumn(name = "course_id"))
    private Set<Course> courses = new HashSet<>();      // Set, not List!
}

@Entity
public class Course {
    @ManyToMany(mappedBy = "courses")
    private Set<Student> students = new HashSet<>();
}
```

Rules if you use it: **use `Set`** (with a `List`, removing one element makes Hibernate delete *all* rows of that
student in the join table and re-insert the rest), never cascade `REMOVE`, add/remove through helper methods.

**The better design: promote the join table to an entity** — real relationships almost always grow extra data
(enrolled-at date, grade, status):

```java
@Entity
public class Enrollment {
    @Id @GeneratedValue private Long id;
    @ManyToOne(fetch = LAZY, optional = false) private Student student;
    @ManyToOne(fetch = LAZY, optional = false) private Course course;
    private LocalDate enrolledAt;
    private String grade;
}
```
Now it is just two `@ManyToOne`s — simple, queryable, and extensible.

---

## 7. Defaults you must memorise

| Annotation | Default fetch |
|---|---|
| `@ManyToOne` | **EAGER** ⚠️ |
| `@OneToOne` | **EAGER** ⚠️ |
| `@OneToMany` | LAZY |
| `@ManyToMany` | LAZY |

Rule: **make every association `LAZY`** and load what you need explicitly (lesson 2).

---

## 8. Five classic mistakes

1. **JSON infinite recursion** — returning entities from a controller: `author → books → book.author → books …`
   → `StackOverflowError`. Return **DTOs** (you already learned why in Phase 2).
2. **Lombok `@Data` / `@ToString` / `@EqualsAndHashCode` on entities** — `toString()` walks the collections
   (triggers lazy loading, or loops forever between both sides). Write only the getters you need, or exclude the
   association fields.
3. **`equals/hashCode` on entities in a `HashSet`** — if `hashCode` uses the generated `id`, the hash changes when the
   id is assigned on `save()`. Safe pattern: `equals` by `id` (when not null), `hashCode` = a constant such as
   `getClass().hashCode()`; or use a natural business key.
4. **Forgetting the owning side** (section 2) — `author.getBooks().add(b)` alone saves nothing.
5. **`CascadeType.ALL` everywhere** — see section 4.

---

## 9. See the SQL (do this, it teaches more than reading)

```yaml
# application.yaml (backend/ playground)
spring:
  jpa:
    show-sql: true
    properties:
      hibernate:
        format_sql: true
logging:
  level:
    org.hibernate.orm.jdbc.bind: trace      # show bound parameters
```

Save an author with 2 books and read the statements: you should see 1 `insert into authors` then 2
`insert into books (..., author_id)`. Then call `removeBook` and watch the `delete`.

## 10. 🧪 A test that proves it (`@DataJpaTest`)

```java
@DataJpaTest
class AuthorRepositoryTest {

    @Autowired AuthorRepository authors;
    @Autowired TestEntityManager em;

    @Test
    void cascadesAndOrphanRemoval() {
        Author a = new Author("Orwell");
        a.addBook(new Book("1984"));
        a.addBook(new Book("Animal Farm"));
        authors.saveAndFlush(a);                         // INSERT author + 2 books
        em.clear();                                      // forget the objects -> next read hits the DB

        Author loaded = authors.findById(a.getId()).orElseThrow();
        assertThat(loaded.getBooks()).hasSize(2);

        loaded.removeBook(loaded.getBooks().get(0));
        authors.saveAndFlush(loaded);                    // orphanRemoval -> DELETE one book
        em.clear();

        assertThat(authors.findById(a.getId()).orElseThrow().getBooks()).hasSize(1);
    }
}
```
(`@DataJpaTest` uses an in-memory H2 by default, or Testcontainers PostgreSQL as in your Phase 7 notes.)

---

## ✍️ Practice in `backend/`

Build the library domain:

1. `Author` ←1—*→ `Book` (bidirectional, `LAZY`, helper methods, `cascade = ALL`, `orphanRemoval = true`).
2. `Book` ←1—*→ `Review` (a book's reviews; no reviews without a book).
3. `Student` and `Course` with an **`Enrollment` entity** (not `@ManyToMany`) holding `enrolledAt` and `grade`.
4. Controllers return **DTOs** (`AuthorResponse` with a list of book titles) — never the entities.
5. Turn on `show-sql` and write down how many SQL statements `GET /authors` produces for 5 authors with 3 books each.
   (Keep that number — lesson 2 is about why it's surprising.)
6. Write the `@DataJpaTest` above, plus one that proves a book cannot exist without an author.

## ❓ Check yourself

1. In a one-to-many relationship, which table holds the foreign key?
2. What does `mappedBy` tell JPA?
3. You call `author.getBooks().add(book)` and `save(author)` — `author_id` is NULL. Why, and how do you fix it?
4. What is the difference between `cascade = REMOVE` and `orphanRemoval = true`?
5. Why is `@ManyToMany` with a `List` a performance problem when you remove one element?
6. Why shouldn't you return entities directly from a REST controller when they have bidirectional links?
7. What are the default fetch types of `@ManyToOne` and `@OneToMany`, and what should you usually do about it?

<details><summary>Answers</summary>

1. The "many" side (`books.author_id`).
2. "This side is the inverse mirror; the field named in `mappedBy` on the other entity owns the foreign key" — no column/table is created here.
3. You changed only the inverse side. Set the owning side (`book.setAuthor(author)`), ideally via an `addBook` helper that does both.
4. `REMOVE` deletes children when the **parent** is deleted. `orphanRemoval` deletes a child when it is **removed from the parent's collection** (even if the parent stays).
5. Hibernate deletes all join-table rows for that owner and re-inserts the remaining ones; a `Set` (or a join entity) avoids it.
6. JSON serialisation loops (`author → books → author …`) and may trigger lazy loading; DTOs control exactly what is exposed.
7. `@ManyToOne` = EAGER, `@OneToMany` = LAZY. Make `@ManyToOne` (and `@OneToOne`) `LAZY` explicitly and load data deliberately.
</details>

**Next → [Lesson 2: Fetching strategies and the N+1 problem](README.md)**
