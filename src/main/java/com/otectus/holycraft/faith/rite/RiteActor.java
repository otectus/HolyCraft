package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Who a step belongs to. {@code SERVER} steps are not acted on by anybody; they commit.
 *
 * <p>{@code CO_CANDIDATE} is last on purpose: the session sync writes an actor by its ordinal,
 * so a new constant may only ever be added at the end.</p>
 */
public enum RiteActor implements StringRepresentable {
    MINISTER("minister"),
    CANDIDATE("candidate"),
    SPONSOR("sponsor"),
    SERVER("server"),
    CO_CANDIDATE("co_candidate");

    public static final Codec<RiteActor> CODEC = StringRepresentable.fromEnum(RiteActor::values);

    private final String name;

    RiteActor(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
