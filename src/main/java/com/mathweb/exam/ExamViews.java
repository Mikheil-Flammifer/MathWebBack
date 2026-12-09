package com.mathweb.exam;
import com.mathweb.homework.HomeworkAnswer;
import java.time.Instant;
import java.util.List;
public final class ExamViews {
    private ExamViews() { }
    public record Option(Long id, String text, String imagePath) { }
    public record Question(Long id, String text, String imagePath, String type, String domain,
                           String skill, int difficulty, List<Option> options) { }
    public record Attempt(Long id, int number, String status, Instant startedAt, Instant deadline,
                          Instant finishedAt, List<Question> questions, List<HomeworkAnswer> answers,
                          ExamDiagnostics.Report report) { }
    public record Summary(Long id, String title, String track, Long studentId, String studentName,
                          int durationMinutes, int questionCount, int allowedAttempts, String status) { }
    public record Detail(Summary exam, boolean teacher, List<Attempt> attempts, Instant serverNow) { }
    public record Started(Detail detail, String token) { }
    public record History(Long examId, String title, String track, Instant finishedAt, String status,
                          ExamDiagnostics.Report report) { }
    public record Template(String code, String title, String track, int durationMinutes,
                           int questionCount, int poolSize, List<String> domains) { }
}
