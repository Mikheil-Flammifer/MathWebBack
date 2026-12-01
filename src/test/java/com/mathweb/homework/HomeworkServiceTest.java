package com.mathweb.homework;

import com.mathweb.entity.User;
import com.mathweb.enums.ProblemType;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HomeworkServiceTest {
    @Mock HomeworkRepository homeworks;
    @Mock TeacherStudentRepository connections;
    @Mock UserRepository users;
    @Mock ProblemRepository problems;
    @Mock NotificationService notifications;
    @InjectMocks HomeworkService service;

    @Test
    void onlyTheAssignedStudentCanSubmitAndResultsAreStored() {
        HomeworkAssignment homework = assignment();
        when(homeworks.findForSubmission(5L, 3L)).thenReturn(Optional.empty());
        var answers = new HomeworkRequests.Submit(List.of(new HomeworkAnswer(7L, null, "1/2")));
        assertThatThrownBy(() -> service.submit(3L, 5L, answers)).isInstanceOf(ResourceNotFoundException.class);
        when(homeworks.findForSubmission(5L, 2L)).thenReturn(Optional.of(homework));
        var result = service.submit(2L, 5L, answers);
        assertThat(result.summary().correctCount()).isEqualTo(1);
        assertThat(homework.getSubmittedAt()).isNotNull();
        assertThat(homework.getAnswers()).singleElement().extracting(HomeworkGrader.Result::correct).isEqualTo(true);
        assertThatThrownBy(() -> service.submit(2L, 5L, answers)).isInstanceOf(BadRequestException.class);
        verify(notifications, times(1)).notify(any(), any(), anyString(), anyString(), anyString());
    }

    @Test
    void oldQuestionSnapshotsDefaultToOnePoint() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var question = mapper.readValue("{\"problemId\":1,\"questionText\":\"Q\",\"type\":\"OPEN_ANSWER\",\"correctAnswer\":\"a\",\"options\":[]}", HomeworkQuestion.class);
        assertThat(question.scoreValue()).isEqualTo(1);
    }

    @Test
    void awardsOnlyThePointsOfCorrectAnswers() {
        HomeworkAssignment homework = assignment();
        homework.setQuestions(List.of(
                new HomeworkQuestion(7L, "Half?", null, ProblemType.NUMERIC, null, null, "0.5", null, null, null, List.of(), 3),
                new HomeworkQuestion(8L, "Choose", null, ProblemType.OPEN_ANSWER, null, null, "yes", null, null, null, List.of(), 7)));
        when(homeworks.findForSubmission(5L, 2L)).thenReturn(Optional.of(homework));
        var result = service.submit(2L, 5L, new HomeworkRequests.Submit(List.of(new HomeworkAnswer(7L, null, "1/2"), new HomeworkAnswer(8L, null, "no"))));
        assertThat(result.summary().score()).isEqualTo(3);
        assertThat(result.summary().totalPoints()).isEqualTo(10);
    }

    @Test
    void strangerCannotReadAndStudentViewDoesNotContainAnswerKey() throws Exception {
        HomeworkAssignment homework = assignment();
        // A fractional timestamp can contain the same digits as the correct answer.
        homework.setDueAt(Instant.parse("2030-01-01T00:00:00.500Z"));
        homework.setQuestions(List.of(homework.getQuestions().get(0),
                new HomeworkQuestion(8L, "Choose", null, ProblemType.MULTIPLE_CHOICE,
                        null, null, null, null, null, null,
                        List.of(new HomeworkQuestion.Option(10L, "One", null, true)))));
        when(homeworks.findById(5L)).thenReturn(Optional.of(homework));
        assertThatThrownBy(() -> service.get(3L, 5L)).isInstanceOf(ResourceNotFoundException.class);
        var detail = service.get(2L, 5L);
        assertThat(detail.results()).isNull();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        var questions = mapper.readTree(mapper.writeValueAsString(detail)).path("questions");
        assertThat(questions.findValues("correctAnswer")).isEmpty();
        assertThat(questions.findValues("tolerance")).isEmpty();
        assertThat(questions.findValues("correct")).isEmpty();
        assertThat(questions.toString()).doesNotContain("\"0.5\"");
    }

    private HomeworkAssignment assignment() {
        User teacher = User.builder().firstName("A").lastName("Teacher").build(); teacher.setId(1L);
        User student = User.builder().firstName("A").lastName("Student").build(); student.setId(2L);
        HomeworkQuestion q = new HomeworkQuestion(7L, "Half?", null, ProblemType.NUMERIC,
                null, null, "0.5", null, null, null, List.of());
        HomeworkAssignment h = HomeworkAssignment.builder().teacher(teacher).student(student).title("Practice")
                .questions(List.of(q)).dueAt(Instant.now().plusSeconds(3600)).build();
        h.setId(5L);
        return h;
    }
}
