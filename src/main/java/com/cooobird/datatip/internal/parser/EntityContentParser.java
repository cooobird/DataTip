package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContentParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.content.EntityContent;
import com.cooobird.datatip.api.content.ModelSettings;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/// 解析主体参数，标签由 TipTreeParser 统一组装。
final class EntityContentParser implements ContentParser {
    @Override
    public EntityContent parse(JsonObject json, ParseContext context) {
        // 解析实体类型
        String entityId = context.getString(json, "entity", "minecraft:pig");
        ResourceLocation entityLocation = ResourceLocation.parse(entityId);

        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(entityLocation);
        if (entityType == null) {
            entityType = EntityType.PIG;  // 回退到默认实体
        }

        return new EntityContent(entityType, ModelSettingsParser.parse(json, context, ModelSettings.ENTITY));
    }
}
