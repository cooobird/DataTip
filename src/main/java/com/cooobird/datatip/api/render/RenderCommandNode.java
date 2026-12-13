package com.cooobird.datatip.api.render;

/// 单条绘制命令或一个局部叠放上下文。
public sealed interface RenderCommandNode
    permits RenderCommand, RenderCommandGroup {
    long offsetZ();

    int sourceIndex();
}
