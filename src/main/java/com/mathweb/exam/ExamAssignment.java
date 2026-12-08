package com.mathweb.exam;

import com.mathweb.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;

@Entity @Table(name = "exam_assignments") @Getter @Setter
public class ExamAssignment extends BaseEntity {
    private Long teacherId;
    private Long studentId;
    private String title;
    private String track;
    private int durationMinutes;
    private int questionCount;
    private int allowedAttempts = 1;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb", nullable = false)
    private List<ExamQuestion> pool;
}
