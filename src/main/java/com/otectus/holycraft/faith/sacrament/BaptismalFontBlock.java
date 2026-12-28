package com.otectus.holycraft.faith.sacrament;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A baptismal font: a stone basin that holds the water used in the Baptism rite. It is filled
 * from a water bucket only, and a completed rite draws one level from it. The block carries no
 * blessing state; the represented rite uses plain water rather than requiring holy water.
 */
public class BaptismalFontBlock extends Block {
    /** How much water the basin holds: 0 is empty, 3 is a full bucket. */
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, 3);

    private static final int FULL = 3;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4.0, 0.0, 4.0, 12.0, 6.0, 12.0),
            Block.box(1.0, 6.0, 1.0, 15.0, 12.0, 15.0));

    public BaptismalFontBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);

        if (held.is(Items.WATER_BUCKET) && state.getValue(WATER) < FULL) {
            if (!level.isClientSide) {
                if (!level.setBlock(pos, state.setValue(WATER, FULL), Block.UPDATE_ALL)) {
                    return InteractionResult.FAIL;
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand,
                            ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
                }
                player.displayClientMessage(Component.translatable("holycraft.font.filled"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (held.isEmpty()) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                return FontInteractionHook.onEmptyHandUse(serverPlayer, serverLevel, pos, state);
            }
        }

        return InteractionResult.PASS;
    }

    /** True when the font holds at least one level of water. */
    public static boolean hasWater(BlockState state) {
        return state.getBlock() instanceof BaptismalFontBlock && state.getValue(WATER) > 0;
    }

    /** Draws one level of water; false if the block is not a font or is already empty. */
    public static boolean consumeOneLevel(Level level, BlockPos pos) {
        if (level.isClientSide || !level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BaptismalFontBlock)) {
            return false;
        }
        int water = state.getValue(WATER);
        if (water <= 0) {
            return false;
        }
        return level.setBlock(pos, state.setValue(WATER, water - 1), Block.UPDATE_ALL);
    }
}
