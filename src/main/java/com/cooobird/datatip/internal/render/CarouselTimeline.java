package com.cooobird.datatip.internal.render;

import net.minecraft.util.Mth;

/// 轮播的更新和绘制使用同一时间轴，最后五分之一的时间用于过渡。
public record CarouselTimeline(int intervalSeconds) {
    public CarouselTimeline {
        intervalSeconds = Math.max(1, intervalSeconds);
    }

    public Position position(long tick, float partialTick, int count) {
        long interval = intervalSeconds * 20L;
        long duration = interval / 5;
        int index = (int) (tick / interval % count);
        long elapsed = tick % interval - (interval - duration);
        float progress = Mth.clamp((elapsed + partialTick) / duration, 0.0f, 1.0f);
        return new Position(index, (index + 1) % count, progress);
    }

    public record Position(int current, int next, float progress) {
    }
}
