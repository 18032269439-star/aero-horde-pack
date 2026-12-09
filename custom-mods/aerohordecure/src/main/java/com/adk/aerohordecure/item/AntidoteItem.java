package com.adk.aerohordecure.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Antidote bottle: crafting ingredient only. Not drinkable and does not cure infection. */
public class AntidoteItem extends Item {
    public AntidoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.aerohordecure.antidote.tooltip"));
    }
}
