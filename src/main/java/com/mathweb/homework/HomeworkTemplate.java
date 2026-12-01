package com.mathweb.homework;

import com.mathweb.entity.BaseEntity;
import com.mathweb.entity.Category;
import com.mathweb.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;

@Entity
@Table(name = "homework_templates")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class HomeworkTemplate extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;
    @Column(nullable = false, length = 200) private String title;
    @Column(columnDefinition = "TEXT") private String instructions;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb")
    private List<HomeworkQuestion> questions;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "category_id") private Category category;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "subcategory_id") private Category subcategory;
    @Column(name = "mixed_subcategories", nullable = false) private boolean mixedSubcategories;
}
