package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.RenderCommandPipeline;

/// 每个提示组件只缓存最近一次裁剪结果。
public final class VisiblePlanCache {
    private long layoutId;
    private TipRect viewport;
    private RenderCommandPipeline plan;

    public RenderCommandPipeline get(PreparedLayout layout, int scrollOffset, int width, int height) {
        if (LayoutDebug.mode() != LayoutDebug.Mode.OFF) return layout.renderPlan();
        if (plan == null || layoutId != layout.layoutId() || viewport.y() != scrollOffset
            || viewport.width() != width || viewport.height() != height) {
            viewport = new TipRect(0, scrollOffset, width, height);
            plan = layout.renderPlan().visibleWithin(viewport);
            layoutId = layout.layoutId();
        }
        return plan;
    }
}
