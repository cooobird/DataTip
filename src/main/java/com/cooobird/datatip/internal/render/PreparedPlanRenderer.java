package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.RenderCommandPipeline;
import com.cooobird.datatip.api.render.RenderTransform;

/// 按局部图层顺序执行整棵命令树，命令类型只决定绘制方式。
public final class PreparedPlanRenderer {
    private PreparedPlanRenderer() {
    }

    public static void renderPlan(
        RenderCommandPipeline plan,
        TipRenderContext context,
        int originX,
        int originY,
        int viewportX,
        int viewportY,
        int viewportWidth,
        int viewportHeight,
        float alpha
    ) {
        if (alpha <= 0 || viewportWidth <= 0 || viewportHeight <= 0) return;
        TipRect viewport = new TipRect(viewportX, viewportY, viewportWidth, viewportHeight);
        var renderer = new PreparedCommandRenderer(context, viewport);
        renderer.pushScissor(viewport);
        try {
            var origin = RenderTransform.translation(originX, originY);
            plan.visitVisible(origin, alpha, viewport, context.hoverSeconds(), renderer);
        } finally {
            renderer.popScissor();
        }
    }
}
