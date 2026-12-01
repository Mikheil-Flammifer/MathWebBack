package com.mathweb.homework;

import com.mathweb.dto.response.PageResponse;
import com.mathweb.entity.AnswerOption;
import com.mathweb.entity.Problem;
import com.mathweb.entity.User;
import com.mathweb.enums.NotificationType;
import com.mathweb.enums.Role;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.service.NotificationService;
import com.mathweb.util.PageUtil;
import com.mathweb.util.SanitizationUtil;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;

@Service
public class HomeworkService {
    private final HomeworkRepository homeworks;
    private final TeacherStudentRepository connections;
    private final UserRepository users;
    private final ProblemRepository problems;
    private final NotificationService notifications;

    public HomeworkService(HomeworkRepository homeworks, TeacherStudentRepository connections,
                           UserRepository users, ProblemRepository problems, NotificationService notifications) {
        this.homeworks = homeworks;
        this.connections = connections;
        this.users = users;
        this.problems = problems;
        this.notifications = notifications;
    }

    @Transactional
    public void invite(Long teacherId, Long studentId) {
        User teacher = user(teacherId);
        User student = user(studentId);
        if (student.getRole() != Role.STUDENT || !Boolean.TRUE.equals(student.getActive())
                || !Boolean.TRUE.equals(student.getEmailVerified())) {
            throw new BadRequestException("Student is not available");
        }
        if (connections.findByTeacherIdAndStudentId(teacherId, studentId).isPresent()) {
            throw new BadRequestException("An invitation or connection already exists");
        }
        connections.save(TeacherStudent.builder().teacher(teacher).student(student).accepted(false).build());
        notifications.notify(studentId, NotificationType.SYSTEM, "Teacher invitation",
                teacher.getFullName() + " invited you to connect for homework.", "/homework/invitations");
    }

    @Transactional
    public void accept(Long studentId, Long connectionId) {
        TeacherStudent connection = connections.findById(connectionId)
                .filter(c -> c.getStudent().getId().equals(studentId))
                .orElseThrow(() -> new ResourceNotFoundException("Invitation", connectionId));
        connection.setAccepted(true);
    }

    @Transactional
    public void removeConnection(Long callerId, Long connectionId) {
        TeacherStudent connection = connections.findById(connectionId)
                .filter(c -> c.getStudent().getId().equals(callerId) || c.getTeacher().getId().equals(callerId))
                .orElseThrow(() -> new ResourceNotFoundException("Connection", connectionId));
        connections.delete(connection);
    }

    @Transactional(readOnly = true)
    public PageResponse<HomeworkViews.Connection> connections(Long userId, boolean teacher, int page, int size) {
        var pageable = page(page, size);
        var result = teacher ? connections.findByTeacherId(userId, pageable) : connections.findByStudentId(userId, pageable);
        return PageUtil.toPageResponse(result, c -> new HomeworkViews.Connection(c.getId(), c.getTeacher().getId(),
                c.getTeacher().getFullName(), c.getStudent().getId(), c.getStudent().getFullName(),
                c.isAccepted(), c.getCreatedAt()));
    }

