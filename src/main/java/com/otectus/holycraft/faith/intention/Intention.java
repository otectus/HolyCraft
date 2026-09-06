package com.otectus.holycraft.faith.intention;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A predefined prayer intention loaded from a datapack
 * ({@code data/<pack>/holycraft/intention/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>Design note (see THEOLOGICAL_DESIGN.md rules 7 and 13): the set of intentions is
 * closed. There is no free text and no way to name a person, so a definition carries a
 * title and a description key and nothing else. What a player chooses is theirs alone:
 * the chosen id is never logged and never shown to anybody else.</p>
 */
public record Intention(
        int schemaVersion,
        String titleKey,
        String descriptionKey,
        SourceMetadata sourceMetadata) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    /** Where the text came from and how far it has been checked; see ASSET_RIGHTS.yml. */
    public record SourceMetadata(String reviewStatus, String textRights) {
        public static final List<String> KNOWN_REVIEW_STATUSES = List.of("unreviewed", "reviewed");
        public static final SourceMetadata DEFAULT = new SourceMetadata("unreviewed", "project-original");

        public static final Codec<SourceMetadata> CODEC = HolyCraftCodecs.validate(
                RecordCodecBuilder.create(instance -> instance.group(
                        HolyCraftCodecs.strictOptionalField(Codec.STRING, "review_status",
                                DEFAULT.reviewStatus()).forGetter(SourceMetadata::reviewStatus),
                        HolyCraftCodecs.nonBlankString("text_rights").fieldOf("text_rights")
                                .forGetter(SourceMetadata::textRights)
                ).apply(instance, SourceMetadata::new)),
                metadata -> KNOWN_REVIEW_STATUSES.contains(metadata.reviewStatus())
                        ? DataResult.success(metadata)
                        : DataResult.error(() -> "Unknown review_status '" + metadata.reviewStatus()
                                + "'; supported values: " + KNOWN_REVIEW_STATUSES));
    }

    public static final Codec<Intention> DIRECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(Intention::schemaVersion),
            HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(Intention::titleKey),
            HolyCraftCodecs.nonBlankString("description_key").fieldOf("description_key").forGetter(Intention::descriptionKey),
            HolyCraftCodecs.strictOptionalField(SourceMetadata.CODEC, "source_metadata",
                    SourceMetadata.DEFAULT).forGetter(Intention::sourceMetadata)
    ).apply(instance, Intention::new));
}
