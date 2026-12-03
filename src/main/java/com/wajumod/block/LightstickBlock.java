package com.wajumod.block;

import com.wajumod.item.PlushieItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LightstickBlock extends HorizontalDecorBlock {
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 9);
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 12.0, 11.0);

    private static final String[] COLOR_NAMES = {
            "Poppin'Party 粉紅",
            "Afterglow 緋紅",
            "Pastel＊Palettes 薄荷綠",
            "Roselia 皇家紫",
            "Hello, Happy World! 陽光黃",
            "Morfonica 冰藍",
            "RAISE A SUILEN 電光青",
            "MyGO!!!!! 天空藍",
            "Ave Mujica 暗紅",
            "夢限大MewType 霓虹桃"
    };

    public LightstickBlock(Properties properties) {
        super(properties, SHAPE);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(COLOR, 7)); // Default MyGO!!!!! blue
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COLOR);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof PlushieItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            int nextColor = (state.getValue(COLOR) + 1) % COLOR_NAMES.length;
            level.setBlock(pos, state.setValue(COLOR, nextColor), 3);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                    0.6f, 0.9f + nextColor * 0.08f);
            player.displayClientMessage(
                    Component.literal("✦ 應援手燈顏色：" + COLOR_NAMES[nextColor])
                            .withStyle(ChatFormatting.YELLOW), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
