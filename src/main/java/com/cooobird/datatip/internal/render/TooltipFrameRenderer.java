package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.theme.TooltipStyle;
import com.cooobird.datatip.api.theme.TooltipStyle.NineSlice;
import com.cooobird.datatip.api.theme.TooltipStyle.Paint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/// 主题匹配后使用原版定位结果绘制外框，通过透明精灵避免原版底图重复覆盖。
public final class TooltipFrameRenderer {
    private TooltipFrameRenderer() {
    }

    private static final Identifier EMPTY = Identifier.fromNamespaceAndPath("datatip", "empty");

    public static boolean needsFrame(TooltipStyle style, boolean separator) {
        return separator || style.corners() != null || style.background() != null || style.border() != null || style.shadow();
    }

    public static void draw(RenderTooltipEvent.Texture event, TooltipStyle style, int width, int height, int titleHeight) {
        Paint bg = style.background();
        Paint border = style.border();
        boolean separator = titleHeight > 0 && style.separator() != null;
        boolean custom = separator || style.corners() != null || bg != null || border != null;
        GuiGraphicsExtractor graphics = event.getGraphics();
        int x = event.getX() - 4;
        int y = event.getY() - 4;
        int w = width + 8;
        int h = height + 8;
        if (style.shadow()) {
            graphics.fill(x + w, y + 2, x + w + 2, y + h, 0x60000000);
            graphics.fill(x + 2, y + h, x + w + 2, y + h + 2, 0x60000000);
        }
        if (custom) {
            if (bg == null) bg = new Paint(0xF0100010, 0xF0100010, 0, 0, null);
            if (border == null) border = new Paint(0x505000FF, 0x5028007F, 1, 0, null);
            paint(graphics, bg, x, y, w, h, false);
            paint(graphics, border, x, y, w, h, true);
            if (style.corners() != null) drawSlices(graphics, style.corners(), x, y, w, h, true, true, 1);
            event.setTexture(EMPTY);
        }
        if (separator) {
            // 分隔线位于原版底图之前、标题与正文之间的预留空隙内。
            int lineY = event.getY() + titleHeight - 1;
            graphics.fill(event.getX(), lineY, event.getX() + width, lineY + 1, style.separator());
        }
    }

    private static void paint(GuiGraphicsExtractor graphics, Paint paint, int x, int y, int w, int h, boolean border) {
        if (paint.texture() != null) {
            drawSlices(graphics, paint.texture(), x, y, w, h, border, false, pulse(paint));
            return;
        }
        int top = tint(paint.top(), paint);
        int bottom = tint(paint.bottom(), paint);
        if (!border) {
            graphics.fillGradient(x, y, x + w, y + h, top, bottom);
            return;
        }
        int t = paint.thickness();
        if (t == 0) return;
        graphics.fill(x, y, x + w, y + t, top);
        graphics.fill(x, y + h - t, x + w, y + h, bottom);
        graphics.fillGradient(x, y + t, x + t, y + h - t, top, bottom);
        graphics.fillGradient(x + w - t, y + t, x + w, y + h - t, top, bottom);
    }

    private static float pulse(Paint paint) {
        if (paint.pulseTicks() == 0) return 1;
        var client = Minecraft.getInstance();
        double ticks = client.gui.getGuiTicks() + client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        return (float) (0.75 + 0.25 * Math.cos(Math.TAU * ticks / paint.pulseTicks()));
    }

    private static int tint(int argb, Paint paint) {
        return Math.round((argb >>> 24) * pulse(paint)) << 24 | (argb & 0xFFFFFF);
    }

    private static void drawSlices(GuiGraphicsExtractor graphics, NineSlice texture, int x, int y, int w, int h,
                                   boolean border, boolean cornersOnly, float alpha) {
        int slice = texture.slice();
        int edge = Math.min(Math.min(w, h) / 2, border ? Math.min(4, slice) : slice);
        int[] xs = {x, x + edge, x + w - edge, x + w};
        int[] ys = {y, y + edge, y + h - edge, y + h};
        int[] us = {0, slice, texture.width() - slice, texture.width()};
        int[] vs = {0, slice, texture.height() - slice, texture.height()};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (cornersOnly && (col == 1 || row == 1)) continue;
                if (border && col == 1 && row == 1) continue;
                int width = xs[col + 1] - xs[col];
                int height = ys[row + 1] - ys[row];
                if (width == 0 || height == 0) continue;
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture.texture(), xs[col], ys[row], us[col], vs[row], width, height,
                    us[col + 1] - us[col], vs[row + 1] - vs[row], texture.width(), texture.height(), Math.round(alpha * 255) << 24 | 0xFFFFFF);
            }
        }
    }
}
