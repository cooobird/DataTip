package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.*;
import com.cooobird.datatip.api.render.*;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import com.cooobird.datatip.internal.layout.TipModifierLayout;
import com.cooobird.datatip.internal.render.AnimationClock;
import com.cooobird.datatip.internal.render.CarouselTimeline;
import com.cooobird.datatip.internal.render.PreparedPlanRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/// 轮播容器内容。
/// 自动切换显示子内容。
///
/// @author cooobird
/// @since 1.2.0
public class CarouselContent implements LayoutContainer {
    private final List<TipContent> frames;
    private final CarouselTimeline timeline;
    private final TransitionType transition;
    private final AnimationClock clock = new AnimationClock();

    public enum TransitionType {NONE, FADE, SLIDE}

    public CarouselContent(List<TipContent> frames, int intervalSeconds, TransitionType transition) {
        this.frames = List.copyOf(frames);
        timeline = new CarouselTimeline(intervalSeconds);
        this.transition = transition != null ? transition : TransitionType.FADE;
    }

    public TransitionType getTransition() {
        return transition;
    }

    /// 获取轮播间隔
    public int getIntervalSeconds() {
        return timeline.intervalSeconds();
    }

    @Override
    public List<TipContent> children() {
        return frames;
    }

    @Override
    public boolean hasOwnAnimation() {
        return visibleFrames().size() > 1;
    }

    @Override
    public void visitTickTargets(int tickCount, ItemStack stack, Consumer<TipContent> visitor) {
        List<TipContent> visible = visibleFrames();
        if (visible.isEmpty()) return;
        var position = timeline.position(clock.elapsed(tickCount), 0, visible.size());
        int currentIndex = position.current();
        int nextIndex = position.next();
        float progress = position.progress();
        boolean sliding = transition == TransitionType.SLIDE && progress > 0;
        boolean faded = transition == TransitionType.FADE && progress >= 0.5f;
        visitor.accept(visible.get(faded ? nextIndex : currentIndex));
        if (sliding && nextIndex != currentIndex) visitor.accept(visible.get(nextIndex));
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        TooltipSession session = TooltipSessionContext.current();
        if (session != null) {
            var visible = new VisibleFrames(children.stream().map(ChildLayout::content).toList());
            session.cache(TooltipInvalidation.LAYOUT, this, visible);
        }
        List<PreparedLayout> preparedFrames = new ArrayList<>(children.size());
        for (ChildLayout child : children) preparedFrames.add(child.layout());
        if (preparedFrames.isEmpty()) return TipModifierLayout.empty();
        if (preparedFrames.size() == 1) return preparedFrames.get(0);

        long naturalWidth = 0;
        long naturalHeight = 0;
        long preferredWidth = 0;
        long preferredHeight = 0;
        long allocatedWidth = 0;
        long allocatedHeight = 0;
        for (PreparedLayout prepared : preparedFrames) {
            naturalWidth = Math.max(naturalWidth, prepared.naturalBounds().width());
            naturalHeight = Math.max(naturalHeight, prepared.naturalBounds().height());
            preferredWidth = Math.max(preferredWidth, prepared.preferredSize().width());
            preferredHeight = Math.max(preferredHeight, prepared.preferredSize().height());
            allocatedWidth = Math.max(allocatedWidth, prepared.allocatedBounds().width());
            allocatedHeight = Math.max(allocatedHeight, prepared.allocatedBounds().height());
        }
        int pageHeight = 12;
        ArrayList<String> pageTexts = new ArrayList<>(preparedFrames.size());
        ArrayList<Integer> pageWidths = new ArrayList<>(preparedFrames.size());
        var font = context.requireLayoutContext().font();
        for (int index = 0; index < preparedFrames.size(); index++) {
            String pageText = (index + 1) + " / " + preparedFrames.size();
            int pageWidth = font.width(pageText);
            pageTexts.add(pageText);
            pageWidths.add(pageWidth);
            naturalWidth = Math.max(naturalWidth, pageWidth);
            preferredWidth = Math.max(preferredWidth, pageWidth);
            allocatedWidth = Math.max(allocatedWidth, pageWidth);
        }

        for (int index = 0; index < preparedFrames.size(); index++) {
            PreparedLayout frame = preparedFrames.get(index);
            if (!frame.fillsWidth()) continue;
            frame = frame.allocateWidth(allocatedWidth);
            preparedFrames.set(index, frame);
            naturalHeight = Math.max(naturalHeight, frame.naturalBounds().height());
            preferredHeight = Math.max(preferredHeight, frame.preferredSize().height());
            allocatedHeight = Math.max(allocatedHeight, frame.allocatedBounds().height());
        }
        naturalHeight = TipMath.add(naturalHeight, pageHeight);
        preferredHeight = TipMath.add(preferredHeight, pageHeight);
        allocatedHeight = TipMath.add(allocatedHeight, pageHeight);
        long frozenWidth = allocatedWidth;
        long frozenFrameHeight = Math.max(0, allocatedHeight - pageHeight);
        List<PreparedLayout> frozenFrames = List.copyOf(preparedFrames);
        List<String> frozenPageTexts = List.copyOf(pageTexts);
        List<Integer> frozenPageWidths = List.copyOf(pageWidths);
        PreparedFrameViewportCache viewportCache = new PreparedFrameViewportCache();

        TipRect bounds = new TipRect(0, 0, allocatedWidth, allocatedHeight);
        RenderCommand command = RenderCommand.positioned(
            RenderPhase.OVERLAY,
            0,
            0,
            bounds,
            null,
            new OverlayCommandPayload(
                "carousel",
                new PreparedViewportDraw() {
                    @Override
                    public void render(
                        TipRenderContext renderContext,
                        int x,
                        int y,
                        float alpha,
                        int viewportX,
                        int viewportY,
                        int viewportWidth,
                        int viewportHeight
                    ) {
                        renderPrepared(
                            renderContext,
                            x,
                            y,
                            toDimension(frozenWidth),
                            toDimension(frozenFrameHeight),
                            alpha,
                            viewportX,
                            viewportY,
                            viewportWidth,
                            viewportHeight,
                            frozenFrames,
                            frozenPageTexts,
                            frozenPageWidths,
                            viewportCache
                        );
                    }
                }
            )
        );
        return PreparedLayout.create(
            new TipRect(0, 0, naturalWidth, naturalHeight),
            new TipSize(preferredWidth, preferredHeight),
            bounds,
            bounds,
            null,
            OverflowPolicy.WRAP,
            new RenderCommandPipeline(RenderCommandGroup.root(List.of(command)))
        );
    }

