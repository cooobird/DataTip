package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/// 子树遍历协议。条件和 Shift 提示读取完整列表，动画可选择当前需要推进的子节点。
public interface CompositeContent extends TipContent {
    List<TipContent> children();

    default List<TipContent> childrenFor(ItemStack stack) {
        return children();
    }

    default boolean hasOwnAnimation() {
        return false;
    }

    default void visitTickTargets(int tickCount, ItemStack stack, Consumer<TipContent> visitor) {
        for (TipContent child : childrenFor(stack)) {
            if (child.hasContent() && !child.isShiftCollapsed()) visitor.accept(child);
        }
    }

    @Override
    default boolean isAnimated() {
        return TipAnimationTraversal.isAnimated(this);
    }

    @Override
    default void tick(int tickCount) {
        TipAnimationTraversal.tick(this, tickCount);
    }
}
