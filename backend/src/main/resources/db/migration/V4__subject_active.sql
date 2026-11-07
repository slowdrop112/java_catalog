-- Subjects are never deleted (grades refer to them). A subject that is no longer taught is deactivated:
-- its grades stay, but it can no longer be added to a class's curriculum.
ALTER TABLE subjects ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
