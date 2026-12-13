package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.ProgressContent;
import com.google.gson.JsonObject;

import java.util.Locale;

/// 解析主体参数，标签由 TipTreeParser 统一组装。
final class ProgressContentParser implements ContentParser {
    @Override
    public ProgressContent parse(JsonObject json, ParseContext context) {
        // 获取进度值
        float progress = context.getFloat(json, "progress", 0.0f);

        // 获取尺寸
        int width = context.getInt(json, "width", 100);
        int height = context.getInt(json, "height", 8);

        // 获取颜色
        int colorFg = context.getColor(json, "colorFg", 0xFF55FF55);
        int colorBg = context.getColor(json, "colorBg", 0xFF333333);

        // 可选的渐变颜色
        Integer colorFgLight = context.has(json, "colorFgLight") ?
            context.getColor(json, "colorFgLight", 0xFF81C784) : null;
        Integer colorBgDark = context.has(json, "colorBgDark") ?
            context.getColor(json, "colorBgDark", 0xFF1A1A1A) : null;

        // 解析样式
        String styleStr = context.getString(json, "style", "gradient");
        ProgressContent.ProgressStyle style = switch (styleStr.toLowerCase(Locale.ROOT)) {
            case "flat" -> ProgressContent.ProgressStyle.FLAT;
            case "segmented" -> ProgressContent.ProgressStyle.SEGMENTED;
            case "animated" -> ProgressContent.ProgressStyle.ANIMATED;
            default -> ProgressContent.ProgressStyle.GRADIENT;
        };

        // 获取动画选项
        boolean animated = context.getBoolean(json, "animated", false);
        if (style == ProgressContent.ProgressStyle.ANIMATED) {
            animated = true;
        }
        int animSpeed = context.getInt(json, "animSpeed", 2);

        return new ProgressContent(progress, width, height, colorFg, colorBg,
            colorFgLight, colorBgDark, style, animated, animSpeed);
    }
}
