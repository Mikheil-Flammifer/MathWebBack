package com.mathweb.dto.response;

import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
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
public class ProblemResponse {

    private Long id;
    private Boolean staffOnly;
    private String questionText;
    private String questionImagePath;
    private ProblemType problemType;
    private DifficultyLevel difficultyLevel;
    private Integer orderIndex;
    private Integer xpReward;
    private Long questId;
    private Long categoryId;
    private String categoryName;
    private Long mainCategoryId;
    private String mainCategoryName;
    private List<CategoryResponse> categories;
    private Boolean locked;
    private LocalDateTime retryAvailableAt;
    private Integer hintCount;      // everyone: how many hints exist
    private Integer hintsUsed;
    private List<String> hints;     // staff only (students get revealed hints in the next checkpoint)

    // Answer options for MULTIPLE_CHOICE (isCorrect hidden from student)
    private List<AnswerOptionResponse> answerOptions;

    private Double answerTolerance;   // staff only

    private com.mathweb.enums.EmbedType embedType;
    private String embedRef;
    private String embedUrl;      // ready-to-use iframe src, or null

    // Only shown after attempts exhausted
    private String explanation;
    private String explanationImagePath;
    private String correctAnswer;
    private Long correctOptionId;      // MULTIPLE_CHOICE, only when the solution is revealed

    // Per-user state
    private Integer attemptsUsed;
    private Boolean solved;
    private Boolean answerRevealed;
}
