package com.cooobird.datatip.api.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/// 按组件类型保存的样式默认值。解析时合并，不在每帧查找主题。
public final class TipTheme {
    public static final TipTheme EMPTY = new TipTheme(Map.of(), new JsonObject(), new JsonObject());
    private static final Set<String> RESERVED = Set.of(
        "type", "theme", "children", "frames", "cases", "conditions", "shift", "prepend",
        "showShiftHint", "shiftHint", "scrollHint"
    );

    private final Map<String, JsonObject> styles;
    private final JsonObject panel;
    private final JsonObject tooltip;

    private TipTheme(Map<String, JsonObject> styles, JsonObject panel, JsonObject tooltip) {
        this.tooltip = tooltip;
        this.panel = panel;
        this.styles = Map.copyOf(styles);
    }

    public static TipTheme of(JsonObject styles) {
        Map<String, JsonObject> defaults = new HashMap<>();
        for (var entry : styles.entrySet()) {
            String type = entry.getKey().trim().toLowerCase(Locale.ROOT);
            if (type.isEmpty() || !entry.getValue().isJsonObject()) {
                throw new IllegalArgumentException("Expected a style object for " + entry.getKey());
            }
            JsonObject style = entry.getValue().getAsJsonObject();
            for (String key : style.keySet()) {
                if (RESERVED.contains(key)) throw new IllegalArgumentException("Reserved style field: " + key);
            }
            defaults.put(type, style.deepCopy());
        }
        return new TipTheme(defaults, new JsonObject(), new JsonObject());
    }

    public static TipTheme fromJson(JsonObject definition) {
        TipTheme theme = definition.has("styles") ? of(definition.getAsJsonObject("styles")) : EMPTY;
        JsonObject panel = new JsonObject();
        for (String key : Set.of("background", "border", "padding")) {
            if (definition.has(key)) panel.add(key, definition.get(key).deepCopy());
        }
        JsonObject tooltip = definition.has("tooltip") ? definition.getAsJsonObject("tooltip").deepCopy() : new JsonObject();
        return new TipTheme(theme.styles, panel, tooltip);
    }

    public JsonObject tooltip() {
        return tooltip.deepCopy();
    }

    public TipTheme overlay(TipTheme local) {
        if (this == EMPTY) return local;
        if (local == EMPTY || this == local) return this;
        Map<String, JsonObject> merged = new HashMap<>(styles);
        local.styles.forEach((type, style) -> merged.merge(type, style, TipTheme::merge));
        return new TipTheme(merged, merge(panel, local.panel), merge(tooltip, local.tooltip));
    }

    /// 主题顶层面板只装饰显式引用节点，不沿子树自动重复。
    public JsonObject decorate(JsonObject node) {
        if (panel.size() == 0) return node;
        JsonObject defaults = new JsonObject();
        defaults.add("panel", panel);
        return merge(defaults, node);
    }

    public JsonObject apply(JsonObject node) {
        if (styles.isEmpty()) return node;
        String type = node.get("type").getAsString().trim().toLowerCase(Locale.ROOT);
        JsonObject defaults = styles.get(type);
        return defaults == null ? node : merge(defaults, node);
    }

    private static JsonObject merge(JsonObject defaults, JsonObject overrides) {
        JsonObject result = defaults.deepCopy();
        // 局部简写覆盖继承的分轴、分边设置，同一层内仍优先使用具体属性。
        if (overrides.has("bindings") && overrides.get("bindings").isJsonObject()
            && overrides.getAsJsonObject("bindings").size() == 0) result.remove("bindings");
        if (overrides.has("keyframes")) {
            result.remove("from");
            result.remove("to");
        } else if (overrides.has("from") || overrides.has("to")) {
            result.remove("keyframes");
        }
        if (overrides.has("selfAlign")) result.remove("selfAlignX");
        if (overrides.has("scale")) {
            result.remove("scaleX");
            result.remove("scaleY");
        }
        if (overrides.has("margin")) {
            result.remove("marginLeft");
            result.remove("marginRight");
            result.remove("marginTop");
            result.remove("marginBottom");
        }
        // 保留子节点引用，避免每层容器都复制整棵子树。
        for (var field : overrides.entrySet()) {
            JsonElement inherited = result.get(field.getKey());
            JsonElement value = field.getValue();
            // 组件标签是独立子树，不能混入主题的语言映射或翻译键。
            boolean componentLabel = field.getKey().equals("label") && (value instanceof JsonObject label && label.has("type")
                || inherited instanceof JsonObject previous && previous.has("type"));
            if (!componentLabel && inherited != null && inherited.isJsonObject() && value.isJsonObject()) {
                value = merge(inherited.getAsJsonObject(), value.getAsJsonObject());
            }
            result.add(field.getKey(), value);
        }
        return result;
    }
}
