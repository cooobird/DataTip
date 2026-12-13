package com.cooobird.datatip.api;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/// 内容类型注册表。
///
/// 用于注册和查找内容解析器。支持扩展自定义内容类型。
///
/// 注册自定义内容类型
/// ```
/// // 注册解析器
/// TipContentRegistry.registerParser("my_type", (json, context) -> {
///     String text = context.getString(json, "text", "");
///     return new MyCustomContent(text);
/// });
///
/// // 然后就可以在 JSON 中使用
/// // {"type": "my_type", "text": "Hello"}
/// ```
///
/// 内置内容类型
/// ```
///   类型 | 说明
///   text | 文本内容
///   item | 物品内容
///   block | 方块内容
///   entity | 实体内容
///   progress | 进度条内容
///   carousel | 轮播内容
///   typewriter | 打字机内容
///   atlas | 纹理内容
///   image | 图片内容
///   chart | 图表内容
///   vbox | 垂直布局
///   hbox | 水平布局
///   grid | 网格布局
///   switch | 条件分支
///   stack | 共享 XY 区域的叠放布局
///   divider | 分割线
///   spacer | 间距
/// ```
///
/// @author cooobird
/// @see ContentParser 内容解析器接口
/// @see TipContent 内容接口
/// @since 1.2.0
public class TipContentRegistry {
    /// 解析器映射表（类型名称 → 解析器）
    private static final Map<String, ContentParser> PARSERS = new ConcurrentHashMap<>();
    private static final AtomicLong REVISION = new AtomicLong();

    /// 注册内容解析器。
    ///
    /// @param type   类型名称（如 "text", "item", "progress"）
    /// @param parser 解析器实现
    /// @throws IllegalArgumentException 如果类型已注册
    public static void registerParser(String type, ContentParser parser) {
        String normalizedType = normalizeType(type);
        if (PARSERS.putIfAbsent(normalizedType, parser) != null) {
            throw new IllegalArgumentException("Content type already registered: " + normalizedType);
        }
        REVISION.incrementAndGet();
    }

    /// 注册内容解析器（允许覆盖已有类型）。
    ///
    /// @param type   类型名称
    /// @param parser 解析器实现
    public static void registerOrReplaceParser(String type, ContentParser parser) {
        ContentParser previous = PARSERS.put(normalizeType(type), parser);
        if (previous != parser) {
            REVISION.incrementAndGet();
        }
    }

    /// 获取内容解析器。
    ///
    /// @param type 类型名称
    /// @return 解析器实例，未注册返回 null
    @Nullable
    public static ContentParser getParser(String type) {
        String normalizedType = normalizeLookupType(type);
        return normalizedType != null ? PARSERS.get(normalizedType) : null;
    }

    /// 检查类型是否已注册。
    ///
    /// @param type 类型名称
    /// @return true 如果已注册
    public static boolean hasParser(String type) {
        String normalizedType = normalizeLookupType(type);
        return normalizedType != null && PARSERS.containsKey(normalizedType);
    }

    /// 解析 JSON 为 TipContent。
    ///
    /// @param json 包含 "type" 字段的 JSON 对象
    /// @return 解析后的内容，失败返回 null
    @Nullable
    public static TipContent parse(JsonObject json) {
        return parse(json, new ParseContext());
    }

    /// 解析 JSON 为 TipContent（使用指定上下文）。
    ///
    /// @param json    包含 "type" 字段的 JSON 对象
    /// @param context 解析上下文
    /// @return 解析后的内容，失败返回 null
    @Nullable
    public static TipContent parse(JsonObject json, ParseContext context) {
        return context.parseContent(json);
    }

    /// 获取所有已注册的类型名称。
    ///
    /// @return 类型名称集合
    public static Set<String> getRegisteredTypes() {
        return Set.copyOf(PARSERS.keySet());
    }

    /// 注销内容解析器。
    public static boolean unregisterParser(String type) {
        String normalizedType = normalizeLookupType(type);
        boolean removed = normalizedType != null && PARSERS.remove(normalizedType) != null;
        if (removed) REVISION.incrementAndGet();
        return removed;
    }

    public static long getRevision() {
        return REVISION.get();
    }

    /// 清除全部解析器，包括内置类型。
    public static void clear() {
        if (!PARSERS.isEmpty()) {
            PARSERS.clear();
            REVISION.incrementAndGet();
        }
    }

    private static String normalizeType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Content type must not be blank");
        }
        return type.trim().toLowerCase(Locale.ROOT);
    }

    @Nullable
    private static String normalizeLookupType(String type) {
        return type == null || type.isBlank() ? null : type.trim().toLowerCase(Locale.ROOT);
    }
}
