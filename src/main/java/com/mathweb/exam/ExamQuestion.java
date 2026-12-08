package com.mathweb.exam;

import com.mathweb.homework.HomeworkQuestion;

/** A private, immutable item snapshot with explicit diagnostic classification. */
public record ExamQuestion(String domain, String skill, int difficulty, HomeworkQuestion problem) { }
