package com.mathweb.util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Compares short algebraic expressions exactly with positive bases for non-integer powers. */
public final class AlgebraicAnswer {
    private static final int MAX_LENGTH = 200;
    private static final int MAX_EXPONENT = 24;
    private static final int MAX_DEGREE = 64;
    private static final int MAX_TERMS = 64;
    private static final int MAX_COEFFICIENT_BITS = 1_024;

    private AlgebraicAnswer() { }

    public static boolean isValid(String expression) {
        try {
            parse(expression, new Algebra());
            return true;
        } catch (InvalidExpression e) {
            return false;
        }
    }

    /** Identity on the common domain of the two expressions. */
    public static boolean matches(String expected, String submitted) {
        try {
            var algebra = new Algebra();
            Rational left = parse(expected, algebra);
            Rational right = parse(submitted, algebra);
            algebra.resetBudget();
            return left.equivalent(right, algebra);
        } catch (InvalidExpression e) {
            return false;
        }
    }

    private static Rational parse(String input, Algebra algebra) {
        if (input == null || input.length() > MAX_LENGTH) throw new InvalidExpression();
        algebra.resetBudget();
        var parser = new Parser(input, algebra);
        Rational result = parser.sum();
        if (parser.peek() != -1) throw new InvalidExpression();
        return result;
    }

    private static final class Parser {
        private final String input;
        private final Algebra algebra;
        private int index;
        private boolean inExponent;

        Parser(String input, Algebra algebra) {
            this.input = input.replace('\u2212', '-').replace('\u00D7', '*')
                    .replace('\u00B7', '*').replace('\u00F7', '/');
            this.algebra = algebra;
        }

        Rational sum() {
            Rational result = product();
            while (true) {
                if (take('+')) result = result.add(product(), algebra);
                else if (take('-')) result = result.add(product().negate(), algebra);
                else return result;
            }
        }

