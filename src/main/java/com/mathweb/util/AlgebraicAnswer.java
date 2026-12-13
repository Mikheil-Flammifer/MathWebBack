package com.mathweb.util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Compares short rational expressions exactly over single-letter variables. */
public final class AlgebraicAnswer {
    private static final int MAX_LENGTH = 200;
    private static final int MAX_EXPONENT = 24;
    private static final int MAX_DEGREE = 64;
    private static final int MAX_TERMS = 64;
    private static final int MAX_COEFFICIENT_BITS = 1_024;

    private AlgebraicAnswer() { }

    public static boolean isValid(String expression) {
        try {
            parse(expression);
            return true;
        } catch (InvalidExpression e) {
            return false;
        }
    }

    /** Identity on the common domain of the two expressions. */
    public static boolean matches(String expected, String submitted) {
        try {
            Rational left = parse(expected);
            Rational right = parse(submitted);
            if (left.denominator.equals(right.denominator)) {
                return left.numerator.equals(right.numerator);
            }
            var budget = new WorkBudget();
            return left.numerator.multiply(right.denominator, budget)
                    .equals(right.numerator.multiply(left.denominator, budget));
        } catch (InvalidExpression e) {
            return false;
        }
    }

    private static Rational parse(String input) {
        if (input == null || input.length() > MAX_LENGTH) throw new InvalidExpression();
        var parser = new Parser(input);
        Rational result = parser.sum();
        if (parser.peek() != -1) throw new InvalidExpression();
        return result;
    }

    private static final class Parser {
        private final String input;
        private final WorkBudget budget = new WorkBudget();
        private int index;

        Parser(String input) {
            this.input = input.replace('\u2212', '-').replace('\u00D7', '*')
                    .replace('\u00B7', '*').replace('\u00F7', '/');
        }

        Rational sum() {
            Rational result = product();
            while (true) {
                if (take('+')) result = result.add(product(), budget);
                else if (take('-')) result = result.add(product().negate(), budget);
                else return result;
            }
        }

        private Rational product() {
            Rational result = signedPower();
            while (true) {
                if (take('*')) result = result.multiply(signedPower(), budget);
                else if (take('/')) result = result.multiply(signedPower().reciprocal(), budget);
                else if (isVariable(peek()) || peek() == '(') result = result.multiply(power(), budget);
                else return result;
            }
        }

        private Rational signedPower() {
            boolean negative = false;
            if (take('-')) negative = true;
            else take('+');
            Rational value = power();
            return negative ? value.negate() : value;
        }

        private Rational power() {
            Rational base = atom();
            if (!take('^')) return base;
            boolean parenthesized = take('(');
            boolean negative = take('-');
            if (!negative) take('+');
            if (!isDigit(peek())) throw new InvalidExpression();

            int exponent = 0;
            while (index < input.length() && isDigit(input.charAt(index))) {
                exponent = exponent * 10 + input.charAt(index++) - '0';
                if (exponent > MAX_EXPONENT) throw new InvalidExpression();
            }
            if (parenthesized && !take(')')) throw new InvalidExpression();
            return (negative && exponent != 0 ? base.reciprocal() : base).pow(exponent, budget);
        }

        private Rational atom() {
            if (take('(')) {
                Rational inner = sum();
                if (!take(')')) throw new InvalidExpression();
                return inner;
            }
            if (isVariable(peek())) {
                String variable = String.valueOf(input.charAt(index++));
                return new Rational(new Polynomial(Map.of(variable, BigInteger.ONE)), Polynomial.ONE);
            }

            int start = index;
            int digits = readDigits();
            if (index < input.length() && input.charAt(index) == '.') {
                index++;
                digits += readDigits();
            }
            if (digits == 0) throw new InvalidExpression();
            BigDecimal number = new BigDecimal(input.substring(start, index)).stripTrailingZeros();
            if (number.scale() <= 0) return new Rational(Polynomial.constant(number.toBigIntegerExact()), Polynomial.ONE);
            return new Rational(Polynomial.constant(number.unscaledValue()),
                    Polynomial.constant(BigInteger.TEN.pow(number.scale())));
        }

        private int readDigits() {
            int start = index;
            while (index < input.length() && isDigit(input.charAt(index))) index++;
            return index - start;
        }

