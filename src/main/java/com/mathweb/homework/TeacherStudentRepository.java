package com.mathweb.homework;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeacherStudentRepository extends JpaRepository<TeacherStudent, Long> {
    Optional<TeacherStudent> findByTeacherIdAndStudentId(Long teacherId, Long studentId);
    boolean existsByTeacherIdAndStudentIdAndAcceptedTrue(Long teacherId, Long studentId);
    Page<TeacherStudent> findByTeacherId(Long teacherId, Pageable pageable);
    Page<TeacherStudent> findByStudentId(Long studentId, Pageable pageable);
}
