package com.mathweb.homework;

import com.mathweb.exception.BadRequestException;
import com.mathweb.util.AlgebraicAnswer;
import com.mathweb.util.AnswerChecker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Grades one complete submission against the saved assignment, not live problems. */
public final class HomeworkGrader {
    private HomeworkGrader() { }

    public record Result(Long problemId, Long selectedOptionId, String text, boolean correct) { }

    public static List<Result> grade(List<HomeworkQuestion> questions, List<HomeworkAnswer> answers) {
        if (answers == null || answers.size() != questions.size()) {
            throw new BadRequestException("Answer every homework question once");
        }
        Map<Long, HomeworkAnswer> byId = new HashMap<>();
        for (HomeworkAnswer answer : answers) {
            if (answer == null || answer.problemId() == null || byId.putIfAbsent(answer.problemId(), answer) != null) {
                throw new BadRequestException("Each question must have exactly one answer");
            }
        }
        return questions.stream().map(q -> gradeOne(q, byId.get(q.problemId()))).toList();
    }

    private static Result gradeOne(HomeworkQuestion question, HomeworkAnswer answer) {
        if (answer == null) throw new BadRequestException("Answer every homework question once");
        boolean correct;
        if (question.type() == com.mathweb.enums.ProblemType.MULTIPLE_CHOICE) {
            if (answer.selectedOptionId() == null || (answer.text() != null && !answer.text().isBlank())) {
                throw new BadRequestException("Select one option for each multiple-choice question");
            }
            HomeworkQuestion.Option selected = question.options().stream()
                    .filter(option -> option.id().equals(answer.selectedOptionId())).findFirst()
                    .orElseThrow(() -> new BadRequestException("Selected option does not belong to the question"));
            correct = selected.correct();
        } else {
            if (answer.selectedOptionId() != null || answer.text() == null || answer.text().isBlank()
                    || answer.text().length() > 200) {
                throw new BadRequestException("Provide a text answer for each question");
            }
            correct = switch (question.type()) {
                case OPEN_ANSWER -> AnswerChecker.checkText(question.correctAnswer(), answer.text());
                case NUMERIC -> AnswerChecker.checkNumeric(question.correctAnswer(), answer.text(), question.tolerance());
                case EXPRESSION -> AlgebraicAnswer.matches(question.correctAnswer(), answer.text());
                default -> throw new BadRequestException("Unsupported question type");
            };
        }
        return new Result(question.problemId(), answer.selectedOptionId(), answer.text(), correct);
    }
}
