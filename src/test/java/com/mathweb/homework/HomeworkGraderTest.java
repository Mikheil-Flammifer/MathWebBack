package com.mathweb.homework;

import com.mathweb.enums.ProblemType;
import com.mathweb.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HomeworkGraderTest {
    private final HomeworkQuestion numeric = new HomeworkQuestion(1L, "Half?", null, ProblemType.NUMERIC,
            null, null, "0.5", null, null, null, List.of());
    private final HomeworkQuestion choice = new HomeworkQuestion(2L, "Choose", null, ProblemType.MULTIPLE_CHOICE,
            null, null, null, null, null, null, List.of(
                    new HomeworkQuestion.Option(10L, "yes", null, true),
                    new HomeworkQuestion.Option(11L, "no", null, false)));

    @Test
    void gradesNumericAndMultipleChoiceFromSnapshot() {
        var results = HomeworkGrader.grade(List.of(numeric, choice), List.of(
                new HomeworkAnswer(2L, 11L, null), new HomeworkAnswer(1L, null, "1/2")));
        assertThat(results).extracting(HomeworkGrader.Result::correct).containsExactly(true, false);
    }

    @Test
    void rejectsMissingDuplicateAndForeignAnswers() {
        assertThatThrownBy(() -> HomeworkGrader.grade(List.of(numeric, choice),
                List.of(new HomeworkAnswer(1L, null, "1/2"))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> HomeworkGrader.grade(List.of(numeric, choice),
                List.of(new HomeworkAnswer(1L, null, "1/2"), new HomeworkAnswer(1L, null, "1/2"))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> HomeworkGrader.grade(List.of(numeric, choice),
                List.of(new HomeworkAnswer(1L, null, "1/2"), new HomeworkAnswer(2L, 999L, null))))
                .isInstanceOf(BadRequestException.class);
    }
}
