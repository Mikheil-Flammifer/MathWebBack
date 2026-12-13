package com.mathweb.homework;

import com.mathweb.entity.Category;
import com.mathweb.entity.User;
import com.mathweb.enums.NotificationType;
import com.mathweb.enums.ProblemType;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.CategoryRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.entity.Problem;
import com.mathweb.entity.AnswerOption;
import com.mathweb.service.NotificationService;
import com.mathweb.util.AlgebraicAnswer;
import com.mathweb.util.AnswerChecker;
import com.mathweb.util.SanitizationUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
import java.util.stream.IntStream;

@Service
public class HomeworkBankService {
    private final HomeworkTemplateRepository templates;
    private final HomeworkRepository assignments;
    private final TeacherStudentRepository connections;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final NotificationService notifications;
    private final ProblemRepository problems;

    public HomeworkBankService(HomeworkTemplateRepository templates, HomeworkRepository assignments,
            TeacherStudentRepository connections, UserRepository users, CategoryRepository categories,
            NotificationService notifications, ProblemRepository problems) {
        this.templates = templates; this.assignments = assignments; this.connections = connections;
        this.users = users; this.categories = categories; this.notifications = notifications;
        this.problems = problems;
    }

    @Transactional
    public HomeworkViews.Template saveLinked(Long teacherId, HomeworkRequests.SaveLinkedTemplate request) {
        Set<Long> seen = new HashSet<>(), roots = new HashSet<>(), subs = new HashSet<>();
        boolean general = false;
        record Selected(Problem problem, int points) { }
        List<Selected> selected = new ArrayList<>();
        for (var item : request.problems()) {
            if (!seen.add(item.problemId())) throw new BadRequestException("A problem can only be selected once");
            Problem problem = problems.findById(item.problemId()).orElseThrow(() -> new ResourceNotFoundException("Problem", item.problemId()));
            boolean hasSub = false;
            var assigned = problem.getCategories().isEmpty() && problem.getCategory() != null ? Set.of(problem.getCategory()) : problem.getCategories();
            if (assigned.isEmpty()) throw new BadRequestException("Every selected problem must have a category");
            for (Category category : assigned) {
                if (category.getParent() == null) roots.add(category.getId());
                else { roots.add(category.getParent().getId()); subs.add(category.getId()); hasSub = true; }
            }
            if (!hasSub) general = true;
            selected.add(new Selected(problem, item.points()));
        }
        selected.sort(Comparator.comparing((Selected s) -> s.problem().getDifficultyLevel()).thenComparing(s -> s.problem().getId()));
        List<HomeworkQuestion> questions = selected.stream().map(s -> {
            Problem p = s.problem();
            List<HomeworkQuestion.Option> options = p.getAnswerOptions().stream()
                    .sorted(Comparator.comparing(AnswerOption::getOrderIndex).thenComparing(AnswerOption::getId))
                    .map(o -> new HomeworkQuestion.Option(o.getId(), o.getOptionText(), o.getOptionImagePath(), Boolean.TRUE.equals(o.getIsCorrect()))).toList();
            return new HomeworkQuestion(p.getId(), p.getQuestionText(), p.getQuestionImagePath(), p.getProblemType(),
                    p.getEmbedType(), p.getEmbedRef(), p.getCorrectAnswer(), p.getAnswerTolerance(), p.getExplanation(),
                    p.getExplanationImagePath(), options, s.points());
        }).toList();
        boolean mixedSubs = subs.size() > 1 || (general && !subs.isEmpty());
        HomeworkTemplate template = HomeworkTemplate.builder().teacher(user(teacherId))
                .title(cleanRequired(request.title(), "Homework title is required"))
                .instructions(SanitizationUtil.cleanText(request.instructions())).questions(questions)
                .category(roots.size() == 1 ? categories.getReferenceById(roots.iterator().next()) : null)
                .subcategory(roots.size() == 1 && !mixedSubs && subs.size() == 1 ? categories.getReferenceById(subs.iterator().next()) : null)
                .mixedSubcategories(roots.size() == 1 && mixedSubs).build();
        return view(templates.save(template));
    }

