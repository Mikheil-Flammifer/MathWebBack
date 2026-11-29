package com.mathweb.homework;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface HomeworkRepository extends JpaRepository<HomeworkAssignment, Long> {
    Page<HomeworkAssignment> findByTeacherId(Long teacherId, Pageable pageable);
    Page<HomeworkAssignment> findByStudentId(Long studentId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HomeworkAssignment h where h.id = :id and h.student.id = :studentId")
    Optional<HomeworkAssignment> findForSubmission(@Param("id") Long id, @Param("studentId") Long studentId);
}
