package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** One extra heart of maximum health while it lasts. */
public class AbundantLifeEffect extends MobEffect {
    public AbundantLifeEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x5FBF4A);
        this.addAttributeModifier(Attributes.MAX_HEALTH, "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c05", 2.0D,
                AttributeModifier.Operation.ADDITION);
    }

    /** Health above the restored maximum is trimmed when the heart goes, as vanilla Health Boost does. */
    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        super.removeAttributeModifiers(entity, attributes, amplifier);
        if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }
}
