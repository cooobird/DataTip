package com.cooobird.datatip.internal.datagen.json;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

/// 布局内容 JSON 写出器。
final class TipLayoutJsonWriter {
    private TipLayoutJsonWriter() {
    }

    static void writeVBox(
        JsonObject json,
        List<TipContent> children,
        int gap,
        int padding,
        VBoxContent.HorizontalAlign horizontalAlign
    ) {
        json.addProperty("type", "vbox");
        json.addProperty("gap", gap);
        if (padding > 0) json.addProperty("padding", padding);
        if (horizontalAlign != VBoxContent.HorizontalAlign.LEFT)
            json.addProperty("align", horizontalAlign.toString().toLowerCase(Locale.ROOT));
        json.add("children", DatagenJsonUtils.childrenToJson(children));
    }

    static void writeGrid(JsonObject json, GridContent grid) {
        json.addProperty("type", "grid");
        json.addProperty("columns", grid.columns().size());
        JsonArray widths = new JsonArray();
        for (var column : grid.columns()) {
            switch (column.sizing()) {
                case AUTO -> widths.add("auto");
                case FIXED -> widths.add(column.value());
                case FLEX -> widths.add(column.value() + "fr");
            }
        }
        json.add("columnWidths", widths);
        json.addProperty("rowGap", grid.rowGap());
        json.addProperty("columnGap", grid.columnGap());
        json.addProperty("padding", grid.padding());
        if (grid.cellBorder() != null) json.addProperty("cellBorder", DatagenJsonUtils.colorToHex(grid.cellBorder()));
        if (grid.cellPadding() > 0) json.addProperty("cellPadding", grid.cellPadding());
        json.addProperty("horizontalAlign", grid.horizontalAlign().name().toLowerCase(Locale.ROOT));
        json.addProperty("verticalAlign", grid.verticalAlign().name().toLowerCase(Locale.ROOT));
        JsonArray children = new JsonArray();
        for (var cell : grid.cells()) {
            JsonObject node = TipContentJsonSerializer.toJson(cell.content());
            if (cell.row() >= 0) {
                node.addProperty("row", cell.row());
                node.addProperty("column", cell.column());
            }
            if (cell.rowSpan() > 1) node.addProperty("rowSpan", cell.rowSpan());
            if (cell.columnSpan() > 1) node.addProperty("columnSpan", cell.columnSpan());
            children.add(node);
        }
        json.add("children", children);
    }

    static void writeHBox(
        JsonObject json,
        List<TipContent> children,
        int gap,
        int padding,
        HBoxContent.VerticalAlign verticalAlign, boolean equalWidth, int columns
    ) {
        json.addProperty("type", "hbox");
        json.addProperty("gap", gap);
        if (padding > 0) json.addProperty("padding", padding);
        if (columns > 0) json.addProperty("columns", columns);
        if (equalWidth) json.addProperty("equalWidth", true);
        if (verticalAlign != HBoxContent.VerticalAlign.TOP)
            json.addProperty("align", verticalAlign.toString().toLowerCase(Locale.ROOT));
        json.add("children", DatagenJsonUtils.childrenToJson(children));
    }

    static void writeStack(
        JsonObject json,
        List<TipContent> children,
        int padding,
        StackContent.HorizontalAlign horizontalAlign,
        StackContent.VerticalAlign verticalAlign
    ) {
        json.addProperty("type", "stack");
        if (padding > 0) json.addProperty("padding", padding);
        if (horizontalAlign != StackContent.HorizontalAlign.LEFT) {
            json.addProperty("horizontalAlign", horizontalAlign.toString().toLowerCase(Locale.ROOT));
        }
        if (verticalAlign != StackContent.VerticalAlign.TOP) {
            json.addProperty("verticalAlign", verticalAlign.toString().toLowerCase(Locale.ROOT));
        }
        json.add("children", DatagenJsonUtils.childrenToJson(children));
    }

    static void writeCarousel(JsonObject json, CarouselContent carousel) {
        json.addProperty("type", "carousel");
        json.addProperty("intervalSeconds", carousel.getIntervalSeconds());
        json.addProperty("transition", carousel.getTransition().toString().toLowerCase(Locale.ROOT));
        JsonArray frames = new JsonArray();
        for (TipContent frame : carousel.children()) {
            frames.add(TipContentJsonSerializer.toJson(frame));
        }
        json.add("frames", frames);
    }
}
