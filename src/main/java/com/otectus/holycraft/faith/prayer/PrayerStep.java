package com.otectus.holycraft.faith.prayer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

import java.util.Optional;

/**
 * One step of a prayer. A {@code text} step shows a localized prompt; a {@code pause}
 * step is a moment of silence that the server refuses to skip early
 * ({@code minimum_ticks}). Text lives behind translation keys — never embedded English.
 */
public record PrayerStep(Type type, Optional<String> textKey, int minimumTicks) {

    public enum Type implements StringRepresentable {
        TEXT("text"),
        PAUSE("pause");

        private final String name;

        Type(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final Codec<Type> TYPE_CODEC = StringRepresentable.fromEnum(Type::values);

    private static final Codec<PrayerStep> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TYPE_CODEC.fieldOf("type").forGetter(PrayerStep::type),
            HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("text_key"), "text_key").forGetter(PrayerStep::textKey),
            HolyCraftCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "minimum_ticks", 0).forGetter(PrayerStep::minimumTicks)
    ).apply(instance, PrayerStep::new));

    public static final Codec<PrayerStep> CODEC = HolyCraftCodecs.validate(RAW_CODEC, step -> {
        if (step.type() == Type.TEXT && step.textKey().isEmpty()) {
            return DataResult.error(() -> "prayer step of type 'text' requires a 'text_key'");
        }
        if (step.type() == Type.PAUSE && step.minimumTicks() <= 0) {
            return DataResult.error(() -> "prayer step of type 'pause' requires 'minimum_ticks' greater than 0");
        }
        return DataResult.success(step);
    });

    public static PrayerStep text(String key) {
        return new PrayerStep(Type.TEXT, Optional.of(key), 0);
    }

    public static PrayerStep pause(int ticks) {
        return new PrayerStep(Type.PAUSE, Optional.empty(), ticks);
    }
}
