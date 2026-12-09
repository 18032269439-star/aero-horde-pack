package com.adk.aerohordecure.infection;

import com.mojang.datafixers.util.Pair;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.smileycorp.hordes.infection.data.InfectionData;

/**
 * Time-scaled infection chance for Aero Horde.
 * Bare chance rises linearly from 0 at day 0 to {@link #MAX_CHANCE} at {@link #RAMP_DAYS},
 * then stays capped. Armor protection is summed from Hordes wearables data
 * (base player resistance is forced to 0 in pack config; ADD_MULTIPLIED_TOTAL
 * would otherwise do nothing on a zero base, so we sum piece values ourselves).
 */
public final class InfectionChance {
    /** Game days until the time curve reaches the cap. */
    public static final double RAMP_DAYS = 100.0;
    /** Maximum bare (no-armor) infection chance after the ramp. */
    public static final float MAX_CHANCE = 0.75f;

    private InfectionChance() {}

    /** Fractional world day from dayTime ticks (24000 ticks = 1 day). */
    public static double dayFraction(long dayTime) {
        return dayTime / 24000.0;
    }

    /** Bare time chance before armor: min(MAX, MAX * dayFrac / RAMP_DAYS). */
    public static float timeChance(double dayFraction) {
        if (dayFraction <= 0.0) {
            return 0.0f;
        }
        double raw = MAX_CHANCE * (dayFraction / RAMP_DAYS);
        return (float) Math.min(MAX_CHANCE, raw);
    }

    public static float timeChanceFromLevel(long dayTime) {
        return timeChance(dayFraction(dayTime));
    }

    /**
     * Armor-only resistance in [0, 0.95]. Sums Hordes wearable protection values
     * on armor slots (iron full set = 0.4).
     */
    public static float armorResistance(LivingEntity entity) {
        float sum = 0.0f;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Pair<Float, AttributeModifier.Operation> pair = InfectionData.INSTANCE.getProtection(stack);
            if (pair != null && pair.getFirst() != null) {
                sum += pair.getFirst();
            }
        }
        return Mth.clamp(sum, 0.0f, 0.95f);
    }

    /** Final infection chance after armor: timeChance * (1 - armorResistance). */
    public static float finalChance(LivingEntity entity, long dayTime) {
        float time = timeChanceFromLevel(dayTime);
        float armor = armorResistance(entity);
        return Mth.clamp(time * (1.0f - armor), 0.0f, 1.0f);
    }
}
