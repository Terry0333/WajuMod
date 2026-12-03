package com.wajumod.client;

import com.wajumod.block.SpeakerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class SpeakerSoundInstance extends AbstractTickableSoundInstance {
    private final BlockPos pos;
    private final int trackIndex;
    private double elapsedSeconds = 0.0;
    private long lastNanos;
    private int ticksAlive = 0;
    private boolean finished = false;

    public SpeakerSoundInstance(SoundEvent sound, BlockPos pos, int trackIndex, boolean loopSingle) {
        super(sound, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.pos = pos;
        this.trackIndex = trackIndex;
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
        this.volume = 1.0f;
        this.pitch = 1.0f;
        this.looping = loopSingle;
        this.delay = 0;
        this.attenuation = Attenuation.LINEAR;
        this.relative = false;
        this.lastNanos = System.nanoTime();
    }

    public BlockPos getBlockPos() {
        return pos;
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public void setLoopSingle(boolean loopSingle) {
        this.looping = loopSingle;
    }

    public boolean isFinished() {
        return finished || this.isStopped();
    }

    public double getPlaybackSeconds() {
        long now = System.nanoTime();
        double dt = (now - lastNanos) * 1e-9;
        lastNanos = now;
        if (!Minecraft.getInstance().isPaused() && dt > 0.0 && dt < 0.5) {
            elapsedSeconds += dt;
        }
        return elapsedSeconds;
    }

    public void forceStop() {
        this.finished = true;
        this.stop();
    }

    @Override
    public void tick() {
        ticksAlive++;
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || !level.isLoaded(pos)) {
            this.finished = true;
            this.stop();
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SpeakerBlock)) {
            this.finished = true;
            this.stop();
            return;
        }
        // Grace period (25 ticks = 1.25s) so our S2C play packet arriving ahead of the vanilla
        // POWERED=true blockstate sync NEVER kills the newly started track!
        if (ticksAlive > 25 && !state.getValue(SpeakerBlock.POWERED)) {
            this.finished = true;
            this.stop();
        }
    }
}
