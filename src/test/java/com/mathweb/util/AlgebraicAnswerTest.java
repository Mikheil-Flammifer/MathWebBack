package com.mathweb.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class AlgebraicAnswerTest {
    @Test
    void acceptsEquivalentRationalExpressions() {
        assertThat(AlgebraicAnswer.matches("a^2*b + b^2*(1/a + a)", "b^2*a + b^2/a + a^2*b")).isTrue();
        assertThat(AlgebraicAnswer.matches("a^2*b + b^2*(1/a + a)", "(a^3*b + a^2*b^2 + b^2)/a")).isTrue();
        assertThat(AlgebraicAnswer.matches("(x+y)^2", "y^2 + 2xy + x^2")).isTrue();
        assertThat(AlgebraicAnswer.matches("(x^2-1)/(x-1)", "x+1")).isTrue();
        assertThat(AlgebraicAnswer.matches("−x^2 + .5y", "y/2-x^2")).isTrue();
        assertThat(AlgebraicAnswer.matches("2 ÷ x^2", "2 × x^(-2)")).isTrue();
        assertThat(AlgebraicAnswer.matches("(.30x-.2x)", "x/10")).isTrue();
    }

    @Test
    void rejectsDifferentExpressions() {
        assertThat(AlgebraicAnswer.matches("a^2*b + b^2*(1/a + a)", "b^2*a + b/a + a^2*b")).isFalse();
        assertThat(AlgebraicAnswer.matches("-x^2", "(-x)^2")).isFalse();
        assertThat(AlgebraicAnswer.matches("x", "X")).isFalse();
        assertThat(AlgebraicAnswer.matches(".3333333333333333333333", "1/3")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "(a+b", "a^", "1/0", "1/(a-a)", "a^2.5", "0^0", "x=2", "2 3", ".",
            "a^2147483647", "(a+b+c+d+e+f+g+h+i+j)^24", "((x^24)^24)^24"})
    void rejectsInvalidOrOversizedExpressions(String expression) {
        assertThat(AlgebraicAnswer.isValid(expression)).isFalse();
        assertThat(AlgebraicAnswer.matches(expression, expression)).isFalse();
    }

    @Test
    void enforcesTheSubmissionLength() {
        assertThat(AlgebraicAnswer.isValid("1" + " ".repeat(199))).isTrue();
        assertThat(AlgebraicAnswer.isValid("1" + " ".repeat(200))).isFalse();
    }
}
