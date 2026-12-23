package com.wajumod.network;

import com.wajumod.WajuMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WajuMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.registerMessage(
                packetId++,
                SpeakerActionC2SPacket.class,
                SpeakerActionC2SPacket::encode,
                SpeakerActionC2SPacket::decode,
                SpeakerActionC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
                packetId++,
                SpeakerPlayS2CPacket.class,
                SpeakerPlayS2CPacket::encode,
                SpeakerPlayS2CPacket::decode,
                SpeakerPlayS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                packetId++,
                ShoulderPlushieSyncS2CPacket.class,
                ShoulderPlushieSyncS2CPacket::encode,
                ShoulderPlushieSyncS2CPacket::decode,
                ShoulderPlushieSyncS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                packetId++,
                ShoulderPlushieActionC2SPacket.class,
                ShoulderPlushieActionC2SPacket::encode,
                ShoulderPlushieActionC2SPacket::decode,
                ShoulderPlushieActionC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    public static void sendToTracking(ServerLevel level, BlockPos pos, Object msg) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), msg);
    }

    private ModNetwork() {}
}
