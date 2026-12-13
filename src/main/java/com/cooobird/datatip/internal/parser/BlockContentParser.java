package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.BlockContent;
import com.cooobird.datatip.api.content.ModelSettings;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/// 解析主体参数，标签由 TipTreeParser 统一组装。
final class BlockContentParser implements ContentParser {
    @Override
    public BlockContent parse(JsonObject json, ParseContext context) {
        // 解析方块类型
        String blockId = context.getString(json, "block", "minecraft:stone");
        ResourceLocation blockLocation = ResourceLocation.parse(blockId);

        Block block = BuiltInRegistries.BLOCK.get(blockLocation);
        if (block == null) {
            block = Blocks.STONE;  // 回退到默认方块
        }

        return new BlockContent(block, ModelSettingsParser.parse(json, context, ModelSettings.BLOCK));
    }
}
