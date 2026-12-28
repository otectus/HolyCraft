package com.otectus.holycraft.faith.sacramental.blessing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A data-driven blessing rite loaded from a datapack
 * ({@code data/<pack>/holycraft/blessing_rite/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>A rite is a prayer plus the conditions under which an object may receive a blessing.
 * Completion writes the provenance in {@link BlessingRecord}. Separate, configurable
 * gameplay mechanics may require a blessed focus or vessel; this definition does not
 * claim supernatural efficacy or identify a blessing with a represented sacrament.</p>
 */
public record BlessingRite(
        int schemaVersion,
        String titleKey,
        String descriptionKey,
        String target,
        ResourceLocation applicable,
        ResourceLocation prayer,
        boolean requiresHolyWater,
        int cooldownTicks) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    /** What a rite may be directed at. Only objects are implemented in 0.2.0. */
    public static final List<String> KNOWN_TARGETS = List.of("object");

    public static final Codec<BlessingRite> DIRECT_CODEC = HolyCraftCodecs.validate(
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.intRange(1, CURRENT_SCHEMA_VERSION).fieldOf("schema_version").forGetter(BlessingRite::schemaVersion),
                    HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(BlessingRite::titleKey),
                    HolyCraftCodecs.nonBlankString("description_key").fieldOf("description_key").forGetter(BlessingRite::descriptionKey),
                    HolyCraftCodecs.strictOptionalField(Codec.STRING, "target", "object").forGetter(BlessingRite::target),
                    ResourceLocation.CODEC.fieldOf("applicable").forGetter(BlessingRite::applicable),
                    ResourceLocation.CODEC.fieldOf("prayer").forGetter(BlessingRite::prayer),
                    HolyCraftCodecs.strictOptionalField(Codec.BOOL, "requires_holy_water", false).forGetter(BlessingRite::requiresHolyWater),
                    HolyCraftCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "cooldown_ticks", 0).forGetter(BlessingRite::cooldownTicks)
            ).apply(instance, BlessingRite::new)),
            rite -> KNOWN_TARGETS.contains(rite.target())
                    ? DataResult.success(rite)
                    : DataResult.error(() -> "Unknown blessing target '" + rite.target()
                            + "'; supported values: " + KNOWN_TARGETS));
}
