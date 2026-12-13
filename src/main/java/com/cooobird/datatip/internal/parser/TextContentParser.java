package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.TextContent;
import com.google.gson.JsonObject;

/// TextContent 解析器。
///
/// 负责将 JSON 对象解析为 `TextContent` 实例。
/// 支持多种文本格式和样式选项。
///
/// @author cooobird
/// @see TextContent 文本内容类
/// @since 1.2.0
final class TextContentParser implements ContentParser {
    @Override
    public TextContent parse(JsonObject json, ParseContext context) {
        validateTextSource(json);

        var appearance = TextAppearanceParser.parse(json, context);
        int width = context.getInt(json, "maxWidth", 0);
        if (json.has("translate") || json.has("keybind")) {
            return new TextContent(null, TextComponentSourceParser.parse(json), null, null, null, appearance, width);
        }

        TextContentSource source = TextContentSource.parse(json, appearance.color());
        if (!source.hasText() && !source.hasLanguages() && !source.hasStyledLanguages()) {
            throw new IllegalArgumentException("Expected text or a nonempty language map");
        }
        return new TextContent(source.text(), null, null, source.langText(), source.langStyledText(), appearance, width);
    }

    private static void validateTextSource(JsonObject json) {
        if (json.has("trans")) {
            throw new IllegalArgumentException("Property 'trans' is not supported; use 'translate'");
        }

        boolean hasText = json.has("text") && !json.get("text").isJsonNull();
        boolean hasTranslate = json.has("translate") && !json.get("translate").isJsonNull();
        boolean hasKeybind = json.has("keybind") && !json.get("keybind").isJsonNull();
        int sourceCount = (hasText ? 1 : 0)
            + (hasTranslate ? 1 : 0)
            + (hasKeybind ? 1 : 0);
        if (sourceCount != 1) {
            throw new IllegalArgumentException(
                "Text content requires exactly one of 'text', 'translate', or 'keybind'"
            );
        }
        if (json.has("with") && !hasTranslate) {
            throw new IllegalArgumentException("Property 'with' is only valid with 'translate'");
        }
    }
}
