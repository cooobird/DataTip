package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.GridContent;
import com.cooobird.datatip.api.content.GridContent.Cell;
import com.cooobird.datatip.api.content.GridContent.Column;
import com.cooobird.datatip.api.content.HBoxContent.VerticalAlign;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.cooobird.datatip.api.util.ColorParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/// 按添加顺序保留绘制顺序，位置和跨度只影响网格布局。
public final class GridOptions {
    private final List<Cell> cells = new ArrayList<>();
    private List<Column> columns = List.of(Column.AUTO);
    private int rowGap;
    private int columnGap;
    private int padding;
    private Integer cellBorder;
    private int cellPadding;
    private HorizontalAlign horizontal = HorizontalAlign.LEFT;
    private VerticalAlign vertical = VerticalAlign.TOP;

    public GridOptions columns(int count) {
        if (count < 1 || count > GridContent.MAX_COLUMNS)
            throw new IllegalArgumentException("Invalid grid column count");
        columns = Collections.nCopies(count, Column.AUTO);
        return this;
    }

    public GridOptions columnWidths(Column... widths) {
        columns = List.of(widths);
        return this;
    }

    public GridOptions gap(int pixels) {
        return rowGap(pixels).columnGap(pixels);
    }

    public GridOptions rowGap(int pixels) {
        rowGap = pixels;
        return this;
    }

    public GridOptions columnGap(int pixels) {
        columnGap = pixels;
        return this;
    }

    public GridOptions cellBorder(String color) {
        cellBorder = ColorParser.parseStrict(color);
        return this;
    }

    public GridOptions cellPadding(int pixels) {
        cellPadding = pixels;
        return this;
    }

    public GridOptions padding(int pixels) {
        padding = pixels;
        return this;
    }

    public GridOptions horizontalAlign(String value) {
        horizontal = HorizontalAlign.valueOf(value.toUpperCase(Locale.ROOT));
        return this;
    }

    public GridOptions verticalAlign(String value) {
        vertical = VerticalAlign.valueOf(value.toUpperCase(Locale.ROOT));
        return this;
    }

    public GridOptions cell(TipContent content) {
        cells.add(Cell.auto(content));
        return this;
    }

    public GridOptions cell(TipContent content, int rowSpan, int columnSpan) {
        cells.add(new Cell(content, -1, -1, rowSpan, columnSpan));
        return this;
    }

    public GridOptions at(int row, int column, TipContent content) {
        return at(row, column, 1, 1, content);
    }

    public GridOptions at(int row, int column, int rowSpan, int columnSpan, TipContent content) {
        cells.add(new Cell(content, row, column, rowSpan, columnSpan));
        return this;
    }

    public GridContent build(TipContent... children) {
        var result = new ArrayList<>(cells);
        for (var child : children) result.add(Cell.auto(child));
        return new GridContent(result, columns, rowGap, columnGap, padding, horizontal, vertical, cellBorder, cellPadding);
    }
}
