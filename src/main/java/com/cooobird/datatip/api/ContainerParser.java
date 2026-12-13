package com.cooobird.datatip.api;

import com.google.gson.JsonObject;

import java.util.List;

/// 由 ParseContext 先解析子树，容器只负责读取自身参数并组装结果。
@FunctionalInterface
public interface ContainerParser<T extends TipContent> extends ContentParser {
    default String childKey() {
        return "children";
    }

    T assemble(JsonObject json, ParseContext context, List<TipContent> children);

    @Override
    default T parse(JsonObject json, ParseContext context) {
        return assemble(json, context, context.parseContentArray(json, childKey()));
    }
}
