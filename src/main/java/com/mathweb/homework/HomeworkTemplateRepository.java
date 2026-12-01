package com.mathweb.homework;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HomeworkTemplateRepository extends JpaRepository<HomeworkTemplate, Long> {
    List<HomeworkTemplate> findByTeacherIdOrderByCreatedAtDescIdDesc(Long teacherId);
    Optional<HomeworkTemplate> findByIdAndTeacherId(Long id, Long teacherId);
}
