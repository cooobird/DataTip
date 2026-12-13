package com.cooobird.datatip.internal.datagen.factory;

import com.cooobird.datatip.api.content.BaseTextContent;
import com.cooobird.datatip.api.content.TextAppearance;
import com.cooobird.datatip.api.content.TextContent;
import com.cooobird.datatip.api.util.ColorParser;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/// 文本类 TipContent 创建工具。
public final class TipTextContentFactory {
    private TipTextContentFactory() {
    }

    public static TextContent text(String text) {
        return TextContent.of(text);
    }

    public static TextContent text(String text, String color) {
        return TextContent.of(text, parseColor(color));
    }

    public static TextContent text(String text, String color, String font) {
        return new TextContent(text, null, null, null, null,
            new TextAppearance(ResourceLocation.tryParse(font), parseColor(color), null, true,
                BaseTextContent.TextAlign.LEFT, 12, false, false, false, false, false), 0);
    }

    public static TextContent langText(Map<String, String> langText) {
        return TextContent.ofLang(langText);
    }

    public static TextContent langText(Map<String, String> langText, String color) {
        return TextContent.ofLang(langText, parseColor(color));
    }

    public static TextContent langText(Map<String, String> langText, String color, String font) {
        return new TextContent(null, null, null, langText, null,
            new TextAppearance(ResourceLocation.tryParse(font), parseColor(color), null, true,
                BaseTextContent.TextAlign.LEFT, 12, false, false, false, false, false), 0);
    }

    public static TextContent centered(String text) {
        return TextContent.centered(text);
    }

    public static TextContent centered(String text, String color) {
        return TextContent.centered(text, parseColor(color));
    }

    public static TextContent rightAligned(String text) {
        return TextContent.rightAligned(text);
    }

    public static TextContent rightAligned(String text, String color) {
        return TextContent.rightAligned(text, parseColor(color));
    }

    private static int parseColor(String color) {
        return ColorParser.parse(color, ColorParser.WHITE);
    }
}
