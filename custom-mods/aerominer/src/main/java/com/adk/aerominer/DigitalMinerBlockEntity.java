package com.adk.aerominer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * 数字型采矿机方块实体。逻辑参考 Mekanism Digital Miner（MIT）：先扫描区域、记录符合过滤器的方块，
 * 再按从上到下的顺序逐个挖掘。动力来自 Create 应力（背面传动杆）或 NeoForge FE。
 */
public class DigitalMinerBlockEntity extends KineticBlockEntity implements MenuProvider {
    public static final int BUFFER_SLOTS = 27;
    public static final TagKey<net.minecraft.world.level.block.Block> BLACKLIST =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(AeroMiner.MODID, "miner_blacklist"));

    // 状态码
    public static final int ST_IDLE = 0, ST_SEARCHING = 1, ST_MINING = 2, ST_FINISHED = 3, ST_NO_POWER = 4,
            ST_OVERSTRESSED = 5, ST_LOW_RPM = 6, ST_FULL = 7, ST_NO_FILTER = 8, ST_NO_REPLACE = 9, ST_WAIT_CHUNK = 10;
    public static final int PW_NONE = 0, PW_STRESS = 1, PW_FE = 2;

    // ---- 设置（存档 + 同步给客户端）----
    public int radius;
    public int minY;
    public int maxY;
    public boolean silkTouch;
    public boolean inverse;
    public boolean autoEject = true;
    public boolean chunkLoad;
    public boolean running;
    public boolean finished;
    public boolean initialized;
    public final List<MinerFilter> filters = new ArrayList<>();
    public Item replaceItem = null;
    /** 过滤样本格（幽灵，仅作填输入框用），存在机器上以便重载后保留 */
    public Item sampleItem = null;
    public long mined;
    public int skipped;

    // ---- 运行时 ----
    private BitSet toMineSet;
    private boolean searching;
    private int searchCursor;
    private int toMine;
    private int mineCursor;
    private int chunkWait;
    private float progress;
    private int status = ST_IDLE;
    private int powerSource = PW_NONE;
    private int rCenterX, rCenterZ, rRadius, rMinY, rMaxY;
    private final LongOpenHashSet forcedChunks = new LongOpenHashSet();
    private int ejectCooldown;

    public final ItemStackHandler buffer = new ItemStackHandler(BUFFER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };
    public final ItemStackHandler material = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof BlockItem;
        }
    };
    private final MinerEnergy energy = new MinerEnergy();
    private final IItemHandler external = new ExternalHandler();

    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> status;
                case 1 -> powerSource;
                case 2 -> (int) Math.abs(getSpeed());
                case 3 -> toMine & 0xFFFF;
                case 4 -> (toMine >>> 16) & 0xFFFF;
                case 5 -> (int) (mined & 0xFFFF);
                case 6 -> (int) ((mined >>> 16) & 0xFFFF);
                case 7 -> energy.getEnergyStored() & 0xFFFF;
                case 8 -> (energy.getEnergyStored() >>> 16) & 0xFFFF;
                case 9 -> energy.getMaxEnergyStored() & 0xFFFF;
                case 10 -> (energy.getMaxEnergyStored() >>> 16) & 0xFFFF;
                case 11 -> searchPercent();
                case 12 -> skipped & 0xFFFF;
                case 13 -> (skipped >>> 16) & 0xFFFF;
                case 14 -> running ? 1 : 0;
                case 15 -> isOverStressed() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {}

        @Override
        public int getCount() { return 16; }
    };

    public DigitalMinerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        radius = MinerConfig.DEFAULT_RADIUS.get();
        minY = -64;
        maxY = pos.getY() - 1;
    }

    public DigitalMinerBlockEntity(BlockPos pos, BlockState state) {
        this(AeroMiner.MINER_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !(level instanceof ServerLevel sl)) return;
        if (!initialized) {
            minY = sl.getMinBuildHeight();
            maxY = Math.max(minY, worldPosition.getY() - 1);
            radius = Math.min(MinerConfig.DEFAULT_RADIUS.get(), MinerConfig.MAX_RADIUS.get());
            initialized = true;
            setChanged();
            sendData();
        }
        updateChunkTickets(sl);
        if (autoEject && --ejectCooldown <= 0) {
            ejectCooldown = 4;
            eject(sl);
        }
        if (!running) {
            powerSource = PW_NONE;
            if (status != ST_NO_FILTER) status = finished ? ST_FINISHED : ST_IDLE;
            return;
        }
        if (toMineSet == null && !searching) beginSearch(sl);
        if (searching) {
            status = ST_SEARCHING;
            powerSource = PW_NONE;
            doSearch(sl);
            return;
        }
        if (toMine <= 0) {
            finish();
            return;
        }

        float rpm = Math.abs(getSpeed());
        int fullRpm = MinerConfig.FULL_SPEED_RPM.get();
        double silkMul = silkTouch ? MinerConfig.SILK_TOUCH_MULTIPLIER.get() : 1.0;
        int feCost = (int) Math.ceil(MinerConfig.FE_PER_BLOCK.get() * silkMul);
        double rate;
        if (!isOverStressed() && rpm >= MinerConfig.MIN_RPM.get()) {
            powerSource = PW_STRESS;
            rate = Math.min(rpm, fullRpm) / (double) fullRpm / MinerConfig.TICKS_PER_BLOCK_AT_FULL_SPEED.get() / silkMul;
        } else if (energy.getEnergyStored() >= feCost) {
            powerSource = PW_FE;
            rate = 1.0 / MinerConfig.FE_TICKS_PER_BLOCK.get();
        } else {
            powerSource = PW_NONE;
            if (isOverStressed()) status = ST_OVERSTRESSED;
            else if (rpm > 0) status = ST_LOW_RPM;
            else status = ST_NO_POWER;
            return;
        }
        progress = (float) Math.min(progress + rate, 8.0);
        status = ST_MINING;
        int ops = 0;
        while (progress >= 1f && ops < 16) {
            if (powerSource == PW_FE && energy.getEnergyStored() < feCost) break;
            int r = tryMineOne(sl);
            if (r == R_MINED) {
                progress -= 1f;
                ops++;
                if (powerSource == PW_FE) energy.consume(feCost);
            } else if (r == R_FULL) {
                status = ST_FULL;
                progress = Math.min(progress, 1f);
                break;
            } else if (r == R_NO_REPLACE) {
                status = ST_NO_REPLACE;
                progress = Math.min(progress, 1f);
                break;
            } else if (r == R_WAIT) {
                status = ST_WAIT_CHUNK;
                break;
            } else if (r == R_NONE_LEFT) {
                finish();
                break;
            } else {
                break; // 本 tick 检查预算用完
            }
        }
        if (ops > 0) setChanged();
    }

    private void finish() {
        running = false;
        finished = true;
        status = ST_FINISHED;
        powerSource = PW_NONE;
        toMineSet = null;
        toMine = 0;
        releaseChunks();
        setChanged();
        sendData();
    }

    // ------------------------------------------------------------------ search

    private int total() {
        int size = rRadius * 2 + 1;
        return size * size * (rMaxY - rMinY + 1);
    }

    private BlockPos.MutableBlockPos posOf(int idx, BlockPos.MutableBlockPos out) {
        int size = rRadius * 2 + 1;
        int layer = size * size;
        int y = rMinY + idx / layer;
        int rem = idx % layer;
        int dz = rem / size - rRadius;
        int dx = rem % size - rRadius;
        return out.set(rCenterX + dx, y, rCenterZ + dz);
    }

    private void beginSearch(ServerLevel sl) {
        rCenterX = worldPosition.getX();
        rCenterZ = worldPosition.getZ();
        rRadius = Math.max(1, Math.min(radius, MinerConfig.MAX_RADIUS.get()));
        rMinY = Math.max(minY, sl.getMinBuildHeight());
        rMaxY = Math.min(maxY, sl.getMaxBuildHeight() - 1);
        if (rMaxY < rMinY) rMaxY = rMinY;
        toMineSet = new BitSet(total());
        toMine = 0;
        searchCursor = 0;
        searching = true;
        chunkWait = 0;
        skipped = 0;
    }

    private int searchPercent() {
        if (searching && toMineSet != null) {
            int t = total();
            return t <= 0 ? 100 : (int) (100L * searchCursor / t);
        }
        return toMineSet != null ? 100 : 0;
    }

    private void doSearch(ServerLevel sl) {
        int budget = MinerConfig.SEARCH_BLOCKS_PER_TICK.get();
        int total = total();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (budget-- > 0 && searchCursor < total) {
            posOf(searchCursor, p);
            LevelChunk chunk = sl.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null) {
                if (chunkLoadingActive() && chunkWait < 200) {
                    chunkWait++;
                    status = ST_WAIT_CHUNK;
                    return;
                }
                skipped++;
                searchCursor++;
                continue;
            }
            chunkWait = 0;
            BlockState state = chunk.getBlockState(p);
            if (canMine(sl, p, state) && matchesFilters(state)) {
                toMineSet.set(searchCursor);
                toMine++;
            }
            searchCursor++;
        }
        if (searchCursor >= total) {
            searching = false;
            mineCursor = total - 1;
            AeroMiner.LOG.info("[aerominer] miner at {} search done: region r={} y={}..{} targets={} skipped={}",
                    worldPosition, rRadius, rMinY, rMaxY, toMine, skipped);
            setChanged();
        }
    }

    private boolean canMine(ServerLevel sl, BlockPos p, BlockState state) {
        if (state.isAir() || state.hasBlockEntity()) return false;
        if (state.getBlock() instanceof LiquidBlock) return false;
        if (state.is(BLACKLIST)) return false;
        if (p.equals(worldPosition)) return false;
        return state.getDestroySpeed(sl, p) >= 0;
    }

    private boolean matchesFilters(BlockState state) {
        if (filters.isEmpty()) return inverse;
        ItemStack pick = new ItemStack(state.getBlock().asItem());
        boolean any = false;
        for (MinerFilter f : filters) {
            if (f.matches(state, pick)) { any = true; break; }
        }
        return inverse != any;
    }

    // ------------------------------------------------------------------ mining

    private static final int R_MINED = 0, R_FULL = 1, R_NO_REPLACE = 2, R_WAIT = 3, R_NONE_LEFT = 4, R_BUDGET = 5;

    private int tryMineOne(ServerLevel sl) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int checks = 0; checks < 128; checks++) {
            int idx = toMineSet.previousSetBit(mineCursor);
            if (idx < 0) return R_NONE_LEFT;
            mineCursor = idx;
            posOf(idx, p);
            LevelChunk chunk = sl.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null) {
                if (chunkLoadingActive() && chunkWait < 200) {
                    chunkWait++;
                    return R_WAIT;
                }
                toMineSet.clear(idx);
                toMine--;
                skipped++;
                continue;
            }
            chunkWait = 0;
            BlockState state = chunk.getBlockState(p);
            if (!canMine(sl, p, state) || !matchesFilters(state)) {
                toMineSet.clear(idx);
                toMine--;
                continue;
            }
            List<ItemStack> drops = Block.getDrops(state, sl, p.immutable(), null, null, makeTool(sl));
            if (!canStoreAll(drops)) return R_FULL;
            BlockState replacement = state.getFluidState().createLegacyBlock();
            if (replaceItem != null && replaceItem instanceof BlockItem bi) {
                if (!consumeReplace(true)) return R_NO_REPLACE;
                consumeReplace(false);
                replacement = bi.getBlock().defaultBlockState();
            }
            for (ItemStack d : drops) ItemHandlerHelper.insertItemStacked(buffer, d.copy(), false);
            sl.levelEvent(2001, p, Block.getId(state));
            sl.setBlock(p.immutable(), replacement, Block.UPDATE_ALL);
            toMineSet.clear(idx);
            toMine--;
            mined++;
            return R_MINED;
        }
        return R_BUDGET;
    }

    private ItemStack makeTool(ServerLevel sl) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (silkTouch) {
            sl.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.SILK_TOUCH)
                    .ifPresent(h -> tool.enchant(h, 1));
        }
        return tool;
    }

    private boolean canStoreAll(List<ItemStack> drops) {
        ItemStack[] sim = new ItemStack[BUFFER_SLOTS];
        for (int i = 0; i < BUFFER_SLOTS; i++) sim[i] = buffer.getStackInSlot(i).copy();
        for (ItemStack d0 : drops) {
            ItemStack d = d0.copy();
            for (int i = 0; i < BUFFER_SLOTS && !d.isEmpty(); i++) {
                ItemStack s = sim[i];
                if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, d)) {
                    int room = Math.min(s.getMaxStackSize(), 64) - s.getCount();
                    int mv = Math.min(room, d.getCount());
                    if (mv > 0) { s.grow(mv); d.shrink(mv); }
                }
            }
            for (int i = 0; i < BUFFER_SLOTS && !d.isEmpty(); i++) {
                if (sim[i].isEmpty()) { sim[i] = d.copy(); d.setCount(0); }
            }
            if (!d.isEmpty()) return false;
        }
        return true;
    }

    private boolean consumeReplace(boolean simulate) {
        ItemStack m = material.getStackInSlot(0);
        if (!m.isEmpty() && m.is(replaceItem)) {
            if (!simulate) material.extractItem(0, 1, false);
            return true;
        }
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            ItemStack s = buffer.getStackInSlot(i);
            if (!s.isEmpty() && s.is(replaceItem)) {
                if (!simulate) buffer.extractItem(i, 1, false);
                return true;
            }
        }
        return false;
    }

    private void eject(ServerLevel sl) {
        boolean any = false;
        for (int i = 0; i < BUFFER_SLOTS; i++) if (!buffer.getStackInSlot(i).isEmpty()) { any = true; break; }
        if (!any) return;
        Direction front = getBlockState().getValue(DigitalMinerBlock.HORIZONTAL_FACING);
        Direction[] order = {Direction.UP, front.getOpposite(), front.getClockWise(), front.getCounterClockWise(), front};
        for (Direction d : order) {
            BlockPos np = worldPosition.relative(d);
            if (sl.getBlockEntity(np) instanceof DigitalMinerBlockEntity) continue;
            IItemHandler target = sl.getCapability(Capabilities.ItemHandler.BLOCK, np, d.getOpposite());
            if (target == null) continue;
            for (int i = 0; i < BUFFER_SLOTS; i++) {
                ItemStack s = buffer.extractItem(i, 64, true);
                if (s.isEmpty()) continue;
                ItemStack rem = ItemHandlerHelper.insertItemStacked(target, s, false);
                int moved = s.getCount() - rem.getCount();
                if (moved > 0) buffer.extractItem(i, moved, false);
            }
        }
    }

    // ------------------------------------------------------------------ chunk loading

    private boolean chunkLoadingActive() {
        return chunkLoad && MinerConfig.ALLOW_CHUNK_LOADING.get();
    }

    public boolean wantsChunkLoading() {
        return running && chunkLoadingActive();
    }

    private void updateChunkTickets(ServerLevel sl) {
        boolean want = wantsChunkLoading();
        if (want && forcedChunks.isEmpty()) {
            int r = Math.max(1, Math.min(radius, MinerConfig.MAX_RADIUS.get()));
            int x0 = (worldPosition.getX() - r) >> 4, x1 = (worldPosition.getX() + r) >> 4;
            int z0 = (worldPosition.getZ() - r) >> 4, z1 = (worldPosition.getZ() + r) >> 4;
            ChunkPos own = new ChunkPos(worldPosition);
            for (int cx = x0; cx <= x1; cx++) {
                for (int cz = z0; cz <= z1; cz++) {
                    boolean ticking = cx == own.x && cz == own.z;
                    AeroMiner.TICKETS.forceChunk(sl, worldPosition, cx, cz, true, ticking);
                    forcedChunks.add(ChunkPos.asLong(cx, cz));
                }
            }
            if (!forcedChunks.contains(own.toLong())) {
                AeroMiner.TICKETS.forceChunk(sl, worldPosition, own.x, own.z, true, true);
                forcedChunks.add(own.toLong());
            }
            AeroMiner.LOG.info("[aerominer] miner at {} force-loaded {} chunks", worldPosition, forcedChunks.size());
        } else if (!want && !forcedChunks.isEmpty()) {
            releaseChunks();
        }
    }

    public void releaseChunks() {
        if (!(level instanceof ServerLevel sl) || forcedChunks.isEmpty()) return;
        ChunkPos own = new ChunkPos(worldPosition);
        for (long l : forcedChunks.toLongArray()) {
            int cx = ChunkPos.getX(l), cz = ChunkPos.getZ(l);
            boolean ticking = cx == own.x && cz == own.z;
            AeroMiner.TICKETS.forceChunk(sl, worldPosition, cx, cz, false, ticking);
        }
        AeroMiner.LOG.info("[aerominer] miner at {} released {} chunks", worldPosition, forcedChunks.size());
        forcedChunks.clear();
    }

    @Override
    public void remove() {
        super.remove();
        releaseChunks();
    }

    // ------------------------------------------------------------------ actions (from GUI packet)

    public void handleAction(ServerPlayer player, int action, String arg) {
        boolean locked = running;
        switch (action) {
            case Actions.START -> {
                if (filters.isEmpty() && !inverse) {
                    status = ST_NO_FILTER;
                    player.displayClientMessage(Component.translatable("msg.aerominer.no_filter"), true);
                    return;
                }
                if (finished) { toMineSet = null; finished = false; }
                running = true;
            }
            case Actions.STOP -> {
                running = false;
                releaseChunks();
            }
            case Actions.RESET -> {
                running = false;
                finished = false;
                searching = false;
                toMineSet = null;
                toMine = 0;
                mined = 0;
                skipped = 0;
                progress = 0;
                status = ST_IDLE;
                releaseChunks();
            }
            case Actions.TOGGLE_SILK -> silkTouch = !silkTouch;
            case Actions.TOGGLE_EJECT -> autoEject = !autoEject;
            case Actions.TOGGLE_CHUNK -> {
                if (!MinerConfig.ALLOW_CHUNK_LOADING.get()) {
                    player.displayClientMessage(Component.translatable("msg.aerominer.chunk_disabled"), true);
                    chunkLoad = false;
                } else {
                    chunkLoad = !chunkLoad;
                    releaseChunks();
                }
            }
            case Actions.TOGGLE_INVERSE, Actions.SET_RANGE, Actions.ADD_FILTER, Actions.REMOVE_FILTER, Actions.CLEAR_FILTERS -> {
                if (locked) {
                    player.displayClientMessage(Component.translatable("msg.aerominer.stop_first"), true);
                    return;
                }
                changeConfig(player, action, arg);
                // 设置变了，旧的扫描结果作废
                toMineSet = null;
                searching = false;
                toMine = 0;
                finished = false;
                if (status == ST_NO_FILTER) status = ST_IDLE;
            }
            case Actions.SET_REPLACE -> {
                if (arg == null || arg.isEmpty()) {
                    replaceItem = null;
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(arg);
                    Item it = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                    if (it instanceof BlockItem) replaceItem = it;
                    else player.displayClientMessage(Component.translatable("msg.aerominer.not_block"), true);
                }
            }
            case Actions.SET_SAMPLE -> {
                if (arg == null || arg.isEmpty()) {
                    sampleItem = null;
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(arg);
                    sampleItem = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR).orElse(null);
                }
            }
            default -> { return; }
        }
        setChanged();
        sendData();
    }

    private void changeConfig(ServerPlayer player, int action, String arg) {
        switch (action) {
            case Actions.TOGGLE_INVERSE -> inverse = !inverse;
            case Actions.SET_RANGE -> {
                String[] parts = arg == null ? new String[0] : arg.split(",");
                if (parts.length != 3) return;
                try {
                    int r = Integer.parseInt(parts[0].trim());
                    int lo = Integer.parseInt(parts[1].trim());
                    int hi = Integer.parseInt(parts[2].trim());
                    int minB = level.getMinBuildHeight(), maxB = level.getMaxBuildHeight() - 1;
                    radius = Math.max(1, Math.min(r, MinerConfig.MAX_RADIUS.get()));
                    lo = Math.max(minB, Math.min(lo, maxB));
                    hi = Math.max(minB, Math.min(hi, maxB));
                    minY = Math.min(lo, hi);
                    maxY = Math.max(lo, hi);
                    if (r > MinerConfig.MAX_RADIUS.get())
                        player.displayClientMessage(Component.translatable("msg.aerominer.radius_clamped", MinerConfig.MAX_RADIUS.get()), true);
                } catch (NumberFormatException e) {
                    player.displayClientMessage(Component.translatable("msg.aerominer.bad_number"), true);
                }
            }
            case Actions.ADD_FILTER -> {
                if (filters.size() >= MinerConfig.MAX_FILTERS.get()) {
                    player.displayClientMessage(Component.translatable("msg.aerominer.too_many_filters"), true);
                    return;
                }
                MinerFilter f = MinerFilter.parse(arg);
                if (f == null) {
                    player.displayClientMessage(Component.translatable("msg.aerominer.bad_filter", arg == null ? "" : arg), true);
                    return;
                }
                for (MinerFilter o : filters) if (o.type == f.type && o.value.equals(f.value)) return;
                filters.add(f);
            }
            case Actions.REMOVE_FILTER -> {
                try {
                    int i = Integer.parseInt(arg);
                    if (i >= 0 && i < filters.size()) filters.remove(i);
                } catch (NumberFormatException ignored) {}
            }
            case Actions.CLEAR_FILTERS -> filters.clear();
            default -> {}
        }
    }

    // ------------------------------------------------------------------ NBT

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        tag.putInt("Radius", radius);
        tag.putInt("MinY", minY);
        tag.putInt("MaxY", maxY);
        tag.putBoolean("Silk", silkTouch);
        tag.putBoolean("Inverse", inverse);
        tag.putBoolean("AutoEject", autoEject);
        tag.putBoolean("ChunkLoad", chunkLoad);
        tag.putBoolean("Running", running);
        tag.putBoolean("Finished", finished);
        tag.putBoolean("Init", initialized);
        tag.putLong("Mined", mined);
        tag.putInt("Skipped", skipped);
        tag.putInt("ToMine", toMine);
        tag.putInt("Status", status);
        tag.putInt("Power", powerSource);
        ListTag fl = new ListTag();
        for (MinerFilter f : filters) fl.add(f.save());
        tag.put("Filters", fl);
        if (replaceItem != null) tag.putString("Replace", BuiltInRegistries.ITEM.getKey(replaceItem).toString());
        if (sampleItem != null) tag.putString("Sample", BuiltInRegistries.ITEM.getKey(sampleItem).toString());
        if (!clientPacket) {
            tag.put("Buffer", buffer.serializeNBT(reg));
            tag.put("Material", material.serializeNBT(reg));
            tag.putInt("Energy", energy.getEnergyStored());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        if (tag.contains("Radius")) radius = tag.getInt("Radius");
        if (tag.contains("MinY")) minY = tag.getInt("MinY");
        if (tag.contains("MaxY")) maxY = tag.getInt("MaxY");
        silkTouch = tag.getBoolean("Silk");
        inverse = tag.getBoolean("Inverse");
        autoEject = !tag.contains("AutoEject") || tag.getBoolean("AutoEject");
        chunkLoad = tag.getBoolean("ChunkLoad");
        running = tag.getBoolean("Running");
        finished = tag.getBoolean("Finished");
        initialized = tag.getBoolean("Init");
        mined = tag.getLong("Mined");
        skipped = tag.getInt("Skipped");
        if (clientPacket) toMine = tag.getInt("ToMine");
        filters.clear();
        ListTag fl = tag.getList("Filters", Tag.TAG_COMPOUND);
        for (int i = 0; i < fl.size(); i++) {
            MinerFilter f = MinerFilter.load(fl.getCompound(i));
            if (f != null) filters.add(f);
        }
        replaceItem = null;
        if (tag.contains("Replace")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Replace"));
            if (id != null) replaceItem = BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR).orElse(null);
        }
        sampleItem = null;
        if (tag.contains("Sample")) {
            ResourceLocation sid = ResourceLocation.tryParse(tag.getString("Sample"));
            if (sid != null) sampleItem = BuiltInRegistries.ITEM.getOptional(sid).filter(i -> i != Items.AIR).orElse(null);
        }
        if (!clientPacket) {
            if (tag.contains("Buffer")) buffer.deserializeNBT(reg, tag.getCompound("Buffer"));
            if (tag.contains("Material")) material.deserializeNBT(reg, tag.getCompound("Material"));
            energy.set(tag.getInt("Energy"));
        }
    }

    // ------------------------------------------------------------------ misc

    public List<ItemStack> allStoredItems() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < BUFFER_SLOTS; i++) if (!buffer.getStackInSlot(i).isEmpty()) out.add(buffer.getStackInSlot(i).copy());
        if (!material.getStackInSlot(0).isEmpty()) out.add(material.getStackInSlot(0).copy());
        return out;
    }

    public IItemHandler getExternalItemHandler() { return external; }

    public IEnergyStorage getEnergyStorage() { return energy; }

    public int getEnergy() { return energy.getEnergyStored(); }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.aerominer.digital_miner");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MinerMenu(id, inv, this);
    }

    @Override
    protected boolean isNoisy() { return false; }

    /** 只能输入 FE，不能抽出。 */
    private class MinerEnergy extends EnergyStorage {
        MinerEnergy() {
            super(MinerConfig.FE_CAPACITY.get(), MinerConfig.FE_MAX_INPUT.get(), 0);
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int r = super.receiveEnergy(amount, simulate);
            if (r > 0 && !simulate) setChanged();
            return r;
        }

        void consume(int amount) {
            energy = Math.max(0, energy - amount);
            setChanged();
        }

        void set(int v) {
            energy = Math.max(0, Math.min(capacity, v));
        }
    }

    /** 对外物品接口：0–26 为输出缓存（只能取出），27 为替换材料槽（只能放入方块）。 */
    private class ExternalHandler implements IItemHandler {
        @Override
        public int getSlots() { return BUFFER_SLOTS + 1; }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < BUFFER_SLOTS ? buffer.getStackInSlot(slot) : material.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < BUFFER_SLOTS) return stack;
            if (replaceItem != null && !stack.is(replaceItem)) return stack;
            return material.insertItem(0, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < BUFFER_SLOTS) return buffer.extractItem(slot, amount, simulate);
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) { return 64; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == BUFFER_SLOTS && stack.getItem() instanceof BlockItem && (replaceItem == null || stack.is(replaceItem));
        }
    }
}
