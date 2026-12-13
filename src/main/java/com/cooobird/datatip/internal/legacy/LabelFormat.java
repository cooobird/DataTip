package com.cooobird.datatip.internal.legacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Locale;

/// 读取和转换共用这一处标签迁移规则，不修改传入的资源树。
public final class LabelFormat {
    private LabelFormat() {
    }

    public static boolean supports(JsonObject node) {
        if (!node.has("type") || !node.get("type").isJsonPrimitive()) return false;
        return switch (node.get("type").getAsString().trim().toLowerCase(Locale.ROOT)) {
            case "item", "progress", "block", "entity", "image", "atlas" -> true;
            default -> false;
        };
    }

    public static boolean automatic(JsonObject node) {
        String type = node.get("type").getAsString().trim();
        return type.equalsIgnoreCase("item") || type.equalsIgnoreCase("progress");
    }

    static boolean needsConversion(JsonObject node) {
        if (!supports(node)) return false;
        JsonElement label = node.get("label");
        if (label != null && !label.isJsonNull()) return !(label instanceof JsonObject child && child.has("type"));
        if (!automatic(node)) return false;
        if (node.get("bindings") instanceof JsonObject bindings && bindings.has("showLabel")) return true;
        return node.has("showLabel") && node.get("showLabel").isJsonPrimitive() && node.get("showLabel").getAsBoolean();
    }

    public static JsonObject normalize(JsonObject node) {
        if (!needsConversion(node)) return node;
        JsonObject result = new JsonObject();
        node.entrySet().forEach(entry -> result.add(entry.getKey(), entry.getValue()));
        JsonElement raw = result.remove("label");
        JsonElement color = result.remove("labelColor");
        JsonObject child = new JsonObject();
        if (raw == null || raw.isJsonNull()) {
            child.addProperty("type", "auto");
            if (!result.has("showLabel")) result.addProperty("showLabel", false);
        } else {
            child.addProperty("type", "text");
            if (raw instanceof JsonObject map && (map.has("translate") || map.has("trans"))) {
                child.add("translate", map.has("translate") ? map.get("translate") : map.get("trans"));
            } else {
                child.add("text", raw);
            }
            if (node.get("bindings") instanceof JsonObject bindings && bindings.has("labelColor")) {
                JsonObject remaining = bindings.deepCopy();
                JsonObject local = new JsonObject();
                local.add("color", remaining.remove("labelColor"));
                child.add("bindings", local);
                result.add("bindings", remaining);
            }
        }
        if (color == null) child.addProperty("color", "white");
        else child.add("color", color);
        result.add("label", child);
        return result;
    }
}
