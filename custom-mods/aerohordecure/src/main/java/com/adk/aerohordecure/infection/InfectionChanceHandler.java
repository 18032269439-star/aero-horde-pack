package com.adk.aerohordecure.infection;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.smileycorp.hordes.common.event.InfectEntityEvent;
import net.smileycorp.hordes.infection.HordesInfection;
import net.smileycorp.hordes.infection.InfectedEffect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Replaces Hordes' built-in infection roll with the Aero Horde time curve.
 * Always cancels {@link InfectEntityEvent} so Hordes does not also roll.
 */
public final class InfectionChanceHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(InfectionChanceHandler.class);

    private InfectionChanceHandler() {}

    public static void onInfectEntity(InfectEntityEvent event) {
        // Always take over the roll; never let Hordes apply its own infectivity table.
        event.setCanceled(true);

        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide) {
            return;
        }
        if (entity.hasEffect(HordesInfection.INFECTED)) {
            return;
        }
        if (InfectedEffect.preventInfection(entity) || entity.hasEffect(HordesInfection.IMMUNITY)) {
            return;
        }

        LivingEntity attacker = event.getAttacker();
        if (attacker == null) {
            return;
        }
        // Defense in depth: event is posted before Hordes re-checks, and only after
        // onDamage filters in normal play — still require positive infectivity.
        if (!attacker.getAttributes().hasAttribute(HordesInfection.INFECTIVITY)
                || attacker.getAttributeValue(HordesInfection.INFECTIVITY) <= 0.0) {
            return;
        }

        long dayTime = entity.level().getDayTime();
        double dayFrac = InfectionChance.dayFraction(dayTime);
        float time = InfectionChance.timeChance(dayFrac);
        float armor = InfectionChance.armorResistance(entity);
        float chance = InfectionChance.finalChance(entity, dayTime);
        float roll = attacker.getRandom().nextFloat();
        boolean infected = roll <= chance;

        LOGGER.info(
                "infection roll target={} attacker={} day={} time={} armor={} chance={} roll={} hit={}",
                entity.getType().getDescriptionId(),
                attacker.getType().getDescriptionId(),
                String.format("%.3f", dayFrac),
                String.format("%.4f", time),
                String.format("%.4f", armor),
                String.format("%.4f", chance),
                String.format("%.4f", roll),
                infected);

        if (infected) {
            InfectedEffect.apply(entity);
        }
    }
}
