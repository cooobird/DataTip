package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.BlockContent;
import com.cooobird.datatip.api.content.EntityContent;
import com.cooobird.datatip.api.content.ModelSettings;

/// 方块和实体模型可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class ModelOptions {
    private Integer size;
    private Float rotationSpeed;
    private Boolean autoRotate;

    public ModelOptions size(int value) {
        size = value;
        return this;
    }

    public ModelOptions rotationSpeed(float value) {
        rotationSpeed = value;
        return this;
    }

    public ModelOptions autoRotate(boolean value) {
        autoRotate = value;
        return this;
    }

    public BlockContent apply(BlockContent source) {
        return new BlockContent(source.block(), apply(source.settings()));
    }

    public EntityContent apply(EntityContent source) {
        return new EntityContent(source.entityType(), apply(source.settings()));
    }

    public ModelSettings apply(ModelSettings source) {
        return new ModelSettings(
            size != null ? size : source.size(),
            rotationSpeed != null ? rotationSpeed : source.rotationSpeed(),
            autoRotate != null ? autoRotate : source.autoRotate()
        );
    }
}
