package com.mathweb.homework;

import com.mathweb.enums.EmbedType;
import com.mathweb.enums.ProblemType;

import java.util.List;

/** Immutable copy of a problem and its answer key at assignment time. */
public record HomeworkQuestion(
        Long problemId, String questionText, String questionImagePath,
        ProblemType type, EmbedType embedType, String embedRef,
        String correctAnswer, Double tolerance, String explanation,
        String explanationImagePath, List<Option> options, Integer points) {

    public HomeworkQuestion(Long problemId, String questionText, String questionImagePath, ProblemType type,
                            EmbedType embedType, String embedRef, String correctAnswer, Double tolerance,
                            String explanation, String explanationImagePath, List<Option> options) {
        this(problemId, questionText, questionImagePath, type, embedType, embedRef, correctAnswer,
                tolerance, explanation, explanationImagePath, options, 1);
    }
    public int scoreValue() { return points == null ? 1 : points; }

    public record Option(Long id, String text, String imagePath, boolean correct) { }
}
