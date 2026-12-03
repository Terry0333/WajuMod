package com.wajumod.block.entity;

import com.wajumod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SpeakerBlockEntity extends BlockEntity {
    private int trackIndex = 0;
    private boolean playing = false;
    private boolean loopSingle = true;

    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEAKER.get(), pos, state);
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isLoopSingle() {
        return loopSingle;
    }

    public void setLoopSingle(boolean loopSingle) {
        this.loopSingle = loopSingle;
        sync();
    }

    public void setPlayingState(int trackIndex, boolean playing) {
        this.trackIndex = trackIndex;
        this.playing = playing;
        sync();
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
        tag.putBoolean("LoopSingle", loopSingle);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.trackIndex = tag.getInt("TrackIndex");
        this.playing = tag.getBoolean("Playing");
        this.loopSingle = !tag.contains("LoopSingle") || tag.getBoolean("LoopSingle");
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