    @Transactional
    public HomeworkViews.Template save(Long teacherId, HomeworkRequests.SaveTemplate request) {
        Set<Long> roots = new HashSet<>();
        Set<Long> subs = new HashSet<>();
        boolean[] general = {false};
        List<HomeworkQuestion> questions = new ArrayList<>();
        for (var input : request.questions()) {
            boolean hasSub = false;
            for (Long categoryId : new HashSet<>(input.categoryIds())) {
                Category category = categories.findById(categoryId)
                        .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
                if (category.getParent() == null) roots.add(category.getId());
                else {
                    if (category.getParent().getParent() != null) throw new BadRequestException("Invalid subcategory");
                    roots.add(category.getParent().getId()); subs.add(category.getId()); hasSub = true;
                }
            }
            if (!hasSub) general[0] = true;
            String question = cleanRequired(input.questionText(), "Question is required");
            String answer = null;
            List<HomeworkQuestion.Option> options = List.of();
            if (input.type() == ProblemType.MULTIPLE_CHOICE) {
                if (input.options() == null || input.options().size() < 2 || input.options().stream().filter(HomeworkRequests.BankOption::correct).count() != 1)
                    throw new BadRequestException("Multiple choice needs at least two options and exactly one correct answer");
                options = IntStream.range(0, input.options().size()).mapToObj(i -> new HomeworkQuestion.Option(
                        (long) i + 1, cleanRequired(input.options().get(i).text(), "Option is required"), null, input.options().get(i).correct())).toList();
            } else {
                answer = cleanRequired(input.correctAnswer(), "Correct answer is required");
                if (input.type() == ProblemType.NUMERIC && AnswerChecker.acceptedAnswers(answer).stream().anyMatch(a -> AnswerChecker.parseNumber(a).isEmpty()))
                    throw new BadRequestException("Numeric answers must be numbers or fractions");
                if (input.type() == ProblemType.EXPRESSION && !AlgebraicAnswer.isValid(answer))
                    throw new BadRequestException("Enter a short algebraic expression, for example a^2*b + b^2/a");
            }
            questions.add(new HomeworkQuestion((long) questions.size() + 1, question, null, input.type(), null, null,
                    answer, null, null, null, options));
        }
        boolean mixedSubs = subs.size() > 1 || (general[0] && !subs.isEmpty());
        HomeworkTemplate template = HomeworkTemplate.builder().teacher(user(teacherId))
                .title(cleanRequired(request.title(), "Homework title is required"))
                .instructions(SanitizationUtil.cleanText(request.instructions())).questions(questions)
                .category(roots.size() == 1 ? categories.getReferenceById(roots.iterator().next()) : null)
                .subcategory(roots.size() == 1 && !mixedSubs && subs.size() == 1 ? categories.getReferenceById(subs.iterator().next()) : null)
                .mixedSubcategories(roots.size() == 1 && mixedSubs).build();
        return view(templates.save(template));
    }

    @Transactional(readOnly = true)
    public List<HomeworkViews.Template> list(Long teacherId) {
        return templates.findByTeacherIdOrderByCreatedAtDescIdDesc(teacherId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public HomeworkViews.TemplateDetail get(Long teacherId, Long templateId) {
        HomeworkTemplate template = templates.findByIdAndTeacherId(templateId, teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Homework template", templateId));
        return new HomeworkViews.TemplateDetail(view(template), template.getQuestions());
    }

    @Transactional
    public Long assign(Long teacherId, Long templateId, HomeworkRequests.AssignTemplate request) {
        HomeworkTemplate template = templates.findByIdAndTeacherId(templateId, teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Homework template", templateId));
        if (!connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(teacherId, request.studentId()))
            throw new BadRequestException("The student must accept your invitation first");
        if (request.dueAt() != null && !request.dueAt().isAfter(Instant.now()))
            throw new BadRequestException("Due date must be in the future");
        HomeworkAssignment assignment = assignments.save(HomeworkAssignment.builder()
                .teacher(user(teacherId)).student(user(request.studentId())).title(template.getTitle())
                .instructions(template.getInstructions()).questions(template.getQuestions()).dueAt(request.dueAt()).build());
        notifications.notify(request.studentId(), NotificationType.SYSTEM, "New homework",
                "You have a new homework assignment: " + assignment.getTitle(), "/homework/" + assignment.getId());
        return assignment.getId();
    }

    private User user(Long id) { return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id)); }
    private static String cleanRequired(String value, String message) {
        String clean = SanitizationUtil.cleanText(value);
        if (clean == null || clean.isBlank()) throw new BadRequestException(message);
        return clean;
    }
    private HomeworkViews.Template view(HomeworkTemplate t) {
        return new HomeworkViews.Template(t.getId(), t.getTitle(), t.getInstructions(), t.getQuestions().size(),
                t.getCategory() == null ? null : t.getCategory().getId(), t.getCategory() == null ? null : t.getCategory().getName(),
                t.getSubcategory() == null ? null : t.getSubcategory().getId(), t.getSubcategory() == null ? null : t.getSubcategory().getName(), t.isMixedSubcategories());
    }
}
