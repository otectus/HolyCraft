package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Whether a rite may be performed again for the same recipient. Sacraments that leave a
 * permanent record are {@code NEVER_IN_NORMAL_PLAY}: a gamemaster command can undo a record
 * that should not exist, but ordinary play cannot repeat one.
 */
public enum Repeatability implements StringRepresentable {
    NEVER_IN_NORMAL_PLAY("never_in_normal_play"),
    REPEATABLE("repeatable");

    public static final Codec<Repeatability> CODEC = StringRepresentable.fromEnum(Repeatability::values);

    private final String name;

    Repeatability(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
