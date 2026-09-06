package com.otectus.holycraft.church;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.List;

/**
 * What a validation pass measured, or the one reason it stopped. A failure carries a lang key
 * and nothing else: the player is told what is wrong with the building, not where the flood
 * fill happened to escape.
 */
public record ChurchValidationResult(
        boolean success,
        @Nullable BoundingBox bounds,
        int cellCount,
        List<BlockPos> altars,
        List<BlockPos> fonts,
        long fingerprint,
        @Nullable String reasonKey) {

    public static ChurchValidationResult success(BoundingBox bounds, int cellCount,
                                                 List<BlockPos> altars, List<BlockPos> fonts,
                                                 long fingerprint) {
        return new ChurchValidationResult(true, bounds, cellCount,
                List.copyOf(altars), List.copyOf(fonts), fingerprint, null);
    }

    public static ChurchValidationResult failure(String reasonKey) {
        return new ChurchValidationResult(false, null, 0, List.of(), List.of(), 0L, reasonKey);
    }
}
