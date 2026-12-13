package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.content.BaseTextContent.TextAlign;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/// 普通文本和打字机共用的不可变样式。默认颜色、行高按当前配置读取。
public record TextAppearance(@Nullable ResourceLocation font, int color, @Nullable String colorExpression,
                             boolean shadow, TextAlign align, int lineHeight, boolean bold, boolean italic,
                             boolean underlined, boolean strikethrough, boolean shift) {
    public TextAppearance {
        if (align == null) align = TextAlign.LEFT;
        lineHeight = Math.max(1, lineHeight);
    }

    public static TextAppearance defaults() {
        return of(TextContentDefaults.color(), TextAlign.LEFT);
    }

    public static TextAppearance of(int color, TextAlign align) {
        return new TextAppearance(null, color, null, true, align, TextContentDefaults.lineHeight(),
            false, false, false, false, false);
    }
}
