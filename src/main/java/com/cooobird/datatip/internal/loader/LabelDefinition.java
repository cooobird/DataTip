package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.cooobird.datatip.internal.legacy.LabelFormat;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/// 将简写标签转换成普通子节点。自动标签保留与主体的关联。
record LabelDefinition(@Nullable JsonObject child, boolean visible, HorizontalAlign align, int color) {
    @Nullable
    static LabelDefinition read(JsonObject source, ParseContext context) {
        if (!LabelFormat.supports(source) || !(source.get("label") instanceof JsonObject object)) return null;
        boolean visible = context.getBoolean(source, "showLabel", true);
        HorizontalAlign align = switch (context.getString(source, "labelAlign", "left").toLowerCase(Locale.ROOT)) {
            case "center" -> HorizontalAlign.CENTER;
            case "right" -> HorizontalAlign.RIGHT;
            default -> HorizontalAlign.LEFT;
        };
        if (!"auto".equals(context.getString(object, "type", ""))) {
            return new LabelDefinition(object, visible, align, 0);
        }
        if (!LabelFormat.automatic(source)) {
            context.at("label").addWarning("Automatic labels require item or progress");
            return null;
        }
        return new LabelDefinition(null, visible, align, context.getColor(object, "color", 0xFFFFFFFF));
    }
}
