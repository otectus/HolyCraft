package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** One point of armor and a little knockback resistance: about a twentieth of Ward, for twenty minutes. */
public class SteadfastnessEffect extends MobEffect {
    public SteadfastnessEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9C7A3C);
        this.addAttributeModifier(Attributes.ARMOR, "5c0f3a0e-6a7b-4d0f-9b8e-1f2a3c4d5e61", 1.0D,
                AttributeModifier.Operation.ADDITION);
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, "8d2e4b1f-7c6a-4e3d-8f9a-2b3c4d5e6f72", 0.2D,
                AttributeModifier.Operation.ADDITION);
    }
}
