package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.ChartContent;
import com.cooobird.datatip.api.text.LocalizedText;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Locale;

/// ChartContent 解析器。
///
/// 负责将 JSON 对象解析为 `ChartContent` 实例。
/// 图表用于可视化数据，支持柱状图、饼图、折线图。
///
/// 支持的 JSON 格式
/// ```
/// // 柱状图
/// {
///   "type": "chart",
///   "chartType": "bar",
///   "width": 100,
///   "height": 60,
///   "title": "数据统计",
///   "entries": [
///     {"label": "A", "value": 10, "color": "#FF5555"},
///     {"label": "B", "value": 20, "color": "#55FF55"},
///     {"label": "C", "value": 15, "color": "#5555FF"}
///   ]
/// }
///
/// // 饼图
/// {
///   "type": "chart",
///   "chartType": "pie",
///   "width": 80,
///   "entries": [
///     {"label": "苹果", "value": 30, "color": "#FF5555"},
///     {"label": "香蕉", "value": 20, "color": "#FFFF55"}
///   ]
/// }
///
/// // 折线图
/// {
///   "type": "chart",
///   "chartType": "line",
///   "width": 120,
///   "height": 60,
///   "entries": [...]
/// }
/// ```
///
/// 字段说明
/// ```
///   字段 | 类型 | 默认值 | 说明
///   chartType | String | "bar" | 图表类型（bar/pie/line）
///   width | int | 100 | 宽度（像素）
///   height | int | 60 | 高度（像素）
///   title | String | null | 图表标题
///   entries | Array | [] | 数据条目数组
///   align | String | "left" | 对齐方式（left/center/right）
/// ```
///
/// @author cooobird
/// @see ChartContent 图表内容类
/// @since 1.2.0
final class ChartContentParser implements ContentParser {
    @Override
    public ChartContent parse(JsonObject json, ParseContext context) {
        // 解析图表类型
        String chartTypeStr = context.getString(json, "chartType", "bar");
        ChartContent.ChartType chartType = switch (chartTypeStr.toLowerCase(Locale.ROOT)) {
            case "pie" -> ChartContent.ChartType.PIE;
            case "line" -> ChartContent.ChartType.LINE;
            default -> ChartContent.ChartType.BAR;
        };

        // 获取尺寸
        int width = context.getInt(json, "width", 100);
        int height = context.getInt(json, "height", 60);

        // 获取颜色参数
        int titleColor = context.getColor(json, "titleColor", 0xFFFFFF);
        int labelColor = context.getColor(json, "labelColor", 0xAAAAAA);
        int valueColor = context.getColor(json, "valueColor", 0xFFFFFF);
        int zeroLineColor = context.getColor(json, "zeroLineColor", 0x888888);

        var entries = new ArrayList<ChartContent.ChartEntry>();
        JsonArray data = context.getArray(json, "entries");
        if (data != null) {
            for (var element : data) {
                if (!element.isJsonObject()) continue;
                JsonObject entry = element.getAsJsonObject();
                LocalizedText label = LocalizedTextParser.parse(entry, "label", context);
                String key = context.has(entry, "valueExpr") ? "valueExpr" : "value";
                entries.add(new ChartContent.ChartEntry(label, context.getString(entry, key, "0"),
                    context.getColor(entry, "color", 0xFFFFFF)));
            }
        }
        return new ChartContent(chartType, entries, width, height,
            context.has(json, "title") ? LocalizedTextParser.parse(json, "title", context) : null,
            context.getBoolean(json, "showLabels", true), context.getBoolean(json, "showValues", true),
            titleColor, labelColor, valueColor, zeroLineColor);
    }
}
