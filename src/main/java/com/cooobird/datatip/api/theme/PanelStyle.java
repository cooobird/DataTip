package com.cooobird.datatip.api.theme;

import com.cooobird.datatip.api.util.ColorParser;
import com.google.gson.JsonObject;

import java.util.Locale;

/// 面板颜色使用 ARGB。边框额外占用空间，padding 为边框与内容的间距。
public record PanelStyle(int top, int bottom, int border, int thickness, int padding) {
    public PanelStyle {
        if (thickness < 0 || padding < 0) throw new IllegalArgumentException("Negative panel inset");
    }

    public static PanelStyle parse(JsonObject json) {
        int top = 0, bottom = 0, border = 0, thickness = 0;
        if (json.has("background")) {
            JsonObject bg = json.getAsJsonObject("background");
            switch (type(bg)) {
                case "solid" -> top = bottom = color(bg, "color");
                case "gradient" -> {
                    top = color(bg, "startColor");
                    bottom = color(bg, "endColor");
                }
                case "none" -> {
                }
                default -> throw new IllegalArgumentException("Unknown panel background: " + type(bg));
            }
        }
        if (json.has("border")) {
            JsonObject edge = json.getAsJsonObject("border");
            switch (type(edge)) {
                case "solid" -> {
                    border = color(edge, "color");
                    thickness = edge.has("thickness") ? edge.get("thickness").getAsInt() : 1;
                }
                case "none" -> {
                }
                default -> throw new IllegalArgumentException("Unknown panel border: " + type(edge));
            }
        }
        return new PanelStyle(top, bottom, border, thickness,
            json.has("padding") ? json.get("padding").getAsInt() : 0);
    }

    private static String type(JsonObject object) {
        return object.has("type") ? object.get("type").getAsString() : "solid";
    }

    static int color(JsonObject object, String key) {
        if (!object.has(key)) throw new IllegalArgumentException("Missing panel " + key);
        String value = object.get(key).getAsString();
        if (value.startsWith("#") && value.length() == 9) return Integer.parseUnsignedInt(value.substring(1), 16);
        return ColorParser.parseStrict(value);
    }

    public JsonObject toJson() {
        JsonObject panel = new JsonObject();
        JsonObject bg = new JsonObject();
        bg.addProperty("type", top == bottom ? "solid" : "gradient");
        if (top == bottom) {
            bg.addProperty("color", hex(top));
        } else {
            bg.addProperty("startColor", hex(top));
            bg.addProperty("endColor", hex(bottom));
        }
        panel.add("background", bg);
        JsonObject edge = new JsonObject();
        edge.addProperty("color", hex(border));
        edge.addProperty("thickness", thickness);
        panel.add("border", edge);
        panel.addProperty("padding", padding);
        return panel;
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "#%08X", color);
    }
}
