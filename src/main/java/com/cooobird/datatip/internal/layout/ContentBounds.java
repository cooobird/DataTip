package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.layout.TipMath;

/// 组件共用的尺寸与坐标计算。
public final class ContentBounds {
    private ContentBounds() {
    }

    public static int dimension(int value) {
        return Math.max(1, value);
    }

    public static int scaledSize(long value, double scale) {
        return value <= 0 ? 0 : TipMath.clamp(Math.round(value * scale), 1, Integer.MAX_VALUE);
    }

    public static int spacing(int value) {
        return Math.max(0, value);
    }

    public static int add(int... values) {
        long total = 0;
        for (int value : values) {
            total += value;
            if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        }
        return (int) Math.max(0, total);
    }

    public static int coordinate(int origin, long... offsets) {
        long value = origin;
        for (long offset : offsets) {
            value = TipMath.add(value, offset);
        }
        return TipMath.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }
}
