package com.cooobird.datatip.api.expression;

import java.util.regex.Pattern;

/// 变量值作为单个操作数参与运算，物品名中的引号和运算符保持原样。
final class ExpressionVariables {
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)(?:[eE][+-]?[0-9]+)?");

    private ExpressionVariables() {
    }

    static Object operand(String value) {
        if (value.equals("true") || value.equals("false")) return Boolean.valueOf(value);
        if (!NUMBER.matcher(value).matches()) return value;
        if (value.contains(".") || value.contains("e") || value.contains("E")) return Double.parseDouble(value);
        return Long.parseLong(value);
    }
}
