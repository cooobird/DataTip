package com.cooobird.datatip.api.render;

import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.internal.render.RenderTreeTraversal;

import java.util.List;

/// 所有组件共享同一棵绘制树。
public record RenderCommandPipeline(RenderCommandGroup root) {
    private static final RenderCommandPipeline EMPTY = new RenderCommandPipeline(RenderCommandGroup.root(List.of()));

    public static RenderCommandPipeline empty() {
        return EMPTY;
    }

    /// 完整绘制顺序。分阶段视图无法表达文字与其他内容的交错关系。
    @Override
    public RenderCommandGroup root() {
        return root;
    }

    /// 以布局原点和完整透明度遍历视口内的命令。
    public void visitVisible(TipRect viewport, RenderCommandVisitor visitor) {
        visitVisible(RenderTransform.IDENTITY, 1, viewport, visitor);
    }

    public void visitVisible(RenderTransform origin, float alpha, TipRect viewport, RenderCommandVisitor visitor) {
        visitVisible(origin, alpha, viewport, 0, visitor);
    }

    /// 使用指定的悬停秒数采样所有动画，子树共享同一帧时间。
    public void visitVisible(RenderTransform origin, float alpha, TipRect viewport, double seconds, RenderCommandVisitor visitor) {
        RenderTreeTraversal.visible(root, origin, alpha, viewport, seconds, visitor);
    }

    public RenderCommandPipeline visibleWithin(TipRect viewport) {
        RenderCommandGroup visible = root.visibleWithin(viewport);
        return visible == root ? this : new RenderCommandPipeline(visible);
    }
}
