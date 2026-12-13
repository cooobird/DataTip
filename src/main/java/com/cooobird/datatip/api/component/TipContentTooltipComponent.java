package com.cooobird.datatip.api.component;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipLayoutContext;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.content.TipAnimationTraversal;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipMath;
import com.cooobird.datatip.api.layout.TipMeasureSpec;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.render.RenderCommandPipeline;
import com.cooobird.datatip.api.session.*;
import com.cooobird.datatip.client.TooltipSessionRuntime;
import com.cooobird.datatip.config.DatatipConfig;
import com.cooobird.datatip.internal.condition.TipConditionTraversal;
import com.cooobird.datatip.internal.render.PreparedPlanRenderer;
import com.cooobird.datatip.internal.render.VisiblePlanCache;
import com.cooobird.datatip.internal.variable.VariablePipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/// 将 DataTip 内容接入原版 TooltipComponent 调用链。
///
/// 原版会在一次绘制中多次查询宽高，因此本组件缓存同一个 PreparedLayout，
/// 文字阶段和图片阶段只消费快照，不再重新测量内容。
public final class TipContentTooltipComponent
    implements TooltipComponent, ClientTooltipComponent {
    private final TipContent content;
    private final ItemStack itemStack;
    @Nullable
    private final TooltipHit hit;
    @Nullable
    private final TooltipViewportBudget viewportBudget;
    private final Object scrollKey;

    @Nullable
    private LayoutSnapshot cachedLayout;
    @Nullable
    private Font cachedFont;
    @Nullable
    private ItemStack cachedStack;
    @Nullable
    private TipMeasureSpec cachedSpec;
    private long cachedLayoutGeneration = -1;
    private @Nullable HoverStart localStart;
    private final VisiblePlanCache visiblePlans = new VisiblePlanCache();
    private long cachedAnimationLayoutId = -1;
    private boolean cachedAnimated;
    private boolean conditionScanComplete;
    private boolean hasNodeConditions;
    private int cachedConditionTick = Integer.MIN_VALUE;
    private long currentConditionFingerprint;
    private long cachedLayoutConditionFingerprint = Long.MIN_VALUE;

    public TipContentTooltipComponent(TipContent content, @Nullable ItemStack itemStack) {
        this(content, itemStack, null, null, content);
    }

    public TipContentTooltipComponent(TipContent content, @Nullable ItemStack itemStack, @Nullable TooltipHit hit) {
        this(content, itemStack, hit, null, content);
    }

    public TipContentTooltipComponent(
        TipContent content,
        @Nullable ItemStack itemStack,
        @Nullable TooltipHit hit,
        @Nullable TooltipViewportBudget viewportBudget
    ) {
        this(content, itemStack, hit, viewportBudget, content);
    }

    public TipContentTooltipComponent(
        TipContent content,
        @Nullable ItemStack itemStack,
        @Nullable TooltipHit hit,
        @Nullable TooltipViewportBudget viewportBudget,
        Object scrollKey
    ) {
        this.content = content;
        this.itemStack = itemStack != null ? itemStack : ItemStack.EMPTY;
        this.hit = hit;
        this.viewportBudget = viewportBudget;
        this.scrollKey = scrollKey;
        if (viewportBudget != null) viewportBudget.register(this);
    }

    public TipContent content() {
        return content;
    }

    public ItemStack itemStack() {
        return itemStack;
    }

    @Nullable
    public TooltipViewportBudget viewportBudget() {
        return viewportBudget;
    }

    @Override
    public int getHeight() {
        if (isExpired()) return 0;
        Minecraft minecraft = Minecraft.getInstance();
        PreparedLayout prepared = layout(minecraft.font);
        return viewportHeight(prepared);
    }

    @Override
    public int getWidth(Font font) {
        if (isExpired()) return 0;
        return toMinecraftDimension(layout(font).allocatedBounds().width());
    }

    @Override
    public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource bufferSource) {
        // Prepared 文字与图片命令统一在图片阶段执行，才能共享滚动和裁剪。
        if (isExpired()) return;
        layout(font);
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        if (isExpired()) return;
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack renderStack = normalizedStack();
        PreparedLayout prepared = layout(font);
        int tick = minecraft.gui.getGuiTicks();
        float partial = minecraft.getTimer().getGameTimeDeltaPartialTick(true);
        TipRenderContext context = new TipRenderContext(graphics, font, tick, partial, renderStack, hoverSeconds(tick, partial));

        Runnable render = () -> {
            int contentHeight = toMinecraftDimension(prepared.allocatedBounds().height());
            int viewportHeight = viewportHeight(prepared);
            if (viewportHeight <= 0) return;
            if (isAnimated(prepared)) {
                TipAnimationTraversal.tick(content, context.tickCount(), renderStack);
            }
            int scrollOffset = 0;
            int maximum = 0;
            if (hit != null) {
                TooltipScrollState scroll = TooltipSessionRuntime.updateViewport(
                    hit,
                    scrollKey,
                    contentHeight,
                    viewportHeight
                );
                scrollOffset = scroll.displayedOffset();
                maximum = scroll.maximum();
            }
            int contentWidth = toMinecraftDimension(prepared.allocatedBounds().width());
            int shiftedY = saturatedCoordinate(y, -(long) scrollOffset);
            RenderCommandPipeline visiblePlan = visiblePlans.get(prepared, scrollOffset, contentWidth, viewportHeight);
            PreparedPlanRenderer.renderPlan(
                visiblePlan,
                context,
                x,
                shiftedY,
                x,
                y,
                contentWidth,
                viewportHeight,
                1.0f
            );
            if (maximum > 0 && viewportHeight > 1) {
                int thumb = Math.clamp((long) viewportHeight * viewportHeight / contentHeight,
                    Math.min(4, viewportHeight - 1), viewportHeight - 1);
                int top = saturatedCoordinate(y, (long) scrollOffset * (viewportHeight - thumb) / maximum);
                int left = saturatedCoordinate(x, (long) contentWidth + 1);
                graphics.fill(left, top, left + 1, top + thumb, 0xA0FFFFFF);
            }
        };
        if (hit != null) {
            TooltipSessionContext.run(hit.session(), render);
        } else {
            render.run();
        }
    }

    private record HoverStart(int tick, float partial) {
    }

    private double hoverSeconds(int tick, float partial) {
        HoverStart start = hit == null ? localStart
            : hit.session().cached(TooltipInvalidation.ANIMATION, HoverStart.class, HoverStart.class);
        if (start == null) {
            start = new HoverStart(tick, partial);
            if (hit == null) localStart = start;
            else hit.session().cache(TooltipInvalidation.ANIMATION, HoverStart.class, start);
        }
        return Math.max(0, (Integer.toUnsignedLong(tick - start.tick()) + (double) partial - start.partial()) / 20.0);
    }

    private PreparedLayout layout(Font font) {
        ItemStack stack = normalizedStack();
        TipMeasureSpec spec = measureSpec();
        int tick = Minecraft.getInstance().gui.getGuiTicks();
        long layoutGeneration = hit != null
            ? hit.session().generation(TooltipInvalidation.LAYOUT)
            : 0;
        boolean stackChanged = cachedStack == null || !sameStack(cachedStack, stack);
        if (stackChanged || cachedLayoutGeneration != layoutGeneration) {
            conditionScanComplete = false;
            cachedConditionTick = Integer.MIN_VALUE;
        }
        long conditionFingerprint = conditionFingerprint(stack);
        if (cachedLayout == null
            || cachedLayout.expired(tick)
            || cachedLayoutGeneration != layoutGeneration
            || cachedFont != font
            || !spec.equals(cachedSpec)
            || cachedLayoutConditionFingerprint != conditionFingerprint
            || stackChanged) {
            TipLayoutContext layoutContext = TipLayoutContext.bounded(font, stack, spec.preferredWidthLimit());
            cachedLayout = prepareLayout(font, spec, layoutContext, conditionFingerprint, tick);
            cachedFont = font;
            cachedStack = stack.copy();
            cachedSpec = spec;
            cachedLayoutGeneration = layoutGeneration;
            cachedLayoutConditionFingerprint = conditionFingerprint;
        }
        return cachedLayout.layout();
    }

    private long conditionFingerprint(ItemStack stack) {
        if (conditionScanComplete && !hasNodeConditions) return 0L;
        int tick = Minecraft.getInstance().gui.getGuiTicks();
        if (conditionScanComplete && cachedConditionTick == tick) {
            return currentConditionFingerprint;
        }
        TipConditionTraversal.State state = hit != null
            ? TooltipSessionContext.call(hit.session(), () -> TipConditionTraversal.evaluate(content, stack))
            : TipConditionTraversal.evaluate(content, stack);
        conditionScanComplete = true;
        hasNodeConditions = state.hasConditions();
        cachedConditionTick = tick;
        currentConditionFingerprint = state.fingerprint();
        return currentConditionFingerprint;
    }

    private TipMeasureSpec measureSpec() {
        Minecraft minecraft = Minecraft.getInstance();
        long hardWidth = viewportBudget != null
            ? viewportBudget.availableWidth()
            : Math.max(
            1,
            minecraft.getWindow().getGuiScaledWidth()
                - TooltipViewportBudget.BACKGROUND_HORIZONTAL_EXPANSION
        );
        // 宽度按原版可用空间布局；高度保持自然尺寸，最后由共享视口负责滚动。
        long hardHeight = Integer.MAX_VALUE;
        int configuredWidth = DatatipConfig.MAX_WIDTH.get();
        long softWidth = configuredWidth > 0 ? configuredWidth : 0;
        return new TipMeasureSpec(softWidth, hardWidth, hardHeight);
    }

    private ItemStack normalizedStack() {
        return hit != null ? hit.stackSnapshot() : itemStack;
    }

    private static int toMinecraftDimension(long dimension) {
        return Math.clamp(dimension, 0, Integer.MAX_VALUE);
    }

    private static int saturatedCoordinate(int origin, long offset) {
        long value = TipMath.add(origin, offset);
        return Math.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    private int viewportHeight(PreparedLayout prepared) {
        if (viewportBudget != null) {
            Font font = cachedFont != null
                ? cachedFont
                : Minecraft.getInstance().font;
            return viewportBudget.heightFor(this, font);
        }
        int contentHeight = toMinecraftDimension(prepared.allocatedBounds().height());
        TipMeasureSpec spec = cachedSpec != null ? cachedSpec : measureSpec();
        int hardHeight = toMinecraftDimension(spec.hardMaxHeight());
        return Math.clamp(contentHeight, 0, Math.max(1, hardHeight));
    }

    int intrinsicHeight(Font font) {
        if (isExpired()) return 0;
        return toMinecraftDimension(layout(font).allocatedBounds().height());
    }

    int intrinsicWidth(Font font) {
        if (isExpired()) return 0;
        return toMinecraftDimension(layout(font).allocatedBounds().width());
    }

    /// 其他 Tooltip 模组可能缓存组件并在悬停结束后再次查询或绘制。
    /// 旧组件不能继续使用已释放的会话缓存和渲染资源。
    boolean isExpired() {
        return hit != null && hit.session().isClosed();
    }

    private boolean isAnimated(PreparedLayout prepared) {
        if (cachedAnimationLayoutId != prepared.layoutId()) {
            cachedAnimated = TipAnimationTraversal.isAnimated(content, normalizedStack());
            cachedAnimationLayoutId = prepared.layoutId();
        }
        return cachedAnimated;
    }

    private static boolean sameStack(ItemStack first, ItemStack second) {
        return first.getCount() == second.getCount()
            && ItemStack.isSameItemSameComponents(first, second);
    }

    private LayoutSnapshot prepareLayout(Font font, TipMeasureSpec spec, TipLayoutContext context,
                                         long conditions, int tick) {
        if (hit == null) return snapshot(font, spec, context, conditions, tick);
        LayoutSlot slot = new LayoutSlot(scrollKey);
        return TooltipSessionContext.call(hit.session(), () -> {
            LayoutSnapshot cached = hit.session().cached(TooltipInvalidation.LAYOUT, slot, LayoutSnapshot.class);
            if (cached != null && cached.content == content && cached.font == font && cached.spec.equals(spec)
                && hit.itemFingerprint().equals(cached.item) && cached.conditions == conditions && !cached.expired(tick))
                return cached;
            LayoutSnapshot created = snapshot(font, spec, context, conditions, tick);
            hit.session().cache(TooltipInvalidation.LAYOUT, slot, created);
            return created;
        });
    }

    private LayoutSnapshot snapshot(Font font, TipMeasureSpec spec, TipLayoutContext context, long conditions, int tick) {
        var result = VariablePipeline.evaluate(() -> new TipPrepareContext(context, spec).prepareRoot(content));
        return new LayoutSnapshot(content, font, spec, hit == null ? null : hit.itemFingerprint(),
            conditions, result.value(), result.dynamic(), tick);
    }

    private record LayoutSlot(Object key) {
        @Override
        public boolean equals(Object other) {
            return other instanceof LayoutSlot(Object key1) && key1 == key;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(key);
        }
    }

    private record LayoutSnapshot(TipContent content, Font font, TipMeasureSpec spec,
                                  @Nullable ItemStackFingerprint item,
                                  long conditions, PreparedLayout layout, boolean dynamic, int tick) {
        boolean expired(int currentTick) {
            return dynamic && tick != currentTick;
        }
    }
}
