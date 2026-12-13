package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContainerParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.GridContent;
import com.cooobird.datatip.api.content.GridContent.Cell;
import com.cooobird.datatip.api.content.GridContent.Column;
import com.cooobird.datatip.api.content.HBoxContent.VerticalAlign;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class GridContentParser implements ContainerParser<GridContent> {
    @Override
    public GridContent assemble(JsonObject json, ParseContext context, List<TipContent> children) {
        var source = context.getArray(json, "children");
        if (source == null || source.size() != children.size()) {
            throw new IllegalArgumentException("Grid requires valid children with matching cell positions");
        }
        var cells = new ArrayList<Cell>(children.size());
        for (int i = 0; i < children.size(); i++) {
            var node = source.get(i).getAsJsonObject();
            int row = integer(node, "row", -1);
            int column = integer(node, "column", -1);
            if (node.has("row") && row < 0 || node.has("column") && column < 0) {
                throw new IllegalArgumentException("Grid positions start at zero");
            }
            cells.add(new Cell(children.get(i), row, column,
                integer(node, "rowSpan", 1), integer(node, "columnSpan", 1)));
        }
        int gap = integer(json, "gap", 0);
        return new GridContent(cells, columns(json), integer(json, "rowGap", gap), integer(json, "columnGap", gap),
            integer(json, "padding", 0), HorizontalAlign.valueOf(context.getString(json, "horizontalAlign", "left").toUpperCase(Locale.ROOT)),
            VerticalAlign.valueOf(context.getString(json, "verticalAlign", "top").toUpperCase(Locale.ROOT)),
            context.has(json, "cellBorder") ? context.getColor(json, "cellBorder", 0xFFFFFFFF) : null,
            integer(json, "cellPadding", 0));
    }

    private static int integer(JsonObject node, String key, int fallback) {
        if (!node.has(key)) return fallback;
        var value = node.getAsJsonPrimitive(key);
        if (!value.isNumber()) throw new IllegalArgumentException("Expected integer for " + key);
        return value.getAsBigDecimal().intValueExact();
    }

    private static List<Column> columns(JsonObject json) {
        var widths = json.getAsJsonArray("columnWidths");
        int count = integer(json, "columns", widths == null ? 1 : widths.size());
        if (count < 1 || count > GridContent.MAX_COLUMNS)
            throw new IllegalArgumentException("Invalid grid column count");
        if (widths == null) return Collections.nCopies(count, Column.AUTO);
        if (widths.size() != count) throw new IllegalArgumentException("columnWidths must match columns");
        var result = new ArrayList<Column>(count);
        for (JsonElement value : widths) {
            if (value.getAsJsonPrimitive().isNumber())
                result.add(Column.fixed(value.getAsBigDecimal().intValueExact()));
            else if (value.getAsString().equals("auto")) result.add(Column.AUTO);
            else {
                String text = value.getAsString();
                if (!text.matches("[1-9][0-9]*fr")) throw new IllegalArgumentException("Invalid grid column " + text);
                result.add(Column.flex(Integer.parseInt(text.substring(0, text.length() - 2))));
            }
        }
        return result;
    }
}
