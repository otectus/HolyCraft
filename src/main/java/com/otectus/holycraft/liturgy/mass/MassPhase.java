package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The parts of a celebration, in the order they are always taken. Gathering is the time
 * before the celebration proper, when the assembly is still coming together; it is a phase
 * of the session rather than of the definition, and no phase specification describes it.
 */
public enum MassPhase implements StringRepresentable {
    GATHERING("gathering"),
    INTRODUCTORY_RITES("introductory_rites"),
    LITURGY_OF_THE_WORD("liturgy_of_the_word"),
    PREPARATION_OF_GIFTS("preparation_of_gifts"),
    EUCHARISTIC_PRAYER("eucharistic_prayer"),
    COMMUNION_RITE("communion_rite"),
    CONCLUDING_RITES("concluding_rites");

    public static final Codec<MassPhase> CODEC = StringRepresentable.fromEnum(MassPhase::values);

    private final String name;

    MassPhase(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /**
     * Whether somebody may still join a celebration that has reached this phase. The gifts
     * are the last moment at which arriving late is arriving at all.
     */
    public boolean allowsJoin() {
        return ordinal() <= PREPARATION_OF_GIFTS.ordinal();
    }

    public String titleKey() {
        return "holycraft.mass.phase." + name().toLowerCase(Locale.ROOT);
    }
}
