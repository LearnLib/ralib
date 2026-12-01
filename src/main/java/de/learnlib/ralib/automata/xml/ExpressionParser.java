/*
 * Copyright (C) 2014-2015 The LearnLib Contributors
 * This file is part of LearnLib, http://www.learnlib.de/.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.learnlib.ralib.automata.xml;

import java.util.Map;
import java.util.Objects;

import de.learnlib.ralib.data.SymbolicDataValue;
import gov.nasa.jpf.constraints.api.Expression;
import gov.nasa.jpf.constraints.expressions.Negation;
import gov.nasa.jpf.constraints.expressions.NumericBooleanExpression;
import gov.nasa.jpf.constraints.expressions.NumericComparator;
import gov.nasa.jpf.constraints.util.ExpressionUtil;

/** Parses Boolean expressions with precedence !, &amp;&amp;, then ||. */
public class ExpressionParser {

    public sealed interface Node permits Literal, Comparison, Not, And, Or {
    }

    public record Literal(boolean value) implements Node {
    }

    public record Comparison(String left, NumericComparator operator, String right) implements Node {
    }

    public record Not(Node operand) implements Node {
    }

    public record And(Node left, Node right) implements Node {
    }

    public record Or(Node left, Node right) implements Node {
    }

    private final Expression<Boolean> predicate;

    /** Parses an XML guard, where an empty guard means true. */
    public ExpressionParser(String input, Map<String, SymbolicDataValue> variables) {
        predicate = input.isBlank() ? ExpressionUtil.TRUE : toPredicate(parse(input), variables);
    }

    public Expression<Boolean> getPredicate() {
        return predicate;
    }

    /** Parses an expression without resolving variable names. */
    public static Node parse(String input) {
        return new Parser(input).parse();
    }

    private static Expression<Boolean> toPredicate(Node node, Map<String, SymbolicDataValue> variables) {
        return switch (node) {
            case Literal literal -> literal.value() ? ExpressionUtil.TRUE : ExpressionUtil.FALSE;
            case Comparison comparison -> new NumericBooleanExpression(
                    resolve(comparison.left(), variables), comparison.operator(),
                    resolve(comparison.right(), variables));
            case Not not -> new Negation(toPredicate(not.operand(), variables));
            case And and -> ExpressionUtil.and(toPredicate(and.left(), variables),
                    toPredicate(and.right(), variables));
            case Or or -> ExpressionUtil.or(toPredicate(or.left(), variables),
                    toPredicate(or.right(), variables));
        };
    }

    private static SymbolicDataValue resolve(String name, Map<String, SymbolicDataValue> variables) {
        SymbolicDataValue value = variables.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Unknown variable '" + name + "'");
        }
        return value;
    }

    private static final class Parser {

        private final String input;
        private int position;

        private Parser(String input) {
            this.input = Objects.requireNonNull(input, "input");
        }

        private Node parse() {
            Node result = disjunction();
            skipWhitespace();
            if (position != input.length()) {
                throw error("Unexpected input");
            }
            return result;
        }

        private Node disjunction() {
            Node result = conjunction();
            while (consume("||")) {
                result = new Or(result, conjunction());
            }
            return result;
        }

        private Node conjunction() {
            Node result = unary();
            while (consume("&&")) {
                result = new And(result, unary());
            }
            return result;
        }

        private Node unary() {
            if (consume("!")) {
                return new Not(unary());
            }
            if (consume("(")) {
                Node result = disjunction();
                if (!consume(")")) {
                    throw error("Expected ')'");
                }
                return result;
            }
            String left = identifier();
            if (left.equals("true") || left.equals("false")) {
                return new Literal(Boolean.parseBoolean(left));
            }
            return new Comparison(left, comparator(), identifier());
        }

        private NumericComparator comparator() {
            if (consume("==")) {
                return NumericComparator.EQ;
            }
            if (consume("!=")) {
                return NumericComparator.NE;
            }
            if (consume("<=")) {
                return NumericComparator.LE;
            }
            if (consume(">=")) {
                return NumericComparator.GE;
            }
            if (consume("<")) {
                return NumericComparator.LT;
            }
            if (consume(">")) {
                return NumericComparator.GT;
            }
            throw error("Expected a comparison operator");
        }

        private String identifier() {
            skipWhitespace();
            int start = position;
            if (position == input.length() || !isIdPart(input.codePointAt(position))) {
                throw error("Expected a variable or Boolean literal");
            }
            do {
                position += Character.charCount(input.codePointAt(position));
            } while (position < input.length() && isIdPart(input.codePointAt(position)));
            return input.substring(start, position);
        }

        private boolean isIdPart(int codePoint) {
        	return Character.isAlphabetic(codePoint) || Character.isDigit(codePoint) || codePoint == '_';
        }

        private boolean consume(String token) {
            skipWhitespace();
            if (!input.startsWith(token, position)) {
                return false;
            }
            position += token.length();
            return true;
        }

        private void skipWhitespace() {
            while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
                position++;
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at position " + position + " in '" + input + "'");
        }
    }
}
