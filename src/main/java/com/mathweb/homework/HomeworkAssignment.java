package com.mathweb.homework;

import com.mathweb.entity.BaseEntity;
import com.mathweb.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "homework_assignments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class HomeworkAssignment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String instructions;
    private Instant dueAt;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<HomeworkQuestion> questions;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<HomeworkGrader.Result> answers;
    private Instant submittedAt;
    private Integer correctCount;
    @Column(columnDefinition = "TEXT")
    private String teacherFeedback;
}
