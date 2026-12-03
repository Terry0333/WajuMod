package com.wajumod.block.entity;

import com.wajumod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PeacockLightBlockEntity extends BlockEntity {
    public PeacockLightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEACOCK_LIGHT.get(), pos, state);
    }
}
