package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A data-driven order of celebration loaded from a datapack
 * ({@code data/<pack>/holycraft/liturgy/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>A definition describes an order of phases and steps and nothing else. It confers
 * nothing whatever: no sacrament is conferred here, and the counters a celebration leaves
 * on a profile record attendance, never grace. The validation below is what keeps a
 * datapack from describing a celebration the engine could not honestly carry out — one
 * with no gifts, or one that consecrates twice, or one that never ends.</p>
 */
public record MassDefinition(
        int schemaVersion,
        String titleKey,
        TagKey<Block> requiredFixtureTag,
        int maximumDistance,
        boolean requiresDedicatedSite,
        List<MassPhaseSpec> phases) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    /** Every phase a definition must describe, in the order it must describe them in. */
    private static final List<MassPhase> REQUIRED_PHASES = List.of(
            MassPhase.INTRODUCTORY_RITES,
            MassPhase.LITURGY_OF_THE_WORD,
            MassPhase.PREPARATION_OF_GIFTS,
            MassPhase.EUCHARISTIC_PRAYER,
            MassPhase.COMMUNION_RITE,
            MassPhase.CONCLUDING_RITES);

    private static final Codec<MassDefinition> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(MassDefinition::schemaVersion),
            HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(MassDefinition::titleKey),
            TagKey.codec(Registries.BLOCK).fieldOf("required_fixture_tag").forGetter(MassDefinition::requiredFixtureTag),
            Codec.INT.fieldOf("maximum_distance").forGetter(MassDefinition::maximumDistance),
            Codec.BOOL.fieldOf("requires_dedicated_site").forGetter(MassDefinition::requiresDedicatedSite),
            MassPhaseSpec.CODEC.listOf().fieldOf("phases").forGetter(MassDefinition::phases)
    ).apply(instance, MassDefinition::new));

    public static final Codec<MassDefinition> DIRECT_CODEC =
            HolyCraftCodecs.validate(RAW_CODEC, MassDefinition::check);

    private static DataResult<MassDefinition> check(MassDefinition definition) {
        if (definition.schemaVersion() != CURRENT_SCHEMA_VERSION) {
            return DataResult.error(() -> "unsupported liturgy schema_version");
        }
        List<MassPhase> present = definition.phases().stream().map(MassPhaseSpec::phase).toList();
        if (!present.equals(REQUIRED_PHASES)) {
            return DataResult.error(() -> "a celebration must describe every phase but the gathering, "
                    + "exactly once each and in their canonical order");
        }
        if (definition.totalSteps() > 256) {
            return DataResult.error(() -> "a celebration may contain at most 256 steps");
        }

        Set<String> seenIds = new HashSet<>();
        for (MassStep step : definition.steps()) {
            if (!seenIds.add(step.id())) {
                return DataResult.error(() -> "duplicate mass step id " + step.id());
            }
        }

        List<MassStep> eucharisticPrayer = definition.stepsOf(MassPhase.EUCHARISTIC_PRAYER);
        if (eucharisticPrayer.stream().anyMatch(step ->
                step.actor() != MassActor.CELEBRANT && step.actor() != MassActor.SERVER)) {
            return DataResult.error(() ->
                    "the eucharistic prayer belongs to the celebrant; no other actor may have a step in it");
        }
        if (eucharisticPrayer.get(eucharisticPrayer.size() - 1).action() != MassAction.CONSECRATE) {
            return DataResult.error(() -> "the eucharistic prayer must end with its consecrate step");
        }
        DataResult<MassDefinition> consecrateOnce = requireExactlyOne(definition, MassAction.CONSECRATE);
        if (consecrateOnce.error().isPresent()) {
            return consecrateOnce;
        }

        List<MassStep> gifts = definition.stepsOf(MassPhase.PREPARATION_OF_GIFTS).stream()
                .filter(step -> step.action() == MassAction.PLACE_GIFT).toList();
        long giftsAnywhere = definition.steps().stream()
                .filter(step -> step.action() == MassAction.PLACE_GIFT).count();
        if (gifts.size() != 2 || giftsAnywhere != 2
                || gifts.stream().noneMatch(step -> step.gift().orElseThrow() == MassGift.BREAD)
                || gifts.stream().noneMatch(step -> step.gift().orElseThrow() == MassGift.WINE)) {
            return DataResult.error(() -> "the preparation of the gifts must place the bread once and the "
                    + "wine once, and no gift may be placed in any other phase");
        }

        DataResult<MassDefinition> communionOnce = requireExactlyOne(definition, MassAction.RECEIVE_COMMUNION);
        if (communionOnce.error().isPresent()) {
            return communionOnce;
        }
        boolean communionInPlace = definition.stepsOf(MassPhase.COMMUNION_RITE).stream()
                .anyMatch(step -> step.action() == MassAction.RECEIVE_COMMUNION);
        if (!communionInPlace) {
            return DataResult.error(() -> "communion is received in the communion rite and nowhere else");
        }

        List<MassStep> concluding = definition.stepsOf(MassPhase.CONCLUDING_RITES);
        if (concluding.get(concluding.size() - 1).action() != MassAction.CONCLUDE) {
            return DataResult.error(() -> "the concluding rites must end with the conclude step");
        }
        DataResult<MassDefinition> concludeOnce = requireExactlyOne(definition, MassAction.CONCLUDE);
        if (concludeOnce.error().isPresent()) {
            return concludeOnce;
        }

        if (definition.maximumDistance() <= 0 || definition.maximumDistance() > 64) {
            return DataResult.error(() -> "maximum_distance must be between 1 and 64 blocks");
        }

        return DataResult.success(definition);
    }

    private static DataResult<MassDefinition> requireExactlyOne(MassDefinition definition, MassAction action) {
        long found = definition.steps().stream().filter(step -> step.action() == action).count();
        return found == 1L
                ? DataResult.success(definition)
                : DataResult.error(() -> "a celebration must have exactly one "
                        + action.getSerializedName() + " step, found " + found);
    }

    private List<MassStep> stepsOf(MassPhase phase) {
        for (MassPhaseSpec spec : this.phases) {
            if (spec.phase() == phase) {
                return spec.steps();
            }
        }
        return List.of();
    }

    /**
     * Every step of every phase, in order. A session walks this flat list and asks
     * {@link #phaseOf(int)} which part of the celebration it has reached. A record has no
     * room for a lazy field, so the list is rebuilt on each call; an order of celebration
     * is a handful of steps and this is only ever walked once per action.
     */
    public List<MassStep> steps() {
        List<MassStep> flattened = new ArrayList<>();
        for (MassPhaseSpec spec : this.phases) {
            flattened.addAll(spec.steps());
        }
        return List.copyOf(flattened);
    }

    /** The phase the step at {@code stepIndex} belongs to; the gathering, before the first step. */
    public MassPhase phaseOf(int stepIndex) {
        int seen = 0;
        for (MassPhaseSpec spec : this.phases) {
            seen += spec.steps().size();
            if (stepIndex < seen) {
                return spec.phase();
            }
        }
        return MassPhase.GATHERING;
    }

    public int totalSteps() {
        return steps().size();
    }
}
