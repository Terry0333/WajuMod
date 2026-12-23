package com.wajumod.event;

import com.wajumod.WajuMod;
import com.wajumod.block.LightstickBlock;
import com.wajumod.block.PeacockLightBlock;
import com.wajumod.block.PlushieCarrierBlock;
import com.wajumod.block.SpeakerBlock;
import com.wajumod.entity.PlushieEntity;
import com.wajumod.plushie.PlushieCatalog;
import com.wajumod.plushie.ShoulderPlushieData;
import com.wajumod.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

/**
 * Handles persistence, multiplayer sync, and block-placement dismount for Shoulder Plushies!
 * - Survives relogin, dimension change, and death/respawn cleanly (never falls off on jump/fly/damage!).
 * - Empty hand + Shift + Right-Click on a normal block surface neatly places a shoulder plushie onto that surface!
 */
@Mod.EventBusSubscriber(modid = WajuMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShoulderPlushieEvents {

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        // Keep shoulder plushies on BOTH death respawn AND End dimension return!
        ShoulderPlushieData.copyOnClone(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        ShoulderPlushieData.syncToTrackingAndSelf(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ShoulderPlushieData.syncToTrackingAndSelf(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ShoulderPlushieData.syncToTrackingAndSelf(event.getEntity());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player targetPlayer && event.getEntity() instanceof ServerPlayer viewer) {
            ShoulderPlushieData.syncToPlayer(targetPlayer, viewer);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) return;
        if (!player.getMainHandItem().isEmpty()) return;

        Level level = event.getLevel();
        BlockState clickedState = level.getBlockState(event.getPos());
        Block clickedBlock = clickedState.getBlock();
        // Don't hijack Shift+Right-Click on interactive WajuMod blocks (speaker, peacock light, carrier bag, lightstick)!
        if (clickedBlock instanceof SpeakerBlock
                || clickedBlock instanceof PeacockLightBlock
                || clickedBlock instanceof PlushieCarrierBlock
                || clickedBlock instanceof LightstickBlock) {
            return;
        }

        if (!level.isClientSide) {
            if (!ShoulderPlushieData.hasAny(player)) return;

            String plushieId = ShoulderPlushieData.popOne(player);
            if (plushieId.isEmpty()) return;

            PlushieCatalog.PlushieInfo info = PlushieCatalog.getOrDefault(plushieId);
            BlockHitResult hit = event.getHitVec();
            Vec3 loc = hit.getLocation();
            Direction face = event.getFace() != null ? event.getFace() : Direction.UP;

            double x = loc.x;
            double y = loc.y;
            double z = loc.z;
            if (face.getAxis().isHorizontal()) {
                x += face.getStepX() * 0.22;
                z += face.getStepZ() * 0.22;
            } else if (face == Direction.DOWN) {
                y -= 0.58 * info.defaultScale();
            }

            PlushieEntity plushie = ModEntities.PLUSHIE.get().create(level);
            if (plushie != null) {
                plushie.setPos(x, y, z);
                plushie.setPlushieId(info.id());
                plushie.setPlushieScale(info.defaultScale());
                plushie.setBillboard(true);
                plushie.setYRot(player.getYRot());
                level.addFreshEntity(plushie);
                level.playSound(null, x, y, z, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.85f, 1.2f);
                player.displayClientMessage(
                        Component.literal("✨ 已將肩上的「" + info.band() + " " + info.nameZh() + "」輕輕放下來！")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        } else {
            Boolean hasAnyClient = DistExecutor.unsafeCallWhenOn(Dist.CLIENT,
                    () -> () -> com.wajumod.client.ShoulderPlushieClientState.hasAny(player.getId()));
            if (Boolean.TRUE.equals(hasAnyClient)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    private ShoulderPlushieEvents() {}
}
