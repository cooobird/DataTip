package com.cooobird.datatip.client;

import com.cooobird.datatip.Datatip;
import com.cooobird.datatip.api.component.ScrollHintTooltipComponent;
import com.cooobird.datatip.api.component.TipContentTooltipComponent;
import com.cooobird.datatip.event.TipRenderEventHandler;
import com.cooobird.datatip.event.TooltipThemeHandler;
import com.cooobird.datatip.internal.loader.TipContentLoader;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Datatip.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DatatipClient {
    private static final TipContentLoader CONTENT_LOADER = new TipContentLoader();

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        DatatipKeyMappings.register(event);
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        TooltipThemeHandler.registerComponents(event);
        event.register(TipContentTooltipComponent.class, tip -> tip);
        event.register(ScrollHintTooltipComponent.class, hint -> hint);
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        MinecraftForge.EVENT_BUS.addListener(DatatipClientCommands::register);
        new TooltipThemeHandler(CONTENT_LOADER.ruleLoader()).register(MinecraftForge.EVENT_BUS);
        event.registerReloadListener(CONTENT_LOADER.themeLoader());
        event.registerReloadListener(CONTENT_LOADER);
        event.registerReloadListener(CONTENT_LOADER.ruleLoader());
        // 即使 JSON 未变化，字体或语言重载也需要使旧会话失效。
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            TooltipSessionRuntime.resourcesReloaded();
            TipRenderEventHandler.setContentSource(CONTENT_LOADER);
        });
    }
}
