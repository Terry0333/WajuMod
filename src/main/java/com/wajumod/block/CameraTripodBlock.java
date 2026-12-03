package com.wajumod.block;

import com.wajumod.item.PlushieItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CameraTripodBlock extends HorizontalDecorBlock {
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 15.0, 13.0);

    public CameraTripodBlock(Properties properties) {
        super(properties, SHAPE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof PlushieItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.BLOCKS, 0.9f, 1.6f);
            if (level instanceof ServerLevel serverLevel) {
                Direction dir = state.getValue(FACING);
                double fx = pos.getX() + 0.5 + dir.getStepX() * 0.45;
                double fy = pos.getY() + 0.85;
                double fz = pos.getZ() + 0.5 + dir.getStepZ() * 0.45;
                serverLevel.sendParticles(ParticleTypes.FLASH, fx, fy, fz, 1, 0, 0, 0, 0);
            }
            player.displayClientMessage(
                    Component.literal("📷 喀擦！娃聚合照拍攝完成！").withStyle(ChatFormatting.WHITE), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
