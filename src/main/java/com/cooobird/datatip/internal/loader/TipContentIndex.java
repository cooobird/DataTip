package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.condition.ConditionChecker;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/// Tip 内容索引。
/// 负责精确物品、标签和通配符三种查询方式。
public final class TipContentIndex {
    private final Map<String, List<TipContentEntry>> exactContents = new HashMap<>();
    private final Map<String, List<TipContentEntry>> tagContents = new HashMap<>();
    private final List<WildcardEntry> wildcardContents = new ArrayList<>();

    public void clear() {
        exactContents.clear();
        tagContents.clear();
        wildcardContents.clear();
    }

    public void add(String itemKey, List<TipContentEntry> entries) {
        if (itemKey.startsWith("#")) {
            String tag = itemKey.substring(1);
            tagContents.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(entries);
        } else if (itemKey.contains("*") || itemKey.contains("?")) {
            wildcardContents.add(new WildcardEntry(itemKey, List.copyOf(entries)));
        } else {
            exactContents.computeIfAbsent(itemKey, key -> new ArrayList<>()).addAll(entries);
        }
    }

    public List<TipContentEntry> getEntries(String itemId, ItemStack stack) {
        List<TipContentEntry> result = new ArrayList<>();

        List<TipContentEntry> exact = exactContents.get(itemId);
        if (exact != null) {
            addMatchingEntries(result, exact, stack);
        }

        for (WildcardEntry wildcardEntry : wildcardContents) {
            if (matchesWildcard(wildcardEntry.pattern(), itemId)) {
                addMatchingEntries(result, wildcardEntry.entries(), stack);
            }
        }

        return result;
    }

    public List<TipContentEntry> getEntriesByTag(String tag, ItemStack stack) {
        List<TipContentEntry> result = new ArrayList<>();
        addMatchingEntries(result, tagContents.getOrDefault(tag, List.of()), stack);
        return result;
    }

    public List<TipContentEntry> find(ItemStack stack) {
        var key = stack.getItemHolder().unwrapKey().orElse(null);
        String itemId = key == null ? "minecraft:air" : key.location().toString();
        List<TipContentEntry> result = getEntries(itemId, stack);
        if (!tagContents.isEmpty()) {
            stack.getTags().forEach(tag -> {
                List<TipContentEntry> entries = tagContents.get(tag.location().toString());
                if (entries != null) addMatchingEntries(result, entries, stack);
            });
        }
        return result;
    }

    public Set<String> getExactItemIds() {
        return Set.copyOf(exactContents.keySet());
    }

    public int exactSize() {
        return exactContents.size();
    }

    public int tagSize() {
        return tagContents.size();
    }

    public int wildcardSize() {
        return wildcardContents.size();
    }

    public static boolean isValidItemKey(String key) {
        if (key == null || key.isBlank()) return false;

        boolean tag = key.startsWith("#");
        String rawKey = tag ? key.substring(1) : key;
        if (rawKey.isEmpty()) return false;

        boolean wildcard = rawKey.indexOf('*') >= 0 || rawKey.indexOf('?') >= 0;
        if (tag && wildcard) return false;

        String resourceKey = wildcard
            ? rawKey.replace('*', 'a').replace('?', 'a')
            : rawKey;
        return ResourceLocation.tryParse(resourceKey) != null;
    }

    private static void addMatchingEntries(
        List<TipContentEntry> result,
        List<TipContentEntry> entries,
        ItemStack stack
    ) {
        for (TipContentEntry entry : entries) {
            if (ConditionChecker.checkAll(entry.conditions(), stack)) {
                result.add(entry);
            }
        }
    }

    private record WildcardEntry(String pattern, List<TipContentEntry> entries) {
    }

    // 只回退到最近的星号，避免多段通配符触发正则表达式的组合回溯。
    static boolean matchesWildcard(String pattern, String id) {
        int cursor = 0;
        int token = 0;
        int star = -1;
        int retry = 0;
        while (cursor < id.length()) {
            if (token < pattern.length() && pattern.charAt(token) == '*') {
                star = token++;
                retry = cursor;
            } else if (token < pattern.length()
                && (pattern.charAt(token) == '?' || pattern.charAt(token) == id.charAt(cursor))) {
                cursor++;
                token++;
            } else if (star >= 0) {
                token = star + 1;
                cursor = ++retry;
            } else {
                return false;
            }
        }
        while (token < pattern.length() && pattern.charAt(token) == '*') token++;
        return token == pattern.length();
    }
}
