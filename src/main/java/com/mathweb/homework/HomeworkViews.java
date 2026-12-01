package com.mathweb.homework;

import com.mathweb.enums.EmbedType;
import com.mathweb.enums.ProblemType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class HomeworkViews {
    private HomeworkViews() { }

    public record Connection(Long id, Long teacherId, String teacherName, Long studentId,
                             String studentName, boolean accepted, LocalDateTime createdAt) { }
    public record Option(Long id, String text, String imagePath) { }
    public record Question(Long problemId, String questionText, String questionImagePath,
                           ProblemType type, EmbedType embedType, String embedRef, List<Option> options, int points) { }
    public record Summary(Long id, String title, Long teacherId, String teacherName, Long studentId,
                          String studentName, Instant dueAt, Instant submittedAt, boolean late,
                          Integer correctCount, int questionCount, LocalDateTime createdAt, Integer score, int totalPoints) { }
    public record Detail(Summary summary, String instructions, List<Question> questions,
                         List<HomeworkGrader.Result> results, String teacherFeedback) { }
    public record Template(Long id, String title, String instructions, int questionCount,
                           Long categoryId, String categoryName, Long subcategoryId, String subcategoryName,
                           boolean mixedSubcategories) { }
    public record TemplateDetail(Template summary, List<HomeworkQuestion> questions) { }
}
