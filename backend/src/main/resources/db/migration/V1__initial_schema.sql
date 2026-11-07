-- Initial schema: the tables the console app used to create in DatabaseManager.init().
-- Flyway runs each V<n>__*.sql file once, in order, and records it in flyway_schema_history.
-- Never edit a migration that has already run; add a new V2__..., V3__... file instead.

CREATE TABLE studenti (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    nume    VARCHAR(100) NOT NULL,
    prenume VARCHAR(100) NOT NULL
);

CREATE TABLE materii (
    nume VARCHAR(100) PRIMARY KEY
);

CREATE TABLE profesori (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    nume    VARCHAR(100) NOT NULL,
    prenume VARCHAR(100) NOT NULL,
    materie VARCHAR(100) NOT NULL,
    FOREIGN KEY (materie) REFERENCES materii (nume)
);

-- Deleting a student deletes their grades too (ON DELETE CASCADE)
CREATE TABLE note (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT          NOT NULL,
    materie    VARCHAR(100) NOT NULL,
    tip        VARCHAR(10)  NOT NULL,
    valoare    DOUBLE       NOT NULL CHECK (valoare BETWEEN 1 AND 10),
    FOREIGN KEY (student_id) REFERENCES studenti (id) ON DELETE CASCADE,
    FOREIGN KEY (materie) REFERENCES materii (nume)
);

-- Default subjects
INSERT INTO materii (nume) VALUES
    ('Matematica'), ('Informatica'), ('Romana'), ('Biologie'), ('Sport'), ('Religie'), ('Engleza');
