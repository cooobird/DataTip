package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.ModelSettings;
import com.google.gson.JsonObject;

final class ModelSettingsParser {
    private ModelSettingsParser() {
    }

    static ModelSettings parse(JsonObject json, ParseContext context, ModelSettings defaults) {
        return new ModelSettings(
            context.getInt(json, "size", defaults.size()),
            context.getFloat(json, "rotationSpeed", defaults.rotationSpeed()),
            context.getBoolean(json, "autoRotate", defaults.autoRotate())
        );
    }
}
