package com.adk.aerominer;

import com.adk.aerominer.network.MinerActionPayload;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

@Mod(AeroMiner.MODID)
public class AeroMiner {
    public static final String MODID = "aerominer";
    public static final Logger LOG = LoggerFactory.getLogger("aerominer");

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<DigitalMinerBlock> DIGITAL_MINER = BLOCKS.register("digital_miner",
            () -> new DigitalMinerBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_YELLOW)
                    .strength(3.5f, 8.0f)
                    .requiresCorrectToolForDrops()
                    .sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> DIGITAL_MINER_ITEM = ITEMS.register("digital_miner",
            () -> new DigitalMinerItem(DIGITAL_MINER.get(), new net.minecraft.world.item.Item.Properties()));

    @SuppressWarnings("ConstantConditions")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DigitalMinerBlockEntity>> MINER_BE =
            BLOCK_ENTITIES.register("digital_miner",
                    () -> BlockEntityType.Builder.of(DigitalMinerBlockEntity::new, DIGITAL_MINER.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<MinerMenu>> MINER_MENU =
            MENUS.register("digital_miner", () -> IMenuTypeExtension.create(MinerMenu::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.aerominer"))
                    .icon(() -> new ItemStack(DIGITAL_MINER_ITEM.get()))
                    .displayItems((p, out) -> out.accept(DIGITAL_MINER_ITEM.get()))
                    .build());

    /** 采矿机强制加载区块用的票据控制器。读档时检查票据主人是否还是采矿机，不是就清掉。 */
    public static final TicketController TICKETS = new TicketController(
            ResourceLocation.fromNamespaceAndPath(MODID, "digital_miner"),
            (level, helper) -> {
                List<BlockPos> stale = new ArrayList<>();
                for (BlockPos owner : helper.getBlockTickets().keySet()) {
                    if (!(level.getBlockEntity(owner) instanceof DigitalMinerBlockEntity miner) || !miner.wantsChunkLoading()) {
                        stale.add(owner);
                    }
                }
                for (BlockPos p : stale) {
                    helper.removeAllTickets(p);
                    LOG.info("[aerominer] removed stale chunk tickets owned by {}", p);
                }
            });

    public AeroMiner(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, MinerConfig.SPEC);
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerCaps);
        modBus.addListener(this::registerPayloads);
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(TICKETS));
        if (FMLEnvironment.dist.isClient()) {
            com.adk.aerominer.client.AeroMinerClient.init(modBus, container);
        }
    }

    private void commonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> BlockStressValues.IMPACTS.register(DIGITAL_MINER.get(),
                () -> MinerConfig.STRESS_IMPACT_PER_RPM.get()));
    }

    private void registerCaps(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MINER_BE.get(), (be, side) -> be.getExternalItemHandler());
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, MINER_BE.get(), (be, side) -> be.getEnergyStorage());
    }

    private void registerPayloads(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToServer(MinerActionPayload.TYPE, MinerActionPayload.STREAM_CODEC, MinerActionPayload::handle);
    }
}
