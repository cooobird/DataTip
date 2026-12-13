package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.HBoxContent;

import java.util.List;
import java.util.Locale;

/// HBoxContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class HBoxOptions {
    public HBoxOptions align(String value) {
        return verticalAlign(value);
    }

    public HBoxOptions align(HBoxContent.VerticalAlign value) {
        return verticalAlign(value);
    }

    private List<TipContent> children;
    private Integer gap;
    private Integer padding;
    private HBoxContent.VerticalAlign verticalAlign;
    private Boolean equalWidth;
    private Integer columns;

    public HBoxOptions columns(int value) {
        columns = value;
        return this;
    }

    public HBoxOptions equalWidth(boolean value) {
        equalWidth = value;
        return this;
    }

    public HBoxOptions children(TipContent... values) {
        return children(List.of(values));
    }

    public HBoxOptions children(List<? extends TipContent> value) {
        children = List.copyOf(value);
        return this;
    }

    public HBoxOptions gap(int value) {
        gap = value;
        return this;
    }

    public HBoxOptions padding(int value) {
        padding = value;
        return this;
    }

    public HBoxOptions verticalAlign(HBoxContent.VerticalAlign value) {
        verticalAlign = value;
        return this;
    }

    public HBoxOptions verticalAlign(String value) {
        return verticalAlign(HBoxContent.VerticalAlign.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    /// 已通过选项设置的子组件优先于调用时传入的默认值。
    public HBoxContent build(TipContent... defaults) {
        var items = children != null ? children : List.of(defaults);
        return new HBoxContent(items, gap != null ? gap : 0, padding != null ? padding : 0,
            verticalAlign, Boolean.TRUE.equals(equalWidth), columns != null ? columns : 0);
    }

    public HBoxContent apply(HBoxContent source) {
        return new HBoxContent(
            children != null ? children : source.children(),
            gap != null ? gap : source.gap(),
            padding != null ? padding : source.padding(),
            verticalAlign != null ? verticalAlign : source.verticalAlign(),
            equalWidth != null ? equalWidth : source.equalWidth(),
            columns != null ? columns : source.columns()
        );
    }
}
