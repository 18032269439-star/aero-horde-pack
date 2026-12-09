package com.adk.aerominer.network;

import com.adk.aerominer.AeroMiner;
import com.adk.aerominer.DigitalMinerBlockEntity;
import com.adk.aerominer.MinerMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端 GUI → 服务端：采矿机设置操作。 */
public record MinerActionPayload(BlockPos pos, int action, String arg) implements CustomPacketPayload {
    public static final Type<MinerActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AeroMiner.MODID, "action"));
    public static final StreamCodec<ByteBuf, MinerActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MinerActionPayload::pos,
            ByteBufCodecs.VAR_INT, MinerActionPayload::action,
            ByteBufCodecs.stringUtf8(256), MinerActionPayload::arg,
            MinerActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MinerActionPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            if (!(sp.containerMenu instanceof MinerMenu menu) || menu.be == null) return;
            if (!menu.be.getBlockPos().equals(msg.pos())) return;
            if (sp.distanceToSqr(msg.pos().getCenter()) > 64.0) return;
            if (sp.level().getBlockEntity(msg.pos()) instanceof DigitalMinerBlockEntity be) {
                be.handleAction(sp, msg.action(), msg.arg());
            }
        });
    }
}
