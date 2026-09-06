package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The two gifts carried to the altar at the preparation. */
public enum MassGift implements StringRepresentable {
    BREAD("bread"),
    WINE("wine");

    public static final Codec<MassGift> CODEC = StringRepresentable.fromEnum(MassGift::values);

    private final String name;

    MassGift(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
