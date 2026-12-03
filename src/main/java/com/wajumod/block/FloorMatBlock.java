package com.wajumod.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FloorMatBlock extends HorizontalDecorBlock {
    private static final VoxelShape MAT_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public FloorMatBlock(Properties properties) {
        super(properties, MAT_SHAPE);
    }
}
