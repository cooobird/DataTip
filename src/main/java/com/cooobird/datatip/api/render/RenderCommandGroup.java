package com.cooobird.datatip.api.render;

import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.node.TipAnimation;
import com.cooobird.datatip.internal.render.RenderTreeTraversal;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/// 建立局部 painter-order 的叠放上下文。
///
/// 子节点只在当前组内按 offsetZ 和源顺序排序，不会越过父级兄弟节点。
public final class RenderCommandGroup implements RenderCommandNode {
    private static final Comparator<RenderCommandNode> PAINT_ORDER =
        Comparator.comparingLong(RenderCommandNode::offsetZ)
            .thenComparingInt(RenderCommandNode::sourceIndex);

    private final long offsetZ;
    private final int sourceIndex;
    private final RenderTransform transform;
    private final double opacity;
    private final @Nullable Motion motion;
    private final @Nullable TipRect allocation;

    public record Motion(TipAnimation animation, double pivotX, double pivotY) {
    }

    @Nullable
    private final TipRect clipBounds;
    private final List<RenderCommandNode> children;
    private volatile List<RenderCommand> flattenedCommands;

    private RenderCommandGroup(
        long offsetZ,
        int sourceIndex,
        RenderTransform transform,
        double opacity,
        @Nullable Motion motion,
        @Nullable TipRect allocation,
        @Nullable TipRect clipBounds,
        List<? extends RenderCommandNode> children
    ) {
        if (sourceIndex < 0) {
            throw new IllegalArgumentException("Source index must be non-negative");
        }
        this.offsetZ = offsetZ;
        this.sourceIndex = sourceIndex;
        this.transform = transform;
        if (!Double.isFinite(opacity) || opacity < 0.0 || opacity > 1.0) {
            throw new IllegalArgumentException("Group opacity must be between 0 and 1");
        }
        this.opacity = opacity;
        this.motion = motion;
        this.allocation = allocation;
        this.clipBounds = clipBounds;
        this.children = ordered(children);
    }

    private static List<RenderCommandNode> ordered(List<? extends RenderCommandNode> children) {
        RenderCommandNode previous = null;
        for (var child : children) {
            if (previous != null && PAINT_ORDER.compare(previous, child) > 0) {
                var sorted = new ArrayList<RenderCommandNode>(children);
                sorted.sort(PAINT_ORDER);
                return List.copyOf(sorted);
            }
            previous = child;
        }
        return List.copyOf(children);
    }

    public static RenderCommandGroup root(List<? extends RenderCommandNode> children) {
        return layer(0, 0, children);
    }

    public static RenderCommandGroup layer(
        long offsetZ,
        int sourceIndex,
        List<? extends RenderCommandNode> children
    ) {
        return new RenderCommandGroup(offsetZ, sourceIndex, RenderTransform.IDENTITY, 1, null, null, null, children);
    }

    /// 创建带局部坐标平移的叠放层，不复制其后代命令。
    public static RenderCommandGroup translatedLayer(
        long offsetZ,
        int sourceIndex,
        long translationX,
        long translationY,
        List<? extends RenderCommandNode> children
    ) {
        if (translationX == 0 && translationY == 0) return layer(offsetZ, sourceIndex, children);
        return new RenderCommandGroup(offsetZ, sourceIndex, RenderTransform.translation(translationX, translationY),
            1, null, null, null, children);
    }

    /// 创建惰性仿射变换层。变换、透明度与裁剪在遍历叶命令时组合。
    public static RenderCommandGroup transformedLayer(
        long offsetZ,
        int sourceIndex,
        RenderTransform transform,
        double opacity,
        @Nullable TipRect clipBounds,
        List<? extends RenderCommandNode> children
    ) {
        return new RenderCommandGroup(offsetZ, sourceIndex, transform, opacity, null, null, clipBounds, children);
    }

    public RenderCommandGroup animated(TipAnimation animation, double pivotX, double pivotY) {
        return new RenderCommandGroup(offsetZ, sourceIndex, transform, opacity,
            new Motion(animation, pivotX, pivotY), allocation, clipBounds, children);
    }

    public static RenderCommandGroup placed(long offsetZ, int sourceIndex, long x, long y,
                                            TipRect allocation, RenderCommandGroup child) {
        return new RenderCommandGroup(offsetZ, sourceIndex, RenderTransform.translation(x, y), 1,
            null, allocation, null, List.of(child));
    }

    public @Nullable TipRect allocation() {
        return allocation;
    }

    public RenderCommandGroup withChildren(List<RenderCommandNode> retained) {
        return new RenderCommandGroup(offsetZ, sourceIndex, transform, opacity, motion, allocation, clipBounds, retained);
    }

    public @Nullable Motion motion() {
        return motion;
    }

    public List<RenderCommandNode> children() {
        return children;
    }

    public RenderTransform localTransform() {
        return transform;
    }

    public double opacity() {
        return opacity;
    }

    @Nullable
    public TipRect clipBounds() {
        return clipBounds;
    }

    public List<RenderCommand> commands() {
        List<RenderCommand> cached = flattenedCommands;
        if (cached != null) return cached;
        synchronized (this) {
            cached = flattenedCommands;
            if (cached == null) {
                cached = RenderTreeTraversal.flatten(this);
                flattenedCommands = cached;
            }
            return cached;
        }
    }

    /// 按最终视觉 AABB 裁剪命令树，同时保留每层局部变换和透明度。
    /// 使用显式栈处理深层 JSON，避免递归溢出。
    public RenderCommandGroup visibleWithin(TipRect viewport) {
        return RenderTreeTraversal.prune(this, viewport);
    }

    @Override
    public long offsetZ() {
        return offsetZ;
    }

    @Override
    public int sourceIndex() {
        return sourceIndex;
    }
}
