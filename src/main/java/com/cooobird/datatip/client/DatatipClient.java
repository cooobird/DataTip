package com.cooobird.datatip.client;

import com.cooobird.datatip.Datatip;
import com.cooobird.datatip.api.component.ScrollHintTooltipComponent;
import com.cooobird.datatip.api.component.TipContentTooltipComponent;
import com.cooobird.datatip.event.TipRenderEventHandler;
import com.cooobird.datatip.event.TooltipThemeHandler;
import com.cooobird.datatip.internal.loader.TipContentLoader;
import com.cooobird.datatip.internal.render.TooltipModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Datatip.MODID, dist = Dist.CLIENT)
public class DatatipClient {
    private static final TipContentLoader CONTENT_LOADER = new TipContentLoader();

    public DatatipClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(TooltipModelRenderer::register);
        modEventBus.addListener(DatatipKeyMappings::register);
        modEventBus.addListener(DatatipClient::registerTooltipComponents);
        modEventBus.addListener(DatatipClient::registerReloadListeners);
        NeoForge.EVENT_BUS.addListener(DatatipClientCommands::register);
        new TooltipThemeHandler(CONTENT_LOADER.ruleLoader()).register(NeoForge.EVENT_BUS);
    }

    private static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        TooltipThemeHandler.registerComponents(event);
        event.register(TipContentTooltipComponent.class, tip -> tip);
        event.register(ScrollHintTooltipComponent.class, hint -> hint);
    }

    private static void registerReloadListeners(AddClientReloadListenersEvent event) {
        var themes = Identifier.fromNamespaceAndPath(Datatip.MODID, "themes");
        var content = Identifier.fromNamespaceAndPath(Datatip.MODID, "content");
        var rules = Identifier.fromNamespaceAndPath(Datatip.MODID, "rules");
        var sessions = Identifier.fromNamespaceAndPath(Datatip.MODID, "sessions");
        event.addListener(themes, CONTENT_LOADER.themeLoader());
        event.addListener(content, CONTENT_LOADER);
        event.addListener(rules, CONTENT_LOADER.ruleLoader());
        event.addListener(sessions, (ResourceManagerReloadListener) manager -> {
            TooltipSessionRuntime.resourcesReloaded();
            TipRenderEventHandler.setContentSource(CONTENT_LOADER);
        });
        event.addDependency(themes, content);
        event.addDependency(content, rules);
        event.addDependency(rules, sessions);
    }
}
