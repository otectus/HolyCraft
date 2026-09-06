package com.otectus.holycraft.faith.sacramental;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall candle carried at the head of a procession and set on its stand for the rite.
 * Unlike the votive candle it does not burn down: it is lit and put out again as often
 * as the procession asks for it.
 */
public class ProcessionalCandleBlock extends DevotionalCandleBlock {
    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public ProcessionalCandleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected double flameHeight(BlockState state) {
        return 1.0;
    }
}
