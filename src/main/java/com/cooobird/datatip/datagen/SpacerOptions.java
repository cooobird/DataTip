package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.SpacerContent;

/// 间隔内容的选项；未设置属性时保留来源值。
public final class SpacerOptions {
    private Integer width;
    private Integer height;
    private Boolean fillWidth;

    public SpacerOptions width(int value) {
        width = value;
        return this;
    }

    public SpacerOptions fillWidth(boolean value) {
        fillWidth = value;
        return this;
    }

    public SpacerOptions height(int value) {
        height = value;
        return this;
    }

    public SpacerContent apply(SpacerContent source) {
        return new SpacerContent(width != null ? width : source.width(), height != null ? height : source.height(),
            fillWidth != null ? fillWidth : source.fillWidth());
    }
}
