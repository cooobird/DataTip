package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.content.VBoxContent;
import com.cooobird.datatip.internal.condition.ConditionJsonCodec;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// 只接收已转换的标准节点，提示内容与正文共用组件树解析器。
final class TipContentEntryParser {
    private TipContentEntryParser() {
    }

    @Nullable
    static TipContentEntry parse(JsonObject node, ParseContext context) {
        TipContent content = context.parseContent(node);
        if (content == null) return null;
        ParseContext hints = context.forNode(node);
        return new TipContentEntry(content, ConditionJsonCodec.parse(node),
            context.getBoolean(node, "shift", false), context.getBoolean(node, "prepend", false),
            parseHint(node, "shiftHint", hints), parseHint(node, "scrollHint", hints),
            context.getBoolean(node, "showShiftHint", true));
    }

    @Nullable
    private static TipContent parseHint(JsonObject node, String key, ParseContext context) {
        JsonElement hint = node.get(key);
        if (hint == null || hint.isJsonNull()) return null;
        ParseContext scope = context.at(key);
        if (hint.isJsonObject()) return scope.parseContent(hint.getAsJsonObject());
        if (!hint.isJsonArray()) throw new IllegalArgumentException("Expected a component or array for " + key);
        List<TipContent> contents = scope.parseContentArray(hint.getAsJsonArray());
        if (contents.isEmpty()) throw new IllegalArgumentException(key + " requires a valid component");
        return contents.size() == 1 ? contents.getFirst() : new VBoxContent(contents, 0, 0, VBoxContent.HorizontalAlign.LEFT);
    }
}
