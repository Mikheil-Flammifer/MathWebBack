package com.mathweb.exam;

import com.mathweb.entity.BaseEntity;
import com.mathweb.homework.HomeworkAnswer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.*;

@Entity @Table(name = "exam_attempts") @Getter @Setter
public class ExamAttempt extends BaseEntity {
    private Long assignmentId;
    private int attemptNumber;
    private String status = "ACTIVE";
    private String sessionToken;
    private Instant startedAt;
    private Instant deadline;
    private Instant heartbeatAt;
    private Instant finishedAt;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb", nullable = false)
    private List<ExamQuestion> questions;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb", nullable = false)
    private List<HomeworkAnswer> answers = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb")
    private ExamDiagnostics.Report report;
}
