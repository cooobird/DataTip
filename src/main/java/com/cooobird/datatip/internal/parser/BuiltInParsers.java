package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.TipContentRegistry;

/// 注册资源包支持的内置组件。
public final class BuiltInParsers {
    private BuiltInParsers() {
    }

    public static void register() {
        // 基础内容类型
        TipContentRegistry.registerParser("text", new TextContentParser());
        TipContentRegistry.registerParser("cycle_text", new CyclingTextContentParser());
        TipContentRegistry.registerParser("spacer", new SpacerContentParser());
        TipContentRegistry.registerParser("divider", new DividerContentParser());

        // 物品/方块/实体
        TipContentRegistry.registerParser("item", new ItemContentParser());
        TipContentRegistry.registerParser("atlas", new AtlasContentParser());
        TipContentRegistry.registerParser("block", new BlockContentParser());
        TipContentRegistry.registerParser("entity", new EntityContentParser());

        // 进度/数据
        TipContentRegistry.registerParser("progress", new ProgressContentParser());

        // 布局
        TipContentRegistry.registerParser("vbox", new VBoxContentParser());
        TipContentRegistry.registerParser("hbox", new HBoxContentParser());
        TipContentRegistry.registerParser("switch", new SwitchContentParser());
        TipContentRegistry.registerParser("grid", new GridContentParser());
        TipContentRegistry.registerParser("stack", new StackContentParser());

        // 动画/轮播
        TipContentRegistry.registerParser("carousel", new CarouselContentParser());
        TipContentRegistry.registerParser("typewriter", new TypewriterContentParser());

        // 图片和图表
        TipContentRegistry.registerParser("image", new ImageContentParser());
        TipContentRegistry.registerParser("chart", new ChartContentParser());
    }
}
