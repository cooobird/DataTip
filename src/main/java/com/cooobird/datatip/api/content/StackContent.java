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

/// 让所有子节点共享同一布局区域的叠放容器。
///
/// 子节点按 `offsetZ` 升序稳定绘制；相同值保持 JSON 源顺序。
public record StackContent(List<TipContent> children, int padding, HorizontalAlign horizontalAlign,
                           VerticalAlign verticalAlign) implements LayoutContainer, BindableContent {
    private static final Set<String> BINDINGS = Set.of("padding");

    public StackContent(
        List<TipContent> children,
        int padding,
        HorizontalAlign horizontalAlign,
        VerticalAlign verticalAlign
    ) {
        this.children = List.copyOf(children);
        this.padding = ContentBounds.spacing(padding);
        this.horizontalAlign = horizontalAlign != null ? horizontalAlign : HorizontalAlign.LEFT;
        this.verticalAlign = verticalAlign != null ? verticalAlign : VerticalAlign.TOP;
    }

    public enum HorizontalAlign {
        LEFT,
        CENTER,
        RIGHT
    }

    public enum VerticalAlign {
        TOP,
        CENTER,
        BOTTOM
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return ContainerLayout.prepareStack(this, padding, context, children);
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public StackContent bind(BindingValues values) {
        return new StackContent(children, values.pixels("padding", padding, 0), horizontalAlign, verticalAlign);
    }
}
