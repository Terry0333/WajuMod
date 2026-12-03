package com.wajumod.network;

import com.wajumod.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SpeakerPlayS2CPacket(BlockPos pos, int trackIndex, boolean loopSingle) {
    public static void encode(SpeakerPlayS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.trackIndex);
        buf.writeBoolean(msg.loopSingle);
    }

    public static SpeakerPlayS2CPacket decode(FriendlyByteBuf buf) {
        return new SpeakerPlayS2CPacket(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(SpeakerPlayS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHooks.handleSpeakerPlay(msg.pos, msg.trackIndex, msg.loopSingle)));
        ctx.setPacketHandled(true);
    }
}
