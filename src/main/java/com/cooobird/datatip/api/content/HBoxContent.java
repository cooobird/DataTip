package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.HorizontalLayout;

import java.util.List;
import java.util.Set;

/// 水平布局容器。
/// 子元素从左到右水平排列。
///
/// @author cooobird
/// @since 1.2.0
public record HBoxContent(List<TipContent> children, int gap, int padding,
                          VerticalAlign verticalAlign, boolean equalWidth,
                          int columns) implements LayoutContainer, BindableContent {
    private static final Set<String> BINDINGS = Set.of("gap", "padding", "equalWidth", "columns");

    /// 创建水平布局容器
    public HBoxContent(List<TipContent> children, int gap, int padding, VerticalAlign verticalAlign) {
        this(children, gap, padding, verticalAlign, false, 0);
    }

    public HBoxContent(List<TipContent> children, int gap, int padding, VerticalAlign verticalAlign, boolean equalWidth, int columns) {
        this.equalWidth = equalWidth;
        this.columns = ContentBounds.spacing(columns);
        this.children = List.copyOf(children);
        this.gap = ContentBounds.spacing(gap);
        this.padding = ContentBounds.spacing(padding);
        this.verticalAlign = verticalAlign != null ? verticalAlign : VerticalAlign.TOP;
    }

    public enum VerticalAlign {
        TOP, CENTER, BOTTOM
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return HorizontalLayout.prepare(this, padding, context, children);
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public HBoxContent bind(BindingValues values) {
        return new HBoxContent(children, values.pixels("gap", gap, 0), values.pixels("padding", padding, 0),
            verticalAlign, values.flag("equalWidth", equalWidth), values.pixels("columns", columns, 0));
    }
}
