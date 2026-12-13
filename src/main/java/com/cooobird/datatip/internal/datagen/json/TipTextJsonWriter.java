package com.cooobird.datatip.internal.datagen.json;

import com.cooobird.datatip.api.content.BaseTextContent;
import com.cooobird.datatip.api.content.CyclingTextContent;
import com.cooobird.datatip.api.content.TextContent;
import com.cooobird.datatip.api.content.TextContentDefaults;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Locale;
import java.util.Map;

/// 文本内容 JSON 写出器。
final class TipTextJsonWriter {
    private TipTextJsonWriter() {
    }

    static void write(JsonObject json, TextContent textContent) {
        json.addProperty("type", "text");
        if (textContent.langStyledText() != null && !textContent.langStyledText().isEmpty()) {
            JsonObject languages = new JsonObject();
            for (Map.Entry<String, BaseTextContent.LangStyle> entry : textContent.langStyledText().entrySet()) {
                BaseTextContent.LangStyle style = entry.getValue();
                JsonObject value = new JsonObject();
                value.addProperty("text", style.text());
                value.addProperty("color", DatagenJsonUtils.colorToHex(style.color()));
                if (style.bold()) value.addProperty("bold", true);
                if (style.italic()) value.addProperty("italic", true);
                if (style.underlined()) value.addProperty("underlined", true);
                if (style.strikethrough()) value.addProperty("strikethrough", true);
                languages.add(entry.getKey(), value);
            }
            json.add("text", languages);
        } else if (textContent.langText() != null && !textContent.langText().isEmpty()) {
            JsonObject languages = new JsonObject();
            textContent.langText().forEach(languages::addProperty);
            json.add("text", languages);
        } else if (textContent.component() != null) {
            writeSource(json, textContent.component());
        } else if (textContent.text() != null) {
            json.addProperty("text", textContent.text());
        }
        if (textContent.colorExpression() != null)
            json.addProperty("color", textContent.colorExpression());
        else if (textContent.color() != TextContentDefaults.color())
            json.addProperty("color", DatagenJsonUtils.colorToHex(textContent.color()));
        if (textContent.font() != null)
            json.addProperty("font", textContent.font().toString());
        if (textContent.bold()) json.addProperty("bold", true);
        if (textContent.italic()) json.addProperty("italic", true);
        if (textContent.underlined()) json.addProperty("underlined", true);
        if (textContent.strikethrough()) json.addProperty("strikethrough", true);
        if (!textContent.shadow()) json.addProperty("shadow", false);
        if (textContent.align() != BaseTextContent.TextAlign.LEFT)
            json.addProperty("align", textContent.align().toString().toLowerCase(Locale.ROOT));
        if (textContent.lineHeight() != TextContentDefaults.lineHeight())
            json.addProperty("lineHeight", textContent.lineHeight());
        if (textContent.shift()) json.addProperty("shift", true);
        if (textContent.maxWidth() > 0) json.addProperty("maxWidth", textContent.maxWidth());
    }

    private static void writeSource(JsonObject json, Component component) {
        if (component.getContents() instanceof TranslatableContents translated) {
            json.addProperty("translate", translated.getKey());
            if (translated.getArgs().length == 0) return;
            JsonArray arguments = new JsonArray();
            for (Object argument : translated.getArgs()) {
                if (argument instanceof Component nested) {
                    JsonObject value = new JsonObject();
                    writeSource(value, nested);
                    arguments.add(value);
                } else {
                    arguments.add(String.valueOf(argument));
                }
            }
            json.add("with", arguments);
        } else if (component.getContents() instanceof KeybindContents keybind) {
            json.addProperty("keybind", keybind.getName());
        } else {
            json.addProperty("text", component.getString());
        }
    }

    static void writeCycling(JsonObject json, CyclingTextContent cycling) {
        write(json, cycling.textContent());
        json.addProperty("type", "cycle_text");
        JsonArray colors = new JsonArray();
        cycling.colors().forEach(color -> colors.add(DatagenJsonUtils.colorToHex(color)));
        json.add("colors", colors);
        if (Double.compare(cycling.cycleSeconds(), 2.0) != 0) {
            json.addProperty("cycleSeconds", cycling.cycleSeconds());
        }
        if (cycling.transition() != CyclingTextContent.Transition.SMOOTH) {
            json.addProperty("transition", "step");
        }
        if (Double.compare(cycling.phase(), 0.0) != 0) {
            json.addProperty("phase", cycling.phase());
        }
    }
}
