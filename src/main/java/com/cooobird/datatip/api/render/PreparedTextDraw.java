package com.cooobird.datatip.api.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/// 已完成换行、样式和坐标计算的原版文字阶段绘制动作。
@FunctionalInterface
public interface PreparedTextDraw {
    void render(GuiGraphicsExtractor graphics, Font font, int x, int y, float alpha);
}
