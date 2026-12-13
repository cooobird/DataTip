package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.CarouselContent;

import java.util.List;
import java.util.Locale;

/// CarouselContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class CarouselOptions {
    private List<TipContent> frames;
    private Integer intervalSeconds;
    private CarouselContent.TransitionType transition;

    public CarouselOptions frames(TipContent... values) {
        return frames(List.of(values));
    }

    public CarouselOptions frames(List<? extends TipContent> value) {
        frames = List.copyOf(value);
        return this;
    }

    public CarouselOptions intervalSeconds(int value) {
        intervalSeconds = value;
        return this;
    }

    public CarouselOptions transition(CarouselContent.TransitionType value) {
        transition = value;
        return this;
    }

    public CarouselOptions transition(String value) {
        return transition(CarouselContent.TransitionType.valueOf(value.toUpperCase(Locale.ROOT)));
    }

    /// 已通过选项设置的帧优先于调用时传入的默认值。
    public CarouselContent build(TipContent... defaults) {
        var items = frames != null ? frames : List.of(defaults);
        return new CarouselContent(items, intervalSeconds != null ? intervalSeconds : 3, transition);
    }

    public CarouselContent apply(CarouselContent source) {
        return new CarouselContent(
            frames != null ? frames : source.children(),
            intervalSeconds != null ? intervalSeconds : source.getIntervalSeconds(),
            transition != null ? transition : source.getTransition()
        );
    }
}