    private void renderPrepared(
        TipRenderContext context,
        int x,
        int y,
        int width,
        int frameHeight,
        float alpha,
        int viewportX,
        int viewportY,
        int viewportWidth,
        int viewportHeight,
        List<PreparedLayout> preparedFrames,
        List<String> pageTexts,
        List<Integer> pageWidths,
        PreparedFrameViewportCache viewportCache
    ) {
        if (preparedFrames.isEmpty() || alpha <= 0.0f) return;
        int clipLeft = Math.max(x, viewportX);
        int clipTop = Math.max(y, viewportY);
        int clipRight = Math.min(coordinate(x, width), coordinate(viewportX, viewportWidth));
        int clipBottom = Math.min(coordinate(y, frameHeight), coordinate(viewportY, viewportHeight));
        if (clipRight <= clipLeft || clipBottom <= clipTop) return;

        var position = timeline.position(clock.elapsed(context.tickCount()), context.partialTick(), preparedFrames.size());
        int currentIndex = position.current();
        int nextIndex = position.next();
        float transitionProgress = position.progress();
        int displayedIndex = currentIndex;

        if (preparedFrames.size() == 1
            || transition == TransitionType.NONE
            || transitionProgress <= 0.0f) {
            renderPreparedFrame(
                preparedFrames.get(currentIndex),
                context,
                x,
                y,
                clipLeft,
                clipTop,
                clipRight - clipLeft,
                clipBottom - clipTop,
                alpha,
                viewportCache
            );
        } else if (transition == TransitionType.FADE) {
            if (transitionProgress < 0.5f) {
                renderPreparedFrame(
                    preparedFrames.get(currentIndex),
                    context,
                    x,
                    y,
                    clipLeft,
                    clipTop,
                    clipRight - clipLeft,
                    clipBottom - clipTop,
                    alpha * (1.0f - transitionProgress * 2.0f),
                    viewportCache
                );
            } else {
                renderPreparedFrame(
                    preparedFrames.get(nextIndex),
                    context,
                    x,
                    y,
                    clipLeft,
                    clipTop,
                    clipRight - clipLeft,
                    clipBottom - clipTop,
                    alpha * ((transitionProgress - 0.5f) * 2.0f),
                    viewportCache
                );
                displayedIndex = nextIndex;
            }
        } else {
            long offset = Math.round((double) width * transitionProgress);
            renderPreparedFrame(
                preparedFrames.get(currentIndex),
                context,
                coordinate(x, -offset),
                y,
                clipLeft,
                clipTop,
                clipRight - clipLeft,
                clipBottom - clipTop,
                alpha,
                viewportCache
            );
            renderPreparedFrame(
                preparedFrames.get(nextIndex),
                context,
                coordinate(x, (long) width - offset),
                y,
                clipLeft,
                clipTop,
                clipRight - clipLeft,
                clipBottom - clipTop,
                alpha,
                viewportCache
            );
            if (transitionProgress >= 0.5f) displayedIndex = nextIndex;
        }

        if (!pageTexts.isEmpty()) {
            String pageText = pageTexts.get(displayedIndex);
            int pageWidth = pageWidths.get(displayedIndex);
            context.graphics().drawString(
                context.font(),
                pageText,
                coordinate(x, ((long) width - pageWidth) / 2),
                coordinate(y, frameHeight),
                TipRenderContext.applyAlpha(0x888888, alpha),
                true
            );
        }
    }

