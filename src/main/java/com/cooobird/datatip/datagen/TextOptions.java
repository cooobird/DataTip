package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.TextContent;

/// 文本样式与换行宽度。
public final class TextOptions extends TextStyleOptions<TextOptions> {
    private Integer maxWidth;

    @Override
    TextOptions self() {
        return this;
    }

    public TextOptions maxWidth(int value) {
        maxWidth = value;
        return this;
    }

    public TextContent apply(TextContent source) {
        return new TextContent(source.text(), source.component(), source.formattedText(),
            source.langText(), source.langStyledText(), appearance(source.appearance()),
            maxWidth != null ? maxWidth : source.maxWidth());
    }
}
