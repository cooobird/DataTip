package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.theme.TooltipStyle;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.EnumMap;
import java.util.Map;

/// 重载时解析稀有度配色，悬停时只根据当前物品栈选取样式。
record TooltipPalette(TooltipStyle base, Map<Rarity, TooltipStyle> variants) {
    static TooltipPalette parse(JsonObject json) {
        TooltipStyle base = TooltipStyle.parse(json);
        // 比较两种取色结果，静态主题无需访问任何稀有度扩展。
        if (base.equals(TooltipStyle.parse(json, 0xFF000000))) return new TooltipPalette(base, Map.of());
        var variants = new EnumMap<Rarity, TooltipStyle>(Rarity.class);
        for (Rarity rarity : Rarity.values()) {
            var color = rarity.getStyleModifier().apply(Style.EMPTY).getColor();
            if (color == null) continue;
            TooltipStyle style = TooltipStyle.parse(json, 0xFF000000 | color.getValue());
            if (!style.equals(base)) variants.put(rarity, style);
        }
        return new TooltipPalette(base, Map.copyOf(variants));
    }

    TooltipStyle resolve(ItemStack stack) {
        return variants.isEmpty() ? base : variants.getOrDefault(stack.getRarity(), base);
    }
}
