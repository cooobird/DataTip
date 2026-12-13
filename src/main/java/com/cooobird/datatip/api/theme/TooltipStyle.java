package com.cooobird.datatip.api.theme;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/// 整体提示框的外观。未指定的背景或边框沿用事件中的原有颜色。
public record TooltipStyle(@Nullable Paint background, @Nullable Paint border, boolean shadow,
                           boolean centerTitle, int titleGap, int lineSpacing, @Nullable Integer separator,
                           @Nullable TextStyle titleStyle, @Nullable TextStyle bodyStyle, @Nullable NineSlice corners) {
    public TooltipStyle(Paint background, Paint border, boolean shadow, boolean centerTitle, int titleGap,
                        int lineSpacing, Integer separator) {
        this(background, border, shadow, centerTitle, titleGap, lineSpacing, separator, null, null, null);
    }

    public boolean changesTitle() {
        return centerTitle || titleGap > 0 || separator != null || titleStyle != null;
    }

    public boolean changesLayout() {
        return changesTitle() || lineSpacing > 0 || bodyStyle != null;
    }

    public static TooltipStyle parse(JsonObject json) {
        return parse(json, 0xFFFFFFFF);
    }

    public static TooltipStyle parse(JsonObject json, int rarity) {
        return new TooltipStyle(paint(json, "background", rarity), paint(json, "border", rarity),
            flag(json, "shadow"), flag(json, "centerTitle"), size(json, "titleGap", 0),
            size(json, "lineSpacing", 0), json.has("separator") ? color(json, "separator", rarity) : null,
            text(json, "titleStyle", rarity), text(json, "bodyStyle", rarity),
            json.has("corners") ? texture(json.getAsJsonObject("corners")) : null);
    }

    private static int color(JsonObject json, String key, int rarity) {
        return json.has(key) && "rarity".equals(json.get(key).getAsString()) ? rarity : PanelStyle.color(json, key);
    }

    private static NineSlice texture(JsonObject part) {
        if (!part.has("texture")) throw new IllegalArgumentException("Missing tooltip texture");
        return new NineSlice(ResourceLocation.parse(part.get("texture").getAsString()), size(part, "slice", 4),
            size(part, "textureWidth", 16), size(part, "textureHeight", 16));
    }

    @Nullable
    private static TextStyle text(JsonObject json, String key, int rarity) {
        if (!json.has(key)) return null;
        JsonObject part = json.getAsJsonObject(key);
        if (part.size() == 0) return null;
        return new TextStyle(part.has("color") ? color(part, "color", rarity) : null,
            part.has("bold") ? flag(part, "bold") : null, part.has("italic") ? flag(part, "italic") : null,
            part.has("underlined") ? flag(part, "underlined") : null);
    }

    public record TextStyle(@Nullable Integer color, @Nullable Boolean bold, @Nullable Boolean italic,
                            @Nullable Boolean underlined) {
        public Style apply(Style style) {
            if (color != null) style = style.withColor(color & 0xFFFFFF);
            if (bold != null) style = style.withBold(bold);
            if (italic != null) style = style.withItalic(italic);
            if (underlined != null) style = style.withUnderlined(underlined);
            return style;
        }
    }

    private static boolean flag(JsonObject json, String key) {
        return json.has(key) && json.get(key).getAsBoolean();
    }

    private static int size(JsonObject json, String key, int fallback) {
        int value = json.has(key) ? json.get(key).getAsInt() : fallback;
        if (value < 0) throw new IllegalArgumentException("Negative " + key);
        return value;
    }

    @Nullable
    private static Paint paint(JsonObject json, String key, int rarity) {
        if (!json.has(key)) return null;
        JsonObject part = json.getAsJsonObject(key);
        String type = part.has("type") ? part.get("type").getAsString() : "solid";
        int thickness = size(part, "thickness", 1);
        if (thickness > 4) throw new IllegalArgumentException("Tooltip border exceeds 4 pixels");
        int period = size(part, "pulseTicks", 0);
        return switch (type) {
            case "none" -> new Paint(0, 0, 0, 0, null);
            case "solid" -> {
                int color = color(part, "color", rarity);
                yield new Paint(color, color, thickness, period, null);
            }
            case "gradient" -> new Paint(color(part, "startColor", rarity),
                color(part, "endColor", rarity), thickness, period, null);
            case "nine_slice" -> new Paint(0, 0, thickness, period, texture(part));
            default -> throw new IllegalArgumentException("Unknown tooltip paint: " + type);
        };
    }

    public record Paint(int top, int bottom, int thickness, int pulseTicks, @Nullable NineSlice texture) {
    }

    public record NineSlice(ResourceLocation texture, int slice, int width, int height) {
        public NineSlice {
            if (slice < 1 || 2L * slice >= Math.min(width, height)) {
                throw new IllegalArgumentException("Nine-slice texture needs a non-empty center");
            }
        }
    }
}
