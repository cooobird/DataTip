package com.cooobird.datatip.api.node;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipLayoutContext;
import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.content.TipAnimationTraversal;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.event.TipRenderEventHandler;
import com.cooobird.datatip.internal.layout.TipModifierLayout;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/// 统一承载内容定义和通用修饰符的节点。
public record TipNode(TipContent inner, TipModifiers modifiers, Map<String, String> bindings) implements TipContent {
    private static final Set<String> COMMON = Set.of("visible", "offsetX", "offsetY", "offsetZ", "scale", "scaleX",
        "scaleY", "rotation", "opacity", "pivotX", "pivotY", "margin", "marginTop", "marginRight", "marginBottom", "marginLeft");

    public TipNode(TipContent inner, TipModifiers modifiers) {
        this(inner, modifiers, Map.of());
    }

    public TipNode {
        bindings = Map.copyOf(bindings);
        if (!bindings.isEmpty()) {
            Set<String> local = inner instanceof BindableContent component ? component.bindingKeys() : Set.of();
            for (var entry : bindings.entrySet()) {
                String key = entry.getKey();
                if (entry.getValue().isBlank() || (!COMMON.contains(key) && !local.contains(key))) {
                    throw new IllegalArgumentException("Invalid binding '" + key + "' for " + inner.getClass().getSimpleName());
                }
            }
        }
    }

    public boolean visible(ItemStack stack) {
        if (!bindings.containsKey("visible")) return visible();
        return new BindingValues(bindings, stack).flag("visible", visible());
    }

    /// 只在布局准备时求值，父容器和绘制命令共用同一份结果。
    public TipNode resolve(TipPrepareContext context) {
        if (bindings.isEmpty()) return this;
        var values = new BindingValues(bindings, context.requireLayoutContext().itemStack());
        var keys = bindings.keySet();
        TipModifiers resolved = Collections.disjoint(keys, COMMON) ? modifiers : resolveModifiers(values);
        if (resolved.visible() && inner instanceof BindableContent component
            && !Collections.disjoint(keys, component.bindingKeys())) {
            return new TipNode(component.bind(values), resolved);
        }
        return new TipNode(inner, resolved);
    }

    private TipModifiers resolveModifiers(BindingValues values) {
        var m = modifiers;
        var margin = m.margins();
        double common = values.number("margin", Double.NaN);
        if (Double.isFinite(common)) {
            long pixels = Math.round(common);
            margin = new TipModifiers.Margins(pixels, pixels, pixels, pixels);
        }
        var margins = new TipModifiers.Margins(values.offset("marginTop", margin.top()),
            values.offset("marginRight", margin.right()), values.offset("marginBottom", margin.bottom()),
            values.offset("marginLeft", margin.left()));
        double scale = values.positive("scale", 0);
        return new TipModifiers(m.shift(), m.conditions(), values.offset("offsetX", m.offsetX()),
            values.offset("offsetY", m.offsetY()), values.offset("offsetZ", m.offsetZ()), m.selfAlignX(), m.selfAlignY(),
            margins, m.sizeConstraints(), values.positive("scaleX", scale > 0 ? scale : m.scaleX()),
            values.positive("scaleY", scale > 0 ? scale : m.scaleY()), values.number("rotation", m.rotation()),
            Mth.clamp(values.number("pivotX", m.pivotX()), 0, 1), Mth.clamp(values.number("pivotY", m.pivotY()), 0, 1),
            Mth.clamp(values.number("opacity", m.opacity()), 0, 1), values.flag("visible", m.visible()), m.overflow(), m.animation());
    }

    /// 规范化内容节点，避免无意义的重复包装。
    public static TipNode wrap(TipContent content, TipModifiers modifiers) {
        if (content instanceof TipNode node && modifiers.equals(TipModifiers.DEFAULT)) {
            return node;
        }
        return new TipNode(content, modifiers);
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        if (!bindings.isEmpty()) return resolve(context).prepare(context);
        if (isHidden(context)) {
            return TipModifierLayout.empty();
        }
        return TipModifierLayout.apply(
            inner.prepare(TipModifierLayout.childContext(context, modifiers)),
            modifiers
        );
    }

    public boolean isHidden(TipPrepareContext context) {
        return !modifiers.visible()
            || isShiftHidden()
            || !passesConditions(context);
    }

    private boolean isShiftHidden() {
        return modifiers.shift() && !TipRenderEventHandler.isShowTipDown();
    }

    private boolean passesConditions(TipPrepareContext context) {
        if (modifiers.conditions().isEmpty()) {
            return true;
        }
        TipLayoutContext layoutContext = context.layoutContext();
        if (layoutContext == null) {
            return false;
        }
        return ConditionChecker.checkAll(modifiers.conditions(), layoutContext.itemStack());
    }

    @Override
    public boolean isShiftCollapsed() {
        return isShiftHidden() || inner.isShiftCollapsed();
    }

    @Override
    public boolean hasContent() {
        return inner.hasContent();
    }

    @Override
    public boolean isAnimated() {
        return TipAnimationTraversal.isAnimated(this);
    }

    @Override
    public void tick(int tickCount) {
        TipAnimationTraversal.tick(this, tickCount);
    }
}
