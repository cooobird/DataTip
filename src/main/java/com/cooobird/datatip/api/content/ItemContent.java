package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedVisualLayout;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/// 物品图标内容。
/// 渲染物品图标，可选显示数量、耐久条。
///
/// @author cooobird
/// @since 1.2.0
public record ItemContent(
    ItemStack stack,
    int size,                    // 渲染尺寸
    boolean showCount,           // 显示数量
    boolean showDurability
) implements BindableContent {
    public ItemContent {
        stack = stack.copy();
        size = ContentBounds.dimension(size);
    }

    @Override
    public ItemStack stack() {
        return stack.copy();
    }

    public static ItemContent of(ItemStack stack) {
        return of(stack, 16);
    }

    public static ItemContent of(ItemStack stack, int size) {
        return new ItemContent(stack, size, true, true);
    }

    private static final Set<String> BINDINGS = Set.of("size", "showCount", "showDurability");

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TipContent bind(BindingValues values) {
        return new ItemContent(stack, values.pixels("size", size, 1),
            values.flag("showCount", showCount), values.flag("showDurability", showDurability));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        ItemStack frozenStack = stack.copy();
        String frozenCount = showCount && frozenStack.getCount() != 1
            ? String.valueOf(frozenStack.getCount())
            : null;
        int frozenCountX = frozenCount != null
            ? 17 - context.requireLayoutContext().font().width(frozenCount)
            : 0;
        boolean frozenBarVisible = showDurability
            && frozenStack.isBarVisible();
        int frozenBarWidth = frozenBarVisible
            ? frozenStack.getBarWidth()
            : 0;
        int frozenBarColor = frozenBarVisible
            ? frozenStack.getBarColor()
            : 0;
        return PreparedVisualLayout.prepare(
            context,
            size,
            size,
            RenderPhase.ISOLATED_MODEL,
            "item",
            (renderContext, x, y, scale, alpha) -> {
                if (frozenStack.isEmpty()) return;
                int drawSize = ContentBounds.scaledSize(size, scale);
                if (drawSize == 16) {
                    renderContext.renderItem(frozenStack, x, y);
                } else {
                    renderContext.renderItemScaled(frozenStack, x, y, drawSize);
                }
                renderPreparedDecorations(
                    renderContext,
                    x,
                    y,
                    drawSize,
                    frozenCount,
                    frozenCountX,
                    frozenBarVisible,
                    frozenBarWidth,
                    frozenBarColor
                );
            }
        );
    }

    private static void renderPreparedDecorations(
        TipRenderContext context,
        int x,
        int y,
        int drawSize,
        @Nullable String count,
        int countX,
        boolean barVisible,
        int barWidth,
        int barColor
    ) {
        if (count == null && !barVisible) return;
        float scale = drawSize / 16.0f;
        context.pose().pushPose();
        try {
            context.pose().translate(x, y, 200);
            context.pose().scale(scale, scale, 1.0f);
            if (barVisible) {
                context.fill(2, 13, 15, 15, 0xFF000000);
                context.fill(2, 13, 2 + barWidth, 14, 0xFF000000 | barColor);
            }
            if (count != null) {
                context.graphics().drawString(context.font(), count, countX, 9, 0xFFFFFFFF, true);
            }
        } finally {
            context.pose().popPose();
        }
    }
}
