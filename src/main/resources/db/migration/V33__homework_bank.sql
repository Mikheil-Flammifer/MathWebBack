CREATE TABLE homework_templates (
    id BIGSERIAL PRIMARY KEY,
    teacher_id BIGINT NOT NULL REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    instructions TEXT,
    questions JSONB NOT NULL,
    category_id BIGINT REFERENCES categories(id),
    subcategory_id BIGINT REFERENCES categories(id),
    mixed_subcategories BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP
);
CREATE INDEX idx_homework_templates_teacher ON homework_templates (teacher_id, created_at DESC);
