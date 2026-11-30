CREATE TABLE video_chapters (
    video_id BIGINT NOT NULL REFERENCES videos(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    start_seconds BIGINT NOT NULL CHECK (start_seconds >= 0),
    PRIMARY KEY (video_id, start_seconds)
);
