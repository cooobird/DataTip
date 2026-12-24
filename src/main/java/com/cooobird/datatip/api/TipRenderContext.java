package com.cooobird.datatip.api;

import com.cooobird.datatip.api.util.VariableResolver;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;

/// Tooltip 渲染上下文。
/// 封装 GuiGraphicsExtractor、字体、动画状态和当前物品栈，提供内容渲染时需要的常用绘制方法。
///
/// @param graphics    GuiGraphicsExtractor 实例
/// @param font        字体渲染器
/// @param tickCount   当前 tick 计数
/// @param partialTick 帧间插值
/// @param itemStack   当前物品栈，用于变量解析
/// @author cooobird
/// @since 1.2.0
public record TipRenderContext(GuiGraphicsExtractor graphics, Font font, int tickCount, float partialTick,
                               ItemStack itemStack,
                               double hoverSeconds) {
    public TipRenderContext(GuiGraphicsExtractor graphics, Font font, int tickCount, float partialTick, ItemStack itemStack) {
        this(graphics, font, tickCount, partialTick, itemStack, 0);
    }

    /// 仅合成当前内容颜色的透明度，不修改全局 Shader 状态。
    public static int applyAlpha(int color, float alpha) {
        float normalizedAlpha = Math.clamp(alpha, 0.0f, 1.0f);
        int sourceAlpha = color >>> 24;
        if (sourceAlpha == 0) sourceAlpha = 0xFF;
        int resultAlpha = normalizedAlpha > 0.0f
            ? Math.max(1, Math.round(sourceAlpha * normalizedAlpha))
            : 0;
        return (resultAlpha << 24) | (color & 0x00FFFFFF);
    }

    /// 创建不绑定物品栈的渲染上下文。
    public TipRenderContext(GuiGraphicsExtractor graphics, Font font, int tickCount, float partialTick) {
        this(graphics, font, tickCount, partialTick, ItemStack.EMPTY);
    }

    public void drawString(String text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
    }

    public void drawStringWithVariables(String text, int x, int y, int color) {
        drawString(resolveVariables(text), x, y, color);
    }

    public void drawString(String text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void drawString(String text, int x, int y, int color, @Nullable Identifier customFont) {
        if (customFont != null) {
            Component component = Component.literal(text).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(customFont)));
            graphics.text(font, component, x, y, color, true);
        } else {
            drawString(text, x, y, color);
        }
    }

    public void drawCenteredString(String text, int x, int y, int color) {
        int width = font.width(text);
        graphics.text(font, text, x - width / 2, y, color, true);
    }

    public void drawRightAlignedString(String text, int x, int y, int color) {
        int width = font.width(text);
        graphics.text(font, text, x - width, y, color, true);
    }

    public void drawRightAlignedString(Component text, int x, int y, int color) {
        int width = font.width(text);
        graphics.text(font, text, x - width, y, color, true);
    }

    public void drawString(Component text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
    }

    public void drawString(Component text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void drawString(FormattedCharSequence text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
    }

    public void drawString(FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.text(font, text, x, y, color, shadow);
    }

    public void drawCenteredString(Component text, int x, int y, int color) {
        graphics.centeredText(font, text, x, y, color);
    }

    public int getStringWidth(String text) {
        return font.width(text);
    }

    public int getStringWidth(Component text) {
        return font.width(text);
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    public void fillGradientV(int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        graphics.fillGradient(x1, y1, x2, y2, colorTop, colorBottom);
    }

    public void hLine(int x1, int x2, int y, int color) {
        graphics.fill(x1, y, x2, y + 1, color);
    }

    public void blit(Identifier texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(Identifier texture, int x, int y, int width, int height,
                     float u1, float v1, int u2, int v2, int textureWidth, int textureHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u1, v1, width, height, u2, v2, textureWidth, textureHeight);
    }

    public void blit(Identifier texture, int x, int y, int width, int height,
                     float u, float v, int srcWidth, int srcHeight, int textureWidth, int textureHeight, float alpha) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, srcWidth, srcHeight,
            textureWidth, textureHeight, Math.round(alpha * 255) << 24 | 0xFFFFFF);
    }

    public void blitSprite(Identifier sprite, int x, int y, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        graphics.item(stack, x, y);
    }

    public void renderItemScaled(ItemStack stack, int x, int y, int size) {
        graphics.pose().pushMatrix();
        try {
            float scale = size / 16.0f;
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.item(stack, 0, 0);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    public void renderItemDecorations(ItemStack stack, int x, int y) {
        graphics.itemDecorations(font, stack, x, y);
    }

    public void renderItemDecorations(ItemStack stack, int x, int y, String countText) {
        graphics.itemDecorations(font, stack, x, y, countText);
    }

    public void renderItemWithDecorations(ItemStack stack, int x, int y) {
        graphics.item(stack, x, y);
        graphics.itemDecorations(font, stack, x, y);
    }

    public Matrix3x2fStack pose() {
        return graphics.pose();
    }

    /// 解析文本中的变量。
    public String resolveVariables(String text) {
        if (text == null || itemStack.isEmpty()) {
            return text;
        }
        return VariableResolver.resolve(text, itemStack);
    }
}
