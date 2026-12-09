package com.adk.aerohordecure;

import com.adk.aerohordecure.infection.InfectionChanceHandler;
import com.adk.aerohordecure.infection.InfectionCommands;
import com.adk.aerohordecure.item.ModItems;
import com.adk.aerohordecure.loot.ChampionEssenceDrops;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(AeroHordeCure.MODID)
public class AeroHordeCure {
    public static final String MODID = "aerohordecure";

    public AeroHordeCure(IEventBus modBus) {
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        // addListener is required; register(Class) never fired static handlers in our tests.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, ChampionEssenceDrops::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, InfectionChanceHandler::onInfectEntity);
        NeoForge.EVENT_BUS.addListener(InfectionCommands::register);
    }
}
