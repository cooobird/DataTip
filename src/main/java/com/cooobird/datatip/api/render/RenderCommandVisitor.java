package com.cooobird.datatip.api.render;

import com.cooobird.datatip.api.layout.TipRect;

/// 按实际叠放顺序接收可见命令。原始命令保留局部坐标，bounds 和 clip 使用视口所在坐标系。
@FunctionalInterface
public interface RenderCommandVisitor {
    default void visitLayer(RenderCommandGroup group, RenderTransform transform, TipRect clip) {
    }

    void visit(RenderCommand command, RenderTransform transform, TipRect bounds, float alpha, TipRect clip);
}
