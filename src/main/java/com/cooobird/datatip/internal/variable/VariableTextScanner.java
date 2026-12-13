package com.cooobird.datatip.internal.variable;

/// 变量文本扫描工具。
final class VariableTextScanner {
    private VariableTextScanner() {
    }

    static int findClosingBrace(String text, int start) {
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            if (text.charAt(i) == '{') depth++;
            if (text.charAt(i) == '}') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    static boolean containsExpression(String text) {
        return text.contains("{") && text.contains("}") && (text.contains("{=") || isExpression(text));
    }

    static boolean isExpression(String text) {
        return text.startsWith("=") || text.contains("|fixed") || text.contains("|percent")
            || text.contains("|compact") || text.contains("?") || text.contains(">") || text.contains("<")
            || text.contains("==") || text.contains("!=") || text.contains("&&") || text.contains("||");
    }

    static boolean isEventVariableName(String text) {
        return !isExpression(text)
            && !text.contains("component:")
            && !text.contains("custom_data:") && !text.contains("nbt:");
    }
}
