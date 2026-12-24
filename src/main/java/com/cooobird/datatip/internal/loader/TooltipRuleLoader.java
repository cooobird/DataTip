package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.theme.TooltipStyle;
import com.cooobird.datatip.internal.condition.ConditionJsonCodec;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

/// 规则先按优先级降序排列，同优先级保留资源 ID 和文件内声明顺序。
public final class TooltipRuleLoader extends SimpleJsonResourceReloadListener<JsonElement> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final TipThemeLoader themes;
    private List<Rule> inline = List.of();
    private List<Rule> rules = List.of();
    private volatile Map<Item, Candidates> cache = new ConcurrentHashMap<>();

    TooltipRuleLoader(TipThemeLoader themes) {
        super(ExtraCodecs.JSON, FileToIdConverter.json("datatip_theme_rules"));
        this.themes = themes;
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Rule> loaded = new ArrayList<>();
        new TreeMap<>(files).forEach((id, file) -> {
            if (!file.isJsonObject() || !(file.getAsJsonObject().get("rules") instanceof JsonArray array)) {
                LOGGER.warn("Missing rules array in {}", id);
                return;
            }
            for (int i = 0; i < array.size(); i++) {
                try {
                    JsonObject rule = array.get(i).getAsJsonObject();
                    List<BiPredicate<ItemStack, String>> keys = new ArrayList<>();
                    for (JsonElement key : rule.getAsJsonArray("items")) {
                        String value = key.getAsString();
                        if (!TipContentIndex.isValidItemKey(value))
                            throw new IllegalArgumentException("Invalid selector " + value);
                        keys.add(selector(value));
                    }
                    if (keys.isEmpty()) throw new IllegalArgumentException("Missing item selectors");
                    Identifier theme = Identifier.parse(rule.get("theme").getAsString());
                    TooltipPalette style = themes.tooltip(theme);
                    if (style == null) throw new IllegalArgumentException("No tooltip style in " + theme);
                    int priority = rule.has("priority") ? rule.get("priority").getAsInt() : 0;
                    loaded.add(new Rule(keys, ConditionJsonCodec.parse(rule), priority, style));
                } catch (RuntimeException e) {
                    LOGGER.warn("Invalid DataTip rule {}[{}]: {}", id, i, e.getMessage());
                }
            }
        });
        loaded.sort(Comparator.comparingInt(Rule::priority).reversed());
        rules = List.copyOf(loaded);
        invalidateSelectors();
    }

    void setInline(List<Rule> inline) {
        this.inline = inline;
        invalidateSelectors();
    }

    public void invalidateSelectors() {
        // 标签更新可能与当前查询交错，旧查询只写入旧缓存。
        cache = new ConcurrentHashMap<>();
    }

    /// 只缓存物品 ID、标签和通配符匹配。条件可能依赖当前数量、玩家或世界。
    public Candidates candidates(ItemStack stack) {
        if (inline.isEmpty() && rules.isEmpty()) return Candidates.EMPTY;
        Item item = stack.getItem();
        var current = cache;
        Candidates cached = current.get(item);
        if (cached != null) return cached;

        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        List<Rule> matches = new ArrayList<>();
        for (Rule rule : inline) {
            if (rule.matches(stack, id)) matches.add(rule);
        }
        for (Rule rule : rules) {
            if (rule.matches(stack, id)) matches.add(rule);
        }
        Candidates result = matches.isEmpty() ? Candidates.EMPTY : new Candidates(matches);
        current.put(item, result);
        return result;
    }

    public static final class Candidates {
        private static final Candidates EMPTY = new Candidates(List.of());
        private final List<Rule> rules;
        private final boolean changesLayout;

        private Candidates(List<Rule> rules) {
            this.rules = List.copyOf(rules);
            changesLayout = rules.stream().anyMatch(rule -> rule.style().base().changesLayout());
        }

        public boolean changesLayout() {
            return changesLayout;
        }

        @Nullable
        public TooltipStyle find(ItemStack stack) {
            for (Rule rule : rules) {
                if (ConditionChecker.checkAll(rule.conditions(), stack)) return rule.style().resolve(stack);
            }
            return null;
        }
    }

    static BiPredicate<ItemStack, String> selector(String key) {
        if (key.startsWith("#")) {
            var tag = TagKey.create(Registries.ITEM, Identifier.parse(key.substring(1)));
            return (stack, id) -> stack.is(tag);
        }
        if (key.contains("*") || key.contains("?")) {
            return (stack, id) -> TipContentIndex.matchesWildcard(key, id);
        }
        String normalized = Identifier.parse(key).toString();
        return (stack, id) -> normalized.equals(id);
    }

    record Rule(List<BiPredicate<ItemStack, String>> items, List<ConditionChecker.Condition> conditions,
                int priority, TooltipPalette style) {
        boolean matches(ItemStack stack, String id) {
            for (var selector : items) {
                if (selector.test(stack, id)) return true;
            }
            return false;
        }
    }
}
