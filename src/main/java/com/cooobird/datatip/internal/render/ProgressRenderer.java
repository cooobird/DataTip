package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.content.ProgressContent;
import net.minecraft.util.Mth;

public final class ProgressRenderer {
    private ProgressRenderer() {
    }

    public static void draw(ProgressContent bar, TipRenderContext context, int x, int y, int renderWidth, float alpha) {
        float clampedProgress = Mth.clamp(bar.progress(), 0, 1);
        int filledWidth = (int) (renderWidth * clampedProgress);
        int background = TipRenderContext.applyAlpha(bar.colorBg(), alpha);
        int foreground = TipRenderContext.applyAlpha(bar.colorFg(), alpha);
        switch (bar.style()) {
            case FLAT -> {
                context.fill(x, y, x + renderWidth, y + bar.height(), background);
                if (filledWidth > 0) {
                    context.fill(x, y, x + filledWidth, y + bar.height(), foreground);
                }
            }
            case GRADIENT -> {
                int backgroundDark = TipRenderContext.applyAlpha(
                    bar.colorBgDark() != null ? bar.colorBgDark() : bar.colorBg(),
                    alpha
                );
                context.fillGradientV(x, y, x + renderWidth, y + bar.height(), background, backgroundDark);
                if (filledWidth > 0) {
                    int foregroundLight = TipRenderContext.applyAlpha(
                        bar.colorFgLight() != null ? bar.colorFgLight() : bar.colorFg(),
                        alpha
                    );
                    context.fillGradientV(x, y, x + filledWidth, y + bar.height(), foregroundLight, foreground);
                }
            }
            case SEGMENTED -> {
                int segmentWidth = 8;
                int gap = 2;
                int segments = (int) Math.max(1, ((long) renderWidth + gap) / (segmentWidth + gap));
                int filledSegments = (int) (segments * clampedProgress);
                for (int index = 0; index < segments; index++) {
                    int segmentX = x + index * (segmentWidth + gap);
                    context.fill(
                        segmentX,
                        y,
                        segmentX + Math.min(renderWidth, segmentWidth),
                        y + bar.height(),
                        index < filledSegments ? foreground : background
                    );
                }
            }
            case ANIMATED -> {
                context.fill(x, y, x + renderWidth, y + bar.height(), background);
                if (filledWidth <= 0) return;
                context.fill(x, y, x + filledWidth, y + bar.height(), foreground);
                int highlightWidth = Mth.clamp(filledWidth / 4, 2, 12);
                int travel = filledWidth + highlightWidth;
                int highlightStart = Math.floorMod(
                    context.tickCount() / bar.animSpeed(),
                    travel
                ) - highlightWidth;
                int clippedStart = Math.max(0, highlightStart);
                int clippedEnd = Math.min(filledWidth, highlightStart + highlightWidth);
                if (clippedEnd > clippedStart) {
                    int highlight = TipRenderContext.applyAlpha(
                        bar.colorFgLight() != null
                            ? bar.colorFgLight()
                            : brighten(bar.colorFg()),
                        alpha
                    );
                    context.fill(x + clippedStart, y, x + clippedEnd, y + bar.height(), highlight);
                }
            }
        }
    }

    private static int brighten(int color) {
        int alpha = color >>> 24;
        if (alpha == 0) alpha = 0xFF;
        int red = Math.min(255, ((color >>> 16) & 0xFF) + 48);
        int green = Math.min(255, ((color >>> 8) & 0xFF) + 48);
        int blue = Math.min(255, (color & 0xFF) + 48);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
