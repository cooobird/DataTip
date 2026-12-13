package com.cooobird.datatip.internal.datagen.json;

import com.cooobird.datatip.api.content.BlockContent;
import com.cooobird.datatip.api.content.EntityContent;
import com.cooobird.datatip.api.content.ModelSettings;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/// 视觉内容 JSON 写出器。
final class TipVisualJsonWriter {
    private TipVisualJsonWriter() {
    }

    static void writeEntity(JsonObject json, EntityContent entity) {
        json.addProperty("type", "entity");
        json.addProperty("entity", BuiltInRegistries.ENTITY_TYPE.getKey(entity.entityType()).toString());
        writeModel(json, entity.settings(), ModelSettings.ENTITY);
    }

    static void writeBlock(JsonObject json, BlockContent block) {
        json.addProperty("type", "block");
        json.addProperty("block", BuiltInRegistries.BLOCK.getKey(block.block()).toString());
        writeModel(json, block.settings(), ModelSettings.BLOCK);
    }

    private static void writeModel(JsonObject json, ModelSettings model, ModelSettings defaults) {
        json.addProperty("size", model.size());
        if (model.rotationSpeed() != defaults.rotationSpeed()) json.addProperty("rotationSpeed", model.rotationSpeed());
        if (model.autoRotate() != defaults.autoRotate()) json.addProperty("autoRotate", model.autoRotate());
    }

    static void writeAtlas(
        JsonObject json,
        ResourceLocation texturePath,
        int width,
        int height
    ) {
        json.addProperty("type", "atlas");
        json.addProperty("texture", texturePath.toString());
        if (width == height) {
            json.addProperty("size", width);
        } else {
            json.addProperty("width", width);
            json.addProperty("height", height);
        }
    }

    static void writeImage(
        JsonObject json,
        ResourceLocation texture,
        int width,
        int height,
        int u,
        int v,
        int textureWidth,
        int textureHeight
    ) {
        json.addProperty("type", "image");
        json.addProperty("texture", texture.toString());
        json.addProperty("width", width);
        json.addProperty("height", height);
        if (u != 0 || v != 0) {
            json.addProperty("u", u);
            json.addProperty("v", v);
        }
        if (textureWidth != width || textureHeight != height) {
            json.addProperty("textureWidth", textureWidth);
            json.addProperty("textureHeight", textureHeight);
        }
    }
}
