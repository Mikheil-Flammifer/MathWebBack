CREATE TABLE teacher_students (
    id BIGSERIAL PRIMARY KEY,
    teacher_id BIGINT NOT NULL REFERENCES users(id),
    student_id BIGINT NOT NULL REFERENCES users(id),
    accepted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP,
    CONSTRAINT uq_teacher_student UNIQUE (teacher_id, student_id),
    CONSTRAINT ck_teacher_student_different CHECK (teacher_id <> student_id)
);
CREATE INDEX idx_teacher_students_student ON teacher_students (student_id, accepted);

CREATE TABLE homework_assignments (
    id BIGSERIAL PRIMARY KEY,
    teacher_id BIGINT NOT NULL REFERENCES users(id),
    student_id BIGINT NOT NULL REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    instructions TEXT,
    due_at TIMESTAMP WITH TIME ZONE,
    questions JSONB NOT NULL,
    answers JSONB,
    submitted_at TIMESTAMP WITH TIME ZONE,
    correct_count INTEGER,
    teacher_feedback TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP
);
CREATE INDEX idx_homework_student ON homework_assignments (student_id, created_at DESC);
CREATE INDEX idx_homework_teacher ON homework_assignments (teacher_id, created_at DESC);
