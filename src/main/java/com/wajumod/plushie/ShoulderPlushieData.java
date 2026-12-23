package com.wajumod.plushie;

import com.wajumod.network.ModNetwork;
import com.wajumod.network.ShoulderPlushieSyncS2CPacket;
import com.wajumod.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

/**
 * Persistent server-side storage & helper for Left / Right Shoulder Plushies on a Player.
 * Stored inside Player.getPersistentData() so it survives relogin, dimension travel,
 * and death/respawn (copied in PlayerEvent.Clone), and NEVER falls off on jump/fly/damage!
 */
public final class ShoulderPlushieData {
    public static final String ROOT_TAG = "WajuShoulderPlushies";
    private static final String KEY_LEFT = "Left";
    private static final String KEY_RIGHT = "Right";

    public enum MountResult {
        MOUNTED_LEFT,
        MOUNTED_RIGHT,
        FULL
    }

    public static String getLeft(Player player) {
        CompoundTag root = player.getPersistentData().getCompound(ROOT_TAG);
        String id = root.getString(KEY_LEFT);
        return PlushieCatalog.BY_ID.containsKey(id) ? id : "";
    }

    public static String getRight(Player player) {
        CompoundTag root = player.getPersistentData().getCompound(ROOT_TAG);
        String id = root.getString(KEY_RIGHT);
        return PlushieCatalog.BY_ID.containsKey(id) ? id : "";
    }

    public static boolean hasAny(Player player) {
        return !getLeft(player).isEmpty() || !getRight(player).isEmpty();
    }

    public static void set(Player player, String leftId, String rightId) {
        String cleanLeft = (leftId != null && PlushieCatalog.BY_ID.containsKey(leftId)) ? leftId : "";
        String cleanRight = (rightId != null && PlushieCatalog.BY_ID.containsKey(rightId)) ? rightId : "";
        CompoundTag root = new CompoundTag();
        if (!cleanLeft.isEmpty()) root.putString(KEY_LEFT, cleanLeft);
        if (!cleanRight.isEmpty()) root.putString(KEY_RIGHT, cleanRight);
        player.getPersistentData().put(ROOT_TAG, root);
        syncToTrackingAndSelf(player);
    }

    /** Mounts a plushie onto the first free shoulder (Left priority, then Right). */
    public static MountResult tryMount(Player player, String plushieId) {
        if (plushieId == null || !PlushieCatalog.BY_ID.containsKey(plushieId)) {
            return MountResult.FULL;
        }
        String left = getLeft(player);
        String right = getRight(player);
        if (left.isEmpty()) {
            set(player, plushieId, right);
            return MountResult.MOUNTED_LEFT;
        }
        if (right.isEmpty()) {
            set(player, left, plushieId);
            return MountResult.MOUNTED_RIGHT;
        }
        return MountResult.FULL;
    }

    /**
     * Removes one shoulder plushie (Right first, then Left) and returns its plushie ID,
     * or "" if both shoulders are empty.
     */
    public static String popOne(Player player) {
        String left = getLeft(player);
        String right = getRight(player);
        if (!right.isEmpty()) {
            set(player, left, "");
            return right;
        }
        if (!left.isEmpty()) {
            set(player, "", "");
            return left;
        }
        return "";
    }

    /** Copies shoulder plushie data cleanly across death/respawn & End portal clone! */
    public static void copyOnClone(Player oldPlayer, Player newPlayer) {
        if (oldPlayer.getPersistentData().contains(ROOT_TAG)) {
            CompoundTag copy = oldPlayer.getPersistentData().getCompound(ROOT_TAG).copy();
            newPlayer.getPersistentData().put(ROOT_TAG, copy);
        }
    }

    public static ItemStack createStack(String plushieId) {
        RegistryObject<Item> itemObj = ModItems.PLUSHIE_ITEMS.get(plushieId);
        if (itemObj != null && itemObj.isPresent()) {
            return new ItemStack(itemObj.get());
        }
        return ItemStack.EMPTY;
    }

    public static void syncToTrackingAndSelf(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ShoulderPlushieSyncS2CPacket pkt =
                    new ShoulderPlushieSyncS2CPacket(serverPlayer.getId(), getLeft(serverPlayer), getRight(serverPlayer));
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> serverPlayer), pkt);
        }
    }

    public static void syncToPlayer(Player source, ServerPlayer viewer) {
        ShoulderPlushieSyncS2CPacket pkt =
                new ShoulderPlushieSyncS2CPacket(source.getId(), getLeft(source), getRight(source));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), pkt);
    }

    private ShoulderPlushieData() {}
}
