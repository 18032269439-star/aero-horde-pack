package com.adk.aerominer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class DigitalMinerItem extends BlockItem {
    public DigitalMinerItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.aerominer.digital_miner.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.aerominer.digital_miner.stress",
                fmt(MinerConfig.STRESS_IMPACT_PER_RPM.get()), MinerConfig.MIN_RPM.get(), MinerConfig.FULL_SPEED_RPM.get())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.aerominer.digital_miner.fe",
                MinerConfig.FE_PER_BLOCK.get()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.aerominer.digital_miner.2").withStyle(ChatFormatting.DARK_GRAY));
    }

    static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
