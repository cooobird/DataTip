package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.TipContentRegistry;
import com.cooobird.datatip.api.TipContentSource;
import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.util.VariableResolver;
import com.cooobird.datatip.config.DatatipConfig;
import com.cooobird.datatip.internal.util.ReloadOptimizer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.util.*;

/// 资源包 Tooltip 内容加载器。
///
/// 从资源包的 datatip/ 目录加载 JSON，并维护一个可增量更新的内容索引。
public class TipContentLoader extends SimpleJsonResourceReloadListener<JsonElement> implements TipContentSource {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final TipContentIndex contentIndex = new TipContentIndex();
    private final ReloadOptimizer reloadOptimizer = new ReloadOptimizer();
    private final Map<Identifier, LoadedDatatipFile> loadedFiles = new TreeMap<>();
    private final TipThemeLoader themeLoader = new TipThemeLoader();
    private final TooltipRuleLoader ruleLoader = new TooltipRuleLoader(themeLoader);
    private long revision;

    public TooltipRuleLoader ruleLoader() {
        return ruleLoader;
    }

    public TipContentLoader() {
        super(ExtraCodecs.JSON, FileToIdConverter.json("datatip"));
    }

    public TipThemeLoader themeLoader() {
        return themeLoader;
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> elements, ResourceManager resourceManager, ProfilerFiller profiler) {
        ReloadOptimizer.ReloadPlan reloadPlan = reloadOptimizer.createPlan(elements, parseEnvironmentSignature());
        if (!reloadPlan.requiresReload()) {
            LOGGER.info("Skipped datatip reload: {} unchanged files", reloadPlan.unchangedFiles());
            return;
        }

        ConditionChecker.clearCache();
        VariableResolver.clearCache();

        ParseContext context = new ParseContext(themeLoader.themes());
        for (Identifier deletedFile : reloadPlan.deletedFiles()) {
            loadedFiles.remove(deletedFile);
        }

        Set<Identifier> incomplete = new HashSet<>();
        for (ReloadOptimizer.ChangedFile changedFile : reloadPlan.changedFiles()) {
            Identifier location = changedFile.location();
            JsonElement element = elements.get(location);
            int failures = context.failureCount();
            try {
                loadedFiles.put(location, parseFile(location, element, context));
            } catch (RuntimeException e) {
                LOGGER.error("Failed to parse datatip file {}", location, e);
                loadedFiles.put(location, LoadedDatatipFile.empty());
                incomplete.add(location);
            }
            if (context.failureCount() != failures) incomplete.add(location);
        }

        rebuildIndex();
        reloadOptimizer.commit(reloadPlan, incomplete);
        revision++;
        logReloadResult(reloadPlan, context);
    }

    private LoadedDatatipFile parseFile(Identifier location, JsonElement element, ParseContext context) {
        if (element == null || !element.isJsonObject()) {
            context.at(location.toString()).addFailure("Expected a JSON object");
            return LoadedDatatipFile.empty();
        }

        JsonObject json = element.getAsJsonObject();
        Map<String, List<TipContentEntry>> entriesByItemKey = new LinkedHashMap<>();
        List<TooltipRuleLoader.Rule> styles = new ArrayList<>();
        int totalEntries = 0;

        for (var itemEntry : json.entrySet()) {
            String itemKey = itemEntry.getKey();

            if (itemKey.startsWith("_") || itemKey.equals("$schema")) {
                continue;
            }

            if (!TipContentIndex.isValidItemKey(itemKey)) {
                LOGGER.warn("Invalid key format: '{}'. Expected item ID, tag (#), or wildcard (*, ?)", itemKey);
                continue;
            }

            try {
                ParseContext entry = context.at(location + " [" + itemKey + "]");
                if (!(itemEntry.getValue() instanceof JsonObject node)) {
                    entry.addFailure("Expected a component object");
                    continue;
                }
                TipContentEntry parsed = TipContentEntryParser.parse(node, entry);
                if (parsed == null) continue;
                if (node.has("theme") && node.get("theme").isJsonPrimitive()) {
                    Identifier id = Identifier.tryParse(node.get("theme").getAsString());
                    TooltipPalette style = id == null ? null : themeLoader.tooltip(id);
                    if (style != null) styles.add(new TooltipRuleLoader.Rule(
                        List.of(TooltipRuleLoader.selector(itemKey)), parsed.conditions(), 0, style));
                }
                entriesByItemKey.put(itemKey, List.of(parsed));
                totalEntries++;
            } catch (IllegalArgumentException e) {
                context.at(location + " [" + itemKey + "]").addFailure(e.getMessage());
            } catch (RuntimeException e) {
                context.at(location + " [" + itemKey + "]").addFailure(e.getMessage());
                LOGGER.warn("Skipped invalid datatip entry '{}' in {}", itemKey, location, e);
            }
        }

        return new LoadedDatatipFile(entriesByItemKey, styles, totalEntries);
    }

