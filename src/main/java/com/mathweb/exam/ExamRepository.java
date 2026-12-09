package com.mathweb.exam;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ExamRepository extends JpaRepository<ExamAssignment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ExamAssignment e where e.id = :id")
    Optional<ExamAssignment> lockById(Long id);
    @Query(value = """
            select e from ExamAssignment e where e.teacherId = :userId or e.studentId = :userId
            order by case when e.studentId = :userId and not exists (
                select 1 from ExamAttempt a where a.assignmentId = e.id
                    and (a.status = 'ACTIVE' or a.attemptNumber >= e.allowedAttempts)
            ) then 0 else 1 end, e.id desc
            """, countQuery = """
            select count(e) from ExamAssignment e where e.teacherId = :userId or e.studentId = :userId
            """)
    Page<ExamAssignment> findVisibleAssessments(Long userId, Pageable page);
    List<ExamAssignment> findByTeacherIdAndStudentIdAndTrack(Long teacherId, Long studentId, String track);
}
