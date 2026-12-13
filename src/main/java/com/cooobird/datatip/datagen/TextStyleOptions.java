package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.BaseTextContent;
import com.cooobird.datatip.api.content.TextAppearance;
import com.cooobird.datatip.api.util.ColorParser;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/// 文字和打字机共用的链式样式选项。未设置的属性沿用来源值。
public abstract sealed class TextStyleOptions<T extends TextStyleOptions<T>> permits TextOptions, TypewriterOptions {
    private Integer color;
    private String colorExpression;
    private boolean colorExpressionSet;
    private ResourceLocation font;
    private boolean fontSet;
    private Boolean shadow, bold, italic, underlined, strikethrough, shift;
    private BaseTextContent.TextAlign align;
    private Integer lineHeight;

    abstract T self();

    public T color(String value) {
        return color(ColorParser.parseStrict(value));
    }

    public T color(int value) {
        color = value;
        colorExpression = null;
        colorExpressionSet = true;
        return self();
    }

    public T colorExpression(String value) {
        colorExpression = value;
        colorExpressionSet = true;
        return self();
    }

    public T clearColorExpression() {
        return colorExpression(null);
    }

    public T clearFont() {
        return font((ResourceLocation) null);
    }

    public T font(String value) {
        return font(value == null ? null : ResourceLocation.parse(value));
    }

    public T font(ResourceLocation value) {
        font = value;
        fontSet = true;
        return self();
    }

    public T shadow(boolean value) {
        shadow = value;
        return self();
    }

    public T bold(boolean value) {
        bold = value;
        return self();
    }

    public T italic(boolean value) {
        italic = value;
        return self();
    }

    public T underlined(boolean value) {
        underlined = value;
        return self();
    }

    public T strikethrough(boolean value) {
        strikethrough = value;
        return self();
    }

    public T shift(boolean value) {
        shift = value;
        return self();
    }

    public T align(BaseTextContent.TextAlign value) {
        align = value;
        return self();
    }

    public T align(String value) {
        return align(BaseTextContent.TextAlign.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    public T lineHeight(int value) {
        lineHeight = value;
        return self();
    }

    public TextAppearance appearance(TextAppearance source) {
        return new TextAppearance(fontSet ? font : source.font(), color != null ? color : source.color(),
            colorExpressionSet ? colorExpression : source.colorExpression(),
            shadow != null ? shadow : source.shadow(), align != null ? align : source.align(),
            lineHeight != null ? lineHeight : source.lineHeight(),
            bold != null ? bold : source.bold(), italic != null ? italic : source.italic(),
            underlined != null ? underlined : source.underlined(),
            strikethrough != null ? strikethrough : source.strikethrough(), shift != null ? shift : source.shift());
    }
}
