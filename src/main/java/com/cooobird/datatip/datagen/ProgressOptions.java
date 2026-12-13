package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.ProgressContent;
import com.cooobird.datatip.api.util.ColorParser;

import java.util.Locale;

/// ProgressContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class ProgressOptions {
    public ProgressOptions clearColorFgLight() {
        return colorFgLight((Integer) null);
    }

    public ProgressOptions clearColorBgDark() {
        return colorBgDark((Integer) null);
    }

    private Float progress;
    private Integer width;
    private Integer height;
    private Integer colorFg;
    private Integer colorBg;
    private Integer colorFgLight;
    private boolean colorFgLightSet;
    private Integer colorBgDark;
    private boolean colorBgDarkSet;
    private ProgressContent.ProgressStyle style;
    private Boolean animated;
    private Integer animSpeed;

    public ProgressOptions progress(float value) {
        progress = value;
        return this;
    }

    public ProgressOptions width(int value) {
        width = value;
        return this;
    }

    public ProgressOptions height(int value) {
        height = value;
        return this;
    }

    public ProgressOptions colorFg(int value) {
        colorFg = value;
        return this;
    }

    public ProgressOptions colorFg(String value) {
        return colorFg(ColorParser.parseStrict(value));
    }

    public ProgressOptions colorBg(int value) {
        colorBg = value;
        return this;
    }

    public ProgressOptions colorBg(String value) {
        return colorBg(ColorParser.parseStrict(value));
    }

    public ProgressOptions colorFgLight(Integer value) {
        colorFgLight = value;
        colorFgLightSet = true;
        return this;
    }

    public ProgressOptions colorFgLight(String value) {
        return colorFgLight(value == null ? null : ColorParser.parseStrict(value));
    }

    public ProgressOptions colorBgDark(Integer value) {
        colorBgDark = value;
        colorBgDarkSet = true;
        return this;
    }

    public ProgressOptions colorBgDark(String value) {
        return colorBgDark(value == null ? null : ColorParser.parseStrict(value));
    }

    public ProgressOptions style(ProgressContent.ProgressStyle value) {
        style = value;
        return this;
    }

    public ProgressOptions style(String value) {
        return style(ProgressContent.ProgressStyle.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    public ProgressOptions animated(boolean value) {
        animated = value;
        return this;
    }

    public ProgressOptions animSpeed(int value) {
        animSpeed = value;
        return this;
    }

    public ProgressContent apply(ProgressContent source) {
        ProgressContent.ProgressStyle resolvedStyle = style != null ? style : source.style();
        boolean resolvedAnimated = animated != null ? animated
            : style != null ? style == ProgressContent.ProgressStyle.ANIMATED : source.animated();
        if (Boolean.FALSE.equals(animated) && style == null
            && resolvedStyle == ProgressContent.ProgressStyle.ANIMATED) {
            resolvedStyle = ProgressContent.ProgressStyle.GRADIENT;
        }
        return new ProgressContent(
            progress != null ? progress : source.progress(),
            width != null ? width : source.width(),
            height != null ? height : source.height(),
            colorFg != null ? colorFg : source.colorFg(),
            colorBg != null ? colorBg : source.colorBg(),
            colorFgLightSet ? colorFgLight : source.colorFgLight(),
            colorBgDarkSet ? colorBgDark : source.colorBgDark(),
            resolvedStyle,
            resolvedAnimated,
            animSpeed != null ? animSpeed : source.animSpeed()
        );
    }
}
