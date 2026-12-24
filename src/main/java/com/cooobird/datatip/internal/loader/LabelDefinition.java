package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/// 标签是独立组件，自动标签从物品或进度条读取当前值。
record LabelDefinition(@Nullable JsonObject child, boolean visible, HorizontalAlign align, int color) {
    static boolean supports(JsonObject node) {
        return switch (node.get("type").getAsString().trim().toLowerCase(Locale.ROOT)) {
            case "item", "progress", "block", "entity", "image", "atlas" -> true;
            default -> false;
        };
    }

    @Nullable
    static LabelDefinition read(JsonObject source, ParseContext context) {
        if (!supports(source) || !source.has("label")) return null;
        if (!(source.get("label") instanceof JsonObject object) || !object.has("type")) {
            context.at("label").addFailure("Expected a label component with type");
            return null;
        }
        boolean visible = context.getBoolean(source, "showLabel", true);
        HorizontalAlign align = switch (context.getString(source, "labelAlign", "left").toLowerCase(Locale.ROOT)) {
            case "center" -> HorizontalAlign.CENTER;
            case "right" -> HorizontalAlign.RIGHT;
            default -> HorizontalAlign.LEFT;
        };
        if (!"auto".equals(context.getString(object, "type", ""))) {
            return new LabelDefinition(object, visible, align, 0);
        }
        String type = source.get("type").getAsString().trim();
        if (!type.equalsIgnoreCase("item") && !type.equalsIgnoreCase("progress")) {
            context.at("label").addWarning("Automatic labels require item or progress");
            return null;
        }
        return new LabelDefinition(null, visible, align, context.getColor(object, "color", 0xFFFFFFFF));
    }
}
