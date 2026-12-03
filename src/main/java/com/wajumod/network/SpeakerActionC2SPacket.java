package com.wajumod.network;

import com.wajumod.block.SpeakerBlock;
import com.wajumod.block.entity.SpeakerBlockEntity;
import com.wajumod.music.MusicCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SpeakerActionC2SPacket(BlockPos pos, int action, int trackIndex) {
    public static final int ACTION_PLAY = 0;
    public static final int ACTION_STOP = 1;
    public static final int ACTION_PREV = 2;
    public static final int ACTION_NEXT = 3;
    public static final int ACTION_TOGGLE_MODE = 4;

    public static void encode(SpeakerActionC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.trackIndex);
    }

    public static SpeakerActionC2SPacket decode(FriendlyByteBuf buf) {
        return new SpeakerActionC2SPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SpeakerActionC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            ServerLevel level = player.serverLevel();
            if (!level.isLoaded(msg.pos) || player.distanceToSqr(msg.pos.getCenter()) > 100.0) return;
            if (!(level.getBlockEntity(msg.pos) instanceof SpeakerBlockEntity be)) return;
            BlockState state = level.getBlockState(msg.pos);
            if (!(state.getBlock() instanceof SpeakerBlock)) return;

            int total = MusicCatalog.size();
            switch (msg.action) {
                case ACTION_PLAY -> {
                    int idx = Math.floorMod(msg.trackIndex, total);
                    be.setPlayingState(idx, true);
                    level.setBlock(msg.pos, state.setValue(SpeakerBlock.POWERED, true), 3);
                    ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, idx, be.getPlayMode()));
                    player.displayClientMessage(
                            Component.literal("♪ 正在播放：" + MusicCatalog.get(idx).title())
                                    .withStyle(ChatFormatting.AQUA), true);
                }
                case ACTION_STOP -> {
                    be.setPlayingState(be.getTrackIndex(), false);
                    level.setBlock(msg.pos, state.setValue(SpeakerBlock.POWERED, false), 3);
                    ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, -1, be.getPlayMode()));
                    player.displayClientMessage(
                            Component.literal("⏹ 已停止播放").withStyle(ChatFormatting.GRAY), true);
                }
                case ACTION_PREV -> {
                    int idx = Math.floorMod(be.getTrackIndex() - 1, total);
                    be.setPlayingState(idx, true);
                    level.setBlock(msg.pos, state.setValue(SpeakerBlock.POWERED, true), 3);
                    ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, idx, be.getPlayMode()));
                    player.displayClientMessage(
                            Component.literal("⏮ 正在播放：" + MusicCatalog.get(idx).title())
                                    .withStyle(ChatFormatting.AQUA), true);
                }
                case ACTION_NEXT -> {
                    int idx = Math.floorMod(be.getTrackIndex() + 1, total);
                    be.setPlayingState(idx, true);
                    level.setBlock(msg.pos, state.setValue(SpeakerBlock.POWERED, true), 3);
                    ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, idx, be.getPlayMode()));
                    player.displayClientMessage(
                            Component.literal("⏭ 正在播放：" + MusicCatalog.get(idx).title())
                                    .withStyle(ChatFormatting.AQUA), true);
                }
                case ACTION_TOGGLE_MODE -> {
                    int nextMode = (be.getPlayMode() + 1) % 3;
                    be.setPlayMode(nextMode);
                    int syncTrack = be.isPlaying() ? be.getTrackIndex() : -1;
                    // Only notify UI/loop mode without restarting the currently playing track unnecessarily!
                    if (be.isPlaying()) {
                        ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, syncTrack, nextMode));
                    } else {
                        ModNetwork.sendToTracking(level, msg.pos, new SpeakerPlayS2CPacket(msg.pos, -1, nextMode));
                    }
                    String modeLabel = switch (nextMode) {
                        case SpeakerBlockEntity.MODE_AUTO_NEXT -> "🔁 列表連播（自動播下一首）";
                        case SpeakerBlockEntity.MODE_LOOP_SINGLE -> "🔂 單曲循環";
                        default -> "▶ 單次播放";
                    };
                    player.displayClientMessage(
                            Component.literal("播放模式：" + modeLabel).withStyle(ChatFormatting.YELLOW), true);
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
