package com.otectus.holycraft.faith.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import java.util.Optional;
import java.util.Set;

/** Complete, bounded ability definitions; no executable scripts or arbitrary effects. */
public record PowerDefinition(String titleKey, String action, String source, int cost,
                              int durationTicks, int cooldownTicks, Optional<ResourceLocation> focusTag) {
    public static final Codec<PowerDefinition> CODEC = HolyCraftCodecs.validate(
            RecordCodecBuilder.create(i -> i.group(
                    HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(PowerDefinition::titleKey),
                    Codec.STRING.fieldOf("action").forGetter(PowerDefinition::action),
                    Codec.STRING.fieldOf("source").forGetter(PowerDefinition::source),
                    Codec.intRange(1, 10000).fieldOf("cost").forGetter(PowerDefinition::cost),
                    Codec.intRange(20, 12000).fieldOf("duration_ticks").forGetter(PowerDefinition::durationTicks),
                    Codec.intRange(20, 72000).fieldOf("cooldown_ticks").forGetter(PowerDefinition::cooldownTicks),
                    HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "focus_tag").forGetter(PowerDefinition::focusTag)
            ).apply(i, PowerDefinition::new)), d -> {
                if (!Set.of("mend", "ward", "surge", "shelter").contains(d.action))
                    return DataResult.error(() -> "Unknown power action: " + d.action);
                if (!Set.of("grace", "sin").contains(d.source))
                    return DataResult.error(() -> "source must be grace or sin");
                return DataResult.success(d);
            });
}
