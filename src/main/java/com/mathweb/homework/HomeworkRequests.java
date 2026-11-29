package com.mathweb.homework;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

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
}
