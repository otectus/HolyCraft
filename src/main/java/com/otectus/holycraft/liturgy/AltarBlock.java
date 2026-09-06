package com.otectus.holycraft.liturgy;

import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Decorative altar prototype (0.1.0). In 0.3.0+ this becomes a registered sacred
 * fixture with dedication state; for now it is a solid liturgical furnishing so
 * builders can already lay out sanctuaries.
 */
public class AltarBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0),
            Block.box(3.0, 3.0, 3.0, 13.0, 12.0, 13.0),
            Block.box(0.0, 12.0, 0.0, 16.0, 16.0, 16.0));

    public AltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AltarBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        // A celebration cannot go on at an altar that is no longer there.
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            MassSessionManager.onAltarRemoved(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                return AltarInteractionHook.onSneakUse(serverPlayer, serverLevel, pos);
            }
            return InteractionResult.PASS;
        }
        // An ordinary use is only ever the fixture step of a rite; the client cannot know
        // whether it is one, so it says nothing and lets the server decide.
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            return AltarInteractionHook.onUse(serverPlayer, pos);
        }
        return InteractionResult.PASS;
    }
}
