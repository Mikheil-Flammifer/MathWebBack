CREATE TABLE IF NOT EXISTS exam_templates (
 code VARCHAR(40) PRIMARY KEY,
 title VARCHAR(200) NOT NULL,
 track VARCHAR(20) NOT NULL CHECK (track IN ('SCHOOL','OLYMPIAD')),
 duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 5 AND 240),
 question_count INTEGER NOT NULL CHECK (question_count BETWEEN 6 AND 60),
 pool JSONB NOT NULL,
 created_at TIMESTAMP NOT NULL DEFAULT NOW(),
 updated_at TIMESTAMP
);
