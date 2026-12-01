package com.mathweb.entity;

import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import com.mathweb.enums.EmbedType;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "problems")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Problem extends BaseEntity {

    @Column(name = "staff_only", nullable = false)
    @Builder.Default
    private boolean staffOnly = false;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Column(name = "question_image_path")
    private String questionImagePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "problem_type", nullable = false, length = 20)
    private ProblemType problemType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 40)
    private DifficultyLevel difficultyLevel;

    @Column(name = "correct_answer", columnDefinition = "TEXT")
    private String correctAnswer;

    @Column(name = "answer_tolerance")
    private Double answerTolerance;   // NUMERIC only; null = (almost) exact

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "explanation_image_path")
    private String explanationImagePath;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;

    @Column(name = "xp_reward")
    @Builder.Default
    private Integer xpReward = 10;

    @Column(name = "position_x")
    private Integer positionX;

    @Column(name = "position_y")
    private Integer positionY;

    @Column(name = "is_start", nullable = false)
    @Builder.Default
    private Boolean startNode = false;

    @Column(name = "node_icon", length = 50)
    private String nodeIcon;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hints", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> hints = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "embed_type", length = 20)
    private EmbedType embedType;

    @Column(name = "embed_ref", length = 40)
    private String embedRef;

    // ===== RELATIONS =====
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany
    @JoinTable(name = "problem_categories", joinColumns = @JoinColumn(name = "problem_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    @Builder.Default
    private Set<Category> categories = new LinkedHashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quest_id")
    private Quest quest;

    @OneToMany(mappedBy = "problem", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AnswerOption> answerOptions = new ArrayList<>();

    @OneToMany(mappedBy = "problem", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProblemAttempt> attempts = new ArrayList<>();
}
