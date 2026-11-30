package com.mathweb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class VideoChapter {
    @Column(nullable = false, length = 255)
    private String title;
    @Column(name = "start_seconds", nullable = false)
    private long startSeconds;

    public VideoChapter(String title, long startSeconds) {
        this.title = title;
        this.startSeconds = startSeconds;
    }
}
