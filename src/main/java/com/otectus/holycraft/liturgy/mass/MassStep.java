package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * One step of a celebration: whose turn it is, what is asked of them, and the key of the
 * line they are shown. Text lives behind translation keys, never inline; a prompt is
 * optional everywhere except a confirmation, which is nothing but its prompt.
 */
public record MassStep(
        String id,
        MassActor actor,
        MassAction action,
        Optional<String> promptKey,
        Optional<TagKey<Block>> requiredFixtureTag,
        Optional<MassGift> gift) {

    private static final Codec<MassStep> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HolyCraftCodecs.nonBlankString("id").fieldOf("id").forGetter(MassStep::id),
            MassActor.CODEC.fieldOf("actor").forGetter(MassStep::actor),
            MassAction.CODEC.fieldOf("action").forGetter(MassStep::action),
            HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("prompt_key"), "prompt_key")
                    .forGetter(MassStep::promptKey),
            HolyCraftCodecs.strictOptionalField(TagKey.codec(Registries.BLOCK), "required_fixture_tag")
                    .forGetter(MassStep::requiredFixtureTag),
            HolyCraftCodecs.strictOptionalField(MassGift.CODEC, "gift").forGetter(MassStep::gift)
    ).apply(instance, MassStep::new));

    public static final Codec<MassStep> CODEC = HolyCraftCodecs.validate(RAW_CODEC, step -> switch (step.action()) {
        case CONFIRM -> step.promptKey().isPresent()
                && (step.actor() == MassActor.CELEBRANT || step.actor() == MassActor.CONGREGATION)
                ? DataResult.success(step)
                : DataResult.error(() -> "mass step '" + step.id()
                        + "' of action 'confirm' requires a prompt_key and celebrant or congregation actor");
        case USE_FIXTURE -> {
            if (step.requiredFixtureTag().isEmpty()) {
                yield DataResult.error(() -> "mass step '" + step.id()
                        + "' of action 'use_fixture' requires a 'required_fixture_tag'");
            }
            yield requireActor(step, MassActor.CELEBRANT);
        }
        case PLACE_GIFT -> {
            if (step.gift().isEmpty()) {
                yield DataResult.error(() -> "mass step '" + step.id()
                        + "' of action 'place_gift' requires a 'gift'");
            }
            yield requireActor(step, MassActor.CELEBRANT);
        }
        case RECEIVE_COMMUNION -> requireActor(step, MassActor.COMMUNICANT);
        case CONSECRATE, CONCLUDE -> requireActor(step, MassActor.SERVER);
    });

    private static DataResult<MassStep> requireActor(MassStep step, MassActor expected) {
        return step.actor() == expected
                ? DataResult.success(step)
                : DataResult.error(() -> "mass step '" + step.id() + "' of action '"
                        + step.action().getSerializedName() + "' must belong to the '"
                        + expected.getSerializedName() + "'");
    }

    /** True when this step is one a player takes, rather than one the server commits. */
    public boolean isPlayerStep() {
        return this.actor != MassActor.SERVER;
    }
}
