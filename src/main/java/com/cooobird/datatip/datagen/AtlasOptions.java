package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.AtlasContent;
import net.minecraft.resources.ResourceLocation;

/// AtlasContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class AtlasOptions {
    private ResourceLocation texturePath;
    private Integer width;
    private Integer height;

    public AtlasOptions texturePath(ResourceLocation value) {
        texturePath = value;
        return this;
    }

    public AtlasOptions texturePath(String value) {
        return texturePath(ResourceLocation.parse(value));
    }

    public AtlasOptions width(int value) {
        width = value;
        return this;
    }

    public AtlasOptions height(int value) {
        height = value;
        return this;
    }

    public AtlasContent apply(AtlasContent source) {
        return new AtlasContent(
            texturePath != null ? texturePath : source.texturePath(),
            width != null ? width : source.width(),
            height != null ? height : source.height()
        );
    }
}
