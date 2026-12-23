package com.wajumod.client;

import com.wajumod.block.entity.SpeakerBlockEntity;
import com.wajumod.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class SpeakerSoundManager {
    private static final Map<BlockPos, SpeakerSoundInstance> ACTIVE = new HashMap<>();

    // Track 17 = "朋友的酒 DJ" (measured full-song exact BPM = 129.965, duration = 187.4547s)
    private static final int PENGYOU_TRACK_INDEX = 17;
    private static final double PENGYOU_BEAT_PERIOD = 0.461663;
    private static final double PENGYOU_BEAT_PHASE = 0.0923;
    private static final double PENGYOU_DURATION = 187.4547;
    private static final double DANCE_RANGE_SQ = 40.0 * 40.0;

    public record DanceTransform(float scaleX, float scaleY, float hopY) {}

    public static void handlePlay(BlockPos pos, int trackIndex, int playMode) {
        Minecraft mc = Minecraft.getInstance();
        SoundManager manager = mc.getSoundManager();
        BlockPos key = pos.immutable();
        boolean loopSingle = (playMode == SpeakerBlockEntity.MODE_LOOP_SINGLE);

        SpeakerSoundInstance existing = ACTIVE.get(key);
        if (trackIndex < 0) {
            if (existing != null) {
                ACTIVE.remove(key);
                existing.forceStop();
                manager.stop(existing);
            }
            return;
        }

        // If the exact same track is already playing and only the playMode changed, update loop flag seamlessly!
        if (existing != null && !existing.isFinished() && existing.getTrackIndex() == trackIndex
                && (existing.getPlaybackSeconds() <= 1.5 || manager.isActive(existing))) {
            existing.setLoopSingle(loopSingle);
            return;
        }

        if (existing != null) {
            ACTIVE.remove(key);
            existing.forceStop();
            manager.stop(existing);
        }

        SoundEvent sound = ModSounds.getTrackSound(trackIndex);
        SpeakerSoundInstance next = new SpeakerSoundInstance(sound, key, trackIndex, loopSingle);
        ACTIVE.put(key, next);
        manager.play(next);
    }

    public static void stopAll() {
        Minecraft mc = Minecraft.getInstance();
        SoundManager manager = mc.getSoundManager();
        for (SpeakerSoundInstance inst : ACTIVE.values()) {
            inst.forceStop();
            manager.stop(inst);
        }
        ACTIVE.clear();
    }

    /**
     * Computes the synchronized Q彈 (rubbery squash-and-stretch) beat dance transform
     * inspired by 朋友的酒.mp4 whenever a nearby speaker is playing "朋友的酒 DJ".
     */
    @Nullable
    public static DanceTransform getPengyouDanceTransform(double x, double y, double z) {
        if (ACTIVE.isEmpty()) return null;

        SoundManager manager = Minecraft.getInstance().getSoundManager();
        SpeakerSoundInstance nearest = null;
        double bestDistSq = DANCE_RANGE_SQ;

        Iterator<Map.Entry<BlockPos, SpeakerSoundInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, SpeakerSoundInstance> entry = it.next();
            SpeakerSoundInstance inst = entry.getValue();
            if (inst.isFinished() || (inst.getPlaybackSeconds() > 1.5 && !manager.isActive(inst))) {
                it.remove();
                continue;
            }
            if (inst.getTrackIndex() != PENGYOU_TRACK_INDEX) {
                continue;
            }
            BlockPos bp = entry.getKey();
            double dx = (bp.getX() + 0.5) - x;
            double dy = (bp.getY() + 0.5) - y;
            double dz = (bp.getZ() + 0.5) - z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = inst;
            }
        }

        if (nearest == null) {
            return null;
        }

        double elapsed = nearest.getPlaybackSeconds();
        if (nearest.isLooping()) {
            elapsed = elapsed % PENGYOU_DURATION;
        } else if (elapsed > PENGYOU_DURATION) {
            return null;
        }

        // Beat phase p in [0.0, 1.0): 0.0 = exact DJ kick-drum hit!
        double raw = (elapsed - PENGYOU_BEAT_PHASE) / PENGYOU_BEAT_PERIOD;
        double p = raw - Math.floor(raw);

        float scaleY;
        float hopY = 0.0f;

        if (p < 0.15) {
            double u = p / 0.15;
            double ease = 1.0 - Math.pow(1.0 - u, 2.0);
            scaleY = (float) (0.76 - 0.30 * ease);
        } else if (p < 0.46) {
            double u = (p - 0.15) / 0.31;
            double ease = Math.sin(u * Math.PI * 0.5);
            scaleY = (float) (0.46 + 0.80 * ease);
            hopY = (float) (Math.sin(u * Math.PI) * 0.045);
        } else if (p < 0.78) {
            double u = (p - 0.46) / 0.32;
            double settle = Math.cos(u * Math.PI * 1.5);
            scaleY = (float) (1.02 + 0.24 * Math.exp(-2.2 * u) * settle);
        } else {
            double u = (p - 0.78) / 0.22;
            double ease = u * u;
            scaleY = (float) (1.02 - 0.26 * ease);
        }

        float scaleX = (float) Math.pow(1.0 / Math.max(0.35, scaleY), 0.48);

        return new DanceTransform(scaleX, scaleY, hopY);
    }

    /**
     * Returns true if ANY of the 18 WajuMod Live Speaker tracks is currently playing near (x, y, z).
     * Used so shoulder plushies can sway gently along to every Live song!
     */
    public static boolean isAnySpeakerPlayingNear(double x, double y, double z) {
        if (ACTIVE.isEmpty()) return false;
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        Iterator<Map.Entry<BlockPos, SpeakerSoundInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, SpeakerSoundInstance> entry = it.next();
            SpeakerSoundInstance inst = entry.getValue();
            if (inst.isFinished() || (inst.getPlaybackSeconds() > 1.5 && !manager.isActive(inst))) {
                it.remove();
                continue;
            }
            BlockPos bp = entry.getKey();
            double dx = (bp.getX() + 0.5) - x;
            double dy = (bp.getY() + 0.5) - y;
            double dz = (bp.getZ() + 0.5) - z;
            if (dx * dx + dy * dy + dz * dz <= DANCE_RANGE_SQ) {
                return true;
            }
        }
        return false;
    }

    private SpeakerSoundManager() {}
}
