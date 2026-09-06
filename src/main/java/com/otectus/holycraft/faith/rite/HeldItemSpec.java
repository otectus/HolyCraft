package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * What a rite asks somebody to be holding: an item tag, optionally what the vessel carries,
 * and optionally that it has been blessed. Contents are read from the root {@code Contents}
 * string that the cruet and the oil stock both write, so one spec covers either vessel; a
 * spec with no contents does not care what the item holds.
 */
public record HeldItemSpec(ResourceLocation tag, Optional<String> contents, boolean blessed) {

    public static final Codec<HeldItemSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("tag").forGetter(HeldItemSpec::tag),
            HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("contents"), "contents")
                    .forGetter(HeldItemSpec::contents),
            HolyCraftCodecs.strictOptionalField(Codec.BOOL, "blessed", false).forGetter(HeldItemSpec::blessed)
    ).apply(instance, HeldItemSpec::new));

    /** Whether this stack is the thing the rite asked for. */
    public boolean matches(ItemStack stack) {
        if (!stack.is(TagKey.create(Registries.ITEM, this.tag))) {
            return false;
        }
        if (this.contents.isPresent()) {
            CompoundTag nbt = stack.getTag();
            if (nbt == null || !this.contents.get().equals(nbt.getString("Contents"))) {
                return false;
            }
        }
        return !this.blessed || BlessingRecord.isBlessed(stack);
    }
}
