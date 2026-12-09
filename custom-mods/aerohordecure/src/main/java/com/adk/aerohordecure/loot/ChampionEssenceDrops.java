package com.adk.aerohordecure.loot;

import com.adk.aerohordecure.AeroHordeCure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * On zombie-family death, roll aerohordecure:injection/champion_zombie_essence.
 * That table uses champions:champion_properties + 30% random_chance (no killed_by_player).
 * Hooked at HIGH priority so champion attachment is still present (same timing Champions uses).
 */
public final class ChampionEssenceDrops {
    private static final Logger LOGGER = LoggerFactory.getLogger(ChampionEssenceDrops.class);

    public static final ResourceKey<LootTable> ESSENCE_TABLE = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(AeroHordeCure.MODID, "injection/champion_zombie_essence"));

    private ChampionEssenceDrops() {}

    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Zombie)) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        LOGGER.info("Rolling champion essence table for {} (uuid={})", entity.getType(), entity.getUUID());
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ESSENCE_TABLE);
        if (table == LootTable.EMPTY) {
            LOGGER.warn("Essence loot table missing: {}", ESSENCE_TABLE.location());
            return;
        }
        LootParams.Builder builder = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, entity)
                .withParameter(LootContextParams.ORIGIN, entity.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource());
        if (event.getSource().getEntity() != null) {
            builder.withOptionalParameter(LootContextParams.ATTACKING_ENTITY, event.getSource().getEntity());
        }
        if (event.getSource().getDirectEntity() != null) {
            builder.withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, event.getSource().getDirectEntity());
        }
        LootParams params = builder.create(LootContextParamSets.ENTITY);
        table.getRandomItems(params, stack -> {
            ItemEntity drop = new ItemEntity(level, entity.getX(), entity.getY() + 0.4, entity.getZ(), stack);
            drop.setPickUpDelay(0);
            level.addFreshEntity(drop);
            LOGGER.info("Spawned infection essence drop from {}", entity.getType());
        });
    }
}
