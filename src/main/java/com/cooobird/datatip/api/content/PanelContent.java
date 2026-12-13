package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.*;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.node.TipModifiers;
import com.cooobird.datatip.api.render.*;
import com.cooobird.datatip.api.theme.PanelStyle;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.TipModifierLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/// 局部面板只包裹自己的内容，背景与边框不参与兄弟节点的排序。
public record PanelContent(TipContent inner, PanelStyle style) implements LayoutContainer, BindableContent {
    @Override
    public Set<String> bindingKeys() {
        return inner instanceof BindableContent component ? component.bindingKeys() : Set.of();
    }

    @Override
    public TipContent bind(BindingValues values) {
        return inner instanceof BindableContent component ? new PanelContent(component.bind(values), style) : this;
    }

    @Override
    public List<TipContent> children() {
        return List.of(inner);
    }

    @Override
    public long offsetZ() {
        return inner.offsetZ();
    }

    @Override
    public TipModifiers.SelfAlignment selfAlignX() {
        return inner.selfAlignX();
    }

    @Override
    public TipModifiers.VerticalAlignment selfAlignY() {
        return inner.selfAlignY();
    }

    @Override
    public int padding() {
        return ContentBounds.add(style.padding(), style.thickness());
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        if (children.isEmpty()) return TipModifierLayout.empty();
        PreparedLayout child = children.get(0).layout();
        PreparedLayout panel = frame(child, padding);
        if (!child.fillsWidth()) return panel;
        return panel.withFillWidth(width -> frame(child.allocateWidth(width - 2L * padding), padding));
    }

    private PreparedLayout frame(PreparedLayout child, int inset) {
        int width = TipMath.clamp(TipMath.add(child.allocatedBounds().width(), 2L * inset), 0, Integer.MAX_VALUE);
        int height = TipMath.clamp(TipMath.add(child.allocatedBounds().height(), 2L * inset), 0, Integer.MAX_VALUE);
        TipRect bounds = new TipRect(0, 0, width, height);
        List<RenderCommandNode> layers = new ArrayList<>(3);
        if ((style.top() | style.bottom()) >>> 24 != 0) {
            layers.add(RenderCommand.positioned(RenderPhase.VISUAL_2D, -1, 0, bounds, null,
                new Visual2DCommandPayload("panel-background", (context, x, y, alpha) -> {
                    int right = ContentBounds.coordinate(x, width);
                    int bottom = ContentBounds.coordinate(y, height);
                    int start = tint(style.top(), alpha);
                    if (style.top() == style.bottom()) context.fill(x, y, right, bottom, start);
                    else context.fillGradientV(x, y, right, bottom, start, tint(style.bottom(), alpha));
                })));
        }
        layers.add(RenderCommandGroup.translatedLayer(0, 1, inset, inset, List.of(child.renderPlan().root())));
        int edge = Math.min(style.thickness(), inset);
        if (edge > 0 && style.border() >>> 24 != 0) {
            layers.add(RenderCommand.positioned(RenderPhase.OVERLAY, 1, 2, bounds, null,
                new OverlayCommandPayload("panel-border", (context, x, y, alpha) ->
                    drawBorder(context, x, y, width, height, edge, tint(style.border(), alpha)))));
        }
        return PreparedLayout.create(bounds, bounds.size(), bounds, bounds, null, OverflowPolicy.NONE,
            new RenderCommandPipeline(RenderCommandGroup.root(layers)));
    }

    private static int tint(int argb, float alpha) {
        return Math.round((argb >>> 24) * alpha) << 24 | (argb & 0xFFFFFF);
    }

    private static void drawBorder(TipRenderContext context, int x, int y, int width, int height, int edge, int color) {
        int right = ContentBounds.coordinate(x, width);
        int bottom = ContentBounds.coordinate(y, height);
        context.fill(x, y, right, y + edge, color);
        context.fill(x, bottom - edge, right, bottom, color);
        context.fill(x, y + edge, x + edge, bottom - edge, color);
        context.fill(right - edge, y + edge, right, bottom - edge, color);
    }
}
