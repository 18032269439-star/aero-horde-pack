package com.adk.aerominer.client;

import com.adk.aerominer.AeroMiner;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

public final class AeroMinerClient {
    private AeroMinerClient() {}

    public static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener((RegisterMenuScreensEvent e) -> e.register(AeroMiner.MINER_MENU.get(), MinerScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(AeroMiner.MINER_BE.get(), MinerRenderer::new));
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
