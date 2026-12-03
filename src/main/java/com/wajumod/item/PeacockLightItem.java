package com.wajumod.item;

import net.minecraft.ChatFormatting;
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

import java.util.List;

public class PeacockLightItem extends BlockItem {
    public PeacockLightItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Waving the peacock light in the air triggers an ultra-bright blinding strobe burst!
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 pos = eye.add(look.scale(1.1));
            serverLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 2, 0.25, 0.25, 0.25, 0.0);
            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 12, 0.45, 0.35, 0.45, 0.08);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 16, 0.5, 0.4, 0.5, 0.12);
            level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.7f, 1.85f);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("⚡ 改裝超亮高頻爆閃孔雀開屏螢光棒！").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("可放在地上全功率光害爆閃，或直接手持揮舞爆閃！").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("放置後右鍵可切換開關").withStyle(ChatFormatting.GRAY));
    }
}
