package com.cooobird.datatip.internal.legacy;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.TextContent;
import com.cooobird.datatip.api.content.VBoxContent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/// 负责把旧格式的单个条目转换成 TipContent。
final class LegacyContentConverter {
    private LegacyContentConverter() {
    }

    @Nullable
    static TipContent convertEntry(JsonElement value) {
        if (value.isJsonArray()) {
            return convertStringArray(value.getAsJsonArray());
        } else if (value.isJsonObject()) {
            return convertObject(value.getAsJsonObject());
        } else if (value.isJsonPrimitive()) {
            return TextContent.of(value.getAsString());
        }
        return null;
    }

    private static TipContent convertStringArray(JsonArray array) {
        List<TipContent> children = new ArrayList<>();

        for (JsonElement element : array) {
            if (element.isJsonPrimitive()) {
                children.add(TextContent.of(element.getAsString()));
            }
        }

        return new VBoxContent(children, 0, 0, VBoxContent.HorizontalAlign.LEFT);
    }

    private static TipContent convertObject(JsonObject obj) {
        List<TipContent> children = new ArrayList<>();
        LegacyTextStyle topStyle = LegacyTextStyle.fromTopLevel(obj);

        if (obj.has("text")) {
            JsonElement textElement = obj.get("text");

            if (textElement.isJsonArray()) {
                convertTextArray(textElement.getAsJsonArray(), children, topStyle);
            } else if (textElement.isJsonObject()) {
                convertTextObject(textElement.getAsJsonObject(), children, topStyle);
            } else if (textElement.isJsonPrimitive()) {
                children.add(topStyle.toTextContent(textElement.getAsString()));
            }
        }

        return unwrapSingleText(children);
    }

    private static TipContent unwrapSingleText(List<TipContent> children) {
        if (children.size() == 1) {
            TipContent singleChild = children.getFirst();
            if (singleChild instanceof TextContent) {
                return singleChild;
            }
        }

        return new VBoxContent(children, 0, 0, VBoxContent.HorizontalAlign.LEFT);
    }

    private static void convertTextArray(JsonArray array, List<TipContent> children, LegacyTextStyle topStyle) {
        for (JsonElement item : array) {
            if (item.isJsonPrimitive()) {
                children.add(topStyle.toTextContent(item.getAsString()));
            } else if (item.isJsonObject()) {
                children.add(convertStyledLine(item.getAsJsonObject(), topStyle));
            }
        }
    }

    private static void convertTextObject(JsonObject textObj, List<TipContent> children, LegacyTextStyle topStyle) {
        if (isMultiLanguageText(textObj)) {
            LegacyMultiLanguageTextConverter.convert(textObj, children, topStyle);
            return;
        }

        for (Map.Entry<String, JsonElement> langEntry : textObj.entrySet()) {
            JsonElement value = langEntry.getValue();
            if (value.isJsonArray()) {
                convertTextArray(value.getAsJsonArray(), children, topStyle);
            } else if (value.isJsonPrimitive()) {
                children.add(topStyle.toTextContent(value.getAsString()));
            }
        }
    }

    private static boolean isMultiLanguageText(JsonObject textObj) {
        for (String key : textObj.keySet()) {
            if (key.contains("_")) {
                return true;
            }
        }
        return false;
    }

    private static TipContent convertStyledLine(JsonObject line, LegacyTextStyle topStyle) {
        String text = line.has("text") ? line.get("text").getAsString() : "";
        return LegacyTextStyle.fromLine(line, topStyle).toTextContent(text);
    }
}
