package com.mathweb.exam;

import com.mathweb.entity.Problem;
import com.mathweb.enums.*;
import com.mathweb.exception.*;
import com.mathweb.homework.*;
import com.mathweb.repository.*;
import com.mathweb.service.NotificationService;
import com.mathweb.dto.response.PageResponse;
import com.mathweb.util.PageUtil;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service @Transactional
public class ExamService {
    private final ExamRepository exams;
    private final ExamTemplateRepository templates;
    private final ExamAttemptRepository attempts;
    private final ProblemRepository problems;
    private final UserRepository users;
    private final TeacherStudentRepository connections;
    private final NotificationService notifications;
    public ExamService(ExamRepository exams, ExamTemplateRepository templates, ExamAttemptRepository attempts, ProblemRepository problems,
                       UserRepository users, TeacherStudentRepository connections, NotificationService notifications) {
        this.exams=exams; this.templates=templates; this.attempts=attempts; this.problems=problems; this.users=users;
        this.connections=connections; this.notifications=notifications;
    }
    public ExamViews.Detail create(Long teacher, ExamRequests.Create request) {
        if(!connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(teacher,request.studentId()))
            throw new BadRequestException("Connect with this student through Homework first");
        if(request.title().isBlank()) throw new BadRequestException("Title required");
        if(request.questionCount()>request.items().size()) throw new BadRequestException("The pool is smaller than the exam");
        Set<Long> ids=new HashSet<>();
        List<ExamQuestion> pool=new ArrayList<>();
        for(var item:request.items()) {
            if(!ids.add(item.problemId())) throw new BadRequestException("Duplicate problem");
            Problem p=problems.findById(item.problemId()).orElseThrow(()->new ResourceNotFoundException("Problem",item.problemId()));
            if(!p.isStaffOnly()) throw new BadRequestException("Exam questions must be staff-only so students cannot retrieve their solutions");
            var options=p.getAnswerOptions().stream().map(o->new HomeworkQuestion.Option(o.getId(),o.getOptionText(),o.getOptionImagePath(),Boolean.TRUE.equals(o.getIsCorrect()))).toList();
            if(p.getProblemType()==ProblemType.MULTIPLE_CHOICE) {
                if(options.size()<2 || options.stream().filter(HomeworkQuestion.Option::correct).count()!=1)
                    throw new BadRequestException("Each multiple-choice question needs exactly one correct option");
            } else if(p.getCorrectAnswer()==null || p.getCorrectAnswer().isBlank()) throw new BadRequestException("Every question needs an answer key");
            if(p.getEmbedType()!=null) throw new BadRequestException("Use text or image questions without interactive embeds in exams");
            pool.add(new ExamQuestion(normalize(item.domain()),normalize(item.skill()),p.getDifficultyLevel().getLevelNumber(),
                    new HomeworkQuestion(p.getId(),p.getQuestionText(),p.getQuestionImagePath(),p.getProblemType(),null,null,
                            p.getCorrectAnswer(),p.getAnswerTolerance(),p.getExplanation(),p.getExplanationImagePath(),options)));
        }
        var domains=pool.stream().map(ExamQuestion::domain).distinct().toList();
        if(request.questionCount()<domains.size()*3 || domains.stream().anyMatch(d->pool.stream().filter(q->q.domain().equals(d)).count()<3))
            throw new BadRequestException("Provide at least three questions per domain and enough exam slots to cover them");
        ExamAssignment e=new ExamAssignment();
        e.setTeacherId(teacher); e.setStudentId(request.studentId()); e.setTitle(request.title().trim()); e.setTrack(request.track());
        e.setDurationMinutes(request.durationMinutes()); e.setQuestionCount(request.questionCount()); e.setPool(pool);
        exams.save(e);
        notifications.notify(e.getStudentId(),NotificationType.SYSTEM,"New diagnostic exam",e.getTitle(),"/exams/"+e.getId());
        return detail(e,teacher);
    }
    private String normalize(String value) { return value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," "); }
    @Transactional(readOnly=true)
    public List<ExamViews.Template> templates() {
        return templates.findAll(Sort.by("title")).stream().map(t->new ExamViews.Template(t.getCode(),t.getTitle(),t.getTrack(),
                t.getDurationMinutes(),t.getQuestionCount(),t.getPool().size(),
                t.getPool().stream().map(ExamQuestion::domain).distinct().sorted().toList())).toList();
    }
    public ExamViews.Detail assignTemplate(Long teacherId,String code,Long studentId) {
        var template=templates.findById(code).orElseThrow(()->new ResourceNotFoundException("Exam template not found: " + code));
        if(!connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(teacherId,studentId))
            throw new BadRequestException("Connect with this student through Homework first");
        var student=users.findById(studentId).orElseThrow(()->new ResourceNotFoundException("User",studentId));
        if(student.getRole()!=Role.STUDENT || !Boolean.TRUE.equals(student.getActive())) throw new BadRequestException("Student is not available");
        ExamAssignment e=new ExamAssignment();
        e.setTeacherId(teacherId); e.setStudentId(studentId); e.setTitle(template.getTitle()); e.setTrack(template.getTrack());
        e.setDurationMinutes(template.getDurationMinutes()); e.setQuestionCount(template.getQuestionCount()); e.setPool(template.getPool());
        exams.save(e);
        notifications.notify(studentId,NotificationType.SYSTEM,"New diagnostic exam",e.getTitle(),"/exams/"+e.getId());
        return detail(e,teacherId);
    }
    @Transactional(readOnly=true)
    public PageResponse<ExamViews.Summary> list(Long user,int page) {
        if(page<0) throw new BadRequestException("Invalid page");
        var assignments = exams.findVisibleAssessments(user, PageRequest.of(page, 20));
        var latest = new HashMap<Long, ExamAttemptRepository.LatestStatus>();
        if (assignments.hasContent()) {
            attempts.findLatestStatuses(assignments.map(ExamAssignment::getId).getContent())
                    .forEach(attempt -> latest.put(attempt.getAssignmentId(), attempt));
        }
        return PageUtil.toPageResponse(assignments, assignment -> {
            var attempt = latest.get(assignment.getId());
            return summary(assignment, attempt == null ? "READY"
                    : assessmentStatus(assignment, attempt.getAttemptNumber(), attempt.getStatus()));
        });
    }
    public ExamViews.Detail get(Long user,Long id) { return detail(access(user,id),user); }
    public void expireAssignment(Long id) {
        exams.lockById(id).ifPresent(e -> attempts.findByAssignmentIdOrderByAttemptNumberDesc(id).forEach(this::expire));
    }
    public ExamViews.Detail followup(Long user,Long id) {
        var source=access(user,id);
        if(!source.getTeacherId().equals(user)) throw new ForbiddenException("Only the assigning teacher can create a follow-up");
        if(!connections.existsByTeacherIdAndStudentIdAndAcceptedTrue(user,source.getStudentId())) throw new BadRequestException("Student connection is no longer active");
        ExamAssignment e=new ExamAssignment();
        e.setTeacherId(user); e.setStudentId(source.getStudentId());
        e.setTitle(source.getTitle().substring(0,Math.min(185,source.getTitle().length()))+" · follow-up");
        e.setTrack(source.getTrack()); e.setDurationMinutes(source.getDurationMinutes()); e.setQuestionCount(source.getQuestionCount()); e.setPool(source.getPool());
        exams.save(e);
        notifications.notify(e.getStudentId(),NotificationType.SYSTEM,"Follow-up exam assigned",e.getTitle(),"/exams/"+e.getId());
        return detail(e,user);
    }
    public ExamViews.Started start(Long user,Long id) {
        ExamAssignment e=access(user,id); student(e,user);
        var previous=attempts.findByAssignmentIdOrderByAttemptNumberDesc(id);
        previous.forEach(this::expire);
        if(previous.stream().anyMatch(a->a.getStatus().equals("ACTIVE"))) throw new BadRequestException("An attempt is already running; reopening cannot resume it");
        if(previous.size()>=e.getAllowedAttempts()) throw new BadRequestException("Only your assigning teacher can grant another attempt");
        Map<String,Double> levels=new HashMap<>(); Set<Long> seen=new HashSet<>();
        for(var a:historyAttempts(e)) {
            a.getQuestions().forEach(q->seen.add(q.problem().problemId()));
            if(eligible(a)) for(var t:a.getReport().domains()) if(t.answered()>=4) levels.putIfAbsent(t.name(),t.level());
        }
        ExamAttempt a=new ExamAttempt(); a.setAssignmentId(id); a.setAttemptNumber(previous.size()+1);
        a.setSessionToken(UUID.randomUUID().toString()); a.setStartedAt(Instant.now()); a.setHeartbeatAt(a.getStartedAt());
        a.setDeadline(a.getStartedAt().plusSeconds(e.getDurationMinutes()*60L));
        a.setQuestions(ExamDiagnostics.select(e.getPool(),e.getQuestionCount(),e.getTrack(),levels,seen));
        attempts.save(a);
        return new ExamViews.Started(detail(e,user),a.getSessionToken());
    }
    public ExamViews.Detail heartbeat(Long user,Long id,String token) {
        var e=access(user,id); student(e,user); var a=latest(e); expire(a);
        if(a.getStatus().equals("ACTIVE")) { token(a,token); a.setHeartbeatAt(Instant.now()); }
        return detail(e,user);
    }
    public ExamViews.Detail answer(Long user,Long id,Long questionId,ExamRequests.Answer request) {
        var e=access(user,id); student(e,user); var a=latest(e); expire(a);
        if(!a.getStatus().equals("ACTIVE")) return detail(e,user);
        token(a,request.token());
        var q=a.getQuestions().stream().filter(x->x.problem().problemId().equals(questionId)).findFirst()
                .orElseThrow(()->new BadRequestException("Question is not in this attempt"));
        var answer=new HomeworkAnswer(questionId,request.selectedOptionId(),request.text());
        boolean blank=request.selectedOptionId()==null && (request.text()==null || request.text().isBlank());
        if(!blank) HomeworkGrader.grade(List.of(q.problem()),List.of(answer));
        var updated=new ArrayList<>(a.getAnswers()); updated.removeIf(x->x.problemId().equals(questionId));
        if(!blank) updated.add(answer);
        a.setAnswers(updated); a.setHeartbeatAt(Instant.now());
        return detail(e,user);
    }
    public ExamViews.Detail finish(Long user,Long id,Long attemptId,String reason) {
        var e=access(user,id); student(e,user); var a=latest(e); expire(a);
        if(!a.getId().equals(attemptId)) return detail(e,user);
        if(a.getStatus().equals("ACTIVE")) complete(a,reason);
        return detail(e,user);
    }
    public ExamViews.Detail retake(Long user,Long id) {
        var e=access(user,id);
        if(!e.getTeacherId().equals(user)) throw new ForbiddenException("Only the assigning teacher can grant a retake");
        var past=attempts.findByAssignmentIdOrderByAttemptNumberDesc(id); past.forEach(this::expire);
        if(past.isEmpty() || past.stream().anyMatch(a->a.getStatus().equals("ACTIVE"))) throw new BadRequestException("Finish the current attempt first");
        e.setAllowedAttempts(past.size()+1); // idempotent: repeated clicks cannot grant unlimited attempts
        return detail(e,user);
    }
    public List<ExamViews.History> history(Long user,Long id) {
        var e=access(user,id);
        var titles=new HashMap<Long,ExamAssignment>();
        exams.findByTeacherIdAndStudentIdAndTrack(e.getTeacherId(),e.getStudentId(),e.getTrack()).forEach(x->titles.put(x.getId(),x));
        if(titles.isEmpty()) return List.of();
        return attempts.findByAssignmentIdInAndStatusNotOrderByStartedAtDesc(new ArrayList<>(titles.keySet()),"ACTIVE").stream()
                .map(a->new ExamViews.History(a.getAssignmentId(),titles.get(a.getAssignmentId()).getTitle(),e.getTrack(),a.getFinishedAt(),a.getStatus(),a.getReport())).toList();
    }
    private List<ExamAttempt> historyAttempts(ExamAssignment e) {
        var ids=exams.findByTeacherIdAndStudentIdAndTrack(e.getTeacherId(),e.getStudentId(),e.getTrack()).stream().map(ExamAssignment::getId).toList();
        return attempts.findByAssignmentIdInAndStatusNotOrderByStartedAtDesc(ids,"ACTIVE");
    }
    private boolean eligible(ExamAttempt a) { return a.getReport()!=null && (a.getStatus().equals("SUBMITTED") || a.getStatus().equals("TIMED_OUT")) && a.getReport().answered()==a.getReport().total(); }
    private void expire(ExamAttempt a) {
        if(!a.getStatus().equals("ACTIVE")) return;
        Instant now=Instant.now();
        if(!now.isBefore(a.getDeadline())) complete(a,"TIMED_OUT");
        else if(now.isAfter(a.getHeartbeatAt().plusSeconds(45))) complete(a,"INTERRUPTED");
    }
    private void complete(ExamAttempt a,String status) {
        a.setStatus(status); a.setFinishedAt(Instant.now());
        a.setReport(ExamDiagnostics.evaluate(a.getQuestions(),a.getAnswers()));
        var e=exams.findById(a.getAssignmentId()).orElseThrow();
        notifications.notify(e.getTeacherId(),NotificationType.SYSTEM,"Exam finished",e.getTitle()+": "+status,"/exams/"+e.getId());
    }
    private void token(ExamAttempt a,String token) { if(!a.getSessionToken().equals(token)) throw new ForbiddenException("This exam is open in another session"); }
    private void student(ExamAssignment e,Long user) { if(!e.getStudentId().equals(user)) throw new ForbiddenException("Only the assigned student can take this exam"); }
    private ExamAssignment access(Long user,Long id) {
        return exams.lockById(id).filter(e->e.getStudentId().equals(user)||e.getTeacherId().equals(user))
                .orElseThrow(()->new ResourceNotFoundException("Exam",id));
    }
    private ExamAttempt latest(ExamAssignment e) {
        return attempts.findByAssignmentIdOrderByAttemptNumberDesc(e.getId()).stream().findFirst().orElseThrow(()->new BadRequestException("Start the exam first"));
    }
    private String assessmentStatus(ExamAssignment exam, int attemptNumber, String attemptStatus) {
        if (attemptStatus.equals("ACTIVE")) return "IN_PROGRESS";
        if (attemptNumber < exam.getAllowedAttempts()) return "RETAKE_AVAILABLE";
        return switch (attemptStatus) {
            case "SUBMITTED", "TIMED_OUT" -> "COMPLETED";
            default -> "INTERRUPTED";
        };
    }

    private ExamViews.Summary summary(ExamAssignment e, String status) {
        return new ExamViews.Summary(e.getId(),e.getTitle(),e.getTrack(),e.getStudentId(),users.findById(e.getStudentId()).orElseThrow().getFullName(),e.getDurationMinutes(),e.getQuestionCount(),e.getAllowedAttempts(),status);
    }
    private ExamViews.Detail detail(ExamAssignment e,Long user) {
        var all=attempts.findByAssignmentIdOrderByAttemptNumberDesc(e.getId()); all.forEach(this::expire);
        var latest = all.isEmpty() ? null : all.getFirst();
        var status = latest == null ? "READY" : assessmentStatus(e, latest.getAttemptNumber(), latest.getStatus());
        return new ExamViews.Detail(summary(e,status),e.getTeacherId().equals(user),all.stream().map(a->new ExamViews.Attempt(a.getId(),a.getAttemptNumber(),a.getStatus(),a.getStartedAt(),a.getDeadline(),a.getFinishedAt(),
                a.getStatus().equals("ACTIVE") && e.getStudentId().equals(user) ? a.getQuestions().stream().map(q->new ExamViews.Question(q.problem().problemId(),q.problem().questionText(),q.problem().questionImagePath(),q.problem().type().name(),q.domain(),q.skill(),q.difficulty(),q.problem().options().stream().map(o->new ExamViews.Option(o.id(),o.text(),o.imagePath())).toList())).toList() : List.of(),a.getAnswers(),a.getReport())).toList(),Instant.now());
    }
}
