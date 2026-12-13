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

    @ParameterizedTest
    @ValueSource(strings = {"x^n", "x^-n", "x^(1/n)", "x/(y+1)", "x^(-1/n)"})
    void acceptsShortPowersAndFractions(String expression) {
        assertThat(AlgebraicAnswer.isValid(expression)).isTrue();
        assertThat(AlgebraicAnswer.matches(expression, expression)).isTrue();
    }

    @Test
    void comparesEquivalentPowersExactly() {
        assertThat(AlgebraicAnswer.matches("x^-n", "1/x^n")).isTrue();
        assertThat(AlgebraicAnswer.matches("x^(1/n)", "x^(2/(2*n))")).isTrue();
        assertThat(AlgebraicAnswer.matches("x^n*x^n", "x^(2*n)")).isTrue();
        assertThat(AlgebraicAnswer.matches("x^n/x^(n-2)", "x^2")).isTrue();
        assertThat(AlgebraicAnswer.matches("x^(1/2)*x^0.5", "x")).isTrue();
        assertThat(AlgebraicAnswer.matches("x^(1/n)+x/(y+1)", "x/(1+y)+x^(1/n)")).isTrue();
        assertThat(AlgebraicAnswer.matches("(y+x)^n", "(x+y)^n")).isTrue();
        assertThat(AlgebraicAnswer.matches("(4/9)^(1/2)", "2/3")).isTrue();
        assertThat(AlgebraicAnswer.matches("27^(-2/3)", "1/9")).isTrue();
    }

    @Test
    void rejectsDifferentExpressions() {
        assertThat(AlgebraicAnswer.matches("a^2*b + b^2*(1/a + a)", "b^2*a + b/a + a^2*b")).isFalse();
        assertThat(AlgebraicAnswer.matches("-x^2", "(-x)^2")).isFalse();
        assertThat(AlgebraicAnswer.matches("x", "X")).isFalse();
        assertThat(AlgebraicAnswer.matches(".3333333333333333333333", "1/3")).isFalse();
        assertThat(AlgebraicAnswer.matches("x^(1/n)", "x^n")).isFalse();
        assertThat(AlgebraicAnswer.matches("x/(y+1)", "x/y+1")).isFalse();
        assertThat(AlgebraicAnswer.matches("(x^2)^(1/2)", "x")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "(a+b", "a^", "1/0", "1/(a-a)", "x^(1/0)", "0^0", "x=2", "2 3", ".",
            "(-4)^(1/2)", "0^-n", "x^(y^n)", "x^n^2", "x^(n+)",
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
