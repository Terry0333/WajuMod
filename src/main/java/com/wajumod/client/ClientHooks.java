package com.wajumod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientHooks {
    public static void openSpeakerScreen(BlockPos pos, int trackIndex, boolean playing, boolean loopSingle) {
        Minecraft.getInstance().setScreen(new SpeakerScreen(pos, trackIndex, playing, loopSingle));
    }

    public static void handleSpeakerPlay(BlockPos pos, int trackIndex, boolean loopSingle) {
        SpeakerSoundManager.handlePlay(pos, trackIndex, loopSingle);
        if (Minecraft.getInstance().screen instanceof SpeakerScreen screen && screen.getSpeakerPos().equals(pos)) {
            screen.syncState(trackIndex >= 0 ? trackIndex : screen.getTrackIndex(), trackIndex >= 0, loopSingle);
        }
    }

    private ClientHooks() {}
}
