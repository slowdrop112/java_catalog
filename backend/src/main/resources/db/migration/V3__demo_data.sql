-- Demo data: 2 cohorts x 2 classes, 6 teachers, 20 students, grades and absences for the current school year.
-- Includes one case of every kind of move: class change, transfer out, transfer in and repeated year.
-- Emails use the reserved .test domain, so they can never belong to a real person.

-- 2025-2026 was already closed and finalized before the system recorded annual results.
INSERT INTO school_years (start_year, start_date, first_semester_end, second_semester_start, closing_date, end_date,
                          closed_at, finalized_at) VALUES
    (2025, '2025-09-08', '2026-01-23', '2026-02-02', '2026-06-15', '2026-08-31', '2026-06-15 00:00:00', '2026-09-07 00:00:00'),
    (2026, '2026-09-07', '2027-01-22', '2027-02-01', '2027-06-15', '2027-08-31', NULL, NULL);

INSERT INTO subjects (id, name) VALUES
    (1, 'Matematică'), (2, 'Informatică'), (3, 'Fizică'), (4, 'Limba română'),
    (5, 'Limba engleză'), (6, 'Istorie'), (7, 'Latină');

-- Teachers: users 1-6
INSERT INTO users (id, user_type, first_name, last_name, email, birth_date) VALUES
    (1, 'TEACHER', 'Andrei',   'Popescu',    'andrei.popescu@catalog.test',    '1975-03-12'),
    (2, 'TEACHER', 'Elena',    'Ionescu',    'elena.ionescu@catalog.test',     '1982-07-25'),
    (3, 'TEACHER', 'Maria',    'Dumitrescu', 'maria.dumitrescu@catalog.test',  '1979-11-03'),
    (4, 'TEACHER', 'Ioana',    'Stan',       'ioana.stan@catalog.test',        '1988-02-17'),
    (5, 'TEACHER', 'Mihai',    'Georgescu',  'mihai.georgescu@catalog.test',   '1970-09-30'),
    (6, 'TEACHER', 'Cristina', 'Marin',      'cristina.marin@catalog.test',    '1985-05-08');

INSERT INTO teachers (user_id) VALUES (1), (2), (3), (4), (5), (6);

INSERT INTO teacher_subjects (teacher_id, subject_id) VALUES
    (1, 1), (1, 3),   -- Popescu: Matematică, Fizică
    (2, 2), (2, 1),   -- Ionescu: Informatică, Matematică
    (3, 4), (3, 7),   -- Dumitrescu: Limba română, Latină
    (4, 5),           -- Stan: Limba engleză
    (5, 6),           -- Georgescu: Istorie
    (6, 3);           -- Marin: Fizică

-- Students: users 7-26
INSERT INTO users (id, user_type, first_name, last_name, email, birth_date) VALUES
    (7,  'STUDENT', 'Alexandru', 'Popa',       'alexandru.popa@catalog.test',     '2010-04-14'),
    (8,  'STUDENT', 'Bianca',    'Radu',       'bianca.radu@catalog.test',        '2010-08-02'),
    (9,  'STUDENT', 'Ștefan',    'Munteanu',   'stefan.munteanu@catalog.test',    '2010-01-27'),
    (10, 'STUDENT', 'Daria',     'Ene',        'daria.ene@catalog.test',          '2010-11-19'),
    (11, 'STUDENT', 'Vlad',      'Constantin', 'vlad.constantin@catalog.test',    '2010-06-05'),
    (12, 'STUDENT', 'Ioana',     'Lazăr',      'ioana.lazar@catalog.test',        '2010-03-22'),
    (13, 'STUDENT', 'Matei',     'Dobre',      'matei.dobre@catalog.test',        '2010-09-11'),
    (14, 'STUDENT', 'Sara',      'Tudor',      'sara.tudor@catalog.test',         '2010-12-30'),
    (15, 'STUDENT', 'Andrei',    'Neagu',      'andrei.neagu@catalog.test',       '2010-05-16'),
    (16, 'STUDENT', 'Raluca',    'Cristea',    'raluca.cristea@catalog.test',     '2010-07-08'),
    (17, 'STUDENT', 'Tudor',     'Moldovan',   'tudor.moldovan@catalog.test',     '2010-02-03'),
    (18, 'STUDENT', 'Ana',       'Florea',     'ana.florea@catalog.test',         '2011-03-09'),
    (19, 'STUDENT', 'David',     'Barbu',      'david.barbu@catalog.test',        '2011-10-21'),
    (20, 'STUDENT', 'Elisa',     'Matei',      'elisa.matei@catalog.test',        '2011-01-15'),
    (21, 'STUDENT', 'Luca',      'Stoica',     'luca.stoica@catalog.test',        '2011-06-28'),
    (22, 'STUDENT', 'Robert',    'Pavel',      'robert.pavel@catalog.test',       '2010-08-19'),
    (23, 'STUDENT', 'Maria',     'Iordache',   'maria.iordache@catalog.test',     '2011-04-04'),
    (24, 'STUDENT', 'Sofia',     'Ilie',       'sofia.ilie@catalog.test',         '2011-09-13'),
    (25, 'STUDENT', 'Rareș',     'Toma',       'rares.toma@catalog.test',         '2011-12-01'),
    (26, 'STUDENT', 'Irina',     'Voicu',      'irina.voicu@catalog.test',        '2011-02-26');

