package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Whose step it is. {@code CONGREGATION} is every participant together, {@code COMMUNICANT}
 * is each of them in turn, and {@code SERVER} steps are not acted on by anybody; they commit.
 */
public enum MassActor implements StringRepresentable {
    CELEBRANT("celebrant"),
    CONGREGATION("congregation"),
    COMMUNICANT("communicant"),
    SERVER("server");

    public static final Codec<MassActor> CODEC = StringRepresentable.fromEnum(MassActor::values);

    private final String name;

    MassActor(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
