package com.otectus.holycraft.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/** Small codec helpers so every Holy Craft definition codec can validate its input. */
public final class HolyCraftCodecs {
    /** A string codec that rejects blank values with a useful error message. */
    public static Codec<String> nonBlankString(String fieldDescription) {
        return Codec.STRING.comapFlatMap(
                value -> value.isBlank() || value.length() > 256
                        ? DataResult.error(() -> fieldDescription + " must contain 1 to 256 characters")
                        : DataResult.success(value),
                Function.identity());
    }

    /** Applies an extra validation step to a codec in both directions. */
    public static <T> Codec<T> validate(Codec<T> codec, Function<T, DataResult<T>> check) {
        return codec.flatXmap(check, check);
    }

    /**
     * A strict optional field: absent is fine (empty), but a present-and-malformed
     * value is a hard error. DataFixerUpper's own {@code optionalFieldOf} silently
     * swallows parse errors and substitutes the default, which would hide broken
     * datapack JSON from the people who need to see the error.
     */
    public static <T> MapCodec<Optional<T>> strictOptionalField(Codec<T> codec, String name) {
        return new StrictOptionalFieldCodec<>(name, codec);
    }

    /** Strict optional field with a default value for the absent case. */
    public static <T> MapCodec<T> strictOptionalField(Codec<T> codec, String name, T defaultValue) {
        return strictOptionalField(codec, name).xmap(
                optional -> optional.orElse(defaultValue),
                Optional::of);
    }

    private static final class StrictOptionalFieldCodec<A> extends MapCodec<Optional<A>> {
        private final String name;
        private final Codec<A> elementCodec;

        private StrictOptionalFieldCodec(String name, Codec<A> elementCodec) {
            this.name = name;
            this.elementCodec = elementCodec;
        }

        @Override
        public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
            T value = input.get(this.name);
            if (value == null) {
                return DataResult.success(Optional.empty());
            }
            return this.elementCodec.parse(ops, value)
                    .map(Optional::of)
                    .mapError(message -> "Field '" + this.name + "': " + message);
        }

        @Override
        public <T> RecordBuilder<T> encode(Optional<A> input, DynamicOps<T> ops, RecordBuilder<T> builder) {
            if (input.isPresent()) {
                return builder.add(this.name, this.elementCodec.encodeStart(ops, input.get()));
            }
            return builder;
        }

        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of(ops.createString(this.name));
        }

        @Override
        public String toString() {
            return "StrictOptionalFieldCodec[" + this.name + ": " + this.elementCodec + "]";
        }
    }

    private HolyCraftCodecs() {
    }
}