        int peek() {
            while (index < input.length() && Character.isWhitespace(input.charAt(index))) index++;
            return index == input.length() ? -1 : input.charAt(index);
        }

        private boolean take(char ch) {
            if (peek() != ch) return false;
            index++;
            return true;
        }

        private static boolean isVariable(int ch) {
            return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z');
        }

        private static boolean isDigit(int ch) {
            return ch >= '0' && ch <= '9';
        }
    }

    private record Rational(Polynomial numerator, Polynomial denominator) {
        private static final Rational ONE = new Rational(Polynomial.ONE, Polynomial.ONE);

        Rational {
            if (denominator.isZero()) throw new InvalidExpression();
            numerator.checkSize();
            denominator.checkSize();
            if (numerator.isZero()) denominator = Polynomial.ONE;
        }

        Rational add(Rational other, WorkBudget budget) {
            if (denominator.equals(other.denominator)) {
                return new Rational(numerator.add(other.numerator), denominator);
            }
            return new Rational(numerator.multiply(other.denominator, budget)
                    .add(other.numerator.multiply(denominator, budget)), denominator.multiply(other.denominator, budget));
        }

        Rational negate() {
            return new Rational(numerator.negate(), denominator);
        }

        Rational reciprocal() {
            return new Rational(denominator, numerator);
        }

        Rational multiply(Rational other, WorkBudget budget) {
            return new Rational(numerator.multiply(other.numerator, budget), denominator.multiply(other.denominator, budget));
        }

        Rational pow(int exponent, WorkBudget budget) {
            if (exponent == 0 && numerator.isZero()) throw new InvalidExpression();
            Rational result = ONE;
            Rational factor = this;
            while (exponent > 0) {
                if (exponent % 2 == 1) result = result.multiply(factor, budget);
                exponent /= 2;
                if (exponent > 0) factor = factor.multiply(factor, budget);
            }
            return result;
        }
    }

    // A monomial key is its sorted list of variable factors ("aab" represents a^2*b).
    private record Polynomial(Map<String, BigInteger> terms) {
        private static final Polynomial ONE = constant(BigInteger.ONE);

        static Polynomial constant(BigInteger value) {
            return new Polynomial(value.signum() == 0 ? Map.of() : Map.of("", value));
        }

        boolean isZero() {
            return terms.isEmpty();
        }

        Polynomial add(Polynomial other) {
            var result = new HashMap<>(terms);
            other.terms.forEach((key, value) -> addTerm(result, key, value));
            return new Polynomial(result);
        }

        Polynomial negate() {
            var result = new HashMap<String, BigInteger>();
            terms.forEach((key, value) -> result.put(key, value.negate()));
            return new Polynomial(result);
        }

        Polynomial multiply(Polynomial other, WorkBudget budget) {
            if (equals(ONE)) return other;
            if (other.equals(ONE)) return this;
            budget.spend(terms.size() * other.terms.size());
            var result = new HashMap<String, BigInteger>();
            for (var left : terms.entrySet()) {
                for (var right : other.terms.entrySet()) {
                    char[] factors = (left.getKey() + right.getKey()).toCharArray();
                    Arrays.sort(factors);
                    addTerm(result, new String(factors), left.getValue().multiply(right.getValue()));
                }
            }
            return new Polynomial(result);
        }

        void checkSize() {
            if (terms.size() > MAX_TERMS) throw new InvalidExpression();
            for (var term : terms.entrySet()) {
                if (term.getKey().length() > MAX_DEGREE || term.getValue().bitLength() > MAX_COEFFICIENT_BITS) {
                    throw new InvalidExpression();
                }
            }
        }

        private static void addTerm(Map<String, BigInteger> terms, String key, BigInteger value) {
            terms.merge(key, value, (left, right) -> {
                BigInteger sum = left.add(right);
                return sum.signum() == 0 ? null : sum;
            });
        }
    }

    private static final class WorkBudget {
        private int remaining = 2 * MAX_TERMS * MAX_TERMS;

        void spend(int products) {
            remaining -= products;
            if (remaining < 0) throw new InvalidExpression();
        }
    }

    private static final class InvalidExpression extends RuntimeException {
        InvalidExpression() {
            super(null, null, false, false);
        }
    }
}
