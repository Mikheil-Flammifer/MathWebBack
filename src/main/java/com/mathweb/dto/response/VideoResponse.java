package com.mathweb.dto.response;

import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.VideoStatus;
import com.mathweb.dto.request.VideoChapterRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoResponse {

    private Long id;
    private String title;
    private String description;
    private String thumbnailPath;
    private String streamUrl;      // only set when the caller may watch
    private boolean free;
    private Long durationSeconds;
    private List<VideoChapterRequest> chapters;
    private Long fileSizeBytes;
    private VideoStatus status;
    private DifficultyLevel difficultyLevel;
    private Long viewCount;
    private Long questId;
    private String questTitle;
    private Long categoryId;
    private String categoryName;
    private Long parentCategoryId;
    private String parentCategoryName;
    private List<CategoryResponse> categories;
    private UploaderResponse uploadedBy;
    private long commentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
