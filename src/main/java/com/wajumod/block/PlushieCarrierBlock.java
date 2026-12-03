package com.wajumod.block;

import com.wajumod.block.entity.PlushieCarrierBlockEntity;
import com.wajumod.item.PlushieItem;
import com.wajumod.plushie.PlushieCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class PlushieCarrierBlock extends HorizontalDecorBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 11.0, 12.0);

    public PlushieCarrierBlock(Properties properties) {
        super(properties, SHAPE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlushieCarrierBlockEntity be)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);

        // Holding a plushie -> put it inside the transparent carrier bag (or swap)!
        if (held.getItem() instanceof PlushieItem plushieItem) {
            if (!level.isClientSide) {
                ItemStack previous = be.createStoredStack();
                String newId = plushieItem.getInfo().id();
                be.setStoredPlushieId(newId);

                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                    if (!previous.isEmpty()) {
                        if (!player.getInventory().add(previous)) {
                            player.drop(previous, false);
                        }
                    }
                }

                level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.85f, 1.15f);
                PlushieCatalog.PlushieInfo info = plushieItem.getInfo();
                player.displayClientMessage(
                        Component.literal("✨ 已將「" + info.band() + " " + info.nameZh() + "」放進透明娃包！")
                                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Not holding a plushie -> take the plushie out if present!
        if (be.hasPlushie()) {
            if (!level.isClientSide) {
                ItemStack out = be.createStoredStack();
                PlushieCatalog.PlushieInfo info = PlushieCatalog.getOrDefault(be.getStoredPlushieId());
                be.setStoredPlushieId("");
                if (!out.isEmpty()) {
                    if (!player.getInventory().add(out)) {
                        player.drop(out, false);
                    }
                }
                level.playSound(null, pos, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, 0.85f, 1.05f);
                player.displayClientMessage(
                        Component.literal("已從透明娃包取出「" + info.band() + " " + info.nameZh() + "」")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        } else {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("透明娃包目前是空的，拿著玩偶按右鍵即可裝進去！")
                                .withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof PlushieCarrierBlockEntity be && be.hasPlushie()) {
                ItemStack drop = be.createStoredStack();
                if (!drop.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, drop);
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlushieCarrierBlockEntity(pos, state);
    }
}
