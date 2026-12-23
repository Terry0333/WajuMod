package com.wajumod.network;

import com.wajumod.plushie.PlushieCatalog;
import com.wajumod.plushie.ShoulderPlushieData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client-to-Server packet sent when the player presses the Shoulder Dismount key (default G / Shift+G)
 * to return shoulder plushie(s) cleanly back into inventory.
 */
public class ShoulderPlushieActionC2SPacket {
    private final boolean dismountAll;

    public ShoulderPlushieActionC2SPacket(boolean dismountAll) {
        this.dismountAll = dismountAll;
    }

    public static void encode(ShoulderPlushieActionC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.dismountAll);
    }

    public static ShoulderPlushieActionC2SPacket decode(FriendlyByteBuf buf) {
        return new ShoulderPlushieActionC2SPacket(buf.readBoolean());
    }

    public static void handle(ShoulderPlushieActionC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            if (!ShoulderPlushieData.hasAny(player)) {
                player.displayClientMessage(
                        Component.literal("肩膀上目前沒有坐著娃娃喔！手持娃娃對空 Shift+右鍵即可放上肩")
                                .withStyle(ChatFormatting.GRAY), true);
                return;
            }

            if (msg.dismountAll) {
                int count = 0;
                while (true) {
                    String removed = ShoulderPlushieData.popOne(player);
                    if (removed.isEmpty()) break;
                    giveBack(player, removed);
                    count++;
                }
                if (count > 0) {
                    player.level().playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK,
                            SoundSource.PLAYERS, 0.75f, 1.2f);
                    player.displayClientMessage(
                            Component.literal("已將肩上 " + count + " 隻娃娃收回背包！")
                                    .withStyle(ChatFormatting.AQUA), true);
                }
            } else {
                String removed = ShoulderPlushieData.popOne(player);
                if (!removed.isEmpty()) {
                    giveBack(player, removed);
                    PlushieCatalog.PlushieInfo info = PlushieCatalog.getOrDefault(removed);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK,
                            SoundSource.PLAYERS, 0.75f, 1.2f);
                    player.displayClientMessage(
                            Component.literal("已將肩上的「" + info.band() + " " + info.nameZh() + "」收回背包！")
                                    .withStyle(ChatFormatting.AQUA), true);
                }
            }
        });
        ctx.setPacketHandled(true);
    }

    private static void giveBack(ServerPlayer player, String plushieId) {
        if (player.getAbilities().instabuild) return;
        ItemStack stack = ShoulderPlushieData.createStack(plushieId);
        if (!stack.isEmpty()) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }
}
