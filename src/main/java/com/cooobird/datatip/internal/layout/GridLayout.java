package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.content.GridContent;
import com.cooobird.datatip.api.content.GridContent.Cell;
import com.cooobird.datatip.api.content.GridContent.Sizing;
import com.cooobird.datatip.api.content.LayoutContainer.ChildLayout;
import com.cooobird.datatip.api.content.LayoutContainer.PlacedChild;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipMath;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.RenderCommand;
import com.cooobird.datatip.api.render.RenderCommandNode;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.api.render.Visual2DCommandPayload;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;

/// 先确定占位和列宽，子节点按单元格宽度重新换行后再计算行高。
public final class GridLayout {
    private final GridContent grid;
    private final Slot[] slots;
    private final long[] widths;
    private final int gap;
    private final long inset;
    private int rows;

    private record Slot(int row, int column, int height, int width) {
    }

    private GridLayout(GridContent grid, int limit) {
        this.grid = grid;
        inset = grid.cellPadding() + (grid.cellBorder() == null ? 0L : 1L);
        slots = new Slot[grid.cells().size()];
        widths = new long[grid.columns().size()];
        gap = widths.length == 1 ? 0 : Math.min(grid.columnGap(), Math.max(0, limit - widths.length) / (widths.length - 1));
    }

    public static void validate(List<Cell> cells, int columns) {
        var occupied = new BitSet();
        for (Cell cell : cells) {
            if (Math.max(0, cell.column()) > columns - cell.columnSpan()) {
                throw new IllegalArgumentException("Grid cell exceeds column count");
            }
            if (cell.row() >= 0 && !reserve(occupied, columns, cell.row(), cell.column(), cell)) {
                throw new IllegalArgumentException("Overlapping grid cells at " + cell.row() + ", " + cell.column());
            }
        }
    }

    private static boolean reserve(BitSet used, int columns, int row, int col, Cell cell) {
        int start = row * columns + col;
        for (int i = 0; i < cell.rowSpan(); i++) {
            int left = start + i * columns;
            int taken = used.nextSetBit(left);
            if (taken >= 0 && taken < left + cell.columnSpan()) return false;
        }
        for (int i = 0; i < cell.rowSpan(); i++) {
            int left = start + i * columns;
            used.set(left, left + cell.columnSpan());
        }
        return true;
    }

    private void place(List<ChildLayout> children) {
        int count = widths.length;
        var occupied = new BitSet();
        for (ChildLayout child : children) {
            Cell cell = grid.cells().get(child.sourceIndex());
            if (cell.row() >= 0) reserve(occupied, count, cell.row(), cell.column(), cell);
        }
        int firstFree = 0;
        for (ChildLayout child : children) {
            Cell cell = grid.cells().get(child.sourceIndex());
            int row = cell.row();
            int column = cell.column();
            if (row < 0) {
                firstFree = occupied.nextClearBit(firstFree);
                int cursor = firstFree;
                while (true) {
                    cursor = occupied.nextClearBit(cursor);
                    row = cursor / count;
                    column = cursor % count;
                    if (column + cell.columnSpan() > count) cursor += count - column;
                    else if (reserve(occupied, count, row, column, cell)) break;
                    else cursor++;
                }
            }
            slots[child.sourceIndex()] = new Slot(row, column, cell.rowSpan(), cell.columnSpan());
            rows = Math.max(rows, row + cell.rowSpan());
        }
    }

    public static GridLayout measure(GridContent grid, TipPrepareContext context, List<ChildLayout> children) {
        int limit = context.measureSpec().preferredWidthLimit();
        var layout = new GridLayout(grid, limit);
        layout.place(children);
        layout.sizeColumns(children, limit);
        return layout;
    }

    private void sizeColumns(List<ChildLayout> children, int limit) {
        long budget = Math.max(widths.length, limit - (long) gap * (widths.length - 1));
        long weights = 0;
        int flexCount = 0;
        for (int i = 0; i < widths.length; i++) {
            var column = grid.columns().get(i);
            widths[i] = column.sizing() == Sizing.FIXED ? Math.min(column.value(), budget) : 1;
            if (column.sizing() == Sizing.FLEX) {
                weights += column.value();
                flexCount++;
            }
        }
        var ordered = new ArrayList<>(children);
        ordered.sort(Comparator.comparingInt(child -> slots[child.sourceIndex()].width()));
        for (ChildLayout child : ordered) {
            Slot slot = slots[child.sourceIndex()];
            long extra = Math.min(budget, TipMath.add(child.flowWidth(), 2 * inset)) - outerWidth(slot);
            if (extra <= 0) continue;
            int grow = 0;
            for (int i = slot.column(); i < slot.column() + slot.width(); i++) {
                // 跨越弹性列的标题由剩余空间承载，避免撑大旁边的 auto 列。
                if (limit != Integer.MAX_VALUE && grid.columns().get(i).sizing() == Sizing.FLEX) {
                    grow = 0;
                    break;
                }
                if (flexible(i, limit)) grow++;
            }
            for (int i = slot.column(); grow > 0 && i < slot.column() + slot.width(); i++) {
                if (!flexible(i, limit)) continue;
                long share = extra / grow--;
                widths[i] += share;
                extra -= share;
            }
        }
        long fixed = 0;
        long intrinsic = 0;
        int autoCount = 0;
        for (int i = 0; i < widths.length; i++) {
            switch (grid.columns().get(i).sizing()) {
                case FIXED -> fixed += widths[i];
                case AUTO -> {
                    intrinsic += widths[i];
                    autoCount++;
                }
                case FLEX -> {
                }
            }
        }
        if (limit == Integer.MAX_VALUE) return;
        // 固定列优先。长文本超出预算时，按列数给弹性列留出空间。
        if (fixed + autoCount + flexCount > budget) {
            shrink(fixed + autoCount + flexCount - budget, Sizing.FIXED);
            fixed = budget - autoCount - flexCount;
        }
        long available = budget - fixed;
        if (autoCount > 0 && intrinsic + flexCount > available) {
            long target = available * autoCount / (autoCount + flexCount);
            shrink(intrinsic - target, Sizing.AUTO);
            intrinsic = target;
        }
        if (weights == 0) return;
        // 比例列按总可用宽度分配，只在极窄时保留每列至少一个像素。
        long space = available - intrinsic;
        for (int i = 0; i < widths.length; i++) {
            var column = grid.columns().get(i);
            if (column.sizing() != Sizing.FLEX) continue;
            flexCount--;
            long share = TipMath.clamp(space * column.value() / weights, 1L, space - flexCount);
            widths[i] = share;
            space -= share;
            weights -= column.value();
        }
    }

