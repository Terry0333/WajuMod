package com.wajumod.block.entity;

import com.wajumod.block.SpeakerBlock;
import com.wajumod.music.MusicCatalog;
import com.wajumod.network.ModNetwork;
import com.wajumod.network.SpeakerPlayS2CPacket;
import com.wajumod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SpeakerBlockEntity extends BlockEntity {
    public static final int MODE_AUTO_NEXT = 0;   // 列表連播 (auto-play next song — DEFAULT!)
    public static final int MODE_LOOP_SINGLE = 1; // 單曲循環
    public static final int MODE_PLAY_ONCE = 2;   // 單次播放

    private int trackIndex = 0;
    private boolean playing = false;
    private int playMode = MODE_AUTO_NEXT;
    private int playTicks = 0;

    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEAKER.get(), pos, state);
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public boolean isPlaying() {
        return playing;
    }

    public int getPlayMode() {
        return playMode;
    }

    public void setPlayMode(int playMode) {
        this.playMode = Math.floorMod(playMode, 3);
        sync();
    }

    public void setPlayingState(int trackIndex, boolean playing) {
        this.trackIndex = Math.floorMod(trackIndex, MusicCatalog.size());
        this.playing = playing;
        this.playTicks = 0;
        sync();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpeakerBlockEntity be) {
        if (level.isClientSide || !be.playing) {
            return;
        }
        be.playTicks++;
        int trackLen = MusicCatalog.get(be.trackIndex).durationTicks() + 15; // 0.75s clean gap
        if (be.playTicks >= trackLen) {
            if (!(level instanceof ServerLevel serverLevel)) return;
            if (be.playMode == MODE_AUTO_NEXT) {
                int nextIdx = Math.floorMod(be.trackIndex + 1, MusicCatalog.size());
                be.setPlayingState(nextIdx, true);
                ModNetwork.sendToTracking(serverLevel, pos, new SpeakerPlayS2CPacket(pos, nextIdx, be.playMode));
            } else if (be.playMode == MODE_LOOP_SINGLE) {
                be.playTicks = 0;
            } else {
                // MODE_PLAY_ONCE finished -> power off cleanly
                be.setPlayingState(be.trackIndex, false);
                if (state.getBlock() instanceof SpeakerBlock) {
                    level.setBlock(pos, state.setValue(SpeakerBlock.POWERED, false), 3);
                }
                ModNetwork.sendToTracking(serverLevel, pos, new SpeakerPlayS2CPacket(pos, -1, be.playMode));
            }
        }
    }

    private void sync() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("TrackIndex", trackIndex);
        tag.putBoolean("Playing", playing);
        tag.putInt("PlayMode", playMode);
        tag.putInt("PlayTicks", playTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.trackIndex = Math.floorMod(tag.getInt("TrackIndex"), MusicCatalog.size());
        this.playing = tag.getBoolean("Playing");
        if (tag.contains("PlayMode")) {
            this.playMode = Math.floorMod(tag.getInt("PlayMode"), 3);
        } else {
            this.playMode = MODE_AUTO_NEXT;
        }
        this.playTicks = tag.getInt("PlayTicks");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
