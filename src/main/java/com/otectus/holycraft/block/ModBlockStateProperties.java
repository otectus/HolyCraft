package com.otectus.holycraft.block;

import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Block state properties this mod defines itself, kept beside the vanilla ones for readability. */
public final class ModBlockStateProperties {
    /** How far a votive candle has burned down: 0 is fresh, 3 is spent and cannot be relit. */
    public static final IntegerProperty BURN = IntegerProperty.create("burn", 0, 3);

    private ModBlockStateProperties() {
    }
}
