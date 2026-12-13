package com.cooobird.datatip.api.session;

import com.cooobird.datatip.api.layout.TipMath;

import net.minecraft.util.Mth;

/// 单个悬停会话拥有的纵向视口滚动状态。
public final class TooltipScrollState {
    private static final long DURATION_NANOS = 120_000_000L;
    private int offset;
    private int start;
    private long startedAt;
    private int maximum;

    public int offset() {
        return offset;
    }

    /// 输入使用目标位置，绘制使用按真实时间插值的位置。
    public int displayedOffset() {
        return displayedOffset(System.nanoTime());
    }

    private int displayedOffset(long now) {
        if (start == offset) return offset;
        double remaining = 1.0 - Mth.clamp((double) (now - startedAt) / DURATION_NANOS, 0.0, 1.0);
        return offset + (int) Math.round((start - offset) * remaining * remaining * remaining);
    }

    public int maximum() {
        return maximum;
    }

    public boolean scrollable() {
        return maximum > 0;
    }

    public void update(int contentHeight, int viewportHeight) {
        maximum = Math.max(0, contentHeight - viewportHeight);
        offset = Math.min(offset, maximum);
        start = Math.min(start, maximum);
    }

    public boolean scrollBy(double delta) {
        if (!scrollable() || delta == 0) return false;
        int step = TipMath.clamp(Math.round(Math.abs(delta) * 18.0), 1, Integer.MAX_VALUE);
        int next = TipMath.clamp((long) offset + (delta > 0 ? -step : step), 0, maximum);
        if (next == offset) return false;
        long now = System.nanoTime();
        start = displayedOffset(now);
        startedAt = now;
        offset = next;
        return true;
    }
}
