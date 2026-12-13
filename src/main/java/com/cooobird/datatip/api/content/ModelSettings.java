package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.ContentBounds;
import net.minecraft.util.Mth;

/// 方块和实体模型共享的展示参数。
public record ModelSettings(int size, float rotationSpeed, boolean autoRotate) {
    public static final ModelSettings BLOCK = new ModelSettings(32, 0.5f, true);
    public static final ModelSettings ENTITY = new ModelSettings(48, 1.0f, true);

    public ModelSettings {
        size = ContentBounds.dimension(size);
        rotationSpeed = Float.isFinite(rotationSpeed) ? Mth.clamp(rotationSpeed, -360.0f, 360.0f) : 0.0f;
    }

    ModelSettings bind(BindingValues values) {
        return new ModelSettings(values.pixels("size", size, 1),
            (float) Mth.clamp(values.number("rotationSpeed", rotationSpeed), -360, 360),
            values.flag("autoRotate", autoRotate));
    }

    public ModelSettings withSize(int size) {
        return new ModelSettings(size, rotationSpeed, autoRotate);
    }
}
