ALTER TABLE problems ALTER COLUMN quest_id DROP NOT NULL;

CREATE TABLE problem_categories (
    problem_id BIGINT NOT NULL REFERENCES problems(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    PRIMARY KEY (problem_id, category_id)
);
CREATE INDEX idx_problem_categories_category ON problem_categories (category_id, problem_id);

INSERT INTO problem_categories (problem_id, category_id)
SELECT id, category_id FROM problems WHERE category_id IS NOT NULL;
