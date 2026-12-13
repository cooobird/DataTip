package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.ContainerLayout;
import com.cooobird.datatip.internal.layout.ContentBounds;

import java.util.List;
import java.util.Set;

/// 垂直布局容器，子元素从上到下垂直排列。
public record VBoxContent(List<TipContent> children, int gap, int padding,
                          HorizontalAlign horizontalAlign) implements LayoutContainer, BindableContent {
    private static final Set<String> BINDINGS = Set.of("gap", "padding");

    public VBoxContent(List<TipContent> children, int gap, int padding, HorizontalAlign horizontalAlign) {
        this.children = List.copyOf(children);
        this.gap = ContentBounds.spacing(gap);
        this.padding = ContentBounds.spacing(padding);
        this.horizontalAlign = horizontalAlign != null ? horizontalAlign : HorizontalAlign.LEFT;
    }

    public enum HorizontalAlign {
        LEFT, CENTER, RIGHT
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return ContainerLayout.prepareVBox(gap, horizontalAlign, padding, context, children);
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public VBoxContent bind(BindingValues values) {
        return new VBoxContent(children, values.pixels("gap", gap, 0), values.pixels("padding", padding, 0), horizontalAlign);
    }
}
