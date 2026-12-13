package com.cooobird.datatip.internal.layout;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.GridContent;
import com.cooobird.datatip.api.content.LayoutContainer;
import com.cooobird.datatip.api.content.LayoutContainer.ChildLayout;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipMeasureSpec;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.node.TipNode;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/// 逐层下发测量约束，再自底向上组装可见节点。
public final class LayoutTreePreparer {
    private LayoutTreePreparer() {
    }

    public static PreparedLayout prepare(TipContent root, TipPrepareContext context) {
        Frame rootFrame = new Frame(root, context);
        ArrayDeque<Frame> work = new ArrayDeque<>();
        work.push(rootFrame);
        while (!work.isEmpty()) {
            Frame frame = work.peek();
            if (!frame.initialized) frame.initialize();
            if (frame.result != null) {
                work.pop();
                continue;
            }
            if (frame.nextChild < frame.children.size()) {
                Frame child = frame.children.get(frame.nextChild++);
                if (child.result == null) work.push(child);
                continue;
            }
            frame.finish();
            if (frame.result != null) work.pop();
        }
        return rootFrame.result;
    }

    private static int effectivePadding(TipPrepareContext context, int requested) {
        long maximum = Math.max(0, (context.measureSpec().hardMaxWidth() - 1) / 2);
        return (int) Math.min(requested, maximum);
    }

    private static final class Frame {
        private TipContent content;
        private final TipPrepareContext context;
        private final ArrayList<Frame> children = new ArrayList<>();
        private int sourceIndex;
        private int padding;
        private TipPrepareContext childContext;
        private boolean initialized;
        private int nextChild;
        private PreparedLayout result;
        private GridLayout gridLayout;

        private Frame(TipContent content, TipPrepareContext context) {
            this.content = content;
            this.context = context;
        }

        private void initialize() {
            initialized = true;
            if (content instanceof TipNode definition) {
                TipNode node = definition.resolve(context);
                content = node;
                if (node.isHidden(context)) {
                    result = TipModifierLayout.empty();
                    return;
                }
                children.add(new Frame(node.inner(), TipModifierLayout.childContext(context, node.modifiers())));
                return;
            }
            if (content instanceof LayoutContainer container) {
                padding = effectivePadding(context, Math.max(0, container.padding()));
                childContext = padding == 0 ? context
                    : context.withSpec(context.measureSpec().insetHorizontally(2L * padding));
                int index = 0;
                var stack = context.layoutContext() == null ? ItemStack.EMPTY : context.layoutContext().itemStack();
                for (TipContent child : container.childrenFor(stack)) {
                    if (child.hasContent() && !child.isShiftCollapsed()) {
                        Frame frame = new Frame(child, childContext);
                        frame.sourceIndex = index;
                        children.add(frame);
                    }
                    index++;
                }
                return;
            }
            result = content.prepare(context);
        }

        private void finish() {
            if (content instanceof TipNode node) {
                result = TipModifierLayout.apply(children.getFirst().result, node.modifiers());
                return;
            }
            List<ChildLayout> measured = new ArrayList<>(children.size());
            for (Frame child : children) {
                if (child.hasLayout()) measured.add(new ChildLayout(child.content, child.result, child.sourceIndex));
            }
            if (content instanceof GridContent grid) {
                if (gridLayout == null) {
                    gridLayout = GridLayout.measure(grid, childContext, measured);
                    if (remeasureCells()) return;
                }
                result = gridLayout.arrange(padding, measured);
            } else {
                result = ((LayoutContainer) content).arrange(childContext, padding, measured);
            }
        }

        // 继续使用工作栈，避免嵌套网格递归调用 prepare。
        private boolean remeasureCells() {
            var spec = childContext.measureSpec();
            for (int i = 0; i < children.size(); i++) {
                Frame child = children.get(i);
                if (!child.hasLayout()) continue;
                long width = gridLayout.width(child.sourceIndex);
                if (child.result.flowBounds().width() <= width || width >= spec.hardMaxWidth()) continue;
                var cellSpec = new TipMeasureSpec(width, width, spec.hardMaxHeight());
                Frame replacement = new Frame(child.content, childContext.withSpec(cellSpec));
                replacement.sourceIndex = child.sourceIndex;
                children.set(i, replacement);
                nextChild = Math.min(i, nextChild);
            }
            return nextChild < children.size();
        }

        private boolean hasLayout() {
            TipRect bounds = result.allocatedBounds();
            return result.fillsWidth() || bounds.width() > 0 || bounds.height() > 0;
        }
    }
}
