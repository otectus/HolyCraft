package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Six percent faster on foot: under a third of Surge's Speed I. */
public class ZealEffect extends MobEffect {
    public ZealEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE0702A);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "3e9b7c2a-1d4f-4a6b-9c8d-4e5f6a7b8c93", 0.06D,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
