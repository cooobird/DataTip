package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.ItemContent;
import net.minecraft.world.item.ItemStack;

/// ItemContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class ItemOptions {
    private ItemStack stack;
    private Integer size;
    private Boolean showCount;
    private Boolean showDurability;
    private Integer count;

    public ItemOptions stack(ItemStack value) {
        stack = value;
        return this;
    }

    public ItemOptions size(int value) {
        size = value;
        return this;
    }

    public ItemOptions showCount(boolean value) {
        showCount = value;
        return this;
    }

    public ItemOptions showDurability(boolean value) {
        showDurability = value;
        return this;
    }

    public ItemOptions count(int value) {
        count = value;
        return this;
    }

    public ItemContent apply(ItemContent source) {
        ItemStack resolvedStack = stack != null ? stack.copy() : source.stack();
        if (count != null) resolvedStack.setCount(count);
        return new ItemContent(
            resolvedStack,
            size != null ? size : source.size(),
            showCount != null ? showCount : source.showCount(),
            showDurability != null ? showDurability : source.showDurability()
        );
    }
}
