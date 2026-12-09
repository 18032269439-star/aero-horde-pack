package com.adk.aerohordecure.infection;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class InfectionCommands {
    private InfectionCommands() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("aerohorde")
                .then(Commands.literal("infection")
                        .executes(ctx -> show(ctx.getSource()))));
    }

    private static int show(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        long dayTime = player.level().getDayTime();
        double day = InfectionChance.dayFraction(dayTime);
        float time = InfectionChance.timeChance(day);
        float armor = InfectionChance.armorResistance(player);
        float chance = InfectionChance.finalChance(player, dayTime);
        source.sendSuccess(() -> Component.literal(String.format(
                "航空尸潮感染：世界天数=%.3f / %.0f  时间几率=%.2f%%  盔甲抗性=%.2f%%  最终几率=%.2f%%",
                day, InfectionChance.RAMP_DAYS, time * 100.0f, armor * 100.0f, chance * 100.0f)), false);
        return 1;
    }
}
