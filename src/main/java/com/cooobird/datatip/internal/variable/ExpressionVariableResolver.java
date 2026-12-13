package com.cooobird.datatip.internal.variable;

import com.cooobird.datatip.api.expression.ExpressionParser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.regex.Pattern;

/// 解析文本中的表达式变量。
final class ExpressionVariableResolver {
    private static final Pattern FORMAT = Pattern.compile("(?<!\\|)\\|(fixed|percent|compact)(?::([0-9]))?$");
    private static final String[] UNITS = {"", "K", "M", "B", "T"};

    private ExpressionVariableResolver() {
    }

    static String resolve(String text, Map<String, String> variables) {
        if (!VariableTextScanner.containsExpression(text)) {
            return text;
        }

        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            if (text.charAt(i) == '{') {
                int end = VariableTextScanner.findClosingBrace(text, i);
                if (end > i) {
                    String expr = text.substring(i + 1, end);

                    if (VariableTextScanner.isExpression(expr)) {
                        result.append(evaluate(expr, variables));
                    } else {
                        result.append('{').append(expr).append('}');
                    }

                    i = end + 1;
                    continue;
                }
            }
            result.append(text.charAt(i));
            i++;
        }
        return result.toString();
    }

    private static String evaluate(String body, Map<String, String> variables) {
        var format = FORMAT.matcher(body);
        boolean formatted = format.find();
        String source = formatted ? body.substring(0, format.start()) : body;
        if (source.startsWith("=")) source = source.substring(1).trim();
        Object value = ExpressionParser.evaluate(source, variables);
        if (value == null) return "";
        if (!formatted || !(value instanceof Number numeric) || !Double.isFinite(numeric.doubleValue()))
            return value.toString();
        String kind = format.group(1);
        int digits = format.group(2) == null ? 0 : Integer.parseInt(format.group(2));
        BigDecimal number = new BigDecimal(numeric.toString());
        int unit = 0;
        if (kind.equals("percent")) number = number.movePointRight(2);
        if (kind.equals("compact")) {
            while (unit < UNITS.length - 1 && number.abs().setScale(digits, RoundingMode.HALF_UP)
                .compareTo(BigDecimal.valueOf(1000)) >= 0) {
                number = number.movePointLeft(3);
                unit++;
            }
        }
        String suffix = kind.equals("percent") ? "%" : UNITS[unit];
        return number.setScale(digits, RoundingMode.HALF_UP).toPlainString() + suffix;
    }
}
