package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.*;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/// 展平视图与实际绘制使用相同的局部顺序和坐标变换。展平时保留透明或被裁剪的命令。
public final class RenderTreeTraversal {
    private RenderTreeTraversal() {
    }

    public static List<RenderCommand> flatten(RenderCommandGroup root) {
        List<RenderCommand> result = new ArrayList<>();
        walk(root, RenderTransform.IDENTITY, 1, null, 0, (command, transform, bounds, alpha, clip) ->
            result.add(RenderCommand.positioned(command.phase(), command.offsetZ(), command.sourceIndex(),
                bounds, clip, command.payload())));
        return List.copyOf(result);
    }

    public static void visible(RenderCommandGroup root, RenderTransform origin, float alpha, TipRect viewport,
                               double seconds, RenderCommandVisitor visitor) {
        if (alpha <= 0 || viewport.width() == 0 || viewport.height() == 0) return;
        walk(root, origin, alpha, viewport, seconds, visitor);
    }

    private static void walk(RenderCommandGroup root, RenderTransform origin, float alpha,
                             @Nullable TipRect viewport, double seconds, RenderCommandVisitor sink) {
        var work = new ArrayDeque<Frame>();
        work.push(new Frame(root, origin, alpha, viewport));
        while (!work.isEmpty()) {
            Frame current = work.pop();
            if (current.node instanceof RenderCommand command) {
                TipRect bounds = current.transform.transformBounds(command.bounds());
                TipRect clip = combine(current.clip, current.transform, command.clipBounds());
                if (viewport != null) {
                    if (!bounds.intersects(clip)) continue;
                    if (command.phase() == RenderPhase.ISOLATED_MODEL) clip = clip.intersection(bounds);
                }
                sink.visit(command, current.transform, bounds, current.alpha, clip);
                continue;
            }
            RenderCommandGroup group = (RenderCommandGroup) current.node;
            float opacity = (float) Mth.clamp(current.alpha * group.opacity(), 0, 1);
            if (viewport != null && opacity <= 0) continue;
            RenderTransform transform = current.transform.compose(group.localTransform());
            var motion = group.motion();
            if (viewport != null && motion != null) {
                var pose = motion.animation().sample(seconds);
                opacity *= (float) pose.opacity();
                // 原版字体会将极低的 alpha 当成未指定颜色透明度。
                if (opacity < 4.0f / 255) continue;
                transform = transform.compose(pose.transform(motion.pivotX(), motion.pivotY()));
            }
            TipRect clip = combine(current.clip, transform, group.clipBounds());
            if (viewport != null && (clip.width() == 0 || clip.height() == 0)) continue;
            if (viewport != null && group.allocation() != null) sink.visitLayer(group, transform, clip);
            var children = group.children();
            for (int i = children.size() - 1; i >= 0; i--) {
                work.push(new Frame(children.get(i), transform, opacity, clip));
            }
        }
    }

    /// 未发生裁剪的分支直接复用原组，第一次移除或替换子节点时才复制前缀。
    public static RenderCommandGroup prune(RenderCommandGroup root, TipRect viewport) {
        // 动画子树可能在下一帧进入视口，缓存阶段保留整棵子树，实际绘制时按当前变换裁剪。
        if (root.motion() != null) return root;
        var work = new ArrayDeque<PruneFrame>();
        work.push(new PruneFrame(root, RenderTransform.IDENTITY, viewport));
        while (true) {
            PruneFrame frame = work.peek();
            var children = frame.group.children();
            if (frame.index == children.size()) {
                work.pop();
                RenderCommandGroup result = frame.finish();
                if (work.isEmpty()) return result;
                work.peek().keep(result.children().isEmpty() ? null : result);
                continue;
            }
            var child = children.get(frame.index);
            if (child instanceof RenderCommand command) {
                TipRect clip = combine(frame.clip, frame.transform, command.clipBounds());
                frame.keep(frame.transform.transformBounds(command.bounds()).intersects(clip) ? command : null);
            } else {
                RenderCommandGroup group = (RenderCommandGroup) child;
                if (group.motion() != null) {
                    frame.keep(group);
                    continue;
                }
                var nested = new PruneFrame(group, frame.transform, frame.clip);
                if (nested.clip.width() == 0 || nested.clip.height() == 0) frame.keep(null);
                else work.push(nested);
            }
        }
    }

    private static final class PruneFrame {
        private final RenderCommandGroup group;
        private final RenderTransform transform;
        private final TipRect clip;
        private int index;
        private List<RenderCommandNode> retained;

        private PruneFrame(RenderCommandGroup group, RenderTransform parent, TipRect viewport) {
            this.group = group;
            transform = parent.compose(group.localTransform());
            clip = combine(viewport, transform, group.clipBounds());
        }

        private void keep(@Nullable RenderCommandNode child) {
            if (retained == null && child != group.children().get(index)) {
                retained = new ArrayList<>(group.children().subList(0, index));
            }
            if (retained != null && child != null) retained.add(child);
            index++;
        }

        private RenderCommandGroup finish() {
            if (retained == null) return group;
            return group.withChildren(retained);
        }
    }

    @Nullable
    private static TipRect combine(@Nullable TipRect inherited, RenderTransform transform, @Nullable TipRect local) {
        if (local == null) return inherited;
        TipRect bounds = transform.transformBounds(local);
        return inherited == null ? bounds : inherited.intersection(bounds);
    }

    private record Frame(RenderCommandNode node, RenderTransform transform, float alpha, @Nullable TipRect clip) {
    }
}
