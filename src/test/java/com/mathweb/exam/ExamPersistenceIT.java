package com.mathweb.exam;
import com.mathweb.entity.*;
import com.mathweb.enums.*;
import com.mathweb.homework.*;
import com.mathweb.repository.*;
import com.mathweb.service.NotificationService;
import com.mathweb.config.JpaAuditingConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import jakarta.persistence.EntityManager;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties={"spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace=AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test") @Import({ExamService.class,JpaAuditingConfig.class})
class ExamPersistenceIT {
    private static PostgreSQLContainer database;
    @org.springframework.test.context.DynamicPropertySource
    static void database(org.springframework.test.context.DynamicPropertyRegistry registry) {
        if(System.getProperty("spring.datasource.url") == null) {
            database=new PostgreSQLContainer("postgres:17-alpine");
            database.start();
            registry.add("spring.datasource.url",database::getJdbcUrl);
            registry.add("spring.datasource.username",database::getUsername);
            registry.add("spring.datasource.password",database::getPassword);
        }
    }
    @org.junit.jupiter.api.AfterAll static void stopDatabase() { if(database!=null) database.stop(); }
    @Autowired ExamService service;
    @Autowired UserRepository users;
    @Autowired ProblemRepository problems;
    @Autowired TeacherStudentRepository connections;
    @Autowired ExamAttemptRepository attempts;
    @Autowired ExamTemplateRepository templates;
    @Autowired EntityManager em;
    @MockitoBean NotificationService notifications;
    @Test void migrationSnapshotAnswerReportAndRetakeRoundTrip() {
        User teacher=users.save(User.builder().email("exam-teacher@test.invalid").passwordHash("test").firstName("Teacher").lastName("Test").role(Role.TEACHER).build());
        User student=users.save(User.builder().email("exam-student@test.invalid").passwordHash("test").firstName("Student").lastName("Test").role(Role.STUDENT).build());
        connections.save(TeacherStudent.builder().teacher(teacher).student(student).accepted(true).build());
        List<ExamRequests.Item> items=new ArrayList<>();
        for(int i=0;i<8;i++) {
            var p=problems.save(Problem.builder().staffOnly(true).questionText("2+2").problemType(ProblemType.NUMERIC).correctAnswer("4").difficultyLevel(DifficultyLevel.LEVEL_3_INTERMEDIATE).build());
            items.add(new ExamRequests.Item(p.getId(),i<4?"algebra":"geometry","basics"));
        }
        Long teacherId=teacher.getId(), studentId=student.getId();
        var assigned=service.create(teacherId,new ExamRequests.Create(studentId,"Diagnostic","SCHOOL",30,8,items));
        ExamTemplate template=new ExamTemplate(); template.setCode("test_foundations"); template.setTitle("Prepared diagnostic");
        template.setTrack("SCHOOL"); template.setDurationMinutes(30); template.setQuestionCount(8);
        template.setPool(problems.findAllById(items.stream().map(ExamRequests.Item::problemId).toList()).stream()
                .map(p->new ExamQuestion("algebra","basics",3,new HomeworkQuestion(p.getId(),p.getQuestionText(),null,
                        p.getProblemType(),null,null,p.getCorrectAnswer(),null,null,null,List.of()))).toList());
        templates.save(template); em.flush(); em.clear();
        assertThat(service.templates()).extracting(ExamViews.Template::code).contains("test_foundations");
        assertThat(service.assignTemplate(teacherId,"test_foundations",studentId).exam().title()).isEqualTo("Prepared diagnostic");
        Long id=assigned.exam().id(); em.flush(); em.clear();
        assertThat(service.list(studentId, 0).getContent()).filteredOn(exam -> exam.id().equals(id))
                .extracting(ExamViews.Summary::status).containsExactly("READY");
        var started=service.start(studentId,id); em.flush(); em.clear();
        assertThat(service.list(teacherId, 0).getContent()).filteredOn(exam -> exam.id().equals(id))
                .extracting(ExamViews.Summary::status).containsExactly("IN_PROGRESS");
        for(var q:started.detail().attempts().getFirst().questions()) service.answer(studentId,id,q.id(),new ExamRequests.Answer(started.token(),null,"4"));
        service.finish(studentId,id,started.detail().attempts().getFirst().id(),"SUBMITTED"); em.flush(); em.clear();
        var result=service.get(teacherId,id).attempts().getFirst();
        assertThat(result.report().percent()).isEqualTo(100);
        assertThat(result.report().domains()).hasSize(2);
        assertThat(service.history(studentId,id)).hasSize(1);
        assertThat(service.list(studentId, 0).getContent()).filteredOn(exam -> exam.id().equals(id))
                .extracting(ExamViews.Summary::status).containsExactly("COMPLETED");
        service.retake(teacherId,id); em.flush(); em.clear();
        assertThat(service.list(studentId, 0).getContent()).filteredOn(exam -> exam.id().equals(id))
                .extracting(ExamViews.Summary::status).containsExactly("RETAKE_AVAILABLE");
        service.start(studentId,id); em.flush(); em.clear();
        assertThat(attempts.findByAssignmentIdOrderByAttemptNumberDesc(id)).hasSize(2);
    }
}
