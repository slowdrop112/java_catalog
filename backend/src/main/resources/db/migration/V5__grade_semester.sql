-- Which semester a grade counts for. Usually it follows from the date, but grades given after the closing date
-- to complete an incomplete semester (e.g. on 2 July for semester 2) need it stated explicitly.
-- REEXAM grades belong to no semester: they change the annual average.

ALTER TABLE grades ADD COLUMN semester INT NULL;

-- existing grades: semester from the date
UPDATE grades g
JOIN school_years sy ON g.given_on BETWEEN sy.start_date AND sy.end_date
SET g.semester = IF(g.given_on > sy.first_semester_end, 2, 1)
WHERE g.grade_type <> 'REEXAM';

ALTER TABLE grades ADD CONSTRAINT grade_semester_matches_type CHECK (
    (grade_type = 'REEXAM' AND semester IS NULL)
    OR (grade_type <> 'REEXAM' AND semester IN (1, 2))
);
