package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContainerParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.StackContent;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

/// 解析共享同一 XY 原点的叠放容器。
final class StackContentParser implements ContainerParser<StackContent> {
    @Override
    public StackContent parse(JsonObject json, ParseContext context) {
        return ContainerParser.super.parse(json, context);
    }

    @Override
    public StackContent assemble(JsonObject json, ParseContext context, List<TipContent> children) {
        int padding = context.getInt(json, "padding", 0);
        StackContent.HorizontalAlign horizontalAlign = parseHorizontalAlign(
            context.getString(json, "horizontalAlign", "left")
        );
        StackContent.VerticalAlign verticalAlign = parseVerticalAlign(
            context.getString(json, "verticalAlign", "top")
        );
        return new StackContent(children, padding, horizontalAlign, verticalAlign);
    }

    private static StackContent.HorizontalAlign parseHorizontalAlign(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "center" -> StackContent.HorizontalAlign.CENTER;
            case "right" -> StackContent.HorizontalAlign.RIGHT;
            default -> StackContent.HorizontalAlign.LEFT;
        };
    }

    private static StackContent.VerticalAlign parseVerticalAlign(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "center" -> StackContent.VerticalAlign.CENTER;
            case "bottom" -> StackContent.VerticalAlign.BOTTOM;
            default -> StackContent.VerticalAlign.TOP;
        };
    }
}
