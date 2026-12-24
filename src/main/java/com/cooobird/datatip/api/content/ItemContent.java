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
import com.cooobird.datatip.internal.render.TooltipModelRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/// 物品图标内容。
/// 渲染物品图标，可选显示数量、耐久条。
///
/// @author cooobird
/// @since 1.2.0
public record ItemContent(
    @Nullable ItemStackTemplate template,
    int count,
    int size,
    boolean showCount,
    boolean showDurability
) implements BindableContent {
    public ItemContent {
        if (template != null && template.count() != 1) template = template.withCount(1);
        size = ContentBounds.dimension(size);
    }

    public ItemContent(ItemStack stack, int size, boolean showCount, boolean showDurability) {
        this(stack.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(stack),
            stack.getCount(), size, showCount, showDurability);
    }

    public ItemContent(Item item, int count, int size, boolean showCount, boolean showDurability) {
        this(item == Items.AIR ? null : new ItemStackTemplate(item), count, size, showCount, showDurability);
    }

    public Item item() {
        return template == null ? Items.AIR : template.item().value();
    }

    // 仅在布局准备时创建。模型使用合法堆叠数，角标保留配置的展示数量。
    public ItemStack stack() {
        if (template == null || count <= 0) return ItemStack.EMPTY;
        ItemStack stack = template.create();
        if (!stack.isEmpty() && count > 1) stack.setCount(Math.min(count, stack.getMaxStackSize()));
        return stack;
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
        return new ItemContent(template, count, values.pixels("size", size, 1),
            values.flag("showCount", showCount), values.flag("showDurability", showDurability));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        ItemStack frozenStack = stack();
        String frozenCount = showCount && count > 1
            ? String.valueOf(count)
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
                if (alpha < 1) {
                    TooltipModelRenderer.item(renderContext.graphics(), frozenStack, x, y, drawSize, drawSize, 0, false, alpha);
                } else if (drawSize == 16) {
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
                    frozenBarColor, Math.round(alpha * 255) << 24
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
        int barColor, int opacity
    ) {
        if (count == null && !barVisible) return;
        float scale = drawSize / 16.0f;
        context.pose().pushMatrix();
        try {
            context.pose().translate(x, y);
            context.pose().scale(scale, scale);
            if (barVisible) {
                context.fill(2, 13, 15, 15, opacity);
                context.fill(2, 13, 2 + barWidth, 14, opacity | (barColor & 0xFFFFFF));
            }
            if (count != null) {
                context.graphics().text(context.font(), count, countX, 9, opacity | 0xFFFFFF, true);
            }
        } finally {
            context.pose().popMatrix();
        }
    }
}
