-- Example queries on the catalog schema, from simple to advanced.
-- Put the cursor on one query and press Ctrl+Enter: only that query runs, the result appears below.
-- Run the SET lines first; the @variables stay set for the whole console session.
USE catalog;

SET @school_year = 2026; -- school year 2026-2027
SET @class_id = 3;       -- 1 = 10A, 2 = 10B, 3 = 9A, 4 = 9B (in 2026-2027)
SET @student_id = 18;    -- Ana Florea; try 15 (Andrei Neagu, weak at Matematică) or 26 (Irina Voicu, transferred in)


-- ========== 1. Class catalog: every student, subject, grades, subject average and final average ==========
-- WITH = a named intermediate result; OVER (PARTITION BY ...) = an aggregate per student that keeps every row
WITH subject_averages AS (
    SELECT u.id AS student_id,
           CONCAT(u.last_name, ' ', st.father_initial, ' ', u.first_name) AS student,
           s.name AS subject,
           GROUP_CONCAT(g.score ORDER BY g.given_on SEPARATOR ', ') AS grades,
           AVG(g.score) AS average
    FROM enrollments e
    JOIN users u         ON u.id = e.student_id
    JOIN students st     ON st.user_id = e.student_id
    JOIN grades g        ON g.student_id = e.student_id
    JOIN subjects s      ON s.id = g.subject_id
    JOIN school_years sy ON sy.start_year = @school_year
    WHERE e.class_id = @class_id
      AND e.end_date IS NULL                                  -- students currently in the class
      AND g.given_on BETWEEN sy.start_date AND sy.end_date    -- only this school year's grades
    GROUP BY u.id, student, s.name
)
SELECT student,
       subject,
       grades,
       ROUND(average, 2) AS average,
       -- shown once per student, on their first row
       CASE WHEN ROW_NUMBER() OVER (PARTITION BY student_id ORDER BY subject) = 1
            THEN ROUND(AVG(average) OVER (PARTITION BY student_id), 2)
       END AS final_average
FROM subject_averages
ORDER BY student, subject;


-- ========== 2. Every student with their current class (the class name "10A" is computed) ==========
SELECT u.id,
       CONCAT(u.last_name, ' ', st.father_initial, ' ', u.first_name) AS student,
       st.registration_number,
       CONCAT(9 + @school_year - c.start_year, c.section) AS class_name,
       c.specialization
FROM enrollments e
JOIN students st ON st.user_id = e.student_id
JOIN users u     ON u.id = e.student_id
JOIN classes c   ON c.id = e.class_id
WHERE e.end_date IS NULL
ORDER BY class_name, u.last_name;


-- ========== 3. Search by name with LIKE (% = any characters; MySQL ignores case here) ==========
SELECT id, first_name, last_name, email
FROM users
WHERE user_type = 'STUDENT'
  AND (last_name LIKE 'm%' OR first_name LIKE 'm%');


-- ========== 4. Teachers and the subjects they can teach (many-to-many through teacher_subjects) ==========
SELECT CONCAT(u.first_name, ' ', u.last_name) AS teacher,
       GROUP_CONCAT(s.name ORDER BY s.name SEPARATOR ', ') AS subjects
FROM teachers t
JOIN users u             ON u.id = t.user_id
JOIN teacher_subjects ts ON ts.teacher_id = t.user_id
JOIN subjects s          ON s.id = ts.subject_id
GROUP BY t.user_id, teacher
ORDER BY teacher;


-- ========== 5. Classes with homeroom teacher and number of students (LEFT JOIN keeps empty classes) ==========
SELECT CONCAT(9 + @school_year - c.start_year, c.section) AS class_name,
       c.specialization,
       CONCAT(c.start_year, '-', c.end_year) AS cohort,
       CONCAT(u.first_name, ' ', u.last_name) AS homeroom_teacher,
       COUNT(e.id) AS students
FROM classes c
JOIN users u            ON u.id = c.homeroom_teacher_id
LEFT JOIN enrollments e ON e.class_id = c.id AND e.end_date IS NULL
GROUP BY c.id, u.id
ORDER BY class_name;


-- ========== 6. Curriculum of a class this year: who teaches what ==========
SELECT s.name AS subject, CONCAT(u.first_name, ' ', u.last_name) AS teacher
FROM class_subjects cs
JOIN subjects s ON s.id = cs.subject_id
JOIN users u    ON u.id = cs.teacher_id
WHERE cs.class_id = @class_id
  AND cs.school_year = @school_year
ORDER BY s.name;


