package com.mathweb.homework;

import com.mathweb.enums.EmbedType;
import com.mathweb.enums.ProblemType;

import java.util.List;

/** Immutable copy of a problem and its answer key at assignment time. */
public record HomeworkQuestion(
        Long problemId, String questionText, String questionImagePath,
        ProblemType type, EmbedType embedType, String embedRef,
        String correctAnswer, Double tolerance, String explanation,
        String explanationImagePath, List<Option> options) {

    public record Option(Long id, String text, String imagePath, boolean correct) { }
}
