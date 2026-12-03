package com.wajumod.block;

import com.wajumod.block.entity.SpeakerBlockEntity;
import com.wajumod.client.ClientHooks;
import com.wajumod.item.PlushieItem;
import com.wajumod.music.MusicCatalog;
import com.wajumod.network.ModNetwork;
import com.wajumod.network.SpeakerPlayS2CPacket;
import com.wajumod.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class SpeakerBlock extends HorizontalDecorBlock implements EntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 4.0, 14.0, 11.0, 12.0);

    public SpeakerBlock(Properties properties) {
        super(properties, SHAPE);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof PlushieItem) {
            return InteractionResult.PASS;
        }

        BlockEntity rawBe = level.getBlockEntity(pos);
        if (!(rawBe instanceof SpeakerBlockEntity be)) {
            return InteractionResult.PASS;
        }

        // Shift + Right-Click: quick next song!
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                int nextIdx = be.isPlaying() ? Math.floorMod(be.getTrackIndex() + 1, MusicCatalog.size()) : be.getTrackIndex();
                be.setPlayingState(nextIdx, true);
                level.setBlock(pos, state.setValue(POWERED, true), 3);
                ModNetwork.sendToTracking(serverLevel, pos, new SpeakerPlayS2CPacket(pos, nextIdx, be.getPlayMode()));
                player.displayClientMessage(
                        Component.literal("♪ 切換歌曲：" + MusicCatalog.get(nextIdx).title())
                                .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Normal Right-Click: open song selector GUI on client!
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    ClientHooks.openSpeakerScreen(pos, be.getTrackIndex(), state.getValue(POWERED), be.getPlayMode()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                ModNetwork.sendToTracking(serverLevel, pos, new SpeakerPlayS2CPacket(pos, -1, SpeakerBlockEntity.MODE_AUTO_NEXT));
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(3) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.78;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            double noteColor = random.nextInt(24) / 24.0;
            level.addParticle(ParticleTypes.NOTE, x, y, z, noteColor, 0.0, 0.0);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpeakerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.SPEAKER.get()
                ? (lvl, p, st, be) -> SpeakerBlockEntity.serverTick(lvl, p, st, (SpeakerBlockEntity) be)
                : null;
    }
}
