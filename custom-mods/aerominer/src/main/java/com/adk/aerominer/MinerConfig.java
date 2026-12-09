package com.adk.aerominer;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 数字型采矿机配置（config/aerominer-common.toml）。 */
public final class MinerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue STRESS_IMPACT_PER_RPM;
    public static final ModConfigSpec.IntValue MIN_RPM;
    public static final ModConfigSpec.IntValue FULL_SPEED_RPM;
    public static final ModConfigSpec.DoubleValue TICKS_PER_BLOCK_AT_FULL_SPEED;
    public static final ModConfigSpec.IntValue FE_CAPACITY;
    public static final ModConfigSpec.IntValue FE_MAX_INPUT;
    public static final ModConfigSpec.IntValue FE_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue FE_TICKS_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue SILK_TOUCH_MULTIPLIER;
    public static final ModConfigSpec.IntValue MAX_RADIUS;
    public static final ModConfigSpec.IntValue DEFAULT_RADIUS;
    public static final ModConfigSpec.IntValue SEARCH_BLOCKS_PER_TICK;
    public static final ModConfigSpec.BooleanValue ALLOW_CHUNK_LOADING;
    public static final ModConfigSpec.IntValue MAX_FILTERS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("数字型采矿机 / Digital Miner").translation("aerominer.configuration.section.miner").push("miner");
        STRESS_IMPACT_PER_RPM = b.comment("应力消耗：每 1 RPM 消耗多少 SU（默认 8，即 256 RPM 时 2048 SU）",
                        "Stress impact in SU per RPM")
                .translation("aerominer.configuration.stressImpactPerRpm")
                .defineInRange("stressImpactPerRpm", 8.0, 0.0, 1_000_000.0);
        MIN_RPM = b.comment("应力驱动的最低转速（低于此转速不工作）", "Minimum RPM to run on stress")
                .translation("aerominer.configuration.minRpm")
                .defineInRange("minRpm", 16, 1, 256);
        FULL_SPEED_RPM = b.comment("达到满速所需转速", "RPM needed for full speed")
                .translation("aerominer.configuration.fullSpeedRpm")
                .defineInRange("fullSpeedRpm", 256, 1, 256);
        TICKS_PER_BLOCK_AT_FULL_SPEED = b.comment("满速时每挖 1 个方块需要多少 tick（20 tick = 1 秒）",
                        "Ticks per mined block at full stress speed")
                .translation("aerominer.configuration.ticksPerBlockAtFullSpeed")
                .defineInRange("ticksPerBlockAtFullSpeed", 2.0, 0.125, 1200.0);
        FE_CAPACITY = b.comment("内部电量上限（FE）", "Internal FE buffer")
                .translation("aerominer.configuration.feCapacity")
                .defineInRange("feCapacity", 100_000, 1, Integer.MAX_VALUE);
        FE_MAX_INPUT = b.comment("每 tick 最多接收多少 FE", "Max FE input per tick")
                .translation("aerominer.configuration.feMaxInput")
                .defineInRange("feMaxInput", 2_000, 1, Integer.MAX_VALUE);
        FE_PER_BLOCK = b.comment("电力驱动时每挖 1 个方块消耗多少 FE", "FE per mined block")
                .translation("aerominer.configuration.fePerBlock")
                .defineInRange("fePerBlock", 200, 0, Integer.MAX_VALUE);
        FE_TICKS_PER_BLOCK = b.comment("电力驱动时每挖 1 个方块需要多少 tick（默认 4，相当于 128 RPM 的速度）",
                        "Ticks per mined block when running on FE")
                .translation("aerominer.configuration.feTicksPerBlock")
                .defineInRange("feTicksPerBlock", 4.0, 0.125, 1200.0);
        SILK_TOUCH_MULTIPLIER = b.comment("精准采集倍率：应力驱动时速度除以此值；电力驱动时耗电乘以此值",
                        "Silk touch: stress speed divided by this, FE cost multiplied by this")
                .translation("aerominer.configuration.silkTouchMultiplier")
                .defineInRange("silkTouchMultiplier", 2.0, 1.0, 100.0);
        MAX_RADIUS = b.comment("最大半径", "Maximum radius")
                .translation("aerominer.configuration.maxRadius")
                .defineInRange("maxRadius", 32, 1, 64);
        DEFAULT_RADIUS = b.comment("新放置时的默认半径", "Default radius")
                .translation("aerominer.configuration.defaultRadius")
                .defineInRange("defaultRadius", 10, 1, 64);
        SEARCH_BLOCKS_PER_TICK = b.comment("扫描阶段每 tick 检查多少个方块位置", "Positions scanned per tick")
                .translation("aerominer.configuration.searchBlocksPerTick")
                .defineInRange("searchBlocksPerTick", 16384, 64, 1_000_000);
        ALLOW_CHUNK_LOADING = b.comment("是否允许采矿机在工作时强制加载采矿区域的区块", "Allow chunk loading")
                .translation("aerominer.configuration.allowChunkLoading")
                .define("allowChunkLoading", true);
        MAX_FILTERS = b.comment("过滤器条目上限", "Maximum filter entries")
                .translation("aerominer.configuration.maxFilters")
                .defineInRange("maxFilters", 16, 1, 64);
        b.pop();
        SPEC = b.build();
    }

    private MinerConfig() {}
}
