package com.otectus.holycraft.faith.rosary;

import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.prayer.PrayerStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A mystery set flattened into the exact beads a player moves through: the opening
 * prayer's steps, then for each mystery an announcement bead, the decade's opening bead,
 * its {@code bead_count} beads and its closing bead, then the closing prayer's steps.
 *
 * <p>The decade's {@code pause_ticks} is carried on each generated bead as the step's
 * minimum time, so the existing anti-spam rule ("a step may not be confirmed before its
 * minimum has elapsed") covers rosary pacing without a second mechanism.</p>
 */
public final class BeadSequence {
    private final List<Bead> beads;

    private BeadSequence(List<Bead> beads) {
        this.beads = List.copyOf(beads);
    }

    public static BeadSequence flatten(RosaryDefinition definition, PrayerDefinition opening, PrayerDefinition closing) {
        if (definition.structure().isPresent()) {
            return flattenStructure(definition, definition.structure().get());
        }
        return flattenLegacy(definition, opening, closing);
    }

    /**
     * The schema 1 path, kept byte for byte: a set without a {@code structure} block still
     * flattens exactly as it always did, and every bead it makes is a MEDITATION. Datapacks
     * written against schema 1 depend on this; do not fold it into the typed path.
     */
    private static BeadSequence flattenLegacy(RosaryDefinition definition, PrayerDefinition opening, PrayerDefinition closing) {
        List<Bead> beads = new ArrayList<>();
        RosaryDefinition.Decade decade = definition.decade();

        int openingLength = opening.stepCount();
        for (int index = 0; index < openingLength; index++) {
            beads.add(Bead.opening(index, openingLength, opening.step(index)));
        }

        // announcement + decade opening + bead_count beads + decade closing
        int decadeLength = 3 + decade.beadCount();
        for (int mysteryIndex = 0; mysteryIndex < definition.mysteries().size(); mysteryIndex++) {
            int position = 0;
            beads.add(Bead.mystery(mysteryIndex, position++, decadeLength,
                    bead(definition.mystery(mysteryIndex).titleKey(), decade.pauseTicks())));
            beads.add(Bead.mystery(mysteryIndex, position++, decadeLength,
                    bead(decade.openingTextKey(), decade.pauseTicks())));
            for (int i = 0; i < decade.beadCount(); i++) {
                beads.add(Bead.mystery(mysteryIndex, position++, decadeLength,
                        bead(decade.beadTextKey(), decade.pauseTicks())));
            }
            beads.add(Bead.mystery(mysteryIndex, position, decadeLength,
                    bead(decade.closingTextKey(), decade.pauseTicks())));
        }

        int closingLength = closing.stepCount();
        for (int index = 0; index < closingLength; index++) {
            beads.add(Bead.closing(index, closingLength, closing.step(index)));
        }

        return new BeadSequence(beads);
    }

    /**
     * The schema 2 path: each template is expanded {@code repeat} times, and a repeated
     * prayer numbers its own run so the UI can say "seventh of ten". The decade's template
     * list is walked once per mystery, so the length of a decade is the expanded length of
     * that one list.
     *
     * <p>Meditation keys: a template may name its own, which is how the three introductory
     * Hail Marys get faith, hope and charity. A decade's Hail Marys cannot, because the one
     * template list is shared by all five mysteries — for those the key is resolved by
     * ordinal from the mystery itself ({@link RosaryDefinition.Mystery#meditationKey(int)}),
     * so the seventh Hail Mary of the second joyful mystery reads
     * {@code rosary.holycraft.joyful.mystery_2.meditation_7}.</p>
     */
    private static BeadSequence flattenStructure(RosaryDefinition definition, RosaryDefinition.Structure structure) {
        List<Bead> beads = new ArrayList<>();

        int openingLength = expandedLength(structure.openingBeads());
        int position = 0;
        for (RosaryDefinition.BeadTemplate template : structure.openingBeads()) {
            for (int repeat = 1; repeat <= template.repeat(); repeat++) {
                beads.add(Bead.opening(position++, openingLength, template.type(),
                        ordinal(template, repeat), ordinalOf(template),
                        template.meditationKey(),
                        bead(template.textKey().orElseThrow(), template.pauseTicks())));
            }
        }

        int decadeLength = expandedLength(structure.decadeBeads());
        for (int mysteryIndex = 0; mysteryIndex < definition.mysteries().size(); mysteryIndex++) {
            RosaryDefinition.Mystery mystery = definition.mystery(mysteryIndex);
            position = 0;
            for (RosaryDefinition.BeadTemplate template : structure.decadeBeads()) {
                for (int repeat = 1; repeat <= template.repeat(); repeat++) {
                    // An announcement names no text of its own; it announces this mystery.
                    String textKey = template.type() == PrayerType.MYSTERY_ANNOUNCEMENT
                            ? mystery.titleKey()
                            : template.textKey().orElseThrow();
                    Optional<String> meditationKey = template.meditationKey();
                    if (meditationKey.isEmpty() && template.type().isRepeated()) {
                        meditationKey = Optional.of(mystery.meditationKey(repeat));
                    }
                    beads.add(Bead.mystery(mysteryIndex, position++, decadeLength, template.type(),
                            ordinal(template, repeat), ordinalOf(template), meditationKey,
                            bead(textKey, template.pauseTicks())));
                }
            }
        }

        int closingLength = expandedLength(structure.closingBeads());
        position = 0;
        for (RosaryDefinition.BeadTemplate template : structure.closingBeads()) {
            for (int repeat = 1; repeat <= template.repeat(); repeat++) {
                beads.add(Bead.closing(position++, closingLength, template.type(),
                        ordinal(template, repeat), ordinalOf(template),
                        template.meditationKey(),
                        bead(template.textKey().orElseThrow(), template.pauseTicks())));
            }
        }

        return new BeadSequence(beads);
    }

    /** How many beads a template list becomes once every repeat is written out. */
    private static int expandedLength(List<RosaryDefinition.BeadTemplate> templates) {
        int length = 0;
        for (RosaryDefinition.BeadTemplate template : templates) {
            length += template.repeat();
        }
        return length;
    }

    /** A prayer said once is not counted out; only a repeated prayer carries an ordinal. */
    private static int ordinal(RosaryDefinition.BeadTemplate template, int repeat) {
        return template.type().isRepeated() ? repeat : 0;
    }

    private static int ordinalOf(RosaryDefinition.BeadTemplate template) {
        return template.type().isRepeated() ? template.repeat() : 0;
    }

    /**
     * A text bead that also holds its own minimum time. Built directly rather than through
     * {@link PrayerStep#text(String)} because a generated bead carries the decade's pause.
     */
    private static PrayerStep bead(String textKey, int pauseTicks) {
        return new PrayerStep(PrayerStep.Type.TEXT, Optional.of(textKey), pauseTicks);
    }

    public List<Bead> beads() {
        return this.beads;
    }

    public int size() {
        return this.beads.size();
    }

    /** Stable content identity, including order, prayer identity, meditations, and pacing. */
    public String fingerprint() {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            for (Bead bead : this.beads) {
                digest.update(bead.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                digest.update((byte) '\n');
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Java requires SHA-256", impossible);
        }
    }

    public Bead bead(int index) {
        return this.beads.get(index);
    }
}
