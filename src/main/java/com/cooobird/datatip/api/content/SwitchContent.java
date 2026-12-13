package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.internal.layout.TipModifierLayout;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/// 按声明顺序选择首个条件成立的分支，最后一个分支可省略条件作为兜底。
public record SwitchContent(List<TipContent> children) implements LayoutContainer {
    public SwitchContent {
        children = List.copyOf(children);
        if (children.isEmpty()) throw new IllegalArgumentException("switch requires cases");
        for (int i = 0; i + 1 < children.size(); i++) {
            if (children.get(i).modifiers().conditions().isEmpty()) {
                throw new IllegalArgumentException("Only the last switch case may omit conditions");
            }
        }
    }

    @Override
    public List<TipContent> childrenFor(ItemStack stack) {
        int index = selectedIndex(stack);
        return index < 0 ? List.of() : List.of(children.get(index));
    }

    public int selectedIndex(ItemStack stack) {
        for (int i = 0; i < children.size(); i++) {
            if (ConditionChecker.checkAll(children.get(i).modifiers().conditions(), stack)) return i;
        }
        return -1;
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return children.isEmpty() ? TipModifierLayout.empty() : children.getFirst().layout();
    }
}
