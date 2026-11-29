-- Do not discard existing problem tags that span more than one main category.
DO $$
DECLARE conflicts bigint;
BEGIN
    SELECT count(*) INTO conflicts FROM (
        SELECT tags.problem_id
        FROM (
            SELECT problem_id, category_id FROM problem_categories
            UNION
            SELECT id, category_id FROM problems WHERE category_id IS NOT NULL
        ) tags
        JOIN categories c ON c.id = tags.category_id
        GROUP BY tags.problem_id
        HAVING count(DISTINCT coalesce(c.parent_id, c.id)) > 1
    ) conflicts_by_problem;
    IF conflicts > 0 THEN
        RAISE EXCEPTION 'Cannot migrate: % problems have tags from more than one main category. Correct those assignments first.', conflicts;
    END IF;
END $$;

INSERT INTO problem_categories (problem_id, category_id)
SELECT id, category_id FROM problems WHERE category_id IS NOT NULL
ON CONFLICT DO NOTHING;

INSERT INTO problem_categories (problem_id, category_id)
SELECT pc.problem_id, c.parent_id FROM problem_categories pc
JOIN categories c ON c.id = pc.category_id WHERE c.parent_id IS NOT NULL
ON CONFLICT DO NOTHING;

CREATE TABLE video_categories (
    video_id BIGINT NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    PRIMARY KEY (video_id, category_id)
);
CREATE INDEX idx_video_categories_category ON video_categories (category_id, video_id);

INSERT INTO video_categories (video_id, category_id)
SELECT id, category_id FROM videos WHERE category_id IS NOT NULL;
INSERT INTO video_categories (video_id, category_id)
SELECT v.id, c.parent_id FROM videos v JOIN categories c ON c.id = v.category_id
WHERE c.parent_id IS NOT NULL ON CONFLICT DO NOTHING;
