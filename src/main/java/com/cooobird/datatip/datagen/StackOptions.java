package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.StackContent;

import java.util.List;
import java.util.Locale;

/// StackContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class StackOptions {
    private List<TipContent> children;
    private Integer padding;
    private StackContent.HorizontalAlign horizontalAlign;
    private StackContent.VerticalAlign verticalAlign;

    public StackOptions children(TipContent... values) {
        return children(List.of(values));
    }

    public StackOptions children(List<? extends TipContent> value) {
        children = List.copyOf(value);
        return this;
    }

    public StackOptions padding(int value) {
        padding = value;
        return this;
    }

    public StackOptions horizontalAlign(StackContent.HorizontalAlign value) {
        horizontalAlign = value;
        return this;
    }

    public StackOptions horizontalAlign(String value) {
        return horizontalAlign(StackContent.HorizontalAlign.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    public StackOptions verticalAlign(StackContent.VerticalAlign value) {
        verticalAlign = value;
        return this;
    }

    public StackOptions verticalAlign(String value) {
        return verticalAlign(StackContent.VerticalAlign.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    /// 已通过选项设置的子组件优先于调用时传入的默认值。
    public StackContent build(TipContent... defaults) {
        var items = children != null ? children : List.of(defaults);
        return new StackContent(items, padding != null ? padding : 0, horizontalAlign, verticalAlign);
    }

    public StackContent apply(StackContent source) {
        return new StackContent(
            children != null ? children : source.children(),
            padding != null ? padding : source.padding(),
            horizontalAlign != null ? horizontalAlign : source.horizontalAlign(),
            verticalAlign != null ? verticalAlign : source.verticalAlign()
        );
    }
}
