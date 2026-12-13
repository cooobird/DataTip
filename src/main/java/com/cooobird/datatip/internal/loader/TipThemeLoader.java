package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.theme.TipTheme;
import com.cooobird.datatip.api.theme.TooltipStyle;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.*;

/// 先解析继承关系，再发布本轮资源重载的主题快照。
public final class TipThemeLoader extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private Map<ResourceLocation, JsonElement> previous = Map.of();
    private Map<ResourceLocation, TipTheme> themes = Map.of();
    private Map<ResourceLocation, TooltipPalette> tooltips = Map.of();
    private long revision;

    @Nullable
    TooltipPalette tooltip(ResourceLocation id) {
        return tooltips.get(id);
    }

    public TipThemeLoader() {
        super(new Gson(), "datatip_themes");
    }

    Map<ResourceLocation, TipTheme> themes() {
        return themes;
    }

    long revision() {
        return revision;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        boolean changed = !previous.equals(files);
        if (changed) {
            themes = resolveThemes(files);
            previous = Map.copyOf(files);
        }
        // 资源包可能只替换或移除了纹理，仍需校验当前可用的外框。
        Map<ResourceLocation, TooltipPalette> parsed = new HashMap<>();
        themes.forEach((id, theme) -> {
            JsonObject tooltip = theme.tooltip();
            if (tooltip.size() == 0) return;
            try {
                TooltipPalette palette = TooltipPalette.parse(tooltip);
                TooltipStyle style = palette.base();
                if (style.corners() != null && manager.getResource(style.corners().texture()).isEmpty()) {
                    throw new IllegalArgumentException("Missing corner texture " + style.corners().texture());
                }
                for (var part : new TooltipStyle.Paint[]{style.background(), style.border()}) {
                    if (part != null && part.texture() != null && manager.getResource(part.texture().texture()).isEmpty()) {
                        throw new IllegalArgumentException("Missing texture " + part.texture().texture());
                    }
                }
                parsed.put(id, palette);
            } catch (RuntimeException e) {
                LOGGER.warn("Ignored tooltip style {}: {}", id, e.getMessage());
            }
        });
        changed |= !tooltips.equals(parsed);
        tooltips = Map.copyOf(parsed);
        if (changed) revision++;
        LOGGER.info("Loaded {} DataTip themes", themes.size());
    }

    private static Map<ResourceLocation, TipTheme> resolveThemes(Map<ResourceLocation, JsonElement> files) {
        Map<ResourceLocation, Definition> definitions = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                JsonObject object = json.getAsJsonObject();
                ResourceLocation parent = object.has("parent")
                    ? ResourceLocation.parse(object.get("parent").getAsString()) : null;
                definitions.put(id, new Definition(parent, TipTheme.fromJson(object)));
            } catch (RuntimeException e) {
                LOGGER.warn("Invalid DataTip theme {}: {}", id, e.getMessage());
            }
        });
        Map<ResourceLocation, TipTheme> resolved = new HashMap<>();
        for (ResourceLocation id : definitions.keySet()) {
            if (!resolved.containsKey(id)) resolve(id, definitions, resolved);
        }
        return Map.copyOf(resolved);
    }

    private static void resolve(ResourceLocation id, Map<ResourceLocation, Definition> definitions,
                                Map<ResourceLocation, TipTheme> resolved) {
        Deque<ResourceLocation> path = new ArrayDeque<>();
        Set<ResourceLocation> seen = new HashSet<>();
        ResourceLocation current = id;
        while (current != null && !resolved.containsKey(current)) {
            Definition definition = definitions.get(current);
            if (definition == null) {
                LOGGER.warn("Missing DataTip parent theme {} for {}", current, path.getLast());
                break;
            }
            if (!seen.add(current)) {
                LOGGER.warn("Cyclic DataTip theme inheritance: {} -> {}", path, current);
                // 环中各主题只使用自身样式，结果与资源加载顺序无关。
                ResourceLocation member;
                do {
                    member = path.removeLast();
                    resolved.put(member, definitions.get(member).style());
                } while (!member.equals(current));
                break;
            }
            path.addLast(current);
            current = definition.parent();
        }
        TipTheme inherited = current == null ? TipTheme.EMPTY : resolved.getOrDefault(current, TipTheme.EMPTY);
        while (!path.isEmpty()) {
            ResourceLocation child = path.removeLast();
            inherited = inherited.overlay(definitions.get(child).style());
            resolved.put(child, inherited);
        }
    }

    private record Definition(@Nullable ResourceLocation parent, TipTheme style) {
    }
}
