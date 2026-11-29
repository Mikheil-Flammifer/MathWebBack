package com.mathweb.security;

import com.mathweb.dto.request.CreateProblemRequest;
import com.mathweb.dto.request.SubmitAnswerRequest;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import com.mathweb.enums.Role;
import com.mathweb.entity.User;
import com.mathweb.entity.Category;
import com.mathweb.entity.Problem;
import com.mathweb.entity.Quest;
import com.mathweb.repository.CategoryRepository;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.repository.QuestRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.service.ProblemService;
import com.mathweb.support.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemCatalogIT extends AbstractIntegrationTest {
    @Autowired ProblemService problems;
    @Autowired CategoryRepository categories;
    @Autowired UserRepository users;
    @Autowired ProblemRepository problemRepository;
    @Autowired QuestRepository quests;

    @AfterEach void clearSecurity() { SecurityContextHolder.clearContext(); }

    @Test
    void standaloneProblemCanBeTaggedFoundByEitherCategoryAndSolved() {
        Long algebra = categories.findBySlug("algebra").orElseThrow().getId();
        Long equations = categories.findBySlug("linear-equations").orElseThrow().getId();
        Long geometry = categories.findBySlug("geometry").orElseThrow().getId();
        User student = users.save(User.builder().firstName("Test").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        authenticate("ROLE_TEACHER");
        CreateProblemRequest request = new CreateProblemRequest();
        request.setQuestionText("A catalog question");
        request.setProblemType(ProblemType.NUMERIC);
        request.setDifficultyLevel(DifficultyLevel.LEVEL_2_ELEMENTARY);
        request.setCorrectAnswer("1/2");
        request.setCategoryIds(List.of(equations, geometry));
        Long id = problems.createProblem(request).getId();

        authenticate("ROLE_STUDENT");
        assertThat(problems.browse(student.getId(), algebra, DifficultyLevel.LEVEL_2_ELEMENTARY, null, "all", "all", 0, 20, "difficulty", false)
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, "all", "all", 0, 20, "category", false)
                .getContent()).anyMatch(p -> p.getId().equals(id));
        var detail = problems.getProblemById(id, student.getId());
        assertThat(detail.getQuestId()).isNull();
        assertThat(detail.getCorrectAnswer()).isNull();
        assertThat(detail.getCategories()).hasSize(2);
        assertThat(problems.browse(student.getId(), geometry, null, ProblemType.NUMERIC, "standalone", "unfinished", 0, 20, "created", true)
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, ProblemType.MULTIPLE_CHOICE, "all", "all", 0, 20, "created", true)
                .getContent()).noneMatch(p -> p.getId().equals(id));
        SubmitAnswerRequest answer = new SubmitAnswerRequest();
        answer.setProblemId(id);
        answer.setOpenAnswer("0.5");
        var result = problems.submitAnswer(answer, student.getId());
        assertThat(result.getCorrect()).isTrue();
        assertThat(result.getQuestCompleted()).isFalse();
        assertThat(problems.browse(student.getId(), geometry, null, null, "all", "completed", 0, 20, "created", true)
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, "all", "unfinished", 0, 20, "created", true)
                .getContent()).noneMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, "quest", "all", 0, 20, "created", true)
                .getContent()).noneMatch(p -> p.getId().equals(id));
        User other = users.save(User.builder().firstName("Other").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        assertThat(problems.browse(other.getId(), geometry, null, null, "all", "completed", 0, 20, "created", true)
                .getContent()).noneMatch(p -> p.getId().equals(id));
    }

    @Test
    void catalogHidesDraftsAndDoesNotRevealLockedQuestions() {
        User student = users.save(User.builder().firstName("Test").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        String slug = "test-" + UUID.randomUUID();
        Category category = categories.save(Category.builder().name(slug).slug(slug).build());
        Quest published = quests.save(Quest.builder().title("Published")
                .difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER).published(true).build());
        Quest draft = quests.save(Quest.builder().title("Draft")
                .difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER).published(false).build());
        Problem locked = problemRepository.save(Problem.builder().questionText("Secret locked question")
                .problemType(ProblemType.NUMERIC).difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER)
                .correctAnswer("1").category(category).categories(Set.of(category)).quest(published).build());
        Problem hidden = problemRepository.save(Problem.builder().questionText("Draft question")
                .problemType(ProblemType.NUMERIC).difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER)
                .correctAnswer("1").category(category).categories(Set.of(category)).quest(draft).build());
        authenticate("ROLE_STUDENT");
        var result = problems.browse(student.getId(), category.getId(), null, null, "all", "all", 0, 20, "difficulty", false).getContent();
        assertThat(result).noneMatch(p -> p.getId().equals(hidden.getId()));
        var entry = result.stream().filter(p -> p.getId().equals(locked.getId())).findFirst().orElseThrow();
        assertThat(entry.getLocked()).isTrue();
        assertThat(entry.getQuestionText()).isNull();
        assertThat(entry.getCorrectAnswer()).isNull();
    }

    private void authenticate(String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "test", null, List.of(new SimpleGrantedAuthority(role))));
    }
}
