package com.mathweb.exam;
import com.mathweb.entity.User;
import com.mathweb.exception.*;
import com.mathweb.homework.*;
import com.mathweb.repository.*;
import com.mathweb.service.NotificationService;
import org.junit.jupiter.api.*;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExamServiceTest {
    ExamRepository exams=mock(ExamRepository.class);
    ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    UserRepository users=mock(UserRepository.class);
    ExamService service=new ExamService(exams,mock(ExamTemplateRepository.class),attempts,mock(ProblemRepository.class),users,mock(TeacherStudentRepository.class),mock(NotificationService.class));
    ExamAssignment exam;
    ExamAttempt attempt;
    @BeforeEach void setup() {
        exam=new ExamAssignment(); exam.setId(1L); exam.setStudentId(2L); exam.setTeacherId(3L); exam.setTitle("Diagnostic"); exam.setTrack("SCHOOL");
        attempt=new ExamAttempt(); attempt.setId(4L); attempt.setAssignmentId(1L); attempt.setAttemptNumber(1); attempt.setSessionToken("secret");
        attempt.setStartedAt(Instant.now()); attempt.setHeartbeatAt(Instant.now()); attempt.setDeadline(Instant.now().plusSeconds(300));
        attempt.setQuestions(List.of(ExamDiagnosticsTest.question(10L,"algebra",3)));
        when(exams.lockById(1L)).thenReturn(Optional.of(exam)); when(exams.findById(1L)).thenReturn(Optional.of(exam));
        when(attempts.findByAssignmentIdOrderByAttemptNumberDesc(1L)).thenReturn(List.of(attempt));
        when(users.findById(2L)).thenReturn(Optional.of(User.builder().firstName("Student").lastName("Test").build()));
    }
    @Test void deadlineIsServerAuthoritativeAndLateAnswerCannotChangeScore() {
        attempt.setDeadline(Instant.now().minusSeconds(1));
        var result=service.answer(2L,1L,10L,new ExamRequests.Answer("secret",null,"4"));
        assertThat(result.attempts().getFirst().status()).isEqualTo("TIMED_OUT");
        assertThat(attempt.getAnswers()).isEmpty(); assertThat(attempt.getReport().percent()).isZero();
    }
    @Test void missingHeartbeatEndsAttemptAndCannotBeRevived() {
        attempt.setHeartbeatAt(Instant.now().minusSeconds(46)); service.heartbeat(2L,1L,"secret");
        assertThat(attempt.getStatus()).isEqualTo("INTERRUPTED");
        service.finish(2L,1L,4L,"SUBMITTED"); assertThat(attempt.getStatus()).isEqualTo("INTERRUPTED");
    }
    @Test void ownershipAndSessionAreEnforced() {
        assertThatThrownBy(()->service.get(9L,1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(()->service.retake(2L,1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(()->service.answer(2L,1L,10L,new ExamRequests.Answer("other",null,"4"))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(()->service.answer(2L,1L,99L,new ExamRequests.Answer("secret",null,"4"))).isInstanceOf(BadRequestException.class);
    }
    @Test void oldCloseRequestCannotTerminateNewAttempt() {
        service.finish(2L,1L,99L,"FULLSCREEN_EXIT");
        assertThat(attempt.getStatus()).isEqualTo("ACTIVE");
    }
    @Test void retakePreservesHistoryAndIsIdempotentAndCannotRestartActiveAttempt() {
        assertThatThrownBy(()->service.start(2L,1L)).isInstanceOf(BadRequestException.class);
        service.finish(2L,1L,4L,"FULLSCREEN_EXIT");
        assertThatThrownBy(()->service.start(2L,1L)).isInstanceOf(BadRequestException.class);
        service.retake(3L,1L); service.retake(3L,1L);
        assertThat(exam.getAllowedAttempts()).isEqualTo(2);
        assertThat(attempt.getStatus()).isEqualTo("FULLSCREEN_EXIT");
    }
    @Test void activeViewNeverIncludesAnswerKeyOrReport() throws Exception {
        var result=service.get(2L,1L);
        var mapper=new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        String json=mapper.writeValueAsString(result);
        assertThat(json).doesNotContain("correctAnswer","tolerance","explanation","sessionToken","secret");
        assertThat(result.attempts().getFirst().report()).isNull();
        assertThat(service.get(3L,1L).attempts().getFirst().questions()).isEmpty();
    }
}
