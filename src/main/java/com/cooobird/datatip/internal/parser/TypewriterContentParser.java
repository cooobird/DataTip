package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.TypewriterContent;
import com.cooobird.datatip.api.util.ColorParser;
import com.cooobird.datatip.config.DatatipConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// TypewriterContent 解析器。
///
/// 负责将 JSON 对象解析为 `TypewriterContent` 实例。
/// 打字机效果会逐字显示文本，支持多语言和完整样式。
///
/// @author cooobird
/// @since 1.2.0
final class TypewriterContentParser implements ContentParser {
    @Override
    public TypewriterContent parse(JsonObject json, ParseContext context) {
        int charsPerSecond = context.getInt(json, "charsPerSecond", 2);
        int pauseSeconds = context.getInt(json, "pauseSeconds", 1);
        boolean loop = context.getBoolean(json, "loop", false);
        var appearance = TextAppearanceParser.parse(json, context);
        int color = appearance.color();

        // 解析文本行
        List<String> lines = new ArrayList<>();
        Map<String, List<String>> langLines = null;
        Map<String, List<TypewriterContent.LangStyle>> langStyledLines = null;

        JsonElement linesElement = json.get("lines");
        if (linesElement != null) {
            if (linesElement.isJsonArray()) {
                for (var element : linesElement.getAsJsonArray()) {
                    if (element.isJsonPrimitive()) lines.add(element.getAsString());
                }
            } else if (linesElement.isJsonObject()) {
                JsonObject langObj = linesElement.getAsJsonObject();
                boolean isMultiLang = false;
                for (String key : langObj.keySet()) {
                    if (key.contains("_")) {
                        isMultiLang = true;
                        break;
                    }
                }

                if (isMultiLang) {
                    boolean hasStyledLines = false;
                    for (Map.Entry<String, JsonElement> entry : langObj.entrySet()) {
                        if (entry.getValue().isJsonArray()) {
                            for (var el : entry.getValue().getAsJsonArray()) {
                                if (el.isJsonObject()) {
                                    hasStyledLines = true;
                                    break;
                                }
                            }
                        }
                        if (hasStyledLines) break;
                    }

                    if (hasStyledLines) {
                        langStyledLines = new HashMap<>();
                        for (Map.Entry<String, JsonElement> entry : langObj.entrySet()) {
                            if (entry.getValue().isJsonArray()) {
                                List<TypewriterContent.LangStyle> styledList = new ArrayList<>();
                                for (var el : entry.getValue().getAsJsonArray()) {
                                    if (el.isJsonPrimitive()) {
                                        styledList.add(new TypewriterContent.LangStyle(
                                            el.getAsString(), DatatipConfig.defaultColor(), false, false, false, false));
                                    } else if (el.isJsonObject()) {
                                        JsonObject lineObj = el.getAsJsonObject();
                                        String lineText = lineObj.has("text") ? lineObj.get("text").getAsString() : "";
                                        int lineColor = lineObj.has("color") ? parseColor(lineObj.get("color").getAsString()) : color;
                                        boolean lineBold = lineObj.has("bold") && lineObj.get("bold").getAsBoolean();
                                        boolean lineItalic = lineObj.has("italic") && lineObj.get("italic").getAsBoolean();
                                        boolean lineUnderlined = lineObj.has("underlined") && lineObj.get("underlined").getAsBoolean();
                                        boolean lineStrikethrough = lineObj.has("strikethrough") && lineObj.get("strikethrough").getAsBoolean();
                                        styledList.add(new TypewriterContent.LangStyle(
                                            lineText, lineColor, lineBold, lineItalic, lineUnderlined, lineStrikethrough));
                                    }
                                }
                                langStyledLines.put(entry.getKey(), styledList);
                            }
                        }
                    } else {
                        langLines = new HashMap<>();
                        for (Map.Entry<String, JsonElement> entry : langObj.entrySet()) {
                            if (entry.getValue().isJsonArray()) {
                                List<String> langLinesList = new ArrayList<>();
                                for (var el : entry.getValue().getAsJsonArray()) {
                                    if (el.isJsonPrimitive()) langLinesList.add(el.getAsString());
                                }
                                langLines.put(entry.getKey(), langLinesList);
                            }
                        }
                    }
                }
            }
        }

        return new TypewriterContent(lines, langLines, langStyledLines, charsPerSecond, pauseSeconds, loop, appearance);
    }

    private static int parseColor(String colorStr) {
        return ColorParser.parse(colorStr, DatatipConfig.defaultColor());
    }
}
