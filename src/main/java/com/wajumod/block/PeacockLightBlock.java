package com.wajumod.block;

import com.wajumod.block.entity.PeacockLightBlockEntity;
import com.wajumod.config.WajuClientConfig;
import com.wajumod.item.PlushieItem;
import com.wajumod.registry.ModBlockEntities;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
    public static final BooleanProperty PULSE = BooleanProperty.create("pulse");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 5.0, 15.0, 15.0, 11.0);

    public PeacockLightBlock(Properties properties) {
        super(properties, SHAPE);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, true)
                .setValue(PULSE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, PULSE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof PlushieItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            BlockEntity rawBe = level.getBlockEntity(pos);
            if (!(rawBe instanceof PeacockLightBlockEntity be)) {
                return InteractionResult.CONSUME;
            }

            if (player.isShiftKeyDown()) {
                // Shift + Right-click: cycle BanG Dream! support color (auto-lights if off!)
                int nextColor = (be.getColorIndex() + 1) % PeacockLightMode.BAND_COLORS.length;
                int curMode = be.getMode();
                // If currently in Rainbow Chaos, switch to Band Overdrive so player immediately sees the new color!
                if (curMode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
                    curMode = PeacockLightMode.MODE_BAND_OVERDRIVE;
                }
                be.setModeAndColor(curMode, nextColor);
                if (!state.getValue(LIT)) {
                    level.setBlock(pos, state.setValue(LIT, true).setValue(PULSE, true), 3);
                }
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(nextColor);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                        0.75f, 0.95f + nextColor * 0.07f);
                player.displayClientMessage(
                        Component.literal("✦ 孔雀燈應援色：" + bc.nameZh() + "（" + PeacockLightMode.getModeNameZh(curMode) + "）")
                                .withStyle(bc.chatColor()), true);
            } else {
                // Normal Right-click: cycle Strobe -> Rainbow Chaos -> Band Overdrive -> OFF -> Strobe
                boolean lit = state.getValue(LIT);
                if (!lit) {
                    be.setModeAndColor(PeacockLightMode.MODE_STROBE, be.getColorIndex());
                    level.setBlock(pos, state.setValue(LIT, true).setValue(PULSE, true), 3);
                    level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.75f, 1.9f);
                    PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(be.getColorIndex());
                    player.displayClientMessage(
                            Component.literal("⚡⚡ 厄介孔雀燈：高頻爆閃啟動！[" + bc.nameZh() + "]（按 K 切換護眼模式）⚡⚡")
                                    .withStyle(ChatFormatting.GOLD), true);
                } else {
                    int nextMode = be.getMode() + 1;
                    if (nextMode >= PeacockLightMode.MODE_COUNT) {
                        // Turn OFF after last mode
                        be.cleanupAuraLights(level);
                        level.setBlock(pos, state.setValue(LIT, false).setValue(PULSE, false), 3);
                        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.65f, 0.7f);
                        player.displayClientMessage(
                                Component.literal("厄介孔雀燈已關閉（雙眼暫時得救）")
                                        .withStyle(ChatFormatting.GRAY), true);
                    } else {
                        be.setModeAndColor(nextMode, be.getColorIndex());
                        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS,
                                0.7f, 1.4f + nextMode * 0.25f);
                        String extra = (nextMode == PeacockLightMode.MODE_BAND_OVERDRIVE)
                                ? " [" + PeacockLightMode.getBandColor(be.getColorIndex()).nameZh() + "｜Shift+右鍵換色]"
                                : "（Shift+右鍵換應援色｜按 K 護眼）";
                        player.displayClientMessage(
                                Component.literal("⚡ 孔雀燈模式：" + PeacockLightMode.getModeNameZh(nextMode) + extra)
                                        .withStyle(PeacockLightMode.getModeChatColor(nextMode)), true);
                    }
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PeacockLightBlockEntity peacockBe) {
                peacockBe.cleanupAuraLights(level);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;

        boolean eyeSafe = WajuClientConfig.isEyeSafeMode();
        int mode = PeacockLightMode.MODE_STROBE;
        int colorIdx = 0;
        BlockEntity rawBe = level.getBlockEntity(pos);
        if (rawBe instanceof PeacockLightBlockEntity be) {
            mode = be.getMode();
            colorIdx = be.getColorIndex();
        }

        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.66;
        double cz = pos.getZ() + 0.5;

        // Intense blinding flash bursts (reduced in Eye-Safe mode)
        if (!eyeSafe && random.nextInt(mode == PeacockLightMode.MODE_BAND_OVERDRIVE ? 4 : 2) == 0) {
            level.addParticle(ParticleTypes.FLASH,
                    cx + (random.nextDouble() - 0.5) * 0.45,
                    cy + (random.nextDouble() - 0.5) * 0.35,
                    cz + (random.nextDouble() - 0.5) * 0.45,
                    0, 0, 0);
        }

        int count = eyeSafe ? 2 : 5;
        for (int i = 0; i < count; i++) {
            Vector3f col;
            if (mode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
                int rgb = PeacockLightMode.CHAOS_NEON_PALETTE[random.nextInt(PeacockLightMode.CHAOS_NEON_PALETTE.length)];
                col = new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
            } else if (random.nextInt(3) == 0) {
                col = new Vector3f(1.0f, 1.0f, 1.0f); // Overexposed pure white spark
            } else {
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(colorIdx);
                col = new Vector3f(bc.r(), bc.g(), bc.b());
            }
            level.addParticle(new DustParticleOptions(col, eyeSafe ? 1.4f : 2.6f),
                    cx + (random.nextDouble() - 0.5) * 1.45,
                    cy + (random.nextDouble() - 0.35) * 1.05,
                    cz + (random.nextDouble() - 0.5) * 1.45,
                    0, 0.035, 0);
        }

        level.addParticle(ParticleTypes.END_ROD,
                cx + (random.nextDouble() - 0.5) * 0.85,
                cy + (random.nextDouble() - 0.3) * 0.65,
                cz + (random.nextDouble() - 0.5) * 0.85,
                (random.nextDouble() - 0.5) * 0.11,
                random.nextDouble() * 0.09,
                (random.nextDouble() - 0.5) * 0.11);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PeacockLightBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == ModBlockEntities.PEACOCK_LIGHT.get()
                ? (lvl, pos, st, be) -> PeacockLightBlockEntity.serverTick(lvl, pos, st, (PeacockLightBlockEntity) be)
                : null;
    }
}
