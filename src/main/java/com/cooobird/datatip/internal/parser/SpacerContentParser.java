package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.SpacerContent;
import com.google.gson.JsonObject;

final class SpacerContentParser implements ContentParser {
    @Override
    public SpacerContent parse(JsonObject json, ParseContext context) {
        int width = context.getInt(json, "width", 0);
        boolean fill = context.getBoolean(json, "fillWidth", false);
        int height = context.getInt(json, "height", width > 0 || fill ? 0 : 4);
        return new SpacerContent(width, height, fill);
    }
}
