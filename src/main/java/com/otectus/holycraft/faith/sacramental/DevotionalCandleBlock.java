package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.config.ClientConfigAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared behaviour of the devotional candles: light with flint and steel, extinguish with
 * an empty hand, a small flame that respects the reduced-particles setting. Vanilla's
 * candle classes are deliberately not extended — their particles ignore that setting and
 * their tag membership drags cake-candle behaviour along with it.
 */
public abstract class DevotionalCandleBlock extends Block implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 8.0, 11.0);

    protected DevotionalCandleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DevotionalCandleBlockEntity(pos, state);
    }

    /** Whether this state will still take a flame. Subclasses may refuse (a spent candle does). */
    protected boolean canBeLit(BlockState state) {
        return !state.getValue(LIT);
    }

    /** Height above the block origin at which the flame sits, so taller candles burn on top. */
    protected double flameHeight(BlockState state) {
        return 0.55;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.FLINT_AND_STEEL) && canBeLit(state)) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                // A record of what the candle is being burned for, and nothing more: it is
                // not counted, not shown to anybody else, and grants nothing to anyone.
                DevotionalCandleBlockEntity.of(level, pos).ifPresent(candle ->
                        candle.setIntention(DevotionalCandleBlockEntity.recentIntention(player).orElse(null)));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (state.getValue(LIT) && held.isEmpty()) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                // The flame is out, so the candle is no longer burning for anything.
                DevotionalCandleBlockEntity.of(level, pos).ifPresent(candle -> candle.setIntention(null));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    // Only ever invoked on the logical client; the client-package config accessor below
    // is therefore never classloaded on a dedicated server.
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        // Honor the reduced-particles accessibility setting.
        if (ClientConfigAccess.reducedParticles() && random.nextInt(4) != 0) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + flameHeight(state);
        double z = pos.getZ() + 0.5;
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x, y + 0.08, z, 0.0, 0.0, 0.0);
        }
        level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0, 0.0, 0.0);
    }
}
