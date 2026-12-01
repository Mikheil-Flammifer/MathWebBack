package com.mathweb.homework;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import com.mathweb.enums.ProblemType;

public final class HomeworkRequests {
    private HomeworkRequests() { }

    public record Invite(@NotNull @Positive Long studentId) { }
    public record Create(@NotNull @Positive Long studentId,
                         @NotBlank @Size(max = 200) String title,
                         @Size(max = 5000) String instructions,
                         Instant dueAt,
                         @NotEmpty @Size(max = 50) List<@NotNull @Positive Long> problemIds) { }
    public record Submit(@NotEmpty @Size(max = 50) List<@NotNull @Valid HomeworkAnswer> answers) { }
    public record Feedback(@NotBlank @Size(max = 5000) String text) { }
    public record BankOption(@NotBlank @Size(max = 2000) String text, boolean correct) { }
    public record BankQuestion(@NotBlank @Size(max = 10000) String questionText,
                               @NotNull ProblemType type,
                               @Size(max = 200) String correctAnswer,
                               @Size(max = 10) List<@Valid @NotNull BankOption> options,
                               @NotEmpty @Size(max = 50) List<@NotNull @Positive Long> categoryIds) { }
    public record SaveTemplate(@NotBlank @Size(max = 200) String title,
                               @Size(max = 5000) String instructions,
                               @NotEmpty @Size(max = 50) List<@Valid @NotNull BankQuestion> questions) { }
    public record AssignTemplate(@NotNull @Positive Long studentId, Instant dueAt) { }
    public record ProblemScore(@NotNull @Positive Long problemId, @NotNull @Min(1) @Max(10000) Integer points) { }
    public record SaveLinkedTemplate(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String instructions,
            @NotEmpty @Size(max = 50) List<@Valid @NotNull ProblemScore> problems) { }
}
