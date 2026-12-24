package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.ItemContent;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/// 解析主体参数，标签由 TipTreeParser 统一组装。
final class ItemContentParser implements ContentParser {
    @Override
    public ItemContent parse(JsonObject json, ParseContext context) {
        // 解析物品 ID
        String itemId = context.getString(json, "item", "minecraft:air");
        Identifier itemLocation = Identifier.parse(itemId);

        // 获取物品
        Item item = BuiltInRegistries.ITEM.getValue(itemLocation);
        if (item == null || item == Items.AIR) {
            return new ItemContent(Items.AIR, 0, 16, true, true);
        }

        int count = context.getInt(json, "count", 1);

        // 获取渲染选项
        int size = context.getInt(json, "size", 16);
        boolean showCount = context.getBoolean(json, "showCount", true);
        boolean showDurability = context.getBoolean(json, "showDurability", true);
        return new ItemContent(item, count, size, showCount, showDurability);
    }
}
