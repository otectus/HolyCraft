package com.otectus.holycraft.faith.rosary;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What is actually being prayed on a bead. The rosary is a fixed sequence of a small
 * number of prayers, so the type — not the text key — is what the UI reasons about: it
 * names the bead, decides whether an ordinal is worth showing, and lets a datapack
 * reorder the sequence without the client learning any new vocabulary.
 *
 * <p>Common code. The client reads this type but must never be imported by it.</p>
 */
public enum PrayerType implements StringRepresentable {
    SIGN_OF_CROSS("sign_of_cross"),
    CREED("creed"),
    OUR_FATHER("our_father"),
    HAIL_MARY("hail_mary"),
    GLORY_BE("glory_be"),
    FATIMA("fatima"),
    MYSTERY_ANNOUNCEMENT("mystery_announcement"),
    SALVE_REGINA("salve_regina"),
    COLLECT("collect"),
    MEDITATION("meditation");

    private final String name;

    PrayerType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /**
     * True for the one prayer the rosary says over and over. Only a repeated prayer is
     * worth counting out loud ("seventh of ten"); a singleton bead names itself.
     */
    public boolean isRepeated() {
        return this == HAIL_MARY;
    }

    /** Display name for the type, so the screen and the HUD name a bead the same way. */
    public String displayKey() {
        return "prayer.holycraft.type." + this.name;
    }

    public static final Codec<PrayerType> CODEC = StringRepresentable.fromEnum(PrayerType::values);
}
