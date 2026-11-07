-- Demo data: the complete 2025-2026 school year of the 2025 cohort (then 9A and 9B), so averages, statuses and
-- rankings have a finished year to show. Per subject and semester: 3 regular grades and 1 exam, from the teacher
-- who taught the subject to the student's class that year (the class the student ended the year in).
-- Two students tell the story behind the demo enrollments:
--   Robert Pavel (22) is weak at Matematică, Informatică and Fizică -> 3 failed subjects -> repeats 9th grade;
--   Ștefan Munteanu (9) fails Fizică, passes the re-exam in July with an 8 -> promoted.
-- Ioana Lazăr (12) moved to 9A in February; her semester 1 grades at 9A's subjects stand for the difference
-- exams she took after the move.

INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, semester, given_on, created_at)
SELECT g.student_id, g.subject_id, g.teacher_id, g.score, g.grade_type, g.semester, g.given_on,
       TIMESTAMP(g.given_on, '13:00:00')
FROM (
    SELECT e.student_id,
           cs.subject_id,
           cs.teacher_id,
           s.n AS semester,
           -- grade 1-3 are regular, grade 4 is the exam (in December / May)
           IF(k.n = 4, 'EXAM', 'REGULAR') AS grade_type,
           DATE_ADD(IF(s.n = 1, '2025-09-22', '2026-02-16'),
                    INTERVAL (k.n - 1) * 28 + MOD(e.student_id + cs.subject_id, 5) DAY) AS given_on,
           CASE
               WHEN (e.student_id = 22 AND cs.subject_id IN (1, 2, 3)) OR (e.student_id = 9 AND cs.subject_id = 3)
                   THEN 3 + MOD(CRC32(CONCAT(e.student_id, '-', cs.subject_id, '-', s.n, '-', k.n, '-2025')), 2)
               ELSE 5 + MOD(CRC32(CONCAT(e.student_id, '-', cs.subject_id, '-', s.n, '-', k.n, '-2025')), 6)
           END AS score
    FROM enrollments e
    JOIN class_subjects cs ON cs.class_id = e.class_id AND cs.school_year = 2025
    CROSS JOIN (SELECT 1 AS n UNION ALL SELECT 2) s
    CROSS JOIN (SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4) k
    -- the class each student was in at the end of 2025-2026 (the day before the closing date)
    WHERE e.start_date <= '2026-06-14'
      AND (e.end_date IS NULL OR e.end_date > '2026-06-14')
) g;

-- Ștefan Munteanu's re-exam at Fizică (taught in 9A by Popescu in 2025-2026)
INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, semester, given_on, created_at)
VALUES (9, 3, 1, 8, 'REEXAM', NULL, '2026-07-02', '2026-07-02 10:00:00');
