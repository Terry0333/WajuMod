package com.wajumod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

public class PeacockLightItem extends BlockItem {
    private static final DustParticleOptions UO_ORANGE = new DustParticleOptions(new Vector3f(1.0f, 0.45f, 0.0f), 2.4f);
    private static final DustParticleOptions UO_GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.15f), 2.0f);

    public PeacockLightItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Waving the UO Peacock Light in the air triggers a blinding Ultra-Orange flash burst!
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 pos = eye.add(look.scale(1.15));
            serverLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 3, 0.25, 0.25, 0.25, 0.0);
            serverLevel.sendParticles(UO_ORANGE, pos.x, pos.y, pos.z, 22, 0.55, 0.45, 0.55, 0.02);
            serverLevel.sendParticles(UO_GOLD, pos.x, pos.y, pos.z, 16, 0.45, 0.35, 0.45, 0.02);
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 14, 0.45, 0.35, 0.45, 0.06);
            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 10, 0.45, 0.35, 0.45, 0.08);
            level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.7f, 1.85f);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("⚡ 改裝超亮 UO 橘光高頻爆閃大孔雀！").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("放置後 11 支大閃橘光全功率光害爆閃，也可直接手持揮舞！").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("放置後右鍵可切換開關").withStyle(ChatFormatting.GRAY));
    }
}
