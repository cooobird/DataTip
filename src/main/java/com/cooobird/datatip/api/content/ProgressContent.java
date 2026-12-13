package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.layout.OverflowPolicy;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedLeafSupport;
import com.cooobird.datatip.internal.render.ProgressRenderer;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/// 进度条内容，支持多种样式：平面、渐变、分段、动画。
public record ProgressContent(
    float progress,                // 进度值
    int width,                     // 宽度
    int height,                    // 高度
    int colorFg,                   // 前景色
    int colorBg,                   // 背景色
    @Nullable Integer colorFgLight, // 前景色
    @Nullable Integer colorBgDark,  // 背景色
    ProgressStyle style,           // 样式
    boolean animated,              // 是否动画
    int animSpeed
) implements BindableContent {
    private static final Set<String> BINDINGS = Set.of("progress", "width", "height", "colorFg", "colorBg", "animSpeed");

    public enum ProgressStyle {
        FLAT, GRADIENT, SEGMENTED, ANIMATED
    }

    public ProgressContent {
        if (animated) style = ProgressStyle.ANIMATED;
        if (style == null) style = ProgressStyle.GRADIENT;
        if (!Float.isFinite(progress)) progress = 0;
        width = ContentBounds.dimension(width);
        height = ContentBounds.dimension(height);
        animated = style == ProgressStyle.ANIMATED;
        animSpeed = ContentBounds.dimension(animSpeed);
    }

    public static ProgressContent of(float progress, int width) {
        return new ProgressContent(progress, width, 8,
            0xFF55FF55, 0xFF333333, 0xFF81C784, 0xFF1A1A1A,
            ProgressStyle.GRADIENT, false, 0);
    }

    public static ProgressContent colored(float progress, int width, int colorFg) {
        return new ProgressContent(progress, width, 8,
            colorFg, 0xFF333333, null, null,
            ProgressStyle.FLAT, false, 0);
    }

    public static ProgressContent segmented(float progress, int width, int segments) {
        return new ProgressContent(progress, width * segments, 8,
            0xFF55FF55, 0xFF333333, null, null,
            ProgressStyle.SEGMENTED, false, 0);
    }

    public static ProgressContent animated(float progress, int width, int speed) {
        return new ProgressContent(progress, width, 8,
            0xFF55FF55, 0xFF333333, 0xFF81C784, 0xFF1A1A1A,
            ProgressStyle.ANIMATED, true, speed);
    }

    @Override
    public boolean isAnimated() {
        return animated;
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public ProgressContent bind(BindingValues values) {
        return new ProgressContent((float) values.number("progress", progress),
            values.pixels("width", width, 1), values.pixels("height", height, 1),
            values.color("colorFg", colorFg), values.color("colorBg", colorBg), colorFgLight, colorBgDark,
            style, animated, values.pixels("animSpeed", animSpeed, 1));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        int barWidth = (int) Math.min(width, context.measureSpec().hardMaxWidth());
        return PreparedLeafSupport.draw(width, height, width, height, barWidth, height,
            OverflowPolicy.SCALE_DOWN, RenderPhase.OVERLAY, "progress",
            (graphics, x, y, alpha) -> ProgressRenderer.draw(this, graphics, x, y, barWidth, alpha));
    }
}
