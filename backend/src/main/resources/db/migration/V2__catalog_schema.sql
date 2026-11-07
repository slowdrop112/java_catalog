-- Full catalog schema, replacing the console-era tables from V1 (their test data is dropped on purpose).
-- Foreign keys use MySQL's default ON DELETE RESTRICT everywhere: grades, absences and students are
-- an official record and are never deleted, so the database refuses deletes that would orphan them.

DROP TABLE note;
DROP TABLE profesori;
DROP TABLE studenti;
DROP TABLE materii;

-- 2026 = school year 2026-2027. closing_date: annual averages and outcomes are computed on this day.
-- Between closing_date and end_date re-exams can still change outcomes; at end_date the year is finalized.
CREATE TABLE school_years (
    start_year            INT      PRIMARY KEY,
    start_date            DATE      NOT NULL,
    first_semester_end    DATE      NOT NULL,
    second_semester_start DATE      NOT NULL,
    closing_date          DATE      NOT NULL,
    end_date              DATE      NOT NULL,
    closed_at             TIMESTAMP NULL,
    finalized_at          TIMESTAMP NULL,
    CHECK (start_date < first_semester_end
        AND first_semester_end < second_semester_start
        AND second_semester_start < closing_date
        AND closing_date <= end_date)
);

-- Common data of every person. user_type says which profile table (students / teachers) holds the rest.
CREATE TABLE users (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    user_type  VARCHAR(10)  NOT NULL CHECK (user_type IN ('STUDENT', 'TEACHER')),
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    birth_date DATE         NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE students (
    user_id             INT PRIMARY KEY,
    father_initial      VARCHAR(5)  NOT NULL,
    registration_number VARCHAR(20) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE teachers (
    user_id INT PRIMARY KEY,
    active  BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE subjects (
    id   INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- Which subjects each teacher is qualified to teach ("at least one" is enforced by the service layer)
CREATE TABLE teacher_subjects (
    teacher_id INT NOT NULL,
    subject_id INT NOT NULL,
    PRIMARY KEY (teacher_id, subject_id),
    FOREIGN KEY (teacher_id) REFERENCES teachers (user_id),
    FOREIGN KEY (subject_id) REFERENCES subjects (id)
);

-- A class is a cohort + section (e.g. 2024-2028, "A"). Its name ("10A") is computed from the current
-- school year, so nothing has to change in the database when the class moves up a year.
CREATE TABLE classes (
    id                  INT AUTO_INCREMENT PRIMARY KEY,
    section             VARCHAR(2)   NOT NULL,
    specialization      VARCHAR(100) NOT NULL,
    start_year          INT          NOT NULL,
    end_year            INT          NOT NULL,
    homeroom_teacher_id INT          NOT NULL,
    UNIQUE (section, start_year),
    CHECK (end_year > start_year),
    FOREIGN KEY (homeroom_teacher_id) REFERENCES teachers (user_id)
);

-- Which class a student belongs to and for how long. A normal student has a single row for all of high school;
-- a class change, repeated year or transfer closes the current row and (if they stay) opens a new one.
CREATE TABLE enrollments (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    student_id   INT         NOT NULL,
    class_id     INT         NOT NULL,
    start_date   DATE        NOT NULL,
    start_reason VARCHAR(20) NOT NULL
        CHECK (start_reason IN ('ADMITTED', 'TRANSFERRED_IN', 'CHANGED_CLASS', 'REPEATING')),
    end_date     DATE        NULL,
    end_reason   VARCHAR(20) NULL
        CHECK (end_reason IN ('GRADUATED', 'TRANSFERRED_OUT', 'WITHDRAWN', 'CHANGED_CLASS', 'REPEATING')),
    -- 1 while the enrollment is open, NULL once it is closed. UNIQUE ignores NULLs,
    -- so this guarantees a student has at most one open enrollment.
    open_flag    TINYINT AS (IF(end_date IS NULL, 1, NULL)) STORED,
    UNIQUE (student_id, open_flag),
    CHECK ((end_date IS NULL) = (end_reason IS NULL)),
    CHECK (end_date IS NULL OR end_date >= start_date),
    FOREIGN KEY (student_id) REFERENCES students (user_id),
    FOREIGN KEY (class_id) REFERENCES classes (id)
);

-- Curriculum per class and school year, and who teaches each subject there.
-- The composite foreign key makes MySQL reject a teacher who is not qualified for the subject.
CREATE TABLE class_subjects (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    class_id    INT      NOT NULL,
    subject_id  INT      NOT NULL,
    school_year INT      NOT NULL,
    teacher_id  INT      NOT NULL,
    UNIQUE (class_id, subject_id, school_year),
    FOREIGN KEY (class_id) REFERENCES classes (id),
    FOREIGN KEY (school_year) REFERENCES school_years (start_year),
    FOREIGN KEY (teacher_id, subject_id) REFERENCES teacher_subjects (teacher_id, subject_id)
);

-- Grades are whole numbers; only averages have decimals (and are computed, not stored).
-- REEXAM = re-examination ("corigenta"); how it changes the annual average is a service-layer rule.
-- given_on = when the grade was earned (defaults to today, can be set); created_at = when it was entered.
CREATE TABLE grades (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT         NOT NULL,
    subject_id INT         NOT NULL,
    teacher_id INT         NOT NULL,
    score      INT         NOT NULL CHECK (score BETWEEN 1 AND 10),
    grade_type VARCHAR(10) NOT NULL CHECK (grade_type IN ('REGULAR', 'EXAM', 'REEXAM')),
    given_on   DATE        NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students (user_id),
    FOREIGN KEY (teacher_id, subject_id) REFERENCES teacher_subjects (teacher_id, subject_id)
);

CREATE TABLE absences (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT       NOT NULL,
    subject_id INT       NOT NULL,
    teacher_id INT       NOT NULL,
    absent_on  DATE      NOT NULL,
    excused    BOOLEAN   NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students (user_id),
    FOREIGN KEY (teacher_id, subject_id) REFERENCES teacher_subjects (teacher_id, subject_id)
);
