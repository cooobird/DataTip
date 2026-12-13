package com.cooobird.datatip.internal.chart;

import java.util.Locale;

/// 仅格式化图例，图形计算保留原始精度。
final class ChartValues {
    private ChartValues() {
    }

    static String display(String resolved) {
        if (resolved == null || resolved.isBlank()) return "0";
        try {
            return String.format(Locale.ROOT, "%.0f", Double.parseDouble(resolved));
        } catch (NumberFormatException ignored) {
            return resolved;
        }
    }
}
