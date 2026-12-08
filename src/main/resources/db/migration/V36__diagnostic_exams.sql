CREATE TABLE exam_assignments (
 id BIGSERIAL PRIMARY KEY,
 teacher_id BIGINT NOT NULL REFERENCES users(id), student_id BIGINT NOT NULL REFERENCES users(id),
 title VARCHAR(200) NOT NULL, track VARCHAR(20) NOT NULL CHECK (track IN ('SCHOOL','OLYMPIAD')),
 duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 5 AND 240),
 question_count INTEGER NOT NULL CHECK (question_count BETWEEN 6 AND 60),
 allowed_attempts INTEGER NOT NULL DEFAULT 1 CHECK (allowed_attempts > 0), pool JSONB NOT NULL,
 created_at TIMESTAMP NOT NULL DEFAULT NOW(), updated_at TIMESTAMP
);
CREATE INDEX idx_exam_student ON exam_assignments(student_id, id DESC);
CREATE INDEX idx_exam_teacher ON exam_assignments(teacher_id, id DESC);
CREATE TABLE exam_attempts (
 id BIGSERIAL PRIMARY KEY, assignment_id BIGINT NOT NULL REFERENCES exam_assignments(id),
 attempt_number INTEGER NOT NULL, status VARCHAR(30) NOT NULL,
 session_token VARCHAR(100) NOT NULL, started_at TIMESTAMPTZ NOT NULL, deadline TIMESTAMPTZ NOT NULL,
 heartbeat_at TIMESTAMPTZ NOT NULL, finished_at TIMESTAMPTZ,
 questions JSONB NOT NULL, answers JSONB NOT NULL DEFAULT '[]', report JSONB,
 created_at TIMESTAMP NOT NULL DEFAULT NOW(), updated_at TIMESTAMP,
 UNIQUE(assignment_id, attempt_number)
);
CREATE UNIQUE INDEX idx_exam_one_active ON exam_attempts(assignment_id) WHERE status = 'ACTIVE';
