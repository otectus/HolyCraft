package com.otectus.holycraft.faith.prayer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A data-driven prayer definition loaded from a datapack
 * ({@code data/<pack>/holycraft/prayer/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>Completing a prayer records participation. Optional cosmetic profiles and fictional
 * mana rewards are configured independently; neither assesses real spiritual efficacy.
 * See docs/THEOLOGY.md for the distinction.</p>
 */
public record PrayerDefinition(
        int schemaVersion,
        String category,
        String tradition,
        String titleKey,
        String descriptionKey,
        List<ResourceLocation> tags,
        Availability availability,
        List<PrayerStep> steps,
        Completion completion) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    /** When a prayer is available. Only the "any" time rule is implemented in 0.1.0. */
    public record Availability(List<ResourceLocation> calendarTags, String timeRule) {
        public static final List<String> KNOWN_TIME_RULES = List.of("any");
        public static final Availability ANY = new Availability(List.of(), "any");

        public static final Codec<Availability> CODEC = HolyCraftCodecs.validate(
                RecordCodecBuilder.create(instance -> instance.group(
                        HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC.listOf(), "calendar_tags", List.<ResourceLocation>of()).forGetter(Availability::calendarTags),
                        HolyCraftCodecs.strictOptionalField(Codec.STRING, "time_rule", "any").forGetter(Availability::timeRule)
                ).apply(instance, Availability::new)),
                availability -> KNOWN_TIME_RULES.contains(availability.timeRule())
                        ? DataResult.success(availability)
                        : DataResult.error(() -> "Unknown time_rule '" + availability.timeRule()
                                + "'; supported values: " + KNOWN_TIME_RULES));
    }

    /** What happens when the final step is confirmed. */
    public record Completion(ResourceLocation event, ResourceLocation effectProfile, int cooldownTicks) {
        public static final ResourceLocation DEFAULT_EVENT = new ResourceLocation(HolyCraft.MOD_ID, "prayer_completed");
        public static final ResourceLocation EFFECT_NONE = new ResourceLocation(HolyCraft.MOD_ID, "none");
        public static final Completion DEFAULT = new Completion(DEFAULT_EVENT, EFFECT_NONE, 0);

        public static final Codec<Completion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "event", DEFAULT_EVENT).forGetter(Completion::event),
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "effect_profile", EFFECT_NONE).forGetter(Completion::effectProfile),
                HolyCraftCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "cooldown_ticks", 0).forGetter(Completion::cooldownTicks)
        ).apply(instance, Completion::new));
    }

    private static final Codec<String> CATEGORY_CODEC = Codec.STRING.comapFlatMap(
            value -> value.matches("[a-z0-9_]+")
                    ? DataResult.success(value)
                    : DataResult.error(() -> "Invalid prayer category '" + value
                            + "'; categories must match [a-z0-9_]+"),
            java.util.function.Function.identity());

    private static final Codec<PrayerDefinition> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(PrayerDefinition::schemaVersion),
            CATEGORY_CODEC.fieldOf("category").forGetter(PrayerDefinition::category),
            HolyCraftCodecs.strictOptionalField(CATEGORY_CODEC, "tradition", "catholic").forGetter(PrayerDefinition::tradition),
            HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(PrayerDefinition::titleKey),
            HolyCraftCodecs.nonBlankString("description_key").fieldOf("description_key").forGetter(PrayerDefinition::descriptionKey),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC.listOf(), "tags", List.<ResourceLocation>of()).forGetter(PrayerDefinition::tags),
            HolyCraftCodecs.strictOptionalField(Availability.CODEC, "availability", Availability.ANY).forGetter(PrayerDefinition::availability),
            ExtraCodecs.nonEmptyList(PrayerStep.CODEC.listOf()).fieldOf("steps").forGetter(PrayerDefinition::steps),
            HolyCraftCodecs.strictOptionalField(Completion.CODEC, "completion", Completion.DEFAULT).forGetter(PrayerDefinition::completion)
    ).apply(instance, PrayerDefinition::new));

    public static final Codec<PrayerDefinition> DIRECT_CODEC = HolyCraftCodecs.validate(RAW_CODEC, definition -> {
        if (definition.schemaVersion() != CURRENT_SCHEMA_VERSION)
            return DataResult.error(() -> "Unsupported prayer schema_version");
        if (definition.steps().size() > 128 || definition.steps().stream().anyMatch(s -> s.minimumTicks() > 72000))
            return DataResult.error(() -> "Prayers support up to 128 steps and pauses up to 72000 ticks");
        if (!definition.availability().calendarTags().isEmpty())
            return DataResult.error(() -> "calendar_tags are not implemented; leave empty");
        if (!definition.completion().event().equals(Completion.DEFAULT_EVENT))
            return DataResult.error(() -> "Only holycraft:prayer_completed is supported as completion.event");
        return DataResult.success(definition);
    });

    public int stepCount() {
        return this.steps.size();
    }

    public PrayerStep step(int index) {
        return this.steps.get(index);
    }
}
