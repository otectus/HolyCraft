package com.otectus.holycraft.church;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Measures the enclosed space around an altar. A church is recognized from a room a builder
 * actually closed: the fill starts above the altar, walks the air, and stops at anything solid,
 * wet, or hinged. Doors, trapdoors and fence gates bound the space, which is why no separate
 * entrance check is needed.
 *
 * <p>The pass is pure and read-only, and it never touches a block in an unloaded chunk. A
 * validation that would need one aborts instead of waiting, so recognition can never drag
 * terrain into memory.</p>
 */
public final class ChurchValidator {

    private static final String KEY_NOT_ENCLOSED = "holycraft.church.not_enclosed";
    private static final String KEY_NO_SPACE_ABOVE_ALTAR = "holycraft.church.no_space_above_altar";
    private static final String KEY_NO_ALTAR_NEARBY = "holycraft.church.no_altar_nearby";
    private static final String KEY_CHUNK_NOT_LOADED = "holycraft.church.chunk_not_loaded";

    private ChurchValidator() {
    }

    public static ChurchValidationResult validate(ServerLevel level, BlockPos anchorAltar,
                                                  int maxVolume, int maxRadius) {
        BlockPos start = anchorAltar.above();
        if (!level.isLoaded(start) || !level.isLoaded(anchorAltar)) {
            return ChurchValidationResult.failure(KEY_CHUNK_NOT_LOADED);
        }
        if (!isPassable(level, start)) {
            return ChurchValidationResult.failure(KEY_NO_SPACE_ABOVE_ALTAR);
        }

        Set<Long> filled = new HashSet<>();
        Set<Long> boundary = new HashSet<>();
        Deque<BlockPos> frontier = new ArrayDeque<>();
        filled.add(start.asLong());
        frontier.add(start);

        BoundingBox bounds = new BoundingBox(start);
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.removeFirst();
            bounds.encapsulate(current);

            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (filled.contains(next.asLong()) || boundary.contains(next.asLong())) {
                    continue;
                }
                if (next.getY() >= level.getMaxBuildHeight() || next.getY() < level.getMinBuildHeight()) {
                    return ChurchValidationResult.failure(KEY_NOT_ENCLOSED);
                }
                if (!level.isLoaded(next)) {
                    return ChurchValidationResult.failure(KEY_CHUNK_NOT_LOADED);
                }
                if (!isPassable(level, next)) {
                    boundary.add(next.asLong());
                    bounds.encapsulate(next);
                    continue;
                }
                // A fill that runs this far has escaped the building, or the building is
                // larger than the server allows; either way it is not a room we recognize.
                if (chebyshev(anchorAltar, next) > maxRadius || filled.size() >= maxVolume) {
                    return ChurchValidationResult.failure(KEY_NOT_ENCLOSED);
                }
                filled.add(next.asLong());
                frontier.add(next);
            }
        }

        List<BlockPos> altars = new ArrayList<>();
        List<BlockPos> fonts = new ArrayList<>();
        List<Long> sortedBoundary = new ArrayList<>(boundary);
        sortedBoundary.sort(Long::compare);
        for (long packed : sortedBoundary) {
            BlockPos pos = BlockPos.of(packed);
            BlockState state = level.getBlockState(pos);
            if (state.is(ChurchTags.ALTARS)) {
                altars.add(pos);
            } else if (state.is(ChurchTags.BAPTISMAL_FONTS)) {
                fonts.add(pos);
            }
        }
        if (!altars.contains(anchorAltar)) {
            return ChurchValidationResult.failure(KEY_NO_ALTAR_NEARBY);
        }

        return ChurchValidationResult.success(bounds, filled.size(), altars, fonts,
                fingerprint(bounds, filled.size(), altars, fonts));
    }

    /**
     * Air, or a block a player walks straight through with no fluid in it. Everything else
     * bounds the space: water, glass, carpets, doors, altars and fonts alike.
     */
    private static boolean isPassable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir()
                || (state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty());
    }

    private static int chebyshev(BlockPos from, BlockPos to) {
        return Math.max(Math.abs(from.getX() - to.getX()),
                Math.max(Math.abs(from.getY() - to.getY()), Math.abs(from.getZ() - to.getZ())));
    }

    /**
     * A stable digest of the geometry, so a later pass can tell a repaired building from a
     * changed one without storing every cell.
     */
    private static long fingerprint(BoundingBox bounds, int cellCount,
                                    List<BlockPos> altars, List<BlockPos> fonts) {
        long hash = 1125899906842597L;
        for (int corner : new int[]{bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(), cellCount}) {
            hash = hash * 31L + corner;
        }
        for (BlockPos pos : altars) {
            hash = hash * 31L + pos.asLong();
        }
        for (BlockPos pos : fonts) {
            hash = hash * 31L + pos.asLong();
        }
        return hash;
    }
}