    @Transactional
    public HomeworkViews.Detail create(Long teacherId, HomeworkRequests.Create request) {
        if (!connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(teacherId, request.studentId())) {
            throw new BadRequestException("The student must accept your invitation first");
        }
        if (request.dueAt() != null && !request.dueAt().isAfter(Instant.now())) {
            throw new BadRequestException("Due date must be in the future");
        }
        if (new HashSet<>(request.problemIds()).size() != request.problemIds().size()) {
            throw new BadRequestException("A problem can only appear once in a homework assignment");
        }
        String title = SanitizationUtil.cleanText(request.title());
        if (title == null || title.isBlank()) throw new BadRequestException("Homework title is required");
        List<HomeworkQuestion> questions = request.problemIds().stream().map(id -> snapshot(problems.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Problem", id)))).toList();
        HomeworkAssignment homework = homeworks.save(HomeworkAssignment.builder()
                .teacher(user(teacherId)).student(user(request.studentId()))
                .title(title)
                .instructions(SanitizationUtil.cleanText(request.instructions()))
                .dueAt(request.dueAt()).questions(questions).build());
        notifications.notify(request.studentId(), NotificationType.SYSTEM, "New homework",
                "You have a new homework assignment: " + homework.getTitle(), "/homework/" + homework.getId());
        return detail(homework);
    }

    @Transactional(readOnly = true)
    public PageResponse<HomeworkViews.Summary> list(Long userId, boolean teacher, int page, int size) {
        var pageable = page(page, size);
        var result = teacher ? homeworks.findByTeacherId(userId, pageable) : homeworks.findByStudentId(userId, pageable);
        return PageUtil.toPageResponse(result, this::summary);
    }

    @Transactional(readOnly = true)
    public HomeworkViews.Detail get(Long callerId, Long id) {
        return detail(accessible(callerId, id));
    }

    @Transactional
    public HomeworkViews.Detail submit(Long studentId, Long id, HomeworkRequests.Submit request) {
        HomeworkAssignment homework = homeworks.findForSubmission(id, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Homework", id));
        if (homework.getSubmittedAt() != null) throw new BadRequestException("Homework has already been submitted");
        var results = HomeworkGrader.grade(homework.getQuestions(), request.answers());
        homework.setAnswers(results);
        homework.setCorrectCount((int) results.stream().filter(HomeworkGrader.Result::correct).count());
        homework.setSubmittedAt(Instant.now());
        notifications.notify(homework.getTeacher().getId(), NotificationType.SYSTEM, "Homework submitted",
                "A student submitted homework: " + homework.getTitle(), "/homework/" + id);
        return detail(homework);
    }

    @Transactional
    public HomeworkViews.Detail feedback(Long teacherId, Long id, String feedback) {
        HomeworkAssignment homework = homeworks.findById(id)
                .filter(h -> h.getTeacher().getId().equals(teacherId))
                .orElseThrow(() -> new ResourceNotFoundException("Homework", id));
        if (homework.getSubmittedAt() == null) throw new BadRequestException("Homework has not been submitted");
        String cleaned = SanitizationUtil.cleanText(feedback);
        if (cleaned == null || cleaned.isBlank()) throw new BadRequestException("Feedback is required");
        homework.setTeacherFeedback(cleaned);
        notifications.notify(homework.getStudent().getId(), NotificationType.SYSTEM, "Homework feedback",
                "Your teacher left feedback on: " + homework.getTitle(), "/homework/" + id);
        return detail(homework);
    }

    private HomeworkAssignment accessible(Long userId, Long id) {
        return homeworks.findById(id)
                .filter(h -> h.getTeacher().getId().equals(userId) || h.getStudent().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Homework", id));
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private static PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new BadRequestException("Invalid page or size");
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
    }

    private static HomeworkQuestion snapshot(Problem p) {
        List<HomeworkQuestion.Option> options = p.getAnswerOptions().stream()
                .sorted(java.util.Comparator.comparing(AnswerOption::getOrderIndex).thenComparing(AnswerOption::getId))
                .map(o -> new HomeworkQuestion.Option(o.getId(), o.getOptionText(), o.getOptionImagePath(), Boolean.TRUE.equals(o.getIsCorrect())))
                .toList();
        return new HomeworkQuestion(p.getId(), p.getQuestionText(), p.getQuestionImagePath(), p.getProblemType(),
                p.getEmbedType(), p.getEmbedRef(), p.getCorrectAnswer(), p.getAnswerTolerance(),
                p.getExplanation(), p.getExplanationImagePath(), options);
    }

    private HomeworkViews.Summary summary(HomeworkAssignment h) {
        boolean late = h.getDueAt() != null && (h.getSubmittedAt() == null ? Instant.now() : h.getSubmittedAt()).isAfter(h.getDueAt());
        return new HomeworkViews.Summary(h.getId(), h.getTitle(), h.getTeacher().getId(), h.getTeacher().getFullName(),
                h.getStudent().getId(), h.getStudent().getFullName(), h.getDueAt(), h.getSubmittedAt(), late,
                h.getCorrectCount(), h.getQuestions().size(), h.getCreatedAt(),
                h.getAnswers() == null ? null : h.getQuestions().stream().filter(q -> h.getAnswers().stream().anyMatch(a -> a.problemId().equals(q.problemId()) && a.correct())).mapToInt(HomeworkQuestion::scoreValue).sum(),
                h.getQuestions().stream().mapToInt(HomeworkQuestion::scoreValue).sum());
    }

    private HomeworkViews.Detail detail(HomeworkAssignment h) {
        List<HomeworkViews.Question> questions = h.getQuestions().stream().map(q -> new HomeworkViews.Question(
                q.problemId(), q.questionText(), q.questionImagePath(), q.type(), q.embedType(), q.embedRef(),
                q.options().stream().map(o -> new HomeworkViews.Option(o.id(), o.text(), o.imagePath())).toList(), q.scoreValue())).toList();
        return new HomeworkViews.Detail(summary(h), h.getInstructions(), questions, h.getAnswers(), h.getTeacherFeedback());
    }
}
