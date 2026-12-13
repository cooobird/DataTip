package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.ChartContent;
import com.cooobird.datatip.api.text.LocalizedText;
import com.cooobird.datatip.api.util.ColorParser;
import net.minecraft.network.chat.Component;

import java.util.Map;

/// ChartContent.ChartEntry 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class ChartEntryOptions {
    public ChartEntryOptions label(String value) {
        return labelText(value);
    }

    public ChartEntryOptions label(Map<String, String> value) {
        return labelText(value);
    }

    public ChartEntryOptions label(Component value) {
        return labelText(value);
    }

    private LocalizedText labelText;
    private String valueExpr;
    private Integer color;

    public ChartEntryOptions labelText(LocalizedText value) {
        labelText = value;
        return this;
    }

    public ChartEntryOptions labelText(String value) {
        return labelText(value == null ? null : LocalizedText.literal(value));
    }

    public ChartEntryOptions labelText(Map<String, String> value) {
        return labelText(value == null ? null : OptionText.languages(value));
    }

    public ChartEntryOptions labelText(Component value) {
        return labelText(value == null ? null : value instanceof LocalizedText localized ? localized : LocalizedText.component(value));
    }

    public ChartEntryOptions valueExpr(String value) {
        valueExpr = value;
        return this;
    }

    public ChartEntryOptions color(int value) {
        color = value;
        return this;
    }

    public ChartEntryOptions color(String value) {
        return color(ColorParser.parseStrict(value));
    }

    public ChartContent.ChartEntry apply(ChartContent.ChartEntry source) {
        return new ChartContent.ChartEntry(
            labelText != null ? labelText : source.labelText(),
            valueExpr != null ? valueExpr : source.valueExpr(),
            color != null ? color : source.color()
        );
    }
}
