package com.mathweb.security;

import com.mathweb.entity.Problem;
import com.mathweb.entity.Quest;
import com.mathweb.entity.User;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import com.mathweb.enums.Role;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.homework.*;
import com.mathweb.repository.ProblemRepository;
import com.mathweb.repository.QuestRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HomeworkFlowIT extends AbstractIntegrationTest {
    @Autowired HomeworkService service;
    @Autowired UserRepository users;
    @Autowired QuestRepository quests;
    @Autowired ProblemRepository problems;
    @Autowired TeacherStudentRepository connections;

    @Test
    void invitationAssignmentSubmissionAndFeedbackArePrivateAndUseSnapshot() {
        User teacher = user(Role.TEACHER);
        User student = user(Role.STUDENT);
        User stranger = user(Role.STUDENT);
        Quest quest = quests.save(Quest.builder().title("Homework test")
                .difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER).build());
        Problem problem = problems.save(Problem.builder().quest(quest).questionText("What is half?")
                .problemType(ProblemType.NUMERIC).difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER)
                .correctAnswer("0.5").build());
        var request = new HomeworkRequests.Create(student.getId(), "Practice", null, null, List.of(problem.getId()));

        assertThatThrownBy(() -> service.create(teacher.getId(), request)).isInstanceOf(BadRequestException.class);
        service.invite(teacher.getId(), student.getId());
        Long invitation = connections.findByTeacherIdAndStudentId(teacher.getId(), student.getId()).orElseThrow().getId();
        assertThatThrownBy(() -> service.accept(stranger.getId(), invitation)).isInstanceOf(ResourceNotFoundException.class);
        service.accept(student.getId(), invitation);
        Long id = service.create(teacher.getId(), request).summary().id();
        assertThatThrownBy(() -> service.get(stranger.getId(), id)).isInstanceOf(ResourceNotFoundException.class);

        problem.setCorrectAnswer("9");
        problems.save(problem);
        assertThatThrownBy(() -> service.submit(stranger.getId(), id,
                new HomeworkRequests.Submit(List.of(new HomeworkAnswer(problem.getId(), null, "1/2")))))
                .isInstanceOf(ResourceNotFoundException.class);
        var result = service.submit(student.getId(), id,
                new HomeworkRequests.Submit(List.of(new HomeworkAnswer(problem.getId(), null, "1/2"))));
        assertThat(result.summary().correctCount()).isEqualTo(1);
        assertThat(result.results()).singleElement().extracting(HomeworkGrader.Result::correct).isEqualTo(true);
        assertThatThrownBy(() -> service.submit(student.getId(), id,
                new HomeworkRequests.Submit(List.of(new HomeworkAnswer(problem.getId(), null, "1/2")))))
                .isInstanceOf(BadRequestException.class);
        service.feedback(teacher.getId(), id, "Well done");
        assertThat(service.get(student.getId(), id).teacherFeedback()).isEqualTo("Well done");
        assertThatThrownBy(() -> service.feedback(stranger.getId(), id, "No"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private User user(Role role) {
        return users.save(User.builder().firstName("Test").lastName("Person")
                .email(UUID.randomUUID() + "@example.test").passwordHash("test")
                .role(role).active(true).emailVerified(true).build());
    }
}