        private Rational product() {
            Rational result = signedPower();
            while (true) {
                if (take('*')) result = result.multiply(signedPower(), algebra);
                else if (take('/')) result = result.multiply(signedPower().reciprocal(), algebra);
                else if (isVariable(peek()) || peek() == '(') result = result.multiply(power(), algebra);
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
            Rational exponent = exponent();
            return algebra.power(base, exponent, inExponent);
        }

        private Rational exponent() {
            boolean previous = inExponent;
            inExponent = true;
            try {
                boolean negative = take('-');
                if (!negative) take('+');
                Rational value = atom();
                return negative ? value.negate() : value;
            } finally {
                inExponent = previous;
            }
        }

        private Rational atom() {
            if (take('(')) {
                Rational inner = sum();
                if (!take(')')) throw new InvalidExpression();
                return inner;
            }
            if (isVariable(peek())) {
                return Rational.factor(new Variable(input.charAt(index++)), new IntegerExponent(1));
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

        static Rational factor(Base base, Exponent exponent) {
            return new Rational(new Polynomial(Map.of(new Monomial(Map.of(base, exponent)), BigInteger.ONE)), Polynomial.ONE);
        }

        static Rational constant(int value) {
            return new Rational(Polynomial.constant(BigInteger.valueOf(value)), Polynomial.ONE);
        }

        Fraction fraction() {
            BigInteger n = numerator.constantValue();
            BigInteger d = denominator.constantValue();
            return n == null || d == null ? null : new Fraction(n, d);
        }

        boolean equivalent(Rational other, Algebra algebra) {
            if (denominator.equals(other.denominator)) return numerator.equals(other.numerator);
            return numerator.multiply(other.denominator, algebra).equals(other.numerator.multiply(denominator, algebra));
        }

        Rational add(Rational other, Algebra algebra) {
            if (denominator.equals(other.denominator)) {
                return new Rational(numerator.add(other.numerator), denominator);
            }
            return new Rational(numerator.multiply(other.denominator, algebra)
                    .add(other.numerator.multiply(denominator, algebra)), denominator.multiply(other.denominator, algebra));
        }

        Rational negate() {
            return new Rational(numerator.negate(), denominator);
        }

        Rational reciprocal() {
            return new Rational(denominator, numerator);
        }

        Rational multiply(Rational other, Algebra algebra) {
            return new Rational(numerator.multiply(other.numerator, algebra), denominator.multiply(other.denominator, algebra));
        }

        Rational pow(int exponent, Algebra algebra) {
            if (exponent == 0 && numerator.isZero()) throw new InvalidExpression();
            Rational result = ONE;
            Rational factor = exponent < 0 ? reciprocal() : this;
            exponent = Math.abs(exponent);
            while (exponent > 0) {
                if (exponent % 2 == 1) result = result.multiply(factor, algebra);
                exponent /= 2;
                if (exponent > 0) factor = factor.multiply(factor, algebra);
            }
            return result;
        }
    }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        Fraction {
            BigInteger divisor = numerator.gcd(denominator);
            if (denominator.signum() < 0) divisor = divisor.negate();
            numerator = numerator.divide(divisor);
            denominator = denominator.divide(divisor);
        }

        boolean integer() {
            return denominator.equals(BigInteger.ONE);
        }
    }

    private interface Base { }

    private record Variable(char name) implements Base { }

    private static final class CompoundBase implements Base {
        private final Rational value;

        CompoundBase(Rational value) {
            this.value = value;
        }
    }

    private interface Exponent {
        Rational rational();
    }

    private record IntegerExponent(int value) implements Exponent {
        @Override
        public Rational rational() {
            return Rational.constant(value);
        }
    }

    private static final class SymbolicExponent implements Exponent {
        private final Rational value;

        SymbolicExponent(Rational value) {
            this.value = value;
        }

        @Override
        public Rational rational() {
            return value;
        }
    }

    private record Monomial(Map<Base, Exponent> factors) {
        private static final Monomial ONE = new Monomial(Map.of());

        Monomial multiply(Monomial other, Algebra algebra) {
            if (factors.isEmpty()) return other;
            if (other.factors.isEmpty()) return this;
            var result = new HashMap<>(factors);
            other.factors.forEach((base, exponent) -> result.merge(base, exponent, algebra::addExponents));
            return new Monomial(result);
        }

        int degree() {
            return factors.values().stream()
                    .mapToInt(exponent -> exponent instanceof IntegerExponent n ? Math.abs(n.value) : 1)
                    .sum();
        }
    }

    private record Polynomial(Map<Monomial, BigInteger> terms) {
        private static final Polynomial ONE = constant(BigInteger.ONE);

        static Polynomial constant(BigInteger value) {
            return new Polynomial(value.signum() == 0 ? Map.of() : Map.of(Monomial.ONE, value));
        }

        BigInteger constantValue() {
            if (terms.isEmpty()) return BigInteger.ZERO;
            return terms.size() == 1 ? terms.get(Monomial.ONE) : null;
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
            var result = new HashMap<Monomial, BigInteger>();
            terms.forEach((key, value) -> result.put(key, value.negate()));
            return new Polynomial(result);
        }

        Polynomial multiply(Polynomial other, Algebra algebra) {
            if (equals(ONE)) return other;
            if (other.equals(ONE)) return this;
            algebra.spend(terms.size() * other.terms.size());
            var result = new HashMap<Monomial, BigInteger>();
            for (var left : terms.entrySet()) {
                for (var right : other.terms.entrySet()) {
                    Monomial monomial = left.getKey().multiply(right.getKey(), algebra);
                    addTerm(result, monomial, left.getValue().multiply(right.getValue()));
                }
            }
            return new Polynomial(result);
        }

        void checkSize() {
            if (terms.size() > MAX_TERMS) throw new InvalidExpression();
            for (var term : terms.entrySet()) {
                if (term.getKey().degree() > MAX_DEGREE || term.getValue().bitLength() > MAX_COEFFICIENT_BITS) {
                    throw new InvalidExpression();
                }
            }
        }

        private static void addTerm(Map<Monomial, BigInteger> terms, Monomial key, BigInteger value) {
            terms.merge(key, value, (left, right) -> {
                BigInteger sum = left.add(right);
                return sum.signum() == 0 ? null : sum;
            });
        }
    }

    private static final class Algebra {
        private static final BigInteger EXPONENT_LIMIT = BigInteger.valueOf(MAX_EXPONENT);
        private final List<SymbolicExponent> exponents = new ArrayList<>();
        private final List<CompoundBase> bases = new ArrayList<>();
        private int remaining;

        void resetBudget() {
            remaining = 2 * MAX_TERMS * MAX_TERMS;
        }

        Rational power(Rational base, Rational value, boolean inExponent) {
            Fraction exponent = value.fraction();
            if (exponent != null && exponent.integer()) {
                if (exponent.numerator.abs().compareTo(EXPONENT_LIMIT) > 0) throw new InvalidExpression();
                return base.pow(exponent.numerator.intValue(), this);
            }
            if (inExponent) throw new InvalidExpression();

            Fraction constant = base.fraction();
            if (constant != null) {
                if (constant.numerator.signum() < 0) throw new InvalidExpression();
                if (constant.numerator.signum() == 0) {
                    if (exponent == null || exponent.numerator.signum() <= 0) throw new InvalidExpression();
                    return Rational.constant(0);
                }
                if (constant.numerator.equals(constant.denominator)) return Rational.ONE;
                if (exponent != null && exponent.denominator.compareTo(EXPONENT_LIMIT) <= 0
                        && exponent.numerator.abs().compareTo(EXPONENT_LIMIT) <= 0) {
                    int degree = exponent.denominator.intValue();
                    BigInteger n = exactRoot(constant.numerator, degree);
                    BigInteger d = exactRoot(constant.denominator, degree);
                    if (n != null && d != null) {
                        return new Rational(Polynomial.constant(n), Polynomial.constant(d)).pow(exponent.numerator.intValue(), this);
                    }
                }
            }
            return Rational.factor(baseFor(base), exponentFor(value));
        }

        private BigInteger exactRoot(BigInteger value, int degree) {
            BigInteger low = BigInteger.ONE;
            BigInteger high = BigInteger.ONE.shiftLeft((value.bitLength() + degree - 1) / degree);
            while (low.compareTo(high) <= 0) {
                spend(1);
                BigInteger middle = low.add(high).shiftRight(1);
                int comparison = middle.pow(degree).compareTo(value);
                if (comparison == 0) return middle;
                if (comparison < 0) low = middle.add(BigInteger.ONE);
                else high = middle.subtract(BigInteger.ONE);
            }
            return null;
        }

        private Base baseFor(Rational value) {
            if (value.denominator.equals(Polynomial.ONE) && value.numerator.terms.size() == 1) {
                var term = value.numerator.terms.entrySet().iterator().next();
                if (term.getValue().equals(BigInteger.ONE) && term.getKey().factors.size() == 1) {
                    var factor = term.getKey().factors.entrySet().iterator().next();
                    if (factor.getValue().equals(new IntegerExponent(1))) return factor.getKey();
                }
            }
            for (CompoundBase base : bases) {
                spend(1);
                if (base.value.equivalent(value, this)) return base;
            }
            var base = new CompoundBase(value);
            bases.add(base);
            return base;
        }

        private Exponent exponentFor(Rational value) {
            Fraction fraction = value.fraction();
            if (fraction != null && fraction.integer()) {
                if (fraction.numerator.abs().compareTo(BigInteger.valueOf(MAX_DEGREE)) > 0) throw new InvalidExpression();
                return new IntegerExponent(fraction.numerator.intValue());
            }
            for (SymbolicExponent exponent : exponents) {
                spend(1);
                if (exponent.value.equivalent(value, this)) return exponent;
            }
            var exponent = new SymbolicExponent(value);
            exponents.add(exponent);
            return exponent;
        }

        // Map.merge removes a factor if its exponents cancel to zero.
        Exponent addExponents(Exponent left, Exponent right) {
            Exponent sum = left instanceof IntegerExponent l && right instanceof IntegerExponent r
                    ? new IntegerExponent(l.value + r.value)
                    : exponentFor(left.rational().add(right.rational(), this));
            return sum instanceof IntegerExponent n && n.value == 0 ? null : sum;
        }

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
