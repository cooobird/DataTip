package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.OverflowPolicy;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.render.PreparedImageDraw;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.internal.render.PreparedOpacity;

/// 统一图像和模型的等比缩放与透明度。
public final class PreparedVisualLayout {
    private PreparedVisualLayout() {
    }

    public static PreparedLayout prepare(
        TipPrepareContext context,
        int naturalBodyWidth,
        int naturalBodyHeight,
        RenderPhase bodyPhase,
        String bodyToken,
        ScaledBodyDraw bodyDraw
    ) {
        int hardWidth = (int) Math.min(Integer.MAX_VALUE, context.measureSpec().hardMaxWidth());
        double bodyScale = naturalBodyWidth > hardWidth
            ? (double) hardWidth / naturalBodyWidth
            : 1.0;
        int bodyWidth = ContentBounds.scaledSize(naturalBodyWidth, bodyScale);
        int bodyHeight = ContentBounds.scaledSize(naturalBodyHeight, bodyScale);
        PreparedImageDraw draw = PreparedOpacity.apply(
            (graphics, x, y, alpha) -> bodyDraw.render(graphics, x, y, bodyScale, alpha),
            bodyPhase == RenderPhase.ISOLATED_MODEL
        );
        return PreparedLeafSupport.draw(
            naturalBodyWidth, naturalBodyHeight, naturalBodyWidth, naturalBodyHeight,
            bodyWidth, bodyHeight, OverflowPolicy.SCALE_DOWN, bodyPhase, bodyToken, draw
        );
    }

    @FunctionalInterface
    public interface ScaledBodyDraw {
        void render(TipRenderContext context, int x, int y, double scale, float alpha);
    }
}
