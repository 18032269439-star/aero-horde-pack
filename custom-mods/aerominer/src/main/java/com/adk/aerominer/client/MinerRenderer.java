package com.adk.aerominer.client;

import com.adk.aerominer.DigitalMinerBlock;
import com.adk.aerominer.DigitalMinerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 只渲染背面伸出的半截传动杆；与 Flywheel 是否开启无关，始终用普通渲染。 */
public class MinerRenderer extends KineticBlockEntityRenderer<DigitalMinerBlockEntity> {
    public MinerRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    protected void renderSafe(DigitalMinerBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof DigitalMinerBlock)) return;
        Direction back = state.getValue(DigitalMinerBlock.HORIZONTAL_FACING).getOpposite();
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, back);
        renderRotatingBuffer(be, shaft, ms, buffer.getBuffer(RenderType.solid()), light);
    }
}
