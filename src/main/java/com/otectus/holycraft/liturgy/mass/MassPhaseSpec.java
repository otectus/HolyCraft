package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;

import java.util.List;

/** One phase of a celebration and the steps it is made of. A phase with no steps is not a phase. */
public record MassPhaseSpec(MassPhase phase, List<MassStep> steps) {

    private static final Codec<MassPhaseSpec> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MassPhase.CODEC.fieldOf("phase").forGetter(MassPhaseSpec::phase),
            MassStep.CODEC.listOf().fieldOf("steps").forGetter(MassPhaseSpec::steps)
    ).apply(instance, MassPhaseSpec::new));

    public static final Codec<MassPhaseSpec> CODEC = HolyCraftCodecs.validate(RAW_CODEC, spec ->
            spec.steps().isEmpty()
                    ? DataResult.error(() -> "the phase '" + spec.phase().getSerializedName() + "' has no steps")
                    : DataResult.success(spec));
}
