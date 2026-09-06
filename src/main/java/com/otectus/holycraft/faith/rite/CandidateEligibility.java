package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What a rite asks of the candidate's own state before it may begin. {@code ANY} asks
 * nothing, which is what every rite but the Anointing of the Sick asks.
 */
public enum CandidateEligibility implements StringRepresentable {
    ANY("any"),
    IN_NEED_OF_HEALING("in_need_of_healing");

    public static final Codec<CandidateEligibility> CODEC =
            StringRepresentable.fromEnum(CandidateEligibility::values);

    private final String name;

    CandidateEligibility(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
