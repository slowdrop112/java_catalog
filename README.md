# Catalog — School Grade Book REST API

A backend for a high-school grade book (in Romanian: *catalog școlar*): students, teachers, subjects, classes,
grades, absences, averages, rankings and the automatic end-of-year process (closing the year, re-exams, promotion,
repeating a year, graduation).

Built with **Spring Boot 4**, **Java 21**, **MySQL** and **Flyway**, and covered by **unit and integration tests**.
It started as a Java console application written for a Java course and was rebuilt as a layered REST API.

**Contents:** [1. Setup](#1-setup) · [2. Technologies](#2-technologies) ·
[3. Database schema](#3-database-schema) · [4. How it works](#4-how-it-works)

---

## 1. Setup

**You need:** JDK 21, MySQL 8+ running on `localhost:3306`, and Git. IntelliJ IDEA is optional. Maven is not
needed, because the project includes the Maven Wrapper (`mvnw`).

**1. Clone** the repository and go to `backend/`.

**2. MySQL user** (optional; `root` works too). The database itself is created on the first start, and Flyway
builds the tables and the demo data:

```sql
CREATE USER 'catalog'@'localhost' IDENTIFIED BY 'your-password';
GRANT ALL PRIVILEGES ON catalog.* TO 'catalog'@'localhost';
```

**3. Environment variables:**

| Variable | Default | Meaning |
|---|---|---|
| `CATALOG_DB_PASSWORD` | *(required)* | MySQL password |
| `CATALOG_DB_USER` | `root` | MySQL user |
| `CATALOG_DB_URL` | `jdbc:mysql://localhost:3306/catalog?createDatabaseIfNotExist=true` | Database address |
| `CATALOG_TODAY` | today | Runs the app as if it were that day |

**4. Run** (PowerShell; on macOS/Linux use `export` and `./mvnw`):

```powershell
$env:CATALOG_DB_USER = "catalog"; $env:CATALOG_DB_PASSWORD = "your-password"; $env:CATALOG_TODAY = "2026-11-09"
.\mvnw.cmd spring-boot:run
```

Then open <http://localhost:8080/api/classes>. The demo data is set in school year 2026–2027, hence
`CATALOG_TODAY`. Ready-made requests for every endpoint are in [`backend/http`](backend/http).

**5. Tests** use a separate database, `catalog_test`, ideally with its own MySQL user
(`GRANT ALL PRIVILEGES ON catalog_test.* ...`). Set `CATALOG_DB_USER` and `CATALOG_DB_PASSWORD` to that user, then
run `.\mvnw.cmd test`. Expected result: 38 tests passed.

To reset the demo data, run `DROP DATABASE catalog;` and restart.

---

## 2. Technologies

| Area | Technology |
|---|---|
| Language | **Java 21** (records, text blocks, `switch` expressions) |
| Framework | **Spring Boot 4.1** / Spring Framework 7: Web MVC, Data JPA, Validation, Scheduling |
| Persistence | **Hibernate 7** (JPA), **MySQL 8**, MySQL Connector/J |
| Database migrations | **Flyway 12** |
| Validation | Jakarta Bean Validation (Hibernate Validator) |
| JSON | Jackson 3 |
| Tests | **JUnit 6** (Jupiter), **AssertJ**, Spring **MockMvcTester**, Spring Boot Test |
| Build | **Maven** (with Maven Wrapper) |
| Tooling | IntelliJ IDEA, IntelliJ HTTP Client, Git |

---

## 3. Database schema

```mermaid
erDiagram
    users ||--o| students : "is a"
    users ||--o| teachers : "is a"
    teachers ||--o{ teacher_subjects : "is qualified for"
    subjects ||--o{ teacher_subjects : "can be taught by"
    teachers ||--o{ classes : "is homeroom teacher of"
    students ||--o{ enrollments : "has periods in"
    classes ||--o{ enrollments : "has students in"
    classes ||--o{ class_subjects : "studies"
    school_years ||--o{ class_subjects : "in"
    teacher_subjects ||--o{ class_subjects : "teacher + subject of"
    students ||--o{ grades : "receives"
    teacher_subjects ||--o{ grades : "teacher + subject of"
    students ||--o{ absences : "has"
    teacher_subjects ||--o{ absences : "teacher + subject of"

    users {
        int id PK
        varchar user_type "STUDENT or TEACHER"
        varchar first_name
        varchar last_name
        varchar email UK
        date birth_date
        timestamp created_at
    }
    students {
        int user_id PK, FK
        varchar father_initial
        varchar registration_number UK
    }
    teachers {
        int user_id PK, FK
        boolean active
    }
    subjects {
        int id PK
        varchar name UK
        boolean active
    }
    teacher_subjects {
        int teacher_id PK, FK
        int subject_id PK, FK
    }
    classes {
        int id PK
        varchar section "A, B, ..."
        varchar specialization
        int start_year "cohort, e.g. 2025"
        int end_year "e.g. 2029"
        int homeroom_teacher_id FK
    }
    enrollments {
        int id PK
        int student_id FK
        int class_id FK
        date start_date
        varchar start_reason
        date end_date "null = current class"
        varchar end_reason
    }
    school_years {
        int start_year PK "2026 = 2026-2027"
        date start_date
        date first_semester_end
        date second_semester_start
        date closing_date
        date end_date
        timestamp closed_at
        timestamp finalized_at
    }
    class_subjects {
        int id PK
        int class_id FK
        int subject_id FK
        int school_year FK
        int teacher_id FK
    }
    grades {
        int id PK
        int student_id FK
        int subject_id FK
        int teacher_id FK
        int score "1-10"
        varchar grade_type "REGULAR, EXAM, REEXAM"
        int semester "1, 2 or null"
        date given_on
        timestamp created_at
    }
    absences {
        int id PK
        int student_id FK
        int subject_id FK
        int teacher_id FK
        date absent_on
        boolean excused
        timestamp created_at
    }
```

`grades`, `absences` and `class_subjects` reference the pair `(teacher_id, subject_id)` in `teacher_subjects`
with a composite foreign key, so the database itself rejects a teacher working at a subject they are not qualified
for. See [4.2](#42-the-database) for the other rules the database enforces.

---

## 4. How it works

### 4.1 The project

The catalog models a Romanian high school. Students and teachers are users. A class is a cohort plus a letter
(the 2025–2029 cohort's "A"), so its name (9A, 10A...) is computed from the year. Each year a class has a
curriculum, which says who teaches what. Teachers give grades and record absences. The app computes averages,
rankings and each student's status, and closes the school year automatically. **Nothing is ever deleted**: students,
subjects and teachers who are no longer active are deactivated or keep their history.

```
backend/
├── http/                      requests for every endpoint, with expected status codes
├── src/main/java/ro/catalog/
│   ├── controller/            REST endpoints, error handler
│   ├── dto/                   JSON request / response shapes
│   ├── model/                 JPA entities
│   ├── repository/            Spring Data repositories
│   └── service/               business rules, average calculator, end-of-year job
├── src/main/resources/db/migration/   Flyway migrations V1-V6
└── src/test/java/ro/catalog/  unit and integration tests
```

### 4.2 The database

- **Inheritance:** `Student` and `Teacher` extend an abstract `User` (JPA `JOINED`). Common fields are stored in
  `users`, the specific ones in `students` / `teachers`.
- **Enrollments** keep each student's history. A class change, transfer, repeated year or graduation closes the
  current period with a reason; the current class is the one without an end date.
- **School years** hold the semester, closing and end dates. They change only through migrations.
- **Rules enforced by MySQL:** scores between 1 and 10 (`CHECK`); a teacher only grades a subject they are
  qualified for (composite foreign key); at most one current class per student (generated column + `UNIQUE`);
  unique emails and registration numbers; no deletes of referenced rows (`RESTRICT`). Date-dependent rules live in
  the services.
- **Flyway** applies the versioned SQL migrations on startup: the schema, a later change for subjects and another
  for semesters, plus demo data for 2025–2026 and 2026–2027.

### 4.3 The REST API

JSON over HTTP, with standard status codes (`200`, `201`, `204`, `400`, `404`, `409`). Errors use the RFC 9457
*problem details* format, and validation errors list the wrong fields.

| Resource | Endpoints |
|---|---|
| **Students** | `GET/POST /api/students` · `GET/PUT /api/students/{id}` · `GET /api/students/{id}/grades` · `/absences` · `/averages` · `/enrollments` · `POST /api/students/{id}/class-change` · `/departure` |
| **Teachers** | `GET/POST /api/teachers` · `GET/PUT /api/teachers/{id}` · `GET /api/teachers/{id}/classes` · `PUT /api/teachers/{id}/subjects` · `/active` |
| **Subjects** | `GET/POST /api/subjects` · `GET/PUT /api/subjects/{id}` · `GET /api/subjects/{id}/teachers` · `/classes` |
| **Classes** | `GET/POST /api/classes` · `GET /api/classes/{id}` · `/students` · `/subjects` · `/catalog` · `/ranking` · `PUT /api/classes/{id}/homeroom-teacher` · `PUT/DELETE /api/classes/{id}/subjects/{subjectId}` |
| **Grades & absences** | `POST /api/grades` · `PUT /api/grades/{id}` · `POST /api/absences` · `PUT /api/absences/{id}/excused` |
| **School years** | `GET /api/school-years` · `/current` · `/{startYear}` (read only) |

A grade or absence is accepted only from the teacher who taught that subject to the student's class on that date.

### 4.4 Grading rules

| | Rule |
|---|---|
| Semester | At least 3 regular grades + 1 exam; average = round(75% regular + 25% exam) |
| Year | round((semester 1 + semester 2) / 2); 5 passes; rounding is half up |
| Re-exam | For a failed subject: round((annual + re-exam) / 2) |
| Status | All passed → promoted · 1–2 failed → re-exam · 3+ failed → repeating · missing grades → incomplete |

The rules are pure functions in `AverageCalculator` and use `BigDecimal`, so 4.5 never becomes 4.4999.
Averages are computed from the grades, not stored.

### 4.5 The end of the school year

A nightly job (`SchoolYearJob`) **closes** the year on its closing date, which opens re-exams and lets missing
grades be completed. After the end date it **finalizes** the year: students who passed 12th grade graduate, and
those who did not pass repeat the year in the same letter's class of the next cohort. "Today" comes from an
injected `Clock`, so tests and `CATALOG_TODAY` can move it.

### 4.6 Architecture

```
HTTP ──► Controller ──► Service ──► Repository ──► MySQL
         (HTTP, DTOs)   (rules)     (Spring Data)
```

Controllers only handle HTTP. Services hold the rules and run multi-step changes in `@Transactional` methods.
DTOs (Java records with Bean Validation) define exactly what the API accepts and returns. `ApiExceptionHandler`
gives every error the same shape. Credentials come from environment variables.

### 4.7 Tests

- **27 unit tests** (`AverageCalculatorTest`) cover every grading rule, with no database.
- **11 integration tests** start the app against `catalog_test` with a movable clock, and roll back after each test.
  They cover the grade rules over HTTP and a whole end of year: closing, re-exam, completion, finalization.
