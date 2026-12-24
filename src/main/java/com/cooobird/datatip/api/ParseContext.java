package com.cooobird.datatip.api;

import com.cooobird.datatip.api.theme.TipTheme;
import com.cooobird.datatip.api.util.ColorParser;
import com.cooobird.datatip.internal.loader.TipTreeParser;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/// 解析上下文。
///
/// 每次资源重载时创建新的 ParseContext 实例，收集解析过程中的警告，并提供常用 JSON 取值方法。
///
/// @author cooobird
/// @since 1.2.0
public class ParseContext {
    private static final Identifier DEFAULT_THEME = Identifier.fromNamespaceAndPath("datatip", "default");

    private static final class Diagnostics {
        final Set<String> warnings = new LinkedHashSet<>();
        int failures;
    }

    private final Diagnostics diagnostics;
    private final Location location;
    private final Map<Identifier, TipTheme> themes;
    private final TipTheme style;
    private final TipTheme decoration;

    public ParseContext() {
        this(Map.of());
    }

    public ParseContext(Map<Identifier, TipTheme> themes) {
        this(Map.copyOf(themes), themes.getOrDefault(DEFAULT_THEME, TipTheme.EMPTY), TipTheme.EMPTY, new Diagnostics(), null);
    }

    private ParseContext(Map<Identifier, TipTheme> themes, TipTheme style,
                         TipTheme decoration, Diagnostics diagnostics, Location location) {
        this.themes = themes;
        this.style = style;
        this.decoration = decoration;
        this.diagnostics = diagnostics;
        this.location = location;
    }

    private record Location(Location parent, String segment) {
        String format() {
            ArrayDeque<String> path = new ArrayDeque<>();
            for (Location part = this; part != null; part = part.parent) path.push(part.segment);
            return String.join(".", path);
        }
    }

    public ParseContext at(String segment) {
        return new ParseContext(themes, style, decoration, diagnostics, new Location(location, segment));
    }

    public Map<String, String> bindings(JsonObject node) {
        if (!node.has("bindings")) return Map.of();
        if (!node.get("bindings").isJsonObject()) throw new IllegalArgumentException("Expected a bindings object");
        Map<String, String> bindings = new LinkedHashMap<>();
        for (var entry : node.getAsJsonObject("bindings").entrySet()) {
            JsonElement value = entry.getValue();
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || value.getAsString().isBlank()) {
                throw new IllegalArgumentException("Expected an expression string for bindings." + entry.getKey());
            }
            bindings.put(entry.getKey(), value.getAsString());
        }
        return Map.copyOf(bindings);
    }

    public ParseContext forNode(JsonObject node) {
        if (!node.has("theme")) return descendants();
        JsonElement reference = node.get("theme");
        Identifier id = reference.isJsonPrimitive() ? Identifier.tryParse(reference.getAsString()) : null;
        TipTheme local = id == null ? null : themes.get(id);
        if (local == null) {
            addWarning("Unknown DataTip theme: " + reference);
            return descendants();
        }
        return new ParseContext(themes, style.overlay(local), local, diagnostics, location);
    }

    private ParseContext descendants() {
        return decoration == TipTheme.EMPTY ? this : new ParseContext(themes, style, TipTheme.EMPTY, diagnostics, location);
    }

    /// 返回当前作用域应用主题后的节点，调用方应将返回值视为只读。
    public JsonObject applyStyle(JsonObject node) {
        return decoration.decorate(style.apply(node));
    }

    /// 添加解析警告。
    ///
    /// @param warning 警告信息
    public void addWarning(String warning) {
        diagnostics.warnings.add(location == null ? warning : location.format() + ": " + warning);
    }

    // 子节点共享诊断记录。可恢复的样式警告不影响增量加载。
    public void addFailure(String message) {
        diagnostics.failures++;
        addWarning(message);
    }

    public int failureCount() {
        return diagnostics.failures;
    }

    /// 获取所有解析警告。
    ///
    /// @return 警告列表
    public List<String> getWarnings() {
        return List.copyOf(diagnostics.warnings);
    }

    /// 是否存在警告。
    ///
    /// @return true 表示存在警告
    public boolean hasWarnings() {
        return !diagnostics.warnings.isEmpty();
    }

    /// 解析嵌套的 TipContent。
    ///
    /// @param json 包含 type 字段的 JSON 对象
    /// @return 解析后的内容，失败返回 null
    @Nullable
    public TipContent parseContent(JsonObject json) {
        return TipTreeParser.parse(json, this);
    }

    /// 解析内容数组。
    ///
    /// @param json TipContent JSON 对象数组
    /// @return 解析后的内容列表
    public List<TipContent> parseContentArray(JsonArray json) {
        List<TipContent> result = new ArrayList<>();
        int index = 0;
        for (JsonElement element : json) {
            ParseContext path = at("[" + index++ + "]");
            if (element.isJsonObject()) {
                TipContent content = path.parseContent(element.getAsJsonObject());
                if (content != null) {
                    result.add(content);
                }
            }
        }
        return result;
    }

    /// 从对象里的指定键解析内容数组。
    ///
    /// @param json 父 JSON 对象
    /// @param key  数组键名
    /// @return 解析后的内容列表，键不存在时返回空列表
    public List<TipContent> parseContentArray(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            return List.of();
        }
        return parseContentArray(json.getAsJsonArray(key));
    }

    public String getString(JsonObject json, String key, String defaultValue) {
        JsonElement element = getPrimitive(json, key);
        return element != null ? element.getAsString() : defaultValue;
    }

    @Nullable
    public String getStringOrNull(JsonObject json, String key) {
        return getString(json, key, null);
    }

    public int getInt(JsonObject json, String key, int defaultValue) {
        JsonElement element = getPrimitive(json, key);
        if (element != null && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsInt();
        }
        return defaultValue;
    }

    public float getFloat(JsonObject json, String key, float defaultValue) {
        JsonElement element = getPrimitive(json, key);
        if (element != null && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsFloat();
        }
        return defaultValue;
    }

    public boolean getBoolean(JsonObject json, String key, boolean defaultValue) {
        JsonElement element = getPrimitive(json, key);
        if (element != null && element.getAsJsonPrimitive().isBoolean()) {
            return element.getAsBoolean();
        }
        return defaultValue;
    }

    public int getColor(JsonObject json, String key, int defaultValue) {
        JsonElement element = getPrimitive(json, key);
        if (element != null) {
            return parseColor(element.getAsString(), defaultValue);
        }
        return defaultValue;
    }

    /// 解析颜色字符串为 ARGB 颜色值。
    ///
    /// @param colorStr     颜色字符串
    /// @param defaultValue 默认颜色
    /// @return ARGB 颜色值
    public static int parseColor(String colorStr, int defaultValue) {
        return ColorParser.parse(colorStr, defaultValue);
    }

    @Nullable
    public JsonObject getObject(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonElement element = json.get(key);
        return element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    @Nullable
    public JsonArray getArray(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonElement element = json.get(key);
        return element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    public boolean has(JsonObject json, String key) {
        return json.has(key) && !json.get(key).isJsonNull();
    }

    @Nullable
    private JsonElement getPrimitive(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonElement element = json.get(key);
        return element.isJsonPrimitive() ? element : null;
    }
}
