package com.cooobird.datatip.api.expression;

import java.util.Map;

/// 表达式解析器。
///
/// 支持变量、比较、逻辑、算术和三元表达式，用于 tooltip 文本中的动态内容。
///
/// @author cooobird
/// @since 1.2.0
public class ExpressionParser {
    private final ExpressionReader reader;
    private final Map<String, String> variables;

    /// 创建表达式解析器。
    ///
    /// @param expression 表达式字符串
    public ExpressionParser(String expression) {
        this(expression, Map.of());
    }

    private ExpressionParser(String expression, Map<String, String> variables) {
        this.reader = new ExpressionReader(expression);
        this.variables = variables;
    }

    /// 解析并求值表达式。
    ///
    /// @param expression 表达式字符串
    /// @param variables  变量映射
    /// @return 求值结果，可能是 Boolean、Number 或 String
    public static Object evaluate(String expression, Map<String, String> variables) {
        try {
            ExpressionParser parser = new ExpressionParser(expression, variables);
            Object value = parser.parseExpression();
            parser.reader.skipWhitespace();
            return parser.reader.peek() == '\0' ? value : expression;
        } catch (Exception e) {
            return expression;
        }
    }

    private Object parseExpression() {
        reader.skipWhitespace();

        Object condition = parseOr();

        reader.skipWhitespace();
        if (reader.peek() == '?') {
            reader.advance();
            reader.skipWhitespace();

            Object trueValue = parseExpression();
            reader.skipWhitespace();

            if (reader.peek() == ':') {
                reader.advance();
                reader.skipWhitespace();
                Object falseValue = parseExpression();

                return ExpressionValues.toBoolean(condition) ? trueValue : falseValue;
            }
            throw new IllegalArgumentException("Missing alternative in conditional expression");
        }

        return condition;
    }

    private Object parseOr() {
        Object left = parseAnd();

        reader.skipWhitespace();
        while (reader.peek() == '|' && reader.peekNext() == '|') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            Object right = parseAnd();
            left = ExpressionOperations.or(left, right);
            reader.skipWhitespace();
        }

        return left;
    }

    private Object parseAnd() {
        Object left = parseEquality();

        reader.skipWhitespace();
        while (reader.peek() == '&' && reader.peekNext() == '&') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            Object right = parseEquality();
            left = ExpressionOperations.and(left, right);
            reader.skipWhitespace();
        }

        return left;
    }

    private Object parseEquality() {
        Object left = parseComparison();

        reader.skipWhitespace();
        if (reader.peek() == '=' && reader.peekNext() == '=') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.isEqual(left, parseComparison());
        } else if (reader.peek() == '!' && reader.peekNext() == '=') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.isNotEqual(left, parseComparison());
        }

        return left;
    }

    private Object parseComparison() {
        Object left = parseAddition();

        reader.skipWhitespace();
        if (reader.peek() == '>' && reader.peekNext() == '=') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.compare(left, parseAddition(), ">=");
        } else if (reader.peek() == '<' && reader.peekNext() == '=') {
            reader.advance();
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.compare(left, parseAddition(), "<=");
        } else if (reader.peek() == '>') {
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.compare(left, parseAddition(), ">");
        } else if (reader.peek() == '<') {
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.compare(left, parseAddition(), "<");
        }

        return left;
    }

    private Object parseAddition() {
        Object left = parseMultiplication();

        reader.skipWhitespace();
        while (reader.peek() == '+' || reader.peek() == '-') {
            char op = reader.advance();
            reader.skipWhitespace();
            Object right = parseMultiplication();
            left = op == '+'
                ? ExpressionOperations.add(left, right)
                : ExpressionOperations.subtract(left, right);
            reader.skipWhitespace();
        }

        return left;
    }

    private Object parseMultiplication() {
        Object left = parseUnary();

        reader.skipWhitespace();
        while (reader.peek() == '*' || reader.peek() == '/') {
            char op = reader.advance();
            reader.skipWhitespace();
            Object right = parseUnary();
            left = op == '*'
                ? ExpressionOperations.multiply(left, right)
                : ExpressionOperations.divide(left, right);
            reader.skipWhitespace();
        }

        return left;
    }

    private Object parseUnary() {
        reader.skipWhitespace();

        if (reader.peek() == '!') {
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.not(parseUnary());
        } else if (reader.peek() == '-') {
            reader.advance();
            reader.skipWhitespace();
            return ExpressionOperations.negate(parseUnary());
        }

        return parsePrimary();
    }

    private Object parsePrimary() {
        reader.skipWhitespace();

        char c = reader.peek();
        if (c == '\'' || c == '"') {
            return reader.readString();
        }
        if (Character.isDigit(c) || c == '.') {
            return reader.readNumber();
        }
        if (c == '(') {
            reader.advance();
            reader.skipWhitespace();
            Object value = parseExpression();
            reader.skipWhitespace();
            if (reader.advance() != ')') throw new IllegalArgumentException("Unclosed expression");
            return value;
        }

        boolean wrapped = c == '{';
        if (wrapped) reader.advance();
        Object key = reader.readIdentifier();
        if ("".equals(key)) throw new IllegalArgumentException("Missing expression operand");
        if (wrapped && reader.advance() != '}') throw new IllegalArgumentException("Unclosed variable");
        if (key instanceof String name && variables.containsKey(name))
            return ExpressionVariables.operand(variables.get(name));
        return key;
    }
}
