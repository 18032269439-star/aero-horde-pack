package com.adk.aerohordecure.item;

import com.adk.aerohordecure.AeroHordeCure;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AeroHordeCure.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AeroHordeCure.MODID);

    public static final DeferredItem<Item> INFECTION_ESSENCE = ITEMS.register("infection_essence",
            () -> new TooltipItem(new Item.Properties().stacksTo(64), "item.aerohordecure.infection_essence.tooltip"));

    public static final DeferredItem<Item> ANTIDOTE_MEDIUM = ITEMS.register("antidote_medium",
            () -> new TooltipItem(new Item.Properties().stacksTo(64), "item.aerohordecure.antidote_medium.tooltip"));

    public static final DeferredItem<Item> EMPTY_SYRINGE = ITEMS.register("empty_syringe",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final DeferredItem<Item> ANTIDOTE = ITEMS.register("antidote",
            () -> new AntidoteItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    public static final DeferredItem<Item> ANTIDOTE_SYRINGE = ITEMS.register("antidote_syringe",
            () -> new AntidoteSyringeItem(new Item.Properties().stacksTo(16)));

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.aerohordecure"))
                    .icon(() -> new ItemStack(ANTIDOTE_SYRINGE.get()))
                    .displayItems((params, output) -> {
                        output.accept(INFECTION_ESSENCE.get());
                        output.accept(ANTIDOTE_MEDIUM.get());
                        output.accept(EMPTY_SYRINGE.get());
                        output.accept(ANTIDOTE.get());
                        output.accept(ANTIDOTE_SYRINGE.get());
                    })
                    .build());
}
