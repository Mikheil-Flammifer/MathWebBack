package com.mathweb.homework;

import com.mathweb.entity.Category;
import com.mathweb.entity.User;
import com.mathweb.entity.Problem;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.CategoryRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HomeworkBankServiceTest {
    @Mock HomeworkTemplateRepository templates;
    @Mock HomeworkRepository assignments;
    @Mock TeacherStudentRepository connections;
    @Mock UserRepository users;
    @Mock CategoryRepository categories;
    @Mock NotificationService notifications;
    @Mock ProblemRepository problems;
    HomeworkBankService service;

    @BeforeEach void setup() { service = new HomeworkBankService(templates, assignments, connections, users, categories, notifications, problems); }
    private Category category(long id, String name, Category parent) {
        Category category = Category.builder().name(name).parent(parent).build(); category.setId(id); return category;
    }
    private HomeworkRequests.BankQuestion question(long... ids) {
        return new HomeworkRequests.BankQuestion("Half?", ProblemType.NUMERIC, "1/2", List.of(), java.util.Arrays.stream(ids).boxed().toList());
    }
    @Test void categorizesMixedSubcategoriesAndAssignsSnapshot() {
        Category root = category(1, "Algebra", null), a = category(2, "Fractions", root), b = category(3, "Equations", root);
        when(categories.findById(2L)).thenReturn(Optional.of(a)); when(categories.findById(3L)).thenReturn(Optional.of(b));
        when(categories.getReferenceById(1L)).thenReturn(root);
        User teacher = new User(); teacher.setId(8L); User student = new User(); student.setId(9L);
        when(users.findById(8L)).thenReturn(Optional.of(teacher));
        when(templates.save(any())).thenAnswer(inv -> { HomeworkTemplate t = inv.getArgument(0); t.setId(4L); return t; });
        var view = service.save(8L, new HomeworkRequests.SaveTemplate("Practice", null, List.of(question(2), question(3))));
        assertThat(view.categoryName()).isEqualTo("Algebra"); assertThat(view.mixedSubcategories()).isTrue();
        var captor = org.mockito.ArgumentCaptor.forClass(HomeworkTemplate.class); verify(templates).save(captor.capture());
        HomeworkTemplate template = captor.getValue();
        assertThat(template.getQuestions()).extracting(HomeworkQuestion::problemId).containsExactly(1L, 2L);
        when(templates.findByIdAndTeacherId(4L, 8L)).thenReturn(Optional.of(template));
        when(connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(8L, 9L)).thenReturn(true);
        when(users.findById(9L)).thenReturn(Optional.of(student));
        when(assignments.save(any())).thenAnswer(inv -> { HomeworkAssignment a1 = inv.getArgument(0); a1.setId(10L); return a1; });
        assertThat(service.assign(8L, 4L, new HomeworkRequests.AssignTemplate(9L, null))).isEqualTo(10L);
        var saved = org.mockito.ArgumentCaptor.forClass(HomeworkAssignment.class); verify(assignments).save(saved.capture());
        assertThat(saved.getValue().getQuestions()).isEqualTo(template.getQuestions());
        assertThat(HomeworkGrader.grade(saved.getValue().getQuestions(), List.of(new HomeworkAnswer(1L, null, "0.5"), new HomeworkAnswer(2L, null, "1/2")))).allMatch(HomeworkGrader.Result::correct);
    }
    @Test void mixedMainCategoriesHaveNoSingleCategory() {
        Category a = category(1, "Algebra", null), b = category(2, "Geometry", null);
        when(categories.findById(1L)).thenReturn(Optional.of(a)); when(categories.findById(2L)).thenReturn(Optional.of(b));
        when(users.findById(8L)).thenReturn(Optional.of(new User())); when(templates.save(any())).thenAnswer(i -> i.getArgument(0));
        var result = service.save(8L, new HomeworkRequests.SaveTemplate("Mixed", null, List.of(question(1), question(2))));
        assertThat(result.categoryId()).isNull();
    }
    @Test void refusesUnownedTemplatesAndUnacceptedStudents() {
        when(templates.findByIdAndTeacherId(4L, 8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assign(8L, 4L, new HomeworkRequests.AssignTemplate(9L, null))).isInstanceOf(ResourceNotFoundException.class);
        when(templates.findByIdAndTeacherId(4L, 8L)).thenReturn(Optional.of(new HomeworkTemplate()));
        assertThatThrownBy(() -> service.assign(8L, 4L, new HomeworkRequests.AssignTemplate(9L, null))).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(assignments);
    }
    @Test void linkedProblemsAreSortedByDifficultyAndKeepTheirOwnPoints() {
        Category root = category(1, "Algebra", null);
        Problem hard = Problem.builder().questionText("Hard").problemType(ProblemType.OPEN_ANSWER).difficultyLevel(DifficultyLevel.LEVEL_3_INTERMEDIATE).correctAnswer("x").category(root).build(); hard.setId(11L);
        Problem easy = Problem.builder().questionText("Easy").problemType(ProblemType.OPEN_ANSWER).difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER).correctAnswer("y").category(root).build(); easy.setId(12L);
        when(problems.findById(11L)).thenReturn(Optional.of(hard)); when(problems.findById(12L)).thenReturn(Optional.of(easy));
        when(categories.getReferenceById(1L)).thenReturn(root); when(users.findById(8L)).thenReturn(Optional.of(new User()));
        when(templates.save(any())).thenAnswer(i -> i.getArgument(0));
        service.saveLinked(8L, new HomeworkRequests.SaveLinkedTemplate("Practice", null, List.of(new HomeworkRequests.ProblemScore(11L, 7), new HomeworkRequests.ProblemScore(12L, 2))));
        var saved = org.mockito.ArgumentCaptor.forClass(HomeworkTemplate.class); verify(templates).save(saved.capture());
        assertThat(saved.getValue().getQuestions()).extracting(HomeworkQuestion::problemId).containsExactly(12L, 11L);
        assertThat(saved.getValue().getQuestions()).extracting(HomeworkQuestion::scoreValue).containsExactly(2, 7);
    }
}
