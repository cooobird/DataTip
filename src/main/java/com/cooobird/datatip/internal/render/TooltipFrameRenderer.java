package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.theme.TooltipStyle;
import com.cooobird.datatip.api.theme.TooltipStyle.NineSlice;
import com.cooobird.datatip.api.theme.TooltipStyle.Paint;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/// 使用原版定位后的内容矩形。简单配色交还原版，纹理和加粗边框才接管底图。
public final class TooltipFrameRenderer {
    private TooltipFrameRenderer() {
    }

    /// 只改颜色时由原版绘制，不再遍历组件测量宽高。
    public static boolean prepareColors(RenderTooltipEvent.Color event, TooltipStyle style, boolean separator) {
        // 其他监听器已明确隐藏整个底图时，避免再次叠加外框。
        int colors = event.getBackgroundStart() | event.getBackgroundEnd()
            | event.getBorderStart() | event.getBorderEnd();
        if ((colors >>> 24) == 0) return false;
        if (requiresFrame(style, separator)) return true;
        Paint bg = style.background();
        Paint border = style.border();
        if (bg != null) {
            event.setBackgroundStart(tint(bg.top(), bg));
            event.setBackgroundEnd(tint(bg.bottom(), bg));
        }
        if (border != null) {
            event.setBorderStart(border.thickness() == 0 ? 0 : tint(border.top(), border));
            event.setBorderEnd(border.thickness() == 0 ? 0 : tint(border.bottom(), border));
        }
        return style.shadow();
    }

    private static boolean requiresFrame(TooltipStyle style, boolean separator) {
        Paint bg = style.background();
        Paint border = style.border();
        return separator || style.corners() != null || bg != null && bg.texture() != null
            || border != null && (border.texture() != null || border.thickness() > 1);
    }

    public static void draw(RenderTooltipEvent.Color event, TooltipStyle style, int width, int height, int titleHeight) {
        Paint bg = style.background();
        Paint border = style.border();
        boolean separator = titleHeight > 0 && style.separator() != null;
        boolean custom = requiresFrame(style, separator);
        GuiGraphics graphics = event.getGraphics();
        int x = event.getX() - 4;
        int y = event.getY() - 4;
        int w = width + 8;
        int h = height + 8;
        graphics.pose().pushPose();
        try (ModelRenderState ignored = ModelRenderState.capture()) {
            graphics.flush();
            graphics.pose().translate(0, 0, 399);
            if (style.shadow()) {
                graphics.fill(x + w, y + 2, x + w + 2, y + h, 0x60000000);
                graphics.fill(x + 2, y + h, x + w + 2, y + h + 2, 0x60000000);
            }
            if (custom) {
                if (bg == null) bg = new Paint(event.getBackgroundStart(), event.getBackgroundEnd(), 0, 0, null);
                if (border == null) border = new Paint(event.getBorderStart(), event.getBorderEnd(), 1, 0, null);
                paint(graphics, bg, x, y, w, h, false);
                paint(graphics, border, x, y, w, h, true);
                if (style.corners() != null) drawSlices(graphics, style.corners(), x, y, w, h, true, true, 1);
                event.setBackground(0);
                event.setBorderStart(0);
                event.setBorderEnd(0);
            }
            if (separator) {
                // 分隔线位于原版底图之前、标题与正文之间的预留空隙内。
                graphics.pose().translate(0, 0, 1);
                int lineY = event.getY() + titleHeight - 1;
                graphics.fill(event.getX(), lineY, event.getX() + width, lineY + 1, style.separator());
            }
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }

    private static void paint(GuiGraphics graphics, Paint paint, int x, int y, int w, int h, boolean border) {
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
        double ticks = client.gui.getGuiTicks() + client.getTimer().getGameTimeDeltaPartialTick(true);
        return (float) (0.75 + 0.25 * Math.cos(Math.TAU * ticks / paint.pulseTicks()));
    }

    private static int tint(int argb, Paint paint) {
        return Math.round((argb >>> 24) * pulse(paint)) << 24 | (argb & 0xFFFFFF);
    }

    private static void drawSlices(GuiGraphics graphics, NineSlice texture, int x, int y, int w, int h,
                                   boolean border, boolean cornersOnly, float alpha) {
        int slice = texture.slice();
        int edge = Math.min(Math.min(w, h) / 2, border ? Math.min(4, slice) : slice);
        int[] xs = {x, x + edge, x + w - edge, x + w};
        int[] ys = {y, y + edge, y + h - edge, y + h};
        int[] us = {0, slice, texture.width() - slice, texture.width()};
        int[] vs = {0, slice, texture.height() - slice, texture.height()};
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (cornersOnly && (col == 1 || row == 1)) continue;
                if (border && col == 1 && row == 1) continue;
                int width = xs[col + 1] - xs[col];
                int height = ys[row + 1] - ys[row];
                if (width == 0 || height == 0) continue;
                graphics.blit(texture.texture(), xs[col], ys[row], width, height, us[col], vs[row],
                    us[col + 1] - us[col], vs[row + 1] - vs[row], texture.width(), texture.height());
            }
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }
}