INSERT INTO students (user_id, father_initial, registration_number) VALUES
    (7, 'I.', '2025001'), (8, 'M.', '2025002'), (9, 'C.', '2025003'), (10, 'A.', '2025004'),
    (11, 'G.', '2025005'), (12, 'D.', '2025006'), (13, 'V.', '2025007'), (14, 'R.', '2025008'),
    (15, 'P.', '2025009'), (16, 'F.', '2025010'), (17, 'L.', '2025011'), (22, 'O.', '2025012'),
    (18, 'S.', '2026001'), (19, 'N.', '2026002'), (20, 'T.', '2026003'), (21, 'E.', '2026004'),
    (23, 'B.', '2026005'), (24, 'H.', '2026006'), (25, 'C.', '2026007'), (26, 'M.', '2026008');

-- In 2026-2027 classes 1 and 2 are 10A and 10B, classes 3 and 4 are 9A and 9B.
INSERT INTO classes (id, section, specialization, start_year, end_year, homeroom_teacher_id) VALUES
    (1, 'A', 'Matematică-Informatică', 2025, 2029, 1),
    (2, 'B', 'Filologie',              2025, 2029, 3),
    (3, 'A', 'Matematică-Informatică', 2026, 2030, 2),
    (4, 'B', 'Filologie',              2026, 2030, 5);

INSERT INTO enrollments (student_id, class_id, start_date, start_reason, end_date, end_reason) VALUES
    -- 10A: five students since 9th grade
    (7, 1, '2025-09-08', 'ADMITTED', NULL, NULL),
    (8, 1, '2025-09-08', 'ADMITTED', NULL, NULL),
    (9, 1, '2025-09-08', 'ADMITTED', NULL, NULL),
    (10, 1, '2025-09-08', 'ADMITTED', NULL, NULL),
    (11, 1, '2025-09-08', 'ADMITTED', NULL, NULL),
    -- Ioana Lazăr moved from 9B to 9A in February 2026 (class change)
    (12, 2, '2025-09-08', 'ADMITTED', '2026-02-02', 'CHANGED_CLASS'),
    (12, 1, '2026-02-02', 'CHANGED_CLASS', NULL, NULL),
    -- 10B
    (13, 2, '2025-09-08', 'ADMITTED', NULL, NULL),
    (14, 2, '2025-09-08', 'ADMITTED', NULL, NULL),
    (15, 2, '2025-09-08', 'ADMITTED', NULL, NULL),
    (16, 2, '2025-09-08', 'ADMITTED', NULL, NULL),
    -- Tudor Moldovan left for another school this November (transfer out: no new row, history kept)
    (17, 2, '2025-09-08', 'ADMITTED', '2026-11-02', 'TRANSFERRED_OUT'),
    -- 9A
    (18, 3, '2026-09-07', 'ADMITTED', NULL, NULL),
    (19, 3, '2026-09-07', 'ADMITTED', NULL, NULL),
    (20, 3, '2026-09-07', 'ADMITTED', NULL, NULL),
    (21, 3, '2026-09-07', 'ADMITTED', NULL, NULL),
    -- Robert Pavel failed 9th grade in the 2025 cohort and repeats it in the 2026 cohort
    (22, 1, '2025-09-08', 'ADMITTED', '2026-08-31', 'REPEATING'),
    (22, 3, '2026-09-07', 'REPEATING', NULL, NULL),
    -- 9B
    (23, 4, '2026-09-07', 'ADMITTED', NULL, NULL),
    (24, 4, '2026-09-07', 'ADMITTED', NULL, NULL),
    (25, 4, '2026-09-07', 'ADMITTED', NULL, NULL),
    -- Irina Voicu came from another school in October (transfer in)
    (26, 4, '2026-10-05', 'TRANSFERRED_IN', NULL, NULL);

