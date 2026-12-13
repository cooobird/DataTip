package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContainerParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.HBoxContent;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

/// HBoxContent 解析器。
///
/// 负责将 JSON 对象解析为 `HBoxContent` 实例。
/// 水平布局容器将子元素从左到右排列。
///
/// 支持的 JSON 格式
/// ```
/// // 基础水平布局
/// {
///   "type": "hbox",
///   "children": [
///     {"type": "item", "item": "minecraft:diamond"},
///     {"type": "text", "text": "钻石"}
///   ]
/// }
///
/// // 带间距和内边距
/// {
///   "type": "hbox",
///   "gap": 8,
///   "padding": 4,
///   "children": [...]
/// }
///
/// // 垂直居中对齐
/// {
///   "type": "hbox",
///   "align": "center",
///   "children": [...]
/// }
/// ```
///
/// 字段说明
/// ```
///   字段 | 类型 | 默认值 | 说明
///   gap | int | 0 | 子元素间距（像素）
///   padding | int | 0 | 内边距（像素）
///   align | String | "top" | 子元素垂直对齐（top/center/bottom）
///   children | Array | [] | 子元素数组
/// ```
///
/// @author cooobird
/// @see HBoxContent 水平布局内容类
/// @since 1.2.0
final class HBoxContentParser implements ContainerParser<HBoxContent> {
    @Override
    public HBoxContent parse(JsonObject json, ParseContext context) {
        return ContainerParser.super.parse(json, context);
    }

    @Override
    public HBoxContent assemble(JsonObject json, ParseContext context, List<TipContent> children) {
        // 获取布局选项
        int gap = context.getInt(json, "gap", 0);
        int padding = context.getInt(json, "padding", 0);

        // 解析对齐方式
        String alignStr = context.getString(json, "align", "top");
        HBoxContent.VerticalAlign align = switch (alignStr.toLowerCase(Locale.ROOT)) {
            case "center" -> HBoxContent.VerticalAlign.CENTER;
            case "bottom" -> HBoxContent.VerticalAlign.BOTTOM;
            default -> HBoxContent.VerticalAlign.TOP;
        };

        return new HBoxContent(children, gap, padding, align, context.getBoolean(json, "equalWidth", false),
            context.getInt(json, "columns", 0));
    }
}
