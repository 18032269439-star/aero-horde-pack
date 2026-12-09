package com.adk.aerominer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class MinerMenu extends AbstractContainerMenu {
    public static final int BUF_X = 8, BUF_Y = 18, MAT_X = 48, MAT_Y = 90, INV_X = 8, INV_Y = 154;
    public final DigitalMinerBlockEntity be;
    public final ContainerData data;
    private final ContainerLevelAccess access;

    public MinerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof DigitalMinerBlockEntity m ? m : null,
                new SimpleContainerData(16));
    }

    public MinerMenu(int id, Inventory inv, DigitalMinerBlockEntity be) {
        this(id, inv, be, be.dataAccess);
    }

    private MinerMenu(int id, Inventory inv, DigitalMinerBlockEntity be, ContainerData data) {
        super(AeroMiner.MINER_MENU.get(), id);
        this.be = be;
        this.data = data;
        this.access = be != null && be.getLevel() != null ? ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()) : ContainerLevelAccess.NULL;
        IItemHandler buffer = be != null ? be.buffer : new ItemStackHandler(DigitalMinerBlockEntity.BUFFER_SLOTS);
        IItemHandler material = be != null ? be.material : new ItemStackHandler(1);
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new SlotItemHandler(buffer, c + r * 9, BUF_X + c * 18, BUF_Y + r * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) { return false; }
                });
        addSlot(new SlotItemHandler(material, 0, MAT_X, MAT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof BlockItem; }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
        addDataSlots(data);
    }

    public int get32(int lo) {
        return ((data.get(lo + 1) & 0xFFFF) << 16) | (data.get(lo) & 0xFFFF);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machineEnd = DigitalMinerBlockEntity.BUFFER_SLOTS + 1;
        if (index < machineEnd) {
            if (!moveItemStackTo(stack, machineEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!(stack.getItem() instanceof BlockItem)) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, DigitalMinerBlockEntity.BUFFER_SLOTS, machineEnd, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && stillValid(access, player, AeroMiner.DIGITAL_MINER.get());
    }
}