-- Curriculum and teacher per class and school year (note the Matematică teacher of class 1 changes in 2026)
INSERT INTO class_subjects (class_id, subject_id, school_year, teacher_id) VALUES
    (1, 1, 2025, 2), (1, 2, 2025, 2), (1, 3, 2025, 1), (1, 4, 2025, 3), (1, 5, 2025, 4),
    (2, 4, 2025, 3), (2, 7, 2025, 3), (2, 5, 2025, 4), (2, 6, 2025, 5), (2, 1, 2025, 1),
    (1, 1, 2026, 1), (1, 2, 2026, 2), (1, 3, 2026, 6), (1, 4, 2026, 3), (1, 5, 2026, 4),
    (2, 4, 2026, 3), (2, 7, 2026, 3), (2, 5, 2026, 4), (2, 6, 2026, 5), (2, 1, 2026, 2),
    (3, 1, 2026, 2), (3, 2, 2026, 2), (3, 3, 2026, 1), (3, 4, 2026, 3), (3, 5, 2026, 4),
    (4, 4, 2026, 3), (4, 7, 2026, 3), (4, 5, 2026, 4), (4, 6, 2026, 5), (4, 1, 2026, 1);

-- Up to 3 regular grades per student and subject this school year, from the teacher who teaches it to their class.
-- Scores are pseudo-random but deterministic (5-10): CRC32 hashes student/subject/grade number into a well-mixed
-- value, so different subjects get different grades. Andrei Neagu (15) is struggling at Matematică (3-4).
-- Grades dated before the student joined the class (transfer in) are skipped.
INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, given_on, created_at)
SELECT g.student_id, g.subject_id, g.teacher_id, g.score, 'REGULAR', g.given_on, TIMESTAMP(g.given_on, '14:00:00')
FROM (
    SELECT e.student_id,
           cs.subject_id,
           cs.teacher_id,
           e.start_date,
           DATE_ADD('2026-09-14', INTERVAL (k.n - 1) * 21 + MOD(e.student_id + cs.subject_id, 5) DAY) AS given_on,
           CASE
               WHEN e.student_id = 15 AND cs.subject_id = 1 THEN 3 + MOD(k.n, 2)
               ELSE 5 + MOD(CRC32(CONCAT(e.student_id, '-', cs.subject_id, '-', k.n)), 6)
           END AS score
    FROM enrollments e
    JOIN class_subjects cs ON cs.class_id = e.class_id AND cs.school_year = 2026
    CROSS JOIN (SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3) k
    WHERE e.end_date IS NULL
) g
WHERE g.given_on >= g.start_date;

-- Tudor Moldovan's grades before he left stay in the catalog
INSERT INTO grades (student_id, subject_id, teacher_id, score, grade_type, given_on, created_at) VALUES
    (17, 4, 3, 8, 'REGULAR', '2026-09-21', '2026-09-21 14:00:00'),
    (17, 7, 3, 7, 'REGULAR', '2026-10-12', '2026-10-12 14:00:00'),
    (17, 5, 4, 9, 'REGULAR', '2026-10-12', '2026-10-12 14:00:00');

INSERT INTO absences (student_id, subject_id, teacher_id, absent_on, excused, created_at) VALUES
    (8,  1, 1, '2026-09-21', FALSE, '2026-09-21 09:00:00'),
    (8,  3, 6, '2026-10-05', TRUE,  '2026-10-05 10:00:00'),
    (14, 6, 5, '2026-10-12', FALSE, '2026-10-12 11:00:00'),
    (15, 1, 2, '2026-09-28', FALSE, '2026-09-28 08:00:00'),
    (15, 1, 2, '2026-10-19', FALSE, '2026-10-19 08:00:00'),
    (19, 2, 2, '2026-10-19', FALSE, '2026-10-19 12:00:00'),
    (23, 4, 3, '2026-09-28', TRUE,  '2026-09-28 09:00:00'),
    (26, 5, 4, '2026-10-26', FALSE, '2026-10-26 10:00:00');
