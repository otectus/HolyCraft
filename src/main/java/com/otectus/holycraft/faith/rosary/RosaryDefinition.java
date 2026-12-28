package com.otectus.holycraft.faith.rosary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.List;
import java.util.Optional;

/**
 * A data-driven set of mysteries for the rosary, loaded from a datapack
 * ({@code data/<pack>/holycraft/rosary/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>A set names five mysteries, an opening and a closing prayer (ordinary
 * {@link PrayerDefinition} ids), and one decade template that is repeated for each
 * mystery. The server flattens all of that into a bead sequence at session start; the
 * definition itself stores no bead list. Prayer ids are checked for existence then too,
 * not here: a datapack may load its rosaries and its prayers in either order.</p>
 */
public record RosaryDefinition(
        int schemaVersion,
        String titleKey,
        String descriptionKey,
        List<Mystery> mysteries,
        ResourceLocation openingPrayer,
        ResourceLocation closingPrayer,
        Decade decade,
        PrayerDefinition.Completion completion,
        Optional<Structure> structure) {

    public static final int CURRENT_SCHEMA_VERSION = 2;
    /** A rosary has five mysteries; a set with any other count is a datapack error. */
    public static final int MYSTERY_COUNT = 5;
    public static final int MIN_BEAD_COUNT = 1;
    public static final int MAX_BEAD_COUNT = 20;

    /** One mystery: the event held before the mind's eye through its decade. */
    public record Mystery(String titleKey, String descriptionKey) {
        public static final Codec<Mystery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(Mystery::titleKey),
                HolyCraftCodecs.nonBlankString("description_key").fieldOf("description_key").forGetter(Mystery::descriptionKey)
        ).apply(instance, Mystery::new));

        /**
         * The mystery's own key space, taken from its title key with a trailing
         * {@code .title} removed: {@code rosary.holycraft.joyful.mystery_2}. The fruit and
         * the per-bead meditations hang off it by convention rather than being listed one
         * by one, because a decade's ten beads are a single shared template list and a
         * shared template cannot name a key that differs from mystery to mystery.
         */
        private String keyBase() {
            return this.titleKey.endsWith(".title")
                    ? this.titleKey.substring(0, this.titleKey.length() - ".title".length())
                    : this.titleKey;
        }

        /** The spiritual fruit asked for through this mystery. */
        public String fruitKey() {
            return this.keyBase() + ".fruit";
        }

        /** The meditation offered on the {@code ordinal}-th Hail Mary of this decade (1-based). */
        public String meditationKey(int ordinal) {
            return this.keyBase() + ".meditation_" + ordinal;
        }
    }

    /** The template repeated once per mystery: an opening bead, N beads, a closing bead. */
    public record Decade(String openingTextKey, String beadTextKey, int beadCount, String closingTextKey, int pauseTicks) {
        public static final int DEFAULT_BEAD_COUNT = 10;
        public static final int DEFAULT_PAUSE_TICKS = 20;

        public static final Codec<Decade> CODEC = HolyCraftCodecs.validate(
                RecordCodecBuilder.create(instance -> instance.group(
                        HolyCraftCodecs.nonBlankString("opening_text_key").fieldOf("opening_text_key").forGetter(Decade::openingTextKey),
                        HolyCraftCodecs.nonBlankString("bead_text_key").fieldOf("bead_text_key").forGetter(Decade::beadTextKey),
                        HolyCraftCodecs.strictOptionalField(Codec.INT, "bead_count", DEFAULT_BEAD_COUNT).forGetter(Decade::beadCount),
                        HolyCraftCodecs.nonBlankString("closing_text_key").fieldOf("closing_text_key").forGetter(Decade::closingTextKey),
                        HolyCraftCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "pause_ticks", DEFAULT_PAUSE_TICKS).forGetter(Decade::pauseTicks)
                ).apply(instance, Decade::new)),
                decade -> decade.beadCount() < MIN_BEAD_COUNT || decade.beadCount() > MAX_BEAD_COUNT
                        ? DataResult.error(() -> "bead_count must be between " + MIN_BEAD_COUNT + " and "
                                + MAX_BEAD_COUNT + ", got " + decade.beadCount())
                        : DataResult.success(decade));
    }

    /**
     * One entry of a {@link Structure}: a prayer said {@code repeat} times in a row. The
     * text is named by type rather than spelled out here, so a datapack that only wants to
     * drop the Fatima prayer or lengthen a pause never touches the prayer text itself. A
     * {@code MYSTERY_ANNOUNCEMENT} carries no text key: the flattener takes it from the
     * mystery being announced.
     */
    public record BeadTemplate(PrayerType type, Optional<String> textKey, Optional<String> meditationKey,
                               int repeat, int pauseTicks) {
        public static final int DEFAULT_REPEAT = 1;

        public static final Codec<BeadTemplate> CODEC = HolyCraftCodecs.validate(
                RecordCodecBuilder.create(instance -> instance.group(
                        PrayerType.CODEC.fieldOf("type").forGetter(BeadTemplate::type),
                        HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("text_key"), "text_key").forGetter(BeadTemplate::textKey),
                        HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("meditation_key"), "meditation_key").forGetter(BeadTemplate::meditationKey),
                        HolyCraftCodecs.strictOptionalField(Codec.INT, "repeat", DEFAULT_REPEAT).forGetter(BeadTemplate::repeat),
                        HolyCraftCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "pause_ticks", Decade.DEFAULT_PAUSE_TICKS).forGetter(BeadTemplate::pauseTicks)
                ).apply(instance, BeadTemplate::new)),
                template -> {
                    if (template.repeat() < MIN_BEAD_COUNT || template.repeat() > MAX_BEAD_COUNT) {
                        return DataResult.error(() -> "repeat must be between " + MIN_BEAD_COUNT + " and "
                                + MAX_BEAD_COUNT + ", got " + template.repeat());
                    }
                    if (template.type() != PrayerType.MYSTERY_ANNOUNCEMENT && template.textKey().isEmpty()) {
                        return DataResult.error(() -> "bead template of type '" + template.type().getSerializedName()
                                + "' requires a 'text_key'");
                    }
                    return DataResult.success(template);
                });
    }

    /**
     * The order a rosary is actually prayed in: what comes before the mysteries, what is
     * repeated for each of the five, and what closes. Present from schema 2 onward; a set
     * without one is flattened the old way instead.
     */
    public record Structure(List<BeadTemplate> openingBeads, List<BeadTemplate> decadeBeads,
                            List<BeadTemplate> closingBeads) {
        public static final Codec<Structure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BeadTemplate.CODEC.listOf().fieldOf("opening_beads").forGetter(Structure::openingBeads),
                BeadTemplate.CODEC.listOf().fieldOf("decade_beads").forGetter(Structure::decadeBeads),
                BeadTemplate.CODEC.listOf().fieldOf("closing_beads").forGetter(Structure::closingBeads)
        ).apply(instance, Structure::new));
    }

    public static final Codec<RosaryDefinition> DIRECT_CODEC = HolyCraftCodecs.validate(
            RecordCodecBuilder.create(instance -> instance.group(
                    ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(RosaryDefinition::schemaVersion),
                    HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(RosaryDefinition::titleKey),
                    HolyCraftCodecs.nonBlankString("description_key").fieldOf("description_key").forGetter(RosaryDefinition::descriptionKey),
                    Mystery.CODEC.listOf().fieldOf("mysteries").forGetter(RosaryDefinition::mysteries),
                    ResourceLocation.CODEC.fieldOf("opening_prayer").forGetter(RosaryDefinition::openingPrayer),
                    ResourceLocation.CODEC.fieldOf("closing_prayer").forGetter(RosaryDefinition::closingPrayer),
                    Decade.CODEC.fieldOf("decade").forGetter(RosaryDefinition::decade),
                    HolyCraftCodecs.strictOptionalField(PrayerDefinition.Completion.CODEC, "completion",
                            PrayerDefinition.Completion.DEFAULT).forGetter(RosaryDefinition::completion),
                    HolyCraftCodecs.strictOptionalField(Structure.CODEC, "structure").forGetter(RosaryDefinition::structure)
            ).apply(instance, RosaryDefinition::new)),
            RosaryDefinition::check);

    /**
     * Everything a set must be true of beyond what the field codecs already enforce. A
     * schema 2 set must carry a structure; a decade announces exactly one mystery.
     */
    private static DataResult<RosaryDefinition> check(RosaryDefinition definition) {
        if (definition.schemaVersion() < 1 || definition.schemaVersion() > CURRENT_SCHEMA_VERSION)
            return DataResult.error(() -> "Supported rosary schema versions: 1, 2");
        if (definition.decade().pauseTicks() > 72000)
            return DataResult.error(() -> "pause_ticks must not exceed 72000");
        if (definition.mysteries().size() != MYSTERY_COUNT) {
            return DataResult.error(() -> "a mystery set must contain exactly " + MYSTERY_COUNT
                    + " mysteries, got " + definition.mysteries().size());
        }
        if (definition.schemaVersion() >= 2 && definition.structure().isEmpty()) {
            return DataResult.error(() -> "schema_version " + definition.schemaVersion()
                    + " requires a 'structure'");
        }
        if (definition.structure().isPresent()) {
            Structure structure = definition.structure().get();
            var templates = java.util.stream.Stream.of(structure.openingBeads(), structure.decadeBeads(), structure.closingBeads())
                    .flatMap(List::stream).toList();
            if (templates.size() > 128 || templates.stream().anyMatch(t -> t.pauseTicks() > 72000)
                    || templates.stream().mapToInt(BeadTemplate::repeat).sum() > 512)
                return DataResult.error(() -> "Rosary structure exceeds template, expanded bead, or pause limits");
            if (java.util.stream.Stream.concat(structure.openingBeads().stream(), structure.closingBeads().stream())
                    .anyMatch(t -> t.type() == PrayerType.MYSTERY_ANNOUNCEMENT))
                return DataResult.error(() -> "Mystery announcements belong only in decade_beads");
            long announcements = definition.structure().get().decadeBeads().stream()
                    .filter(template -> template.type() == PrayerType.MYSTERY_ANNOUNCEMENT)
                    .count();
            if (announcements != 1 || structure.decadeBeads().stream()
                    .anyMatch(t -> t.type() == PrayerType.MYSTERY_ANNOUNCEMENT && t.repeat() != 1)) {
                return DataResult.error(() -> "a decade announces one mystery, got "
                        + announcements + " 'mystery_announcement' beads");
            }
        }
        return DataResult.success(definition);
    }

    public Mystery mystery(int index) {
        return this.mysteries.get(index);
    }
}
