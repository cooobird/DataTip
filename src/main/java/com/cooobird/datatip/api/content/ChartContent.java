package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.text.LocalizedText;
import com.cooobird.datatip.internal.chart.PreparedChartLayout;
import com.cooobird.datatip.internal.layout.ContentBounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/// 图表内容。
/// 渲染简单的柱状图、饼图等。
///
/// @author cooobird
/// @since 1.2.0
public record ChartContent(
    ChartType type,           // 图表类型
    List<ChartEntry> entries, // 数据条目
    int width,                // 宽度
    int height,               // 高度
    @Nullable Component title, // 标题
    boolean showLabels,       // 显示标签
    boolean showValues,       // 显示数值
    int titleColor,           // 标题颜色
    int labelColor,           // 标签颜色
    int valueColor,           // 数值颜色
    int zeroLineColor         // 零线颜色
) implements BindableContent {
    /// 图表类型
    public enum ChartType {
        BAR,   // 柱状图
        PIE,   // 饼图
        LINE   // 折线图
    }

    /// 图表条目，支持静态值和变量表达式
    public ChartContent(
        ChartType type,
        List<ChartEntry> entries,
        int width,
        int height,
        @Nullable Component title,
        boolean showLabels,
        boolean showValues,
        int titleColor,
        int labelColor,
        int valueColor,
        int zeroLineColor
    ) {
        ChartType resolvedType = type != null ? type : ChartType.BAR;
        this.type = resolvedType;
        this.entries = List.copyOf(entries);
        this.width = ContentBounds.dimension(width);
        this.height = ContentBounds.dimension(height);
        this.title = title;
        this.showLabels = showLabels;
        this.showValues = showValues;
        this.titleColor = titleColor;
        this.labelColor = labelColor;
        this.valueColor = valueColor;
        this.zeroLineColor = zeroLineColor;
    }

    public record ChartEntry(
        LocalizedText labelText, // 标签
        String valueExpr,  // 值表达式
        int color          // 颜色
    ) {
        public ChartEntry(LocalizedText labelText, String valueExpr, int color) {
            this.labelText = labelText != null
                ? labelText
                : LocalizedText.empty();
            this.valueExpr = valueExpr != null ? valueExpr : "0";
            this.color = color;
        }

        public ChartEntry(@Nullable String label, @Nullable String valueExpr, int color) {
            this(LocalizedText.literal(label), valueExpr, color);
        }

        public String label() {
            return labelText.getString();
        }

        public Component labelComponent() {
            return labelText.resolve();
        }

        /// 获取解析后的数值
        public double resolveValue(TipRenderContext context) {
            try {
                // 尝试直接解析为数字
                return Double.parseDouble(valueExpr);
            } catch (NumberFormatException e) {
                // 不是数字，尝试解析变量
                String resolved = context.resolveVariables(valueExpr);
                if (resolved == null || resolved.isBlank()) return 0;
                try {
                    return Double.parseDouble(resolved);
                } catch (NumberFormatException e2) {
                    // 解析失败，返回 0
                    return 0;
                }
            }
        }
    }

    /// 创建柱状图
    public static ChartContent bar(int width, int height) {
        return new ChartContent(ChartType.BAR, List.of(), width, height, null, true, true,
            0xFFFFFF, 0xAAAAAA, 0xFFFFFF, 0x888888);
    }

    /// 创建饼图
    public static ChartContent pie(int size) {
        return new ChartContent(ChartType.PIE, List.of(), size, size, null, true, true,
            0xFFFFFF, 0xAAAAAA, 0xFFFFFF, 0x888888);
    }

    /// 创建折线图
    public static ChartContent line(int width, int height) {
        return new ChartContent(ChartType.LINE, List.of(), width, height, null, true, true,
            0xFFFFFF, 0xAAAAAA, 0xFFFFFF, 0x888888);
    }

    /// 创建带自定义颜色的图表
    public static ChartContent withColors(ChartType type, int width, int height, int titleColor, int labelColor, int valueColor, int zeroLineColor) {
        return new ChartContent(type, List.of(), width, height, null, true, true,
            titleColor, labelColor, valueColor, zeroLineColor);
    }

    /// 添加数据条目
    public ChartContent addEntry(@Nullable String label, @Nullable String valueExpr, int color) {
        return addEntry(LocalizedText.literal(label), valueExpr, color);
    }

    public ChartContent addEntry(@Nullable LocalizedText label, @Nullable String valueExpr, int color) {
        var updated = new ArrayList<>(entries);
        updated.add(new ChartEntry(label, valueExpr, color));
        return new ChartContent(type, updated, width, height, title, showLabels, showValues,
            titleColor, labelColor, valueColor, zeroLineColor);
    }

    /// 添加数据条目
    public ChartContent addEntry(String label, double value, int color) {
        return addEntry(LocalizedText.literal(label), String.valueOf(value), color);
    }

    /// 设置标题
    public ChartContent title(@Nullable Component title) {
        return new ChartContent(type, entries, width, height, title, showLabels, showValues,
            titleColor, labelColor, valueColor, zeroLineColor);
    }

    public ChartContent displayOptions(boolean showLabels, boolean showValues) {
        return new ChartContent(type, entries, width, height, title, showLabels, showValues,
            titleColor, labelColor, valueColor, zeroLineColor);
    }

    private static final Set<String> BINDINGS = Set.of("width", "height", "showLabels", "showValues", "titleColor", "labelColor", "valueColor", "zeroLineColor");

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TipContent bind(BindingValues values) {
        return new ChartContent(type, entries, values.pixels("width", width, 1), values.pixels("height", height, 1),
            title, values.flag("showLabels", showLabels), values.flag("showValues", showValues),
            values.color("titleColor", titleColor), values.color("labelColor", labelColor),
            values.color("valueColor", valueColor), values.color("zeroLineColor", zeroLineColor));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        return PreparedChartLayout.prepare(this, context);
    }
}
