package com.wajumod.network;

import com.wajumod.client.ShoulderPlushieClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Syncs a player's Left & Right shoulder plushie IDs to themselves and nearby multiplayer viewers. */
public class ShoulderPlushieSyncS2CPacket {
    private final int entityId;
    private final String leftId;
    private final String rightId;

    public ShoulderPlushieSyncS2CPacket(int entityId, String leftId, String rightId) {
        this.entityId = entityId;
        this.leftId = leftId == null ? "" : leftId;
        this.rightId = rightId == null ? "" : rightId;
    }

    public static void encode(ShoulderPlushieSyncS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.leftId, 64);
        buf.writeUtf(msg.rightId, 64);
    }

    public static ShoulderPlushieSyncS2CPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String left = buf.readUtf(64);
        String right = buf.readUtf(64);
        return new ShoulderPlushieSyncS2CPacket(entityId, left, right);
    }

    public static void handle(ShoulderPlushieSyncS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ShoulderPlushieClientState.update(msg.entityId, msg.leftId, msg.rightId)));
        ctx.setPacketHandled(true);
    }
}
