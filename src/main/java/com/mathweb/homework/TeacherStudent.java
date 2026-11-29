package com.mathweb.homework;

import com.mathweb.entity.BaseEntity;
import com.mathweb.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "teacher_students")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TeacherStudent extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;
    @Column(nullable = false)
    private boolean accepted;
}
