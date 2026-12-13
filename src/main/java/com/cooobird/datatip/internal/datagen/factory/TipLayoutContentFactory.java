package com.cooobird.datatip.internal.datagen.factory;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.CarouselContent;
import com.cooobird.datatip.api.content.HBoxContent;
import com.cooobird.datatip.api.content.StackContent;
import com.cooobird.datatip.api.content.VBoxContent;

import java.util.Arrays;
import java.util.Locale;

/// 布局类 TipContent 创建工具。
public final class TipLayoutContentFactory {
    private TipLayoutContentFactory() {
    }

    public static VBoxContent vbox(TipContent... children) {
        return vbox(0, children);
    }

    public static VBoxContent vbox(int gap, TipContent... children) {
        return new VBoxContent(Arrays.asList(children), gap, 0, VBoxContent.HorizontalAlign.LEFT);
    }

    public static HBoxContent hbox(TipContent... children) {
        return hbox(0, children);
    }

    public static HBoxContent hbox(int gap, TipContent... children) {
        return new HBoxContent(Arrays.asList(children), gap, 0, HBoxContent.VerticalAlign.TOP);
    }

    public static StackContent stack(TipContent... children) {
        return new StackContent(
            Arrays.asList(children),
            0,
            StackContent.HorizontalAlign.LEFT,
            StackContent.VerticalAlign.TOP
        );
    }

    public static CarouselContent carousel(int intervalSeconds, TipContent... frames) {
        return new CarouselContent(Arrays.asList(frames), intervalSeconds, CarouselContent.TransitionType.FADE);
    }

    public static CarouselContent carousel(int intervalSeconds, String transition, TipContent... frames) {
        return new CarouselContent(Arrays.asList(frames), intervalSeconds, parseEnum(transition, CarouselContent.TransitionType.FADE));
    }

    private static <E extends Enum<E>> E parseEnum(String value, E fallback) {
        if (value == null) return fallback;
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
