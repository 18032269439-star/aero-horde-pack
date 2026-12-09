package com.adk.aerohordecure.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Hold right-click to inject. Completing the use animation fires
 * LivingEntityUseItemEvent$Finish so The Hordes can clear infection via hordes:infection_cures.
 * Returns an empty syringe. Not food — does not restore hunger.
 */
public class AntidoteSyringeItem extends Item {
    public static final int USE_DURATION = 32;

    public AntidoteSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // LivingEntityUseItemEvent.Finish is dispatched by the use pipeline before this returns.
        if (entity instanceof Player player) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            ItemStack empty = new ItemStack(ModItems.EMPTY_SYRINGE.get());
            if (stack.isEmpty()) {
                return empty;
            }
            if (!player.getAbilities().instabuild && !player.getInventory().add(empty)) {
                player.drop(empty, false);
            }
            return stack;
        }
        stack.shrink(1);
        return stack.isEmpty() ? new ItemStack(ModItems.EMPTY_SYRINGE.get()) : stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.aerohordecure.antidote_syringe.tooltip"));
    }
}
