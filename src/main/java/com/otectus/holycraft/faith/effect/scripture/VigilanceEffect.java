package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;

/** Monsters within ten blocks glow for three seconds, renewed every two. Information, not protection. */
public class VigilanceEffect extends MobEffect {
    private static final int INTERVAL = 40;
    private static final double RADIUS = 10.0D;

    public VigilanceEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7A5CC8);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        for (Monster monster : entity.level().getEntitiesOfClass(Monster.class, entity.getBoundingBox().inflate(RADIUS))) {
            if (monster.distanceToSqr(entity) <= RADIUS * RADIUS) {
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false), entity);
            }
        }
    }
}
