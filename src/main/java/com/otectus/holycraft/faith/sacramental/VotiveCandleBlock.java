package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.block.ModBlockStateProperties;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A votive candle burns down while it is lit. It passes through four stages; the last is
 * spent wax that gives no light, cannot be relit and leaves nothing behind. The burning is
 * a matter of time passing, not of anything being earned or spent.
 */
public class VotiveCandleBlock extends DevotionalCandleBlock {
    public static final IntegerProperty BURN = ModBlockStateProperties.BURN;
    /** The stage at which the wax is gone. */
    public static final int SPENT = 3;

    private static final VoxelShape[] SHAPES = {
            Block.box(5.0, 0.0, 5.0, 11.0, 14.0, 11.0),
            Block.box(5.0, 0.0, 5.0, 11.0, 12.0, 11.0),
            Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0),
            Block.box(5.0, 0.0, 5.0, 11.0, 8.0, 11.0)};
    private static final int[] LIGHT_LEVELS = {12, 10, 8, 0};
    private static final double[] FLAME_HEIGHTS = {0.8125, 0.6875, 0.5625, 0.4375};

    public VotiveCandleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false).setValue(BURN, 0));
    }

    /** Light emitted by a state; wired into the block properties in {@code ModBlocks}. */
    public static int lightLevel(BlockState state) {
        return state.getValue(LIT) ? LIGHT_LEVELS[state.getValue(BURN)] : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, BURN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BURN)];
    }

    @Override
    protected boolean canBeLit(BlockState state) {
        return !state.getValue(LIT) && state.getValue(BURN) < SPENT;
    }

    @Override
    protected double flameHeight(BlockState state) {
        return FLAME_HEIGHTS[state.getValue(BURN)];
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LIT) && state.getValue(BURN) < SPENT;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || state.getValue(BURN) >= SPENT) {
            return;
        }
        if (random.nextInt(HolyCraftServerConfig.VOTIVE_CANDLE_STAGE_CHANCE.get()) == 0) {
            advanceBurn(level, pos, state);
        }
    }

    /**
     * Burns the candle down by one stage, going out when the wax is spent. Split out of
     * {@link #randomTick} so the burn-down can be driven directly by tests.
     */
    public void advanceBurn(ServerLevel level, BlockPos pos, BlockState state) {
        int next = Math.min(state.getValue(BURN) + 1, SPENT);
        BlockState burned = state.setValue(BURN, next);
        if (next >= SPENT) {
            burned = burned.setValue(LIT, false);
        }
        level.setBlock(pos, burned, Block.UPDATE_ALL);
        // Spent wax holds nothing: the intention goes out with the flame.
        if (next >= SPENT) {
            DevotionalCandleBlockEntity.of(level, pos).ifPresent(candle -> candle.setIntention(null));
        }
    }
}
