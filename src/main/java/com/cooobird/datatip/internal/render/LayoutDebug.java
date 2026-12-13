package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.layout.TipMath;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.RenderCommand;
import com.cooobird.datatip.api.render.RenderCommandGroup;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/// 按帧汇总实际绘制的命令，在 Tooltip 的裁剪栈恢复后统一显示。
@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class LayoutDebug {
    public enum Mode {OFF, BOUNDS, DETAILS}

    private static final int VIEWPORT = 0xFF77EE90;
    private static final int ALLOCATION = 0xFF43D9F5;
    private static final int DRAW = 0xFFFFCF50;
    private static final int CLIPPED = 0xFFFF5378;
    private static Mode mode = Mode.OFF;
    private static LayoutDebug frame;
    private static int selected;
    private static int count;
    private static long lastSession = -1;

    private final List<Box> boxes = new ArrayList<>();
    private final List<TipRect> viewports = new ArrayList<>();
    private TipRect tooltip;
    private int order;

    private record Box(TipRect bounds, TipRect visible, int color, String name) {
    }

    private LayoutDebug() {
    }

    public static Mode mode() {
        return mode;
    }

    public static void setMode(Mode value) {
        mode = value;
        selected = 0;
        count = 0;
        frame = null;
    }

    static LayoutDebug current() {
        if (mode == Mode.OFF) return null;
        if (frame == null) frame = new LayoutDebug();
        return frame;
    }

    @SubscribeEvent
    public static void begin(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        frame = null;
        count = 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tooltip(RenderTooltipEvent.Color event) {
        if (mode != Mode.DETAILS || event.getComponents().isEmpty()) return;
        int width = 0;
        int height = event.getComponents().size() == 1 ? -2 : 0;
        for (var component : event.getComponents()) {
            width = Math.max(width, component.getWidth(event.getFont()));
            height += component.getHeight();
        }
        current().reserve(new TipRect(event.getX() - 5, event.getY() - 5, width + 10, height + 10));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (mode != Mode.DETAILS || !Screen.hasAltDown() || count == 0 || event.getScrollDelta() == 0) return;
        selected = Math.floorMod(selected + (event.getScrollDelta() > 0 ? -1 : 1), count);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void screen(ScreenEvent.Render.Post event) {
        finish(event.getGuiGraphics());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hud(RenderGuiEvent.Post event) {
        finish(event.getGuiGraphics());
    }

    private static void finish(GuiGraphics graphics) {
        if (frame == null || frame.viewports.isEmpty()) return;
        frame.draw(graphics);
        frame = null;
    }

    private void reserve(TipRect rect) {
        tooltip = tooltip == null ? rect : tooltip.union(rect);
    }

    void viewport(TipRect rect) {
        var session = TooltipSessionContext.current();
        if (session != null && lastSession != session.sessionId()) {
            selected = 0;
            lastSession = session.sessionId();
        }
        viewports.add(rect);
        reserve(rect);
    }

    void layer(RenderCommandGroup group, TipRect bounds, TipRect clip) {
        if (!bounds.intersects(clip)) return;
        String label = mode == Mode.DETAILS
            ? Component.translatable("command.datatip.debug_layout.slot", group.sourceIndex() + 1, group.offsetZ()).getString()
            : "";
        boxes.add(new Box(bounds, bounds.intersection(clip), ALLOCATION, label));
    }

    void command(RenderCommand command, TipRect bounds, TipRect clip) {
        TipRect visible = bounds.intersection(clip);
        String label = mode == Mode.DETAILS ? "#" + ++order + " " + command.token() : "";
        boxes.add(new Box(bounds, visible, visible.equals(bounds) ? DRAW : CLIPPED, label));
    }

    private void draw(GuiGraphics graphics) {
        graphics.flush();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, 800);
            if (mode == Mode.BOUNDS || boxes.isEmpty()) {
                var outlines = new LinkedHashMap<TipRect, Integer>();
                for (var box : boxes) outlines.put(box.visible(), box.color());
                for (var viewport : viewports) outlines.put(viewport, VIEWPORT);
                outlines.forEach((rect, color) -> outline(graphics, rect, color));
                return;
            }
            count = boxes.size();
            selected = Math.min(selected, count - 1);
            Box box = boxes.get(selected);
            // 详情高亮放在边界外，避免盖住紧贴边缘的字形。
            var rect = box.visible();
            outline(graphics, new TipRect(rect.x() - 1, rect.y() - 1, rect.width() + 2, rect.height() + 2), box.color());
            drawPanel(graphics, Minecraft.getInstance().font, box);
        } finally {
            graphics.flush();
            graphics.pose().popPose();
        }
    }

    private static void outline(GuiGraphics graphics, TipRect rect, int color) {
        graphics.renderOutline((int) rect.x(), (int) rect.y(), (int) rect.width(), (int) rect.height(), color);
    }

    private void drawPanel(GuiGraphics graphics, Font font, Box box) {
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        int left = (int) tooltip.x() - 8;
        int right = screenWidth - (int) tooltip.right() - 8;
        int above = (int) tooltip.y() - 8;
        int below = screenHeight - (int) tooltip.bottom() - 8;
        int line = font.lineHeight + 3;
        int height = line * 5 + 9;
        int sideWidth = Math.max(left, right);
        int verticalSpace = Math.max(above, below);
        boolean side = sideWidth >= 96 || sideWidth >= 48 && verticalSpace < height;
        int width = Math.min(134, side ? sideWidth : screenWidth - 8);
        int available = side ? screenHeight - 8 : verticalSpace;
        if (width < 48 || available < line + 8) return;
        int rows = Math.min(5, (available - 8) / line);
        height = rows * line + 8;
        int x = side ? (right >= left ? (int) tooltip.right() + 4 : (int) tooltip.x() - width - 4)
            : TipMath.clamp(tooltip.x(), 4, screenWidth - width - 4);
        int y = side ? TipMath.clamp(tooltip.y(), 4, screenHeight - height - 4)
            : (below >= above ? (int) tooltip.bottom() + 4 : (int) tooltip.y() - height - 4);
        var bounds = box.bounds();
        var origin = viewports.get(0);
        String index = (selected + 1) + "/" + count;
        String size = bounds.width() + " × " + bounds.height() + " px";
        String position = "X " + (bounds.x() - origin.x()) + "   Y " + (bounds.y() - origin.y());
        String hint = Component.translatable("command.datatip.debug_layout.scroll").getString();
        String[] lines = rows >= 4
            ? new String[]{index + "   DataTip", box.name(), size, position, hint}
            : new String[]{index + "  " + box.name(), size, position};
        graphics.fill(x, y, x + width, y + height, 0xFC101522);
        graphics.fill(x, y, x + 2, y + height, box.color());
        for (int i = 0; i < rows; i++) {
            String value = font.plainSubstrByWidth(lines[i], width - 10);
            int color = i == 1 ? box.color() : i == 0 || i == 4 ? 0xFF9BB1C9 : 0xFFF4F7FF;
            graphics.drawString(font, value, x + 6, y + 5 + i * line, color, false);
        }
    }
}
