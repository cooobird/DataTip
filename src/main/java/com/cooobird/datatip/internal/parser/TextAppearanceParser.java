package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.BaseTextContent.TextAlign;
import com.cooobird.datatip.api.content.TextAppearance;
import com.cooobird.datatip.api.content.TextContentDefaults;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/// 文本和打字机共用样式解析，Shift 折叠由外层 TipNode 处理。
final class TextAppearanceParser {
    private TextAppearanceParser() {
    }

    static TextAppearance parse(JsonObject json, ParseContext context) {
        String raw = context.getString(json, "color", "");
        boolean dynamic = raw.contains("{") && raw.contains("}");
        int fallback = TextContentDefaults.color();
        int color = dynamic ? fallback : context.getColor(json, "color", fallback);
        String font = context.getString(json, "font", "");
        TextAlign align = switch (context.getString(json, "align", "left")) {
            case "center" -> TextAlign.CENTER;
            case "right" -> TextAlign.RIGHT;
            default -> TextAlign.LEFT;
        };
        return new TextAppearance(font.isEmpty() ? null : ResourceLocation.tryParse(font), color, dynamic ? raw : null,
            context.getBoolean(json, "shadow", true), align, context.getInt(json, "lineHeight", TextContentDefaults.lineHeight()),
            context.getBoolean(json, "bold", false), context.getBoolean(json, "italic", false),
            context.getBoolean(json, "underlined", false), context.getBoolean(json, "strikethrough", false), false);
    }
}
