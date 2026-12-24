package com.cooobird.datatip.internal.datagen.factory;

import com.cooobird.datatip.api.content.AtlasContent;
import com.cooobird.datatip.api.content.BlockContent;
import com.cooobird.datatip.api.content.EntityContent;
import com.cooobird.datatip.api.content.ImageContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

/// 视觉类 TipContent 创建工具。
public final class TipVisualContentFactory {
    private TipVisualContentFactory() {
    }

    public static EntityContent entity(String entityId, int size) {
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entityId));
        return EntityContent.of(entityType, size);
    }

    public static BlockContent block(String blockId, int size) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockId));
        return BlockContent.of(block, size);
    }

    public static AtlasContent atlas(String itemId, int size) {
        return AtlasContent.fromItem(Identifier.parse(itemId), size);
    }

    public static ImageContent image(String texture, int width, int height) {
        return ImageContent.of(Identifier.parse(texture), width, height);
    }
}
