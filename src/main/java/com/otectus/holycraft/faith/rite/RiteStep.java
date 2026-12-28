package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * One step of a rite: whose turn it is, what is asked of them, and — for a confirmation —
 * the key of the line they are shown. Text lives behind translation keys, never inline.
 */
public record RiteStep(
        String id,
        RiteActor actor,
        RiteAction action,
        Optional<String> promptKey,
        Optional<ResourceLocation> requiredFixtureTag,
        Optional<HeldItemSpec> requiredHeldItem) {

    private static final Codec<RiteStep> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HolyCraftCodecs.nonBlankString("id").fieldOf("id").forGetter(RiteStep::id),
            RiteActor.CODEC.fieldOf("actor").forGetter(RiteStep::actor),
            RiteAction.CODEC.fieldOf("action").forGetter(RiteStep::action),
            HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("prompt_key"), "prompt_key")
                    .forGetter(RiteStep::promptKey),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "required_fixture_tag")
                    .forGetter(RiteStep::requiredFixtureTag),
            HolyCraftCodecs.strictOptionalField(HeldItemSpec.CODEC, "required_held_item")
                    .forGetter(RiteStep::requiredHeldItem)
    ).apply(instance, RiteStep::new));

    public static final Codec<RiteStep> CODEC = HolyCraftCodecs.validate(RAW_CODEC, step -> {
        if (step.requiredFixtureTag().isPresent() && step.action() != RiteAction.USE_FIXTURE) {
            return DataResult.error(() -> "only use_fixture steps may require a fixture tag");
        }
        if (step.action() == RiteAction.USE_FIXTURE && step.actor() != RiteActor.MINISTER) {
            return DataResult.error(() -> "only the minister may perform a use_fixture step; participants must confirm explicitly");
        }
        // Only the step that has the minister take up the fixture can ask what is in his hand;
        // anywhere else the requirement would be written but never read.
        if (step.requiredHeldItem().isPresent() && step.action() != RiteAction.USE_FIXTURE) {
            return DataResult.error(() -> "rite step '" + step.id() + "': only a step of action "
                    + "'use_fixture' may set a 'required_held_item'");
        }
        if (step.actor() == RiteActor.SERVER) {
            if (step.action() != RiteAction.CREATE_SACRAMENT_RECORD && step.action() != RiteAction.UPDATE_SITE_STATE) {
                return DataResult.error(() -> "rite step '" + step.id()
                        + "': a server step must 'create_sacrament_record' or 'update_site_state'");
            }
            return DataResult.success(step);
        }
        if (step.action() == RiteAction.CONFIRM) {
            return step.promptKey().isPresent()
                    ? DataResult.success(step)
                    : DataResult.error(() -> "rite step '" + step.id() + "' of action 'confirm' requires a 'prompt_key'");
        }
        if (step.action() == RiteAction.USE_FIXTURE) {
            return step.requiredFixtureTag().isPresent()
                    ? DataResult.success(step)
                    : DataResult.error(() -> "rite step '" + step.id()
                            + "' of action 'use_fixture' requires a 'required_fixture_tag'");
        }
        return DataResult.error(() -> "rite step '" + step.id() + "': action '"
                + step.action().getSerializedName() + "' may only be taken by the server");
    });

    /** True when this step is one a player takes, rather than one the server commits. */
    public boolean isPlayerStep() {
        return this.actor != RiteActor.SERVER;
    }
}
