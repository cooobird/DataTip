package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.GridLayout;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/// 几何位置属于网格，子组件可以在其他容器内复用。
public record GridContent(List<Cell> cells, List<Column> columns, int rowGap, int columnGap, int padding,
                          VBoxContent.HorizontalAlign horizontalAlign, HBoxContent.VerticalAlign verticalAlign,
                          @Nullable Integer cellBorder, int cellPadding)
    implements LayoutContainer, BindableContent {
    public static final int MAX_COLUMNS = 256;
    private static final Set<String> BINDINGS = Set.of("padding", "gap", "rowGap", "columnGap");

    public GridContent {
        cells = List.copyOf(cells);
        columns = List.copyOf(columns);
        if (columns.isEmpty() || columns.size() > MAX_COLUMNS)
            throw new IllegalArgumentException("Invalid grid column count");
        if (rowGap < 0 || columnGap < 0 || padding < 0 || cellPadding < 0)
            throw new IllegalArgumentException("Negative grid spacing");
        GridLayout.validate(cells, columns.size());
    }

    public enum Sizing {AUTO, FIXED, FLEX}

    public record Column(Sizing sizing, int value) {
        public static final Column AUTO = new Column(Sizing.AUTO, 1);

        public Column {
            if (value < 1) throw new IllegalArgumentException("Grid column size must be positive");
        }

        public static Column fixed(int pixels) {
            return new Column(Sizing.FIXED, pixels);
        }

        public static Column flex(int weight) {
            return new Column(Sizing.FLEX, weight);
        }
    }

    /// 行列从 0 开始，两个位置同时为 -1 时自动排布。
    public record Cell(TipContent content, int row, int column, int rowSpan, int columnSpan) {
        public Cell {
            if ((row == -1) != (column == -1) || row < -1 || column < -1 || row > 4095
                || rowSpan < 1 || rowSpan > 4096 || columnSpan < 1) {
                throw new IllegalArgumentException("Invalid grid position or span");
            }
        }

        public static Cell auto(TipContent content) {
            return new Cell(content, -1, -1, 1, 1);
        }
    }

    @Override
    public List<TipContent> children() {
        return cells.stream().map(Cell::content).toList();
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public GridContent bind(BindingValues values) {
        int gap = values.pixels("gap", -1, -1);
        return new GridContent(cells, columns, values.pixels("rowGap", gap < 0 ? rowGap : gap, 0),
            values.pixels("columnGap", gap < 0 ? columnGap : gap, 0), values.pixels("padding", padding, 0),
            horizontalAlign, verticalAlign, cellBorder, cellPadding);
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return GridLayout.measure(this, context, children).arrange(padding, children);
    }
}
