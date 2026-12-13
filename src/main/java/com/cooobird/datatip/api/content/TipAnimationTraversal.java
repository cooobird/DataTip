package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.node.TipNode;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;

/// 使用显式工作栈查询和推进可见动画节点。
public final class TipAnimationTraversal {
    private static final ThreadLocal<TraversalWorkspace> WORKSPACE =
        ThreadLocal.withInitial(TraversalWorkspace::new);

    private TipAnimationTraversal() {
    }

    public static boolean isAnimated(TipContent root) {
        return isAnimated(root, ItemStack.EMPTY);
    }

    public static boolean isAnimated(TipContent root, ItemStack stack) {
        TraversalWorkspace workspace = WORKSPACE.get();
        ArrayDeque<TipContent> work = workspace.acquire();
        try {
            work.push(root);
            while (!work.isEmpty()) {
                TipContent content = work.pop();
                if (content instanceof TipNode node) {
                    if (node.modifiers().animation() != null && !node.isShiftCollapsed() && node.visible(stack))
                        return true;
                    visitNode(node, stack, work);
                    continue;
                }
                if (content instanceof CompositeContent container) {
                    if (container.hasOwnAnimation()) return true;
                    for (TipContent child : container.childrenFor(stack)) {
                        if (child.hasContent() && !child.isShiftCollapsed()) work.push(child);
                    }
                    continue;
                }
                if (content.isAnimated()) return true;
            }
            return false;
        } finally {
            workspace.release(work);
        }
    }

    public static void tick(TipContent root, int tickCount) {
        tick(root, tickCount, ItemStack.EMPTY);
    }

    public static void tick(TipContent root, int tickCount, ItemStack stack) {
        TraversalWorkspace workspace = WORKSPACE.get();
        ArrayDeque<TipContent> work = workspace.acquire();
        try {
            work.push(root);
            while (!work.isEmpty()) {
                TipContent content = work.pop();
                if (content instanceof TipNode node) {
                    visitNode(node, stack, work);
                    continue;
                }
                if (content instanceof CompositeContent container) {
                    container.visitTickTargets(tickCount, stack, work::push);
                    continue;
                }
                if (content.isAnimated()) content.tick(tickCount);
            }
        } finally {
            workspace.release(work);
        }
    }

    private static void visitNode(TipNode node, ItemStack stack, ArrayDeque<TipContent> work) {
        if (node.isShiftCollapsed() || !node.visible(stack)) return;
        TipContent inner = node.inner();
        if (node.bindings().containsKey("showLabel")) {
            while (inner instanceof PanelContent panel) inner = panel.inner();
            if (inner instanceof LabeledContent labeled) {
                work.push(labeled.body());
                var values = new BindingValues(node.bindings(), stack);
                if (values.flag("showLabel", labeled.showLabel()) && labeled.label().hasContent()
                    && !labeled.label().isShiftCollapsed()) work.push(labeled.label());
                return;
            }
        }
        work.push(inner);
    }

    private static final class TraversalWorkspace {
        private final ArrayList<ArrayDeque<TipContent>> pool = new ArrayList<>();
        private int depth;

        private ArrayDeque<TipContent> acquire() {
            if (depth == pool.size()) {
                pool.add(new ArrayDeque<>());
            }
            ArrayDeque<TipContent> work = pool.get(depth++);
            work.clear();
            return work;
        }

        private void release(ArrayDeque<TipContent> work) {
            work.clear();
            depth--;
        }
    }
}
