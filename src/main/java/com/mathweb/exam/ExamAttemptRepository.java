package com.mathweb.exam;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    @org.springframework.data.jpa.repository.Query("select a.assignmentId from ExamAttempt a where a.status = 'ACTIVE' and (a.deadline <= :now or a.heartbeatAt < :cutoff)")
    List<Long> findExpiredAssignmentIds(java.time.Instant now, java.time.Instant cutoff);
    List<ExamAttempt> findByAssignmentIdOrderByAttemptNumberDesc(Long assignmentId);
    List<ExamAttempt> findByAssignmentIdInAndStatusNotOrderByStartedAtDesc(List<Long> ids, String status);
}
