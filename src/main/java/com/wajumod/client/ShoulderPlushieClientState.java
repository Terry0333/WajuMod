package com.wajumod.client;

import com.wajumod.WajuMod;
import com.wajumod.network.ModNetwork;
import com.wajumod.network.ShoulderPlushieActionC2SPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side synced cache of every visible player's Left & Right shoulder plushies,
 * plus the customizable dismount hotkey (default G / Shift+G to take off both!).
 */
@Mod.EventBusSubscriber(modid = WajuMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShoulderPlushieClientState {

    public static final KeyMapping DISMOUNT_SHOULDER_KEY = new KeyMapping(
            "key.wajumod.dismount_shoulder",
            GLFW.GLFW_KEY_G,
            "key.categories.wajumod"
    );

    public record ShoulderPair(String leftId, String rightId) {
        public boolean hasAny() {
            return !leftId.isEmpty() || !rightId.isEmpty();
        }
    }

    private static final Map<Integer, ShoulderPair> PLAYER_SHOULDERS = new ConcurrentHashMap<>();

    public static void update(int entityId, String leftId, String rightId) {
        String l = leftId == null ? "" : leftId;
        String r = rightId == null ? "" : rightId;
        if (l.isEmpty() && r.isEmpty()) {
            PLAYER_SHOULDERS.remove(entityId);
        } else {
            PLAYER_SHOULDERS.put(entityId, new ShoulderPair(l, r));
        }
    }

    @Nullable
    public static ShoulderPair get(int entityId) {
        return PLAYER_SHOULDERS.get(entityId);
    }

    public static boolean hasAny(int entityId) {
        ShoulderPair p = PLAYER_SHOULDERS.get(entityId);
        return p != null && p.hasAny();
    }

    public static void clear() {
        PLAYER_SHOULDERS.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        while (DISMOUNT_SHOULDER_KEY.consumeClick()) {
            boolean all = mc.player.isShiftKeyDown();
            ModNetwork.sendToServer(new ShoulderPlushieActionC2SPacket(all));
        }
    }

    private ShoulderPlushieClientState() {}
}
