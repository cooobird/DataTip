package com.cooobird.datatip.api;

import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.internal.loader.TipContentIndex;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// 运行时 Tooltip 内容注册表。
///
/// 用于让其他代码在资源包 JSON 之外注册 DataTip 内容。注册后的内容会和资源包内容一起参与 tooltip
/// 查找，但不会写回资源包，也不会跨游戏进程持久化。
public final class TipRuntimeContentRegistry {
    private static final Map<String, List<TipContentEntry>> REGISTERED_BY_KEY = new HashMap<>();
    private static final TipContentIndex CONTENT_INDEX = new TipContentIndex();
    private static final TipContentSource SOURCE = TipRuntimeContentRegistry::find;
    private static long revision;

    private TipRuntimeContentRegistry() {
    }

    public static void registerItem(ItemLike item, TipContent content) {
        registerItem(item, TipContentEntry.of(content));
    }

    public static void registerItem(ItemLike item, TipContentEntry entry) {
        var key = BuiltInRegistries.ITEM.getResourceKey(item.asItem())
            .orElseThrow(() -> new IllegalArgumentException("Unregistered item"));
        register(key.identifier().toString(), entry);
    }

    public static void registerTag(TagKey<Item> tag, TipContent content) {
        registerTag(tag, TipContentEntry.of(content));
    }

    public static void registerTag(TagKey<Item> tag, TipContentEntry entry) {
        register("#" + tag.location(), entry);
    }

    public static void register(String itemKey, TipContent content) {
        register(itemKey, TipContentEntry.of(content));
    }

    public static void register(String itemKey, List<? extends TipContent> contents) {
        registerEntries(itemKey, contents.stream().map(TipContentEntry::of).toList());
    }

    public static void register(
        String itemKey,
        TipContent content,
        List<ConditionChecker.Condition> conditions,
        boolean shift,
        boolean prepend
    ) {
        register(itemKey, new TipContentEntry(content, conditions, shift, prepend));
    }

    public static void register(String itemKey, TipContentEntry entry) {
        registerEntries(itemKey, List.of(entry));
    }

    /// 同一选择器下的多个条目按传入顺序添加，只更新一次修订号。
    public static synchronized void registerEntries(String itemKey, List<TipContentEntry> entries) {
        validateItemKey(itemKey);
        if (entries.isEmpty()) return;
        List<TipContentEntry> snapshot = List.copyOf(entries);
        REGISTERED_BY_KEY.computeIfAbsent(itemKey, key -> new ArrayList<>()).addAll(snapshot);
        CONTENT_INDEX.add(itemKey, snapshot);
        revision++;
    }

    public static synchronized void clear() {
        if (REGISTERED_BY_KEY.isEmpty()) return;
        REGISTERED_BY_KEY.clear();
        CONTENT_INDEX.clear();
        revision++;
    }

    public static synchronized void clearNamespace(String namespace) {
        boolean removed = REGISTERED_BY_KEY.keySet()
            .removeIf(key -> belongsToNamespace(key, namespace));
        if (removed) {
            rebuildIndex();
            revision++;
        }
    }

    public static synchronized List<TipContentEntry> find(ItemStack stack) {
        return CONTENT_INDEX.find(stack);
    }

    public static TipContentSource source() {
        return SOURCE;
    }

    public static synchronized long getRevision() {
        return revision;
    }

    public static boolean isValidItemKey(String itemKey) {
        if (itemKey == null || itemKey.isEmpty()) {
            return false;
        }
        return TipContentIndex.isValidItemKey(itemKey);
    }

    private static void validateItemKey(String itemKey) {
        if (!isValidItemKey(itemKey)) {
            throw new IllegalArgumentException(
                "Invalid item key: " + itemKey + ". Expected item ID, tag (#), or wildcard (*, ?)");
        }
    }

    private static void rebuildIndex() {
        CONTENT_INDEX.clear();
        for (Map.Entry<String, List<TipContentEntry>> entry : REGISTERED_BY_KEY.entrySet()) {
            CONTENT_INDEX.add(entry.getKey(), entry.getValue());
        }
    }

    private static boolean belongsToNamespace(String itemKey, String namespace) {
        if (namespace == null || namespace.isBlank()) return false;
        String rawKey = itemKey.startsWith("#") ? itemKey.substring(1) : itemKey;
        int separator = rawKey.indexOf(':');
        return separator > 0 && rawKey.substring(0, separator).equals(namespace);
    }
}