    private static void renderPreparedFrame(
        PreparedLayout frame,
        TipRenderContext context,
        int originX,
        int originY,
        int viewportX,
        int viewportY,
        int viewportWidth,
        int viewportHeight,
        float alpha,
        PreparedFrameViewportCache viewportCache
    ) {
        TipRect localViewport = new TipRect(
            0,
            (long) viewportY - originY,
            frame.allocatedBounds().width(),
            viewportHeight
        );
        TipRect actualViewport = new TipRect(
            (long) viewportX - originX,
            (long) viewportY - originY,
            viewportWidth,
            viewportHeight
        );
        RenderCommandPipeline visiblePlan = viewportCache.planFor(frame, localViewport, actualViewport);
        PreparedPlanRenderer.renderPlan(
            visiblePlan,
            context,
            originX,
            originY,
            viewportX,
            viewportY,
            viewportWidth,
            viewportHeight,
            Mth.clamp(alpha, 0.0f, 1.0f)
        );
    }

    private static int toDimension(long value) {
        return TipMath.clamp(value, 0, Integer.MAX_VALUE);
    }

    private static int coordinate(int origin, long offset) {
        long value = TipMath.add(origin, offset);
        return TipMath.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    private record VisibleFrames(List<TipContent> frames) {
    }

    List<TipContent> visibleFrames() {
        TooltipSession session = TooltipSessionContext.current();
        if (session != null) {
            VisibleFrames measured = session.cached(TooltipInvalidation.LAYOUT, this, VisibleFrames.class);
            if (measured != null) return measured.frames();
        }
        return frames.stream().filter(frame -> frame.visible() && frame.hasContent() && !frame.isShiftCollapsed()).toList();
    }

    static final class PreparedFrameViewportCache {
        private final Map<PreparedLayout, CachedFramePlan> plans = new IdentityHashMap<>();

        RenderCommandPipeline planFor(PreparedLayout frame, TipRect verticalViewport, TipRect actualViewport) {
            CachedFramePlan cached = plans.get(frame);
            RenderCommandPipeline verticalPlan;
            if (cached != null
                && cached.viewport().equals(verticalViewport)) {
                verticalPlan = cached.plan();
            } else {
                verticalPlan = frame.renderPlan().visibleWithin(verticalViewport);
                plans.put(frame, new CachedFramePlan(verticalViewport, verticalPlan));
            }
            return verticalViewport.equals(actualViewport)
                ? verticalPlan
                : verticalPlan.visibleWithin(actualViewport);
        }
    }

    private record CachedFramePlan(TipRect viewport, RenderCommandPipeline plan) {
    }
}
