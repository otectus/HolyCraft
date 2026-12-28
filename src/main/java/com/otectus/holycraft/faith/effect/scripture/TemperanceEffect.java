package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/** Half a point of saturation every twenty seconds, never above the current food level. */
public class TemperanceEffect extends MobEffect {
    private static final int INTERVAL = 400;

    public TemperanceEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8AA0C8);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Player player && !player.level().isClientSide) {
            FoodData food = player.getFoodData();
            food.setSaturation(Math.max(food.getSaturationLevel(), Math.min(food.getSaturationLevel() + 0.5F, food.getFoodLevel())));
        }
    }
}
