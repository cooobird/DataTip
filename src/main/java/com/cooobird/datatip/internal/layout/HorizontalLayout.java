package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.HBoxContent;
import com.cooobird.datatip.api.content.LayoutContainer.ChildLayout;
import com.cooobird.datatip.api.content.LayoutContainer.PlacedChild;
import com.cooobird.datatip.api.content.VBoxContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipMath;
import com.cooobird.datatip.api.layout.TipPrepareContext;

import java.util.ArrayList;
import java.util.List;

/// 先按可用宽度分行，再为每行分配填充宽度并对齐子节点。
public final class HorizontalLayout {
    private HorizontalLayout() {
    }

    public static PreparedLayout prepare(
        HBoxContent container, int padding, TipPrepareContext childContext, List<ChildLayout> children
    ) {
        if (children.isEmpty()) return TipModifierLayout.empty();
        long rowLimit = childContext.measureSpec().preferredWidthLimit();
        int columns = container.columns() > 0 ? Math.min(container.columns(), children.size()) : children.size();
        long cellWidth = 0;
        if (container.equalWidth()) {
            for (ChildLayout child : children) cellWidth = Math.max(cellWidth, child.flowWidth());
        }
        if (container.equalWidth() && cellWidth == 0 && children.stream().anyMatch(child -> child.layout().fillsWidth())) {
            long free = childContext.measureSpec().fillWidthLimit() - (long) container.gap() * (columns - 1);
            cellWidth = Math.max(1, free / columns);
        }
        ArrayList<Row> rows = new ArrayList<>();
        Row current = new Row();
        for (ChildLayout child : children) {
            long childWidth = container.equalWidth() ? cellWidth : child.flowWidth();
            long required = current.children.isEmpty()
                ? childWidth
                : TipMath.add(TipMath.add(current.width, container.gap()), childWidth);
            if (current.children.size() == columns || !current.children.isEmpty() && required > rowLimit) {
                rows.add(current);
                current = new Row();
            }
            current.add(child, container.gap(), childWidth);
        }
        if (!current.children.isEmpty()) rows.add(current);

        long fillLimit = childContext.measureSpec().fillWidthLimit();
        long y = padding;
        long contentWidth = 0;
        ArrayList<PlacedChild> placed = new ArrayList<>();
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            Row row = rows.get(rowIndex);
            row.allocateWidths(fillLimit, container.equalWidth(), cellWidth);
            long x = padding;
            for (ChildLayout child : row.children) {
                long childHeight = child.flowHeight();
                HBoxContent.VerticalAlign alignment = verticalAlignment(child.content(), container.verticalAlign());
                long verticalOffset = switch (alignment) {
                    case TOP -> 0;
                    case CENTER -> (row.height - childHeight) / 2;
                    case BOTTOM -> row.height - childHeight;
                };
                long width = child.flowWidth();
                long slot = container.equalWidth() ? cellWidth : width;
                long dx = ContainerLayout.horizontalOffset(child.content(), VBoxContent.HorizontalAlign.LEFT, slot, width);
                placed.add(child.at(TipMath.add(x, dx), TipMath.add(y, verticalOffset)));
                x = TipMath.add(x, TipMath.add(slot, container.gap()));
            }
            contentWidth = Math.max(contentWidth, row.width);
            y = TipMath.add(y, row.height);
            if (rowIndex + 1 < rows.size()) {
                y = TipMath.add(y, container.gap());
            }
        }

        long width = TipMath.add(contentWidth, (long) padding * 2);
        long height = TipMath.add(y, padding);
        return ContainerLayout.compose(width, height, placed);
    }

    static HBoxContent.VerticalAlign verticalAlignment(
        TipContent content,
        HBoxContent.VerticalAlign inherited
    ) {
        return switch (content.selfAlignY()) {
            case INHERIT -> inherited;
            case TOP -> HBoxContent.VerticalAlign.TOP;
            case CENTER -> HBoxContent.VerticalAlign.CENTER;
            case BOTTOM -> HBoxContent.VerticalAlign.BOTTOM;
        };
    }

    private static final class Row {
        private final ArrayList<ChildLayout> children = new ArrayList<>();
        private long width;
        private long height;
        private int fillCount;

        private void allocateWidths(long limit, boolean equalWidth, long cellWidth) {
            if (fillCount == 0) return;
            int remaining = fillCount;
            height = 0;
            for (int i = 0; i < children.size(); i++) {
                ChildLayout child = children.get(i);
                if (child.layout().fillsWidth()) {
                    long base = child.flowWidth();
                    long target = equalWidth ? cellWidth : TipMath.add(base, Math.max(0, limit - width) / remaining);
                    child = child.allocateWidth(target);
                    children.set(i, child);
                    if (!equalWidth) width = TipMath.add(width, child.flowWidth() - base);
                    remaining--;
                }
                height = Math.max(height, child.flowHeight());
            }
        }

        private void add(ChildLayout child, int gap, long childWidth) {
            if (child.layout().fillsWidth()) fillCount++;
            if (!children.isEmpty()) width = TipMath.add(width, gap);
            children.add(child);
            width = TipMath.add(width, childWidth);
            height = Math.max(height, child.flowHeight());
        }
    }
}
