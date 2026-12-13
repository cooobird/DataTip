package com.cooobird.datatip.client;

import com.cooobird.datatip.api.TipContentRegistry;
import com.cooobird.datatip.api.TipRuntimeContentRegistry;
import com.cooobird.datatip.api.condition.ComponentReaderRegistry;
import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.session.*;
import com.cooobird.datatip.config.DatatipConfig;
import com.cooobird.datatip.internal.variable.VariableRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.concurrent.atomic.AtomicLong;

/// 客户端当前悬停会话及其帧、世界和资源生命周期。
@EventBusSubscriber(value = Dist.CLIENT)
public final class TooltipSessionRuntime {
    private static final Object NO_WORLD = new Object();
    private static final TooltipSessionManager SESSIONS = new TooltipSessionManager();
    private static final AtomicLong RESOURCE_REVISION = new AtomicLong();
    private static final AtomicLong TAG_REVISION = new AtomicLong();
    private static final AtomicLong LANGUAGE_REVISION = new AtomicLong();
    private static final AtomicLong FONT_REVISION = new AtomicLong();
    private static volatile TooltipHit activeHit;
    private static final SequencedSet<TooltipScrollState> ACTIVE_SCROLL_STATES = new LinkedHashSet<>();

    private TooltipSessionRuntime() {
    }

    public static TooltipHit acquire(ItemStack hoverStack, ItemStack effectiveStack, boolean shiftDown) {
        Minecraft minecraft = Minecraft.getInstance();
        Object screenOwner = minecraft.screen != null ? minecraft.screen : minecraft.gui;
        Object hoverTarget = hoverStack;
        if (minecraft.screen instanceof AbstractContainerScreen<?> container
            && container.hoveredSlot != null) {
            hoverTarget = container.hoveredSlot;
        }
        HoverIdentity identity = new HoverIdentity(screenOwner, hoverTarget);
        TooltipHit hit = SESSIONS.acquireHit(
            identity,
            effectiveStack,
            fingerprint -> dependencies(minecraft, fingerprint, shiftDown)
        );
        return hit;
    }

    public static void activate(TooltipHit hit) {
        if (hit != null && !hit.session().isClosed()) {
            if (activeHit != null && activeHit.session() != hit.session()) ACTIVE_SCROLL_STATES.clear();
            activeHit = hit;
        }
    }

    public static TooltipScrollState updateViewport(
        TooltipHit hit,
        Object scrollKey,
        int contentHeight,
        int viewportHeight
    ) {
        TooltipScrollState state = hit.session().scrollState(scrollKey);
        state.update(contentHeight, viewportHeight);
        if (state.scrollable() && activeHit != null && activeHit.session() == hit.session()) {
            ACTIVE_SCROLL_STATES.add(state);
        }
        return state;
    }

    public static void resourcesReloaded() {
        RESOURCE_REVISION.incrementAndGet();
        LANGUAGE_REVISION.incrementAndGet();
        FONT_REVISION.incrementAndGet();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFramePre(RenderFrameEvent.Pre event) {
        activeHit = null;
        ACTIVE_SCROLL_STATES.clear();
        SESSIONS.beginFrame();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFramePost(RenderFrameEvent.Post event) {
        SESSIONS.endFrame();
        TooltipHit hit = activeHit;
        if (hit != null
            && (hit.session().isClosed()
            || SESSIONS.active() != hit.session())) {
            activeHit = null;
        }
    }

    @SubscribeEvent
    public static void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (!DatatipKeyMappings.isScrollTooltipDown()) return;
        TooltipHit hit = activeHit;
        if (hit == null || hit.session().isClosed()) return;
        double delta = event.getScrollDeltaY();
        var states = delta > 0 ? ACTIVE_SCROLL_STATES.reversed() : ACTIVE_SCROLL_STATES;
        for (TooltipScrollState state : states) {
            if (state.scrollBy(delta)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        TAG_REVISION.incrementAndGet();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        activeHit = null;
        SESSIONS.onWorldChanged();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            activeHit = null;
            SESSIONS.onWorldChanged();
        }
    }

    @SubscribeEvent
    public static void onShutdown(GameShuttingDownEvent event) {
        activeHit = null;
        SESSIONS.close();
    }

    private static TooltipDependencies dependencies(
        Minecraft minecraft,
        ItemStackFingerprint fingerprint,
        boolean shiftDown
    ) {
        int guiScale = Math.max(1, (int) Math.round(minecraft.getWindow().getGuiScale()));
        Object world = minecraft.level != null ? minecraft.level : NO_WORLD;
        return new TooltipDependencies(
            RESOURCE_REVISION.get(),
            TAG_REVISION.get(),
            TipRuntimeContentRegistry.getRevision(),
            TipContentRegistry.getRevision(),
            VariableRegistry.getRevision(),
            ConditionChecker.getRevision(),
            ComponentReaderRegistry.getRevision(),
            fingerprint,
            minecraft.getLanguageManager().getSelected(),
            LANGUAGE_REVISION.get(),
            minecraft.font,
            FONT_REVISION.get(),
            guiScale,
            minecraft.getWindow().getGuiScaledWidth(),
            minecraft.getWindow().getGuiScaledHeight(),
            new TooltipConfigSnapshot(
                DatatipConfig.defaultColor(),
                DatatipConfig.DEFAULT_LINE_HEIGHT.get(),
                DatatipConfig.MAX_WIDTH.get(),
                DatatipConfig.shiftHintColor(),
                DatatipConfig.scrollHintColor()
            ),
            shiftDown,
            world
        );
    }
}
