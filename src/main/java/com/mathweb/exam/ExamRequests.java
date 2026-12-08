package com.mathweb.exam;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public final class ExamRequests {
    private ExamRequests() { }
    public record Item(@NotNull Long problemId, @NotBlank @Size(max=80) String domain,
                       @NotBlank @Size(max=100) String skill) { }
    public record Create(@NotNull Long studentId, @NotBlank @Size(max=200) String title,
                         @Pattern(regexp="SCHOOL|OLYMPIAD") @NotNull String track,
                         @Min(5) @Max(240) int durationMinutes, @Min(6) @Max(60) int questionCount,
                         @NotNull @Size(min=6,max=200) List<@Valid Item> items) { }
    public record Answer(@NotBlank String token, Long selectedOptionId, @Size(max=200) String text) { }
    public record Session(@NotBlank String token) { }
    public record AssignTemplate(@NotNull Long studentId) { }
    public record Finish(@NotNull Long attemptId, @Pattern(regexp="SUBMITTED|FULLSCREEN_EXIT|INTERRUPTED") @NotNull String reason) { }
}
