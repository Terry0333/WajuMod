package com.wajumod.block;

import com.wajumod.block.entity.PeacockLightBlockEntity;
import com.wajumod.item.PlushieItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class PeacockLightBlock extends HorizontalDecorBlock implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 5.0, 15.0, 15.0, 11.0);

    private static final Vector3f[] NEON_COLORS = {
            new Vector3f(1.0f, 1.0f, 1.0f),
            new Vector3f(1.0f, 0.1f, 0.65f),
            new Vector3f(0.1f, 0.95f, 1.0f),
            new Vector3f(1.0f, 0.95f, 0.1f),
            new Vector3f(0.2f, 1.0f, 0.3f),
            new Vector3f(1.0f, 0.35f, 0.05f),
            new Vector3f(0.75f, 0.2f, 1.0f)
    };

    public PeacockLightBlock(Properties properties) {
        super(properties, SHAPE);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof PlushieItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean nextLit = !state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, nextLit), 3);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS,
                    0.7f, nextLit ? 1.8f : 0.6f);
            player.displayClientMessage(Component.literal(nextLit
                    ? "⚡⚡ 厄介孔雀燈：高頻超亮爆閃啟動！（光害注意！） ⚡⚡"
                    : "厄介孔雀燈已關閉（眼睛暫時得救）")
                    .withStyle(nextLit ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;

        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.65;
        double cz = pos.getZ() + 0.5;

        // Frequent blinding camera-flash particles!
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.FLASH,
                    cx + (random.nextDouble() - 0.5) * 0.4,
                    cy + (random.nextDouble() - 0.5) * 0.3,
                    cz + (random.nextDouble() - 0.5) * 0.4,
                    0, 0, 0);
        }

        // High-frequency neon sparks & glare bursts
        for (int i = 0; i < 3; i++) {
            Vector3f col = NEON_COLORS[random.nextInt(NEON_COLORS.length)];
            level.addParticle(new DustParticleOptions(col, 1.8f),
                    cx + (random.nextDouble() - 0.5) * 0.9,
                    cy + (random.nextDouble() - 0.35) * 0.75,
                    cz + (random.nextDouble() - 0.5) * 0.9,
                    0, 0.04, 0);
        }

        level.addParticle(ParticleTypes.END_ROD,
                cx + (random.nextDouble() - 0.5) * 0.6,
                cy + (random.nextDouble() - 0.3) * 0.5,
                cz + (random.nextDouble() - 0.5) * 0.6,
                (random.nextDouble() - 0.5) * 0.08,
                random.nextDouble() * 0.08,
                (random.nextDouble() - 0.5) * 0.08);

        level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                cx + (random.nextDouble() - 0.5) * 0.7,
                cy + (random.nextDouble() - 0.3) * 0.6,
                cz + (random.nextDouble() - 0.5) * 0.7,
                (random.nextDouble() - 0.5) * 0.15,
                random.nextDouble() * 0.12,
                (random.nextDouble() - 0.5) * 0.15);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PeacockLightBlockEntity(pos, state);
    }
}
