package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.AtlasContent;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

/// 解析主体参数，标签由 TipTreeParser 统一组装。
final class AtlasContentParser implements ContentParser {
    @Override
    public AtlasContent parse(JsonObject json, ParseContext context) {
        // 获取尺寸
        int width = context.getInt(json, "width", 16);
        int height = context.getInt(json, "height", width);
        int size = context.getInt(json, "size", 0);
        if (size > 0) {
            width = size;
            height = size;
        }

        // 优先级：texture > block > item
        // 1. 直接指定纹理路径
        if (context.has(json, "texture")) {
            String textureStr = context.getString(json, "texture", "");
            Identifier texturePath = Identifier.parse(textureStr);
            return new AtlasContent(texturePath, width, height);
        }

        // 2. 从方块 ID 自动转换
        if (context.has(json, "block")) {
            String blockStr = context.getString(json, "block", "");
            Identifier blockId = Identifier.parse(blockStr);
            Identifier texture = Identifier.fromNamespaceAndPath(
                blockId.getNamespace(), "textures/block/" + blockId.getPath() + ".png");
            return new AtlasContent(texture, width, height);
        }

        // 3. 从物品 ID 自动转换
        if (context.has(json, "item")) {
            String itemStr = context.getString(json, "item", "");
            Identifier itemId = Identifier.parse(itemStr);
            Identifier texture = Identifier.fromNamespaceAndPath(
                itemId.getNamespace(), "textures/item/" + itemId.getPath() + ".png");
            return new AtlasContent(texture, width, height);
        }

        // 默认返回石头纹理
        return new AtlasContent(Identifier.parse("minecraft:textures/block/stone.png"), width, height);
    }
}
