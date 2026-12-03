package com.wajumod.registry;

import com.wajumod.WajuMod;
import com.wajumod.music.MusicCatalog;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WajuMod.MOD_ID);

    public static final List<RegistryObject<SoundEvent>> MUSIC_SOUNDS = new ArrayList<>();

    static {
        for (MusicCatalog.TrackInfo track : MusicCatalog.TRACKS) {
            ResourceLocation loc = new ResourceLocation(WajuMod.MOD_ID, "music." + track.id());
            MUSIC_SOUNDS.add(SOUND_EVENTS.register("music." + track.id(),
                    () -> SoundEvent.createVariableRangeEvent(loc)));
        }
    }

    public static SoundEvent getTrackSound(int index) {
        int safe = Math.floorMod(index, MUSIC_SOUNDS.size());
        return MUSIC_SOUNDS.get(safe).get();
    }

    private ModSounds() {}
}
