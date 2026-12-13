package com.cooobird.datatip.event;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.content.CompositeContent;
import com.cooobird.datatip.api.node.TipNode;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.List;

/// 选择合并后的 Shift 提示，将提示规则与渲染组件创建分离。
record ShiftHintSelection(boolean visible, boolean prepend, @Nullable TipContent custom) {
    static ShiftHintSelection select(List<TipContentEntry> entries, boolean shiftDown, ItemStack stack) {
        if (shiftDown) return new ShiftHintSelection(false, false, null);
        boolean visible = false;
        boolean prepend = false;
        TipContent custom = null;
        for (TipContentEntry entry : entries) {
            if (!entry.showShiftHint()) continue;
            if (entry.content() instanceof TipNode node && !node.visible(stack)) continue;
            if (custom == null) custom = entry.shiftHint();
            if (entry.shift() || containsShiftNode(entry.content(), stack)) {
                visible = true;
                prepend |= entry.prepend();
            }
        }
        return new ShiftHintSelection(visible, prepend, visible ? custom : null);
    }

    int insertionIndex(int elementCount) {
        return prepend ? Math.min(1, elementCount) : elementCount;
    }

    private static boolean containsShiftNode(TipContent content, ItemStack stack) {
        ArrayDeque<TipContent> work = new ArrayDeque<>();
        work.push(content);
        while (!work.isEmpty()) {
            TipContent current = work.pop();
            if (current instanceof TipNode node) {
                if (current != content && !node.visible(stack)) continue;
                if (node.modifiers().shift()) return true;
                work.push(node.inner());
                continue;
            }
            if (current instanceof CompositeContent container) {
                for (TipContent child : container.childrenFor(stack)) {
                    work.push(child);
                }
                continue;
            }
        }
        return false;
    }
}