-- ========== 7. All grades of one student, newest first, with the teacher who gave them ==========
SELECT s.name AS subject, g.score, g.grade_type, g.given_on, CONCAT(t.first_name, ' ', t.last_name) AS teacher
FROM grades g
JOIN subjects s ON s.id = g.subject_id
JOIN users t    ON t.id = g.teacher_id
WHERE g.student_id = @student_id
ORDER BY g.given_on DESC
LIMIT 10;


-- ========== 8. HAVING: subjects where a student's average is below 5 (re-exam candidates) ==========
-- WHERE filters rows before grouping, HAVING filters the groups
SELECT CONCAT(u.last_name, ' ', u.first_name) AS student, s.name AS subject, ROUND(AVG(g.score), 2) AS average
FROM grades g
JOIN users u    ON u.id = g.student_id
JOIN subjects s ON s.id = g.subject_id
GROUP BY u.id, s.id
HAVING AVG(g.score) < 5;


-- ========== 9. Ranking by general average across the school (RANK gives ties the same place) ==========
WITH subject_averages AS (
    SELECT g.student_id, g.subject_id, AVG(g.score) AS average
    FROM grades g
    JOIN school_years sy ON sy.start_year = @school_year
    WHERE g.given_on BETWEEN sy.start_date AND sy.end_date
    GROUP BY g.student_id, g.subject_id
)
SELECT RANK() OVER (ORDER BY AVG(sa.average) DESC) AS place,
       CONCAT(u.last_name, ' ', u.first_name) AS student,
       ROUND(AVG(sa.average), 2) AS general_average
FROM subject_averages sa
JOIN users u ON u.id = sa.student_id
GROUP BY sa.student_id, student
ORDER BY place;


-- ========== 10. Absences per student: total, excused, unexcused ==========
SELECT CONCAT(u.last_name, ' ', u.first_name) AS student,
       COUNT(*) AS total,
       SUM(a.excused) AS excused,
       SUM(NOT a.excused) AS unexcused
FROM absences a
JOIN users u ON u.id = a.student_id
GROUP BY u.id, student
ORDER BY unexcused DESC;


-- ========== 11. LEFT JOIN to find what is MISSING: current students with no absences ==========
SELECT CONCAT(u.last_name, ' ', u.first_name) AS student
FROM enrollments e
JOIN users u          ON u.id = e.student_id
LEFT JOIN absences a  ON a.student_id = e.student_id
WHERE e.end_date IS NULL
  AND a.id IS NULL
ORDER BY student;


-- ========== 12. Enrollment history: class changes, transfers, repeated years ==========
SELECT CONCAT(u.last_name, ' ', u.first_name) AS student,
       CONCAT(c.start_year, c.section) AS class_cohort,
       e.start_date, e.start_reason, e.end_date, e.end_reason
FROM enrollments e
JOIN users u   ON u.id = e.student_id
JOIN classes c ON c.id = e.class_id
WHERE e.student_id IN (SELECT student_id FROM enrollments WHERE start_reason <> 'ADMITTED' OR end_date IS NOT NULL)
ORDER BY student, e.start_date;


-- ========== 13. Structure of the database ==========
DESCRIBE grades;
SHOW CREATE TABLE enrollments;
SELECT version, description, installed_on, success FROM flyway_schema_history;


-- ========== 14. Rules enforced by the database: each of these MUST fail ==========
-- Commented out on purpose. Remove "-- " to try one; the error says which rule stopped it.

-- Score outside 1-10 (CHECK)
-- INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, given_on) VALUES (7, 1, 1, 11, 'REGULAR', '2026-11-06');

-- Teacher 2 (Ionescu) does not teach Istorie (composite foreign key to teacher_subjects)
-- INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, given_on) VALUES (7, 6, 2, 8, 'REGULAR', '2026-11-06');

-- A second open enrollment for the same student (UNIQUE on the generated open_flag column)
-- INSERT INTO enrollments (student_id, class_id, start_date, start_reason) VALUES (7, 2, '2026-11-06', 'CHANGED_CLASS');

-- Deleting a student who has grades (ON DELETE RESTRICT: the catalog is never erased)
-- DELETE FROM users WHERE id = 7;


-- ========== 15. Queries that CHANGE data ==========
-- Commented out on purpose. Golden rule: UPDATE and DELETE always need a WHERE, or they hit the whole table.
-- Tip: switch "Tx: Auto" to "Tx: Manual" in the toolbar to try them and then Rollback.

-- Excuse an absence
-- UPDATE absences SET excused = TRUE WHERE id = 1;

-- Add a grade (the teacher must teach that subject)
-- INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, given_on) VALUES (18, 1, 2, 9, 'REGULAR', CURDATE());
