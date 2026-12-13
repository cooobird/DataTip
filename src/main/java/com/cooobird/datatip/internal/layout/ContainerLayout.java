package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.LayoutContainer.ChildLayout;
import com.cooobird.datatip.api.content.LayoutContainer.PlacedChild;
import com.cooobird.datatip.api.content.StackContent;
import com.cooobird.datatip.api.content.VBoxContent;
import com.cooobird.datatip.api.layout.*;
import com.cooobird.datatip.api.render.RenderCommandGroup;
import com.cooobird.datatip.api.render.RenderCommandNode;
import com.cooobird.datatip.api.render.RenderCommandPipeline;

import java.util.ArrayList;
import java.util.List;

/// 纵向与叠放布局共用宽度分配，组合时保留逻辑占位和越界绘制区域。
public final class ContainerLayout {
    private ContainerLayout() {
    }

    public static PreparedLayout prepareVBox(
        int gap, VBoxContent.HorizontalAlign alignment, int padding, TipPrepareContext childContext,
        List<ChildLayout> children
    ) {
        if (children.isEmpty()) return TipModifierLayout.empty();
        long contentWidth = allocateFillWidths(children, childContext);

        long y = padding;
        boolean first = true;
        ArrayList<PlacedChild> placed = new ArrayList<>();
        for (ChildLayout child : children) {
            long childHeight = child.flowHeight();
            long childWidth = child.flowWidth();
            if (!first) y = TipMath.add(y, gap);
            long x = TipMath.add(
                padding,
                horizontalOffset(child.content(), alignment, contentWidth, childWidth)
            );
            placed.add(child.at(x, y));
            y = TipMath.add(y, childHeight);
            first = false;
        }

        long width = TipMath.add(contentWidth, (long) padding * 2);
        long height = TipMath.add(y, padding);
        return compose(width, height, placed);
    }

    public static PreparedLayout prepareStack(
        StackContent container, int padding, TipPrepareContext childContext, List<ChildLayout> children
    ) {
        if (children.isEmpty()) return TipModifierLayout.empty();
        long contentWidth = allocateFillWidths(children, childContext);
        long contentHeight = 0;
        for (ChildLayout child : children) {
            contentHeight = Math.max(contentHeight, child.flowHeight());
        }

        ArrayList<PlacedChild> placed = new ArrayList<>();
        for (ChildLayout child : children) {
            long childWidth = child.flowWidth();
            long childHeight = child.flowHeight();
            StackContent.HorizontalAlign horizontal = stackHorizontalAlignment(
                child.content(),
                container.horizontalAlign()
            );
            StackContent.VerticalAlign vertical = stackVerticalAlignment(
                child.content(),
                container.verticalAlign()
            );
            long x = TipMath.add(
                padding,
                switch (horizontal) {
                    case LEFT -> 0;
                    case CENTER -> (contentWidth - childWidth) / 2;
                    case RIGHT -> contentWidth - childWidth;
                }
            );
            long y = TipMath.add(
                padding,
                switch (vertical) {
                    case TOP -> 0;
                    case CENTER -> (contentHeight - childHeight) / 2;
                    case BOTTOM -> contentHeight - childHeight;
                }
            );
            placed.add(child.at(x, y));
        }

        long width = TipMath.add(contentWidth, (long) padding * 2);
        long height = TipMath.add(contentHeight, (long) padding * 2);
        return compose(width, height, placed);
    }

    private static long allocateFillWidths(List<ChildLayout> children, TipPrepareContext childContext) {
        long contentWidth = 0;
        boolean hasFill = false;
        boolean hasIntrinsicWidth = false;
        for (ChildLayout child : children) {
            long width = child.flowWidth();
            contentWidth = Math.max(contentWidth, width);
            if (child.layout().fillsWidth()) hasFill = true;
            else if (width > 0) hasIntrinsicWidth = true;
        }
        if (!hasFill) return contentWidth;
        // 仅有填充节点时，外边距不应成为整行的可用宽度。
        if (!hasIntrinsicWidth) contentWidth = Math.max(contentWidth, childContext.measureSpec().fillWidthLimit());
        for (int index = 0; index < children.size(); index++) {
            ChildLayout child = children.get(index);
            if (child.layout().fillsWidth()) {
                children.set(index, child.allocateWidth(contentWidth));
            }
        }
        return contentWidth;
    }

    static long horizontalOffset(
        TipContent content,
        VBoxContent.HorizontalAlign inherited,
        long available,
        long childWidth
    ) {
        var alignment = switch (content.selfAlignX()) {
            case INHERIT -> inherited;
            case LEFT -> VBoxContent.HorizontalAlign.LEFT;
            case CENTER -> VBoxContent.HorizontalAlign.CENTER;
            case RIGHT -> VBoxContent.HorizontalAlign.RIGHT;
        };
        return switch (alignment) {
            case LEFT -> 0;
            case CENTER -> (available - childWidth) / 2;
            case RIGHT -> available - childWidth;
        };
    }

    private static StackContent.HorizontalAlign stackHorizontalAlignment(
        TipContent content,
        StackContent.HorizontalAlign inherited
    ) {
        return switch (content.selfAlignX()) {
            case INHERIT -> inherited;
            case LEFT -> StackContent.HorizontalAlign.LEFT;
            case CENTER -> StackContent.HorizontalAlign.CENTER;
            case RIGHT -> StackContent.HorizontalAlign.RIGHT;
        };
    }

    private static StackContent.VerticalAlign stackVerticalAlignment(
        TipContent content,
        StackContent.VerticalAlign inherited
    ) {
        return switch (content.selfAlignY()) {
            case INHERIT -> inherited;
            case TOP -> StackContent.VerticalAlign.TOP;
            case CENTER -> StackContent.VerticalAlign.CENTER;
            case BOTTOM -> StackContent.VerticalAlign.BOTTOM;
        };
    }

    public static PreparedLayout compose(long width, long height, List<PlacedChild> children) {
        return compose(width, height, children, List.of());
    }

    static PreparedLayout compose(long width, long height, List<PlacedChild> children, List<RenderCommandNode> backgrounds) {
        ArrayList<RenderCommandNode> layers = new ArrayList<>(backgrounds);
        TipRect flowBounds = new TipRect(0, 0, width, height);
        TipRect outerBounds = flowBounds;
        for (PlacedChild placed : children) {
            PreparedLayout childLayout = placed.child().layout();
            long childX = TipMath.subtract(placed.x(), childLayout.flowBounds().x());
            long childY = TipMath.subtract(placed.y(), childLayout.flowBounds().y());
            TipRect childOuter = childLayout.allocatedBounds().translate(childX, childY);
            outerBounds = outerBounds.union(childOuter);
            layers.add(RenderCommandGroup.placed(
                placed.child().content().offsetZ(),
                placed.child().sourceIndex(),
                childX,
                childY,
                childLayout.allocatedBounds(),
                childLayout.renderPlan().root()
            ));
        }
        long normalizeX = TipMath.subtract(0, outerBounds.x());
        long normalizeY = TipMath.subtract(0, outerBounds.y());
        TipRect bounds = new TipRect(0, 0, outerBounds.width(), outerBounds.height());
        TipRect normalizedFlow = flowBounds.translate(normalizeX, normalizeY);
        return PreparedLayout.create(
            bounds,
            new TipSize(width, height),
            bounds,
            bounds,
            normalizedFlow,
            null,
            OverflowPolicy.NONE,
            new RenderCommandPipeline(
                RenderCommandGroup.translatedLayer(0, 0, normalizeX, normalizeY, layers)
            )
        );
    }
}
