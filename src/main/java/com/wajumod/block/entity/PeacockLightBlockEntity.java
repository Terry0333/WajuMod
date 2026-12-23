package com.wajumod.block.entity;

import com.wajumod.block.PeacockAuraLightBlock;
import com.wajumod.block.PeacockLightBlock;
import com.wajumod.block.PeacockLightMode;
import com.wajumod.registry.ModBlockEntities;
import com.wajumod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores Peacock Light mode & BanG Dream! support color, syncs to clients,
 * and drives wide-area dynamic flashing environmental lighting on the server!
 */
public class PeacockLightBlockEntity extends BlockEntity {
    private static final String TAG_MODE = "PeacockMode";
    private static final String TAG_COLOR = "PeacockColor";

    // Wide-area relay offsets (tries outer 4-block ring first, falls back inward inside tight rooms/MRT!)
    private static final BlockPos[][] AURA_OFFSETS = {
            { new BlockPos(4, 1, 0),  new BlockPos(3, 2, 0),  new BlockPos(2, 1, 0) },
            { new BlockPos(-4, 1, 0), new BlockPos(-3, 2, 0), new BlockPos(-2, 1, 0) },
            { new BlockPos(0, 1, 4),  new BlockPos(0, 2, 3),  new BlockPos(0, 1, 2) },
            { new BlockPos(0, 1, -4), new BlockPos(0, 2, -3), new BlockPos(0, 1, -2) },
            { new BlockPos(0, 4, 0),  new BlockPos(0, 3, 0),  new BlockPos(0, 2, 0) }
    };

    private int mode = PeacockLightMode.MODE_STROBE;
    private int colorIndex = 0; // Default: UO 究極橘
    private final List<BlockPos> activeAuraPositions = new ArrayList<>(5);

    public PeacockLightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEACOCK_LIGHT.get(), pos, state);
    }

    public int getMode() {
        return mode;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public void setModeAndColor(int newMode, int newColor) {
        this.mode = PeacockLightMode.clampMode(newMode);
        this.colorIndex = PeacockLightMode.clampColor(newColor);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void cleanupAuraLights(Level level) {
        if (level.isClientSide) return;
        for (BlockPos p : activeAuraPositions) {
            if (level.isLoaded(p) && level.getBlockState(p).is(ModBlocks.PEACOCK_AURA_LIGHT.get())) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        activeAuraPositions.clear();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PeacockLightBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        boolean lit = state.hasProperty(PeacockLightBlock.LIT) && state.getValue(PeacockLightBlock.LIT);
        if (!lit) {
            if (!be.activeAuraPositions.isEmpty()) {
                be.cleanupAuraLights(serverLevel);
            }
            return;
        }

        long gameTime = serverLevel.getGameTime();
        boolean isFlashingMode = (be.mode == PeacockLightMode.MODE_STROBE || be.mode == PeacockLightMode.MODE_RAINBOW_CHAOS);

        if (isFlashingMode) {
            // High-speed 2-tick strobe environmental lighting (10 Hz rhythmic light surge!)
            if (gameTime % 2L != 0L) return;

            boolean pulseHigh = ((gameTime / 2L) % 2L) == 0L;
            if (state.hasProperty(PeacockLightBlock.PULSE) && state.getValue(PeacockLightBlock.PULSE) != pulseHigh) {
                serverLevel.setBlock(pos, state.setValue(PeacockLightBlock.PULSE, pulseHigh), 3);
            }

            // Flash wide-area surrounding aura relays violently between 15 and 3!
            int auraLevel = pulseHigh ? 15 : 3;
            be.updateAuraRelays(serverLevel, pos, auraLevel, 10);
        } else {
            // BAND_OVERDRIVE: steady maximum 15 floodlight across the whole surrounding area!
            if (state.hasProperty(PeacockLightBlock.PULSE) && !state.getValue(PeacockLightBlock.PULSE)) {
                serverLevel.setBlock(pos, state.setValue(PeacockLightBlock.PULSE, true), 3);
            }
            if (gameTime % 5L == 0L) {
                be.updateAuraRelays(serverLevel, pos, 15, 12);
            }
        }
    }

    private void updateAuraRelays(ServerLevel level, BlockPos origin, int lightLevel, int expireTicks) {
        Block auraBlock = ModBlocks.PEACOCK_AURA_LIGHT.get();
        BlockState desired = auraBlock.defaultBlockState().setValue(PeacockAuraLightBlock.LEVEL, lightLevel);

        activeAuraPositions.clear();
        for (BlockPos[] candidates : AURA_OFFSETS) {
            for (BlockPos offset : candidates) {
                BlockPos target = origin.offset(offset);
                if (!level.isLoaded(target)) continue;
                BlockState existing = level.getBlockState(target);
                if (existing.isAir() || existing.is(auraBlock)) {
                    if (!existing.equals(desired)) {
                        level.setBlock(target, desired, 3);
                    }
                    level.scheduleTick(target, auraBlock, expireTicks);
                    activeAuraPositions.add(target);
                    break;
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(TAG_MODE, mode);
        tag.putInt(TAG_COLOR, colorIndex);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(TAG_MODE)) {
            this.mode = PeacockLightMode.clampMode(tag.getInt(TAG_MODE));
        }
        if (tag.contains(TAG_COLOR)) {
            this.colorIndex = PeacockLightMode.clampColor(tag.getInt(TAG_COLOR));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