    private void rebuildIndex() {
        contentIndex.clear();
        ruleLoader.setInline(loadedFiles.values().stream().flatMap(file -> file.styles().stream()).toList());
        for (LoadedDatatipFile loadedFile : loadedFiles.values()) {
            for (var entry : loadedFile.entriesByItemKey().entrySet()) {
                contentIndex.add(entry.getKey(), entry.getValue());
            }
        }
    }

    private void logReloadResult(ReloadOptimizer.ReloadPlan reloadPlan, ParseContext context) {
        LOGGER.info("Loaded {} datatip entries (exact: {}, tag: {}, wildcard: {})",
            totalEntries(), contentIndex.exactSize(), contentIndex.tagSize(), contentIndex.wildcardSize());

        LOGGER.info("Datatip reload plan: added {}, updated {}, deleted {}, unchanged {}",
            reloadPlan.addedFiles(), reloadPlan.updatedFiles(), reloadPlan.deletedFiles().size(),
            reloadPlan.unchangedFiles());

        if (reloadPlan.environmentChanged()) {
            LOGGER.info("Reparsed datatip files because themes or parser configuration changed");
        }

        if (context.hasWarnings()) {
            LOGGER.warn("Datatip parse warnings ({}):", context.getWarnings().size());
            for (String warning : context.getWarnings()) {
                LOGGER.warn("  - {}", warning);
            }
        }
    }

    private int totalEntries() {
        int total = 0;
        for (LoadedDatatipFile loadedFile : loadedFiles.values()) {
            total += loadedFile.totalEntries();
        }
        return total;
    }

    @Override
    public List<TipContentEntry> find(ItemStack stack) {
        return contentIndex.find(stack);
    }

    public List<TipContentEntry> getEntries(String itemId, ItemStack stack) {
        return contentIndex.getEntries(itemId, stack);
    }

    public List<TipContentEntry> getEntriesByTag(String tag, ItemStack stack) {
        return contentIndex.getEntriesByTag(tag, stack);
    }

    public Set<String> getExactItemIds() {
        return contentIndex.getExactItemIds();
    }

    public long getRevision() {
        return revision;
    }

    private String parseEnvironmentSignature() {
        List<String> parserTypes = new ArrayList<>(TipContentRegistry.getRegisteredTypes());
        Collections.sort(parserTypes);
        return "defaultColor=" + DatatipConfig.defaultColor()
            + "|lineHeight=" + DatatipConfig.DEFAULT_LINE_HEIGHT.get()
            + "|themeRevision=" + themeLoader.revision()
            + "|parserRevision=" + TipContentRegistry.getRevision()
            + "|parsers=" + String.join(",", parserTypes);
    }

    private record LoadedDatatipFile(
        Map<String, List<TipContentEntry>> entriesByItemKey,
        List<TooltipRuleLoader.Rule> styles,
        int totalEntries
    ) {
        static LoadedDatatipFile empty() {
            return new LoadedDatatipFile(Map.of(), List.of(), 0);
        }
    }
}