    private boolean flexible(int index, int limit) {
        var sizing = grid.columns().get(index).sizing();
        return sizing == Sizing.AUTO || limit == Integer.MAX_VALUE && sizing == Sizing.FLEX;
    }

    private void shrink(long deficit, Sizing sizing) {
        long capacity = 0;
        for (int i = 0; i < widths.length; i++) {
            if (grid.columns().get(i).sizing() == sizing) capacity += widths[i] - 1;
        }
        long left = deficit;
        for (int i = 0; i < widths.length && left > 0; i++) {
            if (grid.columns().get(i).sizing() != sizing) continue;
            long available = widths[i] - 1;
            long cut = Math.min(left, Math.round((double) available * left / capacity));
            widths[i] -= cut;
            capacity -= available;
            left -= cut;
        }
    }

    public long width(int index) {
        return Math.max(1, outerWidth(slots[index]) - 2 * inset);
    }

    private long outerWidth(Slot slot) {
        return extent(widths, slot.column(), slot.width(), gap);
    }

    private static long extent(long[] sizes, int start, int count, int gap) {
        long value = (long) gap * Math.max(0, count - 1);
        for (int i = start; i < start + count; i++) value = TipMath.add(value, sizes[i]);
        return value;
    }

    private static long[] positions(long[] sizes, int gap, int padding) {
        long[] offsets = new long[sizes.length];
        long offset = padding;
        for (int i = 0; i < sizes.length; i++) {
            offsets[i] = offset;
            offset = TipMath.add(TipMath.add(offset, sizes[i]), gap);
        }
        return offsets;
    }

    public PreparedLayout arrange(int padding, List<ChildLayout> children) {
        if (children.isEmpty()) return TipModifierLayout.empty();
        var measured = new ArrayList<ChildLayout>(children.size());
        for (var child : children) measured.add(child.allocateWidth(width(child.sourceIndex())));
        var ordered = new ArrayList<>(measured);
        ordered.sort(Comparator.comparingInt(child -> slots[child.sourceIndex()].height()));
        long[] heights = new long[rows];
        for (var child : ordered) {
            var slot = slots[child.sourceIndex()];
            long extra = TipMath.add(child.flowHeight(), 2 * inset) - extent(heights, slot.row(), slot.height(), grid.rowGap());
            for (int i = 0; extra > 0 && i < slot.height(); i++) {
                long share = extra / (slot.height() - i);
                heights[slot.row() + i] += share;
                extra -= share;
            }
        }
        long[] x = positions(widths, gap, padding);
        long[] y = positions(heights, grid.rowGap(), padding);
        var placed = new ArrayList<PlacedChild>(measured.size());
        List<RenderCommandNode> borders = grid.cellBorder() == null ? List.of() : new ArrayList<>(measured.size());
        for (var child : measured) {
            Slot slot = slots[child.sourceIndex()];
            long cellWidth = outerWidth(slot);
            long cellHeight = extent(heights, slot.row(), slot.height(), grid.rowGap());
            long left = x[slot.column()];
            long top = y[slot.row()];
            if (grid.cellBorder() != null) {
                TipRect rect = new TipRect(left, top, cellWidth, cellHeight);
                borders.add(border(rect, grid.cellBorder()));
            }
            long dx = ContainerLayout.horizontalOffset(child.content(), grid.horizontalAlign(),
                width(child.sourceIndex()), child.flowWidth());
            var align = HorizontalLayout.verticalAlignment(child.content(), grid.verticalAlign());
            long free = cellHeight - 2 * inset - child.flowHeight();
            long dy = switch (align) {
                case TOP -> 0;
                case CENTER -> free / 2;
                case BOTTOM -> free;
            };
            long innerLeft = TipMath.add(left, Math.min(inset, (cellWidth - 1) / 2));
            placed.add(child.at(TipMath.add(innerLeft, dx), TipMath.add(TipMath.add(top, inset), dy)));
        }
        return ContainerLayout.compose(TipMath.add(extent(widths, 0, widths.length, gap), 2L * padding),
            TipMath.add(extent(heights, 0, rows, grid.rowGap()), 2L * padding), placed, borders);
    }

    private static RenderCommand border(TipRect rect, int color) {
        int width = TipMath.clamp(rect.width(), 1, Integer.MAX_VALUE);
        int height = TipMath.clamp(rect.height(), 1, Integer.MAX_VALUE);
        return RenderCommand.positioned(RenderPhase.VISUAL_2D, Long.MIN_VALUE, 0, rect, null,
            new Visual2DCommandPayload("grid-cell", (context, x, y, alpha) ->
                context.graphics().renderOutline(x, y, width, height, TipRenderContext.applyAlpha(color, alpha))));
    }
}
