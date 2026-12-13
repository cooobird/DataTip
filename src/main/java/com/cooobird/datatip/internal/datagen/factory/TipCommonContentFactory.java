package com.cooobird.datatip.internal.datagen.factory;

import com.cooobird.datatip.api.content.*;
import com.cooobird.datatip.api.util.ColorParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/// 基础类 TipContent 创建工具。
public final class TipCommonContentFactory {
    private TipCommonContentFactory() {
    }

    public static SpacerContent spacer(int height) {
        return SpacerContent.of(height);
    }

    public static DividerContent divider() {
        return DividerContent.create();
    }

    public static DividerContent divider(String color) {
        return DividerContent.of(parseColor(color));
    }

    public static DividerContent divider(String color, String style) {
        return DividerContent.of(parseColor(color), switch (style.toLowerCase(Locale.ROOT)) {
            case "dashed" -> DividerContent.DividerStyle.DASHED;
            case "dotted" -> DividerContent.DividerStyle.DOTTED;
            default -> DividerContent.DividerStyle.SOLID;
        });
    }

    public static ItemContent item(String itemId) {
        return ItemContent.of(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId))));
    }

    public static ProgressContent progress(float progress, int width) {
        return ProgressContent.of(progress, width);
    }

    public static TypewriterContent typewriter(String... lines) {
        return TypewriterContent.of(lines);
    }

    public static TypewriterContent typewriter(int color, String... lines) {
        return TypewriterContent.of(color, lines);
    }

    public static TypewriterContent typewriter(int color, String font, String... lines) {
        return new TypewriterContent(List.of(lines), null, null, 2, 1, false,
            new TextAppearance(ResourceLocation.tryParse(font), color, null, true, BaseTextContent.TextAlign.LEFT,
                TextContentDefaults.lineHeight(), false, false, false, false, false));
    }

    private static int parseColor(String color) {
        return ColorParser.parse(color, ColorParser.WHITE);
    }
}
