package com.mathweb.exam;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;

@Entity @Table(name="exam_templates") @Getter @Setter
public class ExamTemplate {
    @Id private String code;
    private String title;
    private String track;
    private int durationMinutes;
    private int questionCount;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition="jsonb",nullable=false)
    private List<ExamQuestion> pool;
}
