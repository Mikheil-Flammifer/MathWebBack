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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProblemCatalogIT extends AbstractIntegrationTest {
    @Autowired ProblemService problems;
    @Autowired CategoryRepository categories;
    @Autowired UserRepository users;
    @Autowired ProblemRepository problemRepository;
    @Autowired QuestRepository quests;
    @Autowired MockMvc mvc;

    @AfterEach void clearSecurity() { SecurityContextHolder.clearContext(); }

    @Test
    void staffOnlyProblemsAreHiddenFromStudentsButAvailableToTeachers() {
        User student = users.save(User.builder().firstName("Test").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        authenticate("ROLE_TEACHER");
        CreateProblemRequest request = new CreateProblemRequest();
        request.setQuestionText("Staff only"); request.setProblemType(ProblemType.OPEN_ANSWER);
        request.setDifficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER); request.setCorrectAnswer("yes");
        request.setCategoryIds(List.of(categories.findBySlug("algebra").orElseThrow().getId()));
        request.setStaffOnly(true);
        Long id = problems.createProblem(request).getId();
        assertThat(problems.getProblemById(id, student.getId()).getStaffOnly()).isTrue();
        authenticate("ROLE_STUDENT");
        assertThat(problems.browse(student.getId(), null, null, null, null, "all", "all", 0, 100, "created", true, "").getContent())
                .noneMatch(p -> p.getId().equals(id));
        assertThatThrownBy(() -> problems.getProblemById(id, student.getId())).isInstanceOf(ResourceNotFoundException.class);
        SubmitAnswerRequest answer = new SubmitAnswerRequest(); answer.setProblemId(id); answer.setOpenAnswer("yes");
        assertThatThrownBy(() -> problems.submitAnswer(answer, student.getId())).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void standaloneProblemCanBeTaggedFoundByEitherCategoryAndSolved() {
        Long algebra = categories.findBySlug("algebra").orElseThrow().getId();
        Long equations = categories.findBySlug("linear-equations").orElseThrow().getId();
        Long geometry = categories.findBySlug("quadratic-equations").orElseThrow().getId();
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
        assertThat(problems.browse(student.getId(), null, null, null, null, "all", "all", 0, 20, "created", true, " CATALOG QUESTION ")
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), null, null, null, null, "all", "all", 0, 20, "created", true, "no-such-question-xyz")
                .getContent()).isEmpty();
        assertThat(problems.browse(student.getId(), algebra, null, DifficultyLevel.LEVEL_2_ELEMENTARY, null, "all", "all", 0, 20, "difficulty", false, "")
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, null, "all", "all", 0, 20, "category", false, "")
                .getContent()).anyMatch(p -> p.getId().equals(id));
        var detail = problems.getProblemById(id, student.getId());
        assertThat(detail.getQuestId()).isNull();
        assertThat(detail.getCorrectAnswer()).isNull();
        assertThat(detail.getCategories()).hasSize(3);
        assertThat(problems.browse(student.getId(), geometry, null, null, ProblemType.NUMERIC, "standalone", "unfinished", 0, 20, "created", true, "")
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, ProblemType.MULTIPLE_CHOICE, "all", "all", 0, 20, "created", true, "")
                .getContent()).noneMatch(p -> p.getId().equals(id));
        SubmitAnswerRequest answer = new SubmitAnswerRequest();
        answer.setProblemId(id);
        answer.setOpenAnswer("0.5");
        var result = problems.submitAnswer(answer, student.getId());
        assertThat(result.getCorrect()).isTrue();
        assertThat(result.getQuestCompleted()).isFalse();
        assertThat(problems.browse(student.getId(), geometry, null, null, null, "all", "completed", 0, 20, "created", true, "")
                .getContent()).anyMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, null, "all", "unfinished", 0, 20, "created", true, "")
                .getContent()).noneMatch(p -> p.getId().equals(id));
        assertThat(problems.browse(student.getId(), geometry, null, null, null, "quest", "all", 0, 20, "created", true, "")
                .getContent()).noneMatch(p -> p.getId().equals(id));
        User other = users.save(User.builder().firstName("Other").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        assertThat(problems.browse(other.getId(), geometry, null, null, null, "all", "completed", 0, 20, "created", true, "")
                .getContent()).noneMatch(p -> p.getId().equals(id));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "a^2*b + b^2*(1/a + a)|b^2*a + b^2/a + a^2*b",
            "x^-n + x^(1/n) + x/(y+1)|x/(1+y) + x^(2/(2*n)) + 1/x^n"
    })
    void gradesEquivalentExpressionForAStandaloneProblem(String correct, String equivalent) {
        User student = users.save(User.builder().firstName("Test").lastName("Student")
                .email(UUID.randomUUID() + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        authenticate("ROLE_TEACHER");
        CreateProblemRequest request = new CreateProblemRequest();
        request.setQuestionText("Expand the expression");
        request.setProblemType(ProblemType.EXPRESSION);
        request.setDifficultyLevel(DifficultyLevel.LEVEL_2_ELEMENTARY);
        request.setCategoryIds(List.of(categories.findBySlug("algebra").orElseThrow().getId()));
        request.setCorrectAnswer("1/(a-a)");
        assertThatThrownBy(() -> problems.createProblem(request)).isInstanceOf(BadRequestException.class);
        request.setCorrectAnswer(correct);
        Long id = problems.createProblem(request).getId();

        authenticate("ROLE_STUDENT");
        assertThat(problems.getProblemById(id, student.getId()).getCorrectAnswer()).isNull();
        SubmitAnswerRequest answer = new SubmitAnswerRequest();
        answer.setProblemId(id);
        answer.setOpenAnswer(equivalent);
        assertThat(problems.submitAnswer(answer, student.getId()).getCorrect()).isTrue();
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
        var result = problems.browse(student.getId(), category.getId(), null, null, null, "all", "all", 0, 20, "difficulty", false, "").getContent();
        assertThat(result).noneMatch(p -> p.getId().equals(hidden.getId()));
        var entry = result.stream().filter(p -> p.getId().equals(locked.getId())).findFirst().orElseThrow();
        assertThat(entry.getLocked()).isTrue();
        assertThat(entry.getQuestionText()).isNull();
        assertThat(entry.getCorrectAnswer()).isNull();
    }

    @Test
    void multiCategoryFilterRequiresEverySelectedCategoryAcrossPages() throws Exception {
        String tag = UUID.randomUUID().toString();
        Category parent = categories.save(Category.builder().name("Group " + tag).slug("group-" + tag).build());
        Category a = categories.save(Category.builder().name("A " + tag).slug("a-" + tag).parent(parent).build());
        Category b = categories.save(Category.builder().name("B " + tag).slug("b-" + tag).parent(parent).build());
        Category c = categories.save(Category.builder().name("C " + tag).slug("c-" + tag).parent(parent).build());
        User student = users.save(User.builder().firstName("Test").lastName("Student")
                .email(tag + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        Problem all = catalogProblem("All", a, Set.of(a, b, c));
        Problem partial = catalogProblem("Partial", a, Set.of(a, b));
        Problem untagged = catalogProblem("Untagged", null, Set.of());
        authenticate("ROLE_STUDENT");

        assertThat(problems.browse(student.getId(), null, null, null, null, "all", "all", 0, 100, "created", true, "")
                .getContent()).anyMatch(p -> p.getId().equals(untagged.getId()));

        var allThree = problems.browse(student.getId(), null, List.of(a.getId(), b.getId(), c.getId()),
                null, null, "all", "all", 0, 1, "difficulty", false, "");
        assertThat(allThree.getTotalElements()).isEqualTo(1);
        assertThat(allThree.getContent()).extracting(p -> p.getId()).containsExactly(all.getId());
        mvc.perform(get("/api/problems").param("categoryIds", a.getId().toString(), b.getId().toString(), c.getId().toString())
                        .with(user(UserPrincipal.fromUser(student))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(all.getId()));
        var firstTwo = problems.browse(student.getId(), null, List.of(a.getId(), b.getId()),
                null, null, "all", "all", 0, 1, "difficulty", false, "");
        assertThat(firstTwo.getTotalElements()).isEqualTo(2);
        assertThat(firstTwo.getTotalPages()).isEqualTo(2);
        var secondPage = problems.browse(student.getId(), parent.getId(), List.of(a.getId(), b.getId()),
                null, null, "all", "all", 1, 1, "difficulty", false, "");
        assertThat(secondPage.getContent()).extracting(p -> p.getId()).containsExactly(partial.getId());
    }

    private Problem catalogProblem(String text, Category primary, Set<Category> tags) {
        return problemRepository.save(Problem.builder().questionText(text).problemType(ProblemType.NUMERIC)
                .difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER).correctAnswer("1")
                .category(primary).categories(tags).build());
    }

    @Test
    void rejectsProblemsAndFiltersWithDifferentMainCategories() {
        Long algebra = categories.findBySlug("linear-equations").orElseThrow().getId();
        Long geometry = categories.findBySlug("triangles").orElseThrow().getId();
        CreateProblemRequest request = new CreateProblemRequest();
        request.setQuestionText("Question");
        request.setProblemType(ProblemType.NUMERIC);
        request.setDifficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER);
        request.setCorrectAnswer("1");
        request.setCategoryIds(List.of(algebra, geometry));
        authenticate("ROLE_TEACHER");
        assertThatThrownBy(() -> problems.createProblem(request)).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("one main category");
        assertThatThrownBy(() -> problems.browse(1L, null, List.of(algebra, geometry), null, null,
                "all", "all", 0, 20, "difficulty", false, "")).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("one main category");
    }

    private void authenticate(String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "test", null, List.of(new SimpleGrantedAuthority(role))));
    }
}
