package com.mathweb.exam;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ExamRepository extends JpaRepository<ExamAssignment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ExamAssignment e where e.id = :id")
    Optional<ExamAssignment> lockById(Long id);
    Page<ExamAssignment> findByTeacherIdOrStudentId(Long teacherId, Long studentId, Pageable page);
    List<ExamAssignment> findByTeacherIdAndStudentIdAndTrack(Long teacherId, Long studentId, String track);
}
